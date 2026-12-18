"use client";

import { useMemo, useState } from "react";
import { Calendar, Trash2, Dumbbell, Flame } from "lucide-react";
import type { Workout } from "@/lib/types";

interface Props {
  workouts: Workout[];
  onDelete: (id: string) => Promise<void>;
}

export function HistoryPanel({ workouts, onDelete }: Props) {
  const [selectedMonth, setSelectedMonth] = useState<string>("ALL");

  const months = useMemo(() => {
    const set = new Set<string>();
    workouts.forEach((w) => {
      if (w.performedAt?.length >= 7) set.add(w.performedAt.slice(0, 7));
    });
    return Array.from(set).sort().reverse();
  }, [workouts]);

  const filtered = useMemo(() => {
    if (selectedMonth === "ALL") return workouts;
    return workouts.filter((w) => w.performedAt.startsWith(selectedMonth));
  }, [workouts, selectedMonth]);

  const totalVolume = filtered.reduce((acc, w) => acc + (w.totalVolumeKg || 0), 0);
  const totalSets = filtered.reduce(
    (acc, w) => acc + w.sets.reduce((sAcc, s) => sAcc + s.sets, 0),
    0
  );

  return (
    <div className="space-y-6">
      <div className="cp-panel p-5 flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <Calendar className="w-6 h-6 text-cp-cyan" />
          <div>
            <h2 className="font-mono font-bold text-base uppercase tracking-wider text-white">
              HISTORIAL DE GIGS Y CALENDARIO
            </h2>
            <p className="font-mono text-xs text-cp-muted">
              {filtered.length} sesiones · {totalSets} series · {Math.round(totalVolume)} kg movidos
            </p>
          </div>
        </div>

        <select
          value={selectedMonth}
          onChange={(e) => setSelectedMonth(e.target.value)}
          className="cp-input px-3 py-2 font-mono text-xs"
        >
          <option value="ALL">Todos los meses</option>
          {months.map((m) => (
            <option key={m} value={m}>
              Mes: {m}
            </option>
          ))}
        </select>
      </div>

      {filtered.length === 0 ? (
        <div className="cp-panel p-8 text-center font-mono text-xs text-cp-muted">
          Sin entrenamientos registrados en este periodo.
        </div>
      ) : (
        <div className="space-y-4">
          {filtered.map((w) => (
            <div key={w.id} className="cp-panel p-5 space-y-3">
              <div className="flex flex-wrap items-start justify-between gap-3 border-b border-white/10 pb-3">
                <div>
                  <div className="flex items-center gap-2 font-mono text-xs">
                    <span className="text-cp-cyan">{w.performedAt}</span>
                    <span className="text-cp-muted">·</span>
                    <span className="text-cp-red">{w.storyTitle}</span>
                    <span className="text-cp-muted">·</span>
                    <span className="text-cp-muted uppercase">{w.parserMode}</span>
                  </div>
                  <h3 className="text-lg font-bold text-white mt-0.5">{w.title}</h3>
                </div>

                <div className="flex items-center gap-3">
                  <span className="font-mono text-xs text-cp-yellow flex items-center gap-1">
                    <Flame className="w-3.5 h-3.5" /> {Math.round(w.totalVolumeKg)} kg
                  </span>
                  {!w.pendingSync && (
                    <button
                      type="button"
                      onClick={() => onDelete(w.id)}
                      className="p-1.5 text-cp-muted hover:text-cp-red border border-white/10 hover:border-cp-red transition"
                      title="Eliminar entrenamiento"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  )}
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2">
                {w.sets.map((s, i) => (
                  <div
                    key={s.id || i}
                    className="p-2.5 bg-black/50 border border-white/10 flex items-center justify-between font-mono text-xs"
                  >
                    <span className="text-white flex items-center gap-1.5 truncate pr-2">
                      <Dumbbell className="w-3.5 h-3.5 text-cp-red shrink-0" />
                      <span className="truncate">{s.exerciseName}</span>
                    </span>
                    <span className="shrink-0 text-cp-cyan">
                      {s.sets}×{s.reps}
                      {s.weightKg != null ? ` · ${s.weightKg}kg` : ""}
                    </span>
                  </div>
                ))}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
