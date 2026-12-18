import type {
  AiConfig,
  AvatarBundle,
  AvatarProfile,
  AvatarPrompt,
  BodyMeasurement,
  CreatedMcpKey,
  CyberwareItem,
  Exercise,
  KycProfile,
  McpApiKeyView,
  NightCityGig,
  RpgBundle,
  UserView,
  Workout,
  WorkoutSet,
} from "./types";

const API_BASE =
  typeof window !== "undefined" && window.location.port === "3000"
    ? "http://localhost:8080"
    : "";

const TOKEN_KEY = "poketgym_token";
const CACHE_PREFIX = "poketgym_cache_";
const QUEUE_KEY = "poketgym_offline_queue";

export interface OfflineQueueItem {
  id: string;
  type: "workout" | "measurement";
  payload: Record<string, unknown>;
  createdAt: string;
}

export function getStoredToken(): string | null {
  if (typeof window === "undefined") return null;
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token: string | null) {
  if (typeof window === "undefined") return;
  if (token) localStorage.setItem(TOKEN_KEY, token);
  else localStorage.removeItem(TOKEN_KEY);
}

export function saveCache<T>(key: string, data: T) {
  if (typeof window === "undefined") return;
  try {
    localStorage.setItem(CACHE_PREFIX + key, JSON.stringify(data));
  } catch {
    // ignore quota errors
  }
}

export function loadCache<T>(key: string, fallback: T): T {
  if (typeof window === "undefined") return fallback;
  try {
    const raw = localStorage.getItem(CACHE_PREFIX + key);
    return raw ? (JSON.parse(raw) as T) : fallback;
  } catch {
    return fallback;
  }
}

export function getOfflineQueue(): OfflineQueueItem[] {
  return loadCache<OfflineQueueItem[]>(QUEUE_KEY, []);
}

export function pushOfflineQueue(item: Omit<OfflineQueueItem, "id" | "createdAt">) {
  const queue = getOfflineQueue();
  const entry: OfflineQueueItem = {
    ...item,
    id: "local_" + Date.now() + "_" + Math.random().toString(36).slice(2, 7),
    createdAt: new Date().toISOString(),
  };
  queue.push(entry);
  saveCache(QUEUE_KEY, queue);
  return entry;
}

export async function flushOfflineQueue(): Promise<number> {
  const queue = getOfflineQueue();
  if (queue.length === 0) return 0;

  const remaining: OfflineQueueItem[] = [];
  let synced = 0;

  for (const item of queue) {
    try {
      if (item.type === "workout") {
        await apiRequest("/api/workouts", {
          method: "POST",
          body: JSON.stringify(item.payload),
        });
      } else if (item.type === "measurement") {
        await apiRequest("/api/measurements", {
          method: "POST",
          body: JSON.stringify(item.payload),
        });
      }
      synced++;
    } catch {
      remaining.push(item);
    }
  }

  saveCache(QUEUE_KEY, remaining);
  return synced;
}

export async function apiRequest<T>(path: string, init?: RequestInit): Promise<T> {
  const token = getStoredToken();
  const headers: Record<string, string> = {
    "Content-Type": "application/json",
    ...(init?.headers as Record<string, string> | undefined),
  };
  if (token) {
    headers["Authorization"] = `Bearer ${token}`;
  }

  const res = await fetch(`${API_BASE}${path}`, {
    ...init,
    headers,
    credentials: "include",
  });

  if (!res.ok) {
    let message = `Error HTTP ${res.status}`;
    try {
      const body = await res.json();
      if (body?.error) message = body.error;
    } catch {
      // ignore
    }
    throw new Error(message);
  }

  return res.json() as Promise<T>;
}

