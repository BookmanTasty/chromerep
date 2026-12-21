package com.poketgym;

import com.poketgym.mcp.PoketGymMcpTools;
import com.poketgym.service.AuthService;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class PoketGymApiTest {

    @Inject
    PoketGymMcpTools mcpTools;

    @Inject
    AuthService authService;

    @Test
    void fullEndToEndFlow() {
        // 1. Health check & Quarkus serving Next.js PWA index.html
        given()
                .when().get("/api/health")
                .then()
                .statusCode(200)
                .body("status", equalTo("ONLINE"));

        given()
                .when().get("/")
                .then()
                .statusCode(200)
                .body(containsString("ChromeRep"));

        // 2a. Verify anti-spam email rules reject '+' subaddressing, local/private domains & disposable emails
        for (String badEmail : new String[]{"spam+trick@gmail.com", "bot@server.local", "bot@mailinator.com", "a..b@gmail.com"}) {
            given()
                    .contentType(ContentType.JSON)
                    .body(Map.of("email", badEmail, "password", "cyberpunk2045", "handle", "BadBot"))
                    .when().post("/api/auth/register")
                    .then()
                    .statusCode(400);
        }

        // 2. Register user (email + password + Cyberpunk RED profile)
        String email = "edgerunner-" + UUID.randomUUID().toString().substring(0, 8) + "@nightcity.net";
        String token = given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "email", email,
                        "password", "cyberpunk2045",
                        "handle", "V_Test",
                        "roleClass", "Solo",
                        "district", "Watson"
                ))
                .when().post("/api/auth/register")
                .then()
                .statusCode(201)
                .body("user.handle", equalTo("V_Test"))
                .body("user.roleClass", equalTo("Solo"))
                .body("token", notNullValue())
                .extract().path("token");

        // 3. Login with email + password
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", "cyberpunk2045"))
                .when().post("/api/auth/login")
                .then()
                .statusCode(200)
                .body("user.email", equalTo(email));

        // 4. Update & Verify KYC
        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "fullName", "Valerie Silver",
                        "documentType", "DNI",
                        "documentNumber", "44556677Z",
                        "birthDate", "1995-05-12",
                        "city", "Night City",
                        "fitnessGoal", "Hipertrofia"
                ))
                .when().put("/api/profile/kyc")
                .then()
                .statusCode(200)
                .body("kycStatus", equalTo("VERIFIED"))
                .body("fullName", equalTo("Valerie Silver"));

        // 5. Search open exercise database seeded in SQLite (876 exercises)
        given()
                .header("Authorization", "Bearer " + token)
                .queryParam("q", "bench press")
                .when().get("/api/exercises")
                .then()
                .statusCode(200)
                .body("totalCatalog", greaterThan(800))
                .body("items.size()", greaterThan(0));

        // 6. Log workout by free text -> local parser + Night City story chapter + XP
        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "title", "Asalto en Watson",
                        "rawText", "Press banca 4x10 80kg\nSentadilla 3x8 100kg\nDominadas 3x12",
                        "district", "Watson",
                        "preferAi", false
                ))
                .when().post("/api/workouts")
                .then()
                .statusCode(201)
                .body("workout.storyChapterNumber", equalTo(1))
                .body("workout.storyTitle", containsString("CAP.01"))
                .body("workout.sets.size()", equalTo(3))
                .body("workout.totalVolumeKg", greaterThan(5000.0f))
                .body("updatedUser.xp", greaterThan(0));

        // 7. Record weight, height, auto-BMI & body measurements (abdomen, waist, chest, arms, thighs)
        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "weightKg", 78.5,
                        "heightCm", 178.0,
                        "abdomenCm", 84.0,
                        "waistCm", 81.5,
                        "chestCm", 102.0,
                        "rightArmCm", 37.5,
                        "rightThighCm", 58.0
                ))
                .when().post("/api/measurements")
                .then()
                .statusCode(201)
                .body("bmi", equalTo(24.8f))
                .body("abdomenCm", equalTo(84.0f))
                .body("chestCm", equalTo(102.0f));

        // 8. RPG Sheet, Gigs, Cyberware & Avatar Prompt REST flow
        given()
                .header("Authorization", "Bearer " + token)
                .when().get("/api/rpg")
                .then()
                .statusCode(200)
                .body("sheet.roleAbility", equalTo("Combat Awareness"))
                .body("sheet.bodyStat", greaterThanOrEqualTo(7)) // auto-leveled from >4000kg volume
                .body("sheet.maxHp", greaterThanOrEqualTo(40));

        String gigId = given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "title", "Operación Hierro en Kabuki",
                        "fixer", "Regina Jones",
                        "objective", "Completa 3 sesiones esta semana",
                        "rewardXp", 200,
                        "rewardEddies", 400
                ))
                .when().post("/api/rpg/gigs")
                .then()
                .statusCode(201)
                .body("status", equalTo("ACTIVE"))
                .extract().path("id");

        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(Map.of("status", "COMPLETED"))
                .when().patch("/api/rpg/gigs/" + gigId + "/status")
                .then()
                .statusCode(200)
                .body("status", equalTo("COMPLETED"));

        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "name", "Gorilla Arms",
                        "category", "Cyberlimbs",
                        "slot", "Brazos",
                        "humanityLoss", 7
                ))
                .when().post("/api/rpg/cyberware")
                .then()
                .statusCode(201)
                .body("name", equalTo("Gorilla Arms"));

        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(Map.of("title", "V Post-Gig Watson"))
                .when().post("/api/avatar/prompts/generate")
                .then()
                .statusCode(201)
                .body("promptText", containsString("Gorilla Arms"))
                .body("promptText", containsString("178cm"));

        // 9. MCP API Key generation
        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(Map.of("label", "Antigravity Test"))
                .when().post("/api/profile/mcp-keys")
                .then()
                .statusCode(201)
                .body("rawApiKey", startsWith("pgym_"));
    }

    @Test
    void agentFirstMcpSelfRegistrationAndCampaignFlow() {
        // 1. Public welcome & Cyberpunk RED rules lookup
        String welcomeJson = mcpTools.welcomeToNightCity();
        assertTrue(welcomeJson.contains("CHROMEREP"));
        assertTrue(welcomeJson.contains("Watson"));

        String rulesJson = mcpTools.getCyberpunkRules("roles");
        assertTrue(rulesJson.contains("Combat Awareness"));
        assertTrue(rulesJson.contains("Netrunner"));

        // 2. Agent-First passwordless self-registration (returns pgym_ API key + magicLoginUrl)
        String mcpEmail = "agent-" + UUID.randomUUID().toString().substring(0, 8) + "@nightcity.net";
        String regJson = mcpTools.registerEdgerunner(null, mcpEmail, "Lucy_MCP", "Netrunner", "Westbrook", null);
        assertTrue(regJson.contains("REGISTERED_AND_AUTHENTICATED"));
        assertTrue(regJson.contains("pgym_"));
        assertTrue(regJson.contains("magicLoginUrl"));
        assertFalse(regJson.contains("temporaryPassword"));

        // Extract key from JSON & verify it also authenticates directly against REST /api/profile
        int idx = regJson.indexOf("pgym_");
        String apiKey = regJson.substring(idx, regJson.indexOf("\"", idx));
        given()
                .header("Authorization", "Bearer " + apiKey)
                .when().get("/api/profile")
                .then()
                .statusCode(200)
                .body("user.handle", equalTo("Lucy_MCP"));

        // 3. Log workout, grant Cyberware & generate Avatar image prompt using the MCP API Key
        String workoutJson = mcpTools.logWorkout(null, apiKey, "Peso muerto 4x6 120kg\nDominadas 4x10\nPechito plano (Barbell Bench Press - Medium Grip) 4x10 80kg", "Infiltración Westbrook", "Westbrook", null);
        assertTrue(workoutJson.contains("CAP.01"));
        assertTrue(workoutJson.contains("Barbell Deadlift"));
        assertTrue(workoutJson.contains("Pullups"));
        assertTrue(workoutJson.contains("\"unmatchedExercises\" : [ ]"));

        // 3b. Verify user's learned local slang ("Pechito plano") resolves automatically on next workout without parentheses!
        String slangWorkoutJson = mcpTools.logWorkout(null, apiKey, "Pechito plano 4x12 85kg", "Revancha Westbrook", "Westbrook", null);
        assertTrue(slangWorkoutJson.contains("Barbell Bench Press - Medium Grip"));
        assertTrue(slangWorkoutJson.contains("\"unmatchedExercises\" : [ ]"));

        String chromeJson = mcpTools.grantCyberware(null, apiKey, "Kiroshi Optics Mk.2", "Cyberoptics", "Ojos", "Rare", 4, "+2 percepción", "Regalo del Fixer", "Capítulo 1");
        assertTrue(chromeJson.contains("Kiroshi Optics Mk.2"));

        String avatarPromptJson = mcpTools.generateAvatarImagePrompt(null, apiKey, "Lucy en Westbrook", null, null, null, null);
        assertTrue(avatarPromptJson.contains("Kiroshi Optics Mk.2"));
        assertTrue(avatarPromptJson.contains("Netrunner"));

        // 4. Publish temporary summary card with generated image & verify +5 kg / +8 reps progression deltas + WebP worker
        String tinyPngBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=";
        String cardJson = mcpTools.publishSummaryCard(null, apiKey, "Resumen Lucy Westbrook", "Subiendo marcas en Night City", null, tinyPngBase64, "image/png", 24, true);
        assertTrue(cardJson.contains("/api/cards/"));
        assertTrue(cardJson.contains("\"webpCompression\" : \"QUEUED\""));
        assertTrue(cardJson.contains("\"weightDeltaKg\" : 5.0"));
        assertTrue(cardJson.contains("\"repsDelta\" : 8"));

        // Give async WebP worker a brief moment to compress PNG -> WebP
        try { Thread.sleep(600); } catch (InterruptedException ignored) {}

        int shareStart = cardJson.indexOf("\"shareUrl\"");
        int cardIdx = cardJson.indexOf("/api/cards/", shareStart) + "/api/cards/".length();
        String cardToken = cardJson.substring(cardIdx, cardJson.indexOf("\"", cardIdx));
        given()
                .when().get("/api/cards/" + cardToken)
                .then()
                .statusCode(200)
                .body(containsString("+5 kg"))
                .body(containsString("+8 reps"))
                .body(containsString("/api/cards/" + cardToken + "/image"));

        // Verify image is streamed from HDD storage as compressed WebP (never stored as base64 in SQLite)
        given()
                .when().get("/api/cards/" + cardToken + "/image")
                .then()
                .statusCode(200)
                .contentType("image/webp");

        // 5. Biomonitor full body measurements (including neck, calves, custom date) + automatic deltas + full progress report
        String m1 = mcpTools.logBodyMeasurement(null, apiKey, 82.0, 178.0, 92.0, 88.0, 102.0, 98.0, 38.0, 35.0, 35.5, 58.0, 58.5, 37.0, 37.0, "2026-12-01", "Escaneo inicial");
        assertTrue(m1.contains("\"neckCm\" : 38.0"));
        assertTrue(m1.contains("\"leftCalfCm\" : 37.0"));

        String m2 = mcpTools.logBodyMeasurement(null, apiKey, 80.0, null, 89.0, 86.0, 103.5, null, 39.0, 36.0, 36.2, null, null, 37.5, 37.5, "2026-12-18", "Escaneo post-ciclo");
        assertTrue(m2.contains("\"weightKg\" : -2.0"));
        assertTrue(m2.contains("\"abdomenCm\" : -3.0"));
        assertTrue(m2.contains("\"neckCm\" : 1.0"));
        assertTrue(m2.contains("\"leftCalfCm\" : 0.5"));

        String bodyProgressJson = mcpTools.getBodyProgress(null, apiKey, 10);
        assertTrue(bodyProgressJson.contains("\"deltasVsPrevious\""));
        assertTrue(bodyProgressJson.contains("\"deltasVsFirst\""));
        assertTrue(bodyProgressJson.contains("\"bmiCategory\""));

        String reportJson = mcpTools.getProgressReport(null, apiKey, 50, null);
        assertTrue(reportJson.contains("\"exercisePRs\""));
        assertTrue(reportJson.contains("\"estimated1RmKg\""));
        assertTrue(reportJson.contains("\"weightProgressKg\" : 5.0"));
        assertTrue(reportJson.contains("\"totalWorkoutsAllTime\" : 2"));

        // 6. Passwordless 6-digit OTP agent reconnection flow
        var otp = authService.requestAgentLoginCode(mcpEmail).orElseThrow();
        assertEquals(6, otp.code().length());
        String verifiedJson = mcpTools.verifyLoginCode(null, mcpEmail, otp.code());
        assertTrue(verifiedJson.contains("\"status\" : \"AUTHENTICATED\""));
        assertTrue(verifiedJson.contains("pgym_"));
        assertTrue(verifiedJson.contains("?magic="));
        assertTrue(verifiedJson.contains("authenticatedMcpUrl"));

        // 7. Persistent HTTP Bearer Auth on /mcp (no OTP or apiKey tool arg needed across new sessions!)
        var initResp = given()
                .header("Authorization", "Bearer " + apiKey)
                .header("Accept", "application/json, text/event-stream")
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "jsonrpc", "2.0",
                        "id", 1,
                        "method", "initialize",
                        "params", Map.of(
                                "protocolVersion", "2025-03-26",
                                "capabilities", Map.of(),
                                "clientInfo", Map.of("name", "test-client", "version", "1.0")
                        )
                ))
                .when().post("/mcp")
                .then()
                .statusCode(200)
                .extract();
        String mcpSessionId = initResp.header("Mcp-Session-Id");
        assertNotNull(mcpSessionId);

        given()
                .header("Authorization", "Bearer " + apiKey)
                .header("Mcp-Session-Id", mcpSessionId)
                .header("Accept", "application/json, text/event-stream")
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "jsonrpc", "2.0",
                        "id", 2,
                        "method", "tools/call",
                        "params", Map.of(
                                "name", "get_edgerunner_dossier",
                                "arguments", Map.of()
                        )
                ))
                .when().post("/mcp")
                .then()
                .statusCode(200)
                .body(containsString("Lucy_MCP"));
    }
}
