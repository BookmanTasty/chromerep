# ChromeRep — Brief de Diseño UI/UX

> **Producto:** ChromeRep (`https://chromerep.bookmantasty.top`)  
> **Concepto:** Plataforma **Agent-First** de seguimiento de gimnasio ambientada en el universo **Cyberpunk RED (Night City, 2045)**, donde cada entrenamiento real avanza la historia y la ficha RPG de tu *Edgerunner*.

---

## 1. Visión y Diferenciador

- **Agent-First (MCP):** El usuario interactúa principalmente hablando con su agente de IA (Antigravity, Claude, Cursor, etc.), quien registra entrenamientos, medidas, misiones (*Gigs*), implantes (*Cyberware*) y genera su avatar.
- **PWA Companion HUD:** La web app es el **HUD táctico visual** en tiempo real (instalable en móvil, *local-first* y utilizable offline en el gimnasio) donde el usuario consulta su evolución, su ficha de rol, sus gráficas biométricas y sus prompts/tarjetas visuales.
- **Gancho emocional:** Entrenar no es solo rellenar una hoja de cálculo; cada kilo levantado y cada centímetro ganado sube tus **10 STATs de Cyberpunk RED**, desbloquea **Cyberware**, completa **Gigs** y evoluciona el **avatar visual** de tu personaje.

---

## 2. Dirección de Arte y Estilo Visual

- **Temática:** Cyberpunk RED / Biomonitor / Terminal táctica de Night City (2045).
- **Paleta de referencia actual (abierta a refinamiento):**
  - Fondo principal: `#08080c` (obsidiana profunda)
  - Superficies / Cards: `#111119` (gris azulado oscuro)
  - Acento primario: `#ff2a4b` (rojo neón *Cyberpunk RED*)
  - Acento secundario (datos / progreso positivo): `#00f0ff` (cian eléctrico)
  - Acento terciario (Street Cred / Eddies / PRs): `#fcee0a` (amarillo cyber)
  - Texto secundario: `#8a8a9e`
- **Tipografía:**
  - Títulos / Display: geométrica, angular y contundente (ej. *Rajdhani*, *Orbitron* o *Chakra Petch*).
  - Datos, métricas y badges: monospace limpia (ej. *JetBrains Mono* o *Space Mono*).
- **Principio clave de UX:** Estética inmersiva **sin sacrificar legibilidad ni velocidad**. Debe poder usarse con una sola mano en el gimnasio entre series, con alto contraste, áreas táctiles amplias y jerarquía visual clara.

---

## 3. Mapa de Pantallas y Componentes

### 0. Acceso & Conexión MCP (`AuthScreen`)
- Login y registro por **email + password** (Handle de Edgerunner, Rol Cyberpunk RED y Distrito inicial).
- Bloque destacado **"Conectar con tu Agente (MCP)"** con botón de copiar configuración JSON en 1 clic (permite auto-registro directo desde el agente sin usar formularios web).

### 1. Night City — Home, Crónica y Terminal de Texto (`NightCityPanel`)
- **Cabecera de estado del Edgerunner:** Handle, Rol, Distrito actual, nivel de **Street Cred** y barra de progreso de **XP**.
- **Terminal rápida por texto:** Área de texto libre (ej. `Press banca 4x10 80kg`) con selector de distrito/fecha, interruptor de modo IA híbrido y **panel de previsualización en vivo** (series, reps y kg detectados al instante offline).
- **Crónica de Night City:** Feed tipo episodios/capítulos (`CAP.01`, `CAP.02`...) con narrativa inmersiva, volumen movido y XP ganado.

### 2. RPG & Avatar (`RpgAvatarPanel`)
- **Ficha oficial Cyberpunk RED:**
  - Grid de **10 STATs**: `INT`, `REF`, `DEX`, `TECH`, `COOL`, `WILL`, `LUCK`, `MOVE`, `BODY`, `EMP`.
  - Indicadores derivados: **HP**, umbral de *Seriously Wounded*, **Death Save**, **Eddies (`€$`)**, **Role Ability + Rank** y barra visual de **Humanidad** (riesgo de ciberpsicosis).
