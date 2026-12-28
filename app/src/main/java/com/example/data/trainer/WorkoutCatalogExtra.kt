package com.example.data.trainer

import com.example.data.model.TrainerCourse
import com.example.data.model.TrainerCourseDay
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutDifficulty
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutPlan

/**
 * Additional 28 curated long programs (6–9 exercises each) across the 6 new directions
 * (DANCE, BANDS, KETTLEBELL, CALISTHENICS, RUN_WALK, BREATH_ANTI) plus extra LFK, Home,
 * Gym, Sculpt, and Cardio programs — bringing the total catalog to 64 programs and 10 courses.
 */
object WorkoutCatalogExtra {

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

    val presets: List<WorkoutPlan> = listOf(
        // ==================== DANCE (4) ====================
        plan(
            id = "preset_dance_cardio_party",
            title = "Танцевальное кардио: заряд энергии",
            category = WorkoutCategory.DANCE,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 25,
            estimatedCalories = 220,
            equipment = "Без инвентаря",
            rationale = "Лёгкие ритмичные связки для настроения, выносливости и активного расхода калорий без ударной нагрузки.",
            safety = "Тренируйтесь в удобных кроссовках на ровной поверхности.",
            exercises = listOf(
                e("warm_quick_5", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("dance_step_touch", sets = 3, reps = "60 сек", durationSeconds = 60, restSeconds = 20),
                e("dance_mambo", sets = 3, reps = "45 сек/ст.", durationSeconds = 60, restSeconds = 20),
                e("dance_grapevine", sets = 3, reps = "60 сек", durationSeconds = 60, restSeconds = 20),
                e("dance_v_step", sets = 3, reps = "50 сек", durationSeconds = 50, restSeconds = 20),
                e("dance_hip_twist", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 20),
                e("dance_cooldown_wave", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_dance_latino_slim",
            title = "Латино-фитнес для талии и бёдер",
            category = WorkoutCategory.DANCE,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 30,
            estimatedCalories = 280,
            equipment = "Без инвентаря",
            rationale = "Динамичный блок на пластику таза, косые мышцы живота и жиросжигание в высоком ритме.",
            safety = "Держите пресс в лёгком тонусе, избегая рывков в пояснице.",
            exercises = listOf(
                e("dance_step_touch", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("dance_mambo", sets = 4, reps = "60 сек", durationSeconds = 60, restSeconds = 20),
                e("dance_hip_twist", sets = 4, reps = "50 сек", durationSeconds = 50, restSeconds = 20),
                e("dance_grapevine", sets = 3, reps = "60 сек", durationSeconds = 60, restSeconds = 20),
                e("sculpt_bicycle", sets = 3, reps = "20", durationSeconds = 45, restSeconds = 25),
                e("dance_v_step", sets = 3, reps = "50 сек", durationSeconds = 50, restSeconds = 20),
                e("dance_cooldown_wave", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_dance_low_impact_aerobics",
            title = "Низкоударная аэробика для дома",
            category = WorkoutCategory.DANCE,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 22,
            estimatedCalories = 185,
            equipment = "Без инвентаря",
            rationale = "Кардио без прыжков и шума — бережно к коленям, соседям и суставам.",
            safety = "Контролируйте дыхание: вы должны мочь произносить короткие фразы.",
            exercises = listOf(
                e("warm_standing_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("dance_step_touch", sets = 3, reps = "60 сек", durationSeconds = 60, restSeconds = 20),
                e("dance_v_step", sets = 3, reps = "50 сек", durationSeconds = 50, restSeconds = 20),
                e("cardio_no_jump", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 25),
                e("dance_grapevine", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 20),
                e("cardio_cooldown_march", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_dance_morning_groove",
            title = "Утренний грув и антистресс 15 мин",
            category = WorkoutCategory.DANCE,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 15,
            estimatedCalories = 120,
            equipment = "Без инвентаря",
            rationale = "Быстрый подъём дофамина и мягкое пробуждение суставов через свободное движение.",
            safety = "Начинайте в спокойном темпе и постепенно увеличивайте амплитуду.",
            exercises = listOf(
                e("warm_3d_5", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("dance_step_touch", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("dance_hip_twist", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 15),
                e("dance_mambo", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 15),
                e("dance_cooldown_wave", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 10),
                e("breath_physiological_sigh", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 10)
            )
        ),

        // ==================== BANDS (4) ====================
        plan(
            id = "preset_bands_fullbody",
            title = "Фулбоди с фитнес-резинками",
            category = WorkoutCategory.BANDS,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 35,
            estimatedCalories = 260,
            equipment = "Мини-петли и длинная резинка",
            rationale = "Полноценная замена тренажёрного зала дома: равномерное натяжение на всей амплитуде.",
            safety = "Проверьте ленту на отсутствие надрывов перед началом.",
            exercises = listOf(
                e("warm_joint_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("band_monster_walk", sets = 3, reps = "16 шагов", durationSeconds = 50, restSeconds = 30),
                e("band_row", sets = 4, reps = "12–15", durationSeconds = 45, restSeconds = 35),
                e("band_chest_press", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 35),
                e("band_glute_kickback", sets = 3, reps = "15 на ногу", durationSeconds = 50, restSeconds = 30),
                e("band_pull_apart", sets = 3, reps = "15", durationSeconds = 40, restSeconds = 25),
                e("band_pallof_press", sets = 3, reps = "12/ст.", durationSeconds = 45, restSeconds = 30),
                e("str_shoulders_chest", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_bands_glutes_burn",
            title = "Ягодицы и бёдра с мини-петлёй",
            category = WorkoutCategory.BANDS,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 28,
            estimatedCalories = 230,
            equipment = "Мини-резинка, коврик",
            rationale = "Мощное жжение и точечная проработка большой и средней ягодичных мышц.",
            safety = "Держите колени сонаправленно стопам, не допускайте завала внутрь.",
            exercises = listOf(
                e("warm_quick_5", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("band_monster_walk", sets = 4, reps = "18 шагов", durationSeconds = 55, restSeconds = 30),
                e("sculpt_sumo_squat", sets = 4, reps = "15", durationSeconds = 45, restSeconds = 35),
                e("band_glute_kickback", sets = 4, reps = "15/ногу", durationSeconds = 50, restSeconds = 30),
                e("sculpt_glute_bridge", sets = 4, reps = "15", durationSeconds = 45, restSeconds = 30),
                e("sculpt_donkey_kick", sets = 3, reps = "15/ногу", durationSeconds = 50, restSeconds = 25),
                e("lfk_hip_90_90", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_bands_posture_upper",
            title = "Спина, плечи и руки с эспандером",
            category = WorkoutCategory.BANDS,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 26,
            estimatedCalories = 180,
            equipment = "Длинная резинка",
            rationale = "Выравнивает осанку после рабочего дня и мягко укрепляет верх тела.",
            safety = "Не задирайте плечи к ушам во время тяг и разведений.",
            exercises = listOf(
                e("lfk_wrist_mobility", sets = 1, reps = "45 сек", durationSeconds = 45, restSeconds = 10),
                e("band_pull_apart", sets = 4, reps = "15", durationSeconds = 40, restSeconds = 25),
                e("band_row", sets = 4, reps = "15", durationSeconds = 45, restSeconds = 30),
                e("band_chest_press", sets = 3, reps = "12", durationSeconds = 45, restSeconds = 30),
                e("band_bicep_curl", sets = 3, reps = "15", durationSeconds = 40, restSeconds = 30),
                e("lfk_wall_angel", sets = 3, reps = "10", durationSeconds = 50, restSeconds = 25),
                e("str_shoulders_chest", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_bands_core_anti",
            title = "Железный кор и антиротация с лентой",
            category = WorkoutCategory.BANDS,
            difficulty = WorkoutDifficulty.ADVANCED,
            durationMinutes = 24,
            estimatedCalories = 190,
            equipment = "Длинная резинка, коврик",
            rationale = "Функциональное укрепление глубоких мышц живота, стабилизирующих позвоночник.",
            safety = "Дышите равномерно в момент изометрического напряжения.",
            exercises = listOf(
                e("warm_3d_5", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("band_pallof_press", sets = 4, reps = "12/ст.", durationSeconds = 50, restSeconds = 30),
                e("home_plank", sets = 3, reps = "50 сек", durationSeconds = 50, restSeconds = 30),
                e("home_side_plank", sets = 3, reps = "35 сек/ст.", durationSeconds = 60, restSeconds = 25),
                e("sculpt_pilates_abs", sets = 2, reps = "90 сек", durationSeconds = 90, restSeconds = 25),
                e("sculpt_bicycle", sets = 3, reps = "24", durationSeconds = 50, restSeconds = 25),
                e("str_cat_cow", sets = 2, reps = "8 циклов", durationSeconds = 45, restSeconds = 15)
            )
        ),

        // ==================== KETTLEBELL (4) ====================
        plan(
            id = "preset_kb_total_power",
            title = "Гиря: функционал на всё тело",
            category = WorkoutCategory.KETTLEBELL,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 34,
            estimatedCalories = 340,
            equipment = "1–2 гири (8–20 кг)",
            rationale = "Взрывная мощь, метаболический отклик и сильная задняя цепь за счёт базовых движений с гирей.",
            safety = "Подбирайте вес с запасом: техника спины важнее килограммов.",
            exercises = listOf(
                e("warm_joint_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("kb_halo", sets = 3, reps = "10/ст.", durationSeconds = 50, restSeconds = 25),
                e("kb_deadlift", sets = 4, reps = "12", durationSeconds = 50, restSeconds = 40),
                e("kb_goblet_squat", sets = 4, reps = "12", durationSeconds = 50, restSeconds = 45),
                e("kb_swing", sets = 4, reps = "18", durationSeconds = 45, restSeconds = 45),
                e("kb_clean_press", sets = 3, reps = "8/руку", durationSeconds = 55, restSeconds = 45),
                e("kb_farmer_walk", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 35),
                e("str_hips_back", sets = 2, reps = "50 сек", durationSeconds = 50, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_kb_metcon_burn",
            title = "Гиревое кардио-меткон (жиросжигание)",
            category = WorkoutCategory.KETTLEBELL,
            difficulty = WorkoutDifficulty.ADVANCED,
            durationMinutes = 26,
            estimatedCalories = 330,
            equipment = "Гиря",
            rationale = "Высокоинтенсивный круговой формат для выносливости, силы хвата и максимального расхода энергии.",
            safety = "Ставьте гирю на пол, как только начинает уставать поясница.",
            exercises = listOf(
                e("warm_quick_5", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("kb_swing", sets = 5, reps = "20", durationSeconds = 45, restSeconds = 35),
                e("kb_goblet_squat", sets = 4, reps = "15", durationSeconds = 50, restSeconds = 35),
                e("cardio_hiit_stand", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 30),
                e("kb_farmer_walk", sets = 4, reps = "45 сек", durationSeconds = 45, restSeconds = 30),
                e("home_plank", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 30),
                e("cardio_cooldown_march", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_kb_beginner_base",
            title = "Первые шаги с гирей: безопасная база",
            category = WorkoutCategory.KETTLEBELL,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 25,
            estimatedCalories = 210,
            equipment = "Лёгкая гиря 6–12 кг",
            rationale = "Постановка идеального тазобедренного шарнира, приседа и стабильности плечевого пояса.",
            safety = "Не торопитесь в махах: сначала уверенно освойте становую тягу.",
            exercises = listOf(
                e("warm_3d_5", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("kb_halo", sets = 3, reps = "8/ст.", durationSeconds = 45, restSeconds = 25),
                e("kb_deadlift", sets = 4, reps = "12", durationSeconds = 50, restSeconds = 40),
                e("kb_goblet_squat", sets = 3, reps = "10", durationSeconds = 45, restSeconds = 40),
                e("kb_farmer_walk", sets = 3, reps = "40 сек", durationSeconds = 40, restSeconds = 30),
                e("sculpt_glute_bridge", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 30),
                e("str_cat_cow", sets = 2, reps = "8 циклов", durationSeconds = 45, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_kb_legs_posterior",
            title = "Задняя цепь, ягодицы и спина с гирей",
            category = WorkoutCategory.KETTLEBELL,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 30,
            estimatedCalories = 280,
            equipment = "Гиря",
            rationale = "Целевой акцент на ягодицы, бицепс бедра и крепкую поясницу.",
            safety = "Сохраняйте шею в продолжении линии позвоночника.",
            exercises = listOf(
                e("lfk_hip_90_90", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("kb_deadlift", sets = 4, reps = "15", durationSeconds = 50, restSeconds = 40),
                e("kb_swing", sets = 4, reps = "18", durationSeconds = 45, restSeconds = 40),
                e("home_lunge", sets = 3, reps = "10/ногу", durationSeconds = 50, restSeconds = 35),
                e("sculpt_glute_bridge", sets = 4, reps = "15", durationSeconds = 45, restSeconds = 30),
                e("home_superman", sets = 3, reps = "15", durationSeconds = 40, restSeconds = 25),
                e("str_hips_back", sets = 2, reps = "50 сек", durationSeconds = 50, restSeconds = 15)
            )
        ),

        // ==================== CALISTHENICS (4) ====================
        plan(
            id = "preset_cal_street_base",
            title = "Воркаут: турник, брусья и кор",
            category = WorkoutCategory.CALISTHENICS,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 40,
            estimatedCalories = 310,
            equipment = "Турник, брусья",
            rationale = "Классическая калистеника для силы спины, груди, рук и железного пресса.",
            safety = "Обязательно разогрейте плечи и запястья перед висами и отжиманиями.",
            exercises = listOf(
                e("lfk_wrist_mobility", sets = 1, reps = "45 сек", durationSeconds = 45, restSeconds = 10),
                e("cal_dead_hang", sets = 2, reps = "35 сек", durationSeconds = 35, restSeconds = 25),
                e("cal_pullup", sets = 4, reps = "6–10", durationSeconds = 50, restSeconds = 60),
                e("cal_dips", sets = 4, reps = "8–12", durationSeconds = 45, restSeconds = 55),
                e("cal_aus_row", sets = 3, reps = "12", durationSeconds = 45, restSeconds = 40),
                e("home_pushup_wide", sets = 3, reps = "12", durationSeconds = 45, restSeconds = 40),
                e("cal_hanging_knee_raise", sets = 3, reps = "12", durationSeconds = 45, restSeconds = 40),
                e("str_shoulders_chest", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_cal_first_pullup",
            title = "Путь к первым подтягиваниям",
            category = WorkoutCategory.CALISTHENICS,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 28,
            estimatedCalories = 200,
            equipment = "Турник или низкая перекладина",
            rationale = "Пошаговая подготовка хвата, лопаток и спины для уверенных чистых подтягиваний.",
            safety = "Не спрыгивайте с турника на прямые ноги.",
            exercises = listOf(
                e("warm_joint_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("cal_dead_hang", sets = 3, reps = "40 сек", durationSeconds = 40, restSeconds = 35),
                e("cal_aus_row", sets = 4, reps = "12", durationSeconds = 45, restSeconds = 45),
                e("band_row", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 35),
                e("home_pushup", sets = 3, reps = "10", durationSeconds = 40, restSeconds = 35),
                e("home_plank", sets = 3, reps = "40 сек", durationSeconds = 40, restSeconds = 30),
                e("str_cat_cow", sets = 2, reps = "8 циклов", durationSeconds = 45, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_cal_core_mastery",
            title = "Статика, уголок и стальной пресс",
            category = WorkoutCategory.CALISTHENICS,
            difficulty = WorkoutDifficulty.ADVANCED,
            durationMinutes = 30,
            estimatedCalories = 240,
            equipment = "Турник, брусья или упоры",
            rationale = "Развитие статической силы кора, сгибателей бедра и полного контроля тела в пространстве.",
            safety = "Прекращайте удержание при появлении тремора с потерей формы поясницы.",
            exercises = listOf(
                e("lfk_wrist_mobility", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 10),
                e("cal_hanging_knee_raise", sets = 4, reps = "15", durationSeconds = 50, restSeconds = 45),
                e("cal_l_sit_hold", sets = 4, reps = "25 сек", durationSeconds = 35, restSeconds = 45),
                e("home_plank", sets = 3, reps = "60 сек", durationSeconds = 60, restSeconds = 30),
                e("home_side_plank", sets = 3, reps = "40 сек/ст.", durationSeconds = 60, restSeconds = 25),
                e("cal_dead_hang", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 25),
                e("str_cat_cow", sets = 2, reps = "8 циклов", durationSeconds = 45, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_cal_push_pull_full",
            title = "Калистеника: тяни-толкай на улице",
            category = WorkoutCategory.CALISTHENICS,
            difficulty = WorkoutDifficulty.ADVANCED,
            durationMinutes = 42,
            estimatedCalories = 340,
            equipment = "Турник, брусья",
            rationale = "Интенсивный сплит для верха и ног на уличной площадке.",
            safety = "Пейте воду между раундами и соблюдайте паузы восстановления.",
            exercises = listOf(
                e("warm_quick_5", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("cal_pullup", sets = 4, reps = "8–12", durationSeconds = 50, restSeconds = 60),
                e("cal_dips", sets = 4, reps = "10–15", durationSeconds = 50, restSeconds = 55),
                e("home_squat", sets = 4, reps = "20", durationSeconds = 50, restSeconds = 35),
                e("cal_aus_row", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 40),
                e("home_pushup", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 40),
                e("cal_l_sit_hold", sets = 3, reps = "20 сек", durationSeconds = 30, restSeconds = 40),
                e("str_total_10", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),

        // ==================== RUN & WALK (4) ====================
        plan(
            id = "preset_run_intervals_start",
            title = "Интервальный бег: лёгкий старт",
            category = WorkoutCategory.RUN_WALK,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 28,
            estimatedCalories = 290,
            equipment = "Беговые кроссовки",
            rationale = "Чередование комфортного бега и быстрой ходьбы укрепляет сердце без перегрузки суставов.",
            safety = "Останавливайтесь при колющей боли в колене или голени.",
            exercises = listOf(
                e("run_warmup_cadence", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("run_power_walk", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15),
                e("run_intervals_easy", sets = 5, reps = "90 сек", durationSeconds = 90, restSeconds = 60),
                e("cardio_cooldown_march", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("run_calf_stretch", sets = 2, reps = "40 сек/ногу", durationSeconds = 50, restSeconds = 10),
                e("str_hips_back", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_run_power_walk_fatburn",
            title = "Интервальная ходьба для похудения",
            category = WorkoutCategory.RUN_WALK,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 30,
            estimatedCalories = 240,
            equipment = "Удобная обувь",
            rationale = "Отличная аэробная нагрузка на улице или на дорожке без ударного стресса.",
            safety = "Поддерживайте естественную осанку и не наклоняйтесь к телефону.",
            exercises = listOf(
                e("run_warmup_cadence", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("run_power_walk", sets = 5, reps = "2 мин", durationSeconds = 120, restSeconds = 30),
                e("run_high_knees_drill", sets = 2, reps = "30 сек", durationSeconds = 30, restSeconds = 30),
                e("cardio_cooldown_march", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("run_calf_stretch", sets = 2, reps = "40 сек/ногу", durationSeconds = 50, restSeconds = 10),
                e("lfk_foot_roll", sets = 2, reps = "45 сек/ногу", durationSeconds = 50, restSeconds = 10)
            )
        ),
        plan(
            id = "preset_run_cadence_drills",
            title = "Техника бега, каденс и стопы",
            category = WorkoutCategory.RUN_WALK,
            difficulty = WorkoutDifficulty.INTERMEDIATE,
            durationMinutes = 24,
            estimatedCalories = 240,
            equipment = "Кроссовки",
            rationale = "Специальные беговые упражнения и укрепление икр для лёгкого экономичного шага.",
            safety = "Выполняйте прыжковые элементы упруго, мягко амортизируя стопой.",
            exercises = listOf(
                e("run_warmup_cadence", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("run_high_knees_drill", sets = 4, reps = "30 сек", durationSeconds = 30, restSeconds = 30),
                e("run_intervals_easy", sets = 4, reps = "90 сек", durationSeconds = 90, restSeconds = 45),
                e("home_lunge", sets = 3, reps = "10/ногу", durationSeconds = 50, restSeconds = 30),
                e("run_calf_stretch", sets = 2, reps = "45 сек/ногу", durationSeconds = 50, restSeconds = 10),
                e("lfk_foot_roll", sets = 2, reps = "60 сек/ногу", durationSeconds = 60, restSeconds = 10)
            )
        ),
        plan(
            id = "preset_run_recovery_cooldown",
            title = "Восстановление и заминка после бега",
            category = WorkoutCategory.RUN_WALK,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 16,
            estimatedCalories = 65,
            equipment = "Коврик",
            rationale = "Снимает скованность икр, бёдер и поясницы, ускоряя восстановление к следующей пробежке.",
            safety = "Без резких рывков в растяжке — оставайтесь в зоне мягкого комфорта.",
            exercises = listOf(
                e("cardio_cooldown_march", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 10),
                e("run_calf_stretch", sets = 2, reps = "45 сек/ногу", durationSeconds = 50, restSeconds = 10),
                e("lfk_hip_90_90", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("str_hips_back", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("lfk_foot_roll", sets = 2, reps = "60 сек/ногу", durationSeconds = 60, restSeconds = 10),
                e("breath_diaphragm", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 10)
            )
        ),

        // ==================== BREATH & ANTI-STRESS (4) ====================
        plan(
            id = "preset_breath_stress_reset",
            title = "Антистресс перезагрузка за 15 мин",
            category = WorkoutCategory.BREATH_ANTI,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 15,
            estimatedCalories = 35,
            equipment = "Тихое место, коврик",
            rationale = "Снижает частоту пульса и уровень кортизола после напряжённого дня.",
            safety = "При лёгком головокружении вернитесь к обычному естественному дыханию.",
            exercises = listOf(
                e("breath_physiological_sigh", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 10),
                e("breath_box", sets = 4, reps = "60 сек", durationSeconds = 60, restSeconds = 10),
                e("lfk_chin_tuck", sets = 2, reps = "10", durationSeconds = 40, restSeconds = 15),
                e("lfk_wrist_mobility", sets = 1, reps = "45 сек", durationSeconds = 45, restSeconds = 10),
                e("breath_diaphragm", sets = 3, reps = "60 сек", durationSeconds = 60, restSeconds = 10),
                e("str_cat_cow", sets = 2, reps = "6 циклов", durationSeconds = 45, restSeconds = 10)
            )
        ),
        plan(
            id = "preset_breath_deep_sleep_ritual",
            title = "Ритуал глубокого сна (дыхание + релакс)",
            category = WorkoutCategory.BREATH_ANTI,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 18,
            estimatedCalories = 30,
            equipment = "Кровать или коврик",
            rationale = "Подготавливает нервную систему к быстрому засыпанию и спокойному глубокому сну.",
            safety = "Выполняйте в приглушённом свете без яркого экрана.",
            exercises = listOf(
                e("yoga_bed_relax", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 10),
                e("breath_478", sets = 4, reps = "60 сек", durationSeconds = 60, restSeconds = 10),
                e("breath_diaphragm", sets = 3, reps = "60 сек", durationSeconds = 60, restSeconds = 10),
                e("breath_pmr", sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 10),
                e("yoga_sleep", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 10),
                e("breath_physiological_sigh", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 10)
            )
        ),
        plan(
            id = "preset_breath_focus_morning",
            title = "Фокус, ясность и дыхание для утра",
            category = WorkoutCategory.BREATH_ANTI,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 12,
            estimatedCalories = 30,
            equipment = "Без инвентаря",
            rationale = "Настраивает концентрацию перед работой или учёбой через ритмичное дыхание и раскрытие груди.",
            safety = "Держите спину ровной, плечи опущенными.",
            exercises = listOf(
                e("breath_box", sets = 3, reps = "60 сек", durationSeconds = 60, restSeconds = 10),
                e("lfk_wall_angel", sets = 2, reps = "10", durationSeconds = 45, restSeconds = 15),
                e("lfk_chin_tuck", sets = 2, reps = "10", durationSeconds = 40, restSeconds = 15),
                e("breath_diaphragm", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 10),
                e("warm_3d_5", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 10),
                e("breath_physiological_sigh", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 10)
            )
        ),
        plan(
            id = "preset_breath_office_relief",
            title = "Офисная перезагрузка: шея, кисти, дыхание",
            category = WorkoutCategory.BREATH_ANTI,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 14,
            estimatedCalories = 40,
            equipment = "Стул",
            rationale = "Снимает зрительную и ментальную усталость, разгружает кисти и воротниковую зону.",
            safety = "Делайте движения плавно, без хруста и рывков шеей.",
            exercises = listOf(
                e("lfk_wrist_mobility", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 10),
                e("lfk_chin_tuck", sets = 3, reps = "12", durationSeconds = 40, restSeconds = 15),
                e("lfk_wall_angel", sets = 2, reps = "10", durationSeconds = 45, restSeconds = 15),
                e("breath_box", sets = 3, reps = "60 сек", durationSeconds = 60, restSeconds = 10),
                e("breath_physiological_sigh", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 10),
                e("str_shoulders_chest", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 10)
            )
        ),

        // ==================== EXTRA LFK & MOBILITY (4) ====================
        plan(
            id = "preset_lfk_feet_posture_pro",
            title = "Здоровые стопы, голеностоп и осанка",
            category = WorkoutCategory.LFK,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 22,
            estimatedCalories = 80,
            equipment = "Мяч, стена, коврик",
            rationale = "Комплексная профилактика усталости ног, плоскостопия и перекоса таза.",
            safety = "Работайте босиком на коврике в комфортной амплитуде.",
            exercises = listOf(
                e("lfk_foot_roll", sets = 3, reps = "60 сек/ногу", durationSeconds = 60, restSeconds = 15),
                e("run_calf_stretch", sets = 2, reps = "45 сек/ногу", durationSeconds = 50, restSeconds = 10),
                e("lfk_hip_90_90", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("lfk_wall_angel", sets = 3, reps = "10", durationSeconds = 50, restSeconds = 20),
                e("lfk_chin_tuck", sets = 3, reps = "12", durationSeconds = 40, restSeconds = 15),
                e("str_total_10", sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_lfk_desk_warrior",
            title = "Анти-офис: спина, запястья и шея",
            category = WorkoutCategory.LFK,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 24,
            estimatedCalories = 90,
            equipment = "Стул, стена, коврик",
            rationale = "Компенсирует многочасовое сидение за компьютером и снимает напряжение с шеи и кистей.",
            safety = "При онемении пальцев или головокружении сделайте паузу и обсудите с врачом.",
            exercises = listOf(
                e("lfk_wrist_mobility", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 10),
                e("lfk_chin_tuck", sets = 3, reps = "12", durationSeconds = 40, restSeconds = 20),
                e("lfk_neck", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("lfk_wall_angel", sets = 3, reps = "10", durationSeconds = 50, restSeconds = 20),
                e("band_pull_apart", sets = 3, reps = "15", durationSeconds = 40, restSeconds = 25),
                e("str_cat_cow", sets = 2, reps = "8 циклов", durationSeconds = 45, restSeconds = 15),
                e("lfk_hip_90_90", sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15)
            )
        ),
        plan(
            id = "preset_home_express_full_20",
            title = "Вечерний тонус дома 20 минут",
            category = WorkoutCategory.HOME,
            difficulty = WorkoutDifficulty.BEGINNER,
            durationMinutes = 20,
            estimatedCalories = 165,
            equipment = "Без инвентаря",
            rationale = "Удобный сбалансированный комплекс, когда есть всего 20 минут после работы.",
            safety = "Дышите спокойно и поддерживайте умеренный темп.",
            exercises = listOf(
                e("warm_quick_5", sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15),
                e("home_squat", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 30),
                e("home_pushup", sets = 3, reps = "10", durationSeconds = 40, restSeconds = 30),
                e("sculpt_glute_bridge", sets = 3, reps = "15", durationSeconds = 45, restSeconds = 25),
                e("home_plank", sets = 3, reps = "40 сек", durationSeconds = 40, restSeconds = 25),
                e("breath_physiological_sigh", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 10)
            )
        ),
        plan(
            id = "preset_gym_functional_hybrid",
            title = "Гибрид зал + гиря: сила и выносливость",
            category = WorkoutCategory.GYM,
            difficulty = WorkoutDifficulty.ADVANCED,
            durationMinutes = 48,
            estimatedCalories = 420,
            equipment = "Штанга/гантели, гиря, турник",
            rationale = "Сочетание классической силовой базы с функциональными упражнениями и турником.",
            safety = "Отдыхайте достаточно между тяжёлыми подходами (60–90 сек).",
            exercises = listOf(
                e("warm_joint_10", sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 15),
                e("gym_squat", sets = 4, reps = "8–10", durationSeconds = 60, restSeconds = 75),
                e("gym_bench", sets = 4, reps = "8–10", durationSeconds = 55, restSeconds = 70),
                e("cal_pullup", sets = 4, reps = "8–10", durationSeconds = 50, restSeconds = 60),
                e("kb_swing", sets = 4, reps = "20", durationSeconds = 45, restSeconds = 45),
                e("gym_ohp", sets = 3, reps = "10", durationSeconds = 50, restSeconds = 50),
                e("kb_farmer_walk", sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 35),
                e("str_shoulders_chest", sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 15)
            )
        )
    )

    fun extraCourses(allPresets: List<WorkoutPlan>): List<TrainerCourse> {
        val byId = allPresets.associateBy { it.id }
        fun cycleDays(
            totalDays: Int,
            planCycle: List<String>
        ): List<TrainerCourseDay> = (1..totalDays).map { day ->
            val pid = planCycle[(day - 1) % planCycle.size]
            val p = byId[pid]
            TrainerCourseDay(
                dayNumber = day,
                title = "День $day: ${p?.title ?: "Тренировка дня"}",
                planId = pid,
                focusLabel = p?.resolvedCategory()?.labelRu ?: "Комплекс"
            )
        }

        return listOf(
            TrainerCourse(
                id = "course_bands_14",
                title = "14 дней с фитнес-резинками",
                subtitle = "Тонус, ягодицы и осанка дома",
                category = WorkoutCategory.BANDS,
                difficulty = WorkoutDifficulty.INTERMEDIATE,
                totalDays = 14,
                description = "Полноценная двухнедельная программа замены зала с мини-петлями и длинной резинкой.",
                days = cycleDays(
                    14,
                    listOf(
                        "preset_bands_fullbody",
                        "preset_bands_glutes_burn",
                        "preset_bands_posture_upper",
                        "preset_dance_low_impact_aerobics",
                        "preset_bands_core_anti",
                        "preset_bands_fullbody",
                        "preset_breath_stress_reset"
                    )
                )
            ),
            TrainerCourse(
                id = "course_kettlebell_21",
                title = "21 день силы с гирей",
                subtitle = "Взрывная мощь, спина и выносливость",
                category = WorkoutCategory.KETTLEBELL,
                difficulty = WorkoutDifficulty.INTERMEDIATE,
                totalDays = 21,
                description = "Прогрессивный цикл от базовой тяги и приседа до мощных круговых меткон-сессий.",
                days = cycleDays(
                    21,
                    listOf(
                        "preset_kb_beginner_base",
                        "preset_kb_total_power",
                        "preset_breath_stress_reset",
                        "preset_kb_legs_posterior",
                        "preset_kb_metcon_burn",
                        "preset_kb_total_power",
                        "preset_lfk_feet_posture_pro"
                    )
                )
            ),
            TrainerCourse(
                id = "course_run_start_21",
                title = "Бег с нуля за 21 день",
                subtitle = "От быстрой ходьбы к уверенному бегу",
                category = WorkoutCategory.RUN_WALK,
                difficulty = WorkoutDifficulty.BEGINNER,
                totalDays = 21,
                description = "Щадящая программа интервального бега, техники шага, укрепления стоп и восстановления.",
                days = cycleDays(
                    21,
                    listOf(
                        "preset_run_power_walk_fatburn",
                        "preset_run_intervals_start",
                        "preset_run_recovery_cooldown",
                        "preset_run_cadence_drills",
                        "preset_run_intervals_start",
                        "preset_lfk_feet_posture_pro",
                        "preset_breath_deep_sleep_ritual"
                    )
                )
            ),
            TrainerCourse(
                id = "course_calisthenics_14",
                title = "Воркаут и первые подтягивания (14 дней)",
                subtitle = "Турник, брусья и стальной кор",
                category = WorkoutCategory.CALISTHENICS,
                difficulty = WorkoutDifficulty.INTERMEDIATE,
                totalDays = 14,
                description = "Укрепляет хват, широчайшие, грудь и пресс на уличной площадке или домашнем турнике.",
                days = cycleDays(
                    14,
                    listOf(
                        "preset_cal_first_pullup",
                        "preset_cal_street_base",
                        "preset_cal_core_mastery",
                        "preset_run_recovery_cooldown",
                        "preset_cal_push_pull_full",
                        "preset_cal_first_pullup",
                        "preset_breath_stress_reset"
                    )
                )
            )
        )
    }
}
