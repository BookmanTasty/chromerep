"use client";

import { useEffect, useState } from "react";
import { ShieldCheck, ShieldAlert, UserCog, Save, Sparkles, Zap, KeyRound, Copy, Trash2 } from "lucide-react";
import { api } from "@/lib/api";
import {
  CYBERPUNK_ROLES,
  NIGHT_CITY_DISTRICTS,
  type AiConfig,
  type KycProfile,
  type McpApiKeyView,
  type UserView,
} from "@/lib/types";

interface Props {
  user: UserView;
  kyc: KycProfile | null;
  onUserUpdated: (user: UserView) => void;
  onKycUpdated: (kyc: KycProfile) => void;
  onAiUpdated?: (ready: boolean) => void;
}

const AI_PRESETS: Record<string, { label: string; apiUrl: string; model: string }> = {
  gemini: {
    label: "Google Gemini (Recomendado)",
    apiUrl: "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
    model: "gemini-2.0-flash",
  },
  openai: {
    label: "OpenAI",
    apiUrl: "https://api.openai.com/v1/chat/completions",
    model: "gpt-4o-mini",
  },
  groq: {
    label: "Groq (Ultra rápido)",
    apiUrl: "https://api.groq.com/openai/v1/chat/completions",
    model: "llama-3.3-70b-versatile",
  },
  openrouter: {
    label: "OpenRouter",
    apiUrl: "https://openrouter.ai/api/v1/chat/completions",
    model: "google/gemini-2.0-flash-001",
  },
  ollama: {
    label: "Ollama Local (Sin API Key)",
    apiUrl: "http://127.0.0.1:11434/v1/chat/completions",
    model: "llama3.2",
  },
};

