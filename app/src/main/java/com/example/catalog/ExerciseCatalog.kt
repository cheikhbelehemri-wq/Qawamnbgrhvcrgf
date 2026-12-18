package com.example.catalog

import com.example.model.AnimationKey
import com.example.model.Equipment
import com.example.model.ExerciseDefinition
import com.example.model.JointCalloutAnchor
import com.example.model.MuscleGroup
import com.example.model.PlanDay
import com.example.model.PlanExerciseEntry
import com.example.model.PlanGoal
import com.example.model.PlanSplit
import com.example.model.WorkoutPlan

object ExerciseCatalog {
    val all: List<ExerciseDefinition> = listOf(
        ExerciseDefinition(
            id = "ex_barbell_bench_press",
            nameEn = "Barbell Bench Press",
            nameAr = "دفع الصدر بالبار الأولمبي",
            targetMuscle = MuscleGroup.CHEST,
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.ARMS),
            equipmentRequired = Equipment.BARBELL,
            animationKey = AnimationKey.BENCH_PRESS,
            formCuesEn = listOf(
                "Retract shoulder blades into the bench before unracking.",
                "Lower bar to mid-chest with elbows tucked at ~45°.",
                "Drive feet into floor and press smoothly."
            ),
            formCuesAr = listOf(
                "ثبّت لوحي الكتف للخلف والأسفل على مقعد التمرين قبل سحب البار.",
                "أنزل البار لمنتصف الصدر بزاوية مرفق 45 درجة مع الجسم.",
                "ثبّت قدميك على الأرض وادفع البار بمسار متوازن."
            ),
            jointAnchor = JointCalloutAnchor.CHEST_SCAPULA,
            jointCalloutEn = "Scapula Retracted • 45° Elbow",
            jointCalloutAr = "تثبيت الكتفين • مرفق 45°",
            defaultSets = 4,
            defaultReps = "6-8",
            defaultRestSec = 120,
            swapAlternatives = listOf("ex_dumbbell_chest_press", "ex_pushup", "ex_machine_chest_press")
        ),
        ExerciseDefinition(
            id = "ex_dumbbell_chest_press",
            nameEn = "Dumbbell Chest Press",
            nameAr = "دفع الصدر بالأثقال اليدوية",
            targetMuscle = MuscleGroup.CHEST,
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.ARMS),
            equipmentRequired = Equipment.DUMBBELLS,
            animationKey = AnimationKey.BENCH_PRESS,
            formCuesEn = listOf(
                "Keep wrists stacked directly above elbows.",
                "Control the eccentric for 2 seconds.",
                "Avoid banging weights together at lockout."
            ),
            formCuesAr = listOf(
                "حافظ على استقامة الرسغ فوق المرفق مباشرة.",
                "تحكم في النزول لمدة ثانيتين بالكامل.",
                "تجنب تصادم الأثقال عند الوصول للأعلى."
            ),
            jointAnchor = JointCalloutAnchor.ELBOW_PATH,
            jointCalloutEn = "Wrist Stacked Over Elbow",
            jointCalloutAr = "الرسغ عمودي فوق المرفق",
            defaultSets = 3,
            defaultReps = "8-12",
            defaultRestSec = 90,
            swapAlternatives = listOf("ex_pushup", "ex_barbell_bench_press", "ex_machine_chest_press")
        ),
        ExerciseDefinition(
            id = "ex_machine_chest_press",
            nameEn = "Machine Chest Press",
            nameAr = "دفع الصدر على الجهاز",
            targetMuscle = MuscleGroup.CHEST,
            secondaryMuscles = listOf(MuscleGroup.ARMS),
            equipmentRequired = Equipment.MACHINES,
            animationKey = AnimationKey.BENCH_PRESS,
            formCuesEn = listOf(
                "Align seat height so handles track mid-chest.",
                "Keep upper back glued to the pad."
            ),
            formCuesAr = listOf(
                "اضبط ارتفاع المقعد ليكون المقبض بمحاذاة منتصف الصدر.",
                "أبقِ أعلى الظهر ملتصقاً بالمسند طوال الحركة."
            ),
            jointAnchor = JointCalloutAnchor.CHEST_SCAPULA,
            jointCalloutEn = "Mid-Chest Handle Line",
            jointCalloutAr = "مسار المقبض بمنتصف الصدر",
            defaultSets = 3,
            defaultReps = "10-12",
            defaultRestSec = 75,
            swapAlternatives = listOf("ex_dumbbell_chest_press", "ex_pushup", "ex_cable_fly")
        ),
        ExerciseDefinition(
            id = "ex_cable_fly",
            nameEn = "Standing Cable Fly",
            nameAr = "تفتيح الصدر بالكوابل",
            targetMuscle = MuscleGroup.CHEST,
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
            equipmentRequired = Equipment.CABLES,
            animationKey = AnimationKey.BENCH_PRESS,
            formCuesEn = listOf(
                "Maintain a slight soft bend in elbows throughout.",
                "Squeeze chest across the centerline."
            ),
            formCuesAr = listOf(
                "حافظ على انحناء طفيف وثابت في المرفقين.",
                "اعصر عضلات الصدر عند التقاء اليدين أمام المنتصف."
            ),
            jointAnchor = JointCalloutAnchor.CHEST_SCAPULA,
            jointCalloutEn = "Soft Elbow Arc",
            jointCalloutAr = "قوس مرفق ثابت",
            defaultSets = 3,
            defaultReps = "12-15",
            defaultRestSec = 60,
            swapAlternatives = listOf("ex_pushup", "ex_dumbbell_chest_press")
        ),
        ExerciseDefinition(
            id = "ex_pushup",
            nameEn = "Controlled Push-Up",
            nameAr = "تمرين الضغط بتحكم",
            targetMuscle = MuscleGroup.CHEST,
            secondaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.ARMS),
            equipmentRequired = Equipment.BODYWEIGHT,
            animationKey = AnimationKey.PUSH_UP,
            formCuesEn = listOf(
                "Brace core and glutes so hips never sag.",
                "Lower chest near floor; press full range."
            ),
            formCuesAr = listOf(
                "شد عضلات الجذع والأرداف لمنع هبوط الحوض.",
                "انزل بالصدر حتى يقترب من الأرض ثم ادفع بمدى كامل."
            ),
            jointAnchor = JointCalloutAnchor.CORE_BRACE,
            jointCalloutEn = "Rigid Plank Line",
            jointCalloutAr = "استقامة الجذع والحوض",
            defaultSets = 3,
            defaultReps = "12-20",
            defaultRestSec = 60,
            swapAlternatives = listOf("ex_dumbbell_chest_press", "ex_dip")
        ),
        ExerciseDefinition(
            id = "ex_dip",
            nameEn = "Parallel Bar Dip",
            nameAr = "تمرين الغطس المتوازي",
            targetMuscle = MuscleGroup.CHEST,
            secondaryMuscles = listOf(MuscleGroup.ARMS, MuscleGroup.SHOULDERS),
            equipmentRequired = Equipment.BODYWEIGHT,
            animationKey = AnimationKey.DIP,
            formCuesEn = listOf(
                "Depress shoulders away from ears at top.",
                "Lean torso slightly forward and descend to 90°."
            ),
            formCuesAr = listOf(
                "أنزل الكتفين بعيداً عن الأذنين في الأعلى.",
                "مل بالجذع قليلاً للأمام وانزل حتى زاوية 90°."
            ),
            jointAnchor = JointCalloutAnchor.SHOULDER_STACK,
            jointCalloutEn = "Depressed Shoulders",
            jointCalloutAr = "تثبيت الكتفين للأسفل",
            defaultSets = 3,
            defaultReps = "8-12",
            defaultRestSec = 90,
            swapAlternatives = listOf("ex_pushup", "ex_tricep_pushdown")
        ),
        ExerciseDefinition(
            id = "ex_pullup",
            nameEn = "Pull-Up",
            nameAr = "سحب العقلة",
            targetMuscle = MuscleGroup.BACK,
            secondaryMuscles = listOf(MuscleGroup.ARMS),
            equipmentRequired = Equipment.PULL_UP_BAR,
            animationKey = AnimationKey.PULL_UP,
            formCuesEn = listOf(
                "Initiate pull by driving elbows down toward ribs.",
                "Pause briefly with chin over bar; full dead-hang return."
            ),
            formCuesAr = listOf(
                "ابدأ السحب بدفع المرفقين للأسفل نحو الأضلاع.",
                "اثبت لحظة أعلى العارضة ثم انزل بمدى كامل."
            ),
            jointAnchor = JointCalloutAnchor.CHEST_SCAPULA,
            jointCalloutEn = "Drive Elbows to Ribs",
            jointCalloutAr = "سحب المرفقين نحو الأضلاع",
            defaultSets = 4,
            defaultReps = "6-10",
            defaultRestSec = 105,
            swapAlternatives = listOf("ex_lat_pulldown", "ex_band_row", "ex_dumbbell_row")
        ),
        ExerciseDefinition(
            id = "ex_lat_pulldown",
            nameEn = "Lat Pulldown",
            nameAr = "السحب العلوي لعضلات الظهر",
            targetMuscle = MuscleGroup.BACK,
            secondaryMuscles = listOf(MuscleGroup.ARMS),
            equipmentRequired = Equipment.CABLES,
            animationKey = AnimationKey.LAT_PULLDOWN,
            formCuesEn = listOf(
                "Lean back slightly (~10°) and pull bar to upper chest.",
                "Avoid swinging torso for momentum."
            ),
            formCuesAr = listOf(
                "مل قليلاً للخلف واسحب القبضة نحو أعلى الصدر.",
                "تجنب تأرجح الجذع أثناء السحب."
            ),
            jointAnchor = JointCalloutAnchor.CHEST_SCAPULA,
            jointCalloutEn = "Upper-Chest Pull Target",
            jointCalloutAr = "السحب نحو أعلى الصدر",
            defaultSets = 3,
            defaultReps = "10-12",
            defaultRestSec = 90,
            swapAlternatives = listOf("ex_pullup", "ex_band_row", "ex_dumbbell_row")
        ),
        ExerciseDefinition(
            id = "ex_barbell_row",
            nameEn = "Bent-Over Barbell Row",
            nameAr = "التجديف بالبار الأولمبي",
            targetMuscle = MuscleGroup.BACK,
            secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS_GLUTES, MuscleGroup.ARMS),
            equipmentRequired = Equipment.BARBELL,
            animationKey = AnimationKey.BARBELL_ROW,
            formCuesEn = listOf(
                "Hinge torso ~45° with neutral spine.",
                "Pull bar toward lower ribs and squeeze shoulder blades."
            ),
            formCuesAr = listOf(
                "اثنِ الجذع بزاوية 45° مع استقامة الظهر تماماً.",
                "اسحب البار نحو أسفل الأضلاع مع شد لوحي الكتف."
            ),
            jointAnchor = JointCalloutAnchor.LUMBAR_NEUTRAL,
            jointCalloutEn = "Neutral Spine Hinge",
            jointCalloutAr = "استقامة أسفل الظهر",
            defaultSets = 4,
            defaultReps = "8-10",
            defaultRestSec = 90,
            swapAlternatives = listOf("ex_dumbbell_row", "ex_cable_row", "ex_band_row")
        ),
        ExerciseDefinition(
            id = "ex_dumbbell_row",
            nameEn = "Single-Arm Row",
            nameAr = "التجديف بذراع واحدة بالأثقال",
            targetMuscle = MuscleGroup.BACK,
            secondaryMuscles = listOf(MuscleGroup.ARMS),
            equipmentRequired = Equipment.DUMBBELLS,
            animationKey = AnimationKey.BARBELL_ROW,
            formCuesEn = listOf(
                "Pull weight in an arc back toward your hip pocket.",
                "Keep shoulders square without twisting."
            ),
            formCuesAr = listOf(
                "اسحب الثقل بقوس للخلف نحو محاذاة الحوض.",
                "حافظ على ثبات الكتفين دون التواء في الجذع."
            ),
            jointAnchor = JointCalloutAnchor.ELBOW_PATH,
            jointCalloutEn = "Pull Toward Hip Pocket",
            jointCalloutAr = "مسار السحب نحو الحوض",
            defaultSets = 3,
            defaultReps = "10-12",
            defaultRestSec = 75,
            swapAlternatives = listOf("ex_barbell_row", "ex_cable_row", "ex_band_row")
        ),
        ExerciseDefinition(
            id = "ex_cable_row",
            nameEn = "Seated Cable Row",
            nameAr = "التجديف الجالس بالكوابل",
            targetMuscle = MuscleGroup.BACK,
            secondaryMuscles = listOf(MuscleGroup.ARMS),
            equipmentRequired = Equipment.CABLES,
            animationKey = AnimationKey.BARBELL_ROW,
            formCuesEn = listOf(
                "Sit tall; avoid rounding lower back at full stretch.",
                "Lead with elbows and pause 1s at torso."
            ),
            formCuesAr = listOf(
                "اجلس باستقامة وتجنب تقوس أسفل الظهر عند التمدد.",
                "قد الحركة بالمرفقين واثبت ثانية عند الجذع."
            ),
            jointAnchor = JointCalloutAnchor.LUMBAR_NEUTRAL,
            jointCalloutEn = "Tall Spine • 1s Pause",
            jointCalloutAr = "ظهر مستقيم • ثبات ثانية",
            defaultSets = 3,
            defaultReps = "10-12",
            defaultRestSec = 75,
            swapAlternatives = listOf("ex_dumbbell_row", "ex_barbell_row", "ex_band_row")
        ),
        ExerciseDefinition(
            id = "ex_band_row",
            nameEn = "Resistance Band Row",
            nameAr = "التجديف بحزام المقاومة",
            targetMuscle = MuscleGroup.BACK,
            secondaryMuscles = listOf(MuscleGroup.ARMS),
            equipmentRequired = Equipment.BANDS,
            animationKey = AnimationKey.BARBELL_ROW,
            formCuesEn = listOf(
                "Anchor band at chest height and pull elbows tight to sides.",
                "Control return slowly to maintain tension."
            ),
            formCuesAr = listOf(
                "ثبّت الحزام بمستوى الصدر واسحب المرفقين بمحاذاة الجذع.",
                "عد ببطء للحفاظ على الشد العضلي."
            ),
            jointAnchor = JointCalloutAnchor.CHEST_SCAPULA,
            jointCalloutEn = "Squeeze Scapula",
            jointCalloutAr = "عصر لوحي الكتف",
            defaultSets = 3,
            defaultReps = "12-15",
            defaultRestSec = 60,
            swapAlternatives = listOf("ex_pullup", "ex_dumbbell_row")
        ),
        ExerciseDefinition(
            id = "ex_barbell_squat",
            nameEn = "Barbell Back Squat",
            nameAr = "القرفصاء الخلفية بالبار الأولمبي",
            targetMuscle = MuscleGroup.QUADS,
            secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS_GLUTES, MuscleGroup.CORE),
            equipmentRequired = Equipment.SQUAT_RACK,
            animationKey = AnimationKey.SQUAT,
            formCuesEn = listOf(
                "Brace belly 360° before descending.",
                "Track knees over 2nd/3rd toes; break parallel cleanly.",
                "Drive evenly through midfoot."
            ),
            formCuesAr = listOf(
                "خذ نفساً عميقاً وشد البطن 360° قبل النزول.",
                "وجّه الركبتين باتجاه مشط القدم وانزل لمستوى التوازي.",
                "ادفع بمنتصف القدمين للأعلى بتوازن."
            ),
            jointAnchor = JointCalloutAnchor.KNEE_TRACKING,
            jointCalloutEn = "Knees Track Over Toes",
            jointCalloutAr = "الركبة باتجاه مشط القدم",
            defaultSets = 4,
            defaultReps = "6-8",
            defaultRestSec = 150,
            swapAlternatives = listOf("ex_goblet_squat", "ex_bodyweight_squat", "ex_dumbbell_lunge")
        ),
        ExerciseDefinition(
            id = "ex_goblet_squat",
            nameEn = "Goblet Squat",
            nameAr = "القرفصاء الأمامية بالثقل",
            targetMuscle = MuscleGroup.QUADS,
            secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS_GLUTES, MuscleGroup.CORE),
            equipmentRequired = Equipment.DUMBBELLS,
            animationKey = AnimationKey.GOBLET_SQUAT,
            formCuesEn = listOf(
                "Hold weight tight against upper chest.",
                "Sit between your hips keeping torso upright."
            ),
            formCuesAr = listOf(
                "امسك الوزن ملاصقاً لأعلى الصدر.",
                "انزل بين الوركين مع إبقاء الجذع منتصباً."
            ),
            jointAnchor = JointCalloutAnchor.KNEE_TRACKING,
            jointCalloutEn = "Upright Torso • Deep Hip",
            jointCalloutAr = "جذع منتصب • عمق كامل",
            defaultSets = 3,
            defaultReps = "10-12",
            defaultRestSec = 90,
            swapAlternatives = listOf("ex_bodyweight_squat", "ex_barbell_squat", "ex_dumbbell_lunge")
        ),
        ExerciseDefinition(
            id = "ex_bodyweight_squat",
            nameEn = "Tempo Bodyweight Squat",
            nameAr = "القرفصاء الحرة بنزول بطيء",
            targetMuscle = MuscleGroup.QUADS,
            secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS_GLUTES),
            equipmentRequired = Equipment.BODYWEIGHT,
            animationKey = AnimationKey.SQUAT,
            formCuesEn = listOf(
                "Take 3 seconds to lower, pause 1 second at bottom.",
                "Keep heels grounded at all times."
            ),
            formCuesAr = listOf(
                "انزل خلال 3 ثوانٍ واثبت ثانية في الأسفل.",
                "أبقِ الكعبين ثابتين على الأرض دائماً."
            ),
            jointAnchor = JointCalloutAnchor.KNEE_TRACKING,
            jointCalloutEn = "3s Eccentric • Heels Flat",
            jointCalloutAr = "نزول 3 ثوانٍ • كعب ثابت",
            defaultSets = 3,
            defaultReps = "15-20",
            defaultRestSec = 60,
            swapAlternatives = listOf("ex_goblet_squat", "ex_bulgarian_lunge")
        ),
        ExerciseDefinition(
            id = "ex_dumbbell_lunge",
            nameEn = "Walking Lunge",
            nameAr = "الاندفاع للأمام بالأثقال",
            targetMuscle = MuscleGroup.QUADS,
            secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS_GLUTES),
            equipmentRequired = Equipment.DUMBBELLS,
            animationKey = AnimationKey.LUNGE,
            formCuesEn = listOf(
                "Step forward with hip-width stance for balance.",
                "Lower back knee softly toward floor; push through front heel."
            ),
            formCuesAr = listOf(
                "اخطُ للأمام بعرض الحوض للحفاظ على التوازن.",
                "أنزل الركبة الخلفية برفق وادفع بكعب القدم الأمامية."
            ),
            jointAnchor = JointCalloutAnchor.KNEE_TRACKING,
            jointCalloutEn = "90° / 90° Split Stance",
            jointCalloutAr = "زاوية 90° للركبتين",
            defaultSets = 3,
            defaultReps = "10/leg",
            defaultRestSec = 75,
            swapAlternatives = listOf("ex_bulgarian_lunge", "ex_goblet_squat")
        ),
        ExerciseDefinition(
            id = "ex_bulgarian_lunge",
            nameEn = "Split Squat (Bodyweight)",
            nameAr = "الاندفاع الثابت بوزن الجسم",
            targetMuscle = MuscleGroup.QUADS,
            secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS_GLUTES),
            equipmentRequired = Equipment.BODYWEIGHT,
            animationKey = AnimationKey.LUNGE,
            formCuesEn = listOf(
                "Keep front shin vertical as you drop straight down.",
                "Drive through front foot without bouncing."
            ),
            formCuesAr = listOf(
                "حافظ على استقامة الساق الأمامية أثناء الهبوط عمودياً.",
                "ادفع بالقدم الأمامية بدون ارتداد."
            ),
            jointAnchor = JointCalloutAnchor.KNEE_TRACKING,
            jointCalloutEn = "Vertical Front Shin",
            jointCalloutAr = "ساق أمامية عمودية",
            defaultSets = 3,
            defaultReps = "12/leg",
            defaultRestSec = 60,
            swapAlternatives = listOf("ex_dumbbell_lunge", "ex_bodyweight_squat")
        ),
        ExerciseDefinition(
            id = "ex_romanian_deadlift",
            nameEn = "Barbell Romanian Deadlift",
            nameAr = "الرفعة الرومانية بالبار الأولمبي",
            targetMuscle = MuscleGroup.HAMSTRINGS_GLUTES,
            secondaryMuscles = listOf(MuscleGroup.BACK),
            equipmentRequired = Equipment.BARBELL,
            animationKey = AnimationKey.DEADLIFT,
            formCuesEn = listOf(
                "Push hips straight back while keeping bar touching thighs.",
                "Stop descent as soon as hips stop traveling back."
            ),
            formCuesAr = listOf(
                "ادفع الحوض للخلف مع بقاء البار ملاصقاً للفخذين.",
                "توقف عن النزول بمجرد توقف الحوض عن التراجع."
            ),
            jointAnchor = JointCalloutAnchor.HIP_HINGE,
            jointCalloutEn = "Pure Hip Hinge • Flat Back",
            jointCalloutAr = "ثني الحوض • ظهر مستوٍ",
            defaultSets = 3,
            defaultReps = "8-10",
            defaultRestSec = 120,
            swapAlternatives = listOf("ex_kettlebell_swing", "ex_dumbbell_rdl")
        ),
        ExerciseDefinition(
            id = "ex_dumbbell_rdl",
            nameEn = "Romanian Hinge (Free Weights)",
            nameAr = "الرفعة الرومانية بالأثقال اليدوية",
            targetMuscle = MuscleGroup.HAMSTRINGS_GLUTES,
            secondaryMuscles = listOf(MuscleGroup.BACK),
            equipmentRequired = Equipment.DUMBBELLS,
            animationKey = AnimationKey.DEADLIFT,
            formCuesEn = listOf(
                "Keep slight knee bend locked in place.",
                "Feel stretch in hamstrings then snap hips forward."
            ),
            formCuesAr = listOf(
                "ثبّت انحناءً طفيفاً في الركبتين طوال الحركة.",
                "اشعر بشد الفخذ الخلفي ثم ادفع الحوض للأمام."
            ),
            jointAnchor = JointCalloutAnchor.HIP_HINGE,
            jointCalloutEn = "Locked Soft Knee Angle",
            jointCalloutAr = "زاوية ركبة ثابتة",
            defaultSets = 3,
            defaultReps = "10-12",
            defaultRestSec = 90,
            swapAlternatives = listOf("ex_romanian_deadlift", "ex_kettlebell_swing")
        ),
        ExerciseDefinition(
            id = "ex_kettlebell_swing",
            nameEn = "Kettlebell Swing",
            nameAr = "أرجحة الكرة الحديدية",
            targetMuscle = MuscleGroup.HAMSTRINGS_GLUTES,
            secondaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.BACK),
            equipmentRequired = Equipment.KETTLEBELLS,
            animationKey = AnimationKey.KETTLEBELL_SWING,
            formCuesEn = listOf(
                "Arms act as ropes — power comes strictly from hip snap.",
                "Keep shoulders packed and ribs down at top."
            ),
            formCuesAr = listOf(
                "الذراعان للتوجيه فقط — القوة تنبع من دفع الحوض.",
                "ثبّت الكتفين وشد البطن عند الوصول للأعلى."
            ),
            jointAnchor = JointCalloutAnchor.HIP_HINGE,
            jointCalloutEn = "Explosive Hip Snap",
            jointCalloutAr = "دفع حوض سريع وقوي",
            defaultSets = 4,
            defaultReps = "15",
            defaultRestSec = 60,
            swapAlternatives = listOf("ex_dumbbell_rdl", "ex_bodyweight_squat")
        ),
        ExerciseDefinition(
            id = "ex_overhead_press",
            nameEn = "Overhead Shoulder Press",
            nameAr = "الدفع العلوي للأكتاف",
            targetMuscle = MuscleGroup.SHOULDERS,
            secondaryMuscles = listOf(MuscleGroup.ARMS, MuscleGroup.CORE),
            equipmentRequired = Equipment.DUMBBELLS,
            animationKey = AnimationKey.OVERHEAD_PRESS,
            formCuesEn = listOf(
                "Squeeze glutes and brace ribs down — avoid arching lower back.",
                "Press directly overhead until biceps align with ears."
            ),
            formCuesAr = listOf(
                "شد الأرداف والبطن لمنع تقوس أسفل الظهر.",
                "ادفع للأعلى حتى تحاذي الذراعان الأذنين."
            ),
            jointAnchor = JointCalloutAnchor.SHOULDER_STACK,
            jointCalloutEn = "Ribs Down • Stack Overhead",
            jointCalloutAr = "شد الجذع • استقامة فوق الرأس",
            defaultSets = 3,
            defaultReps = "8-12",
            defaultRestSec = 90,
            swapAlternatives = listOf("ex_lateral_raise", "ex_pushup")
        ),
        ExerciseDefinition(
            id = "ex_lateral_raise",
            nameEn = "Lateral Shoulder Raise",
            nameAr = "الرفرفة الجانبية للأكتاف",
            targetMuscle = MuscleGroup.SHOULDERS,
            secondaryMuscles = emptyList(),
            equipmentRequired = Equipment.DUMBBELLS,
            animationKey = AnimationKey.LATERAL_RAISE,
            formCuesEn = listOf(
                "Raise slightly forward (~20° scapular plane) to shoulder height.",
                "Lead with elbows and control the descent."
            ),
            formCuesAr = listOf(
                "ارفع للأمام قليلاً بزاوية 20° حتى مستوى الكتف.",
                "وجّه الحركة بالمرفقين وتحكم في النزول."
            ),
            jointAnchor = JointCalloutAnchor.SHOULDER_STACK,
            jointCalloutEn = "20° Scapular Plane",
            jointCalloutAr = "زاوية الكتف الأمامية 20°",
            defaultSets = 3,
            defaultReps = "12-15",
            defaultRestSec = 60,
            swapAlternatives = listOf("ex_overhead_press")
        ),
        ExerciseDefinition(
            id = "ex_bicep_curl",
            nameEn = "Arm Bicep Curl",
            nameAr = "ثني الذراعين للعضلة الأمامية",
            targetMuscle = MuscleGroup.ARMS,
            secondaryMuscles = emptyList(),
            equipmentRequired = Equipment.DUMBBELLS,
            animationKey = AnimationKey.BICEP_CURL,
            formCuesEn = listOf(
                "Pin elbows at your sides without swinging shoulders.",
                "Full stretch at bottom, crisp squeeze at top."
            ),
            formCuesAr = listOf(
                "ثبّت المرفقين بجانب الجذع بدون أرجحة الكتفين.",
                "مد كامل للذراع في الأسفل وانقباض قوي في الأعلى."
            ),
            jointAnchor = JointCalloutAnchor.ELBOW_PATH,
            jointCalloutEn = "Pinned Elbow Pivot",
            jointCalloutAr = "تثبيت المرفق بجانب الجسم",
            defaultSets = 3,
            defaultReps = "10-12",
            defaultRestSec = 60,
            swapAlternatives = listOf("ex_pullup")
        ),
        ExerciseDefinition(
            id = "ex_tricep_pushdown",
            nameEn = "Cable Tricep Pushdown",
            nameAr = "مد الذراعين للأسفل بالكوابل",
            targetMuscle = MuscleGroup.ARMS,
            secondaryMuscles = emptyList(),
            equipmentRequired = Equipment.CABLES,
            animationKey = AnimationKey.TRICEP_PUSHDOWN,
            formCuesEn = listOf(
                "Lock upper arms vertically to your torso.",
                "Extend fully at bottom without wrists bending back."
            ),
            formCuesAr = listOf(
                "ثبّت العضد عمودياً ملاصقاً للجذع.",
                "افرد الساعد بالكامل للأسفل مع ثبات الرسغ."
            ),
            jointAnchor = JointCalloutAnchor.ELBOW_PATH,
            jointCalloutEn = "Locked Upper Arm",
            jointCalloutAr = "ثبات العضد عمودياً",
            defaultSets = 3,
            defaultReps = "12-15",
            defaultRestSec = 60,
            swapAlternatives = listOf("ex_dip", "ex_pushup")
        ),
        ExerciseDefinition(
            id = "ex_plank",
            nameEn = "Hollow-Brace Forearm Plank",
            nameAr = "تمرين الثبات الأفقي للجذع",
            targetMuscle = MuscleGroup.CORE,
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
            equipmentRequired = Equipment.BODYWEIGHT,
            animationKey = AnimationKey.PLANK,
            formCuesEn = listOf(
                "Posteriorly tilt pelvis and pull elbows toward toes.",
                "Breathe steadily while holding full tension."
            ),
            formCuesAr = listOf(
                "شد البطن والأرداف وحافظ على استقامة الظهر بالكامل.",
                "تنفس بهدوء وانتظام مع إبقاء الجسم مشدوداً."
            ),
            jointAnchor = JointCalloutAnchor.CORE_BRACE,
            jointCalloutEn = "Pelvic Tuck • Flat Spine",
            jointCalloutAr = "شد البطن • استقامة الظهر",
            defaultSets = 3,
            defaultReps = "45s",
            defaultRestSec = 45,
            swapAlternatives = listOf("ex_pushup")
        )
    )

    private val byId = all.associateBy { it.id }

    fun getById(id: String): ExerciseDefinition? = byId[id]

    fun findBestSwap(exerciseId: String, availableEquipment: Set<Equipment>): ExerciseDefinition? {
        val original = getById(exerciseId) ?: return null
        if (original.equipmentRequired in availableEquipment) return original

        for (altId in original.swapAlternatives) {
            val alt = getById(altId)
            if (alt != null && alt.equipmentRequired in availableEquipment) {
                return alt
            }
        }
        return all.firstOrNull {
            it.id != exerciseId &&
                it.targetMuscle == original.targetMuscle &&
                it.equipmentRequired in availableEquipment
        } ?: all.firstOrNull {
            it.targetMuscle == original.targetMuscle && it.equipmentRequired == Equipment.BODYWEIGHT
        } ?: all.firstOrNull { it.equipmentRequired in availableEquipment }
    }

    fun compactIndexForAi(availableEquipment: Set<Equipment>): String {
        val eligible = all.filter { it.equipmentRequired in availableEquipment || it.equipmentRequired == Equipment.BODYWEIGHT }
        return eligible.joinToString("\n") { ex ->
            "${ex.id} | ${ex.nameAr} (${ex.nameEn}) | ${ex.targetMuscle.id} | ${ex.equipmentRequired.id}"
        }
    }
}

