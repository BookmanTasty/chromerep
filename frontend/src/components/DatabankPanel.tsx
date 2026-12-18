"use client";

import { useEffect, useState } from "react";
import { Database, Plus, Search, ChevronDown, ChevronUp, ArrowUpRight } from "lucide-react";
import { api, loadCache, saveCache } from "@/lib/api";
import type { Exercise } from "@/lib/types";

interface Props {
  onInsertExercise: (exerciseName: string) => void;
}

export function DatabankPanel({ onInsertExercise }: Props) {
  const [query, setQuery] = useState("");
  const [muscle, setMuscle] = useState("");
  const [muscles, setMuscles] = useState<string[]>([]);
  const [exercises, setExercises] = useState<Exercise[]>(() => loadCache("exercises", []));
  const [totalCatalog, setTotalCatalog] = useState<number>(0);
  const [expandedId, setExpandedId] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  // Custom exercise form
  const [showCustomForm, setShowCustomForm] = useState(false);
  const [customName, setCustomName] = useState("");
  const [customMuscle, setCustomMuscle] = useState("chest");
  const [customEquipment, setCustomEquipment] = useState("barbell");
  const [customNotes, setCustomNotes] = useState("");

  useEffect(() => {
    api
      .getExerciseMeta()
      .then((res) => setMuscles(res.muscles))
      .catch(() => {});
  }, []);

  useEffect(() => {
    const timer = setTimeout(() => {
      setLoading(true);
      api
        .searchExercises({ q: query, muscle, limit: 60 })
        .then((res) => {
          setExercises(res.items);
          setTotalCatalog(res.totalCatalog);
          if (!query && !muscle) saveCache("exercises", res.items);
        })
        .catch(() => {})
        .finally(() => setLoading(false));
    }, 220);
    return () => clearTimeout(timer);
  }, [query, muscle]);

  async function handleCreateCustom(e: React.FormEvent) {
    e.preventDefault();
    if (!customName.trim()) return;
    const created = await api.createExercise({
      name: customName.trim(),
      primaryMuscles: customMuscle,
      equipment: customEquipment,
      level: "intermediate",
      instructions: customNotes.trim() ? [customNotes.trim()] : [],
    });
    setExercises((prev) => [created, ...prev]);
    setCustomName("");
    setCustomNotes("");
    setShowCustomForm(false);
  }

  return (
    <div className="space-y-6">
      <div className="cp-panel p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <Database className="w-5 h-5 text-cp-cyan" />
            <div>
              <h2 className="font-mono font-bold text-sm uppercase tracking-wider text-white">
                DATABANK DE EJERCICIOS (FREE-EXERCISE-DB EN SQLITE)
              </h2>
              <p className="font-mono text-xs text-cp-muted">
                {totalCatalog || exercises.length} ejercicios indexados localmente + ejercicios personalizados
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => setShowCustomForm((v) => !v)}
            className="cp-btn-cyan px-3.5 py-2 text-xs font-mono flex items-center gap-1.5"
          >
            <Plus className="w-3.5 h-3.5" /> EJERCICIO PERSONALIZADO
          </button>
        </div>

        {showCustomForm && (
          <form
            onSubmit={handleCreateCustom}
            className="p-4 bg-black/60 border border-cp-cyan/40 grid grid-cols-1 sm:grid-cols-4 gap-3"
          >
            <input
              type="text"
              required
              value={customName}
              onChange={(e) => setCustomName(e.target.value)}
              placeholder="Nombre (ej. Press banca inclinado)"
              className="cp-input px-3 py-2 text-xs font-mono sm:col-span-2"
            />
            <input
              type="text"
              value={customMuscle}
              onChange={(e) => setCustomMuscle(e.target.value)}
              placeholder="Músculo principal"
              className="cp-input px-3 py-2 text-xs font-mono"
            />
            <input
              type="text"
              value={customEquipment}
              onChange={(e) => setCustomEquipment(e.target.value)}
              placeholder="Equipo"
              className="cp-input px-3 py-2 text-xs font-mono"
            />
            <input
              type="text"
              value={customNotes}
              onChange={(e) => setCustomNotes(e.target.value)}
              placeholder="Instrucciones breves (opcional)"
              className="cp-input px-3 py-2 text-xs font-mono sm:col-span-3"
            />
            <button type="submit" className="cp-btn-red py-2 text-xs font-mono">
              GUARDAR EN DB
            </button>
          </form>
        )}

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <div className="relative sm:col-span-2">
            <Search className="w-4 h-4 text-cp-muted absolute left-3 top-2.5" />
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Buscar por nombre, músculo o equipo (ej. bench press, squat, dumbbell)..."
              className="cp-input w-full pl-9 pr-3 py-2 text-xs font-mono"
            />
          </div>
          <select
            value={muscle}
            onChange={(e) => setMuscle(e.target.value)}
            className="cp-input px-3 py-2 text-xs font-mono"
          >
            <option value="">Todos los músculos</option>
            {muscles.map((m) => (
              <option key={m} value={m}>
                {m}
              </option>
            ))}
          </select>
        </div>
      </div>

      {loading && <p className="font-mono text-xs text-cp-cyan">Consultando SQLite Databank...</p>}

      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
        {exercises.map((ex) => {
          const isOpen = expandedId === ex.id;
          return (
            <div key={ex.id} className="cp-panel p-4 space-y-2">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <div className="flex items-center gap-2">
                    <h3 className="font-bold text-sm text-white">{ex.name}</h3>
                    {ex.custom && (
                      <span className="font-mono text-[10px] px-1.5 py-0.5 bg-cp-yellow/20 text-cp-yellow border border-cp-yellow/40">
                        CUSTOM
                      </span>
                    )}
                  </div>
                  <p className="font-mono text-[11px] text-cp-muted mt-0.5">
                    {ex.primaryMuscles || "general"} · {ex.equipment || "body only"} ·{" "}
                    {ex.level || "all"}
                  </p>
                </div>

                <div className="flex items-center gap-1.5 shrink-0">
                  <button
                    type="button"
                    onClick={() => onInsertExercise(ex.name)}
                    className="px-2 py-1 font-mono text-[11px] border border-cp-cyan/50 text-cp-cyan hover:bg-cp-cyan/15 flex items-center gap-1"
                    title="Enviar a terminal de entrenamiento"
                  >
                    Usar <ArrowUpRight className="w-3 h-3" />
                  </button>
                  <button
                    type="button"
                    onClick={() => setExpandedId(isOpen ? null : ex.id)}
                    className="p-1 text-cp-muted hover:text-white"
                  >
                    {isOpen ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
                  </button>
                </div>
              </div>

              {isOpen && ex.instructions?.length > 0 && (
                <ol className="list-decimal list-inside space-y-1 pt-2 border-t border-white/10 text-xs text-gray-300">
                  {ex.instructions.map((step, i) => (
                    <li key={i}>{step}</li>
                  ))}
                </ol>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}