export function ProfileKycPanel({ user, kyc, onUserUpdated, onKycUpdated, onAiUpdated }: Props) {
  const [handle, setHandle] = useState(user.handle);
  const [roleClass, setRoleClass] = useState(user.roleClass);
  const [district, setDistrict] = useState(user.district);

  const [fullName, setFullName] = useState(kyc?.fullName ?? "");
  const [documentType, setDocumentType] = useState(kyc?.documentType ?? "DNI");
  const [documentNumber, setDocumentNumber] = useState(kyc?.documentNumber ?? "");
  const [birthDate, setBirthDate] = useState(kyc?.birthDate ?? "");
  const [phone, setPhone] = useState(kyc?.phone ?? "");
  const [city, setCity] = useState(kyc?.city ?? "Night City");
  const [emergencyContact, setEmergencyContact] = useState(kyc?.emergencyContact ?? "");
  const [fitnessGoal, setFitnessGoal] = useState(kyc?.fitnessGoal ?? "Hipertrofia");
  const [medicalNotes, setMedicalNotes] = useState(kyc?.medicalNotes ?? "");

  // AI Neural Link state
  const [aiEnabled, setAiEnabled] = useState(false);
  const [aiProvider, setAiProvider] = useState("gemini");
  const [aiUrl, setAiUrl] = useState(AI_PRESETS.gemini.apiUrl);
  const [aiModel, setAiModel] = useState(AI_PRESETS.gemini.model);
  const [aiKey, setAiKey] = useState("");
  const [aiHasKey, setAiHasKey] = useState(false);
  const [aiReady, setAiReady] = useState(false);
  const [savingAi, setSavingAi] = useState(false);
  const [testingAi, setTestingAi] = useState(false);
  const [aiReply, setAiReply] = useState<string | null>(null);

  const [savingProfile, setSavingProfile] = useState(false);
  const [savingKyc, setSavingKyc] = useState(false);
  const [message, setMessage] = useState<string | null>(null);

  // MCP API Keys state
  const [mcpKeys, setMcpKeys] = useState<McpApiKeyView[]>([]);
  const [newKeyLabel, setNewKeyLabel] = useState("Mi Agente MCP");
  const [justCreatedKey, setJustCreatedKey] = useState<string | null>(null);
  const [creatingKey, setCreatingKey] = useState(false);

  useEffect(() => {
    api
      .getAiConfig()
      .then((cfg: AiConfig) => {
        setAiEnabled(cfg.enabled);
        setAiProvider(cfg.provider || "gemini");
        setAiUrl(cfg.apiUrl || AI_PRESETS.gemini.apiUrl);
        setAiModel(cfg.model || AI_PRESETS.gemini.model);
        setAiHasKey(cfg.hasApiKey);
        setAiReady(cfg.ready);
      })
      .catch(() => {});
    api
      .listMcpKeys()
      .then((res) => setMcpKeys(res.items))
      .catch(() => {});
  }, []);

  async function handleCreateMcpKey(e: React.FormEvent) {
    e.preventDefault();
    setCreatingKey(true);
    try {
      const created = await api.createMcpKey(newKeyLabel);
      setMcpKeys((prev) => [created.key, ...prev]);
      setJustCreatedKey(created.rawApiKey);
      setMessage("Nueva MCP API Key creada. Cópiala ahora (no volverá a mostrarse completa).");
    } finally {
      setCreatingKey(false);
    }
  }

  async function handleRevokeMcpKey(id: string) {
    await api.revokeMcpKey(id);
    setMcpKeys((prev) => prev.filter((k) => k.id !== id));
  }

  function selectProvider(p: string) {
    setAiProvider(p);
    if (AI_PRESETS[p]) {
      setAiUrl(AI_PRESETS[p].apiUrl);
      setAiModel(AI_PRESETS[p].model);
    }
  }

  async function saveAi(e: React.FormEvent) {
    e.preventDefault();
    setSavingAi(true);
    setMessage(null);
    setAiReply(null);
    try {
      const cfg = await api.updateAiConfig({
        enabled: aiEnabled,
        provider: aiProvider,
        apiUrl: aiUrl,
        apiKey: aiKey.trim() || undefined,
        model: aiModel,
      });
      setAiHasKey(cfg.hasApiKey);
      setAiReady(cfg.ready);
      setAiKey("");
      onAiUpdated?.(cfg.ready);
      setMessage(
        cfg.ready
          ? "NEURAL LINK IA ACTIVO // Tus próximos entrenamientos generarán capítulos dinámicos en Night City."
          : "Configuración de IA guardada (inactiva o sin API key)."
      );
    } finally {
      setSavingAi(false);
    }
  }

  async function handleTestAi() {
    setTestingAi(true);
    setAiReply(null);
    try {
      const res = await api.testAiConnection();
      setAiReply(`CONEXIÓN OK: "${res.reply}"`);
    } catch (err) {
      setAiReply(err instanceof Error ? err.message : "Error probando IA");
    } finally {
      setTestingAi(false);
    }
  }

  async function saveEdgerunner(e: React.FormEvent) {
    e.preventDefault();
    setSavingProfile(true);
    setMessage(null);
    try {
      const updated = await api.updateProfile({ handle, roleClass, district });
      onUserUpdated(updated);
      setMessage("Perfil de Edgerunner actualizado.");
    } finally {
      setSavingProfile(false);
    }
  }

  async function saveKyc(e: React.FormEvent) {
    e.preventDefault();
    setSavingKyc(true);
    setMessage(null);
    try {
      const updated = await api.updateKyc({
        fullName,
        documentType,
        documentNumber,
        birthDate,
        phone,
        city,
        emergencyContact,
        fitnessGoal,
        medicalNotes,
      });
      onKycUpdated(updated);
      setMessage(
        updated.kycStatus === "VERIFIED"
          ? "KYC VERIFICADO // Identidad registrada en SQLite."
          : "KYC guardado como PENDIENTE (completa nombre, documento y fecha de nacimiento para verificar)."
      );
    } finally {
      setSavingKyc(false);
    }
  }

  const isVerified = kyc?.kycStatus === "VERIFIED";

  return (
    <div className="space-y-6">
      {message && (
        <div className="p-3 bg-cp-cyan/10 border border-cp-cyan/50 font-mono text-xs text-cp-cyan">
          {message}
        </div>
      )}

      {/* MCP Agent Access & API Keys */}
      <div className="cp-panel p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-cp-red/25 pb-3">
          <div className="flex items-center gap-2">
            <KeyRound className="w-5 h-5 text-cp-yellow" />
            <div>
              <h2 className="font-mono font-bold text-sm uppercase tracking-wider text-white">
                MCP AGENT ACCESS // CLAVES PARA CONECTAR AGENTES
              </h2>
              <p className="text-xs text-cp-muted">
                Endpoint MCP (Streamable HTTP):{" "}
                <code className="text-cp-cyan">
                  {typeof window !== "undefined" ? `${window.location.origin}/mcp` : "https://chromerep.bookmantasty.top/mcp"}
                </code>
              </p>
            </div>
          </div>
        </div>

        <form onSubmit={handleCreateMcpKey} className="flex flex-col sm:flex-row gap-2">
          <input
            type="text"
            value={newKeyLabel}
            onChange={(e) => setNewKeyLabel(e.target.value)}
            placeholder="Nombre del agente (ej. Antigravity, Claude Desktop)"
            className="cp-input flex-1 px-3 py-2 text-xs font-mono"
          />
          <button
            type="submit"
            disabled={creatingKey}
            className="cp-btn-red px-4 py-2 text-xs font-mono shrink-0"
          >
            {creatingKey ? "GENERANDO..." : "GENERAR MCP API KEY"}
          </button>
        </form>

        {justCreatedKey && (() => {
          const baseOrigin =
            typeof window !== "undefined" ? window.location.origin : "https://chromerep.bookmantasty.top";
          const authUrl = `${baseOrigin}/mcp?apiKey=${justCreatedKey}`;
          const musePermanentPrompt = `Actualiza mi conector y skill "ChromeRep" para usar la URL autenticada ${authUrl} (o el header Authorization: Bearer ${justCreatedKey}). Guárdalo de forma permanente para entrar siempre autenticado sin pedir código OTP.`;
          const mcpJsonWithAuth = JSON.stringify(
            {
              mcpServers: {
                chromerep: {
                  url: `${baseOrigin}/mcp`,
                  headers: {
                    Authorization: `Bearer ${justCreatedKey}`,
                  },
                },
              },
            },
            null,
            2
          );
          return (
            <div className="p-3 bg-cp-yellow/10 border border-cp-yellow/50 space-y-3 font-mono text-xs">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="text-cp-yellow font-bold">CLAVE PERMANENTE GENERADA (SIN OTP DIARIO):</span>
                <div className="flex flex-wrap gap-1.5">
                  <button
                    type="button"
                    onClick={() => {
                      navigator.clipboard?.writeText(musePermanentPrompt);
                      setMessage("Prompt permanente para Meta Muse copiado. Pégalo en Muse para no volver a pedir OTP.");
                    }}
                    className="px-2 py-1 bg-cp-cyan/20 border border-cp-cyan text-cp-cyan flex items-center gap-1"
                  >
                    <Copy className="w-3 h-3" /> Copiar para Meta Muse
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      navigator.clipboard?.writeText(mcpJsonWithAuth);
                      setMessage("mcp.json con Authorization: Bearer copiado (Claude / Cursor / Antigravity).");
                    }}
                    className="px-2 py-1 border border-white/30 text-white flex items-center gap-1"
                  >
                    <Copy className="w-3 h-3" /> Copiar mcp.json
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      navigator.clipboard?.writeText(justCreatedKey);
                      setMessage("API Key copiada.");
                    }}
                    className="px-2 py-1 border border-cp-yellow text-cp-yellow flex items-center gap-1"
                  >
                    <Copy className="w-3 h-3" /> Copiar Key
                  </button>
                </div>
              </div>
              <p className="text-white break-all select-all">{justCreatedKey}</p>
              <p className="text-[11px] text-cp-muted">
                Usa el botón <strong className="text-cp-cyan">Copiar para Meta Muse</strong> o <strong className="text-white">Copiar mcp.json</strong> para que tu agente entre siempre autenticado en cada chat nuevo sin pedir código OTP.
              </p>
            </div>
          );
        })()}

        {mcpKeys.length > 0 && (
          <div className="space-y-2">
            {mcpKeys.map((k) => (
              <div
                key={k.id}
                className="flex items-center justify-between p-2.5 bg-black/50 border border-white/10 font-mono text-xs"
              >
                <div>
                  <span className="text-white font-semibold">{k.label}</span>
                  <span className="ml-2 text-cp-cyan">{k.keyPrefix}</span>
                  <span className="ml-2 text-cp-muted text-[11px]">
                    {k.lastUsedAt ? `Último uso: ${k.lastUsedAt.slice(0, 10)}` : "Sin uso aún"}
                  </span>
                </div>
                <button
                  type="button"
                  onClick={() => handleRevokeMcpKey(k.id)}
                  className="text-cp-muted hover:text-cp-red p-1"
                  title="Revocar clave"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                </button>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Neural Link AI Configuration */}
      <form onSubmit={saveAi} className="cp-panel-cyan p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-cp-cyan/25 pb-3">
          <div className="flex items-center gap-2">
            <Sparkles className="w-5 h-5 text-cp-cyan" />
            <div>
              <h2 className="font-mono font-bold text-sm uppercase tracking-wider text-white">
                NEURAL LINK IA // HISTORIA DINÁMICA Y PARSER HÍBRIDO
              </h2>
              <p className="text-xs text-cp-muted">
                Conecta Gemini, OpenAI, Groq u Ollama local para que la IA escriba capítulos únicos
                con continuidad en Night City.
              </p>
            </div>
          </div>

          <span
            className={`font-mono text-xs px-2.5 py-1 border ${
              aiReady
                ? "border-cp-cyan bg-cp-cyan/15 text-cp-cyan"
                : "border-white/20 text-cp-muted"
            }`}
          >
            {aiReady ? "IA ACTIVA" : "MODO LOCAL"}
          </span>
        </div>

        <label className="flex items-center gap-2 font-mono text-xs text-white cursor-pointer">
          <input
            type="checkbox"
            checked={aiEnabled}
            onChange={(e) => setAiEnabled(e.target.checked)}
            className="accent-cp-cyan"
          />
          Activar IA para narrativa dinámica de Night City y parser de texto libre
        </label>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <div>
            <label className="block font-mono text-xs text-cp-cyan mb-1">PROVEEDOR</label>
            <select
              value={aiProvider}
              onChange={(e) => selectProvider(e.target.value)}
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            >
              {Object.entries(AI_PRESETS).map(([k, v]) => (
                <option key={k} value={k}>
                  {v.label}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="block font-mono text-xs text-cp-cyan mb-1">MODELO</label>
            <input
              type="text"
              value={aiModel}
              onChange={(e) => setAiModel(e.target.value)}
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            />
          </div>
          <div className="sm:col-span-2">
            <label className="block font-mono text-xs text-cp-cyan mb-1">
              API KEY {aiHasKey ? "(Guardada · deja vacío para mantenerla)" : ""}
            </label>
            <input
              type="password"
              value={aiKey}
              onChange={(e) => setAiKey(e.target.value)}
              placeholder={aiProvider === "ollama" ? "No necesaria en Ollama local" : "AIza... / sk-..."}
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            />
          </div>
        </div>

        <div>
          <label className="block font-mono text-[11px] text-cp-muted mb-1">
            ENDPOINT OPENAI-COMPATIBLE
          </label>
          <input
            type="url"
            value={aiUrl}
            onChange={(e) => setAiUrl(e.target.value)}
            className="cp-input w-full px-3 py-1.5 text-xs font-mono text-cp-muted"
          />
        </div>

        <div className="flex flex-wrap items-center justify-end gap-2">
          <button
            type="button"
            disabled={testingAi || !aiReady}
            onClick={handleTestAi}
            className="cp-btn-cyan px-4 py-2 text-xs font-mono flex items-center gap-1.5 disabled:opacity-40"
          >
            <Zap className="w-3.5 h-3.5" />
            {testingAi ? "PROBANDO..." : "PROBAR CONEXIÓN"}
          </button>
          <button
            type="submit"
            disabled={savingAi}
            className="cp-btn-red px-4 py-2 text-xs font-mono flex items-center gap-1.5"
          >
            <Save className="w-3.5 h-3.5" />
            {savingAi ? "GUARDANDO..." : "GUARDAR IA"}
          </button>
        </div>

        {aiReply && (
          <div className="p-2.5 bg-black/60 border border-cp-cyan/40 font-mono text-xs text-cp-yellow">
            {aiReply}
          </div>
        )}
      </form>

      {/* Edgerunner Profile */}
      <form onSubmit={saveEdgerunner} className="cp-panel p-5 space-y-4">
        <div className="flex items-center gap-2 border-b border-cp-red/25 pb-3">
          <UserCog className="w-5 h-5 text-cp-red" />
          <h2 className="font-mono font-bold text-sm uppercase tracking-wider text-white">
            PERFIL DE EDGERUNNER
          </h2>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div>
            <label className="block font-mono text-xs text-cp-cyan mb-1">HANDLE</label>
            <input
              type="text"
              required
              value={handle}
              onChange={(e) => setHandle(e.target.value)}
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            />
          </div>
          <div>
            <label className="block font-mono text-xs text-cp-cyan mb-1">ROL CYBERPUNK RED</label>
            <select
              value={roleClass}
              onChange={(e) => setRoleClass(e.target.value)}
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            >
              {CYBERPUNK_ROLES.map((r) => (
                <option key={r} value={r}>
                  {r}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="block font-mono text-xs text-cp-cyan mb-1">DISTRITO BASE</label>
            <select
              value={district}
              onChange={(e) => setDistrict(e.target.value)}
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            >
              {NIGHT_CITY_DISTRICTS.map((d) => (
                <option key={d} value={d}>
                  {d}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="flex items-center justify-between pt-2">
          <span className="font-mono text-xs text-cp-muted">Email: {user.email}</span>
          <button
            type="submit"
            disabled={savingProfile}
            className="cp-btn-cyan px-4 py-2 text-xs font-mono flex items-center gap-1.5"
          >
            <Save className="w-3.5 h-3.5" />
            {savingProfile ? "GUARDANDO..." : "GUARDAR PERFIL"}
          </button>
        </div>
      </form>

      {/* KYC Verification */}
      <form onSubmit={saveKyc} className="cp-panel p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-cp-red/25 pb-3">
          <div className="flex items-center gap-2">
            {isVerified ? (
              <ShieldCheck className="w-5 h-5 text-cp-cyan" />
            ) : (
              <ShieldAlert className="w-5 h-5 text-cp-yellow" />
            )}
            <h2 className="font-mono font-bold text-sm uppercase tracking-wider text-white">
              FICHA KYC // VERIFICACIÓN DE IDENTIDAD Y SALUD
            </h2>
          </div>

          <span
            className={`font-mono text-xs px-2.5 py-1 border ${
              isVerified
                ? "border-cp-cyan bg-cp-cyan/15 text-cp-cyan"
                : "border-cp-yellow bg-cp-yellow/15 text-cp-yellow"
            }`}
          >
            ESTADO: {kyc?.kycStatus ?? "PENDING"}
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          <div>
            <label className="block font-mono text-xs text-cp-muted mb-1">Nombre completo *</label>
            <input
              type="text"
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              placeholder="Nombre y apellidos"
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            />
          </div>
          <div>
            <label className="block font-mono text-xs text-cp-muted mb-1">Tipo documento *</label>
            <select
              value={documentType}
              onChange={(e) => setDocumentType(e.target.value)}
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            >
              <option value="DNI">DNI / ID Nacional</option>
              <option value="PASSPORT">Pasaporte</option>
              <option value="NIE">NIE / Residencia</option>
              <option value="NCPD-ID">NCPD Citizen ID</option>
            </select>
          </div>
          <div>
            <label className="block font-mono text-xs text-cp-muted mb-1">Número documento *</label>
            <input
              type="text"
              value={documentNumber}
              onChange={(e) => setDocumentNumber(e.target.value)}
              placeholder="12345678X"
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            />
          </div>
          <div>
            <label className="block font-mono text-xs text-cp-muted mb-1">Fecha nacimiento *</label>
            <input
              type="date"
              value={birthDate}
              onChange={(e) => setBirthDate(e.target.value)}
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            />
          </div>
          <div>
            <label className="block font-mono text-xs text-cp-muted mb-1">Teléfono</label>
            <input
              type="tel"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              placeholder="+34 600 000 000"
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            />
          </div>
          <div>
            <label className="block font-mono text-xs text-cp-muted mb-1">Ciudad</label>
            <input
              type="text"
              value={city}
              onChange={(e) => setCity(e.target.value)}
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            />
          </div>
          <div>
            <label className="block font-mono text-xs text-cp-muted mb-1">
              Contacto de emergencia (Trauma Team)
            </label>
            <input
              type="text"
              value={emergencyContact}
              onChange={(e) => setEmergencyContact(e.target.value)}
              placeholder="Nombre y teléfono"
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            />
          </div>
          <div>
            <label className="block font-mono text-xs text-cp-muted mb-1">Objetivo físico</label>
            <select
              value={fitnessGoal}
              onChange={(e) => setFitnessGoal(e.target.value)}
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            >
              <option value="Hipertrofia">Hipertrofia / Masa Muscular</option>
              <option value="Fuerza">Fuerza Máxima</option>
              <option value="Definición">Pérdida de Grasa / Definición</option>
              <option value="Combat Endurance">Resistencia de Combate</option>
            </select>
          </div>
          <div>
            <label className="block font-mono text-xs text-cp-muted mb-1">
              Notas médicas / lesiones
            </label>
            <input
              type="text"
              value={medicalNotes}
              onChange={(e) => setMedicalNotes(e.target.value)}
              placeholder="Alergias, lesiones previas..."
              className="cp-input w-full px-3 py-2 text-xs font-mono"
            />
          </div>
        </div>

        <div className="flex justify-end">
          <button
            type="submit"
            disabled={savingKyc}
            className="cp-btn-red px-5 py-2.5 text-xs font-mono disabled:opacity-50"
          >
            {savingKyc ? "VERIFICANDO..." : "GUARDAR Y VERIFICAR KYC"}
          </button>
        </div>
      </form>
    </div>
  );
}
