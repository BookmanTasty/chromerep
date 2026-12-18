package com.poketgym.rest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.poketgym.service.ImageCompressionWorker;
import com.poketgym.service.ShareCardService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.nio.file.Files;
import java.util.Map;

@Path("/api/cards")
public class ShareCardResource {

    @Inject
    ShareCardService shareCardService;

    @Inject
    ImageCompressionWorker imageCompressionWorker;

    @Inject
    ObjectMapper objectMapper;

    @GET
    @Path("/{token}/image")
    public Response getCardImage(@PathParam("token") String token) {
        var opt = shareCardService.findCard(token);
        if (opt.isEmpty()) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        var card = opt.get();
        if (shareCardService.isExpired(card)) {
            return Response.status(Response.Status.GONE).build();
        }
        String ref = card.imageDataUrl();
        if (ref == null || ref.isBlank()) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        if (ref.startsWith(ImageCompressionWorker.FILE_REF_PREFIX)) {
            java.nio.file.Path file = imageCompressionWorker.resolveStoredFile(ref);
            if (file == null || !Files.exists(file)) {
                return Response.status(Response.Status.NOT_FOUND).build();
            }
            try {
                byte[] bytes = Files.readAllBytes(file);
                return Response.ok(bytes, imageCompressionWorker.mimeTypeForRef(ref))
                        .header("Cache-Control", "public, max-age=3600")
                        .build();
            } catch (Exception e) {
                return Response.serverError().build();
            }
        }
        if (ref.startsWith("http://") || ref.startsWith("https://")) {
            return Response.temporaryRedirect(java.net.URI.create(ref)).build();
        }
        return Response.status(Response.Status.NOT_FOUND).build();
    }

