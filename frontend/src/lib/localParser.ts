import type { WorkoutSet } from "./types";

const NAME_FIRST =
  /^(.+?)\s+(\d{1,2})\s*[xX×]\s*(\d{1,3})(?:\s*(?:@|con|a)?\s*(\d+(?:[.,]\d+)?)\s*(kg|kilos|lb|lbs)?)?(?:\s*[-:]\s*(.*))?$/i;

const SETS_FIRST =
  /^(\d{1,2})\s*[xX×]\s*(\d{1,3})\s+(?:de\s+)?(.+?)(?:\s+(?:@|con|a)?\s*(\d+(?:[.,]\d+)?)\s*(kg|kilos|lb|lbs))?(?:\s*[-:]\s*(.*))?$/i;

const NATURAL_SPANISH =
  /(\d{1,2})\s*(?:series|sets)\s*(?:de\s+)?(.+?)\s*(?:a|de|x)?\s*(\d{1,3})\s*(?:reps|repeticiones)(?:.*?(\d+(?:[.,]\d+)?)\s*(kg|kilos|lb|lbs))?/i;

export function parseWorkoutTextLocally(rawText: string): {
  sets: WorkoutSet[];
  warnings: string[];
} {
  const sets: WorkoutSet[] = [];
  const warnings: string[] = [];

  for (const rawLine of rawText.split(/[\r\n;]+/)) {
    const line = rawLine.trim().replace(/^[-*•\d.)]+\s*/, "");
    if (!line) continue;

    let match = line.match(NAME_FIRST);
    if (match) {
      sets.push(buildSet(match[1], match[2], match[3], match[4], match[5], match[6]));
      continue;
    }

    match = line.match(SETS_FIRST);
    if (match) {
      sets.push(buildSet(match[3], match[1], match[2], match[4], match[5], match[6]));
      continue;
    }

    match = line.match(NATURAL_SPANISH);
    if (match) {
      sets.push(buildSet(match[2], match[1], match[3], match[4], match[5], undefined));
      continue;
    }

    warnings.push(`Formato no reconocido: "${line}"`);
  }

  return { sets, warnings };
}

function buildSet(
  name: string,
  setsStr: string,
  repsStr: string,
  weightStr?: string,
  unit?: string,
  notes?: string
): WorkoutSet {
  let weightKg: number | null = null;
  if (weightStr) {
    let val = parseFloat(weightStr.replace(",", "."));
    if (unit && unit.toLowerCase().startsWith("lb")) {
      val = Math.round(val * 0.45359237 * 10) / 10;
    }
    weightKg = val;
  }
  return {
    exerciseName: name.trim().replace(/\s+/g, " "),
    sets: parseInt(setsStr, 10),
    reps: parseInt(repsStr, 10),
    weightKg,
    notes: notes?.trim() || null,
  };
}
