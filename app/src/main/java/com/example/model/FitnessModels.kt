package com.example.model

enum class AppLanguage {
    ARABIC,
    ENGLISH
}

enum class Equipment(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val homeAvailableDefault: Boolean
) {
    BODYWEIGHT("bodyweight", "Bodyweight", "وزن الجسم", true),
    BARBELL("barbell", "Olympic Barbell", "البار الأولمبي", false),
    DUMBBELLS("dumbbells", "Free Weights (Dumbbells)", "الأثقال اليدوية", true),
    CABLES("cables", "Cable Station", "أجهزة الكوابل", false),
    MACHINES("machines", "Gym Machines", "أجهزة النادي", false),
    PULL_UP_BAR("pull_up_bar", "Pull-Up Bar", "عارضة العقلة", true),
    KETTLEBELLS("kettlebells", "Kettlebell", "الكرة الحديدية", false),
    BENCH("bench", "Training Bench", "مقعد التمرين", false),
    SQUAT_RACK("squat_rack", "Squat Rack", "حامل القرفصاء", false),
    BANDS("bands", "Resistance Bands", "أحزمة المقاومة", true);

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn

    companion object {
        fun fromId(id: String): Equipment? = entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }
    }
}

enum class MuscleGroup(
    val id: String,
    val labelEn: String,
    val labelAr: String
) {
    CHEST("chest", "Chest", "عضلات الصدر"),
    BACK("back", "Back", "عضلات الظهر"),
    SHOULDERS("shoulders", "Shoulders", "عضلات الأكتاف"),
    QUADS("quads", "Quads", "الفخذ الأمامي"),
    HAMSTRINGS_GLUTES("hamstrings_glutes", "Glutes & Hamstrings", "الأرداف والفخذ الخلفي"),
    ARMS("arms", "Arms", "الذراعان"),
    CORE("core", "Core", "البطن والجذع");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

enum class AnimationKey {
    IDLE,
    BENCH_PRESS,
    PUSH_UP,
    SQUAT,
    GOBLET_SQUAT,
    DEADLIFT,
    PULL_UP,
    LAT_PULLDOWN,
    BARBELL_ROW,
    OVERHEAD_PRESS,
    BICEP_CURL,
    TRICEP_PUSHDOWN,
    LUNGE,
    PLANK,
    KETTLEBELL_SWING,
    LATERAL_RAISE,
    DIP
}

enum class JointCalloutAnchor {
    CHEST_SCAPULA,
    ELBOW_PATH,
    LUMBAR_NEUTRAL,
    KNEE_TRACKING,
    SHOULDER_STACK,
    HIP_HINGE,
    CORE_BRACE
}

enum class BodyBuildPreset(
    val labelEn: String,
    val labelAr: String,
    val muscleFactor: Float,
    val fatFactor: Float
) {
    LEAN("Lean & Toned", "نحيف ومشدود", 0.35f, 0.20f),
    ATHLETIC("Balanced Athletic", "رياضي متوازن", 0.65f, 0.30f),
    MUSCULAR("Muscular Build", "بنية عضلية واضحة", 0.92f, 0.35f),
    POWER("Heavy Frame", "بنية قوية عريضة", 0.85f, 0.65f)
}

data class BodyProfile(
    val heightCm: Float = 176f,
    val weightKg: Float = 75f,
    val muscleFactor: Float = 0.65f,
    val fatFactor: Float = 0.30f
)

data class UserCapacityProfile(
    val maxPushUps: Int = 15,
    val maxBenchKg: Float = 50f,
    val maxSquatKg: Float = 70f,
    val maxRowKg: Float = 50f,
    val availableDays: Int = 3,
    val sorenessOrLimits: String = ""
)

data class ExerciseDefinition(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val targetMuscle: MuscleGroup,
    val secondaryMuscles: List<MuscleGroup>,
    val equipmentRequired: Equipment,
    val animationKey: AnimationKey,
    val formCuesEn: List<String>,
    val formCuesAr: List<String>,
    val jointAnchor: JointCalloutAnchor,
    val jointCalloutEn: String,
    val jointCalloutAr: String,
    val defaultSets: Int = 3,
    val defaultReps: String = "8-12",
    val defaultRestSec: Int = 90,
    val swapAlternatives: List<String> = emptyList()
) {
    fun name(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
    fun formCues(isArabic: Boolean): List<String> = if (isArabic) formCuesAr else formCuesEn
    fun jointCallout(isArabic: Boolean): String = if (isArabic) jointCalloutAr else jointCalloutEn
}

enum class PlanGoal(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val subtitleEn: String,
    val subtitleAr: String
) {
    HYPERTROPHY(
        "hypertrophy",
        "Muscle Hypertrophy",
        "تضخيم العضلات",
        "Increase lean muscle volume and sculpted definition.",
        "زيادة الحجم العضلي وبناء بنية متناسقة بوضوح."
    ),
    STRENGTH(
        "strength",
        "Strength without Bulk",
        "بناء القوة العضلية بدون تضخيم",
        "High neuromuscular strength and dense power without excess mass.",
        "رفع القوة الفعلية والقدرة العصبية مع جسم مشدود بدون زيادة حجم مفرطة."
    ),
    CONDITIONING(
        "conditioning",
        "Conditioning, Fat Loss & Mobility",
        "لياقة وتحمل / خسارة دهون / مرونة",
        "Improve stamina, burn fat, and move pain-free.",
        "تحسين اللياقة القلبية وحرق الدهون مع مرونة مفاصل أفضل."
    )
}

enum class PlanSplit(val labelEn: String, val labelAr: String) {
    FULL_BODY("Full Body", "الجسم بالكامل"),
    UPPER_LOWER("Upper / Lower", "علوي / سفلي"),
    PUSH_PULL_LEGS("Push / Pull / Legs", "دفع / سحب / أرجل"),
    HOME_EXPRESS("Home Routine", "برنامج منزلي")
}

data class PlanExerciseEntry(
    val exerciseId: String,
    val sets: Int,
    val targetReps: String,
    val restSeconds: Int
)

data class PlanDay(
    val dayNumber: Int,
    val titleEn: String,
    val titleAr: String,
    val exercises: List<PlanExerciseEntry>
) {
    fun title(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
}

data class WorkoutPlan(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val goal: PlanGoal,
    val split: PlanSplit,
    val durationMinutes: Int,
    val isHomeFriendly: Boolean,
    val isAiGenerated: Boolean = false,
    val days: List<PlanDay>
) {
    fun title(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
}

data class GymProfile(
    val id: String,
    val name: String,
    val isHome: Boolean,
    val equipment: Set<Equipment>
)

data class WorkoutSetLog(
    val setIndex: Int,
    val weightKg: Float,
    val reps: Int,
    val completed: Boolean = false,
    val isPr: Boolean = false
)

data class ActiveExerciseState(
    val exercise: ExerciseDefinition,
    val sets: MutableList<WorkoutSetLog>,
    val restSeconds: Int,
    val previousBestWeightKg: Float,
    val previousVolumeKg: Float
)

data class WorkoutSummaryRecord(
    val id: Long,
    val planTitle: String,
    val dayTitle: String,
    val completedAtMillis: Long,
    val durationSeconds: Int,
    val totalVolumeKg: Float,
    val completedSets: Int,
    val prsAchieved: Int
)