- **Tablón de Gigs (Misiones):** Contratos creados por el agente/Fixer con objetivo físico concreto, recompensa en XP/Eddies y botón de completar.
- **Armería de Cyberware:** Tarjetas por categoría oficial (*Fashionware, Neuralware, Cyberoptics, Cyberlimbs*, etc.) con coste de Humanidad (`HL`), efecto, lore y toggle *Equipado / Guardado*.
- **Estudio de Avatar:** Formulario compacto de apariencia (complexión, cabello, ojos, ropa, cromo visible, escenario, estilo) + botón **"Generar Prompt"** + tarjetas de prompts versionados con botón de copiar en 1 clic.

### 3. Biomonitor — Peso, Altura, IMC y Medidas (`BiomonitorPanel`)
- **KPIs superiores:** Peso actual, IMC + altura, Abdomen/Cintura, Pecho/Brazo.
- **Escaneo guiado por zonas (mobile-first):**
  - **Silueta corporal interactiva** + 4 pestañas (*Peso & Altura*, *Torso/Abdomen*, *Brazos*, *Piernas*).
  - Cada campo muestra el **último valor registrado**, botones táctiles `- / +`, **delta en vivo** (`-0.5 cm`, `+0.3 kg`) e **IMC calculado al vuelo** con etiqueta de estado.
- **Gráfica de evolución:** Selector de métrica (Peso, IMC, Abdomen, Cintura, Pecho, Cadera, Brazo, Muslo).
- **Historial en tarjetas limpias** con badges por zona medida.

### 4. Historial & Calendario (`HistoryPanel`)
- Filtro por mes, resumen de sesiones/series/volumen total.
- Tarjetas de entrenamientos con lista de ejercicios (`Argot local (Canonical English Name)`), series, reps y peso.

### 5. Databank de Ejercicios (`DatabankPanel`)
- Buscador sobre **876 ejercicios** (`free-exercise-db`) con filtro por músculo, instrucciones desplegables, creación de ejercicios personalizados y acción rápida **"Usar"** para enviarlo a la terminal.

### 6. Perfil, KYC, Neural Link IA y MCP Access (`ProfileKycPanel`)
- **MCP Agent Access:** Generación y revocación de API Keys personales (`pgym_...`) + endpoint listo para copiar.
- **Neural Link IA:** Selector de proveedor (Gemini, OpenAI, Groq, OpenRouter, Ollama) y botón de prueba.
- **Perfil de Edgerunner** y **Ficha KYC** (identidad, objetivo físico, contacto de emergencia, notas médicas) con badge `PENDING` / `VERIFIED`.

### 7. Tarjeta Resumen Pública Temporal (`/api/cards/{token}`) *(Alta prioridad visual)*
- Página pública compartible (enlace con token temporal, pensada para abrir en móvil desde WhatsApp/Telegram/Chat del agente).
- Debe lucir como una **trading card / ficha coleccionable de Cyberpunk RED**:
  - **Foto del avatar generada por el agente** (servida en WebP optimizado).
  - **Bloque protagonista de progresión de cargas:** pills visuales de mejora respecto a la sesión anterior (**`+5 kg`**, **`+8 reps`**, **`+320 kg vol`**, **`PRIMERA MARCA`**).
  - Resumen narrativo del capítulo, los **10 STATs**, HP/Humanidad/Eddies, Biomonitor y chips de Cyberware equipado.
  - Pie con fecha de caducidad del enlace temporal.

---

## 4. Roadmap UI Próximo (para dejar previsto en el sistema de diseño)

- **Gráficas de progresión de cargas y PRs por ejercicio** (evolución de peso máximo, 1RM estimado y volumen por `exerciseId`).
- **Estados offline / sincronización** claros en la barra superior (`NET ONLINE` / `LOCAL OFFLINE` / `Sync pendiente`).

---

## 5. Restricciones Técnicas y Entregables Esperados

- **Stack Frontend:** Next.js 15 (App Router) + React 19 + TypeScript + Tailwind CSS (exportación estática PWA).
- **Responsive:** Diseño **Mobile-First** (375px–430px como caso principal en el gimnasio) con adaptación limpia a Desktop (1280px+).
- **Entregables ideales del diseñador:**
  1. Design System ligero (tokens de color, tipografía, espaciados, bordes/cortes, botones, inputs, badges de progreso `+kg / +reps` y estados).
  2. Prototipo móvil + desktop de las pantallas clave (especialmente **Home Night City**, **RPG & Avatar**, **Biomonitor** y la **Tarjeta Compartible `/api/cards/{token}`**).
  3. Silueta corporal SVG interactiva mejorada para el Biomonitor y propuesta de logotipo/icono PWA para **ChromeRep**.
