"use client";

import { useEffect, useMemo, useState } from "react";
import {
  Activity,
  CheckCircle2,
  Minus,
  Plus,
  Ruler,
  Scale,
  Trash2,
  TrendingUp,
} from "lucide-react";
import type { BodyMeasurement } from "@/lib/types";

interface Props {
  measurements: BodyMeasurement[];
  onCreate: (payload: Record<string, unknown>) => Promise<void>;
  onDelete: (id: string) => Promise<void>;
}

type ZoneTab = "core" | "torso" | "arms" | "legs";

type MetricKey =
  | "weightKg"
  | "bmi"
  | "abdomenCm"
  | "waistCm"
  | "chestCm"
  | "hipsCm"
  | "rightArmCm"
  | "rightThighCm";

interface FieldSpec {
  key: keyof BodyMeasurement;
  label: string;
  unit: string;
  step: number;
  hint: string;
}

const ZONE_FIELDS: Record<ZoneTab, { title: string; subtitle: string; fields: FieldSpec[] }> = {
  core: {
    title: "Peso y Altura",
    subtitle: "Calcula tu IMC automáticamente. Tu última altura se recuerda sola.",
    fields: [
      { key: "weightKg", label: "Peso corporal", unit: "kg", step: 0.5, hint: "Ideal en ayunas" },
      { key: "heightCm", label: "Altura", unit: "cm", step: 1, hint: "Solo cambia si hace falta" },
    ],
  },
  torso: {
    title: "Torso y Abdomen",
    subtitle: "Las zonas clave para controlar recomposición corporal.",
    fields: [
      { key: "abdomenCm", label: "Abdomen (ombligo)", unit: "cm", step: 0.5, hint: "A la altura del ombligo" },
      { key: "waistCm", label: "Cintura", unit: "cm", step: 0.5, hint: "Parte más estrecha" },
      { key: "chestCm", label: "Pecho", unit: "cm", step: 0.5, hint: "Relajado a media inspiración" },
      { key: "hipsCm", label: "Cadera / Glúteo", unit: "cm", step: 0.5, hint: "Parte más ancha" },
      { key: "neckCm", label: "Cuello", unit: "cm", step: 0.5, hint: "Debajo de la nuez" },
    ],
  },
  arms: {
    title: "Brazos",
    subtitle: "Mide el contorno del bíceps en el punto más alto.",
    fields: [
      { key: "leftArmCm", label: "Brazo Izquierdo", unit: "cm", step: 0.5, hint: "Flexionado o relajado (sé constante)" },
      { key: "rightArmCm", label: "Brazo Derecho", unit: "cm", step: 0.5, hint: "Misma postura que el izquierdo" },
    ],
  },
  legs: {
    title: "Piernas",
    subtitle: "Seguimiento de cuádriceps/muslos y gemelos.",
    fields: [
      { key: "leftThighCm", label: "Muslo Izquierdo", unit: "cm", step: 0.5, hint: "Parte media-alta del muslo" },
      { key: "rightThighCm", label: "Muslo Derecho", unit: "cm", step: 0.5, hint: "Parte media-alta del muslo" },
      { key: "leftCalfCm", label: "Gemelo Izquierdo", unit: "cm", step: 0.5, hint: "Punto más ancho" },
      { key: "rightCalfCm", label: "Gemelo Derecho", unit: "cm", step: 0.5, hint: "Punto más ancho" },
    ],
  },
};

const METRIC_OPTIONS: { key: MetricKey; label: string; unit: string; color: string }[] = [
  { key: "weightKg", label: "Peso", unit: "kg", color: "#ff2a4b" },
  { key: "bmi", label: "IMC", unit: "", color: "#fcee0a" },
  { key: "abdomenCm", label: "Abdomen", unit: "cm", color: "#00f0ff" },
  { key: "waistCm", label: "Cintura", unit: "cm", color: "#38bdf8" },
  { key: "chestCm", label: "Pecho", unit: "cm", color: "#f472b6" },
  { key: "hipsCm", label: "Cadera", unit: "cm", color: "#a78bfa" },
  { key: "rightArmCm", label: "Brazo Der.", unit: "cm", color: "#34d399" },
  { key: "rightThighCm", label: "Muslo Der.", unit: "cm", color: "#fb923c" },
];

