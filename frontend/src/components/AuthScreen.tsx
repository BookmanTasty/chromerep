"use client";

import { useState } from "react";
import { ShieldAlert, Cpu, Lock, Mail, User as UserIcon, Copy, Bot, Sparkles, CheckCircle2 } from "lucide-react";
import { api, setStoredToken } from "@/lib/api";
import { CYBERPUNK_ROLES, NIGHT_CITY_DISTRICTS, type UserView } from "@/lib/types";

interface Props {
  onAuthenticated: (user: UserView) => void;
}

export function AuthScreen({ onAuthenticated }: Props) {
  const [mode, setMode] = useState<"login" | "register">("login");
  const [usePasswordLogin, setUsePasswordLogin] = useState(false);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [handle, setHandle] = useState("");
  const [roleClass, setRoleClass] = useState<string>("Solo");
  const [district, setDistrict] = useState<string>("Watson");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [magicSentMsg, setMagicSentMsg] = useState<string | null>(null);
  const [copiedMcp, setCopiedMcp] = useState(false);
  const [connectTab, setConnectTab] = useState<"muse" | "json">("muse");

  const origin =
    typeof window !== "undefined" ? window.location.origin : "https://chromerep.bookmantasty.top";
  const mcpUrl = `${origin}/mcp`;
  const musePrompt = `Crea un conector personalizado para ChromeRep. Su servidor MCP es ${mcpUrl}. Conéctate, llama a welcome_to_night_city para darme la bienvenida con los roles y distritos, y guárdalo como una skill reutilizable llamada "ChromeRep".`;
  const mcpSnippet = JSON.stringify(
    {
      mcpServers: {
        chromerep: {
          url: mcpUrl,
        },
      },
    },
    null,
    2
  );

  function copyMcpConfig() {
    navigator.clipboard?.writeText(connectTab === "muse" ? musePrompt : mcpSnippet);
    setCopiedMcp(true);
    setTimeout(() => setCopiedMcp(false), 1800);
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setMagicSentMsg(null);
    setLoading(true);
    try {
      if (mode === "register") {
        const res = await api.register({ email, handle, roleClass, district });
        if (res.magicLinkSent) {
          setMagicSentMsg(
            res.message ||
              "¡Ficha creada! Revisa tu correo y haz clic en el Magic Link para entrar a Night City."
          );
        } else if (res.token && res.user) {
          setStoredToken(res.token);
          onAuthenticated(res.user);
        }
      } else if (usePasswordLogin) {
        const res = await api.login({ email, password });
        setStoredToken(res.token);
        onAuthenticated(res.user);
      } else {
        const res = await api.requestMagicLink(email);
        setMagicSentMsg(
          res.message ||
            "Si tu correo está registrado en Night City, recibirás tu Magic Link en unos segundos."
        );
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Fallo de conexión con la NET");
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="min-h-screen bg-surface text-on-surface max-w-md mx-auto px-gutter-lg py-gutter-xl flex flex-col justify-center gap-gutter-lg">
      {/* Stitch Centered Tactical Card */}
      <article className="tactical-clip bg-surface-container border border-outline-crimson p-gutter-xl flex flex-col gap-gutter-lg shadow-[0_0_24px_rgba(255,42,75,0.1)]">
        <header className="flex flex-col items-center text-center gap-gutter-xs">
          <span className="font-mono text-label-sm text-secondary uppercase tracking-widest">
            NIGHT CITY // BIOMONITOR v2045
          </span>
          <img
            src="/logo-chromerep.svg"
            alt="CHROMEREP Biomonitor Systems"
            className="w-60 h-auto mx-auto rounded-xs mt-1"
          />
          <p className="text-body-sm text-on-surface-variant font-mono mt-1">
            {mode === "login"
              ? "CONECTA TU NEURAL LINK PARA CONTINUAR TU HISTORIA."
              : "CREA TU FICHA DE EDGERUNNER EN NIGHT CITY."}
          </p>
        </header>

        {/* Stitch Segmented Toggle */}
        <div
          role="tablist"
          aria-label="Modo de acceso"
          className="grid grid-cols-2 gap-gutter-xs bg-surface-container-high p-gutter-xs rounded-sm border border-outline"
        >
          <button
            type="button"
            role="tab"
            aria-selected={mode === "login"}
            onClick={() => {
              setMode("login");
              setError(null);
              setMagicSentMsg(null);
            }}
            className={`min-h-10 px-gutter-sm py-gutter-xs rounded-xs font-mono text-label-sm uppercase transition ${
              mode === "login"
                ? "bg-primary text-on-primary"
                : "text-on-surface-variant hover:text-on-surface"
            }`}
          >
            [ ACCESO NET ]
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={mode === "register"}
            onClick={() => {
              setMode("register");
              setUsePasswordLogin(false);
              setError(null);
              setMagicSentMsg(null);
            }}
            className={`min-h-10 px-gutter-sm py-gutter-xs rounded-xs font-mono text-label-sm uppercase transition ${
              mode === "register"
                ? "bg-secondary text-on-secondary"
                : "text-on-surface-variant hover:text-on-surface"
            }`}
          >
            [ NUEVO EDGERUNNER ]
          </button>
        </div>

        <form onSubmit={handleSubmit} className="flex flex-col gap-gutter-md">
          <label className="flex flex-col gap-gutter-xs">
            <span className="font-mono text-label-sm text-on-surface-variant uppercase">Email</span>
            <div className="relative flex items-center">
              <Mail className="w-4 h-4 text-on-surface-variant absolute left-gutter-md" />
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="v.silverhand@nightcity.net"
                className="w-full min-h-[44px] bg-surface-container-high border border-outline rounded-sm pl-10 pr-gutter-md py-gutter-sm font-mono text-mono-md text-on-surface placeholder:text-on-surface-variant focus:border-secondary focus:outline-none"
              />
            </div>
          </label>

          {mode === "login" && usePasswordLogin && (
            <label className="flex flex-col gap-gutter-xs">
              <span className="font-mono text-label-sm text-on-surface-variant uppercase">
                Password
              </span>
              <div className="relative flex items-center">
                <Lock className="w-4 h-4 text-on-surface-variant absolute left-gutter-md" />
                <input
                  type="password"
                  required
                  minLength={8}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  className="w-full min-h-[44px] bg-surface-container-high border border-outline rounded-sm pl-10 pr-gutter-md py-gutter-sm font-mono text-mono-md text-on-surface placeholder:text-on-surface-variant focus:border-secondary focus:outline-none"
                />
              </div>
            </label>
          )}

          {mode === "register" && (
            <>
              <label className="flex flex-col gap-gutter-xs">
                <span className="font-mono text-label-sm text-on-surface-variant uppercase">
                  Handle / Alias
                </span>
                <div className="relative flex items-center">
                  <UserIcon className="w-4 h-4 text-on-surface-variant absolute left-gutter-md" />
                  <input
                    type="text"
                    required
                    value={handle}
                    onChange={(e) => setHandle(e.target.value)}
                    placeholder="V_Silverhand"
                    className="w-full min-h-[44px] bg-surface-container-high border border-outline rounded-sm pl-10 pr-gutter-md py-gutter-sm font-mono text-mono-md text-on-surface placeholder:text-on-surface-variant focus:border-secondary focus:outline-none"
                  />
                </div>
              </label>

              <div className="grid grid-cols-2 gap-gutter-sm">
                <label className="flex flex-col gap-gutter-xs">
                  <span className="font-mono text-label-sm text-on-surface-variant uppercase">
                    Rol RED
                  </span>
                  <select
                    value={roleClass}
                    onChange={(e) => setRoleClass(e.target.value)}
                    className="w-full min-h-[44px] bg-surface-container-high border border-outline rounded-sm px-gutter-md py-gutter-sm font-mono text-mono-sm text-on-surface focus:border-secondary focus:outline-none"
                  >
                    {CYBERPUNK_ROLES.map((r) => (
                      <option key={r} value={r}>
                        {r}
                      </option>
                    ))}
                  </select>
                </label>

                <label className="flex flex-col gap-gutter-xs">
                  <span className="font-mono text-label-sm text-on-surface-variant uppercase">
                    Distrito
                  </span>
                  <select
                    value={district}
                    onChange={(e) => setDistrict(e.target.value)}
                    className="w-full min-h-[44px] bg-surface-container-high border border-outline rounded-sm px-gutter-md py-gutter-sm font-mono text-mono-sm text-on-surface focus:border-secondary focus:outline-none"
                  >
                    {NIGHT_CITY_DISTRICTS.map((d) => (
                      <option key={d} value={d}>
                        {d}
                      </option>
                    ))}
                  </select>
                </label>
              </div>
            </>
          )}

          {magicSentMsg && (
            <div className="flex items-start gap-2 p-gutter-md bg-secondary-container/40 border border-secondary rounded-sm font-mono text-label-sm text-secondary">
              <CheckCircle2 className="w-4 h-4 shrink-0 mt-0.5 text-secondary" />
              <span>{magicSentMsg}</span>
            </div>
          )}

          {error && (
            <div className="flex items-start gap-2 p-gutter-md bg-primary-container border border-primary rounded-sm font-mono text-label-sm text-on-primary-container">
              <ShieldAlert className="w-4 h-4 shrink-0 mt-0.5 text-primary" />
              <span>{error}</span>
            </div>
          )}

          <button
            type="submit"
            disabled={loading}
            className="w-full min-h-[48px] bg-primary text-on-primary rounded-sm font-mono text-label-lg uppercase tracking-wider flex items-center justify-center gap-2 hover:brightness-110 transition disabled:opacity-50"
          >
            {mode === "login" && !usePasswordLogin ? (
              <Sparkles className="w-4 h-4" />
            ) : (
              <Cpu className="w-4 h-4" />
            )}
            {loading
              ? "CONECTANDO..."
              : mode === "login"
                ? usePasswordLogin
                  ? "INICIAR SESIÓN"
                  : "ENVIAR MAGIC LINK"
                : "REGISTRAR POR MAGIC LINK"}
          </button>

          {mode === "login" && (
            <button
              type="button"
              onClick={() => {
                setUsePasswordLogin((v) => !v);
                setError(null);
                setMagicSentMsg(null);
              }}
              className="text-center font-mono text-[11px] text-on-surface-variant hover:text-secondary transition uppercase"
            >
              {usePasswordLogin
                ? "← Volver a acceso sin contraseña (Magic Link)"
                : "¿Prefieres entrar con contraseña?"}
            </button>
          )}
        </form>
      </article>

      {/* Stitch Agent-First MCP Quick-Connect Module (Muse + Claude/Cursor/Antigravity) */}
      <article className="tactical-clip bg-surface-container border border-outline-cyan p-gutter-lg flex flex-col gap-gutter-sm shadow-[0_0_18px_rgba(0,240,255,0.08)]">
        <div className="flex items-center justify-between gap-2">
          <span className="font-mono text-label-sm text-secondary uppercase flex items-center gap-1.5">
            <Bot className="w-4 h-4" /> CONECTA TU AGENTE (MCP)
          </span>
          <button
            type="button"
            onClick={copyMcpConfig}
            className="px-gutter-sm py-gutter-xs rounded-xs bg-tertiary-container border border-tertiary text-tertiary font-mono text-[11px] uppercase flex items-center gap-1"
          >
            <Copy className="w-3 h-3" />
            {copiedMcp ? "Copiado" : connectTab === "muse" ? "Copiar para Muse" : "Copiar JSON"}
          </button>
        </div>

        <div className="grid grid-cols-2 gap-1 bg-surface-container-high p-1 rounded-xs border border-outline">
          <button
            type="button"
            onClick={() => setConnectTab("muse")}
            className={`py-1.5 font-mono text-[11px] uppercase rounded-xs transition ${
              connectTab === "muse"
                ? "bg-secondary text-on-secondary font-bold"
                : "text-on-surface-variant hover:text-on-surface"
            }`}
          >
            Meta Muse (1 clic)
          </button>
          <button
            type="button"
            onClick={() => setConnectTab("json")}
            className={`py-1.5 font-mono text-[11px] uppercase rounded-xs transition ${
              connectTab === "json"
                ? "bg-secondary text-on-secondary font-bold"
                : "text-on-surface-variant hover:text-on-surface"
            }`}
          >
            Claude / Cursor / JSON
          </button>
        </div>

        <p className="text-body-sm text-on-surface-variant">
          {connectTab === "muse"
            ? "Pega este mensaje en Meta Muse (gratis) para instalar ChromeRep como skill reutilizable y registrarte sin contraseña:"
            : "Añade este servidor MCP en Claude, Cursor, Antigravity o Muse Code:"}
        </p>

        <pre className="p-gutter-md bg-surface-container-high border border-outline rounded-sm font-mono text-[11px] text-on-surface whitespace-pre-wrap break-words">
          {connectTab === "muse" ? musePrompt : mcpSnippet}
        </pre>
      </article>
    </div>
  );
}
