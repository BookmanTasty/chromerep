# ChromeRep — Prompts Optimizados para Google Stitch

> **Cómo usar este archivo en Google Stitch (`stitch.withgoogle.com`):**
> 1. Crea un proyecto nuevo en Stitch en modo **Mobile** (390px) para priorizar el uso en el gimnasio.
> 2. Pega primero el **Prompt 1 (Home Night City)** para establecer el sistema de diseño.
> 3. Usa los siguientes prompts en el mismo proyecto para que Stitch mantenga la misma paleta, tipografía y componentes en todas las pantallas.

---

## Sistema de Diseño Base (referencia incluida en cada prompt)
- **Marca:** `CHROMEREP` (Agent-First Cyberpunk RED Gym RPG & Biomonitor)
- **Paleta:** Fondo `#08080c`, tarjetas `#111119`, bordes sutiles `#2a1b24`, acento primario rojo neón `#ff2a4b`, acento secundario cian `#00f0ff`, acento logros/PR amarillo `#fcee0a`, texto principal `#f5f5fa`, texto secundario `#8a8a9e`.
- **Estilo:** Estética táctica *Cyberpunk RED (2045)* limpia y moderna, esquinas ligeramente biseladas, alta legibilidad, contraste alto, números en tipografía monospace (`JetBrains Mono`) y títulos en display geométrica (`Rajdhani` / `Chakra Petch`).

---

## Prompt 1 — Home: Night City Chronicle & Terminal de Entreno

```text
Design a sleek mobile-first dark-mode fitness RPG web app screen for "CHROMEREP", a Cyberpunk RED (2045) Agent-First gym tracker.
Color palette: deep obsidian background #08080c, dark slate cards #111119, neon crimson red primary #ff2a4b, electric cyan secondary #00f0ff, cyber yellow highlights #fcee0a, crisp white text #f5f5fa, muted gray #8a8a9e. Geometric tactical display typography for headings and clean monospace for metrics. High readability for one-handed gym use.

Top sticky HUD bar:
- Brand logo "CHROMEREP" ("REP" in #ff2a4b) on the left.
- Right side: glowing cyan pill "NET ONLINE" and a compact MCP agent status dot.
- Bottom or top navigation tabs with icons: Night City (active), RPG & Avatar, Biomonitor, Historial, Ejercicios, Perfil.

Section 1 — Edgerunner Status Card (clipped tactical corners, thin crimson border):
- Small cyan label: "SECTOR WATSON // SOLO · COMBAT AWARENESS RK.4"
- Handle: "V_Silverhand" with yellow badge "CRED LV.4"
- Slim neon gradient XP progress bar: "180 / 250 XP" and subtitle "12 capítulos · 1,149 €$"

Section 2 — Quick Text Workout Terminal:
- Header "TERMINAL DE ENTRENAMIENTO" with a small cyan chip "Parser Offline + IA".
- Compact row with District dropdown ("Watson") and Date picker.
- Dark monospace textarea pre-filled with:
  "Press banca 4x10 85kg
  Sentadilla 4x8 105kg
  Dominadas 3x12"
- Live parsed preview pills right below showing detected sets ("3 ejercicios · 6,760 kg vol") with cyan weight badges.
- Full-width bold crimson CTA button: "EJECUTAR GIG Y GUARDAR".

Section 3 — Night City Story Feed ("CRÓNICA DE NIGHT CITY"):
- Two episodic story cards with left cyan accent bar:
  - Card 1: "CAP.12 // Hierro Bajo el Neón Rojo", yellow "+188 XP" pill, 3-line immersive cyberpunk narrative about lifting 6,760 kg in Watson, footer showing date, district and "6,760 kg".
  - Card 2: "CAP.11 // Ecos en la Lluvia Ácida", "+145 XP".
```

---

## Prompt 2 — RPG & Avatar Studio (Ficha Cyberpunk RED + Prompts de Imagen)

```text
Continue the CHROMEREP Cyberpunk RED mobile-first dark UI (#08080c background, #111119 panels, #ff2a4b red, #00f0ff cyan, #fcee0a yellow, monospace stats). Design the "RPG & AVATAR" screen.

Section 1 — Official Cyberpunk RED Character Sheet Card:
- Header: "V_Silverhand · SOLO" with Role Ability badge "Combat Awareness · Rank 4".
- Key vitals row with 3 sharp pills: "HP 45 (Herido ≤23)" in red, "DEATH SAVE 7" in cyan, "€$ 1,149" in yellow.
- Compact 5x2 grid displaying all 10 official STATs in dark boxes with monospace numbers:
  INT 6, REF 6, DEX 6, TECH 5, COOL 7, WILL 7, LUCK 6, MOVE 6, BODY 8, EMP 5/6.
- Horizontal "HUMANIDAD" progress bar ("53 / 60" — cyan to red gradient) showing cyberpsychosis resistance.

Section 2 — Active Gigs (Misiones) List:
- Card titled "Operación Hierro en Kabuki" · Fixer: "Regina Jones · Watson" · yellow status badge "ACTIVE".
- Objective highlighted in yellow: "Supera 5,000 kg de volumen en tren superior".
- Footer: "+200 XP · €$ 400" and a crisp cyan outline button "Completar".

Section 3 — Equipped Cyberware Armory:
- 2 compact cards with category tags:
  - "Gorilla Arms" · tag "CYBERLIMBS · BRAZOS · HL -7" · cyan badge "EQUIPADO".
  - "Biomonitor Subdérmico" · tag "FASHIONWARE · ANTEBRAZO · HL 0" · cyan badge "EQUIPADO".

Section 4 — Avatar Studio & Image Generation Prompts:
- Header "ESTUDIO DE AVATAR" with primary red button "GENERAR PROMPT".
- Compact 2-column appearance fields (Complexión, Cabello, Ojos, Ropa, Cromo visible, Escenario).
- Saved Prompt Card: title "V Post-Gig Watson", badge "Por: Agente MCP", monospace prompt preview box, and prominent cyan "Copiar Prompt" button.
```

