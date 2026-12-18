PRAGMA foreign_keys = ON;
PRAGMA journal_mode = WAL;

CREATE TABLE IF NOT EXISTS users (
    id TEXT PRIMARY KEY,
    email TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    handle TEXT NOT NULL,
    role_class TEXT NOT NULL DEFAULT 'Solo',
    district TEXT NOT NULL DEFAULT 'Watson',
    street_cred INTEGER NOT NULL DEFAULT 1,
    xp INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS user_sessions (
    token_hash TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    expires_at TEXT NOT NULL,
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_sessions_user ON user_sessions(user_id);

CREATE TABLE IF NOT EXISTS kyc_profiles (
    user_id TEXT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    full_name TEXT,
    document_type TEXT,
    document_number TEXT,
    birth_date TEXT,
    phone TEXT,
    city TEXT,
    emergency_contact TEXT,
    fitness_goal TEXT,
    medical_notes TEXT,
    kyc_status TEXT NOT NULL DEFAULT 'PENDING',
    verified_at TEXT,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS exercises (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    category TEXT,
    level TEXT,
    force TEXT,
    mechanic TEXT,
    equipment TEXT,
    primary_muscles TEXT,
    secondary_muscles TEXT,
    instructions TEXT,
    is_custom INTEGER NOT NULL DEFAULT 0,
    user_id TEXT REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_exercises_name ON exercises(name);
CREATE INDEX IF NOT EXISTS idx_exercises_primary_muscles ON exercises(primary_muscles);

CREATE TABLE IF NOT EXISTS user_exercise_aliases (
    user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    alias_normalized TEXT NOT NULL,
    alias_display TEXT NOT NULL,
    exercise_id TEXT NOT NULL REFERENCES exercises(id) ON DELETE CASCADE,
    created_at TEXT NOT NULL,
    PRIMARY KEY (user_id, alias_normalized)
);

CREATE TABLE IF NOT EXISTS workouts (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    raw_text TEXT NOT NULL,
    parser_mode TEXT NOT NULL DEFAULT 'local',
    performed_at TEXT NOT NULL,
    district TEXT NOT NULL,
    story_chapter_number INTEGER NOT NULL DEFAULT 1,
    story_title TEXT,
    story_narrative TEXT,
    xp_earned INTEGER NOT NULL DEFAULT 0,
    total_volume_kg REAL NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_workouts_user_date ON workouts(user_id, performed_at DESC);

CREATE TABLE IF NOT EXISTS workout_sets (
    id TEXT PRIMARY KEY,
    workout_id TEXT NOT NULL REFERENCES workouts(id) ON DELETE CASCADE,
    exercise_id TEXT REFERENCES exercises(id) ON DELETE SET NULL,
    exercise_name TEXT NOT NULL,
    sets INTEGER NOT NULL,
    reps INTEGER NOT NULL,
    weight_kg REAL,
    notes TEXT,
    sort_order INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_workout_sets_workout ON workout_sets(workout_id);

CREATE TABLE IF NOT EXISTS body_measurements (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    measured_at TEXT NOT NULL,
    weight_kg REAL,
    height_cm REAL,
    bmi REAL,
    abdomen_cm REAL,
    waist_cm REAL,
    chest_cm REAL,
    hips_cm REAL,
    neck_cm REAL,
    left_arm_cm REAL,
    right_arm_cm REAL,
    left_thigh_cm REAL,
    right_thigh_cm REAL,
    left_calf_cm REAL,
    right_calf_cm REAL,
    notes TEXT,
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_measurements_user_date ON body_measurements(user_id, measured_at DESC);

CREATE TABLE IF NOT EXISTS user_ai_settings (
    user_id TEXT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    enabled INTEGER NOT NULL DEFAULT 0,
    provider TEXT NOT NULL DEFAULT 'gemini',
    api_url TEXT NOT NULL,
    api_key TEXT,
    model TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS mcp_api_keys (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    label TEXT NOT NULL,
    key_hash TEXT NOT NULL UNIQUE,
    key_prefix TEXT NOT NULL,
    last_used_at TEXT,
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_mcp_keys_user ON mcp_api_keys(user_id);

CREATE TABLE IF NOT EXISTS rpg_sheets (
    user_id TEXT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    role_ability TEXT NOT NULL DEFAULT 'Combat Awareness',
    role_rank INTEGER NOT NULL DEFAULT 4,
    int_stat INTEGER NOT NULL DEFAULT 6,
    ref_stat INTEGER NOT NULL DEFAULT 6,
    dex_stat INTEGER NOT NULL DEFAULT 6,
    tech_stat INTEGER NOT NULL DEFAULT 5,
    cool_stat INTEGER NOT NULL DEFAULT 6,
    will_stat INTEGER NOT NULL DEFAULT 6,
    luck_stat INTEGER NOT NULL DEFAULT 6,
    move_stat INTEGER NOT NULL DEFAULT 6,
    body_stat INTEGER NOT NULL DEFAULT 6,
    emp_stat INTEGER NOT NULL DEFAULT 6,
    humanity INTEGER NOT NULL DEFAULT 60,
    max_humanity INTEGER NOT NULL DEFAULT 60,
    eddies INTEGER NOT NULL DEFAULT 500,
    bio_summary TEXT,
    gm_notes TEXT,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS user_cyberware (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    category TEXT NOT NULL DEFAULT 'Fashionware',
    slot TEXT NOT NULL DEFAULT 'General',
    rarity TEXT NOT NULL DEFAULT 'Common',
    humanity_loss INTEGER NOT NULL DEFAULT 0,
    effect TEXT,
    lore TEXT,
    unlocked_by TEXT,
    equipped INTEGER NOT NULL DEFAULT 1,
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_cyberware_user ON user_cyberware(user_id);

CREATE TABLE IF NOT EXISTS user_gigs (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    fixer TEXT NOT NULL DEFAULT 'Wakako Okada',
    district TEXT NOT NULL DEFAULT 'Watson',
    description TEXT NOT NULL,
    objective TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'ACTIVE',
    reward_xp INTEGER NOT NULL DEFAULT 120,
    reward_eddies INTEGER NOT NULL DEFAULT 250,
    reward_item TEXT,
    created_at TEXT NOT NULL,
    completed_at TEXT
);

CREATE INDEX IF NOT EXISTS idx_gigs_user ON user_gigs(user_id, status);

CREATE TABLE IF NOT EXISTS avatar_profiles (
    user_id TEXT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    gender_presentation TEXT,
    build_description TEXT,
    hair TEXT,
    eyes TEXT,
    clothing_style TEXT,
    cyberware_visuals TEXT,
    visual_style TEXT NOT NULL DEFAULT 'Cyberpunk RED anime cel-shaded, dramatic red and cyan neon lighting, sharp ink lines',
    background_scene TEXT,
    extra_traits TEXT,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS avatar_prompts (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    prompt_text TEXT NOT NULL,
    negative_prompt TEXT,
    style_preset TEXT,
    created_by TEXT NOT NULL DEFAULT 'agent',
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_avatar_prompts_user ON avatar_prompts(user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS share_cards (
    token TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    summary_text TEXT,
    image_data_url TEXT,
    snapshot_json TEXT NOT NULL,
    expires_at TEXT NOT NULL,
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_share_cards_user ON share_cards(user_id, created_at DESC);
