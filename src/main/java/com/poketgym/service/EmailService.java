package com.poketgym.service;

import com.poketgym.model.User;
import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@ApplicationScoped
public class EmailService {

    private static final Logger LOG = Logger.getLogger(EmailService.class);
    private static final int RECIPIENT_COOLDOWN_MINUTES = 15;

    @ConfigProperty(name = "poketgym.mail.enabled", defaultValue = "true")
    boolean mailEnabled;

    @ConfigProperty(name = "poketgym.mail.max-per-hour", defaultValue = "30")
    int maxEmailsPerHour;

    @ConfigProperty(name = "poketgym.public-url", defaultValue = "https://chromerep.bookmantasty.top")
    String publicBaseUrl;

    @Inject
    Mailer mailer;

    private final Deque<Instant> recentSendTimestamps = new ConcurrentLinkedDeque<>();
    private final Map<String, Instant> recipientLastSent = new ConcurrentHashMap<>();

    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "chromerep-mail-worker");
        t.setDaemon(true);
        return t;
    });

    private synchronized boolean allowSend(String recipient, int cooldownSeconds) {
        Instant now = Instant.now();
        Instant oneHourAgo = now.minus(1, ChronoUnit.HOURS);
        while (!recentSendTimestamps.isEmpty() && recentSendTimestamps.peekFirst().isBefore(oneHourAgo)) {
            recentSendTimestamps.pollFirst();
        }
        if (recentSendTimestamps.size() >= maxEmailsPerHour) {
            LOG.warnf("Global email rate limit reached (%d/hour); skipping email to %s", maxEmailsPerHour, recipient);
            return false;
        }
        String key = recipient.trim().toLowerCase();
        Instant last = recipientLastSent.get(key);
        if (last != null && last.isAfter(now.minus(cooldownSeconds, ChronoUnit.SECONDS))) {
            LOG.warnf("Recipient cooldown active for %s; skipping duplicate email.", key);
            return false;
        }
        recentSendTimestamps.addLast(now);
        recipientLastSent.put(key, now);
        return true;
    }

    public void sendMagicLinkEmailAsync(User user, String magicLoginUrl) {
        if (!mailEnabled || user == null || user.email() == null || !user.email().contains("@")) {
            return;
        }
        if (!allowSend(user.email(), 60)) {
            return;
        }
        executor.submit(() -> {
            try {
                String base = publicBaseUrl.endsWith("/")
                        ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                        : publicBaseUrl;
                String logoUrl = base + "/logo-chromerep.jpg";

                String textBody = """
                        Hola %s,

                        Aquí tienes tu Magic Link de acceso directo a ChromeRep (Night City Biomonitor):
                        %s

                        Si no solicitaste este acceso, puedes ignorar este correo.
                        — CHROMEREP // %s
                        """.formatted(user.handle(), magicLoginUrl, base);

                String htmlBody = """
                        <!doctype html>
                        <html lang="es">
                        <body style="margin:0;padding:24px;background:#08080c;color:#f5f5fa;font-family:Arial,Helvetica,sans-serif;">
                          <div style="max-width:540px;margin:0 auto;background:#111119;border:1px solid #00f0ff;padding:24px;">
                            <div style="text-align:center;margin-bottom:18px;">
                              <img src="%s" alt="ChromeRep" width="180" style="border-radius:4px;border:1px solid #2a1b24;display:inline-block;"/>
                            </div>
                            <p style="font-family:monospace;color:#00f0ff;font-size:11px;letter-spacing:2px;text-transform:uppercase;margin:0 0 6px;">
                              NIGHT CITY NET // ENLACE DE ACCESO DIRECTO
                            </p>
                            <h1 style="margin:0 0 12px;font-size:22px;color:#ffffff;">Tu Magic Link, %s</h1>
                            <p style="color:#d6d6e2;font-size:14px;line-height:1.6;margin:0 0 16px;">
                              Haz clic en el botón para abrir tu HUD de ChromeRep sin escribir contraseña:
                            </p>
                            <p style="margin:22px 0;text-align:center;">
                              <a href="%s" style="display:inline-block;background:#ff2a4b;color:#08080c;font-weight:bold;text-decoration:none;padding:12px 24px;border-radius:4px;font-family:monospace;letter-spacing:1px;">
                                ENTRAR A NIGHT CITY (1 CLIC)
                              </a>
                            </p>
                            <p style="color:#8a8a9e;font-size:11px;text-align:center;margin:16px 0 0;font-family:monospace;">
                              Si no solicitaste este enlace, ignora este mensaje · %s
                            </p>
                          </div>
                        </body>
                        </html>
                        """.formatted(logoUrl, escape(user.handle()), magicLoginUrl, base);

                Mail mail = Mail.withHtml(user.email(), "Tu Magic Link de acceso — ChromeRep", htmlBody)
                        .setText(textBody)
                        .addHeader("List-Unsubscribe", "<mailto:noreply@bookmantasty.top?subject=unsubscribe>");
                mailer.send(mail);
                LOG.infof("Magic link email sent to %s (%s)", user.email(), user.handle());
            } catch (Exception e) {
                LOG.warnf(e, "Failed to send magic link email to %s", user.email());
            }
        });
    }

    public void sendLoginCodeEmailAsync(User user, String code) {
        if (!mailEnabled || user == null || user.email() == null || !user.email().contains("@")) {
            return;
        }
        if (!allowSend(user.email(), 60)) {
            return;
        }
        executor.submit(() -> {
            try {
                String base = publicBaseUrl.endsWith("/")
                        ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                        : publicBaseUrl;
                String logoUrl = base + "/logo-chromerep.jpg";
                String spacedCode = code.length() == 6 ? code.substring(0, 3) + " " + code.substring(3) : code;

                String textBody = """
                        Hola %s,

                        Tu código de acceso de 6 dígitos para vincular tu agente IA con ChromeRep es:
                        %s

                        Válido durante 10 minutos (1 solo uso). Dáselo a tu agente (Meta Muse, Claude, Cursor) para conectar tu cuenta sin contraseña.
                        — CHROMEREP // %s
                        """.formatted(user.handle(), spacedCode, base);

                String htmlBody = """
                        <!doctype html>
                        <html lang="es">
                        <body style="margin:0;padding:24px;background:#08080c;color:#f5f5fa;font-family:Arial,Helvetica,sans-serif;">
                          <div style="max-width:540px;margin:0 auto;background:#111119;border:1px solid #00f0ff;padding:24px;">
                            <div style="text-align:center;margin-bottom:18px;">
                              <img src="%s" alt="ChromeRep" width="180" style="border-radius:4px;border:1px solid #2a1b24;display:inline-block;"/>
                            </div>
                            <p style="font-family:monospace;color:#00f0ff;font-size:11px;letter-spacing:2px;text-transform:uppercase;margin:0 0 6px;">
                              NIGHT CITY NET // CÓDIGO DE VINCULACIÓN DE AGENTE
                            </p>
                            <h1 style="margin:0 0 12px;font-size:22px;color:#ffffff;">Hola, %s</h1>
                            <p style="color:#d6d6e2;font-size:14px;line-height:1.6;margin:0 0 16px;">
                              Comparte este código de 6 dígitos en el chat con tu agente IA (Meta Muse, Claude, Cursor o Antigravity) para vincular tu cuenta de ChromeRep:
                            </p>
                            <div style="margin:20px 0;text-align:center;background:#08080c;border:1px solid #ff2a4b;padding:18px;border-radius:4px;">
                              <span style="font-family:monospace;font-size:32px;font-weight:bold;letter-spacing:8px;color:#fcee0a;">%s</span>
                            </div>
                            <p style="color:#8a8a9e;font-size:11px;text-align:center;margin:16px 0 0;font-family:monospace;">
                              Válido por 10 minutos · 1 solo uso · %s
                            </p>
                          </div>
                        </body>
                        </html>
                        """.formatted(logoUrl, escape(user.handle()), escape(spacedCode), base);

                Mail mail = Mail.withHtml(user.email(), "Tu código de acceso ChromeRep: " + code, htmlBody)
                        .setText(textBody)
                        .addHeader("List-Unsubscribe", "<mailto:noreply@bookmantasty.top?subject=unsubscribe>");
                mailer.send(mail);
                LOG.infof("Agent OTP code email sent to %s (%s)", user.email(), user.handle());
            } catch (Exception e) {
                LOG.warnf(e, "Failed to send agent OTP email to %s", user.email());
            }
        });
    }

    public void sendWelcomeEmailAsync(User user, String roleAbility, String magicLoginUrl, String temporaryPassword) {
        if (!mailEnabled || user == null || user.email() == null || !user.email().contains("@")) {
            return;
        }
        if (!allowSend(user.email(), RECIPIENT_COOLDOWN_MINUTES * 60)) {
            return;
        }
        executor.submit(() -> {
            try {
                String base = publicBaseUrl.endsWith("/")
                        ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                        : publicBaseUrl;
                String logoUrl = base + "/logo-chromerep.jpg";
                String ctaUrl = (magicLoginUrl != null && !magicLoginUrl.isBlank()) ? magicLoginUrl : base;

                String textBody = """
                        Hola %s,

                        ¡Bienvenido a Night City! Tu ficha de ChromeRep ya está activa:
                        - Rol: %s (%s)
                        - Distrito: %s

                        Abre tu panel HUD en 1 clic aquí:
                        %s
                        %s
                        — CHROMEREP // NIGHT CITY BIOMONITOR
                        %s
                        """.formatted(
                        user.handle(),
                        user.roleClass(),
                        roleAbility == null ? "Edgerunner" : roleAbility,
                        user.district(),
                        ctaUrl,
                        temporaryPassword != null
                                ? "\nContraseña temporal (si entras manual): " + temporaryPassword + "\n"
                                : "",
                        base
                );

                String tempPwHtml = temporaryPassword != null
                        ? "<p style=\"font-family:monospace;font-size:12px;color:#fcee0a;background:#2A2700;border:1px solid #fcee0a;padding:8px 12px;\">Contraseña temporal web: <b>"
                        + escape(temporaryPassword) + "</b></p>"
                        : "";

                String htmlBody = """
                        <!doctype html>
                        <html lang="es">
                        <body style="margin:0;padding:24px;background:#08080c;color:#f5f5fa;font-family:Arial,Helvetica,sans-serif;">
                          <div style="max-width:540px;margin:0 auto;background:#111119;border:1px solid #54000F;padding:24px;">
                            <div style="text-align:center;margin-bottom:18px;">
                              <img src="%s" alt="ChromeRep" width="180" style="border-radius:4px;border:1px solid #2a1b24;display:inline-block;"/>
                            </div>
                            <p style="font-family:monospace;color:#00f0ff;font-size:11px;letter-spacing:2px;text-transform:uppercase;margin:0 0 6px;">
                              NIGHT CITY BIOMONITOR // REGISTRO CONFIRMADO
                            </p>
                            <h1 style="margin:0 0 12px;font-size:24px;color:#ffffff;">Bienvenido a Night City, %s</h1>
                            <p style="color:#d6d6e2;font-size:14px;line-height:1.6;margin:0 0 14px;">
                              Tu ficha de Edgerunner está activa como <b style="color:#ff2a4b;">%s</b> (%s) en el sector <b style="color:#00f0ff;">%s</b>.
                              Cada entrenamiento que registres con tu agente actualizará tus 10 STATs, tu Biomonitor y tu historia.
                            </p>
                            %s
                            <p style="margin:22px 0;text-align:center;">
                              <a href="%s" style="display:inline-block;background:#ff2a4b;color:#08080c;font-weight:bold;text-decoration:none;padding:12px 24px;border-radius:4px;font-family:monospace;letter-spacing:1px;">
                                ABRIR MI HUD DE CHROMEREP
                              </a>
                            </p>
                            <p style="color:#8a8a9e;font-size:11px;text-align:center;margin:16px 0 0;font-family:monospace;">
                              CHROMEREP · %s
                            </p>
                          </div>
                        </body>
                        </html>
                        """.formatted(
                        logoUrl,
                        escape(user.handle()),
                        escape(user.roleClass()),
                        escape(roleAbility == null ? "Edgerunner" : roleAbility),
                        escape(user.district()),
                        tempPwHtml,
                        ctaUrl,
                        base
                );

                Mail mail = Mail.withHtml(user.email(), "Bienvenido a Night City, " + user.handle() + " — ChromeRep", htmlBody)
                        .setText(textBody)
                        .addHeader("List-Unsubscribe", "<mailto:noreply@bookmantasty.top?subject=unsubscribe>");
                mailer.send(mail);
                LOG.infof("Welcome email sent to %s (%s)", user.email(), user.handle());
            } catch (Exception e) {
                LOG.warnf(e, "Failed to send welcome email to %s", user.email());
            }
        });
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    @PreDestroy
    void shutdown() {
        executor.shutdown();
    }
}
