export interface UserView {
  id: string;
  email: string;
  handle: string;
  roleClass: string;
  district: string;
  streetCred: number;
  xp: number;
  createdAt: string;
}

export interface KycProfile {
  userId: string;
  fullName: string | null;
  documentType: string | null;
  documentNumber: string | null;
  birthDate: string | null;
  phone: string | null;
  city: string | null;
  emergencyContact: string | null;
  fitnessGoal: string | null;
  medicalNotes: string | null;
  kycStatus: "PENDING" | "VERIFIED" | string;
  verifiedAt: string | null;
  updatedAt: string;
}

export interface Exercise {
  id: string;
  name: string;
  category: string | null;
  level: string | null;
  force: string | null;
  mechanic: string | null;
  equipment: string | null;
  primaryMuscles: string | null;
  secondaryMuscles: string | null;
  instructions: string[];
  custom: boolean;
  userId: string | null;
}

export interface WorkoutSet {
  id?: string;
  workoutId?: string;
  exerciseId?: string | null;
  exerciseName: string;
  sets: number;
  reps: number;
  weightKg: number | null;
  notes?: string | null;
  sortOrder?: number;
}

export interface Workout {
  id: string;
  userId: string;
  title: string;
  rawText: string;
  parserMode: string;
  performedAt: string;
  district: string;
  storyChapterNumber: number;
  storyTitle: string;
  storyNarrative: string;
  xpEarned: number;
  totalVolumeKg: number;
  createdAt: string;
  sets: WorkoutSet[];
  pendingSync?: boolean;
}

export interface BodyMeasurement {
  id: string;
  userId: string;
  measuredAt: string;
  weightKg: number | null;
  heightCm: number | null;
  bmi: number | null;
  abdomenCm: number | null;
  waistCm: number | null;
  chestCm: number | null;
  hipsCm: number | null;
  neckCm: number | null;
  leftArmCm: number | null;
  rightArmCm: number | null;
  leftThighCm: number | null;
  rightThighCm: number | null;
  leftCalfCm: number | null;
  rightCalfCm: number | null;
  notes: string | null;
  createdAt: string;
  pendingSync?: boolean;
}

export const CYBERPUNK_ROLES = [
  "Solo",
  "Netrunner",
  "Tech",
  "Medtech",
  "Rockerboy",
  "Nomad",
  "Fixer",
  "Exec",
  "Lawman",
  "Media",
] as const;

export const NIGHT_CITY_DISTRICTS = [
  "Watson",
  "Westbrook",
  "Heywood",
  "Santo Domingo",
  "Pacifica",
  "City Center",
] as const;

export interface AiConfig {
  enabled: boolean;
  ready: boolean;
  provider: string;
  apiUrl: string;
  model: string;
  hasApiKey: boolean;
}

export interface RpgSheet {
  userId: string;
  roleAbility: string;
  roleRank: number;
  intStat: number;
  refStat: number;
  dexStat: number;
  techStat: number;
  coolStat: number;
  willStat: number;
  luckStat: number;
  moveStat: number;
  bodyStat: number;
  empStat: number;
  humanity: number;
  maxHumanity: number;
  eddies: number;
  bioSummary: string | null;
  gmNotes: string | null;
  updatedAt: string;
  maxHp: number;
  seriouslyWoundedThreshold: number;
  deathSave: number;
  effectiveEmp: number;
}

export interface CyberwareItem {
  id: string;
  userId: string;
  name: string;
  category: string;
  slot: string;
  rarity: string;
  humanityLoss: number;
  effect: string | null;
  lore: string | null;
  unlockedBy: string | null;
  equipped: boolean;
  createdAt: string;
}

export interface NightCityGig {
  id: string;
  userId: string;
  title: string;
  fixer: string;
  district: string;
  description: string;
  objective: string;
  status: "ACTIVE" | "COMPLETED" | "FAILED" | string;
  rewardXp: number;
  rewardEddies: number;
  rewardItem: string | null;
  createdAt: string;
  completedAt: string | null;
}

export interface RpgBundle {
  sheet: RpgSheet;
  cyberware: CyberwareItem[];
  gigs: NightCityGig[];
}

export interface AvatarProfile {
  userId: string;
  genderPresentation: string | null;
  buildDescription: string | null;
  hair: string | null;
  eyes: string | null;
  clothingStyle: string | null;
  cyberwareVisuals: string | null;
  visualStyle: string;
  backgroundScene: string | null;
  extraTraits: string | null;
  updatedAt: string;
}

export interface AvatarPrompt {
  id: string;
  userId: string;
  title: string;
  promptText: string;
  negativePrompt: string | null;
  stylePreset: string | null;
  createdBy: string;
  createdAt: string;
}

export interface AvatarBundle {
  profile: AvatarProfile;
  prompts: AvatarPrompt[];
}

export interface McpApiKeyView {
  id: string;
  label: string;
  keyPrefix: string;
  lastUsedAt: string | null;
  createdAt: string;
}

export interface CreatedMcpKey {
  key: McpApiKeyView;
  rawApiKey: string;
}