---

## Prompt 3 — Biomonitor (Peso, Altura, IMC y Medidas Corporales)

```text
Continue the CHROMEREP Cyberpunk RED mobile-first dark UI (#08080c background, #111119 panels, #ff2a4b red, #00f0ff cyan, #fcee0a yellow). Design the "BIOMONITOR" body tracking screen, ultra-clean and easy to use with one hand.

Section 1 — 2x2 KPI Summary Grid:
- "PESO ACTUAL": "78.5 kg" (cyan delta "-0.6 kg")
- "IMC / ALTURA": "24.8" in yellow ("178 cm · Óptimo")
- "ABDOMEN": "84.0 cm" in cyan ("-1.2 cm")
- "PECHO / BRAZO": "102 cm" ("Brazo 38.0 cm")

Section 2 — Interactive Body Zone Scanner Card:
- 4 segmented zone tabs: "1. Peso & Altura", "2. Torso / Abdomen" (active in cyan), "3. Brazos", "4. Piernas".
- Clean minimalist glowing cyan futuristic human body silhouette SVG highlighting the torso/abdomen area, with a live IMC badge below ("IMC EN VIVO: 24.8 · Óptimo").
- 3 spacious measurement input cards for the active zone ("Abdomen", "Cintura", "Pecho"):
  - Each card shows label, subtle previous value ("Ant: 85.2 cm"), large "-" and "+" stepper buttons flanking a centered monospace numeric input ("84.0 cm"), and a cyan live delta caption ("-1.2 cm respecto al último registro").
- Full-width crimson CTA button: "GUARDAR ESCANEO (3)".

Section 3 — Biometric Evolution Chart Card:
- Cyan-bordered card with metric filter pills ("Peso", "IMC", "Abdomen", "Cintura", "Pecho", "Brazo").
- Smooth glowing cyan line chart on a dark subtle grid with labeled data points and dates.

Section 4 — Clean Scan History Cards:
- Stacked cards showing date, yellow "IMC 24.8" pill, and wrapped monospace metric tags ("Peso: 78.5 kg", "Abdomen: 84 cm", "Pecho: 102 cm").
```

---

## Prompt 4 — Tarjeta Compartible Pública Temporal (`/api/cards/{token}`)

```text
Design a high-impact, shareable mobile Cyberpunk RED trading-card web page for "CHROMEREP" opened via a temporary token link from WhatsApp/Telegram. Dark obsidian #08080c background with subtle red (#ff2a4b) and cyan (#00f0ff) neon glow.

Hero Card:
- Square framed cyberpunk Edgerunner avatar portrait with glowing cyan border on top (or left on desktop).
- Tag: "NIGHT CITY DOSSIER // SOLO · WATSON"
- Bold handle: "V_Silverhand"
- Compact HUD pills: yellow "STREET CRED LV.4 (920 XP)", red "HP 45", neutral "HUM 53/60", yellow "€$ 1,149".
- Left-bordered cyan quote block with a 2-sentence Night City chapter narrative.

Hero Progression Card ("PROGRESIÓN DE CARGAS VS SESIÓN ANTERIOR"):
- Header badge in glowing cyan: "+420 kg vol vs anterior".
- 3 sleek exercise rows with unmistakable progression pills:
  1. "Press banca (Barbell Bench Press)" · "4×12 · 85 kg" → glowing cyan pills "+5 kg" and "+8 reps"
  2. "Sentadilla (Barbell Squat)" · "4×8 · 105 kg" → cyan pill "+2.5 kg"
  3. "Dominadas (Pullups)" · "3×12 · peso corporal" → yellow pill "PRIMERA MARCA"

Compact RPG & Biomonitor Footer Card:
- 5x2 monospace grid of the 10 Cyberpunk RED STATs (INT, REF, DEX, TECH, COOL, WILL, LUCK, MOVE, BODY, EMP).
- One-line biomonitor readout: "Peso: 78.5 kg · IMC: 24.8 · Abdomen: 84 cm".
- Glowing red chips for equipped cyberware: "Gorilla Arms", "Kiroshi Optics Mk.2", "Biomonitor Subdérmico".
- Subtle footer: "ENLACE TEMPORAL SEGURO · CADUCA EN 23h 45m · CHROMEREP NIGHT CITY NET".
```

---

## Prompt 5 — Auth & Onboarding Agent-First (MCP Quick-Connect)

```text
Design the login and onboarding screen for "CHROMEREP" (#08080c background, #111119 panel, #ff2a4b red, #00f0ff cyan, #fcee0a yellow), emphasizing an Agent-First MCP workflow.

Centered tactical card:
- Header: "NIGHT CITY // BIOMONITOR v2045" and bold logo "CHROMEREP".
- Featured top or bottom cyan-bordered module: "CONECTA TU AGENTE (MCP)" with short copy "Regístrate y entrena hablando directamente con Antigravity, Claude o Cursor", displaying the endpoint "https://chromerep.bookmantasty.top/mcp" inside a dark code box with a yellow "Copiar JSON" button.
- Clean segmented toggle: "[ ACCESO NET ]" / "[ NUEVO EDGERUNNER ]".
- Email and Password inputs with minimal line icons and a bold crimson CTA button "INICIAR SESIÓN".
```
