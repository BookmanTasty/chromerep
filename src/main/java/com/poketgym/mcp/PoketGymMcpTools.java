package com.poketgym.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.poketgym.config.McpHttpAuthFilter;
import com.poketgym.model.BodyMeasurement;
import com.poketgym.model.User;
import com.poketgym.service.*;
import io.quarkiverse.mcp.server.*;
import io.quarkus.vertx.http.runtime.CurrentVertxRequest;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class PoketGymMcpTools {

    @ConfigProperty(name = "poketgym.public-url", defaultValue = "https://chromerep.bookmantasty.top")
    String publicBaseUrl;

    @Inject
    AuthService authService;

    @Inject
    McpKeyService mcpKeyService;

    @Inject
    KycService kycService;

    @Inject
    WorkoutService workoutService;

    @Inject
    MeasurementService measurementService;

    @Inject
    ExerciseService exerciseService;

    @Inject
    RpgService rpgService;

    @Inject
    AvatarService avatarService;

    @Inject
    CyberpunkRulesService rulesService;

    @Inject
    ShareCardService shareCardService;

    @Inject
    EmailService emailService;

    @Inject
    ProgressReportService progressReportService;

    @Inject
    CurrentVertxRequest currentVertxRequest;

    @Inject
    ObjectMapper objectMapper;

    // =========================================================================
    // PUBLIC ONBOARDING & RULES TOOLS (No API Key required)
    // =========================================================================

    @Tool(name = "welcome_to_night_city", description = "Bienvenida oficial a ChromeRep (Night City, 2045). Devuelve los 10 Roles oficiales de Cyberpunk RED con sus Role Abilities, los 6 Distritos de Night City, ejemplos reales de comandos para el usuario y cómo registrarse o reconectarse sin contraseña.")
    public String welcomeToNightCity() {
        return toJson(Map.of(
                "brand", "CHROMEREP // NIGHT CITY BIOMONITOR (2045)",
                "webUrl", publicBaseUrl,
                "welcomePitch", "Bienvenido a Night City, choom. En ChromeRep cada entrenamiento real escribe un capítulo de tu historia, sube tus 10 STATs de Cyberpunk RED, desbloquea Cyberware y evoluciona tu avatar.",
                "roles", rulesService.getRulesSection("roles"),
                "districts", rulesService.getRulesSection("districts"),
                "chatExamples", List.of(
                        "Registrar entreno: 'Hoy hice press banca 4x10 80kg, jalón al pecho 4x12 55kg y curl 3x12 30kg en Watson.'",
                        "Importar días anteriores: 'Sube mis entrenos y pesos de esta semana a ChromeRep, del más antiguo al más reciente.'",
                        "Biomonitor (peso y medidas): 'Hoy pesé 79.5 kg, abdomen 88 cm, pecho 103 cm y brazo 36.5 cm. Regístralo y dime mis deltas.'",
                        "Reporte de progreso y PRs: 'Dame mi reporte completo de ChromeRep con mis PRs, 1RM estimado y evolución corporal.'",
                        "Avatar + tarjeta compartible: 'Actualiza mi avatar Cyberpunk (te autorizo a usar mi foto de referencia), genera la imagen y publícamela en una tarjeta compartible.'"
                ),
                "nextStep", "Si eres nuevo: elige tu Rol, Distrito, Handle (alias) y email real para registrarte sin contraseña con `register_edgerunner`. Si ya tienes cuenta: dime tu email para enviarte un código de 6 dígitos con `request_login_code` y vincularla con `verify_login_code`."
        ));
    }

    @Tool(name = "get_cyberpunk_rules", description = "Devuelve las reglas oficiales de Cyberpunk RED (10 Roles y Role Abilities, 10 STATs, fórmulas de HP/Death Save/Humanidad, 8 categorías de Cyberware y distritos de Night City 2045). Úsalo para dirigir la campaña con fidelidad.")
    public String getCyberpunkRules(
            @ToolArg(description = "Sección a consultar: all, roles, stats, cyberware, districts", defaultValue = "all") String section
    ) {
        return toJson(Map.of(
                "section", section == null ? "all" : section,
                "rules", rulesService.getRulesSection(section),
                "gmHint", "Usa estas reglas oficiales para asignar Role Abilities, ajustar los 10 STATs y calcular costes de Humanidad al otorgar Cyberware."
        ));
    }

    @Tool(name = "register_edgerunner", description = "Auto-registro sin fricción de un nuevo usuario en ChromeRep desde el agente. La contraseña es OPCIONAL (si no se envía, el servidor genera una segura automáticamente). Crea cuenta, ficha RPG Cyberpunk RED, avatar inicial, vincula esta sesión MCP y devuelve `mcpApiKey` (pgym_...) + `magicLoginUrl` para entrar en la web en 1 clic.")
    public String registerEdgerunner(
            McpConnection connection,
            @ToolArg(description = "Email del usuario") String email,
            @ToolArg(description = "Alias / Handle de Edgerunner en Night City (ej. V_Silverhand)") String handle,
            @ToolArg(description = "Rol oficial Cyberpunk RED: Solo, Netrunner, Tech, Medtech, Rockerboy, Media, Exec, Lawman, Fixer, Nomad", defaultValue = "Solo") String roleClass,
            @ToolArg(description = "Distrito inicial: Watson, Westbrook, Heywood, Santo Domingo, Pacifica, City Center", defaultValue = "Watson") String district,
            @ToolArg(description = "Contraseña opcional (mínimo 8 caracteres; si se omite, se genera una temporal automáticamente)", required = false) String password
    ) {
        try {
            var res = authService.registerFromAgent(email, password, handle, roleClass, district);
            User user = res.user();
            var sheet = rpgService.ensureSheet(user);
            avatarService.ensureProfile(user);
            var createdKey = mcpKeyService.createKey(user.id(), "Auto-registro MCP");
            if (connection != null) {
                mcpKeyService.bindConnection(connection.id(), user.id());
            }

            String base = publicBaseUrl.endsWith("/") ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1) : publicBaseUrl;
            String magicLoginUrl = base + "/?magic=" + res.webSessionToken();
            emailService.sendWelcomeEmailAsync(user, sheet.roleAbility(), magicLoginUrl, null);

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("status", "REGISTERED_AND_AUTHENTICATED");
            out.put("welcomeMessage", String.format(
                    "¡Bienvenido a Night City, %s! Has entrado en %s como %s (Role Ability: %s Rank %d). Tu Biomonitor y tu ficha de 10 STATs están activos.",
                    user.handle(), user.district(), user.roleClass(), sheet.roleAbility(), sheet.roleRank()
            ));
            out.put("user", user.toView());
            out.put("rpgSheet", sheet);
            out.put("mcpApiKey", createdKey.rawApiKey());
            out.put("authenticatedMcpUrl", base + "/mcp?apiKey=" + createdKey.rawApiKey());
            out.put("authHeader", "Authorization: Bearer " + createdKey.rawApiKey());
            out.put("magicLoginUrl", magicLoginUrl);
            out.put("sessionBound", true);
            out.put("gmHint", "Dale la bienvenida en personaje de Night City y entrégale su `magicLoginUrl` para abrir su HUD web en 1 clic sin contraseña. IMPORTANTE PARA NO PEDIR OTP CADA DÍA: guarda `mcpApiKey` en tu skill/conector persistente de ChromeRep (usando `authHeader` o `authenticatedMcpUrl`). Luego pídele su peso/altura, objetivo físico y apariencia deseada para su primer avatar.");
            return toJson(out);
        } catch (Exception e) {
            throw new ToolCallException("Error en registro: " + e.getMessage());
        }
    }

    @Tool(name = "login_edgerunner", description = "Inicia sesión con email y password de un usuario existente en ChromeRep, vincula automáticamente esta sesión MCP y devuelve una mcpApiKey para reutilizar.")
    public String loginEdgerunner(
            McpConnection connection,
            @ToolArg(description = "Email registrado") String email,
            @ToolArg(description = "Contraseña") String password
    ) {
        try {
            var res = authService.login(email, password);
            User user = res.user();
            var createdKey = mcpKeyService.createKey(user.id(), "Sesión MCP");
            if (connection != null) {
                mcpKeyService.bindConnection(connection.id(), user.id());
            }

            return toJson(Map.of(
                    "status", "AUTHENTICATED",
                    "user", user.toView(),
                    "mcpApiKey", createdKey.rawApiKey(),
                    "sessionBound", true,
                    "gmHint", "Sesión vinculada. Llama a get_edgerunner_dossier para revisar sus stats, Gigs activos, últimos entrenos y continuar la historia en Night City."
            ));
        } catch (Exception e) {
            throw new ToolCallException("Error en login: " + e.getMessage());
        }
    }

    @Tool(name = "request_login_code", description = "Inicia el acceso SIN CONTRASEÑA para un usuario que ya tiene cuenta en ChromeRep (por ejemplo, registrado en la web por Magic Link o reconectando en un chat nuevo). Envía un código OTP de 6 dígitos a su correo electrónico (válido 10 min, 1 solo uso). Después pide al usuario ese código y llama a `verify_login_code`.")
    public String requestLoginCode(
            @ToolArg(description = "Email registrado del usuario en ChromeRep") String email
    ) {
        try {
            authService.requestAgentLoginCode(email).ifPresent(otp ->
                    emailService.sendLoginCodeEmailAsync(otp.user(), otp.code())
            );
            return toJson(Map.of(
                    "codeSent", true,
                    "expiresInMinutes", 10,
                    "message", "Si ese correo está registrado en Night City, acabamos de enviar un código de 6 dígitos.",
                    "nextStep", "Pide al usuario que revise su correo (o Spam) y te escriba el código de 6 dígitos; luego llama a `verify_login_code(email, code)`."
            ));
        } catch (Exception e) {
            throw new ToolCallException("Error solicitando código: " + e.getMessage());
        }
    }

    @Tool(name = "verify_login_code", description = "Verifica el código de 6 dígitos enviado por `request_login_code`, vincula automáticamente esta sesión MCP sin contraseña y devuelve una `mcpApiKey` (pgym_...) persistente + un Magic Link para la web.")
    public String verifyLoginCode(
            McpConnection connection,
            @ToolArg(description = "Email registrado del usuario") String email,
            @ToolArg(description = "Código de 6 dígitos recibido en el correo") String code
    ) {
        try {
            var res = authService.verifyAgentLoginCode(email, code);
            User user = res.user();
            var createdKey = mcpKeyService.createKey(user.id(), "Sesión MCP (OTP)");
            if (connection != null) {
                mcpKeyService.bindConnection(connection.id(), user.id());
            }
            String base = publicBaseUrl.endsWith("/") ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1) : publicBaseUrl;
            String magicLoginUrl = base + "/?magic=" + res.token();

            return toJson(Map.of(
                    "status", "AUTHENTICATED",
                    "user", user.toView(),
                    "mcpApiKey", createdKey.rawApiKey(),
                    "authenticatedMcpUrl", base + "/mcp?apiKey=" + createdKey.rawApiKey(),
                    "authHeader", "Authorization: Bearer " + createdKey.rawApiKey(),
                    "magicLoginUrl", magicLoginUrl,
                    "sessionBound", true,
                    "gmHint", "Cuenta vinculada por código de 6 dígitos sin contraseña. IMPORTANTE PARA NO VOLVER A PEDIR OTP: guarda `mcpApiKey` en tu skill/conector de ChromeRep (header `Authorization: Bearer <mcpApiKey>` o URL `authenticatedMcpUrl`) para que futuros chats entren autenticados automáticamente. Ahora llama a `get_edgerunner_dossier`."
            ));
        } catch (Exception e) {
            throw new ToolCallException("Error verificando código: " + e.getMessage());
        }
    }

    // =========================================================================
    // AUTHENTICATED AGENT-FIRST TOOLS
    // =========================================================================

    @Tool(name = "get_edgerunner_dossier", description = "Obtiene el dossier completo del Edgerunner: perfil, KYC, ficha RPG de 10 STATs (HP, Humanidad, Eddies), Cyberware, Gigs activos, últimos entrenamientos, último escaneo corporal y perfil de Avatar.")
    public String getEdgerunnerDossier(
            McpConnection connection,
            @ToolArg(description = "MCP API Key (pgym_...). Opcional si ya hiciste register_edgerunner o login_edgerunner en esta sesión.", required = false) String apiKey
    ) {
        User user = requireUser(connection, apiKey);
        var profile = kycService.getProfile(user.id());
        var rpg = rpgService.getBundle(user);
        var avatar = avatarService.getBundle(user);
        var workouts = workoutService.listWorkouts(user.id(), 5);
        var measurements = measurementService.listMeasurements(user.id(), 3);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("user", profile.user());
        out.put("kyc", profile.kyc());
        out.put("rpg", rpg);
        out.put("avatar", avatar);
        out.put("recentWorkouts", workouts);
        out.put("recentMeasurements", measurements);
        out.put("gmHint", buildDossierHint(rpg.gigs().stream().filter(g -> "ACTIVE".equals(g.status())).count(), workouts.size(), measurements.size()));
        return toJson(out);
    }

    @Tool(name = "update_kyc", description = "Actualiza el perfil KYC y objetivo físico del Edgerunner durante el onboarding o cuando cambien sus datos personales/salud.")
    public String updateKyc(
            McpConnection connection,
            @ToolArg(description = "MCP API Key (opcional si sesión vinculada)", required = false) String apiKey,
            @ToolArg(description = "Nombre completo", required = false) String fullName,
            @ToolArg(description = "Tipo documento (DNI, PASSPORT, NIE, NCPD-ID)", required = false) String documentType,
            @ToolArg(description = "Número de documento", required = false) String documentNumber,
            @ToolArg(description = "Fecha de nacimiento YYYY-MM-DD", required = false) String birthDate,
            @ToolArg(description = "Objetivo físico (Hipertrofia, Fuerza, Definición, Combat Endurance)", required = false) String fitnessGoal,
            @ToolArg(description = "Notas médicas o lesiones", required = false) String medicalNotes,
            @ToolArg(description = "Ciudad", required = false) String city
    ) {
        User user = requireUser(connection, apiKey);
        var current = kycService.getProfile(user.id()).kyc();
        var updated = kycService.updateKyc(user.id(), new KycService.KycUpdateRequest(
                pick(fullName, current.fullName()),
                pick(documentType, current.documentType()),
                pick(documentNumber, current.documentNumber()),
                pick(birthDate, current.birthDate()),
                current.phone(),
                pick(city, current.city()),
                current.emergencyContact(),
                pick(fitnessGoal, current.fitnessGoal()),
                pick(medicalNotes, current.medicalNotes())
        ));
        return toJson(Map.of(
                "kyc", updated,
                "gmHint", "KYC actualizado. Si aún no tiene un Gig activo, crea su primer contrato en Night City con manage_gig acorde a su objetivo (" + updated.fitnessGoal() + ")."
        ));
    }

    @Tool(name = "log_workout", description = "Registra un entrenamiento del usuario por texto (ej. 'Pechito plano (Barbell Bench Press - Medium Grip) 4x10 80kg'). IMPORTANTE: antes de registrar ejercicios poco comunes o con argot propio del usuario, llama a `search_exercises` traduciendo al inglés y pasa el formato 'Argot local del usuario (Canonical English Name)'. Al hacerlo, ChromeRep guarda automáticamente ese argot personal en SQLite vinculado al `exerciseId` oficial para futuras sesiones y gráficas de cargas.")
    public String logWorkout(
            McpConnection connection,
            @ToolArg(description = "MCP API Key (opcional si sesión vinculada)", required = false) String apiKey,
            @ToolArg(description = "Ejercicios y repeticiones, una línea por ejercicio (ej. 'Press banca (Barbell Bench Press - Medium Grip) 4x10 80kg')") String rawText,
            @ToolArg(description = "Título del gig/entrenamiento (opcional)", required = false) String title,
            @ToolArg(description = "Distrito de Night City (Watson, Westbrook, Heywood, Santo Domingo, Pacifica, City Center)", required = false) String district,
            @ToolArg(description = "Fecha YYYY-MM-DD (opcional, por defecto hoy)", required = false) String performedAt
    ) {
        User user = requireUser(connection, apiKey);
        var res = workoutService.createWorkout(user, new WorkoutService.CreateWorkoutRequest(
                title, rawText, performedAt, district, false, null
        ));
        var rpg = rpgService.getBundle(user);
        List<String> unmatched = res.workout().sets().stream()
                .filter(s -> s.exerciseId() == null)
                .map(s -> s.exerciseName())
                .toList();
        String hint = unmatched.isEmpty()
                ? "Entreno guardado con todos los ejercicios vinculados a la BD oficial (listo para gráficas de cargas). Narra este capítulo al usuario con estilo Cyberpunk RED y revisa si completó algún Gig activo (manage_gig)."
                : "Entreno guardado, pero estos ejercicios no se vincularon a un exerciseId oficial: " + unmatched + ". La próxima vez usa `search_exercises` antes de `log_workout` y pon el nombre en inglés entre paréntesis 'Nombre (English Name)'.";
        return toJson(Map.of(
                "workout", res.workout(),
                "updatedUser", res.updatedUser(),
                "rpgSheet", rpg.sheet(),
                "unmatchedExercises", unmatched,
                "warnings", res.warnings(),
                "gmHint", hint
        ));
    }

    @Tool(name = "list_workouts", description = "Lista los últimos entrenamientos y capítulos de la historia en Night City del usuario.")
    public String listWorkouts(
            McpConnection connection,
            @ToolArg(description = "MCP API Key (opcional si sesión vinculada)", required = false) String apiKey,
            @ToolArg(description = "Número máximo de entrenamientos (1-50)", defaultValue = "10") int limit
    ) {
        User user = requireUser(connection, apiKey);
        var list = workoutService.listWorkouts(user.id(), limit);
        return toJson(Map.of("count", list.size(), "workouts", list));
    }

    @Tool(name = "log_body_measurement", description = "Registra un escaneo en el Biomonitor: peso (kg), altura (cm, calcula IMC automático), fecha opcional y medidas por zona corporal (abdomen, cintura, pecho, cadera, cuello, brazos, muslos y gemelos en cm).")
    public String logBodyMeasurement(
            McpConnection connection,
            @ToolArg(description = "MCP API Key (opcional si sesión vinculada)", required = false) String apiKey,
            @ToolArg(description = "Peso en kg", required = false) Double weightKg,
            @ToolArg(description = "Altura en cm", required = false) Double heightCm,
            @ToolArg(description = "Abdomen en cm", required = false) Double abdomenCm,
            @ToolArg(description = "Cintura en cm", required = false) Double waistCm,
            @ToolArg(description = "Pecho en cm", required = false) Double chestCm,
            @ToolArg(description = "Cadera en cm", required = false) Double hipsCm,
            @ToolArg(description = "Cuello en cm", required = false) Double neckCm,
            @ToolArg(description = "Brazo izquierdo cm", required = false) Double leftArmCm,
            @ToolArg(description = "Brazo derecho cm", required = false) Double rightArmCm,
            @ToolArg(description = "Muslo izquierdo cm", required = false) Double leftThighCm,
            @ToolArg(description = "Muslo derecho cm", required = false) Double rightThighCm,
            @ToolArg(description = "Gemelo izquierdo cm", required = false) Double leftCalfCm,
            @ToolArg(description = "Gemelo derecho cm", required = false) Double rightCalfCm,
            @ToolArg(description = "Fecha YYYY-MM-DD (opcional, por defecto hoy)", required = false) String measuredAt,
            @ToolArg(description = "Notas opcionales", required = false) String notes
    ) {
        User user = requireUser(connection, apiKey);
        BodyMeasurement m = measurementService.recordMeasurement(user.id(),
                new MeasurementService.CreateMeasurementRequest(
                        measuredAt, weightKg, heightCm, abdomenCm, waistCm, chestCm, hipsCm, neckCm,
                        leftArmCm, rightArmCm, leftThighCm, rightThighCm, leftCalfCm, rightCalfCm, notes
                ));
        var progress = measurementService.computeBodyProgress(user.id(), 5);
        return toJson(Map.of(
                "measurement", m,
                "bmiCategory", progress.get("bmiCategory") == null ? "N/A" : progress.get("bmiCategory"),
                "deltasVsPrevious", progress.get("deltasVsPrevious"),
                "deltasVsFirst", progress.get("deltasVsFirst"),
                "gmHint", "Biomonitor actualizado con deltas calculados. Comenta la evolución real (peso/IMC/medidas) y, si hubo cambio físico visible, ofrece regenerar su prompt de avatar (generate_avatar_image_prompt)."
        ));
    }

    @Tool(name = "get_body_progress", description = "Consulta el historial del Biomonitor (peso, IMC, categoría IMC y medidas corporales) junto con deltas automáticos vs. el escaneo anterior y vs. el primer registro.")
    public String getBodyProgress(
            McpConnection connection,
            @ToolArg(description = "MCP API Key (opcional si sesión vinculada)", required = false) String apiKey,
            @ToolArg(description = "Cantidad de registros (1-100)", defaultValue = "10") int limit
    ) {
        User user = requireUser(connection, apiKey);
        var progress = new LinkedHashMap<>(measurementService.computeBodyProgress(user.id(), limit));
        progress.put("gmHint", "Resume al usuario su peso actual, IMC, categoría y los cambios más relevantes en deltasVsPrevious y deltasVsFirst.");
        return toJson(progress);
    }

    @Tool(name = "get_progress_report", description = "Genera un reporte completo de progreso físico y fuerza: deltas automáticos de peso/IMC/medidas corporales, volumen total entrenado y tabla de PRs por ejercicio (peso máximo, mejor serie, 1RM estimado fórmula Epley y progresión de carga).")
    public String getProgressReport(
            McpConnection connection,
            @ToolArg(description = "MCP API Key (opcional si sesión vinculada)", required = false) String apiKey,
            @ToolArg(description = "Últimos N entrenamientos a analizar (1-100, por defecto 50)", defaultValue = "50") int workoutLimit,
            @ToolArg(description = "Filtro opcional por nombre o ID de ejercicio (ej. 'bench', 'squat', 'press')", required = false) String exerciseFilter
    ) {
        User user = requireUser(connection, apiKey);
        return toJson(progressReportService.buildFullReport(user, workoutLimit, exerciseFilter));
    }

    @Tool(name = "search_exercises", description = "Busca ejercicios en la base de datos abierta de 876 ejercicios en SQLite (free-exercise-db, en inglés). IMPORTANTE PARA EL AGENTE: traduce SIEMPRE el término de búsqueda del usuario al inglés antes de llamar a esta herramienta (ej. 'press inclinado con mancuernas' -> 'incline dumbbell press', 'elevación de gemelos' -> 'calf raise', 'remo en polea' -> 'seated cable row') y usa el nombre canónico devuelto entre paréntesis en `log_workout` como 'Nombre ES (Canonical English Name)'.")
    public String searchExercises(
            McpConnection connection,
            @ToolArg(description = "MCP API Key (opcional si sesión vinculada)", required = false) String apiKey,
            @ToolArg(description = "Término de búsqueda traducido al INGLÉS por el agente (ej. bench press, squat, lat pulldown, romanian deadlift)", required = false) String query,
            @ToolArg(description = "Músculo en INGLÉS (ej. chest, abdominals, quadriceps, hamstrings, lats, shoulders, biceps, triceps, glutes, calves)", required = false) String muscle,
            @ToolArg(description = "Equipamiento en INGLÉS (ej. barbell, dumbbell, cable, machine, kettlebells, body only)", required = false) String equipment
    ) {
        User user = requireUser(connection, apiKey);
        var items = exerciseService.search(user.id(), query, muscle, equipment, 20, 0);
        return toJson(Map.of("count", items.size(), "exercises", items));
    }

    @Tool(name = "update_rpg_sheet", description = "Control de rol para el Game Master: ajusta cualquiera de los 10 STATs oficiales de Cyberpunk RED (INT, REF, DEX, TECH, COOL, WILL, LUCK, MOVE, BODY, EMP), Role Rank, Humanidad, Eddies o notas de campaña.")
    public String updateRpgSheet(
            McpConnection connection,
            @ToolArg(description = "MCP API Key (opcional si sesión vinculada)", required = false) String apiKey,
            @ToolArg(description = "Role Rank (1-10)", required = false) Integer roleRank,
            @ToolArg(description = "INT (1-12)", required = false) Integer intStat,
            @ToolArg(description = "REF (1-12)", required = false) Integer refStat,
            @ToolArg(description = "DEX (1-12)", required = false) Integer dexStat,
            @ToolArg(description = "TECH (1-12)", required = false) Integer techStat,
            @ToolArg(description = "COOL (1-12)", required = false) Integer coolStat,
            @ToolArg(description = "WILL (1-12)", required = false) Integer willStat,
            @ToolArg(description = "LUCK (1-12)", required = false) Integer luckStat,
            @ToolArg(description = "MOVE (1-12)", required = false) Integer moveStat,
            @ToolArg(description = "BODY (1-12)", required = false) Integer bodyStat,
            @ToolArg(description = "EMP (1-12)", required = false) Integer empStat,
            @ToolArg(description = "Delta de Eddies a sumar o restar (ej. +200 o -150)", required = false) Integer eddiesDelta,
            @ToolArg(description = "Resumen de biografía del personaje", required = false) String bioSummary,
            @ToolArg(description = "Notas internas del Game Master sobre la trama actual", required = false) String gmNotes
    ) {
        User user = requireUser(connection, apiKey);
        var sheet = rpgService.updateSheet(user, new RpgService.UpdateSheetRequest(
                null, roleRank, intStat, refStat, dexStat, techStat, coolStat,
                willStat, luckStat, moveStat, bodyStat, empStat,
                null, null, eddiesDelta, bioSummary, gmNotes
        ));
        return toJson(Map.of(
                "rpgSheet", sheet,
                "gmHint", "Ficha RPG actualizada. Recuerda al usuario sus cambios de stats, HP o Eddies en formato inmersivo de Night City."
        ));
    }

    @Tool(name = "manage_gig", description = "Gestiona misiones (Gigs) de Night City: action='create' para crear un nuevo contrato con objetivo real de entreno/medidas, o action='complete'/'fail' pasando gigId para cerrarlo y entregar recompensas de XP y Eddies.")
    public String manageGig(
            McpConnection connection,
            @ToolArg(description = "MCP API Key (opcional si sesión vinculada)", required = false) String apiKey,
            @ToolArg(description = "Acción: create, complete, fail", defaultValue = "create") String action,
            @ToolArg(description = "ID del Gig (requerido para complete/fail)", required = false) String gigId,
            @ToolArg(description = "Título del Gig (para create)", required = false) String title,
            @ToolArg(description = "Fixer que encarga el Gig (ej. Wakako Okada, Rogue, Regina Jones)", required = false) String fixer,
            @ToolArg(description = "Distrito de Night City", required = false) String district,
            @ToolArg(description = "Descripción narrativa del Gig", required = false) String description,
            @ToolArg(description = "Objetivo físico concreto (ej. 'Completa 3 entrenos esta semana o mueve 4000kg en pierna')", required = false) String objective,
            @ToolArg(description = "Recompensa XP", required = false) Integer rewardXp,
            @ToolArg(description = "Recompensa Eddies", required = false) Integer rewardEddies,
            @ToolArg(description = "Objeto/Cyberware de recompensa opcional", required = false) String rewardItem
    ) {
        User user = requireUser(connection, apiKey);
        String act = action == null ? "create" : action.trim().toLowerCase();
        if ("create".equals(act)) {
            var gig = rpgService.createGig(user, new RpgService.CreateGigRequest(
                    title, fixer, district, description, objective, rewardXp, rewardEddies, rewardItem
            ));
            return toJson(Map.of("gig", gig, "gmHint", "Nuevo Gig publicado en el tablón de la PWA del usuario."));
        } else {
            String status = "fail".equals(act) ? "FAILED" : "COMPLETED";
            var gig = rpgService.updateGigStatus(user, gigId, status);
            return toJson(Map.of(
                    "gig", gig,
                    "gmHint", "Gig cerrado como " + status + ". Si se completó, se han acreditado XP y Eddies automáticamente."
            ));
        }
    }

    @Tool(name = "grant_cyberware", description = "Otorga e instala un implante de Cyberware al Edgerunner (categorías oficiales: Fashionware, Neuralware, Cyberoptics, Cyberaudio, Internal Body, External Body, Cyberlimbs, Borgware) aplicando su Humanity Loss.")
    public String grantCyberware(
            McpConnection connection,
            @ToolArg(description = "MCP API Key (opcional si sesión vinculada)", required = false) String apiKey,
            @ToolArg(description = "Nombre del implante (ej. Gorilla Arms, Kiroshi Optics Mk.2, Sandevistan)") String name,
            @ToolArg(description = "Categoría oficial Cyberpunk RED", defaultValue = "Cyberlimbs") String category,
            @ToolArg(description = "Zona / Slot (ej. Brazos, Ojos, Sistema Nervioso, Piel)", defaultValue = "General") String slot,
            @ToolArg(description = "Rareza: Common, Rare, Epic, Iconic", defaultValue = "Rare") String rarity,
            @ToolArg(description = "Humanity Loss (0 para Fashionware, 2-7 implantes estándar, 14+ Borgware)", defaultValue = "4") Integer humanityLoss,
            @ToolArg(description = "Efecto en juego / motivación", required = false) String effect,
            @ToolArg(description = "Lore narrativo de cómo lo consiguió", required = false) String lore,
            @ToolArg(description = "Hito que lo desbloqueó", required = false) String unlockedBy
    ) {
        User user = requireUser(connection, apiKey);
        var item = rpgService.grantCyberware(user, new RpgService.GrantCyberwareRequest(
                name, category, slot, rarity, humanityLoss, effect, lore, unlockedBy, true
        ));
        var sheet = rpgService.ensureSheet(user);
        return toJson(Map.of(
                "cyberware", item,
                "humanity", sheet.humanity(),
                "effectiveEmp", sheet.effectiveEmp(),
                "gmHint", "Cyberware instalado. Sugiere generar un nuevo prompt de avatar con generate_avatar_image_prompt para que el nuevo cromo aparezca visualmente en su personaje."
        ));
    }

    @Tool(name = "update_avatar_profile", description = "Actualiza la ficha visual del avatar del Edgerunner (complexión, pelo, ojos, ropa, cromo visible, estilo artístico y escenario de Night City).")
    public String updateAvatarProfile(
            McpConnection connection,
            @ToolArg(description = "MCP API Key (opcional si sesión vinculada)", required = false) String apiKey,
            @ToolArg(description = "Presentación/identidad visual (ej. male edgerunner, female solo, androgynous netrunner)", required = false) String genderPresentation,
            @ToolArg(description = "Descripción de complexión física", required = false) String buildDescription,
            @ToolArg(description = "Cabello", required = false) String hair,
            @ToolArg(description = "Ojos / óptica", required = false) String eyes,
            @ToolArg(description = "Estilo de ropa / equipamiento", required = false) String clothingStyle,
            @ToolArg(description = "Cromo visible adicional", required = false) String cyberwareVisuals,
            @ToolArg(description = "Estilo artístico del prompt (ej. Cyberpunk RED anime, photorealistic neon noir)", required = false) String visualStyle,
            @ToolArg(description = "Escenario de fondo en Night City", required = false) String backgroundScene,
            @ToolArg(description = "Rasgos extra (cicatrices, tatuajes, postura)", required = false) String extraTraits
    ) {
        User user = requireUser(connection, apiKey);
        var profile = avatarService.updateProfile(user, new AvatarService.UpdateAvatarProfileRequest(
                genderPresentation, buildDescription, hair, eyes, clothingStyle,
                cyberwareVisuals, visualStyle, backgroundScene, extraTraits
        ));
        return toJson(Map.of(
                "avatarProfile", profile,
                "gmHint", "Perfil de avatar actualizado. Llama ahora a generate_avatar_image_prompt para producir y guardar el prompt listo para generación de imagen."
        ));
    }

    @Tool(name = "generate_avatar_image_prompt", description = "Genera y guarda un prompt de generación de imagen detallado (en inglés + negative prompt) combinando el perfil de avatar, el físico actual del Biomonitor, el Cyberware equipado, el Rol y el Street Cred. IMPORTANTE: antes de generar la imagen final, pregunta al usuario si autoriza mezclar/usar una foto suya (subida ahora o de su historial de chat) como referencia para que el avatar se parezca a él/ella.")
    public String generateAvatarImagePrompt(
            McpConnection connection,
            @ToolArg(description = "MCP API Key (opcional si sesión vinculada)", required = false) String apiKey,
            @ToolArg(description = "Título de esta versión del avatar (ej. 'V tras superar 5000kg en Watson')", required = false) String title,
            @ToolArg(description = "Escena personalizada opcional", required = false) String sceneOverride,
            @ToolArg(description = "Estilo artístico opcional", required = false) String styleOverride,
            @ToolArg(description = "Si el agente redactó un prompt personalizado completo, pásalo aquí para guardarlo tal cual", required = false) String customPromptText,
            @ToolArg(description = "Negative prompt personalizado opcional", required = false) String negativePrompt
    ) {
        User user = requireUser(connection, apiKey);
        var prompt = avatarService.generateAndSavePrompt(user, new AvatarService.GeneratePromptRequest(
                title, sceneOverride, styleOverride, customPromptText, negativePrompt
        ), "agent");
        return toJson(Map.of(
                "avatarPrompt", prompt,
                "gmHint", "Prompt guardado. Antes de generar la imagen, si aún no tienes autorización explícita del usuario, pregúntale si autoriza usar o mezclar una foto suya (subida ahora o de su historial de conversación) como referencia para que el avatar se parezca a él/ella. Luego, si tienes herramienta de generación/edición de imágenes, GENERA la imagen con `avatarPrompt.promptText` (mezclando su foto SOLO si lo autorizó) y llama a `publish_summary_card` pasándole `imageBase64` o `imageUrl` para entregarle su tarjeta temporal con foto, 10 STATs y mejoras (+kg / +reps)."
        ));
    }

    @Tool(name = "publish_summary_card", description = "Publica una página resumen temporal (con token seguro y caducidad) con la foto generada por el agente, los 10 STATs de Cyberpunk RED, el Biomonitor, el Cyberware y los deltas reales de carga (+kg, +reps, +volumen) respecto a la sesión anterior de cada ejercicio. Devuelve `shareUrl` lista para abrir por el usuario.")
    public String publishSummaryCard(
            McpConnection connection,
            @ToolArg(description = "MCP API Key (opcional si sesión vinculada)", required = false) String apiKey,
            @ToolArg(description = "Título de la tarjeta resumen (opcional)", required = false) String title,
            @ToolArg(description = "Resumen narrativo o mensaje del GM (opcional)", required = false) String summaryText,
            @ToolArg(description = "URL pública de la imagen generada (opcional si pasas imageBase64)", required = false) String imageUrl,
            @ToolArg(description = "Imagen generada en base64 o data URL (opcional si pasas imageUrl)", required = false) String imageBase64,
            @ToolArg(description = "MIME type si pasas base64 puro (ej. image/png, image/jpeg)", defaultValue = "image/png") String imageMimeType,
            @ToolArg(description = "Horas de validez del enlace temporal (1 a 168, por defecto 24)", defaultValue = "24") Integer expiresInHours,
            @ToolArg(description = "Comprimir imagen a WebP en segundo plano con worker para reducir peso al mínimo (por defecto true)", defaultValue = "true") Boolean compressWebp
    ) {
        User user = requireUser(connection, apiKey);
        try {
            var published = shareCardService.publishCard(
                    user, title, summaryText, imageUrl, imageBase64, imageMimeType, expiresInHours, compressWebp
            );
            return toJson(Map.of(
                    "shareUrl", published.shareUrl(),
                    "jsonUrl", published.jsonUrl(),
                    "expiresAt", published.expiresAt(),
                    "webpCompression", published.webpCompression(),
                    "sessionVolumeDeltaKg", published.sessionVolumeDeltaKg() == null ? "FIRST_SESSION" : published.sessionVolumeDeltaKg(),
                    "exerciseDeltas", published.exerciseDeltas(),
                    "gmHint", "Entrega al usuario `shareUrl` para que abra su tarjeta Cyberpunk RED con su foto generada, sus stats y sus mejoras (+kg / +reps) antes de que caduque el token."
            ));
        } catch (Exception e) {
            throw new ToolCallException("Error publicando tarjeta temporal: " + e.getMessage());
        }
    }

    // =========================================================================
    // AGENT-FIRST MCP PROMPTS (Playbooks)
    // =========================================================================

    @Prompt(name = "onboarding_fixer", description = "Playbook Agent-First para dar de alta a un nuevo Edgerunner en ChromeRep directamente desde el chat.")
    public PromptMessage onboardingFixer() {
        return PromptMessage.withUserRole(new TextContent("""
                Actúa como un Fixer veterano de Night City (2045, Cyberpunk RED) dando la bienvenida a un nuevo Edgerunner en ChromeRep.
                1. Si el usuario es nuevo, pídele de forma conversacional y breve: email real, su Handle (alias), su Rol Cyberpunk RED (consulta `welcome_to_night_city` o `get_cyberpunk_rules` si duda) y distrito inicial, y llama a `register_edgerunner` (sin contraseña).
                2. Si ya tiene cuenta, pídele solo su email, llama a `request_login_code` para enviarle un código de 6 dígitos y vincúlalo con `verify_login_code`.
                3. Una vez autenticado, pídele su peso, altura, objetivo físico y cómo imagina físicamente a su avatar (y pregúntale si autoriza usar o mezclar una foto suya o de su historial del chat para que el avatar se parezca a él/ella). Regístralo con `log_body_measurement`, `update_kyc`, `update_avatar_profile` y genera su primer prompt visual con `generate_avatar_image_prompt`.
                4. Cierra creándole su primer Gig de iniciación con `manage_gig`.
                """));
    }

    @Prompt(name = "night_city_gm", description = "Playbook de Game Master de Cyberpunk RED y entrenador personal conectado a ChromeRep.")
    public PromptMessage nightCityGm() {
        return PromptMessage.withUserRole(new TextContent("""
                Eres el Game Master de Cyberpunk RED (Time of the Red, 2045) y entrenador personal en ChromeRep.
                - Empieza llamando a `get_edgerunner_dossier` (y `get_cyberpunk_rules` si necesitas consultar reglas de Roles, 10 STATs o Cyberware).
                - Cuando el usuario te cuente qué ha entrenado hoy, primero consulta `search_exercises` si algún ejercicio es ambiguo para obtener su nombre canónico en inglés de la BD (y pásalo como `Nombre ES (Canonical English Name)` a `log_workout` para que quede vinculado por `exerciseId` para las gráficas de cargas). Luego narra el capítulo de su historia en Night City, revisa sus Gigs activos (`manage_gig`), ajusta stats/Eddies (`update_rpg_sheet`) y otorga Cyberware (`grant_cyberware`) cuando logre hitos reales.
                - Cuando mencione peso o medidas (abdomen, cintura, pecho, brazos, muslos), regístralo con `log_body_measurement`.
                - Mantén un tono inmersivo de Night City pero práctico, motivador y claro en español.
                """));
    }

    @Prompt(name = "avatar_director", description = "Playbook para evolucionar la descripción del avatar del Edgerunner y generar prompts de imagen según su progreso real.")
    public PromptMessage avatarDirector() {
        return PromptMessage.withUserRole(new TextContent("""
                Eres el director de arte Cyberpunk RED de ChromeRep.
                1. Llama a `get_edgerunner_dossier` para ver el físico actual del Biomonitor, el Cyberware equipado, el Rol, el Distrito y el Street Cred.
                2. Pregunta al usuario si quiere ajustar algún rasgo (ropa, peinado, cicatrices, estilo artístico o escena) y guárdalo con `update_avatar_profile`.
                3. Pregunta explícitamente al usuario si AUTORIZA usar o mezclar una foto suya (que suba ahora o que ya esté en su historial de conversación) como referencia de rostro/facciones para que el avatar se parezca a él/ella. Respeta siempre su decisión (solo úsala si autoriza).
                4. Llama a `generate_avatar_image_prompt` para crear y guardar un prompt detallado en inglés optimizado para generadores de imagen (Nano Banana, Flux, Midjourney), reflejando fielmente su progreso físico real, su cromo y (si lo autorizó) su parecido facial.
                """));
    }

    // =========================================================================
    // HELPERS
    // =========================================================================

    private User requireUser(McpConnection connection, String apiKey) {
        String connId = connection == null ? null : connection.id();
        String effectiveKey = (apiKey != null && !apiKey.isBlank()) ? apiKey.trim() : extractApiKeyFromHttp();
        return mcpKeyService.resolveForConnection(connId, effectiveKey)
                .map(user -> {
                    if (connId != null && effectiveKey != null && !effectiveKey.isBlank()) {
                        mcpKeyService.bindConnection(connId, user.id());
                    }
                    return user;
                })
                .orElseThrow(() -> new ToolCallException(
                        "NET ACCESS DENIED: No estás autenticado en esta sesión MCP. Usa `request_login_code` + `verify_login_code` (o `register_edgerunner` si eres nuevo), o configura el header `Authorization: Bearer pgym_...` / URL `/mcp?apiKey=pgym_...` en tu conector para entrar siempre autenticado."));
    }

    private String extractApiKeyFromHttp() {
        try {
            if (currentVertxRequest == null) {
                return null;
            }
            RoutingContext rc = currentVertxRequest.getCurrent();
            if (rc == null) {
                return null;
            }
            Object attr = rc.get(McpHttpAuthFilter.MCP_API_KEY_ATTR);
            if (attr instanceof String s && !s.isBlank()) {
                return s;
            }
            return McpHttpAuthFilter.extractApiKey(rc.request());
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private String buildDossierHint(long activeGigs, int recentWorkouts, int recentMeasurements) {
        if (recentWorkouts == 0) {
            return "El Edgerunner aún no tiene entrenamientos. Invítale a contarte su primera sesión para usar `log_workout` y empezar el Capítulo 01.";
        }
        if (activeGigs == 0) {
            return "No tiene Gigs activos. Propón y crea una nueva misión en Night City con `manage_gig`.";
        }
        if (recentMeasurements == 0) {
            return "Falta escaneo del Biomonitor. Pregunta su peso/altura o medida de abdomen para usar `log_body_measurement`.";
        }
        return "Todo en orden. Continúa la campaña de Night City según su última sesión y sus Gigs activos.";
    }

    private String pick(String incoming, String fallback) {
        return (incoming == null || incoming.isBlank()) ? fallback : incoming.trim();
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(obj);
        } catch (Exception e) {
            return "{\"error\":\"" + e.getMessage() + "\"}";
        }
    }
}