object ReadyMadePlans {
    val plans: List<WorkoutPlan> = listOf(
        WorkoutPlan(
            id = "plan_ppl_gym",
            titleEn = "Classic Hypertrophy PPL",
            titleAr = "دفع / سحب / أرجل — تضخيم العضلات",
            goal = PlanGoal.HYPERTROPHY,
            split = PlanSplit.PUSH_PULL_LEGS,
            durationMinutes = 55,
            isHomeFriendly = false,
            days = listOf(
                PlanDay(
                    dayNumber = 1,
                    titleEn = "Push — Chest, Shoulders & Triceps",
                    titleAr = "يوم الدفع — الصدر والأكتاف والذراعان",
                    exercises = listOf(
                        PlanExerciseEntry("ex_barbell_bench_press", 4, "6-8", 120),
                        PlanExerciseEntry("ex_overhead_press", 3, "8-10", 90),
                        PlanExerciseEntry("ex_cable_fly", 3, "12-15", 60),
                        PlanExerciseEntry("ex_lateral_raise", 3, "12-15", 60),
                        PlanExerciseEntry("ex_tricep_pushdown", 3, "12-15", 60)
                    )
                ),
                PlanDay(
                    dayNumber = 2,
                    titleEn = "Pull — Back & Biceps",
                    titleAr = "يوم السحب — عضلات الظهر والذراعين",
                    exercises = listOf(
                        PlanExerciseEntry("ex_pullup", 4, "6-10", 105),
                        PlanExerciseEntry("ex_barbell_row", 4, "8-10", 90),
                        PlanExerciseEntry("ex_lat_pulldown", 3, "10-12", 75),
                        PlanExerciseEntry("ex_cable_row", 3, "10-12", 75),
                        PlanExerciseEntry("ex_bicep_curl", 3, "10-12", 60)
                    )
                ),
                PlanDay(
                    dayNumber = 3,
                    titleEn = "Legs & Core",
                    titleAr = "يوم الأرجل وتثبيت الجذع",
                    exercises = listOf(
                        PlanExerciseEntry("ex_barbell_squat", 4, "6-8", 150),
                        PlanExerciseEntry("ex_romanian_deadlift", 3, "8-10", 120),
                        PlanExerciseEntry("ex_dumbbell_lunge", 3, "10/leg", 75),
                        PlanExerciseEntry("ex_plank", 3, "45s", 45)
                    )
                )
            )
        ),
        WorkoutPlan(
            id = "plan_upper_lower_strength",
            titleEn = "Pure Strength (No Excess Bulk)",
            titleAr = "علوي / سفلي — قوة عضلية صافية",
            goal = PlanGoal.STRENGTH,
            split = PlanSplit.UPPER_LOWER,
            durationMinutes = 45,
            isHomeFriendly = false,
            days = listOf(
                PlanDay(
                    dayNumber = 1,
                    titleEn = "Upper Power",
                    titleAr = "القسم العلوي — قوة مركزة",
                    exercises = listOf(
                        PlanExerciseEntry("ex_barbell_bench_press", 4, "4-6", 150),
                        PlanExerciseEntry("ex_barbell_row", 4, "5-6", 120),
                        PlanExerciseEntry("ex_overhead_press", 3, "5-6", 90),
                        PlanExerciseEntry("ex_pullup", 3, "6-8", 90)
                    )
                ),
                PlanDay(
                    dayNumber = 2,
                    titleEn = "Lower Foundation",
                    titleAr = "القسم السفلي — قوة وثبات",
                    exercises = listOf(
                        PlanExerciseEntry("ex_barbell_squat", 4, "4-6", 150),
                        PlanExerciseEntry("ex_romanian_deadlift", 4, "5-6", 120),
                        PlanExerciseEntry("ex_goblet_squat", 3, "8", 90),
                        PlanExerciseEntry("ex_plank", 3, "45s", 45)
                    )
                )
            )
        ),
        WorkoutPlan(
            id = "plan_home_minimal",
            titleEn = "Home Full-Body Builder",
            titleAr = "البرنامج المنزلي الشامل",
            goal = PlanGoal.HYPERTROPHY,
            split = PlanSplit.HOME_EXPRESS,
            durationMinutes = 35,
            isHomeFriendly = true,
            days = listOf(
                PlanDay(
                    dayNumber = 1,
                    titleEn = "Home Full-Body A",
                    titleAr = "الجسم بالكامل في المنزل — أ",
                    exercises = listOf(
                        PlanExerciseEntry("ex_pushup", 4, "12-18", 60),
                        PlanExerciseEntry("ex_dumbbell_row", 3, "10-12", 75),
                        PlanExerciseEntry("ex_goblet_squat", 4, "10-12", 75),
                        PlanExerciseEntry("ex_lateral_raise", 3, "12-15", 60),
                        PlanExerciseEntry("ex_plank", 3, "45s", 45)
                    )
                ),
                PlanDay(
                    dayNumber = 2,
                    titleEn = "Home Full-Body B",
                    titleAr = "الجسم بالكامل في المنزل — ب",
                    exercises = listOf(
                        PlanExerciseEntry("ex_dumbbell_chest_press", 4, "10-12", 75),
                        PlanExerciseEntry("ex_pullup", 3, "6-10", 90),
                        PlanExerciseEntry("ex_dumbbell_rdl", 3, "10-12", 75),
                        PlanExerciseEntry("ex_dumbbell_lunge", 3, "10/leg", 60),
                        PlanExerciseEntry("ex_bicep_curl", 3, "12", 60)
                    )
                )
            )
        ),
        WorkoutPlan(
            id = "plan_conditioning_25",
            titleEn = "Conditioning, Fat Loss & Mobility",
            titleAr = "اللياقة وحرق الدهون والمرونة",
            goal = PlanGoal.CONDITIONING,
            split = PlanSplit.FULL_BODY,
            durationMinutes = 28,
            isHomeFriendly = true,
            days = listOf(
                PlanDay(
                    dayNumber = 1,
                    titleEn = "Metabolic Engine & Core",
                    titleAr = "دائرة التحمل والمرونة والجذع",
                    exercises = listOf(
                        PlanExerciseEntry("ex_kettlebell_swing", 4, "15", 45),
                        PlanExerciseEntry("ex_pushup", 3, "15", 45),
                        PlanExerciseEntry("ex_bodyweight_squat", 3, "20", 45),
                        PlanExerciseEntry("ex_band_row", 3, "15", 45),
                        PlanExerciseEntry("ex_plank", 3, "45s", 30)
                    )
                )
            )
        )
    )
}
