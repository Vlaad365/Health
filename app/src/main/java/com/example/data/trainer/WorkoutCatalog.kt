package com.example.data.trainer

import com.example.data.model.TrainerCourse
import com.example.data.model.TrainerCourseDay
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutDifficulty
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutPlan

/**
 * Massive curated catalog of 36 long programs (6–10 exercises for main complexes,
 * 5–6 for express warmups) and 6 multi-day courses (7–30 days), backed by ExerciseLibrary.
 */
object WorkoutCatalog {

    private fun e(
        id: String,
        sets: Long? = null,
        reps: String? = null,
        durationSeconds: Long? = null,
        restSeconds: Long? = null
    ): WorkoutExercise {
        val base = ExerciseLibrary.get(id)
        return base.copy(
            sets = sets ?: base.sets,
            reps = reps ?: base.reps,
            durationSeconds = durationSeconds ?: base.durationSeconds,
            restSeconds = restSeconds ?: base.restSeconds
        )
    }

    private fun plan(
        id: String,
        title: String,
        category: WorkoutCategory,
        difficulty: WorkoutDifficulty,
        durationMinutes: Long,
        estimatedCalories: Long,
        equipment: String,
        rationale: String,
        safety: String,
        exercises: List<WorkoutExercise>
    ) = WorkoutPlan(
        id = id,
        title = title,
        category = category.name,
        difficulty = difficulty.name,
        durationMinutes = durationMinutes,
        estimatedCalories = estimatedCalories,
        equipment = equipment,
        aiRationale = rationale,
        safetyNotes = safety,
        source = "PRESET",
        exercises = exercises
    )

