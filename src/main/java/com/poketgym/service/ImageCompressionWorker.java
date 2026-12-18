package com.poketgym.service;

import com.poketgym.repository.ShareCardRepository;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

@ApplicationScoped
public class ImageCompressionWorker {

    private static final Logger LOG = Logger.getLogger(ImageCompressionWorker.class);
    private static final int MAX_IMAGE_BYTES = 6_000_000;
    public static final String FILE_REF_PREFIX = "file:";

    @ConfigProperty(name = "poketgym.storage.media-dir", defaultValue = "data/media")
    String mediaDir;

    @ConfigProperty(name = "poketgym.image.webp.enabled", defaultValue = "true")
    boolean webpEnabled;

    @ConfigProperty(name = "poketgym.image.webp.quality", defaultValue = "72")
    int quality;

    @ConfigProperty(name = "poketgym.image.webp.max-width", defaultValue = "900")
    int maxWidth;

    @ConfigProperty(name = "poketgym.image.webp.cwebp-bin", defaultValue = "cwebp")
    String cwebpBin;

    @Inject
    ShareCardRepository shareCardRepository;

    private final ExecutorService executor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "chromerep-webp-worker");
        t.setDaemon(true);
        return t;
    });

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public boolean isEnabled() {
        return webpEnabled;
    }

    public Path getMediaRoot() {
        return Path.of(mediaDir).toAbsolutePath().normalize();
    }

    /**
     * Stores an incoming base64 image directly to HDD storage and returns a lightweight DB reference (e.g. "file:cards/<token>.png").
     */
    public String storeBase64ToDisk(String token, String base64OrDataUrl, String mimeType) {
        String rawB64 = base64OrDataUrl.trim();
        String detectedMime = (mimeType == null || mimeType.isBlank()) ? "image/png" : mimeType.trim();

        if (rawB64.startsWith("data:image/")) {
            int semi = rawB64.indexOf(';');
            int comma = rawB64.indexOf(',');
            if (semi > 5) detectedMime = rawB64.substring(5, semi);
            if (comma < 0) throw new IllegalArgumentException("Data URL de imagen inválida.");
            rawB64 = rawB64.substring(comma + 1).trim();
        }

        byte[] bytes = Base64.getDecoder().decode(rawB64);
        if (bytes.length == 0 || bytes.length > MAX_IMAGE_BYTES) {
            throw new IllegalArgumentException("Imagen vacía o supera el límite permitido (6 MB).");
        }

        String ext = extForMime(detectedMime);
        String relPath = "cards/" + sanitizeToken(token) + "." + ext;
        Path dest = resolveSafePath(relPath);
        try {
            Files.createDirectories(dest.getParent());
            Files.write(dest, bytes);
            return FILE_REF_PREFIX + relPath;
        } catch (IOException e) {
            throw new RuntimeException("Error guardando imagen en storage: " + e.getMessage(), e);
        }
    }

    /**
     * Resolves a DB reference ("file:cards/<token>.webp") safely inside the media root.
     */
    public Path resolveStoredFile(String imageRef) {
        if (imageRef == null || !imageRef.startsWith(FILE_REF_PREFIX)) {
            return null;
        }
        String rel = imageRef.substring(FILE_REF_PREFIX.length());
        return resolveSafePath(rel);
    }

    public String mimeTypeForRef(String imageRef) {
        if (imageRef == null) return "application/octet-stream";
        String lower = imageRef.toLowerCase();
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".png")) return "image/png";
        return "application/octet-stream";
    }

    public Future<?> enqueueCardCompression(String token, String imageRefOrRemoteUrl) {
        if (!webpEnabled || token == null || imageRefOrRemoteUrl == null || imageRefOrRemoteUrl.isBlank()) {
            return null;
        }
        return executor.submit(() -> compressCardImageOnDisk(token, imageRefOrRemoteUrl));
    }

    public byte[] compressBytesToWebp(byte[] inputBytes) throws Exception {
        Path tmpIn = Files.createTempFile("chromerep-in-", ".img");
        Path tmpOut = Files.createTempFile("chromerep-out-", ".webp");
        try {
            Files.write(tmpIn, inputBytes);

            boolean shouldResize = false;
            try {
                BufferedImage img = ImageIO.read(new ByteArrayInputStream(inputBytes));
                if (img != null && img.getWidth() > maxWidth) {
                    shouldResize = true;
                }
            } catch (Exception ignored) {
                // Non-ImageIO formats handled by cwebp
            }

            List<String> cmd = new ArrayList<>();
            cmd.add(cwebpBin);
            cmd.add("-quiet");
            cmd.add("-q");
            cmd.add(String.valueOf(Math.max(20, Math.min(95, quality))));
            cmd.add("-m");
            cmd.add("6");
            if (shouldResize) {
                cmd.add("-resize");
                cmd.add(String.valueOf(maxWidth));
                cmd.add("0");
            }
            cmd.add(tmpIn.toAbsolutePath().toString());
            cmd.add("-o");
            cmd.add(tmpOut.toAbsolutePath().toString());

            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            boolean finished = p.waitFor(20, TimeUnit.SECONDS);
            if (!finished) {
                p.destroyForcibly();
                throw new IllegalStateException("cwebp timeout");
            }
            if (p.exitValue() != 0) {
                String out = new String(p.getInputStream().readAllBytes());
                throw new IllegalStateException("cwebp exit " + p.exitValue() + ": " + out);
            }
            return Files.readAllBytes(tmpOut);
        } finally {
            Files.deleteIfExists(tmpIn);
            Files.deleteIfExists(tmpOut);
        }
    }

    private void compressCardImageOnDisk(String token, String imageRefOrUrl) {
        try {
            byte[] rawBytes;
            Path oldDiskFile = null;

            if (imageRefOrUrl.startsWith(FILE_REF_PREFIX)) {
                oldDiskFile = resolveStoredFile(imageRefOrUrl);
                if (oldDiskFile == null || !Files.exists(oldDiskFile)) return;
                rawBytes = Files.readAllBytes(oldDiskFile);
            } else if (imageRefOrUrl.startsWith("http://") || imageRefOrUrl.startsWith("https://")) {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(imageRefOrUrl))
                        .timeout(Duration.ofSeconds(15))
                        .GET()
                        .build();
                HttpResponse<byte[]> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofByteArray());
                if (resp.statusCode() < 200 || resp.statusCode() >= 300
                        || resp.body() == null || resp.body().length > MAX_IMAGE_BYTES) {
                    return;
                }
                rawBytes = resp.body();
            } else {
                return;
            }

            if (rawBytes.length == 0) return;

            byte[] webpBytes = compressBytesToWebp(rawBytes);
            if (webpBytes.length == 0) return;

            String webpRel = "cards/" + sanitizeToken(token) + ".webp";
            Path webpPath = resolveSafePath(webpRel);
            Files.createDirectories(webpPath.getParent());
            Files.write(webpPath, webpBytes);

            // Store ONLY lightweight reference in SQLite
            shareCardRepository.updateImage(token, FILE_REF_PREFIX + webpRel);

            // Clean up original uncompressed file if different
            if (oldDiskFile != null && !oldDiskFile.equals(webpPath)) {
                Files.deleteIfExists(oldDiskFile);
            }

            double savedPct = (1.0 - ((double) webpBytes.length / rawBytes.length)) * 100.0;
            LOG.infof("WebP worker stored %s on HDD: %d B -> %d B (%.1f%% saved)",
                    webpRel, rawBytes.length, webpBytes.length, savedPct);
        } catch (Exception e) {
            LOG.warnf(e, "WebP worker failed for card %s; keeping original reference.", token);
        }
    }

    private Path resolveSafePath(String relPath) {
        Path root = getMediaRoot();
        Path resolved = root.resolve(relPath).normalize();
        if (!resolved.startsWith(root)) {
            throw new SecurityException("Ruta de storage inválida.");
        }
        return resolved;
    }

    private String sanitizeToken(String token) {
        return token.replaceAll("[^a-zA-Z0-9_-]", "");
    }

    private String extForMime(String mime) {
        String lower = mime.toLowerCase();
        if (lower.contains("webp")) return "webp";
        if (lower.contains("jpeg") || lower.contains("jpg")) return "jpg";
        return "png";
    }

    @PreDestroy
    void shutdown() {
        executor.shutdown();
    }
}
