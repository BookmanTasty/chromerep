"use client";

import { useMemo, useState } from "react";
import { Sparkles, Terminal, Zap, MapPin, CheckCircle2, AlertTriangle, BookOpen } from "lucide-react";
import { parseWorkoutTextLocally } from "@/lib/localParser";
import { NIGHT_CITY_DISTRICTS, type UserView, type Workout } from "@/lib/types";

interface Props {
  user: UserView;
  workouts: Workout[];
  aiAvailable: boolean;
  isOnline: boolean;
  rawText: string;
  onRawTextChange: (text: string) => void;
  onSaveWorkout: (payload: {
    title?: string;
    rawText: string;
    performedAt: string;
    district: string;
    preferAi: boolean;
  }) => Promise<void>;
}

const SAMPLE_LOG = `Press banca 4x10 80kg
Sentadilla 4x8 100kg
Dominadas 3x12
Curl bíceps 3x12 16kg`;

export function NightCityPanel({
  user,
  workouts,
  aiAvailable,
  isOnline,
  rawText,
  onRawTextChange,
  onSaveWorkout,
}: Props) {
  const [title, setTitle] = useState("");
  const [district, setDistrict] = useState(user.district || "Watson");
  const [performedAt, setPerformedAt] = useState(() => new Date().toISOString().slice(0, 10));
  const [preferAi, setPreferAi] = useState(false);
  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const preview = useMemo(() => parseWorkoutTextLocally(rawText), [rawText]);

  const xpIntoLevel = user.xp % 250;
  const xpPercent = Math.min(100, Math.round((xpIntoLevel / 250) * 100));

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setFeedback(null);
    if (!rawText.trim()) {
      setError("Escribe al menos un ejercicio y repeticiones.");
      return;
    }
    setSaving(true);
    try {
      await onSaveWorkout({
        title: title.trim() || undefined,
        rawText,
        performedAt,
        district,
        preferAi: preferAi && isOnline,
      });
      setTitle("");
      onRawTextChange("");
      setFeedback("GIG REGISTRADO // Nuevo capítulo añadido a tu historia en Night City.");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Error al guardar el entrenamiento");
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="space-y-6">
      {/* Edgerunner Status Banner */}
      <div className="cp-panel p-5 flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-2 font-mono text-xs text-cp-cyan uppercase tracking-widest">
            <MapPin className="w-3.5 h-3.5 text-cp-red" />
            <span>
              SECTOR {user.district.toUpperCase()} // {user.roleClass.toUpperCase()}
            </span>
          </div>
          <h2 className="text-2xl font-black tracking-wide text-white mt-1">
            {user.handle} <span className="text-cp-yellow text-base font-mono">CRED LV.{user.streetCred}</span>
          </h2>
          <p className="text-xs font-mono text-cp-muted mt-1">
            {workouts.length} capítulos escritos en Night City · {user.xp} XP totales
          </p>
        </div>

        <div className="w-full md:w-72">
          <div className="flex justify-between font-mono text-xs mb-1">
            <span className="text-cp-muted">PROGRESO STREET CRED</span>
            <span className="text-cp-yellow">
              {xpIntoLevel} / 250 XP
            </span>
          </div>
          <div className="h-2.5 bg-black/70 border border-cp-red/40 overflow-hidden">
            <div
              className="h-full bg-gradient-to-r from-cp-red via-cp-yellow to-cp-cyan transition-all duration-500"
              style={{ width: `${xpPercent}%` }}
            />
          </div>
        </div>
      </div>

      {/* Text Workout Terminal */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <form onSubmit={handleSubmit} className="lg:col-span-7 cp-panel p-5 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2 border-b border-cp-red/25 pb-3">
            <div className="flex items-center gap-2">
              <Terminal className="w-5 h-5 text-cp-red" />
              <h3 className="font-mono font-bold text-sm tracking-wider uppercase text-white">
                TERMINAL DE ENTRENAMIENTO POR TEXTO
              </h3>
            </div>
            <button
              type="button"
              onClick={() => onRawTextChange(SAMPLE_LOG)}
              className="font-mono text-xs text-cp-cyan hover:underline"
            >
              [ Cargar ejemplo ]
            </button>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Título del gig (opcional)"
              className="cp-input px-3 py-2 text-xs font-mono"
            />
            <select
              value={district}
              onChange={(e) => setDistrict(e.target.value)}
              className="cp-input px-3 py-2 text-xs font-mono"
            >
              {NIGHT_CITY_DISTRICTS.map((d) => (
                <option key={d} value={d}>
                  Distrito: {d}
                </option>
              ))}
            </select>
            <input
              type="date"
              value={performedAt}
              onChange={(e) => setPerformedAt(e.target.value)}
              className="cp-input px-3 py-2 text-xs font-mono"
            />
          </div>

          <div>
            <label className="block font-mono text-xs text-cp-muted mb-1">
              Escribe una línea por ejercicio (ej: &quot;Press banca 4x10 80kg&quot;, &quot;Dominadas 3x12&quot;, &quot;4 series de sentadilla a 8 reps 100kg&quot;)
            </label>
            <textarea
              rows={6}
              value={rawText}
              onChange={(e) => onRawTextChange(e.target.value)}
              placeholder={"Press banca 4x10 80kg\nSentadilla 3x8 100kg\nDominadas 3x12"}
              className="cp-input w-full p-3 font-mono text-sm leading-relaxed"
            />
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3">
            <label className="flex items-center gap-2 font-mono text-xs cursor-pointer select-none">
              <input
                type="checkbox"
                checked={preferAi}
                disabled={!isOnline}
                onChange={(e) => setPreferAi(e.target.checked)}
                className="accent-cp-cyan"
              />
              <Sparkles className="w-3.5 h-3.5 text-cp-cyan" />
              <span className={isOnline ? "text-cp-cyan" : "text-cp-muted"}>
                Modo IA Híbrido{" "}
                {!isOnline
                  ? "(Offline → usando parser local)"
                  : aiAvailable
                    ? "(Online listo)"
                    : "(Sin API key → fallback local)"}
              </span>
            </label>

            <button
              type="submit"
              disabled={saving}
              className="cp-btn-red px-5 py-2.5 text-xs font-mono flex items-center gap-2 disabled:opacity-50"
            >
              <Zap className="w-4 h-4" />
              {saving ? "GUARDANDO..." : "EJECUTAR GIG Y GUARDAR"}
            </button>
          </div>

          {feedback && (
            <div className="flex items-center gap-2 p-2.5 bg-cp-cyan/10 border border-cp-cyan/50 text-xs font-mono text-cp-cyan">
              <CheckCircle2 className="w-4 h-4 shrink-0" />
              <span>{feedback}</span>
            </div>
          )}
          {error && (
            <div className="flex items-center gap-2 p-2.5 bg-cp-red/15 border border-cp-red text-xs font-mono text-cp-red">
              <AlertTriangle className="w-4 h-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}
        </form>

        {/* Live Offline Parser Preview */}
        <div className="lg:col-span-5 cp-panel-cyan p-5 flex flex-col">
          <div className="flex items-center justify-between border-b border-cp-cyan/25 pb-3 mb-3">
            <h3 className="font-mono font-bold text-xs tracking-widest uppercase text-cp-cyan">
              PREVISUALIZACIÓN PARSER LOCAL (OFFLINE)
            </h3>
            <span className="font-mono text-xs text-cp-yellow">
              {preview.sets.length} detectados
            </span>
          </div>

          {preview.sets.length === 0 ? (
            <div className="flex-1 flex items-center justify-center text-center p-6 text-xs font-mono text-cp-muted">
              Empieza a escribir tus ejercicios a la izquierda. El parser offline extrae series,
              repeticiones y peso al instante.
            </div>
          ) : (
            <div className="space-y-2 overflow-y-auto max-h-64 pr-1">
              {preview.sets.map((s, idx) => (
                <div
                  key={idx}
                  className="flex items-center justify-between p-2.5 bg-black/50 border border-cp-cyan/20 font-mono text-xs"
                >
                  <div>
                    <p className="text-white font-semibold">{s.exerciseName}</p>
                    {s.notes && <p className="text-cp-muted text-[11px]">{s.notes}</p>}
                  </div>
                  <div className="text-right shrink-0">
                    <span className="text-cp-yellow font-bold">
                      {s.sets}×{s.reps}
                    </span>
                    {s.weightKg != null && (
                      <span className="ml-2 text-cp-cyan">{s.weightKg} kg</span>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}

          {preview.warnings.length > 0 && (
            <div className="mt-3 pt-2 border-t border-cp-red/30 space-y-1">
              {preview.warnings.map((w, i) => (
                <p key={i} className="text-[11px] font-mono text-cp-red">
                  ! {w}
                </p>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Night City Chronicle Story Feed */}
      <div className="space-y-4">
        <div className="flex items-center gap-2">
          <BookOpen className="w-5 h-5 text-cp-yellow" />
          <h3 className="font-mono font-bold text-sm tracking-widest uppercase text-white">
            CRÓNICA DE NIGHT CITY // TU HISTORIA
          </h3>
        </div>

        {workouts.length === 0 ? (
          <div className="cp-panel p-6 text-center font-mono text-xs text-cp-muted">
            Tu archivo de Night City está vacío. Registra tu primer entrenamiento arriba para
            desbloquear el Capítulo 01.
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {workouts.slice(0, 6).map((w) => (
              <article key={w.id} className="cp-panel p-5 space-y-3">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <span className="font-mono text-[11px] text-cp-red uppercase tracking-widest">
                      {w.storyTitle || `CAP.${w.storyChapterNumber}`}
                    </span>
                    <h4 className="font-bold text-base text-white">{w.title}</h4>
                  </div>
                  <span className="font-mono text-xs px-2 py-0.5 bg-cp-yellow/15 border border-cp-yellow/50 text-cp-yellow shrink-0">
                    +{w.xpEarned} XP
                  </span>
                </div>

                <p className="text-sm text-gray-300 leading-relaxed border-l-2 border-cp-cyan pl-3">
                  {w.storyNarrative}
                </p>

                <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-white/10 font-mono text-[11px] text-cp-muted">
                  <span>
                    {w.performedAt} · {w.district} · {w.sets.length} ejercicios
                  </span>
                  <span className="text-cp-cyan">
                    VOL: {Math.round(w.totalVolumeKg)} kg{" "}
                    {w.pendingSync && "· [PENDIENTE SYNC]"}
                  </span>
                </div>
              </article>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