    private val basePresets: List<WorkoutPlan> = listOf(
        // ==================== HOME (5) ====================
        plan(
            id = "preset_home_fullbody_long",
            title = "Фулбоди дома: большой комплекс",
            category = WorkoutCategory.HOME,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 35,
            estimatedCalories = 260,
            equipment = "Без инвентаря, коврик",
            rationale = "Полноценная круговая проработка всех крупных мышечных групп без оборудования: ноги, грудь, спина, ягодицы и кор.",
            safety = "Следите за нейтральной спиной и делайте глоток воды между упражнениями.",
            exercises = listOf(
                e("warm_quick_5", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("home_squat", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 30),
                e("home_pushup", sets = 3, reps = "10–12", durationSeconds = 40, restSeconds = 35),
                e("home_lunge", sets = 3, reps = "10 на ногу", durationSeconds = 50, restSeconds = 35),
                e("sculpt_glute_bridge", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 30),
                e("home_superman", sets = 3, reps = "15", durationSeconds = 40, restSeconds = 30),
                e("home_plank", sets = 3, reps = "40 сек", durationSeconds = 40, restSeconds = 30),
                e("str_cat_cow", sets = 2, reps = "8 циклов", durationSeconds = 50, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_home_strength_upper",
            title = "Верх тела и осанка дома",
            category = WorkoutCategory.HOME,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 30,
            estimatedCalories = 220,
            equipment = "Коврик",
            rationale = "Укрепление груди, плеч, рук и разгибателей спины с упором на стабильность лопаток.",
            safety = "При дискомфорте в запястьях выполняйте отжимания на кулаках или с колен.",
            exercises = listOf(
                e("warm_3d_5", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("home_pushup", sets = 4, reps = "12", durationSeconds = 45, restSeconds = 40),
                e("home_pushup_wide", sets = 3, reps = "10", durationSeconds = 40, restSeconds = 40),
                e("home_superman", sets = 4, reps = "15", durationSeconds = 45, restSeconds = 30),
                e("home_plank", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 30),
                e("home_side_plank", sets = 3, reps = "30 сек/ст.", durationSeconds = 60, restSeconds = 30),
                e("str_shoulders_chest", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_home_legs_balance",
            title = "Сильные ноги и баланс дома",
            category = WorkoutCategory.HOME,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 32,
            estimatedCalories = 270,
            equipment = "Коврик",
            rationale = "Фокус на квадрицепсы, заднюю поверхность бедра, ягодицы и стабилизаторы голеностопа.",
            safety = "Колено передней ноги держите сонаправлено носку.",
            exercises = listOf(
                e("warm_joint_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("home_squat", sets = 4, reps = "18", durationSeconds = 50, restSeconds = 35),
                e("sculpt_sumo_squat", sets = 4, reps = "15", durationSeconds = 45, restSeconds = 35),
                e("home_lunge", sets = 3, reps = "12 на ногу", durationSeconds = 55, restSeconds = 35),
                e("home_reverse_lunge_knee", sets = 3, reps = "10 на ногу", durationSeconds = 55, restSeconds = 40),
                e("sculpt_glute_bridge", sets = 4, reps = "15", durationSeconds = 45, restSeconds = 30),
                e("sculpt_donkey_kick", sets = 3, reps = "15 на ногу", durationSeconds = 50, restSeconds = 30),
                e("str_total_10", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_home_core_shield",
            title = "Крепкий кор и здоровая спина",
            category = WorkoutCategory.HOME,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 25,
            estimatedCalories = 165,
            equipment = "Коврик",
            rationale = "Глубокая стабилизация поясницы, прямой и косых мышц живота без перегрузки шеи.",
            safety = "Не задерживайте дыхание в статических планках.",
            exercises = listOf(
                e("str_cat_cow", sets = 2, reps = "10 циклов", durationSeconds = 60, restSeconds = 15),
                e("home_plank", sets = 3, reps = "40 сек", durationSeconds = 40, restSeconds = 30),
                e("home_side_plank", sets = 3, reps = "25 сек/ст.", durationSeconds = 50, restSeconds = 30),
                e("home_superman", sets = 3, reps = "12", durationSeconds = 40, restSeconds = 30),
                e("sculpt_crunch", sets = 3, reps = "15", durationSeconds = 40, restSeconds = 25),
                e("sculpt_bicycle", sets = 3, reps = "16", durationSeconds = 45, restSeconds = 30),
                e("sculpt_glute_bridge", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 25),
                e("lfk_back_gentle", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_home_beast_10",
            title = "Атлет дома: хардкор 9 упражнений",
            category = WorkoutCategory.HOME,
            difficulty = WorkoutDifficulty.ADVANCED,
            durationMinutes = 45,
            estimatedCalories = 390,
            equipment = "Коврик",
            rationale = "Максимально плотный домашний комплекс высокой интенсивности на силу и выносливость всего тела.",
            safety = "Снижайте темп, если техника начинает ломаться.",
            exercises = listOf(
                e("warm_standing_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("home_squat", sets = 4, reps = "20", durationSeconds = 50, restSeconds = 30),
                e("home_pushup", sets = 4, reps = "15", durationSeconds = 45, restSeconds = 30),
                e("home_reverse_lunge_knee", sets = 4, reps = "12 на ногу", durationSeconds = 60, restSeconds = 35),
                e("home_pushup_wide", sets = 3, reps = "12", durationSeconds = 40, restSeconds = 30),
                e("sculpt_sumo_squat", sets = 4, reps = "18", durationSeconds = 50, restSeconds = 30),
                e("sculpt_bicycle", sets = 4, reps = "24", durationSeconds = 50, restSeconds = 25),
                e("home_side_plank", sets = 3, reps = "40 сек/ст.", durationSeconds = 80, restSeconds = 30),
                e("home_superman", sets = 3, reps = "18", durationSeconds = 45, restSeconds = 25)
            )
        ),

        // ==================== GYM (5) ====================
        plan(
            id = "preset_gym_fullbody_base",
            title = "Зал: базовое фулбоди",
            category = WorkoutCategory.GYM,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 55,
            estimatedCalories = 410,
            equipment = "Штанга, гантели, скамья, блок",
            rationale = "Классическая многосуставная тренировка на всё тело для роста силы и мышечного тонуса.",
            safety = "Выполните 1–2 разминочных подхода с лёгким весом перед рабочими.",
            exercises = listOf(
                e("warm_joint_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 20),
                e("gym_squat", sets = 4, reps = "8–10", durationSeconds = 55, restSeconds = 75),
                e("gym_bench", sets = 4, reps = "8–10", durationSeconds = 50, restSeconds = 65),
                e("gym_row", sets = 4, reps = "8–10", durationSeconds = 50, restSeconds = 65),
                e("gym_rdl", sets = 3, reps = "10–12", durationSeconds = 50, restSeconds = 60),
                e("gym_ohp", sets = 3, reps = "10–12", durationSeconds = 45, restSeconds = 55),
                e("gym_lat_pull", sets = 3, reps = "12", durationSeconds = 45, restSeconds = 50),
                e("home_plank", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 30)
            )
        ),
        plan(
            id = "preset_gym_upper_push_pull",
            title = "Зал: верх тела (жимы и тяги)",
            category = WorkoutCategory.GYM,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 50,
            estimatedCalories = 350,
            equipment = "Штанга, гантели, верхний блок",
            rationale = "Сбалансированный день верха тела: грудные, широчайшие, плечи и руки без перекосов.",
            safety = "Удерживайте лопатки сведёнными на жимах и контролируйте поясницу на тягах.",
            exercises = listOf(
                e("warm_3d_5", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("gym_bench", sets = 4, reps = "8–10", durationSeconds = 50, restSeconds = 70),
                e("gym_row", sets = 4, reps = "8–10", durationSeconds = 50, restSeconds = 70),
                e("gym_ohp", sets = 3, reps = "10–12", durationSeconds = 45, restSeconds = 60),
                e("gym_lat_pull", sets = 3, reps = "10–12", durationSeconds = 45, restSeconds = 55),
                e("home_pushup_wide", sets = 3, reps = "12", durationSeconds = 40, restSeconds = 40),
                e("gym_bicep_curl", sets = 3, reps = "12", durationSeconds = 40, restSeconds = 40),
                e("str_shoulders_chest", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_gym_lower_glutes",
            title = "Зал: ноги и ягодицы",
            category = WorkoutCategory.GYM,
            difficulty = WorkoutDifficulty.ADVANCED,
            durationMinutes = 55,
            estimatedCalories = 450,
            equipment = "Штанга, гантели, коврик",
            rationale = "Глубокая силовая работа на нижнюю часть тела: квадрицепс, бицепс бедра и все пучки ягодиц.",
            safety = "Используйте тяжелоатлетический контроль корпуса на приседаниях и румынской тяге.",
            exercises = listOf(
                e("warm_joint_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 20),
                e("gym_squat", sets = 4, reps = "8–10", durationSeconds = 55, restSeconds = 80),
                e("gym_rdl", sets = 4, reps = "10–12", durationSeconds = 50, restSeconds = 70),
                e("gym_goblet_lunge", sets = 3, reps = "10 на ногу", durationSeconds = 55, restSeconds = 65),
                e("sculpt_sumo_squat", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 50),
                e("sculpt_glute_bridge", sets = 4, reps = "15", durationSeconds = 45, restSeconds = 45),
                e("home_side_plank", sets = 3, reps = "35 сек/ст.", durationSeconds = 70, restSeconds = 30),
                e("str_hips_back", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_gym_beginner_start",
            title = "Первые шаги в зале",
            category = WorkoutCategory.GYM,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 40,
            estimatedCalories = 280,
            equipment = "Лёгкие гантели, блок, коврик",
            rationale = "Безопасное знакомство с базовыми паттернами: присед, жим, тяга, кор.",
            safety = "Выбирайте вес, с которым последние 2 повтора даются уверенно, но без рывков.",
            exercises = listOf(
                e("warm_morning_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("home_squat", sets = 3, reps = "12", durationSeconds = 45, restSeconds = 45),
                e("gym_lat_pull", sets = 3, reps = "12", durationSeconds = 45, restSeconds = 50),
                e("gym_bench", sets = 3, reps = "10–12", durationSeconds = 45, restSeconds = 55),
                e("gym_rdl", sets = 3, reps = "10–12", durationSeconds = 45, restSeconds = 50),
                e("gym_bicep_curl", sets = 3, reps = "12", durationSeconds = 40, restSeconds = 40),
                e("home_plank", sets = 3, reps = "35 сек", durationSeconds = 35, restSeconds = 30)
            )
        ),
        plan(
            id = "preset_gym_power_hypertrophy",
            title = "Зал: сила и рельеф (8 блоков)",
            category = WorkoutCategory.GYM,
            difficulty = WorkoutDifficulty.ADVANCED,
            durationMinutes = 60,
            estimatedCalories = 480,
            equipment = "Штанга, гантели, скамья, блок",
            rationale = "Продолжительная сессия с высоким тренировочным объёмом на всё тело.",
            safety = "Не сокращайте отдых между базовыми подходами менее 60 секунд.",
            exercises = listOf(
                e("warm_joint_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 20),
                e("gym_squat", sets = 4, reps = "8", durationSeconds = 55, restSeconds = 80),
                e("gym_bench", sets = 4, reps = "8", durationSeconds = 50, restSeconds = 75),
                e("gym_row", sets = 4, reps = "10", durationSeconds = 50, restSeconds = 70),
                e("gym_goblet_lunge", sets = 3, reps = "10 на ногу", durationSeconds = 55, restSeconds = 60),
                e("gym_ohp", sets = 4, reps = "10", durationSeconds = 45, restSeconds = 60),
                e("gym_bicep_curl", sets = 3, reps = "12", durationSeconds = 40, restSeconds = 45),
                e("sculpt_bicycle", sets = 3, reps = "20", durationSeconds = 45, restSeconds = 30)
            )
        ),

        // ==================== CARDIO (5) ====================
        plan(
            id = "preset_cardio_no_jump_long",
            title = "Жиросжигание без прыжков",
            category = WorkoutCategory.CARDIO,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 28,
            estimatedCalories = 280,
            equipment = "Без инвентаря",
            rationale = "Бережная для суставов и тихая для соседей кардио-сессия с активным расходом калорий.",
            safety = "Контролируйте дыхание: вы должны быть способны произнести короткую фразу.",
            exercises = listOf(
                e("warm_quick_5", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("cardio_no_jump", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 20),
                e("cardio_shadow_steps", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 20),
                e("home_squat", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 20),
                e("cardio_heart", sets = 3, reps = "60 сек", durationSeconds = 60, restSeconds = 20),
                e("home_reverse_lunge_knee", sets = 2, reps = "10 на ногу", durationSeconds = 50, restSeconds = 20),
                e("cardio_cooldown_march", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_cardio_hiit_burn",
            title = "ВИИТ-ускорение на выносливость",
            category = WorkoutCategory.CARDIO,
            difficulty = WorkoutDifficulty.ADVANCED,
            durationMinutes = 30,
            estimatedCalories = 360,
            equipment = "Без инвентаря",
            rationale = "Чередование пиковых интервалов и активного отдыха для развития МПК и ускорения метаболизма.",
            safety = "Обязательно сбавьте пульс в финальной заминке.",
            exercises = listOf(
                e("warm_standing_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("cardio_hiit_stand", sets = 4, reps = "40 сек", durationSeconds = 40, restSeconds = 20),
                e("cardio_tabata", sets = 6, reps = "20 сек", durationSeconds = 20, restSeconds = 10),
                e("cardio_shadow_steps", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 15),
                e("sculpt_sumo_squat", sets = 3, reps = "16", durationSeconds = 45, restSeconds = 20),
                e("home_plank", sets = 3, reps = "40 сек", durationSeconds = 40, restSeconds = 20),
                e("cardio_no_jump", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 20),
                e("cardio_cooldown_march", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_cardio_heart_health",
            title = "Кардио для сердца и сосудов",
            category = WorkoutCategory.CARDIO,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 25,
            estimatedCalories = 210,
            equipment = "Без инвентаря",
            rationale = "Умеренная аэробная зона для мягкого укрепления сердечно-сосудистой системы.",
            safety = "Избегайте резких наклонов головы вниз при повышенном давлении.",
            exercises = listOf(
                e("warm_morning_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("cardio_heart", sets = 4, reps = "60 сек", durationSeconds = 60, restSeconds = 25),
                e("cardio_shadow_steps", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 20),
                e("cardio_no_jump", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 25),
                e("home_squat", sets = 2, reps = "12", durationSeconds = 40, restSeconds = 25),
                e("cardio_cooldown_march", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_cardio_tabata_pro",
            title = "Табата-марафон 20/10",
            category = WorkoutCategory.CARDIO,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 24,
            estimatedCalories = 290,
            equipment = "Без инвентаря",
            rationale = "Компактный взрывной протокол 20 сек работы / 10 сек отдыха на все группы мышц.",
            safety = "Дышите ритмично, не запирайте дыхание на повторах.",
            exercises = listOf(
                e("warm_3d_5", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("cardio_tabata", sets = 6, reps = "20 сек", durationSeconds = 20, restSeconds = 10),
                e("home_squat", sets = 4, reps = "20 сек", durationSeconds = 20, restSeconds = 10),
                e("home_pushup", sets = 4, reps = "20 сек", durationSeconds = 20, restSeconds = 10),
                e("cardio_shadow_steps", sets = 4, reps = "20 сек", durationSeconds = 20, restSeconds = 10),
                e("sculpt_bicycle", sets = 4, reps = "20 сек", durationSeconds = 20, restSeconds = 10),
                e("cardio_cooldown_march", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_cardio_boxing_tone",
            title = "Фит-бокс и тонус стоя",
            category = WorkoutCategory.CARDIO,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 26,
            estimatedCalories = 275,
            equipment = "Без инвентаря",
            rationale = "Энергичное стоячее кардио со сменой шага, разворотами корпуса и работой рук.",
            safety = "Не выпрямляйте локти до резкого щелчка при ударах в воздух.",
            exercises = listOf(
                e("warm_standing_10", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("cardio_shadow_steps", sets = 4, reps = "45 сек", durationSeconds = 45, restSeconds = 15),
                e("cardio_hiit_stand", sets = 3, reps = "40 сек", durationSeconds = 40, restSeconds = 20),
                e("home_reverse_lunge_knee", sets = 3, reps = "10 на ногу", durationSeconds = 50, restSeconds = 25),
                e("cardio_no_jump", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 20),
                e("home_side_plank", sets = 2, reps = "30 сек/ст.", durationSeconds = 60, restSeconds = 20),
                e("cardio_cooldown_march", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15)
            )
        ),

        // ==================== STRETCH (4) ====================
        plan(
            id = "preset_stretch_full_mobility",
            title = "Глубокая растяжка всего тела",
            category = WorkoutCategory.STRETCH,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 25,
            estimatedCalories = 85,
            equipment = "Коврик",
            rationale = "Снимает мышечные зажимы после тренировок и сидячей работы, улучшая общую амплитуду движений.",
            safety = "Тянитесь до приятного натяжения 6/10, без боли и резких пружин.",
            exercises = listOf(
                e("str_cat_cow", sets = 2, reps = "10 циклов", durationSeconds = 60, restSeconds = 15),
                e("str_shoulders_chest", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 15),
                e("str_total_10", sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 15),
                e("str_hips_back", sets = 1, reps = "3.5 мин", durationSeconds = 210, restSeconds = 20),
                e("str_straddle", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("yoga_evening_1", sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_stretch_splits_long",
            title = "Путь к продольному шпагату",
            category = WorkoutCategory.STRETCH,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 28,
            estimatedCalories = 95,
            equipment = "Коврик, подушки или блоки",
            rationale = "Системная подготовка сгибателей бедра, задней поверхности и тазобедренных суставов.",
            safety = "Обязательно разогрейтесь в начале и не форсируйте посадку в шпагат.",
            exercises = listOf(
                e("warm_joint_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("str_cat_cow", sets = 2, reps = "8 циклов", durationSeconds = 50, restSeconds = 15),
                e("str_splits_prep", sets = 3, reps = "90 сек", durationSeconds = 90, restSeconds = 20),
                e("str_straddle", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 20),
                e("str_hips_back", sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 20),
                e("str_total_10", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_stretch_office_posture",
            title = "Гибкость спины и осанка",
            category = WorkoutCategory.STRETCH,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 20,
            estimatedCalories = 65,
            equipment = "Коврик",
            rationale = "Компенсирует часы за ноутбуком: раскрывает грудной отдел, плечи и снимает тяжесть в шее.",
            safety = "Опускайте плечи вниз от ушей в каждом вытяжении.",
            exercises = listOf(
                e("warm_3d_5", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("str_shoulders_chest", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 15),
                e("lfk_neck", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15),
                e("str_cat_cow", sets = 3, reps = "10 циклов", durationSeconds = 60, restSeconds = 15),
                e("lfk_back_gentle", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15),
                e("str_total_10", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_stretch_middle_split",
            title = "Раскрытие таза и поперечный шпагат",
            category = WorkoutCategory.STRETCH,
            difficulty = WorkoutDifficulty.ADVANCED,
            durationMinutes = 26,
            estimatedCalories = 90,
            equipment = "Коврик, стена",
            rationale = "Увеличение мобильности приводящих мышц бедра и снятие скованности тазового кольца.",
            safety = "Берегите внутренние связки коленей — подложите мягкий валик.",
            exercises = listOf(
                e("warm_standing_10", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("sculpt_sumo_squat", sets = 2, reps = "12", durationSeconds = 45, restSeconds = 20),
                e("str_straddle", sets = 3, reps = "75 сек", durationSeconds = 75, restSeconds = 20),
                e("str_hips_back", sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 20),
                e("str_splits_prep", sets = 2, reps = "90 сек", durationSeconds = 90, restSeconds = 20),
                e("yoga_evening_2", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),

        // ==================== LFK (5) ====================
        plan(
            id = "preset_lfk_lumbar_full",
            title = "ЛФК: здоровая поясница",
            category = WorkoutCategory.LFK,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 22,
            estimatedCalories = 60,
            equipment = "Коврик",
            rationale = "Мягкая декомпрессия и укрепление глубоких стабилизаторов пояснично-крестцового отдела.",
            safety = "Немедленно остановитесь при острой, простреливающей или иррадиирующей боли.",
            exercises = listOf(
                e("str_cat_cow", sets = 2, reps = "8 циклов", durationSeconds = 50, restSeconds = 15),
                e("lfk_lumbar", sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 20),
                e("lfk_back_gentle", sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 20),
                e("lfk_demchenko", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15),
                e("lfk_sacral", sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 20),
                e("sculpt_glute_bridge", sets = 2, reps = "12", durationSeconds = 40, restSeconds = 25)
            )
        ),
        plan(
            id = "preset_lfk_neck_shoulders",
            title = "ЛФК: шея, плечи и головные боли",
            category = WorkoutCategory.LFK,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 18,
            estimatedCalories = 45,
            equipment = "Стул или коврик",
            rationale = "Аккуратное снятие гипертонуса трапеций и улучшение кровотока шейного отдела.",
            safety = "Никаких круговых запрокидываний головы назад.",
            exercises = listOf(
                e("warm_3d_5", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("lfk_neck", sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 15),
                e("str_shoulders_chest", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 15),
                e("str_cat_cow", sets = 2, reps = "8 циклов", durationSeconds = 50, restSeconds = 15),
                e("lfk_back_gentle", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15),
                e("yoga_evening_1", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_lfk_knees_rehab",
            title = "ЛФК: укрепление и питание коленей",
            category = WorkoutCategory.LFK,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 20,
            estimatedCalories = 55,
            equipment = "Коврик, полотенце",
            rationale = "Безосевые упражнения для улучшения подвижности и поддержки коленного сустава.",
            safety = "Избегайте глубоких приседаний и прыжков во время восстановления.",
            exercises = listOf(
                e("warm_joint_10", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("lfk_knees_1", sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 20),
                e("lfk_knees_gentle", sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 20),
                e("sculpt_glute_bridge", sets = 2, reps = "12", durationSeconds = 40, restSeconds = 25),
                e("sculpt_donkey_kick", sets = 2, reps = "12 на ногу", durationSeconds = 45, restSeconds = 25),
                e("str_total_10", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_lfk_spine_reset",
            title = "Полная перезагрузка позвоночника",
            category = WorkoutCategory.LFK,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 26,
            estimatedCalories = 70,
            equipment = "Коврик",
            rationale = "Последовательная работа со всеми отделами: от шеи и грудной клетки до крестца.",
            safety = "Выполняйте движения плавно и вставайте через бок.",
            exercises = listOf(
                e("lfk_neck", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15),
                e("str_shoulders_chest", sets = 2, reps = "40 сек", durationSeconds = 40, restSeconds = 15),
                e("str_cat_cow", sets = 3, reps = "10 циклов", durationSeconds = 60, restSeconds = 15),
                e("lfk_lumbar", sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 20),
                e("lfk_sacral", sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 20),
                e("home_superman", sets = 2, reps = "10", durationSeconds = 35, restSeconds = 25),
                e("yoga_bed_relax", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_lfk_evening_relief",
            title = "Антистресс и лёгкость в спине",
            category = WorkoutCategory.LFK,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 18,
            estimatedCalories = 48,
            equipment = "Коврик",
            rationale = "Вечерняя терапевтическая разгрузка после долгого дня на ногах или за рулём.",
            safety = "Дышите спокойно животом, не спешите.",
            exercises = listOf(
                e("lfk_back_gentle", sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 15),
                e("lfk_demchenko", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15),
                e("str_hips_back", sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 20),
                e("lfk_neck", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15),
                e("yoga_sleep", sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 15)
            )
        ),

        // ==================== YOGA & PILATES (4) ====================
        plan(
            id = "preset_yoga_deep_sleep",
            title = "Вечерняя йога для крепкого сна",
            category = WorkoutCategory.YOGA_PILATES,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 22,
            estimatedCalories = 60,
            equipment = "Коврик или кровать",
            rationale = "Плавные восстановительные асаны и удлинённый выдох для быстрого засыпания.",
            safety = "Выполняйте за 30–60 минут до сна при приглушённом свете.",
            exercises = listOf(
                e("yoga_evening_1", sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 15),
                e("yoga_evening_2", sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 15),
                e("str_cat_cow", sets = 2, reps = "8 циклов", durationSeconds = 50, restSeconds = 15),
                e("str_hips_back", sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 15),
                e("yoga_sleep", sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 15),
                e("yoga_bed_relax", sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 10)
            )
        ),
        plan(
            id = "preset_pilates_anti_puff",
            title = "Пилатес от отёков и для осанки",
            category = WorkoutCategory.YOGA_PILATES,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 25,
            estimatedCalories = 120,
            equipment = "Коврик",
            rationale = "Активация лимфотока, мягкое укрепление кора и выравнивание линии спины.",
            safety = "Следите, чтобы шея оставалась длинной и свободной.",
            exercises = listOf(
                e("warm_3d_5", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("pilates_morning", sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 15),
                e("sculpt_pilates_abs", sets = 2, reps = "2 мин", durationSeconds = 120, restSeconds = 20),
                e("sculpt_glute_bridge", sets = 3, reps = "12", durationSeconds = 40, restSeconds = 25),
                e("home_side_plank", sets = 2, reps = "25 сек/ст.", durationSeconds = 50, restSeconds = 25),
                e("str_total_10", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_pilates_power_core",
            title = "Силовой пилатес на всё тело",
            category = WorkoutCategory.YOGA_PILATES,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 32,
            estimatedCalories = 195,
            equipment = "Коврик",
            rationale = "Интенсивная работа над глубокими мышцами без ударной нагрузки и резких скачков пульса.",
            safety = "На каждом выдохе мягко собирайте центр тела и рёбра.",
            exercises = listOf(
                e("str_cat_cow", sets = 2, reps = "10 циклов", durationSeconds = 60, restSeconds = 15),
                e("pilates_strength", sets = 1, reps = "3.5 мин", durationSeconds = 210, restSeconds = 20),
                e("sculpt_pilates_abs", sets = 2, reps = "2 мин", durationSeconds = 120, restSeconds = 20),
                e("sculpt_glute_bridge", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 25),
                e("home_plank", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 25),
                e("home_side_plank", sets = 3, reps = "30 сек/ст.", durationSeconds = 60, restSeconds = 25),
                e("home_superman", sets = 3, reps = "12", durationSeconds = 40, restSeconds = 25),
                e("yoga_evening_1", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_yoga_morning_flow",
            title = "Йога-поток для энергии и гибкости",
            category = WorkoutCategory.YOGA_PILATES,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 26,
            estimatedCalories = 110,
            equipment = "Коврик",
            rationale = "Сочетание плавного разогрева, балансов и раскрытия грудного отдела с фокусом на дыхании.",
            safety = "Не задерживайте дыхание в сложных позах.",
            exercises = listOf(
                e("warm_morning_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("str_cat_cow", sets = 3, reps = "10 циклов", durationSeconds = 60, restSeconds = 15),
                e("str_splits_prep", sets = 2, reps = "75 сек", durationSeconds = 75, restSeconds = 20),
                e("str_shoulders_chest", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 15),
                e("pilates_morning", sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 15),
                e("yoga_evening_2", sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 15)
            )
        ),

        // ==================== WARMUP (4) ====================
        plan(
            id = "preset_warmup_morning_boost",
            title = "Бодрая утренняя зарядка",
            category = WorkoutCategory.WARMUP,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 12,
            estimatedCalories = 75,
            equipment = "Без инвентаря",
            rationale = "Мягкое пробуждение всех суставов и запуск бодрости сразу после подъёма.",
            safety = "Избегайте резких махов в первые 2 минуты после сна.",
            exercises = listOf(
                e("warm_quick_5", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 10),
                e("warm_morning_10", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 10),
                e("warm_joint_10", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 10),
                e("warm_3d_5", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 10),
                e("str_shoulders_chest", sets = 1, reps = "45 сек", durationSeconds = 45, restSeconds = 10)
            )
        ),
        plan(
            id = "preset_warmup_office_break",
            title = "Офисная 5-минутка стоя",
            category = WorkoutCategory.WARMUP,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 10,
            estimatedCalories = 55,
            equipment = "Без коврика",
            rationale = "Перезагрузка для шеи, глаз, спины и кровообращения между рабочими созвонами.",
            safety = "Можно выполнять прямо у рабочего стола.",
            exercises = listOf(
                e("warm_standing_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 10),
                e("warm_3d_5", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 10),
                e("lfk_neck", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 10),
                e("str_shoulders_chest", sets = 1, reps = "45 сек", durationSeconds = 45, restSeconds = 10),
                e("cardio_cooldown_march", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 10)
            )
        ),
        plan(
            id = "preset_warmup_pre_workout",
            title = "Суставная разминка перед силовой",
            category = WorkoutCategory.WARMUP,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 12,
            estimatedCalories = 80,
            equipment = "Без инвентаря",
            rationale = "Подготовка связок, таза, плечевого пояса и пульса перед тяжёлой тренировкой.",
            safety = "Работайте в умеренном темпе без утомления.",
            exercises = listOf(
                e("warm_joint_10", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 10),
                e("warm_standing_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 10),
                e("str_cat_cow", sets = 2, reps = "8 циклов", durationSeconds = 50, restSeconds = 10),
                e("home_squat", sets = 2, reps = "12", durationSeconds = 40, restSeconds = 20),
                e("sculpt_glute_bridge", sets = 2, reps = "12", durationSeconds = 40, restSeconds = 15),
                e("cardio_no_jump", sets = 1, reps = "45 сек", durationSeconds = 45, restSeconds = 10)
            )
        ),
        plan(
            id = "preset_warmup_3d_energy",
            title = "3D-зарядка для всего тела",
            category = WorkoutCategory.WARMUP,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 15,
            estimatedCalories = 100,
            equipment = "Без инвентаря",
            rationale = "Трёхплоскостная мобилизация суставов и тонус с акцентом на свободное дыхание.",
            safety = "Постепенно увеличивайте амплитуду от первого круга ко второму.",
            exercises = listOf(
                e("warm_3d_5", sets = 2, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("warm_morning_10", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15),
                e("home_reverse_lunge_knee", sets = 2, reps = "8 на ногу", durationSeconds = 45, restSeconds = 20),
                e("cardio_shadow_steps", sets = 2, reps = "40 сек", durationSeconds = 40, restSeconds = 15),
                e("str_shoulders_chest", sets = 1, reps = "45 сек", durationSeconds = 45, restSeconds = 10)
            )
        ),

        // ==================== SCULPT (4) ====================
        plan(
            id = "preset_sculpt_glutes_fire",
            title = "Ягодицы и бёдра: глубокий тонус",
            category = WorkoutCategory.SCULPT,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 30,
            estimatedCalories = 250,
            equipment = "Коврик (по желанию резинка)",
            rationale = "Прицельная работа на большую и среднюю ягодичные мышцы с безопасным объёмом для поясницы.",
            safety = "Старайтесь чувствовать работу пятками и ягодицами, не прогибая спину.",
            exercises = listOf(
                e("warm_joint_10", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("sculpt_glute_bridge", sets = 4, reps = "18", durationSeconds = 50, restSeconds = 30),
                e("sculpt_sumo_squat", sets = 4, reps = "15", durationSeconds = 45, restSeconds = 30),
                e("home_lunge", sets = 3, reps = "12 на ногу", durationSeconds = 55, restSeconds = 35),
                e("sculpt_donkey_kick", sets = 4, reps = "15 на ногу", durationSeconds = 50, restSeconds = 30),
                e("home_reverse_lunge_knee", sets = 3, reps = "10 на ногу", durationSeconds = 50, restSeconds = 35),
                e("home_squat", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 30),
                e("str_hips_back", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_sculpt_abs_waist",
            title = "Плоский живот и сильный кор",
            category = WorkoutCategory.SCULPT,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 24,
            estimatedCalories = 175,
            equipment = "Коврик",
            rationale = "Комплекс из динамических скручиваний, пилатес-блока и статических планок на все слои пресса.",
            safety = "Держите поясницу прижатой к полу в упражнениях лёжа на спине.",
            exercises = listOf(
                e("str_cat_cow", sets = 1, reps = "8 циклов", durationSeconds = 45, restSeconds = 15),
                e("sculpt_crunch", sets = 3, reps = "20", durationSeconds = 45, restSeconds = 25),
                e("sculpt_bicycle", sets = 3, reps = "20", durationSeconds = 45, restSeconds = 25),
                e("sculpt_pilates_abs", sets = 2, reps = "2 мин", durationSeconds = 120, restSeconds = 20),
                e("home_plank", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 30),
                e("home_side_plank", sets = 3, reps = "30 сек/ст.", durationSeconds = 60, restSeconds = 25),
                e("home_superman", sets = 2, reps = "15", durationSeconds = 40, restSeconds = 20)
            )
        ),
        plan(
            id = "preset_sculpt_total_tone",
            title = "Рельеф всего тела без веса",
            category = WorkoutCategory.SCULPT,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 34,
            estimatedCalories = 285,
            equipment = "Коврик",
            rationale = "Сочетание тонусных силовых движений для ягодиц, пресса, рук и спины.",
            safety = "Следите за качеством каждого повторения — медленнее значит эффективнее.",
            exercises = listOf(
                e("warm_3d_5", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("sculpt_sumo_squat", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 30),
                e("home_pushup", sets = 3, reps = "10–12", durationSeconds = 40, restSeconds = 35),
                e("sculpt_glute_bridge", sets = 4, reps = "16", durationSeconds = 45, restSeconds = 30),
                e("sculpt_donkey_kick", sets = 3, reps = "15 на ногу", durationSeconds = 50, restSeconds = 30),
                e("sculpt_crunch", sets = 3, reps = "18", durationSeconds = 40, restSeconds = 25),
                e("sculpt_bicycle", sets = 3, reps = "20", durationSeconds = 45, restSeconds = 25),
                e("home_side_plank", sets = 3, reps = "30 сек/ст.", durationSeconds = 60, restSeconds = 25),
                e("str_total_10", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_sculpt_arms_back",
            title = "Подтянутые руки, плечи и осанка",
            category = WorkoutCategory.SCULPT,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 22,
            estimatedCalories = 150,
            equipment = "Лёгкие гантели или бутылки воды",
            rationale = "Точечный комплекс для красивой линии плеч, рук и раскрытой спины.",
            safety = "Не поднимайте плечи к ушам при жимах и подъёмах рук.",
            exercises = listOf(
                e("warm_quick_5", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("home_pushup", sets = 3, reps = "10", durationSeconds = 40, restSeconds = 35),
                e("gym_ohp", sets = 3, reps = "12", durationSeconds = 45, restSeconds = 40),
                e("gym_bicep_curl", sets = 3, reps = "12", durationSeconds = 40, restSeconds = 35),
                e("home_superman", sets = 3, reps = "15", durationSeconds = 40, restSeconds = 30),
                e("home_plank", sets = 3, reps = "40 сек", durationSeconds = 40, restSeconds = 30),
                e("str_shoulders_chest", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 15)
            )
        )
    )

    val presets: List<WorkoutPlan> by lazy { basePresets + WorkoutCatalogExtra.presets }

    private fun cycleDays(
        totalDays: Int,
        planCycle: List<String>,
        titlesByDay: (Int, String) -> String
    ): List<TrainerCourseDay> {
        val byId = presets.associateBy { it.id }
        return (1..totalDays).map { day ->
            val pid = planCycle[(day - 1) % planCycle.size]
            val pTitle = byId[pid]?.title ?: "Тренировка дня"
            TrainerCourseDay(
                dayNumber = day,
                title = titlesByDay(day, pTitle),
                planId = pid,
                focusLabel = byId[pid]?.resolvedCategory()?.labelRu ?: "Комплекс"
            )
        }
    }

    private val baseCourses: List<TrainerCourse> by lazy { listOf(
        TrainerCourse(
            id = "course_morning_7",
            title = "7 дней утренней энергии",
            subtitle = "Короткий перезагрузочный челлендж",
            category = WorkoutCategory.WARMUP,
            difficulty = WorkoutDifficulty.BEGINNER,
            totalDays = 7,
            description = "Мягкий запуск привычки двигаться каждое утро по 10–15 минут без инвентаря.",
            days = cycleDays(
                7,
                listOf(
                    "preset_warmup_morning_boost",
                    "preset_warmup_3d_energy",
                    "preset_warmup_office_break",
                    "preset_pilates_anti_puff",
                    "preset_warmup_morning_boost",
                    "preset_stretch_office_posture",
                    "preset_yoga_morning_flow"
                )
            ) { day, title -> "День $day: $title" }
        ),
        TrainerCourse(
            id = "course_spine_14",
            title = "Здоровая спина за 14 дней",
            subtitle = "ЛФК, мобильность и укрепление кора",
            category = WorkoutCategory.LFK,
            difficulty = WorkoutDifficulty.BEGINNER,
            totalDays = 14,
            description = "Бережная программа для разгрузки поясницы, шеи и формирования сильной осанки.",
            days = cycleDays(
                14,
                listOf(
                    "preset_lfk_lumbar_full",
                    "preset_lfk_neck_shoulders",
                    "preset_home_core_shield",
                    "preset_lfk_spine_reset",
                    "preset_stretch_office_posture",
                    "preset_lfk_evening_relief",
                    "preset_yoga_deep_sleep"
                )
            ) { day, title -> "День $day: $title" }
        ),
        TrainerCourse(
            id = "course_splits_14",
            title = "Гибкость и шпагат (14 дней)",
            subtitle = "Раскрытие таза и глубокая растяжка",
            category = WorkoutCategory.STRETCH,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            totalDays = 14,
            description = "Двухнедельная прогрессия на продольный и поперечный шпагат с обязательным разогревом.",
            days = cycleDays(
                14,
                listOf(
                    "preset_stretch_full_mobility",
                    "preset_stretch_splits_long",
                    "preset_warmup_3d_energy",
                    "preset_stretch_middle_split",
                    "preset_yoga_morning_flow",
                    "preset_stretch_splits_long",
                    "preset_yoga_deep_sleep"
                )
            ) { day, title -> "День $day: $title" }
        ),
        TrainerCourse(
            id = "course_home_tone_21",
            title = "Рельеф и тонус за 21 день",
            subtitle = "Домашний фитнес + ягодицы и пресс",
            category = WorkoutCategory.SCULPT,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            totalDays = 21,
            description = "Сбалансированное чередование силовых комплексов дома, скульпта и восстановительной растяжки.",
            days = cycleDays(
                21,
                listOf(
                    "preset_home_fullbody_long",
                    "preset_sculpt_glutes_fire",
                    "preset_cardio_no_jump_long",
                    "preset_home_strength_upper",
                    "preset_sculpt_abs_waist",
                    "preset_sculpt_total_tone",
                    "preset_stretch_full_mobility"
                )
            ) { day, title -> "День $day: $title" }
        ),
        TrainerCourse(
            id = "course_fatburn_21",
            title = "Жиросжигание 21 день",
            subtitle = "ВИИТ, табата и кардио-тонус",
            category = WorkoutCategory.CARDIO,
            difficulty = WorkoutDifficulty.ADVANCED,
            totalDays = 21,
            description = "Высокоинтенсивный цикл для выносливости, активного расхода калорий и ускорения метаболизма.",
            days = cycleDays(
                21,
                listOf(
                    "preset_cardio_no_jump_long",
                    "preset_cardio_tabata_pro",
                    "preset_home_legs_balance",
                    "preset_cardio_boxing_tone",
                    "preset_cardio_hiit_burn",
                    "preset_cardio_heart_health",
                    "preset_yoga_deep_sleep"
                )
            ) { day, title -> "День $day: $title" }
        ),
        TrainerCourse(
            id = "course_gym_transform_30",
            title = "30 дней трансформации в зале",
            subtitle = "Сила, объём и восстановление",
            category = WorkoutCategory.GYM,
            difficulty = WorkoutDifficulty.ADVANCED,
            totalDays = 30,
            description = "Полноценный тренировочный месяц: базовые жимы, тяги, ноги, кардио и мобильность.",
            days = cycleDays(
                30,
                listOf(
                    "preset_gym_fullbody_base",
                    "preset_warmup_pre_workout",
                    "preset_gym_upper_push_pull",
                    "preset_cardio_heart_health",
                    "preset_gym_lower_glutes",
                    "preset_stretch_full_mobility",
                    "preset_gym_power_hypertrophy"
                )
            ) { day, title -> "День $day: $title" }
        )
    ) }

    val courses: List<TrainerCourse> by lazy { baseCourses + WorkoutCatalogExtra.extraCourses(presets) }

    private val presetsById: Map<String, WorkoutPlan> by lazy { presets.associateBy { it.id } }

    val verifiedVideoIds: Set<String> get() = ExerciseLibrary.verifiedVideoIds

    fun findPresetById(id: String): WorkoutPlan? = presetsById[id]

    fun verifiedVideoMenuForPrompt(): String {
        val seen = mutableSetOf<String>()
        val lines = mutableListOf<String>()
        for (item in ExerciseLibrary.all) {
            val vid = item.exercise.youtubeVideoId
            if (vid.isNotBlank() && seen.add(vid)) {
                lines.add("- $vid : ${item.exercise.name} (${item.category.labelRu})")
            }
        }
        return lines.joinToString("\n")
    }
}
