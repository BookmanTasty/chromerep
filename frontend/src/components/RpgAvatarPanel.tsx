"use client";

import { useEffect, useState } from "react";
import {
  CheckCircle2,
  Copy,
  Cpu,
  Heart,
  Image as ImageIcon,
  Shield,
  Sparkles,
  Swords,
  Trash2,
} from "lucide-react";
import { api } from "@/lib/api";
import type { AvatarBundle, RpgBundle, UserView } from "@/lib/types";

interface Props {
  user: UserView;
}

export function RpgAvatarPanel({ user }: Props) {
  const [rpg, setRpg] = useState<RpgBundle | null>(null);
  const [avatar, setAvatar] = useState<AvatarBundle | null>(null);
  const [loading, setLoading] = useState(true);
  const [copiedId, setCopiedId] = useState<string | null>(null);

  // Avatar profile editor
  const [build, setBuild] = useState("");
  const [hair, setHair] = useState("");
  const [eyes, setEyes] = useState("");
  const [clothing, setClothing] = useState("");
  const [chromeVis, setChromeVis] = useState("");
  const [style, setStyle] = useState("");
  const [scene, setScene] = useState("");
  const [generating, setGenerating] = useState(false);
  const [savingAvatar, setSavingAvatar] = useState(false);

  async function refresh() {
    setLoading(true);
    try {
      const [rpgRes, avRes] = await Promise.all([api.getRpg(), api.getAvatar()]);
      setRpg(rpgRes);
      setAvatar(avRes);
      setBuild(avRes.profile.buildDescription ?? "");
      setHair(avRes.profile.hair ?? "");
      setEyes(avRes.profile.eyes ?? "");
      setClothing(avRes.profile.clothingStyle ?? "");
      setChromeVis(avRes.profile.cyberwareVisuals ?? "");
      setStyle(avRes.profile.visualStyle ?? "");
      setScene(avRes.profile.backgroundScene ?? "");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    refresh();
  }, []);

  async function handleCompleteGig(gigId: string) {
    await api.updateGigStatus(gigId, "COMPLETED");
    await refresh();
  }

  async function handleToggleChrome(id: string, equipped: boolean) {
    await api.toggleCyberware(id, !equipped);
    await refresh();
  }

  async function handleSaveAvatar(e: React.FormEvent) {
    e.preventDefault();
    setSavingAvatar(true);
    try {
      await api.updateAvatarProfile({
        buildDescription: build,
        hair,
        eyes,
        clothingStyle: clothing,
        cyberwareVisuals: chromeVis,
        visualStyle: style,
        backgroundScene: scene,
      });
      await refresh();
    } finally {
      setSavingAvatar(false);
    }
  }

  async function handleGeneratePrompt() {
    setGenerating(true);
    try {
      await api.generateAvatarPrompt({});
      await refresh();
    } finally {
      setGenerating(false);
    }
  }

  async function handleDeletePrompt(id: string) {
    await api.deleteAvatarPrompt(id);
    await refresh();
  }

  function copyText(id: string, text: string) {
    navigator.clipboard?.writeText(text);
    setCopiedId(id);
    setTimeout(() => setCopiedId(null), 1800);
  }

  if (loading || !rpg || !avatar) {
    return <div className="cp-panel p-8 font-mono text-xs text-cp-cyan">Cargando ficha Cyberpunk RED y Estudio de Avatar...</div>;
  }

  const s = rpg.sheet;
  const stats = [
    ["INT", s.intStat],
    ["REF", s.refStat],
    ["DEX", s.dexStat],
    ["TECH", s.techStat],
    ["COOL", s.coolStat],
    ["WILL", s.willStat],
    ["LUCK", s.luckStat],
    ["MOVE", s.moveStat],
    ["BODY", s.bodyStat],
    ["EMP", `${s.effectiveEmp}/${s.empStat}`],
  ] as [string, string | number][];

  const humPct = s.maxHumanity > 0 ? Math.round((s.humanity / s.maxHumanity) * 100) : 0;

  return (
    <div className="space-y-6">
      {/* Cyberpunk RED Character Sheet */}
      <div className="cp-panel p-5 space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-cp-red/30 pb-4">
          <div>
            <p className="font-mono text-xs text-cp-cyan uppercase tracking-widest">
              FICHA CYBERPUNK RED // {user.roleClass.toUpperCase()} · {s.roleAbility} (RANK {s.roleRank})
            </p>
            <h2 className="text-2xl font-black text-white mt-0.5">{user.handle}</h2>
            {s.bioSummary && <p className="text-xs text-cp-muted mt-1">{s.bioSummary}</p>}
          </div>

          <div className="flex flex-wrap gap-2 font-mono text-xs">
            <span className="px-3 py-1.5 bg-cp-red/15 border border-cp-red/50 text-white flex items-center gap-1.5">
              <Heart className="w-3.5 h-3.5 text-cp-red" /> HP {s.maxHp} (Herido ≤{s.seriouslyWoundedThreshold})
            </span>
            <span className="px-3 py-1.5 bg-cp-yellow/15 border border-cp-yellow/50 text-cp-yellow">
              €$ {s.eddies} EDDIES
            </span>
            <span className="px-3 py-1.5 bg-cp-cyan/10 border border-cp-cyan/40 text-cp-cyan">
              DEATH SAVE {s.deathSave}
            </span>
          </div>
        </div>

        {/* 10 Official STATs */}
        <div className="grid grid-cols-5 sm:grid-cols-10 gap-2">
          {stats.map(([label, val]) => (
            <div key={label} className="p-2.5 bg-black/60 border border-white/10 text-center font-mono">
              <p className="text-[10px] text-cp-muted">{label}</p>
              <p className="text-lg font-black text-white mt-0.5">{val}</p>
            </div>
          ))}
        </div>

        {/* Humanity Bar */}
        <div className="space-y-1">
          <div className="flex justify-between font-mono text-xs">
            <span className="text-cp-muted">HUMANIDAD (RESISTENCIA A CIBERPSICOSIS)</span>
            <span className="text-cp-cyan">
              {s.humanity} / {s.maxHumanity}
            </span>
          </div>
          <div className="h-2 bg-black/70 border border-cp-cyan/30 overflow-hidden">
            <div
              className="h-full bg-gradient-to-r from-cp-red via-cp-yellow to-cp-cyan"
              style={{ width: `${humPct}%` }}
            />
          </div>
        </div>
      </div>

      {/* Gigs & Cyberware */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Gigs Board */}
        <div className="cp-panel p-5 space-y-4">
          <div className="flex items-center gap-2 border-b border-cp-red/25 pb-3">
            <Swords className="w-5 h-5 text-cp-yellow" />
            <h3 className="font-mono font-bold text-sm uppercase tracking-wider text-white">
              TABLÓN DE GIGS ({rpg.gigs.length})
            </h3>
          </div>

          {rpg.gigs.length === 0 ? (
            <p className="font-mono text-xs text-cp-muted">
              Aún no tienes Gigs activos. Pide a tu agente MCP que te asigne tu primer contrato en Night City.
            </p>
          ) : (
            <div className="space-y-3">
              {rpg.gigs.map((g) => (
                <div key={g.id} className="p-3.5 bg-black/55 border border-white/10 space-y-2">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <span className="font-mono text-[10px] text-cp-cyan uppercase">
                        FIXER: {g.fixer} · {g.district}
                      </span>
                      <h4 className="font-bold text-sm text-white">{g.title}</h4>
                    </div>
                    <span
                      className={`font-mono text-[10px] px-2 py-0.5 border ${
                        g.status === "COMPLETED"
                          ? "border-cp-cyan text-cp-cyan bg-cp-cyan/10"
                          : "border-cp-yellow text-cp-yellow bg-cp-yellow/10"
                      }`}
                    >
                      {g.status}
                    </span>
                  </div>
                  <p className="text-xs text-gray-300">{g.description}</p>
                  <p className="font-mono text-xs text-cp-yellow">OBJETIVO: {g.objective}</p>
                  <div className="flex items-center justify-between pt-2 border-t border-white/10 font-mono text-[11px]">
                    <span className="text-cp-muted">
                      +{g.rewardXp} XP · €$ {g.rewardEddies}
                      {g.rewardItem ? ` · ${g.rewardItem}` : ""}
                    </span>
                    {g.status === "ACTIVE" && (
                      <button
                        type="button"
                        onClick={() => handleCompleteGig(g.id)}
                        className="px-2.5 py-1 border border-cp-cyan text-cp-cyan hover:bg-cp-cyan/15 flex items-center gap-1"
                      >
                        <CheckCircle2 className="w-3.5 h-3.5" /> Completar
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Cyberware Armory */}
        <div className="cp-panel p-5 space-y-4">
          <div className="flex items-center gap-2 border-b border-cp-red/25 pb-3">
            <Cpu className="w-5 h-5 text-cp-cyan" />
            <h3 className="font-mono font-bold text-sm uppercase tracking-wider text-white">
              CYBERWARE INSTALADO ({rpg.cyberware.length})
            </h3>
          </div>

          <div className="space-y-3">
            {rpg.cyberware.map((c) => (
              <div key={c.id} className="p-3.5 bg-black/55 border border-white/10 space-y-1.5">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <span className="font-mono text-[10px] text-cp-red uppercase">
                      {c.category} · {c.slot} · HL -{c.humanityLoss}
                    </span>
                    <h4 className="font-bold text-sm text-white">{c.name}</h4>
                  </div>
                  <button
                    type="button"
                    onClick={() => handleToggleChrome(c.id, c.equipped)}
                    className={`font-mono text-[10px] px-2 py-0.5 border ${
                      c.equipped
                        ? "border-cp-cyan bg-cp-cyan/15 text-cp-cyan"
                        : "border-white/20 text-cp-muted"
                    }`}
                  >
                    {c.equipped ? "EQUIPADO" : "GUARDADO"}
                  </button>
                </div>
                {c.effect && <p className="text-xs text-gray-300">{c.effect}</p>}
                {c.lore && <p className="text-[11px] text-cp-muted italic">{c.lore}</p>}
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Avatar Studio & Image Generation Prompts */}
      <div className="cp-panel-cyan p-5 space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-cp-cyan/25 pb-3">
          <div className="flex items-center gap-2">
            <ImageIcon className="w-5 h-5 text-cp-cyan" />
            <div>
              <h3 className="font-mono font-bold text-sm uppercase tracking-wider text-white">
                ESTUDIO DE AVATAR // PROMPTS DE GENERACIÓN DE IMAGEN
              </h3>
              <p className="text-xs text-cp-muted">
                Sincronizado con tu físico del Biomonitor, tu Cyberware equipado y tu Street Cred.
              </p>
            </div>
          </div>

          <button
            type="button"
            disabled={generating}
            onClick={handleGeneratePrompt}
            className="cp-btn-red px-4 py-2 text-xs font-mono flex items-center gap-1.5 disabled:opacity-50"
          >
            <Sparkles className="w-3.5 h-3.5" />
            {generating ? "GENERANDO..." : "GENERAR PROMPT DE AVATAR"}
          </button>
        </div>

        <form onSubmit={handleSaveAvatar} className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
          <div>
            <label className="block font-mono text-[11px] text-cp-muted mb-1">Complexión / Físico</label>
            <input value={build} onChange={(e) => setBuild(e.target.value)} className="cp-input w-full px-3 py-2 text-xs font-mono" />
          </div>
          <div>
            <label className="block font-mono text-[11px] text-cp-muted mb-1">Cabello</label>
            <input value={hair} onChange={(e) => setHair(e.target.value)} className="cp-input w-full px-3 py-2 text-xs font-mono" />
          </div>
          <div>
            <label className="block font-mono text-[11px] text-cp-muted mb-1">Ojos / Óptica</label>
            <input value={eyes} onChange={(e) => setEyes(e.target.value)} className="cp-input w-full px-3 py-2 text-xs font-mono" />
          </div>
          <div>
            <label className="block font-mono text-[11px] text-cp-muted mb-1">Ropa / Equipamiento</label>
            <input value={clothing} onChange={(e) => setClothing(e.target.value)} className="cp-input w-full px-3 py-2 text-xs font-mono" />
          </div>
          <div>
            <label className="block font-mono text-[11px] text-cp-muted mb-1">Cromo visible</label>
            <input value={chromeVis} onChange={(e) => setChromeVis(e.target.value)} className="cp-input w-full px-3 py-2 text-xs font-mono" />
          </div>
          <div>
            <label className="block font-mono text-[11px] text-cp-muted mb-1">Escenario en Night City</label>
            <input value={scene} onChange={(e) => setScene(e.target.value)} className="cp-input w-full px-3 py-2 text-xs font-mono" />
          </div>
          <div className="sm:col-span-2">
            <label className="block font-mono text-[11px] text-cp-muted mb-1">Estilo artístico</label>
            <input value={style} onChange={(e) => setStyle(e.target.value)} className="cp-input w-full px-3 py-2 text-xs font-mono" />
          </div>
          <div className="flex items-end">
            <button type="submit" disabled={savingAvatar} className="cp-btn-cyan w-full py-2 text-xs font-mono">
              {savingAvatar ? "GUARDANDO..." : "GUARDAR APARIENCIA"}
            </button>
          </div>
        </form>

        {/* Prompt History */}
        <div className="space-y-3 pt-2">
          <p className="font-mono text-xs text-cp-cyan uppercase tracking-wider flex items-center gap-1.5">
            <Shield className="w-3.5 h-3.5" /> PROMPTS LISTOS PARA GENERADOR DE IMÁGENES ({avatar.prompts.length})
          </p>

          {avatar.prompts.length === 0 ? (
            <p className="font-mono text-xs text-cp-muted">
              Pulsa &quot;Generar Prompt de Avatar&quot; o pídeselo a tu agente MCP para crear tu primer prompt visual.
            </p>
          ) : (
            <div className="space-y-3">
              {avatar.prompts.map((p) => (
                <div key={p.id} className="p-4 bg-black/65 border border-cp-cyan/25 space-y-2">
                  <div className="flex items-center justify-between gap-2">
                    <div>
                      <h4 className="font-bold text-sm text-white">{p.title}</h4>
                      <span className="font-mono text-[10px] text-cp-muted uppercase">
                        Por: {p.createdBy} · {p.createdAt.slice(0, 10)}
                      </span>
                    </div>
                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => copyText(p.id, p.promptText)}
                        className="px-2.5 py-1 font-mono text-xs border border-cp-cyan/50 text-cp-cyan hover:bg-cp-cyan/15 flex items-center gap-1"
                      >
                        <Copy className="w-3.5 h-3.5" />
                        {copiedId === p.id ? "Copiado" : "Copiar Prompt"}
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDeletePrompt(p.id)}
                        className="p-1 text-cp-muted hover:text-cp-red"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>
                  <p className="font-mono text-xs text-gray-200 leading-relaxed select-all">{p.promptText}</p>
                  {p.negativePrompt && (
                    <p className="font-mono text-[11px] text-cp-muted">
                      <span className="text-cp-red">Negative:</span> {p.negativePrompt}
                    </p>
                  )}
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