    @GET
    @Path("/{token}/json")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getCardJson(@PathParam("token") String token) {
        var opt = shareCardService.findCard(token);
        if (opt.isEmpty()) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "Tarjeta no encontrada")).build();
        }
        var card = opt.get();
        if (shareCardService.isExpired(card)) {
            return Response.status(Response.Status.GONE)
                    .entity(Map.of("error", "Token caducado", "expiresAt", card.expiresAt())).build();
        }
        try {
            return Response.ok(Map.of(
                    "token", card.token(),
                    "title", card.title(),
                    "summaryText", card.summaryText() == null ? "" : card.summaryText(),
                    "hasImage", card.imageDataUrl() != null,
                    "expiresAt", card.expiresAt(),
                    "snapshot", objectMapper.readTree(card.snapshotJson())
            )).build();
        } catch (Exception e) {
            return Response.serverError().build();
        }
    }

    @GET
    @Path("/{token}")
    @Produces(MediaType.TEXT_HTML + ";charset=UTF-8")
    public Response getCardHtml(@PathParam("token") String token) {
        var opt = shareCardService.findCard(token);
        if (opt.isEmpty()) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(renderErrorPage("404 // ENLACE NO ENCONTRADO", "Esta tarjeta de Night City no existe."))
                    .build();
        }
        var card = opt.get();
        if (shareCardService.isExpired(card)) {
            return Response.status(Response.Status.GONE)
                    .entity(renderErrorPage("410 // TOKEN TEMPORAL CADUCADO", "Este enlace temporal expiró el " + escape(card.expiresAt()) + ". Pide a tu agente que genere un nuevo resumen."))
                    .build();
        }

        try {
            JsonNode snap = objectMapper.readTree(card.snapshotJson());
            String renderedImageUrl = (card.imageDataUrl() != null && !card.imageDataUrl().isBlank())
                    ? (card.imageDataUrl().startsWith(ImageCompressionWorker.FILE_REF_PREFIX)
                    ? "/api/cards/" + token + "/image"
                    : card.imageDataUrl())
                    : null;
            return Response.ok(renderCyberpunkCard(card.title(), card.summaryText(), renderedImageUrl, card.expiresAt(), snap)).build();
        } catch (Exception e) {
            return Response.serverError().entity(renderErrorPage("500 // ERROR", "No se pudo renderizar la tarjeta.")).build();
        }
    }

    private String renderCyberpunkCard(String title, String summaryText, String imageUrl, String expiresAt, JsonNode snap) {
        JsonNode user = snap.path("user");
        JsonNode sheet = snap.path("rpgSheet");
        JsonNode workout = snap.path("latestWorkout");
        JsonNode deltas = snap.path("exerciseDeltas");
        JsonNode bio = snap.path("latestMeasurement");
        JsonNode chrome = snap.path("cyberware");

        String handle = escape(user.path("handle").asText("Edgerunner"));
        String role = escape(user.path("roleClass").asText("Solo"));
        String district = escape(user.path("district").asText("Watson"));
        int cred = user.path("streetCred").asInt(1);
        int xp = user.path("xp").asInt(0);

        StringBuilder deltaRows = new StringBuilder();
        if (deltas.isArray() && !deltas.isEmpty()) {
            for (JsonNode d : deltas) {
                String name = escape(d.path("exerciseName").asText());
                int sets = d.path("sets").asInt();
                int reps = d.path("reps").asInt();
                String weightStr = d.path("weightKg").isNumber() ? formatNum(d.path("weightKg").asDouble()) + " kg" : "peso corporal";

                StringBuilder badges = new StringBuilder();
                if (d.path("firstTime").asBoolean(false)) {
                    badges.append("<span class='pill pill-new'>PRIMERA MARCA</span>");
                } else {
                    if (d.path("weightDeltaKg").isNumber()) {
                        double wd = d.path("weightDeltaKg").asDouble();
                        if (wd != 0) {
                            badges.append(String.format("<span class='pill %s'>%s%s kg</span>",
                                    wd > 0 ? "pill-up" : "pill-down", wd > 0 ? "+" : "", formatNum(wd)));
                        }
                    }
                    if (d.path("repsDelta").isNumber()) {
                        int rd = d.path("repsDelta").asInt();
                        if (rd != 0) {
                            badges.append(String.format("<span class='pill %s'>%s%d reps</span>",
                                    rd > 0 ? "pill-up" : "pill-down", rd > 0 ? "+" : "", rd));
                        }
                    }
                    if (badges.isEmpty()) {
                        badges.append("<span class='pill pill-eq'>= MISMA MARCA</span>");
                    }
                }

                deltaRows.append(String.format("""
                        <div class="lift-row">
                          <div>
                            <div class="lift-name">%s</div>
                            <div class="lift-meta">%d×%d · %s</div>
                          </div>
                          <div class="pill-group">%s</div>
                        </div>
                        """, name, sets, reps, weightStr, badges));
            }
        } else {
            deltaRows.append("<p class='muted'>Sin entrenamientos registrados en este snapshot.</p>");
        }

        StringBuilder chromeHtml = new StringBuilder();
        if (chrome.isArray()) {
            for (JsonNode c : chrome) {
                chromeHtml.append("<span class='chip'>").append(escape(c.path("name").asText())).append("</span>");
            }
        }

        String volDeltaBadge = "";
        if (snap.path("sessionVolumeDeltaKg").isNumber()) {
            double vd = snap.path("sessionVolumeDeltaKg").asDouble();
            volDeltaBadge = String.format("<span class='pill %s'>%s%s kg vol vs anterior</span>",
                    vd >= 0 ? "pill-up" : "pill-down", vd >= 0 ? "+" : "", formatNum(vd));
        }

        String imageBlock = (imageUrl != null && !imageUrl.isBlank())
                ? "<div class='avatar-wrap'><img src=\"" + escapeAttr(imageUrl) + "\" alt='Avatar de " + handle + "'/></div>"
                : "<div class='avatar-placeholder'><span>EDGERUNNER // " + handle + "</span><small>Sin imagen adjunta</small></div>";

        String summaryBlock = (summaryText != null && !summaryText.isBlank())
                ? "<p class='narrative'>" + escape(summaryText) + "</p>"
                : (workout.isObject() && !workout.path("storyNarrative").asText("").isBlank()
                ? "<p class='narrative'>" + escape(workout.path("storyNarrative").asText()) + "</p>" : "");

        String bioLine = bio.isObject()
                ? String.format("Peso: <b>%s kg</b> · IMC: <b>%s</b> · Abdomen: <b>%s cm</b>",
                bio.path("weightKg").isNumber() ? formatNum(bio.path("weightKg").asDouble()) : "--",
                bio.path("bmi").isNumber() ? formatNum(bio.path("bmi").asDouble()) : "--",
                bio.path("abdomenCm").isNumber() ? formatNum(bio.path("abdomenCm").asDouble()) : "--")
                : "Sin escaneo de Biomonitor";

        return """
                <!doctype html>
                <html lang="es">
                <head>
                  <meta charset="utf-8"/>
                  <meta name="viewport" content="width=device-width,initial-scale=1"/>
                  <title>%s // CHROMEREP NIGHT CITY</title>
                  <link href="https://fonts.googleapis.com/css2?family=Rajdhani:wght@700&family=Chakra+Petch:wght@400;700&family=JetBrains+Mono:wght@500;700&display=swap" rel="stylesheet"/>
                  <style>
                    *{box-sizing:border-box}
                    body{margin:0;padding:18px;background:#08080c;color:#f5f5fa;font-family:'Chakra Petch',system-ui,sans-serif;
                      background-image:radial-gradient(circle at 15%% 10%%,rgba(255,42,75,.16),transparent 38%%),radial-gradient(circle at 85%% 12%%,rgba(0,240,255,.10),transparent 38%%)}
                    .wrap{max-width:460px;margin:0 auto;display:grid;gap:16px}
                    .brand{display:flex;align-items:center;justify-content:space-between;gap:8px}
                    .brand-l{display:flex;align-items:center;gap:8px;font-family:'Rajdhani',sans-serif;font-size:22px;font-weight:700;letter-spacing:.08em}
                    .brand-l b{color:#ff2a4b}
                    .badge-pub{font-family:'JetBrains Mono',monospace;font-size:11px;font-weight:700;padding:4px 10px;border-radius:999px;background:#002B2E;border:1px solid #00f0ff;color:#00f0ff}
                    .card{background:#111119;border:1px solid #54000F;padding:18px;clip-path:polygon(0 0,calc(100%% - 14px) 0,100%% 14px,100%% 100%%,14px 100%%,0 calc(100%% - 14px));box-shadow:0 0 22px rgba(255,42,75,.12)}
                    .card-cyan{border-color:#004F54;box-shadow:0 0 20px rgba(0,240,255,.08)}
                    .mono{font-family:'JetBrains Mono',ui-monospace,monospace}
                    .top{display:flex;flex-direction:column;align-items:center;text-align:center;gap:12px}
                    .avatar-wrap{width:168px;height:168px;border-radius:4px;overflow:hidden;border:2px solid #00f0ff;box-shadow:0 0 16px rgba(0,240,255,.3)}
                    .avatar-wrap img{width:100%%;height:100%%;object-fit:cover;display:block}
                    .avatar-placeholder{width:168px;height:168px;border:1px dashed #00f0ff;border-radius:4px;display:flex;flex-direction:column;align-items:center;justify-content:center;color:#00f0ff;font-family:'JetBrains Mono',monospace;gap:6px;background:#181824}
                    .tag{color:#00f0ff;font-size:11px;letter-spacing:.1em;text-transform:uppercase;font-weight:700}
                    h1{margin:2px 0 0;font-family:'Rajdhani',sans-serif;font-size:30px;line-height:1.05;letter-spacing:.04em}
                    .kpis{display:flex;flex-wrap:wrap;justify-content:center;gap:6px;margin-top:6px}
                    .kpi{padding:4px 8px;border-radius:2px;border:1px solid #2a1b24;background:#181824;font-size:11px;font-weight:700}
                    .kpi-y{background:#2A2700;border-color:#fcee0a;color:#fcee0a}
                    .kpi-r{background:#2C0005;border-color:#ff2a4b;color:#ff2a4b}
                    .narrative{border-left:3px solid #00f0ff;padding-left:12px;color:#d6d6e2;line-height:1.5;font-size:13px;margin:10px 0 0;text-align:left;width:100%%}
                    .stats{display:grid;grid-template-columns:repeat(5,1fr);gap:6px;margin-top:12px}
                    .stat{background:#181824;border:1px solid #2a1b24;border-radius:3px;padding:7px 4px;text-align:center}
                    .stat small{display:block;color:#8a8a9e;font-size:10px}
                    .stat b{font-size:16px}
                    .lift-row{display:flex;justify-content:space-between;align-items:center;gap:8px;padding:10px 12px;background:#181824;border:1px solid #2a1b24;border-radius:4px;margin-top:8px;flex-wrap:wrap}
                    .lift-name{font-weight:700;font-size:13px}
                    .lift-meta{font-family:'JetBrains Mono',monospace;font-size:11px;color:#8a8a9e;margin-top:2px}
                    .pill-group{display:flex;gap:5px;flex-wrap:wrap}
                    .pill{font-family:'JetBrains Mono',monospace;font-size:11px;font-weight:700;padding:3px 7px;border-radius:2px;border:1px solid}
                    .pill-up{color:#00f0ff;border-color:#00f0ff;background:#002B2E}
                    .pill-down{color:#ff2a4b;border-color:#ff2a4b;background:#2C0005}
                    .pill-new{color:#fcee0a;border-color:#fcee0a;background:#2A2700}
                    .pill-eq{color:#8a8a9e;border-color:#2a1b24}
                    .chips{display:flex;flex-wrap:wrap;gap:6px;margin-top:10px}
                    .chip{font-family:'JetBrains Mono',monospace;font-size:11px;padding:4px 8px;border-radius:2px;border:1px solid #54000F;background:#2C0005;color:#FFB3B3}
                    .muted{color:#8a8a9e;font-size:12px}
                    .footer{text-align:center;color:#8a8a9e;font-size:11px;padding-bottom:12px}
                  </style>
                </head>
                <body>
                  <div class="wrap">
                    <div class="brand">
                      <div class="brand-l">
                        <svg viewBox="-80 -44 160 88" width="32" height="18" aria-hidden="true">
                          <polygon points="-74,-22 -58,-38 -42,-38 -42,-24 -52,-14 -52,14 -42,24 -42,38 -58,38 -74,22" fill="#f5f5fa"/>
                          <polygon points="74,-22 58,-38 42,-38 42,-24 52,-14 52,14 42,24 42,38 58,38 74,22" fill="#f5f5fa"/>
                          <polygon points="-28,-30 28,-30 40,-12 40,12 28,30 -28,30 -40,12 -40,-12" fill="none" stroke="#f5f5fa" stroke-width="6"/>
                          <polygon points="-38,-4 -12,-4 -4,-16 8,16 16,-4 38,-4 38,4 18,4 8,28 -4,-4 -10,4 -38,4" fill="#f5f5fa"/>
                          <polygon points="18,-38 30,-38 14,-22 2,-22" fill="#ff2a4b"/>
                        </svg>
                        <span>CHROME<b>REP</b></span>
                      </div>
                      <span class="badge-pub">DOSSIER PÚBLICO</span>
                    </div>
                    <div class="card">
                      <div class="top">
                        %s
                        <div style="width:100%%">
                          <div class="tag mono">NIGHT CITY DOSSIER // %s · %s</div>
                          <h1>%s</h1>
                          <div class="muted mono">%s</div>
                          <div class="kpis mono">
                            <span class="kpi kpi-y">STREET CRED LV.%d (%d XP)</span>
                            <span class="kpi kpi-r">HP %d</span>
                            <span class="kpi">HUM %d/%d</span>
                            <span class="kpi kpi-y">€$ %d</span>
                          </div>
                          %s
                        </div>
                      </div>
                    </div>

                    <div class="card card-cyan">
                      <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px">
                        <div class="tag mono">PROGRESIÓN DE CARGAS (+KG / +REPS VS ANTERIOR)</div>
                        %s
                      </div>
                      %s
                    </div>

                    <div class="card">
                      <div class="tag mono">FICHA CYBERPUNK RED // %s (RANK %d)</div>
                      <div class="stats mono">
                        <div class="stat"><small>INT</small><b>%d</b></div>
                        <div class="stat"><small>REF</small><b>%d</b></div>
                        <div class="stat"><small>DEX</small><b>%d</b></div>
                        <div class="stat"><small>TECH</small><b>%d</b></div>
                        <div class="stat"><small>COOL</small><b>%d</b></div>
                        <div class="stat"><small>WILL</small><b>%d</b></div>
                        <div class="stat"><small>LUCK</small><b>%d</b></div>
                        <div class="stat"><small>MOVE</small><b>%d</b></div>
                        <div class="stat"><small>BODY</small><b>%d</b></div>
                        <div class="stat"><small>EMP</small><b>%d</b></div>
                      </div>
                      <div style="margin-top:14px" class="muted mono">BIOMONITOR: %s</div>
                      <div class="chips">%s</div>
                    </div>

                    <div class="footer mono">
                      ENLACE TEMPORAL SEGURO · CADUCA: %s · CHROMEREP NIGHT CITY NET
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(
                escape(title),
                imageBlock,
                role, district,
                handle,
                escape(title),
                cred, xp,
                sheet.path("maxHp").asInt(40),
                sheet.path("humanity").asInt(60), sheet.path("maxHumanity").asInt(60),
                sheet.path("eddies").asInt(500),
                summaryBlock,
                volDeltaBadge,
                deltaRows,
                escape(sheet.path("roleAbility").asText("Combat Awareness")),
                sheet.path("roleRank").asInt(4),
                sheet.path("intStat").asInt(6),
                sheet.path("refStat").asInt(6),
                sheet.path("dexStat").asInt(6),
                sheet.path("techStat").asInt(5),
                sheet.path("coolStat").asInt(6),
                sheet.path("willStat").asInt(6),
                sheet.path("luckStat").asInt(6),
                sheet.path("moveStat").asInt(6),
                sheet.path("bodyStat").asInt(6),
                sheet.path("effectiveEmp").asInt(6),
                bioLine,
                chromeHtml,
                escape(expiresAt)
        );
    }

    private String renderErrorPage(String heading, String message) {
        return """
                <!doctype html><html lang="es"><head><meta charset="utf-8"/><meta name="viewport" content="width=device-width,initial-scale=1"/>
                <title>%s</title>
                <style>body{background:#08080c;color:#f2f2f7;font-family:monospace;display:flex;align-items:center;justify-content:center;min-height:100vh;padding:20px}
                .box{max-width:480px;border:1px solid #ff2a4b;padding:24px;background:#111119}h1{color:#ff2a4b;margin-top:0}</style>
                </head><body><div class="box"><h1>%s</h1><p>%s</p></div></body></html>
                """.formatted(escape(heading), escape(heading), escape(message));
    }

    private String formatNum(double d) {
        return d == Math.floor(d) ? String.valueOf((int) d) : String.valueOf(d);
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private String escapeAttr(String s) {
        return escape(s).replace("'", "&#39;");
    }
}
