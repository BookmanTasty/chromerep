package com.poketgym.service;

import com.poketgym.model.KycProfile;
import com.poketgym.model.User;
import com.poketgym.repository.KycRepository;
import com.poketgym.repository.SessionRepository;
import com.poketgym.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;
import org.mindrot.jbcrypt.BCrypt;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@ApplicationScoped
public class AuthService {

    private static final Logger LOG = Logger.getLogger(AuthService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Map<String, PendingOtp> pendingOtps = new ConcurrentHashMap<>();

    private record PendingOtp(String userId, String codeHash, Instant expiresAt, int attempts) {}
    public record AgentOtpResult(User user, String code) {}
    private static final int SESSION_DAYS = 30;
    private static final Pattern STRICT_EMAIL_PATTERN =
            Pattern.compile("^[a-z0-9](?:[a-z0-9._-]{0,62}[a-z0-9])?@[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)*\\.[a-z]{2,12}$");

    private static final Set<String> BLOCKED_TLDS = Set.of(
            "local", "localhost", "internal", "intranet", "lan", "home", "corp",
            "localdomain", "test", "invalid", "example", "arpa", "onion"
    );

    private static final Set<String> BLOCKED_DOMAINS = Set.of(
            "localhost", "example.com", "example.org", "example.net",
            "mailinator.com", "guerrillamail.com", "guerrillamail.net", "sharklasers.com",
            "10minutemail.com", "tempmail.com", "temp-mail.org", "yopmail.com",
            "trashmail.com", "throwawaymail.com", "getnada.com", "dispostable.com",
            "fakeinbox.com", "maildrop.cc", "mohmal.com"
    );

    private static final Set<String> VALID_ROLES = Set.of(
            "Solo", "Netrunner", "Tech", "Medtech", "Rockerboy", "Nomad", "Media", "Exec", "Lawman", "Fixer"
    );
    private static final Set<String> VALID_DISTRICTS = Set.of(
            "Watson", "Westbrook", "Heywood", "Santo Domingo", "Pacifica", "City Center"
    );

    @Inject
    UserRepository userRepository;

    @Inject
    SessionRepository sessionRepository;

    @Inject
    KycRepository kycRepository;

    private Set<String> disposableDomains = Set.of();

    @PostConstruct
    void loadDisposableBlocklist() {
        Set<String> loaded = new HashSet<>(BLOCKED_DOMAINS);
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("db/disposable_email_blocklist.conf")) {
            if (is != null) {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        String d = line.trim().toLowerCase();
                        if (!d.isEmpty() && !d.startsWith("#")) {
                            loaded.add(d);
                        }
                    }
                }
            }
        } catch (Exception e) {
            LOG.warn("Could not load disposable_email_blocklist.conf, using built-in set", e);
        }
        this.disposableDomains = Set.copyOf(loaded);
        LOG.infof("Loaded %d disposable/blocked email domains.", this.disposableDomains.size());
    }

    private boolean isBlockedDomain(String domain) {
        if (disposableDomains.contains(domain)) return true;
        int dot = domain.indexOf('.');
        while (dot > 0 && dot < domain.length() - 1) {
            String parent = domain.substring(dot + 1);
            if (disposableDomains.contains(parent)) return true;
            dot = domain.indexOf('.', dot + 1);
        }
        return false;
    }

    public record AuthResult(User user, String token) {}
    public record AgentRegisterResult(User user, String webSessionToken, String generatedPassword) {}

    public AgentRegisterResult registerFromAgent(String email, String optionalPassword, String handle,
                                                 String roleClass, String district) {
        String generated = null;
        String finalPassword = optionalPassword;
        if (finalPassword == null || finalPassword.trim().length() < 8) {
            byte[] pwBytes = new byte[6];
            RANDOM.nextBytes(pwBytes);
            generated = "NC-" + HexFormat.of().formatHex(pwBytes);
            finalPassword = generated;
        }
        AuthResult res = register(email, finalPassword, handle, roleClass, district);
        return new AgentRegisterResult(res.user(), res.token(), generated);
    }

    public void validatePublicEmail(String email) {
        if (email == null || email.isBlank() || email.length() > 160) {
            throw new IllegalArgumentException("Email inválido.");
        }
        String clean = email.trim().toLowerCase();
        if (clean.contains("+")) {
            throw new IllegalArgumentException("No se permiten alias con '+' en el email.");
        }
        if (clean.contains("..") || !STRICT_EMAIL_PATTERN.matcher(clean).matches()) {
            throw new IllegalArgumentException("Formato de email no permitido.");
        }
        String domain = clean.substring(clean.indexOf('@') + 1);
        if (isBlockedDomain(domain)) {
            throw new IllegalArgumentException("Dominio de email no permitido (usa un correo público real).");
        }
        String tld = domain.substring(domain.lastIndexOf('.') + 1);
        if (BLOCKED_TLDS.contains(tld)) {
            throw new IllegalArgumentException("No se permiten emails de dominios privados o locales.");
        }
    }

    public AuthResult register(String email, String password, String handle, String roleClass, String district) {
        validatePublicEmail(email);
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres.");
        }
        String cleanEmail = email.trim().toLowerCase();
        if (userRepository.findByEmail(cleanEmail).isPresent()) {
            throw new IllegalArgumentException("Ya existe un Edgerunner registrado con ese email.");
        }

        String cleanHandle = (handle == null || handle.isBlank())
                ? cleanEmail.substring(0, cleanEmail.indexOf('@'))
                : handle.trim();
        String cleanRole = (roleClass != null && VALID_ROLES.contains(roleClass)) ? roleClass : "Solo";
        String cleanDistrict = (district != null && VALID_DISTRICTS.contains(district)) ? district : "Watson";

        String now = Instant.now().toString();
        String hash = BCrypt.hashpw(password, BCrypt.gensalt(12));
        User user = new User(
                UUID.randomUUID().toString(),
                cleanEmail,
                hash,
                cleanHandle,
                cleanRole,
                cleanDistrict,
                1,
                0,
                now
        );
        userRepository.insert(user);

        // Create initial empty KYC record
        kycRepository.upsert(new KycProfile(
                user.id(), null, null, null, null, null, "Night City",
                null, "Combat Endurance", null, "PENDING", null, now
        ));

        String rawToken = createSession(user.id());
        return new AuthResult(user, rawToken);
    }

    public Optional<AuthResult> createMagicLinkSession(String email) {
        validatePublicEmail(email);
        String cleanEmail = email.trim().toLowerCase();
        return userRepository.findByEmail(cleanEmail)
                .map(user -> new AuthResult(user, createSession(user.id())));
    }

    public Optional<AgentOtpResult> requestAgentLoginCode(String email) {
        validatePublicEmail(email);
        String cleanEmail = email.trim().toLowerCase();
        return userRepository.findByEmail(cleanEmail).map(user -> {
            String code = String.format("%06d", RANDOM.nextInt(1_000_000));
            pendingOtps.put(cleanEmail, new PendingOtp(
                    user.id(),
                    sha256Hex(code),
                    Instant.now().plus(10, ChronoUnit.MINUTES),
                    0
            ));
            return new AgentOtpResult(user, code);
        });
    }

    public AuthResult verifyAgentLoginCode(String email, String code) {
        if (email == null || email.isBlank() || code == null || code.isBlank()) {
            throw new IllegalArgumentException("Email y código de 6 dígitos requeridos.");
        }
        String cleanEmail = email.trim().toLowerCase();
        String cleanCode = code.replaceAll("\\s+", "");
        PendingOtp pending = pendingOtps.get(cleanEmail);
        if (pending == null || Instant.now().isAfter(pending.expiresAt())) {
            pendingOtps.remove(cleanEmail);
            throw new SecurityException("Código expirado o inexistente. Solicita uno nuevo con request_login_code.");
        }
        if (pending.attempts() >= 5) {
            pendingOtps.remove(cleanEmail);
            throw new SecurityException("Demasiados intentos fallidos. Solicita un nuevo código.");
        }
        if (!pending.codeHash().equals(sha256Hex(cleanCode))) {
            int nextAttempts = pending.attempts() + 1;
            if (nextAttempts >= 5) {
                pendingOtps.remove(cleanEmail);
            } else {
                pendingOtps.put(cleanEmail, new PendingOtp(pending.userId(), pending.codeHash(), pending.expiresAt(), nextAttempts));
            }
            throw new SecurityException("Código incorrecto. Revisa tu correo e inténtalo de nuevo.");
        }
        pendingOtps.remove(cleanEmail);
        User user = userRepository.findById(pending.userId())
                .orElseThrow(() -> new SecurityException("Usuario no encontrado."));
        sessionRepository.deleteExpired();
        String rawToken = createSession(user.id());
        return new AuthResult(user, rawToken);
    }

    public AuthResult login(String email, String password) {
        if (email == null || password == null) {
            throw new IllegalArgumentException("Credenciales incompletas.");
        }
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new SecurityException("Credenciales inválidas."));

        if (!BCrypt.checkpw(password, user.passwordHash())) {
            throw new SecurityException("Credenciales inválidas.");
        }

        sessionRepository.deleteExpired();
        String rawToken = createSession(user.id());
        return new AuthResult(user, rawToken);
    }

    public Optional<User> resolveSession(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }
        String tokenHash = sha256Hex(rawToken);
        return sessionRepository.findValidUserId(tokenHash)
                .flatMap(userRepository::findById);
    }

    public void logout(String rawToken) {
        if (rawToken != null && !rawToken.isBlank()) {
            sessionRepository.delete(sha256Hex(rawToken));
        }
    }

    private String createSession(String userId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String tokenHash = sha256Hex(rawToken);
        Instant now = Instant.now();
        String expiresAt = now.plus(SESSION_DAYS, ChronoUnit.DAYS).toString();
        sessionRepository.insert(tokenHash, userId, expiresAt, now.toString());
        return rawToken;
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 unavailable", e);
        }
    }
}
