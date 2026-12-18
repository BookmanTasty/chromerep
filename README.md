# ChromeRep — Agent-First Cyberpunk RED Gym Tracker & MCP Server

[![MCP Streamable HTTP](https://img.shields.io/badge/MCP-Streamable%20HTTP-00F0FF?style=for-the-badge)](https://chromerep.bookmantasty.top/mcp)
[![Tools](https://img.shields.io/badge/MCP%20Tools-20%20Tools%20%2B%203%20Prompts-FF003C?style=for-the-badge)](https://chromerep.bookmantasty.top/llms.txt)
[![Exercises](https://img.shields.io/badge/Exercise%20DB-876%20Exercises-FCEE0A?style=for-the-badge)](https://chromerep.bookmantasty.top/)
[![License: MIT](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)](LICENSE)

> **Turn every gym workout into a Cyberpunk RED (2045) story in Night City — controlled directly from your AI agent (Meta Muse, Claude, Cursor, Antigravity).**

**Live Public Server & Companion Web HUD:** [https://chromerep.bookmantasty.top/](https://chromerep.bookmantasty.top/)  
**Public MCP Endpoint (Streamable HTTP):** `https://chromerep.bookmantasty.top/mcp`  
**AI Discovery (`llms.txt`):** [https://chromerep.bookmantasty.top/llms.txt](https://chromerep.bookmantasty.top/llms.txt)  
**MCP Server Card:** [https://chromerep.bookmantasty.top/.well-known/mcp.json](https://chromerep.bookmantasty.top/.well-known/mcp.json)

---

## Connect in 10 Seconds

### Option 1: Meta Muse (1-Message Custom Connector)
Paste this directly into **Meta Muse**:

```text
Build a custom connector to ChromeRep. Its MCP server is https://chromerep.bookmantasty.top/mcp. Connect to it, call welcome_to_night_city, list its tools, and save it as a reusable skill called "ChromeRep".
```

### Option 2: Claude Desktop, Cursor, Antigravity, or Muse Code
Add ChromeRep to your `mcp.json`:

```json
{
  "mcpServers": {
    "chromerep": {
      "url": "https://chromerep.bookmantasty.top/mcp"
    }
  }
}
```

### Passwordless Agent-First Onboarding
1. Your agent calls `welcome_to_night_city` to show the **10 official Cyberpunk RED Roles** and **6 Night City Districts**.
2. Your agent calls `register_edgerunner(email, handle, roleClass, district)` — **no password required** (only a real email; disposable domains are blocked).
3. ChromeRep creates your Edgerunner account, binds your active MCP session, returns a persistent `mcpApiKey` (`pgym_...`), and sends a **1-click Magic Link** to open the companion Web HUD already signed in.

---

## Why ChromeRep?

- **20 MCP Tools + 3 Built-in Game Master Prompts**: Built natively on `quarkus-mcp-server-http` (Streamable HTTP + SSE fallback).
- **876-Exercise Open Database + Slang Learning**: Seeded from `free-exercise-db` in SQLite. Agents search in English and log using `Local Slang (Canonical English Name)` so ChromeRep learns each user's personal exercise vocabulary for clean load charts.
- **Full Biomonitor & Progress Reports**: Track weight, height, auto-BMI + BMI category, neck, abdomen, waist, chest, hips, arms, thighs, and calves — with automatic **deltas vs. previous & first scan** plus **per-exercise PRs & estimated 1RM (Epley)**.
- **Official Cyberpunk RED (2045) Mechanics**: 10 official Roles, 10 STATs (`INT`, `REF`, `DEX`, `TECH`, `COOL`, `WILL`, `LUCK`, `MOVE`, `BODY`, `EMP`), HP, Seriously Wounded, Death Save, Humanity, Eddies, Gigs, and Cyberware.
- **Avatar Prompt Studio & Shareable WebP Cards**: Generate consistent cyberpunk avatar prompts reflecting real physical progress and publish temporary shareable workout cards with `+kg` / `+reps` / `+volume` deltas and async `cwebp` compression stored on disk.

---

## Complete MCP Tool Reference (20 Tools + 3 Prompts)

| Category | Tool | Description |
| :--- | :--- | :--- |
| **Onboarding, OTP & Rules** | `welcome_to_night_city` | Public welcome with 10 Cyberpunk RED roles & 6 Night City districts |
| | `get_cyberpunk_rules` | Official Cyberpunk RED rules, STATs, formulas, cyberware & districts |
| | `register_edgerunner` | Passwordless self-registration (real email) returning `mcpApiKey` + Magic Link |
| | `request_login_code` | Email a 6-digit OTP code (10 min, single-use) to link an existing account |
| | `verify_login_code` | Verify the 6-digit OTP code, bind the MCP session & return `mcpApiKey` |
| | `login_edgerunner` | Authenticate with email + password and bind the MCP session |
| **Workouts & Exercises** | `search_exercises` | Search 876 exercises (English queries) + user's learned local aliases |
| | `log_workout` | Log workouts from natural text, learn local slang, earn XP & story chapters |
| | `list_workouts` | List recent workouts and Night City story chapters |
| **Biomonitor & Reports** | `log_body_measurement` | Log weight, height (auto-BMI), custom date & 11 body zones (including neck & calves) |
| | `get_body_progress` | Measurement history + automatic `deltasVsPrevious`, `deltasVsFirst` & BMI category |
| | `get_progress_report` | Full body + strength report: measurement deltas, total volume, PRs & estimated 1RM |
| **Cyberpunk RED RPG** | `get_edgerunner_dossier` | Complete profile, RPG sheet, cyberware, gigs, avatar & latest biomonitor scan |
| | `update_kyc` | Update fitness goals, experience level, training days & medical notes |
| | `update_rpg_sheet` | Game Master control for all 10 STATs, Role Rank, Humanity, Eddies & notes |
| | `manage_gig` | Create, complete, or fail Night City fitness missions |
| | `grant_cyberware` | Unlock & install Cyberware upgrades for milestones |
| **Avatar & Share Cards** | `update_avatar_profile` | Customize Edgerunner appearance, cybernetics & visual style |
| | `generate_avatar_image_prompt` | Build a tailored text-to-image prompt synced with real physique & cyberware |
| | `publish_summary_card` | Publish a temporary shareable card with real `+kg`/`+reps` deltas & WebP avatar |

**Built-in MCP Prompts:** `onboarding_fixer`, `night_city_gm`, `avatar_director`.

---

## Architecture & Tech Stack

- **Backend:** Java 21 / Quarkus `3.29.4`, `quarkus-mcp-server-http`, JDBI3, SQLite (WAL mode), `quarkus-mailer`, async `cwebp` image worker.
- **Frontend:** Next.js 15 (App Router, TypeScript, Tailwind CSS), exported as a static PWA served directly by Quarkus.
- **Anti-Spam & Security:** 11,700+ disposable email domain blocklist, `+` subaddress blocking, rate-limited registration, PBKDF2 password hashing, SHA-256 hashed MCP API keys & sessions.

---

## Self-Hosting / Local Development

### Prerequisites
- Java 21+ (if running on Java 25, include `--add-opens java.base/java.lang=ALL-UNNAMED`)
- Maven 3.9+
- Node.js 20+
- Optional: `cwebp` (`webp` package) for async WebP avatar compression

### Run Locally
```bash
# 1. Build the Next.js PWA static export into Quarkus resources
cd frontend
npm ci
npm run build
cd ..

# 2. Run tests
mvn test

# 3. Package and start the server
mvn package -DskipTests
java --add-opens java.base/java.lang=ALL-UNNAMED \
  -Dquarkus.http.port=8090 \
  -Dpoketgym.public-url=http://localhost:8090 \
  -Dpoketgym.mail.enabled=false \
  -jar target/quarkus-app/quarkus-run.jar
```

Open `http://localhost:8090` for the Web HUD and `http://localhost:8090/mcp` for the MCP endpoint.

---

## Support the Project

ChromeRep is **100% free, open-source, and ad-free**.
- If ChromeRep helps you stay consistent at the gym, **please give [BookmanTasty/chromerep](https://github.com/BookmanTasty/chromerep) a Star** so more AI agents and lifters can discover it!
- Want to help cover Night City server costs? Support the project via [GitHub Sponsors](https://github.com/sponsors/BookmanTasty).

---

## License

MIT — see [LICENSE](LICENSE).