export const api = {
  register: (body: {
    email: string;
    password?: string;
    handle: string;
    roleClass: string;
    district: string;
  }) =>
    apiRequest<{ user?: UserView; token?: string; magicLinkSent?: boolean; message?: string }>(
      "/api/auth/register",
      {
        method: "POST",
        body: JSON.stringify(body),
      }
    ),

  requestMagicLink: (email: string) =>
    apiRequest<{ magicLinkSent: boolean; message: string }>("/api/auth/magic-link", {
      method: "POST",
      body: JSON.stringify({ email }),
    }),

  login: (body: { email: string; password: string }) =>
    apiRequest<{ user: UserView; token: string }>("/api/auth/login", {
      method: "POST",
      body: JSON.stringify(body),
    }),

  logout: () => apiRequest<{ status: string }>("/api/auth/logout", { method: "POST" }),

  getProfile: () => apiRequest<{ user: UserView; kyc: KycProfile }>("/api/profile"),

  updateProfile: (body: { handle: string; roleClass: string; district: string }) =>
    apiRequest<UserView>("/api/profile", { method: "PUT", body: JSON.stringify(body) }),

  updateKyc: (body: Partial<KycProfile>) =>
    apiRequest<KycProfile>("/api/profile/kyc", { method: "PUT", body: JSON.stringify(body) }),

  getAiConfig: () => apiRequest<AiConfig>("/api/profile/ai"),

  updateAiConfig: (body: {
    enabled: boolean;
    provider: string;
    apiUrl: string;
    apiKey?: string;
    model: string;
  }) =>
    apiRequest<AiConfig>("/api/profile/ai", { method: "PUT", body: JSON.stringify(body) }),

  testAiConnection: () =>
    apiRequest<{ ok: boolean; reply: string }>("/api/profile/ai/test", { method: "POST" }),

  listWorkouts: () =>
    apiRequest<{ items: Workout[]; aiAvailable: boolean }>("/api/workouts?limit=60"),

  parsePreview: (rawText: string, preferAi: boolean) =>
    apiRequest<{
      modeUsed: string;
      aiAvailable: boolean;
      sets: WorkoutSet[];
      warnings: string[];
    }>("/api/workouts/parse", {
      method: "POST",
      body: JSON.stringify({ rawText, preferAi }),
    }),

  createWorkout: (body: {
    title?: string;
    rawText: string;
    performedAt?: string;
    district?: string;
    preferAi?: boolean;
  }) =>
    apiRequest<{ workout: Workout; updatedUser: UserView; warnings: string[] }>("/api/workouts", {
      method: "POST",
      body: JSON.stringify(body),
    }),

  deleteWorkout: (id: string) =>
    apiRequest<{ deleted: boolean }>(`/api/workouts/${id}`, { method: "DELETE" }),

  searchExercises: (params: { q?: string; muscle?: string; equipment?: string; limit?: number }) => {
    const sp = new URLSearchParams();
    if (params.q) sp.set("q", params.q);
    if (params.muscle) sp.set("muscle", params.muscle);
    if (params.equipment) sp.set("equipment", params.equipment);
    sp.set("limit", String(params.limit ?? 50));
    return apiRequest<{ items: Exercise[]; totalCatalog: number }>(`/api/exercises?${sp.toString()}`);
  },

  getExerciseMeta: () => apiRequest<{ muscles: string[] }>("/api/exercises/catalog-meta"),

  createExercise: (body: {
    name: string;
    primaryMuscles: string;
    equipment: string;
    level: string;
    instructions: string[];
  }) =>
    apiRequest<Exercise>("/api/exercises", { method: "POST", body: JSON.stringify(body) }),

  listMeasurements: () => apiRequest<{ items: BodyMeasurement[] }>("/api/measurements?limit=60"),

  createMeasurement: (body: Record<string, unknown>) =>
    apiRequest<BodyMeasurement>("/api/measurements", {
      method: "POST",
      body: JSON.stringify(body),
    }),

  deleteMeasurement: (id: string) =>
    apiRequest<{ deleted: boolean }>(`/api/measurements/${id}`, { method: "DELETE" }),

  getRpg: () => apiRequest<RpgBundle>("/api/rpg"),

  grantCyberware: (body: Record<string, unknown>) =>
    apiRequest<CyberwareItem>("/api/rpg/cyberware", {
      method: "POST",
      body: JSON.stringify(body),
    }),

  toggleCyberware: (id: string, equipped: boolean) =>
    apiRequest<{ updated: boolean }>(`/api/rpg/cyberware/${id}/equip`, {
      method: "PATCH",
      body: JSON.stringify({ equipped }),
    }),

  createGig: (body: Record<string, unknown>) =>
    apiRequest<NightCityGig>("/api/rpg/gigs", {
      method: "POST",
      body: JSON.stringify(body),
    }),

  updateGigStatus: (id: string, status: "ACTIVE" | "COMPLETED" | "FAILED") =>
    apiRequest<NightCityGig>(`/api/rpg/gigs/${id}/status`, {
      method: "PATCH",
      body: JSON.stringify({ status }),
    }),

  getAvatar: () => apiRequest<AvatarBundle>("/api/avatar"),

  updateAvatarProfile: (body: Partial<AvatarProfile>) =>
    apiRequest<AvatarProfile>("/api/avatar/profile", {
      method: "PUT",
      body: JSON.stringify(body),
    }),

  generateAvatarPrompt: (body?: { title?: string; sceneOverride?: string; styleOverride?: string }) =>
    apiRequest<AvatarPrompt>("/api/avatar/prompts/generate", {
      method: "POST",
      body: JSON.stringify(body ?? {}),
    }),

  deleteAvatarPrompt: (id: string) =>
    apiRequest<{ deleted: boolean }>(`/api/avatar/prompts/${id}`, { method: "DELETE" }),

  listMcpKeys: () => apiRequest<{ items: McpApiKeyView[] }>("/api/profile/mcp-keys"),

  createMcpKey: (label: string) =>
    apiRequest<CreatedMcpKey>("/api/profile/mcp-keys", {
      method: "POST",
      body: JSON.stringify({ label }),
    }),

  revokeMcpKey: (id: string) =>
    apiRequest<{ revoked: boolean }>(`/api/profile/mcp-keys/${id}`, { method: "DELETE" }),
};