export function BiomonitorPanel({ measurements, onCreate, onDelete }: Props) {
  const [activeZone, setActiveZone] = useState<ZoneTab>("core");
  const [measuredAt, setMeasuredAt] = useState(() => new Date().toISOString().slice(0, 10));
  const [values, setValues] = useState<Record<string, string>>({});
  const [notes, setNotes] = useState("");
  const [chartMetric, setChartMetric] = useState<MetricKey>("weightKg");
  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const latestByField = useMemo(() => {
    const map: Record<string, number> = {};
    for (const m of measurements) {
      for (const [k, v] of Object.entries(m)) {
        if (typeof v === "number" && map[k] === undefined) {
          map[k] = v;
        }
      }
    }
    return map;
  }, [measurements]);

  // Pre-fill height once known so BMI calculates live
  useEffect(() => {
    if (latestByField.heightCm && !values.heightCm) {
      setValues((prev) => ({ ...prev, heightCm: String(latestByField.heightCm) }));
    }
  }, [latestByField.heightCm, values.heightCm]);

  const liveBmi = useMemo(() => {
    const w = parseFloat((values.weightKg || "").replace(",", "."));
    const h = parseFloat((values.heightCm || String(latestByField.heightCm || "")).replace(",", "."));
    if (!Number.isFinite(w) || !Number.isFinite(h) || w <= 0 || h <= 0) return null;
    const m = h / 100;
    return Math.round((w / (m * m)) * 10) / 10;
  }, [values.weightKg, values.heightCm, latestByField.heightCm]);

  const filledCount = useMemo(() => {
    return Object.entries(values).filter(([k, v]) => {
      if (v.trim() === "") return false;
      // Don't count auto-prefilled unchanged height alone
      if (k === "heightCm" && Number(v) === latestByField.heightCm && Object.keys(values).length === 1) {
        return false;
      }
      return !Number.isNaN(parseFloat(v.replace(",", ".")));
    }).length;
  }, [values, latestByField.heightCm]);

  const chartPoints = useMemo(() => {
    return [...measurements]
      .reverse()
      .map((m) => ({
        date: m.measuredAt,
        value: m[chartMetric],
      }))
      .filter((p): p is { date: string; value: number } => typeof p.value === "number");
  }, [measurements, chartMetric]);

  const activeMeta = METRIC_OPTIONS.find((m) => m.key === chartMetric) ?? METRIC_OPTIONS[0];
  const latest = measurements[0];

  function setField(key: string, val: string) {
    setValues((prev) => ({ ...prev, [key]: val }));
  }

  function stepField(key: string, delta: number) {
    const currentStr = values[key];
    const base =
      currentStr && !Number.isNaN(parseFloat(currentStr.replace(",", ".")))
        ? parseFloat(currentStr.replace(",", "."))
        : latestByField[key] ?? (key === "weightKg" ? 70 : key === "heightCm" ? 175 : 50);
    const next = Math.max(0, Math.round((base + delta) * 10) / 10);
    setField(key, String(next));
  }

  function prefillFromLast(zone: ZoneTab) {
    const next = { ...values };
    for (const f of ZONE_FIELDS[zone].fields) {
      const prevVal = latestByField[f.key as string];
      if (prevVal !== undefined) {
        next[f.key as string] = String(prevVal);
      }
    }
    setValues(next);
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setFeedback(null);

    const payload: Record<string, unknown> = { measuredAt };
    let count = 0;
    for (const [k, v] of Object.entries(values)) {
      if (v.trim() !== "") {
        const num = parseFloat(v.replace(",", "."));
        if (!Number.isNaN(num) && num > 0) {
          payload[k] = num;
          count++;
        }
      }
    }
    if (notes.trim()) payload.notes = notes.trim();
    if (count === 0) {
      setError("Introduce al menos una medida o peso antes de guardar.");
      return;
    }

    setSaving(true);
    try {
      await onCreate(payload);
      setValues(latestByField.heightCm || payload.heightCm ? { heightCm: String(payload.heightCm ?? latestByField.heightCm) } : {});
      setNotes("");
      setFeedback("Escaneo biométrico guardado en tu historial.");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Error al guardar biometría");
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="space-y-6">
      {/* Top KPI Cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
        <KpiCard
          icon={<Scale className="w-3.5 h-3.5 text-cp-red" />}
          label="PESO ACTUAL"
          value={latestByField.weightKg != null ? `${latestByField.weightKg} kg` : "--"}
          sub={latest?.measuredAt ? `Último: ${latest.measuredAt}` : "Sin registros"}
        />
        <KpiCard
          icon={<Activity className="w-3.5 h-3.5 text-cp-yellow" />}
          label="IMC / ALTURA"
          value={latestByField.bmi != null ? String(latestByField.bmi) : "--"}
          accent="text-cp-yellow"
          sub={latestByField.heightCm != null ? `${latestByField.heightCm} cm` : "Añade tu altura"}
        />
        <KpiCard
          icon={<Ruler className="w-3.5 h-3.5 text-cp-cyan" />}
          label="ABDOMEN"
          value={latestByField.abdomenCm != null ? `${latestByField.abdomenCm} cm` : "--"}
          accent="text-cp-cyan"
          sub={latestByField.waistCm != null ? `Cintura: ${latestByField.waistCm} cm` : "Sin cintura"}
        />
        <KpiCard
          icon={<TrendingUp className="w-3.5 h-3.5 text-cp-red" />}
          label="PECHO / BRAZO"
          value={latestByField.chestCm != null ? `${latestByField.chestCm} cm` : "--"}
          sub={latestByField.rightArmCm != null ? `Brazo Der: ${latestByField.rightArmCm} cm` : "Sin brazo"}
        />
      </div>

      {/* Interactive Body Scanner + Guided Zone Editor */}
      <form onSubmit={handleSubmit} className="cp-panel p-5 space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-cp-red/25 pb-3">
          <div>
            <h2 className="font-mono font-bold text-sm uppercase tracking-wider text-white">
              BIOMONITOR // REGISTRO RÁPIDO POR ZONA
            </h2>
            <p className="text-xs text-cp-muted">
              No hace falta rellenar todo: toca una zona del cuerpo, ajusta con +/- y guarda.
            </p>
          </div>
          <input
            type="date"
            value={measuredAt}
            onChange={(e) => setMeasuredAt(e.target.value)}
            className="cp-input px-3 py-1.5 font-mono text-xs"
          />
        </div>

        {/* Zone Tabs */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
          {(
            [
              ["core", "1. Peso & Altura"],
              ["torso", "2. Torso / Abdomen"],
              ["arms", "3. Brazos"],
              ["legs", "4. Piernas"],
            ] as [ZoneTab, string][]
          ).map(([zKey, label]) => {
            const zoneFilled = ZONE_FIELDS[zKey].fields.filter(
              (f) => values[f.key as string] && values[f.key as string].trim() !== ""
            ).length;
            return (
              <button
                key={zKey}
                type="button"
                onClick={() => setActiveZone(zKey)}
                className={`px-3 py-2.5 font-mono text-xs border text-left flex items-center justify-between transition ${
                  activeZone === zKey
                    ? "border-cp-cyan bg-cp-cyan/15 text-white"
                    : "border-white/10 bg-black/40 text-cp-muted hover:text-white"
                }`}
              >
                <span>{label}</span>
                {zoneFilled > 0 && (
                  <span className="px-1.5 py-0.5 text-[10px] bg-cp-red/25 text-cp-red border border-cp-red/50">
                    {zoneFilled}
                  </span>
                )}
              </button>
            );
          })}
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          {/* Interactive Cyberpunk Silhouette */}
          <div className="lg:col-span-4 bg-black/50 border border-cp-cyan/25 p-4 flex flex-col items-center">
            <p className="font-mono text-[11px] text-cp-cyan uppercase tracking-widest mb-2">
              TOCA UNA ZONA DEL CHASIS
            </p>
            <svg viewBox="0 0 180 280" className="w-44 h-64 select-none">
              {/* Head / Neck */}
              <circle
                cx="90"
                cy="30"
                r="17"
                fill={activeZone === "core" ? "rgba(255,42,75,0.28)" : "rgba(255,255,255,0.06)"}
                stroke={activeZone === "core" ? "#ff2a4b" : "#3f3f55"}
                strokeWidth="2"
                className="cursor-pointer"
                onClick={() => setActiveZone("core")}
              />
              {/* Torso & Abdomen */}
              <path
                d="M64 54 L116 54 L110 138 L70 138 Z"
                fill={activeZone === "torso" ? "rgba(0,240,255,0.25)" : "rgba(255,255,255,0.06)"}
                stroke={activeZone === "torso" ? "#00f0ff" : "#3f3f55"}
                strokeWidth="2"
                className="cursor-pointer transition"
                onClick={() => setActiveZone("torso")}
              />
              {/* Abdomen highlight line */}
              <line
                x1="71"
                y1="106"
                x2="109"
                y2="106"
                stroke="#00f0ff"
                strokeDasharray="3 2"
                strokeWidth="1.5"
                className="cursor-pointer"
                onClick={() => setActiveZone("torso")}
              />
              {/* Left & Right Arms */}
              <path
                d="M60 56 L42 132 L54 135 L66 74 Z M120 56 L138 132 L126 135 L114 74 Z"
                fill={activeZone === "arms" ? "rgba(252,238,10,0.25)" : "rgba(255,255,255,0.06)"}
                stroke={activeZone === "arms" ? "#fcee0a" : "#3f3f55"}
                strokeWidth="2"
                className="cursor-pointer transition"
                onClick={() => setActiveZone("arms")}
              />
              {/* Left & Right Legs */}
              <path
                d="M70 142 L88 142 L84 260 L66 260 Z M92 142 L110 142 L114 260 L96 260 Z"
                fill={activeZone === "legs" ? "rgba(255,42,75,0.25)" : "rgba(255,255,255,0.06)"}
                stroke={activeZone === "legs" ? "#ff2a4b" : "#3f3f55"}
                strokeWidth="2"
                className="cursor-pointer transition"
                onClick={() => setActiveZone("legs")}
              />
              <text x="90" y="95" textAnchor="middle" fill="#00f0ff" fontSize="9" fontFamily="monospace">
                TORSO
              </text>
              <text x="26" y="96" textAnchor="middle" fill="#fcee0a" fontSize="8" fontFamily="monospace">
                BRAZO
              </text>
              <text x="90" y="205" textAnchor="middle" fill="#ff2a4b" fontSize="9" fontFamily="monospace">
                PIERNAS
              </text>
            </svg>

            {liveBmi != null && (
              <div className="mt-2 w-full p-2.5 bg-cp-yellow/10 border border-cp-yellow/40 text-center font-mono text-xs">
                <span className="text-cp-muted">IMC EN VIVO: </span>
                <span className="text-cp-yellow font-bold">{liveBmi}</span>{" "}
                <span className="text-[11px] text-white">({bmiLabel(liveBmi)})</span>
              </div>
            )}
          </div>

          {/* Active Zone Inputs with Steppers & Last-Value Reference */}
          <div className="lg:col-span-8 space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <h3 className="font-bold text-base text-white">{ZONE_FIELDS[activeZone].title}</h3>
                <p className="text-xs text-cp-muted">{ZONE_FIELDS[activeZone].subtitle}</p>
              </div>
              <button
                type="button"
                onClick={() => prefillFromLast(activeZone)}
                className="font-mono text-xs text-cp-cyan hover:underline"
              >
                [ Copiar últimos valores ]
              </button>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {ZONE_FIELDS[activeZone].fields.map((field) => {
                const key = field.key as string;
                const valStr = values[key] ?? "";
                const prev = latestByField[key];
                const parsed = parseFloat(valStr.replace(",", "."));
                const delta =
                  prev !== undefined && !Number.isNaN(parsed)
                    ? Math.round((parsed - prev) * 10) / 10
                    : null;

                return (
                  <div
                    key={key}
                    className="p-3.5 bg-black/55 border border-white/10 hover:border-cp-cyan/40 transition space-y-2"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <div>
                        <label className="block font-mono text-xs text-white font-semibold">
                          {field.label}
                        </label>
                        <span className="text-[11px] text-cp-muted">{field.hint}</span>
                      </div>
                      {prev !== undefined && (
                        <span className="font-mono text-[11px] text-cp-muted shrink-0">
                          Ant: {prev} {field.unit}
                        </span>
                      )}
                    </div>

                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => stepField(key, -field.step)}
                        className="p-2 bg-white/5 hover:bg-cp-red/20 border border-white/15 text-white"
                        aria-label={`Restar ${field.step}`}
                      >
                        <Minus className="w-3.5 h-3.5" />
                      </button>

                      <div className="relative flex-1">
                        <input
                          type="number"
                          step="0.1"
                          inputMode="decimal"
                          value={valStr}
                          onChange={(e) => setField(key, e.target.value)}
                          placeholder={prev !== undefined ? String(prev) : "—"}
                          className="cp-input w-full px-3 py-2 pr-10 text-sm font-mono text-center"
                        />
                        <span className="absolute right-3 top-2.5 font-mono text-xs text-cp-muted">
                          {field.unit}
                        </span>
                      </div>

                      <button
                        type="button"
                        onClick={() => stepField(key, field.step)}
                        className="p-2 bg-white/5 hover:bg-cp-cyan/20 border border-white/15 text-white"
                        aria-label={`Sumar ${field.step}`}
                      >
                        <Plus className="w-3.5 h-3.5" />
                      </button>
                    </div>

                    {delta !== null && delta !== 0 && (
                      <p
                        className={`font-mono text-[11px] ${
                          delta < 0 ? "text-cp-cyan" : "text-cp-yellow"
                        }`}
                      >
                        {delta > 0 ? `+${delta}` : delta} {field.unit} respecto al último registro
                      </p>
                    )}
                  </div>
                );
              })}
            </div>

            <div className="flex flex-col sm:flex-row gap-3 items-stretch sm:items-center pt-2 border-t border-white/10">
              <input
                type="text"
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Nota opcional (ej. en ayunas, post-entreno...)"
                className="cp-input flex-1 px-3 py-2 text-xs font-mono"
              />
              <button
                type="submit"
                disabled={saving}
                className="cp-btn-red px-5 py-2.5 text-xs font-mono shrink-0 disabled:opacity-50"
              >
                {saving
                  ? "GUARDANDO..."
                  : `GUARDAR ESCANEO${filledCount > 0 ? ` (${filledCount})` : ""}`}
              </button>
            </div>

            {feedback && (
              <div className="flex items-center gap-2 p-2.5 bg-cp-cyan/10 border border-cp-cyan/50 font-mono text-xs text-cp-cyan">
                <CheckCircle2 className="w-4 h-4 shrink-0" />
                <span>{feedback}</span>
              </div>
            )}
            {error && <p className="font-mono text-xs text-cp-red">{error}</p>}
          </div>
        </div>
      </form>

      {/* Evolution SVG Chart */}
      <div className="cp-panel-cyan p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h3 className="font-mono font-bold text-xs tracking-widest uppercase text-cp-cyan">
            EVOLUCIÓN BIOMÉTRICA // {activeMeta.label.toUpperCase()}
          </h3>
          <div className="flex flex-wrap gap-1.5">
            {METRIC_OPTIONS.map((opt) => (
              <button
                key={opt.key}
                type="button"
                onClick={() => setChartMetric(opt.key)}
                className={`px-2.5 py-1 font-mono text-[11px] border ${
                  chartMetric === opt.key
                    ? "border-cp-cyan bg-cp-cyan/20 text-white"
                    : "border-white/10 text-cp-muted hover:text-white"
                }`}
              >
                {opt.label}
              </button>
            ))}
          </div>
        </div>

        <EvolutionChart points={chartPoints} unit={activeMeta.unit} color={activeMeta.color} />
      </div>

      {/* Clean Scan History Cards */}
      <div className="space-y-3">
        <h3 className="font-mono font-bold text-xs tracking-widest uppercase text-cp-muted">
          HISTORIAL DE ESCANEOS ({measurements.length})
        </h3>

        {measurements.length === 0 ? (
          <div className="cp-panel p-6 text-center font-mono text-xs text-cp-muted">
            Aún no hay escaneos registrados.
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {measurements.map((m) => (
              <div key={m.id} className="cp-panel p-4 space-y-2.5">
                <div className="flex items-center justify-between border-b border-white/10 pb-2">
                  <span className="font-mono text-xs text-cp-cyan font-bold">{m.measuredAt}</span>
                  <div className="flex items-center gap-2">
                    {m.bmi != null && (
                      <span className="font-mono text-[11px] px-2 py-0.5 bg-cp-yellow/15 text-cp-yellow border border-cp-yellow/40">
                        IMC {m.bmi}
                      </span>
                    )}
                    {!m.pendingSync && (
                      <button
                        type="button"
                        onClick={() => onDelete(m.id)}
                        className="text-cp-muted hover:text-cp-red"
                        title="Eliminar"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    )}
                  </div>
                </div>

                <div className="flex flex-wrap gap-1.5 font-mono text-xs">
                  {m.weightKg != null && <Tag label="Peso" value={`${m.weightKg} kg`} />}
                  {m.heightCm != null && <Tag label="Altura" value={`${m.heightCm} cm`} />}
                  {m.abdomenCm != null && <Tag label="Abdomen" value={`${m.abdomenCm} cm`} highlight />}
                  {m.waistCm != null && <Tag label="Cintura" value={`${m.waistCm} cm`} />}
                  {m.chestCm != null && <Tag label="Pecho" value={`${m.chestCm} cm`} />}
                  {m.hipsCm != null && <Tag label="Cadera" value={`${m.hipsCm} cm`} />}
                  {m.neckCm != null && <Tag label="Cuello" value={`${m.neckCm} cm`} />}
                  {(m.leftArmCm != null || m.rightArmCm != null) && (
                    <Tag label="Brazos I/D" value={`${m.leftArmCm ?? "-"}/${m.rightArmCm ?? "-"} cm`} />
                  )}
                  {(m.leftThighCm != null || m.rightThighCm != null) && (
                    <Tag label="Muslos I/D" value={`${m.leftThighCm ?? "-"}/${m.rightThighCm ?? "-"} cm`} />
                  )}
                  {(m.leftCalfCm != null || m.rightCalfCm != null) && (
                    <Tag label="Gemelos I/D" value={`${m.leftCalfCm ?? "-"}/${m.rightCalfCm ?? "-"} cm`} />
                  )}
                </div>

                {m.notes && <p className="text-xs text-cp-muted italic">&quot;{m.notes}&quot;</p>}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}

function KpiCard({
  icon,
  label,
  value,
  sub,
  accent = "text-white",
}: {
  icon: React.ReactNode;
  label: string;
  value: string;
  sub: string;
  accent?: string;
}) {
  return (
    <div className="cp-panel p-4">
      <p className="font-mono text-[11px] text-cp-muted uppercase flex items-center gap-1.5">
        {icon} {label}
      </p>
      <p className={`text-2xl font-black font-mono mt-1 ${accent}`}>{value}</p>
      <p className="font-mono text-[11px] text-cp-muted mt-0.5">{sub}</p>
    </div>
  );
}

function Tag({ label, value, highlight }: { label: string; value: string; highlight?: boolean }) {
  return (
    <span
      className={`px-2 py-1 border ${
        highlight
          ? "border-cp-cyan/50 bg-cp-cyan/10 text-cp-cyan"
          : "border-white/10 bg-black/50 text-gray-200"
      }`}
    >
      <span className="text-cp-muted">{label}: </span>
      {value}
    </span>
  );
}

function bmiLabel(bmi: number): string {
  if (bmi < 18.5) return "Bajo peso";
  if (bmi < 25) return "Óptimo";
  if (bmi < 30) return "Sobrepeso";
  return "Obesidad";
}

function EvolutionChart({
  points,
  unit,
  color,
}: {
  points: { date: string; value: number }[];
  unit: string;
  color: string;
}) {
  if (points.length === 0) {
    return (
      <div className="h-44 flex items-center justify-center font-mono text-xs text-cp-muted border border-dashed border-white/10">
        Registra al menos un dato de esta métrica para visualizar la gráfica.
      </div>
    );
  }

  const width = 640;
  const height = 180;
  const padX = 44;
  const padY = 24;

  const values = points.map((p) => p.value);
  const minVal = Math.min(...values);
  const maxVal = Math.max(...values);
  const span = maxVal - minVal || 1;

  const coords = points.map((p, idx) => {
    const x =
      points.length === 1
        ? width / 2
        : padX + (idx / (points.length - 1)) * (width - padX * 2);
    const y = height - padY - ((p.value - minVal) / span) * (height - padY * 2);
    return { ...p, x, y };
  });

  const polyline = coords.map((c) => `${c.x},${c.y}`).join(" ");

  return (
    <svg viewBox={`0 0 ${width} ${height}`} className="w-full h-48 overflow-visible">
      <line x1={padX} y1={padY} x2={width - padX} y2={padY} stroke="rgba(255,255,255,0.08)" />
      <line
        x1={padX}
        y1={height - padY}
        x2={width - padX}
        y2={height - padY}
        stroke="rgba(255,255,255,0.12)"
      />
      <text x={6} y={padY + 4} fill="#8a8a9e" fontSize="10" fontFamily="monospace">
        {maxVal}
        {unit}
      </text>
      <text x={6} y={height - padY + 4} fill="#8a8a9e" fontSize="10" fontFamily="monospace">
        {minVal}
        {unit}
      </text>

      {coords.length > 1 && (
        <polyline fill="none" stroke={color} strokeWidth="2.5" points={polyline} />
      )}

      {coords.map((c, i) => (
        <g key={i}>
          <circle cx={c.x} cy={c.y} r="4.5" fill="#08080c" stroke={color} strokeWidth="2.5" />
          <text
            x={c.x}
            y={c.y - 10}
            textAnchor="middle"
            fill="#ffffff"
            fontSize="10"
            fontFamily="monospace"
          >
            {c.value}
            {unit}
          </text>
          <text
            x={c.x}
            y={height - 6}
            textAnchor="middle"
            fill="#8a8a9e"
            fontSize="9"
            fontFamily="monospace"
          >
            {c.date.slice(5)}
          </text>
        </g>
      ))}
    </svg>
  );
}
