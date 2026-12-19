"use client";

import { useState } from "react";
import { Activity, Bot, Check, Copy, ExternalLink, ShieldCheck, Terminal, Zap } from "lucide-react";

interface Props {
  onOpenApp: () => void;
}

export function LandingPage({ onOpenApp }: Props) {
  const [copied, setCopied] = useState(false);
  const [copiedExample, setCopiedExample] = useState<string | null>(null);

  const origin =
    typeof window !== "undefined" ? window.location.origin : "https://chromerep.bookmantasty.top";
  const mcpUrl = `${origin}/mcp`;
  const musePrompt = `Crea un conector personalizado para ChromeRep. Su servidor MCP es ${mcpUrl}. Conéctate, llama a welcome_to_night_city para mostrarme los 10 roles y 6 distritos, y guárdalo como una skill reutilizable llamada "ChromeRep".`;

  function copyMusePrompt() {
    navigator.clipboard?.writeText(musePrompt);
    setCopied(true);
    setTimeout(() => setCopied(false), 1800);
  }

  function copyExample(id: string, text: string) {
    navigator.clipboard?.writeText(text);
    setCopiedExample(id);
    setTimeout(() => setCopiedExample(null), 1800);
  }

  return (
    <div className="min-h-screen bg-surface text-on-surface flex flex-col">
      {/* Sticky Top Nav */}
      <header className="sticky top-0 z-30 bg-surface/95 backdrop-blur border-b border-outline">
        <div className="max-w-6xl mx-auto px-gutter-lg py-gutter-md flex items-center justify-between gap-4">
          <div className="flex items-center gap-gutter-sm">
            <svg viewBox="-80 -44 160 88" className="w-9 h-5 shrink-0 text-on-surface" aria-hidden="true">
              <polygon points="-74,-22 -58,-38 -42,-38 -42,-24 -52,-14 -52,14 -42,24 -42,38 -58,38 -74,22" fill="currentColor" />
              <polygon points="74,-22 58,-38 42,-38 42,-24 52,-14 52,14 42,24 42,38 58,38 74,22" fill="currentColor" />
              <polygon points="-28,-30 28,-30 40,-12 40,12 28,30 -28,30 -40,12 -40,-12" fill="none" stroke="currentColor" strokeWidth="6" />
              <polygon points="-38,-4 -12,-4 -4,-16 8,16 16,-4 38,-4 38,4 18,4 8,28 -4,-4 -10,4 -38,4" fill="currentColor" />
              <polygon points="18,-38 30,-38 14,-22 2,-22" fill="#ff2a4b" />
            </svg>
            <span className="font-headline text-headline-lg tracking-wider">
              CHROME<span className="text-primary">REP</span>
            </span>
          </div>

          <nav className="hidden md:flex items-center gap-6 font-mono text-label-sm text-on-surface-variant">
            <a href="#como-funciona" className="hover:text-on-surface transition">Cómo funciona</a>
            <a href="#ejemplos" className="hover:text-on-surface transition">Ejemplos</a>
            <a href="#comparativa" className="hover:text-on-surface transition">Comparativa</a>
            <a href="#faq" className="hover:text-on-surface transition">FAQ</a>
            <a href="/llms.txt" className="text-secondary hover:underline">/llms.txt</a>
          </nav>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={copyMusePrompt}
              className="hidden sm:inline-flex items-center gap-1.5 px-3 py-2 rounded-sm bg-secondary-container border border-secondary text-secondary font-mono text-label-sm uppercase"
            >
              <Bot className="w-3.5 h-3.5" />
              {copied ? "Prompt Copiado" : "Conectar MCP"}
            </button>
            <button
              type="button"
              onClick={onOpenApp}
              className="px-4 py-2 rounded-sm bg-primary text-on-primary font-mono text-label-sm uppercase hover:brightness-110 transition"
            >
              Abrir HUD
            </button>
          </div>
        </div>
      </header>

      <main className="flex-1 max-w-6xl w-full mx-auto px-gutter-lg py-10 md:py-16 space-y-16">
        {/* Hero Section (Answer-First GEO Block) */}
        <section className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
          <div className="lg:col-span-7 space-y-6">
            <span className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-secondary-container border border-secondary text-secondary font-mono text-label-sm uppercase">
              PUBLIC MCP SERVER · STREAMABLE HTTP · GRATIS
            </span>

            <h1 className="font-headline text-4xl sm:text-5xl font-bold leading-tight tracking-wide text-on-surface">
              CONVIERTE TU GIMNASIO EN UNA CAMPAÑA DE{" "}
              <span className="text-primary">NIGHT CITY</span> CON TU AGENTE DE IA
            </h1>

            <p className="text-body-md sm:text-base text-on-surface-variant leading-relaxed">
              <strong className="text-on-surface">ChromeRep</strong> (
              <code className="text-secondary font-mono text-xs">https://chromerep.bookmantasty.top/mcp</code>) es
              un tracker de gimnasio <strong className="text-on-surface">Agent-First</strong> gratuito para{" "}
              <strong className="text-on-surface">Meta Muse, Claude, Cursor y Antigravity</strong>. Habla con tu
              agente para registrar series en tu propio argot, subir tus 10 STATs de Cyberpunk RED (2045), medir tu
              evolución corporal y generar tarjetas públicas temporales con tus mejoras reales de kilos y
              repeticiones.
            </p>

            <div className="flex flex-wrap gap-3">
              <button
                type="button"
                onClick={copyMusePrompt}
                className="px-5 py-3 rounded-sm bg-primary text-on-primary font-mono text-label-lg uppercase flex items-center gap-2 hover:brightness-110 transition"
              >
                <Zap className="w-4 h-4" />
                {copied ? "PROMPT COPIADO PARA MUSE" : "COPIAR PROMPT PARA META MUSE"}
              </button>
              <button
                type="button"
                onClick={onOpenApp}
                className="px-5 py-3 rounded-sm bg-secondary-container border border-secondary text-secondary font-mono text-label-lg uppercase flex items-center gap-2 hover:bg-secondary/20 transition"
              >
                <Activity className="w-4 h-4" />
                ABRIR COMPANION HUD
              </button>
            </div>

            {/* Meta Muse 1-Click Prompt Box */}
            <div className="tactical-clip bg-surface-container border border-outline-cyan p-4 space-y-2">
              <div className="flex items-center justify-between gap-2">
                <span className="font-mono text-[11px] text-secondary uppercase">
                  SYS // PROMPT_META_MUSE_1_CLIC
                </span>
                <button
                  type="button"
                  onClick={copyMusePrompt}
                  className="px-2.5 py-1 rounded-xs bg-tertiary-container border border-tertiary text-tertiary font-mono text-[11px] uppercase flex items-center gap-1"
                >
                  {copied ? <Check className="w-3 h-3" /> : <Copy className="w-3 h-3" />}
                  {copied ? "Copiado" : "Copiar"}
                </button>
              </div>
              <p className="font-mono text-xs text-on-surface leading-relaxed">{musePrompt}</p>
            </div>
          </div>

          {/* Right Column: Live Shareable Dossier Card Preview */}
          <div className="lg:col-span-5">
            <article className="tactical-clip bg-surface-container border border-outline-crimson p-5 space-y-4 shadow-[0_0_28px_rgba(255,42,75,0.14)]">
              <div className="flex items-center justify-between font-mono text-[11px]">
                <span className="text-secondary">SYS // PUBLIC_DOSSIER_2045</span>
                <span className="px-2 py-0.5 rounded-full bg-secondary-container border border-secondary text-secondary">
                  LIVE TELEMETRY
                </span>
              </div>

              <div className="flex items-center gap-4">
                <img
                  src="/logo-chromerep.jpg"
                  alt="ChromeRep Edgerunner Avatar"
                  className="w-20 h-20 rounded-sm object-cover border-2 border-secondary shrink-0"
                />
                <div>
                  <p className="font-mono text-[11px] text-secondary uppercase">SOLO · WATSON</p>
                  <h2 className="font-headline text-2xl font-bold text-on-surface">V_Silverhand</h2>
                  <div className="flex flex-wrap gap-1.5 mt-1 font-mono text-[11px]">
                    <span className="px-2 py-0.5 bg-tertiary-container border border-tertiary text-tertiary">
                      CRED LV.4
                    </span>
                    <span className="px-2 py-0.5 bg-primary-container border border-primary text-primary">
                      HP 45
                    </span>
                    <span className="px-2 py-0.5 bg-surface-container-high border border-outline text-on-surface">
                      HUM 53/60
                    </span>
                  </div>
                </div>
              </div>

              <div className="p-3.5 bg-surface-container-high border border-outline rounded-sm space-y-2">
                <div className="flex items-center justify-between font-mono text-[11px]">
                  <span className="text-on-surface-variant">PROGRESIÓN VS SESIÓN ANTERIOR</span>
                  <span className="text-tertiary">BODY +1</span>
                </div>
                <div className="flex items-center justify-between gap-2 flex-wrap">
                  <div>
                    <p className="font-bold text-sm text-on-surface">Press banca (Barbell Bench Press)</p>
                    <p className="font-mono text-xs text-on-surface-variant">4×12 · 85 kg</p>
                  </div>
                  <div className="flex gap-1.5 font-mono text-xs font-bold">
                    <span className="px-2 py-0.5 bg-secondary-container border border-secondary text-secondary">
                      +5 kg
                    </span>
                    <span className="px-2 py-0.5 bg-secondary-container border border-secondary text-secondary">
                      +8 reps
                    </span>
                  </div>
                </div>
              </div>

              <div className="flex flex-wrap gap-1.5 font-mono text-[11px]">
                <span className="px-2 py-1 bg-primary-container border border-outline-crimson text-on-primary-container">
                  Gorilla Arms
                </span>
                <span className="px-2 py-1 bg-primary-container border border-outline-crimson text-on-primary-container">
                  Biomonitor Subdérmico
                </span>
                <span className="px-2 py-1 bg-surface-container-high border border-outline text-on-surface-variant">
                  Imagen WebP · Enlace temporal
                </span>
              </div>
            </article>
          </div>
        </section>

        {/* Quantifiable Proof Strip */}
        <section aria-label="Métricas clave" className="grid grid-cols-2 lg:grid-cols-4 gap-4">
          {[
            ["876", "Ejercicios (free-exercise-db) + argot local"],
            ["20", "Herramientas MCP + 3 Playbooks GM"],
            ["10 STATs", "Reglas oficiales Cyberpunk RED (2045)"],
            ["0 €", "Gratis · PWA offline + MCP público"],
          ].map(([num, label]) => (
            <div key={num} className="tactical-clip bg-surface-container border border-outline p-5">
              <p className="font-headline text-3xl font-bold text-secondary">{num}</p>
              <p className="font-mono text-xs text-on-surface-variant mt-1">{label}</p>
            </div>
          ))}
        </section>

        {/* How It Works */}
        <section id="como-funciona" className="space-y-6">
          <div>
            <p className="font-mono text-label-sm text-secondary uppercase">PROTOCOLO DE DESPLIEGUE // 3 PASOS</p>
            <h2 className="font-headline text-3xl font-bold text-on-surface mt-1">
              Cómo funciona ChromeRep MCP
            </h2>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            {[
              [
                "01",
                "Conecta en Meta Muse, Claude o Cursor",
                "Añade la URL pública https://chromerep.bookmantasty.top/mcp (Streamable HTTP). Tu agente llama a welcome_to_night_city y te registra solo con tu alias y email real — sin formularios ni contraseñas que recordar.",
              ],
              [
                "02",
                "Entrena hablando en tu propio argot",
                "Cuéntale a tu agente lo que has hecho hoy (ej. «4x10 press banca con 85 kg»). El agente consulta los 876 ejercicios, aprende tu argot personal, suma XP/Eddies y narra tu nuevo capítulo en Night City.",
              ],
              [
                "03",
                "Comparte tu tarjeta +kg / +reps con avatar WebP",
                "Al terminar, tu agente genera el prompt de tu avatar según tu físico y Cyberware (y si lo autorizas, usando una foto tuya como referencia) y publica un enlace temporal con tus mejoras exactas.",
              ],
            ].map(([step, title, desc]) => (
              <article key={step} className="tactical-clip bg-surface-container border border-outline p-5 space-y-2">
                <span className="font-mono text-xs text-primary font-bold">PASO {step}</span>
                <h3 className="font-headline text-xl font-bold text-on-surface">{title}</h3>
                <p className="text-body-md text-on-surface-variant leading-relaxed">{desc}</p>
              </article>
            ))}
          </div>
        </section>

        {/* Concrete Copyable Chat Examples */}
        <section id="ejemplos" className="space-y-6">
          <div>
            <p className="font-mono text-label-sm text-secondary uppercase">COMANDOS DE VOZ Y CHAT // EJEMPLOS REALES</p>
            <h2 className="font-headline text-3xl font-bold text-on-surface mt-1">
              Qué puedes pedirle a tu agente IA
            </h2>
            <p className="text-body-md text-on-surface-variant mt-2 max-w-2xl">
              Una vez conectado ChromeRep en Meta Muse, Claude o Cursor, háblale como a tu entrenador personal. Copia cualquiera de estos ejemplos para probar:
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
            {[
              {
                id: "workout",
                tag: "ENTRENAMIENTO + HISTORIA",
                title: "Registrar series con tu argot",
                prompt:
                  "Hoy hice press banca 4x10 con 80kg, jalón al pecho 4x12 55kg y curl con barra 3x12 30kg en Watson. Regístralo en ChromeRep y avanza mi historia.",
              },
              {
                id: "history",
                tag: "MIGRAR HISTORIAL",
                title: "Subir entrenos de días anteriores",
                prompt:
                  "Sube a ChromeRep los entrenamientos y pesos que ya teníamos anotados de esta semana, del más antiguo al más reciente con sus fechas.",
              },
              {
                id: "biomonitor",
                tag: "BIOMONITOR + DELTAS",
                title: "Guardar peso y medidas corporales",
                prompt:
                  "Hoy pesé 79.5 kg, mido 178 cm, abdomen 88 cm, pecho 103 cm y brazo 36.5 cm. Regístralo en mi Biomonitor y dime cuánto he cambiado.",
              },
              {
                id: "report",
                tag: "REPORTES + PRs / 1RM",
                title: "Ver récords y progreso real",
                prompt:
                  "Dame mi reporte completo de ChromeRep: evolución de peso y medidas, volumen total y mis mejores PRs con 1RM estimado.",
              },
              {
                id: "avatar",
                tag: "AVATAR + TARJETA COMPARTIBLE",
                title: "Crear avatar parecido a ti y compartir",
                prompt:
                  "Actualiza mi avatar Cyberpunk RED con mi físico y Cyberware (te autorizo a usar mi foto de referencia), genera la imagen y publícamela en una tarjeta compartible.",
              },
              {
                id: "otp",
                tag: "RECONEXIÓN SIN CONTRASEÑA",
                title: "Vincular tu cuenta en otro chat",
                prompt:
                  "Ya tengo cuenta en ChromeRep con mi correo. Envíame el código de 6 dígitos para vincular este chat sin contraseña.",
              },
            ].map((ex) => (
              <article
                key={ex.id}
                className="tactical-clip bg-surface-container border border-outline p-5 flex flex-col justify-between gap-4 hover:border-secondary/60 transition"
              >
                <div className="space-y-2">
                  <span className="font-mono text-[10px] text-primary uppercase tracking-wider">{ex.tag}</span>
                  <h3 className="font-headline text-lg font-bold text-on-surface">{ex.title}</h3>
                  <p className="font-mono text-xs text-secondary/90 bg-surface-container-high border border-outline/80 rounded-xs p-3 leading-relaxed">
                    “{ex.prompt}”
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => copyExample(ex.id, ex.prompt)}
                  className="self-start px-3 py-1.5 rounded-xs bg-surface-container-high border border-outline hover:border-secondary text-on-surface-variant hover:text-secondary font-mono text-[11px] uppercase flex items-center gap-1.5 transition"
                >
                  {copiedExample === ex.id ? <Check className="w-3.5 h-3.5 text-secondary" /> : <Copy className="w-3.5 h-3.5" />}
                  {copiedExample === ex.id ? "Copiado" : "Copiar ejemplo"}
                </button>
              </article>
            ))}
          </div>
        </section>

        {/* Comparison Table */}
        <section id="comparativa" className="space-y-6">
          <div>
            <p className="font-mono text-label-sm text-secondary uppercase">ANÁLISIS TÁCTICO // COMPARATIVA</p>
            <h2 className="font-headline text-3xl font-bold text-on-surface mt-1">
              ChromeRep MCP vs Apps de Gym Tradicionales
            </h2>
          </div>

          <div className="tactical-clip bg-surface-container border border-outline overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-surface-container-high font-mono text-xs text-secondary uppercase border-b border-outline">
                <tr>
                  <th className="p-4">Capacidad</th>
                  <th className="p-4 text-primary">ChromeRep MCP</th>
                  <th className="p-4 text-on-surface-variant">Apps tradicionales</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-outline">
                {[
                  ["Registro de series", "Conversacional con tu agente IA + argot propio", "Formularios manuales entre series"],
                  ["Protocolo MCP", "Streamable HTTP nativo (20 tools + 3 playbooks)", "Sin soporte MCP"],
                  ["Motivación y rol", "Campaña Cyberpunk RED (10 STATs, Gigs, Cyberware)", "Tablas genéricas"],
                  ["Biomonitor y Reportes", "Peso, IMC, 11 zonas, deltas automáticos y PRs/1RM", "Solo peso o de pago"],
                  ["Tarjetas compartibles", "Enlace temporal con avatar WebP y deltas +kg/+reps", "Capturas estáticas"],
                  ["Precio", "Gratis (0 €)", "Suscripciones mensuales"],
                ].map(([cap, ours, theirs]) => (
                  <tr key={cap}>
                    <td className="p-4 font-semibold text-on-surface">{cap}</td>
                    <td className="p-4 text-secondary font-mono text-xs">{ours}</td>
                    <td className="p-4 text-on-surface-variant text-xs">{theirs}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>

        {/* Honest, GEO-Optimized Semantic FAQ */}
        <section id="faq" className="space-y-6">
          <div>
            <p className="font-mono text-label-sm text-secondary uppercase">BASE DE CONOCIMIENTO // FAQ</p>
            <h2 className="font-headline text-3xl font-bold text-on-surface mt-1">
              Preguntas Frecuentes
            </h2>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {[
              [
                "¿Cómo se conecta ChromeRep a Meta Muse?",
                "Pega en Meta Muse el prompt de 1 clic con la URL https://chromerep.bookmantasty.top/mcp. Muse creará un conector Streamable HTTP, ejecutará welcome_to_night_city y lo guardará como una skill reutilizable llamada ChromeRep.",
              ],
              [
                "¿Qué es un servidor MCP de gimnasio?",
                "Un servidor Model Context Protocol (MCP) expone 20 herramientas seguras para que tu agente de IA (Meta Muse, Claude, Cursor o Antigravity) consulte 876 ejercicios, registre tus entrenos, actualice tu Biomonitor con deltas, genere reportes de PRs/1RM y dirija tu ficha RPG de Cyberpunk RED.",
              ],
              [
                "¿Cómo funciona el registro y acceso sin contraseña?",
                "En la web entras o te registras con tu correo mediante un Magic Link de 1 toque. Desde tu agente IA puedes crear cuenta al instante o, si ya tienes cuenta, pedir un código de 6 dígitos a tu correo para vincular el agente sin contraseña.",
              ],
              [
                "¿Cómo se gestionan mi privacidad y mis datos?",
                "Tus entrenamientos, medidas y ficha RPG son privados y solo tú y el agente que autorices pueden acceder a ellos mediante tu clave personal. Si decides compartir un resumen de entrenamiento, se genera una tarjeta con enlace temporal.",
              ],
            ].map(([q, a]) => (
              <article key={q} className="tactical-clip bg-surface-container border border-outline p-5 space-y-2">
                <h3 className="font-headline text-lg font-bold text-on-surface flex items-start gap-2">
                  <ShieldCheck className="w-5 h-5 text-secondary shrink-0 mt-0.5" />
                  <span>{q}</span>
                </h3>
                <p className="text-body-md text-on-surface-variant leading-relaxed">{a}</p>
              </article>
            ))}
          </div>
        </section>
      </main>

      {/* Footer */}
      <footer className="border-t border-outline bg-surface-container/60 mt-10">
        <div className="max-w-6xl mx-auto px-gutter-lg py-6 flex flex-wrap items-center justify-between gap-4 font-mono text-xs text-on-surface-variant">
          <div className="flex items-center gap-2">
            <Terminal className="w-4 h-4 text-primary" />
            <span>CHROMEREP // NIGHT CITY BIOMONITOR (2045)</span>
          </div>
          <div className="flex flex-wrap items-center gap-4">
            <a
              href="https://github.com/BookmanTasty/chromerep"
              target="_blank"
              rel="noreferrer"
              className="hover:text-secondary flex items-center gap-1"
            >
              ⭐ GitHub <ExternalLink className="w-3 h-3" />
            </a>
            <a
              href="https://github.com/sponsors/BookmanTasty"
              target="_blank"
              rel="noreferrer"
              className="hover:text-primary flex items-center gap-1"
            >
              ♡ Sponsor <ExternalLink className="w-3 h-3" />
            </a>
            <a href="/llms.txt" className="hover:text-secondary flex items-center gap-1">
              /llms.txt <ExternalLink className="w-3 h-3" />
            </a>
            <a href="/.well-known/mcp.json" className="hover:text-secondary flex items-center gap-1">
              /.well-known/mcp.json <ExternalLink className="w-3 h-3" />
            </a>
            <a href="/robots.txt" className="hover:text-secondary">
              /robots.txt
            </a>
            <button type="button" onClick={onOpenApp} className="text-primary hover:underline">
              Entrar al HUD →
            </button>
          </div>
        </div>
      </footer>
    </div>
  );
}
