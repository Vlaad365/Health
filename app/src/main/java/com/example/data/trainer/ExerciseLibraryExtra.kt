package com.example.data.trainer

import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutExercise

/**
 * Additional 40 curated exercises covering 6 new directions (DANCE, BANDS, KETTLEBELL,
 * CALISTHENICS, RUN_WALK, BREATH_ANTI) plus extra rehab/mobility exercises for LFK.
 * Only verified YouTube video IDs from the curated library are reused; others use
 * accurate Russian youtubeSearchQuery fallbacks so embeds never break.
 */
object ExerciseLibraryExtra {

    private fun ex(
        id: String,
        name: String,
        muscleGroup: String,
        category: WorkoutCategory,
        sets: Long = 3L,
        reps: String = "12",
        durationSeconds: Long = 45L,
        restSeconds: Long = 30L,
        videoId: String = "",
        query: String = "$name техника выполнения",
        videoTitle: String = name,
        instructions: List<String>,
        breathing: String = "Выдох на усилии, вдох при возврате.",
        mistakes: List<String> = listOf("Спешка и потеря контроля", "Задержка дыхания"),
        easier: String = "Снизьте темп или амплитуду",
        harder: String = "Добавьте паузу 2 сек или выше темп",
        safety: String = "Останавливайтесь при острой боли или головокружении.",
        tags: List<String> = emptyList()
    ) = CatalogExercise(
        exercise = WorkoutExercise(
            id = id,
            name = name,
            muscleGroup = muscleGroup,
            sets = sets,
            reps = reps,
            durationSeconds = durationSeconds,
            restSeconds = restSeconds,
            youtubeVideoId = videoId,
            youtubeSearchQuery = query,
            videoTitle = videoTitle,
            instructions = instructions,
            breathingCue = breathing,
            commonMistakes = mistakes,
            easierOption = easier,
            harderOption = harder,
            safetyNote = safety
        ),
        category = category,
        tags = tags
    )

    val all: List<CatalogExercise> = listOf(
        // ---------------- DANCE & AEROBICS (6) ----------------
        ex(
            "dance_step_touch", "Степ-тач с работой рук", "Ноги, икры, кардио", WorkoutCategory.DANCE,
            sets = 3, reps = "60 сек", durationSeconds = 60, restSeconds = 20,
            videoId = "E69GDgHQfOU", query = "степ тач аэробика связка для дома",
            videoTitle = "Степ-тач и базовые шаги аэробики",
            instructions = listOf("Делайте мягкий шаг в сторону, приставляя вторую ногу.", "Добавляйте энергичные махи или круги руками.", "Держите колени слегка согнутыми, пружиньте в ритм."),
            breathing = "Ритмичное дыхание через нос и рот.",
            easier = "Меньше амплитуда шага", harder = "Двойной шаг с захлёстом голени"
        ),
        ex(
            "dance_mambo", "Мамбо-шаг в ритме латино", "Ягодицы, бёдра, кор", WorkoutCategory.DANCE,
            sets = 3, reps = "45 сек/ст.", durationSeconds = 60, restSeconds = 20,
            query = "шаг мамбо танцевальный фитнес обучение",
            instructions = listOf("Шагайте вперёд и назад с переносом веса тела.", "Мягко включайте таз и плечи в движение.", "Держите корпус подтянутым, взгляд вперёд."),
            easier = "Только движение ногами", harder = "Добавьте поворот на 180°"
        ),
        ex(
            "dance_grapevine", "Приставной шаг грейпвайн", "Бёдра, координация, кардио", WorkoutCategory.DANCE,
            sets = 3, reps = "60 сек", durationSeconds = 60, restSeconds = 20,
            query = "грейпвайн аэробика техника шага",
            instructions = listOf("Шаг в сторону → скрестный шаг назад → шаг в сторону → приставить.", "Поддерживайте лёгкую пружину в стопах.", "На паузе добавьте хлопок или подъём колена."),
            easier = "Медленный темп под счёт", harder = "Ускорение с подъёмом рук вверх"
        ),
        ex(
            "dance_hip_twist", "Скручивания бёдер твист", "Талия, косые, кардио", WorkoutCategory.DANCE,
            sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 20,
            query = "упражнение твист для талии танцы",
            instructions = listOf("Стойте на носках, колени слегка согнуты.", "Вращайте тазом вправо-влево в противофазе плечам.", "Напрягайте пресс для контроля поясницы."),
            easier = "Меньший угол поворота", harder = "Твист в полуприседе"
        ),
        ex(
            "dance_v_step", "V-шаг аэробика", "Квадрицепсы, ягодицы, кардио", WorkoutCategory.DANCE,
            sets = 3, reps = "50 сек", durationSeconds = 50, restSeconds = 20,
            videoId = "n8ds8zzL_K8", query = "V step аэробика для похудения",
            videoTitle = "Кардио без прыжков — шаги аэробики",
            instructions = listOf("Шагните правой вперёд-вправо, левой вперёд-влево (широкая V).", "Верните ноги обратно в центр.", "Чередуйте ведущую ногу каждый сет."),
            easier = "Без прыжков и махов", harder = "Добавьте лёгкий присед на широкой позиции"
        ),
        ex(
            "dance_cooldown_wave", "Плавные волны корпусом", "Спина, плечи, грудной отдел", WorkoutCategory.DANCE,
            sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15,
            query = "танцевальная заминка расслабление тела",
            instructions = listOf("Мягко перекатывайте движение от груди к тазу.", "Синхронизируйте руки и плавный глубокий выдох.", "Завершите встряхиванием кистей и плеч."),
            breathing = "Длинный расслабляющий выдох через рот."
        ),

        // ---------------- RESISTANCE BANDS (7) ----------------
        ex(
            "band_monster_walk", "Крабик с мини-резинкой", "Средняя ягодичная, бёдра", WorkoutCategory.BANDS,
            sets = 3, reps = "16 шагов", durationSeconds = 50, restSeconds = 30,
            videoId = "bbg5lR3bULk", query = "шаги в сторону с фитнес резинкой техника",
            videoTitle = "Активация ягодиц и контроль коленей",
            instructions = listOf("Наденьте резинку чуть выше колен или на голени.", "Опуститесь в полуприсед, спина ровная.", "Шагайте в сторону, сохраняя постоянное натяжение ленты."),
            mistakes = listOf("Сведение коленей внутрь", "Подъём корпуса во время шага"),
            easier = "Резинка лёгкого сопротивления", harder = "Двойная резинка или ниже положение"
        ),
        ex(
            "band_glute_kickback", "Отведение ноги с резинкой", "Ягодицы и задняя цепь", WorkoutCategory.BANDS,
            sets = 3, reps = "15 на ногу", durationSeconds = 50, restSeconds = 30,
            videoId = "6bgXuEDHRAc", query = "махи ногой с фитнес резинкой на ягодицы",
            videoTitle = "Изоляция ягодиц без прогиба",
            instructions = listOf("Закрепите резинку на голенях, корпус слегка наклонён.", "Отводите прямую ногу назад усилием ягодицы.", "Пауза 1 секунда в пиковой точке."),
            easier = "С опорой руками о стену", harder = "Резинка средней/тяжёлой жёсткости"
        ),
        ex(
            "band_pull_apart", "Разведение резинки перед грудью", "Задняя дельта, спина, осанка", WorkoutCategory.BANDS,
            sets = 3, reps = "15", durationSeconds = 40, restSeconds = 25,
            query = "разведение фитнес резинки перед собой техника",
            instructions = listOf("Возьмите ленту на ширине плеч перед собой.", "Растяните её до касания груди, сводя лопатки.", "Медленно вернитесь без провисания ленты."),
            easier = "Шире хват", harder = "Пауза 2 сек со сведёнными лопатками"
        ),
        ex(
            "band_row", "Тяга резинки к поясу сидя", "Широчайшие, спина, бицепс", WorkoutCategory.BANDS,
            sets = 4, reps = "12–15", durationSeconds = 45, restSeconds = 35,
            query = "тяга фитнес резинки к поясу сидя дома",
            instructions = listOf("Зацепите ленту за стопы, спина строго прямая.", "Тяните локти вдоль корпуса назад, сводя лопатки.", "Плавный возврат с контролем растяжения."),
            easier = "Одна тонкая лента", harder = "Сложите ленту вдвое"
        ),
        ex(
            "band_chest_press", "Жим резинки от груди", "Грудь, плечи, трицепс", WorkoutCategory.BANDS,
            sets = 3, reps = "15", durationSeconds = 45, restSeconds = 35,
            query = "жим фитнес резинки от груди техника",
            instructions = listOf("Пропустите резинку за спиной на уровне лопаток.", "На выдохе выжимайте руки вперёд до почти полного разгибания.", "Следите, чтобы плечи не поднимались к ушам."),
            easier = "Мягкое натяжение", harder = "Намотайте петлю на ладони"
        ),
        ex(
            "band_bicep_curl", "Сгибания на бицепс с эспандером", "Бицепс и предплечья", WorkoutCategory.BANDS,
            sets = 3, reps = "15", durationSeconds = 40, restSeconds = 30,
            query = "сгибания на бицепс с резинкой стоя",
            instructions = listOf("Встаньте стопами на середину ленты.", "Прижмите локти к бокам и плавно сгибайте руки.", "Медленно опускайте вниз на 2–3 счёта."),
            easier = "Одной стопой на ленте", harder = "Шире постановка стоп"
        ),
        ex(
            "band_pallof_press", "Жим Паллофа с резинкой", "Кор, косые, антиротация", WorkoutCategory.BANDS,
            sets = 3, reps = "12 на сторону", durationSeconds = 45, restSeconds = 30,
            videoId = "7FL4_VuwNyI", query = "жим паллофа с резинкой на кор",
            videoTitle = "Стабилизация кора без скручиваний",
            instructions = listOf("Встаньте боком к точке крепления ленты.", "Выжимайте руки строго вперёд, не давая корпусу повернуться.", "Удерживайте напряжение в прессе 2 секунды."),
            easier = "Ближе к креплению", harder = "Стойка в полуприседе"
        ),

        // ---------------- KETTLEBELL & FUNCTIONAL (6) ----------------
        ex(
            "kb_swing", "Махи гирей двумя руками", "Ягодицы, спина, кардио", WorkoutCategory.KETTLEBELL,
            sets = 4, reps = "15–20", durationSeconds = 45, restSeconds = 45,
            query = "махи гирей техника выполнения ошибки",
            instructions = listOf("Мощный шарнир в тазобедренном суставе (не присед!).", "Руки расслаблены — импульс задают ягодицы и таз.", "В верхней точке спина ровная, без отклонения назад."),
            breathing = "Короткий вдох в замахе, резкий выдох наверху.",
            mistakes = listOf("Округление поясницы", "Подъём гири плечами"),
            easier = "Лёгкая гиря 8–12 кг или гантель", harder = "Махи одной рукой"
        ),
        ex(
            "kb_goblet_squat", "Кубковый присед с гирей", "Квадрицепсы, ягодицы, кор", WorkoutCategory.KETTLEBELL,
            sets = 4, reps = "12", durationSeconds = 50, restSeconds = 45,
            videoId = "bbg5lR3bULk", query = "кубковый присед с гирей техника",
            videoTitle = "Правильная биомеханика приседаний",
            instructions = listOf("Удерживайте гирю у груди локтями внутрь.", "Опускайтесь с прямой спиной между колен.", "Мощный подъём через полную стопу."),
            easier = "С весом 6–8 кг", harder = "Пауза 3 сек в нижней точке"
        ),
        ex(
            "kb_deadlift", "Становая тяга с гирей", "Ягодицы, задняя бедра, спина", WorkoutCategory.KETTLEBELL,
            sets = 4, reps = "12", durationSeconds = 50, restSeconds = 45,
            query = "становая тяга с гирей техника",
            instructions = listOf("Гиря между стопами, спина идеально прямая.", "Отводите таз назад, ощущая натяжение бицепса бедра.", "Поднимайтесь, сжимая ягодицы вверху."),
            easier = "Сокращённая амплитуда с подставки", harder = "На одной ноге"
        ),
        ex(
            "kb_clean_press", "Взятие на грудь и жим гири", "Плечи, кор, ноги, взрывная сила", WorkoutCategory.KETTLEBELL,
            sets = 3, reps = "8 на руку", durationSeconds = 55, restSeconds = 45,
            query = "взятие и жим гири на грудь техника",
            instructions = listOf("Заведите гирю в положение «стойки» на груди без удара по предплечью.", "Выжмите вверх вертикально, напрягая пресс.", "Плавно опустите обратно через грудь."),
            easier = "Только жим с груди", harder = "Швунг с двумя гирями"
        ),
        ex(
            "kb_halo", "Ореол (Halo) с гирей", "Плечи, грудной отдел, кор", WorkoutCategory.KETTLEBELL,
            sets = 3, reps = "10 в каждую ст.", durationSeconds = 50, restSeconds = 30,
            query = "упражнение halo ореол с гирей техника",
            instructions = listOf("Держите гирю вверх дном перед лицом.", "Медленно обводите её вокруг головы, не раскачивая корпус.", "Локти двигаются мягко, шея расслаблена."),
            easier = "С лёгкой гантелью", harder = "В стойке на одном колене"
        ),
        ex(
            "kb_farmer_walk", "Прогулка фермера с гирями", "Хват, трапеции, кор, ноги", WorkoutCategory.KETTLEBELL,
            sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 35,
            query = "прогулка фермера с гирями польза техника",
            instructions = listOf("Возьмите отягощения в обе руки или в одну (чемодан).", "Опустите плечи вниз, расправьте грудь и идите ровным шагом.", "Не допускайте завала корпуса вбок."),
            easier = "Меньший вес", harder = "Одна гиря на груди, вторая внизу"
        ),

        // ---------------- CALISTHENICS & BAR WORKOUT (6) ----------------
        ex(
            "cal_pullup", "Подтягивания на турнике", "Широчайшие, бицепс, кор", WorkoutCategory.CALISTHENICS,
            sets = 4, reps = "6–10", durationSeconds = 50, restSeconds = 60,
            query = "правильные подтягивания на турнике техника",
            instructions = listOf("Хват чуть шире плеч, начните движение с опускания лопаток.", "Тяните грудь к перекладине без рывков ногами.", "Опускайтесь под контролем до полного выпрямления рук."),
            easier = "Австралийские подтягивания или с резинкой", harder = "С паузой вверху или отягощением"
        ),
        ex(
            "cal_aus_row", "Австралийские подтягивания", "Спина, задняя дельта, руки", WorkoutCategory.CALISTHENICS,
            sets = 3, reps = "12", durationSeconds = 45, restSeconds = 40,
            query = "австралийские подтягивания низкий турник",
            instructions = listOf("Повисните под низким турником, тело в прямой линии.", "Тяните грудь к перекладине, сводя лопатки.", "Не прогибайтесь в пояснице."),
            easier = "Согнуть колени", harder = "Поставить стопы на возвышение"
        ),
        ex(
            "cal_dips", "Отжимания на брусьях", "Грудь, трицепс, плечи", WorkoutCategory.CALISTHENICS,
            sets = 4, reps = "8–12", durationSeconds = 45, restSeconds = 55,
            query = "отжимания на брусьях техника без травм плеч",
            instructions = listOf("Удерживайте плечи опущенными, не проваливайтесь в суставы.", "Опускайтесь до ~90° в локтях.", "С лёгким наклоном вперёд больше работает грудь."),
            easier = "Негативная фаза или с резинкой", harder = "Задержка 2 сек внизу"
        ),
        ex(
            "cal_hanging_knee_raise", "Подъём коленей в висе", "Нижний пресс и хват", WorkoutCategory.CALISTHENICS,
            sets = 3, reps = "12–15", durationSeconds = 45, restSeconds = 40,
            query = "подъем ног в висе на турнике техника",
            instructions = listOf("Стабилизируйте плечи в висе, не раскачивайтесь.", "На выдохе подкручивайте таз вверх, подтягивая колени к груди.", "Опускайтесь медленно без инерции."),
            easier = "Подъём до 90°", harder = "Подъём прямых ног к перекладине"
        ),
        ex(
            "cal_l_sit_hold", "Уголок (L-sit) на упорах", "Пресс, сгибатели бедра, трицепс", WorkoutCategory.CALISTHENICS,
            sets = 3, reps = "20–30 сек", durationSeconds = 35, restSeconds = 45,
            query = "как научиться уголок l-sit прогрессия",
            instructions = listOf("Упритесь руками в брусья/упоры, вытолкните плечи вниз.", "Удерживайте колени или прямые ноги параллельно полу.", "Дышите коротко и ровно."),
            easier = "Поддержка с одной согнутой ногой", harder = "Полный уголок с прямыми ногами"
        ),
        ex(
            "cal_dead_hang", "Активный вис на перекладине", "Хват, декомпрессия спины, плечи", WorkoutCategory.CALISTHENICS,
            sets = 3, reps = "40 сек", durationSeconds = 40, restSeconds = 30,
            query = "вис на турнике польза для позвоночника",
            instructions = listOf("Крепко обхватите перекладину, расслабьте поясницу.", "Постепенно переходите от пассивного к активному вису (лопатки вниз).", "Прыгайте вниз мягко на согнутые колени."),
            breathing = "Длинный спокойный вдох и выдох."
        ),

        // ---------------- RUN & WALK (5) ----------------
        ex(
            "run_warmup_cadence", "Динамическая разминка бегуна", "Голеностоп, бёдра, икры", WorkoutCategory.RUN_WALK,
            sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 15,
            videoId = "4mArdYX2_4k", query = "разминка перед бегом 5 минут",
            videoTitle = "Суставная разминка перед нагрузкой",
            instructions = listOf("Выполните перекаты с пятки на носок, круги тазом и махи ногами.", "Разогрейте голеностоп и тазобедренные суставы.", "Сделайте 20 сек лёгкого бега на месте."),
            easier = "Выполняйте в шаговом ритме"
        ),
        ex(
            "run_intervals_easy", "Интервальный бег: лёгкий темп", "Сердце, выносливость, ноги", WorkoutCategory.RUN_WALK,
            sets = 5, reps = "90 сек", durationSeconds = 90, restSeconds = 60,
            query = "интервальный бег для начинающих программа",
            instructions = listOf("Бегите в комфортном разговорном темпе 90 секунд.", "Переходите на быстрый шаг 60 секунд для восстановления пульса.", "Следите за мягким приземлением на середину стопы."),
            easier = "60 сек бега / 90 сек ходьбы", harder = "2 мин темпового бега / 45 сек трусцы"
        ),
        ex(
            "run_power_walk", "Интенсивная ходьба в горку / быстрая", "Ягодицы, икры, сердце", WorkoutCategory.RUN_WALK,
            sets = 4, reps = "2 мин", durationSeconds = 120, restSeconds = 30,
            query = "интервальная ходьба для жиросжигания",
            instructions = listOf("Активно работайте руками под углом 90°.", "Ускоряйте шаг на 2 минуты, затем замедляйтесь на 30 сек.", "Держите макушку вверх, взгляд на 10 метров вперёд."),
            easier = "Умеренный темп", harder = "Повышенный уклон или утяжелённый ритм"
        ),
        ex(
            "run_high_knees_drill", "Бег с высоким подниманием бедра", "Сгибатели бедра, икры, каденс", WorkoutCategory.RUN_WALK,
            sets = 3, reps = "30 сек", durationSeconds = 30, restSeconds = 30,
            videoId = "E69GDgHQfOU", query = "беговые упражнения высокое поднимание бедра",
            videoTitle = "Специальные кардио-упражнения",
            instructions = listOf("Поднимайте колено до уровня таза, приземляясь упруго на носок.", "Корпус строго вертикален, руки работают в такт.", "Сохраняйте высокий частый ритм."),
            easier = "Быстрый марш с высоким коленом", harder = "Максимальная частота 40 сек"
        ),
        ex(
            "run_calf_stretch", "Растяжка икр и камбаловидной", "Икры, ахилл, стопы", WorkoutCategory.RUN_WALK,
            sets = 2, reps = "40 сек/ногу", durationSeconds = 50, restSeconds = 10,
            videoId = "g7BCihplOUo", query = "заминка и растяжка после бега",
            videoTitle = "Заминка и растяжка после тренировки",
            instructions = listOf("Упритесь руками в стену, одна нога сзади с прижатой пяткой.", "Удерживайте лёгкое натяжение без боли.", "Затем слегка согните заднее колено для глубокой мышцы голени."),
            breathing = "Медленное глубокое дыхание."
        ),

        // ---------------- BREATH & ANTI-STRESS (5) ----------------
        ex(
            "breath_box", "Квадратное дыхание 4–4–4–4", "Нервная система, фокус", WorkoutCategory.BREATH_ANTI,
            sets = 4, reps = "60 сек", durationSeconds = 60, restSeconds = 10,
            query = "квадратное дыхание техника антистресс",
            instructions = listOf("Вдох через нос — 4 счёта.", "Пауза на вдохе — 4 счёта.", "Медленный выдох — 4 счёта, пауза на выдохе — 4 счёта."),
            breathing = "Равные фазы по 4 секунды, плечи опущены.",
            easier = "Ритм 3–3–3–3", harder = "Ритм 5–5–5–5"
        ),
        ex(
            "breath_478", "Дыхание 4–7–8 перед сном", "Парасимпатика, сон, стресс", WorkoutCategory.BREATH_ANTI,
            sets = 4, reps = "60 сек", durationSeconds = 60, restSeconds = 10,
            videoId = "GlFKbrDerzc", query = "дыхание 4-7-8 для сна техника",
            videoTitle = "Вечернее расслабление и дыхание",
            instructions = listOf("Тихий вдох носом на 4 счёта.", "Мягкая задержка дыхания на 7 счетов.", "Длинный плавный выдох ртом на 8 счетов."),
            breathing = "Не тужьтесь на паузе; уменьшите счёт, если тяжело.",
            easier = "Схема 3–5–6"
        ),
        ex(
            "breath_physiological_sigh", "Физиологический вздох", "Быстрое снятие стресса", WorkoutCategory.BREATH_ANTI,
            sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 10,
            query = "физиологический вздох техника снижения стресса",
            instructions = listOf("Сделайте глубокий вдох носом и ещё один короткий до-вдох сверху.", "Затем максимально длинный расслабленный выдох через рот.", "Повторите 5–6 циклов."),
            breathing = "Двойной вдох → длинный выдох."
        ),
        ex(
            "breath_diaphragm", "Диафрагмальное дыхание лёжа", "Диафрагма, поясница, покой", WorkoutCategory.BREATH_ANTI,
            sets = 3, reps = "60 сек", durationSeconds = 60, restSeconds = 10,
            videoId = "Wr5Bo8mLeCg", query = "диафрагмальное дыхание животом обучение",
            videoTitle = "Осознанное дыхание и баланс",
            instructions = listOf("Одна ладонь на груди, вторая на животе.", "На вдохе мягко приподнимается живот, грудь спокойна.", "На выдохе живот плавно опускается вниз."),
            easier = "С согнутыми коленями"
        ),
        ex(
            "breath_pmr", "Мышечная релаксация по Джекобсону", "Всё тело, сон, восстановление", WorkoutCategory.BREATH_ANTI,
            sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 10,
            query = "прогрессивная мышечная релаксация джекобсона",
            instructions = listOf("По очереди мягко напрягайте стопы, ноги, ягодицы, живот, руки и плечи на 5 сек.", "На выдохе полностью отпускайте напряжение на 10 сек.", "Почувствуйте тепло и тяжесть во всём теле.")
        ),

        // ---------------- EXTRA LFK / REHAB (5) ----------------
        ex(
            "lfk_foot_roll", "Гимнастика и прокатка стоп", "Стопы, голеностоп, осанка", WorkoutCategory.LFK,
            sets = 2, reps = "60 сек/ногу", durationSeconds = 60, restSeconds = 15,
            query = "упражнения для стоп от плоскостопия и усталости",
            instructions = listOf("Катайте теннисный/массажный мяч по своду стопы.", "Затем выполните подъёмы пальцев «веером» и перекаты.", "Улучшает походку и снижает нагрузку на колени и поясницу."),
            easier = "Выполняйте сидя на стуле"
        ),
        ex(
            "lfk_wrist_mobility", "Разминка и защита запястий", "Запястья и предплечья", WorkoutCategory.LFK,
            sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 10,
            query = "упражнения для запястий после компьютера",
            instructions = listOf("Выполняйте мягкие круги кистями в обе стороны.", "Потяните ладони вниз и вверх без резкой боли.", "Идеально перед отжиманиями и после работы за клавиатурой.")
        ),
        ex(
            "lfk_chin_tuck", "Ретракция шеи (Chin Tuck)", "Шея, осанка, грудной отдел", WorkoutCategory.LFK,
            sets = 3, reps = "12", durationSeconds = 40, restSeconds = 20,
            videoId = "NdkNSytj6fo", query = "ретракция шеи упражнение от компьютерной шеи",
            videoTitle = "Гимнастика для шеи и снятия зажимов",
            instructions = listOf("Взгляд строго вперёд, мягко задвигайте подбородок назад («двойной подбородок»).", "Не наклоняйте голову вниз.", "Задержитесь на 2–3 сек и расслабьтесь.")
        ),
        ex(
            "lfk_wall_angel", "Ангел у стены для осанки", "Лопатки, грудной отдел, плечи", WorkoutCategory.LFK,
            sets = 3, reps = "10", durationSeconds = 50, restSeconds = 25,
            videoId = "sAgRdpLvpbc", query = "упражнение ангел у стены для осанки",
            videoTitle = "Коррекция осанки и раскрытие грудного отдела",
            instructions = listOf("Прижмите затылок, лопатки и крестец к стене.", "Плавно скользите согнутыми руками вверх и вниз.", "Не допускайте сильного прогиба в пояснице.")
        ),
        ex(
            "lfk_hip_90_90", "Мобильность тазобедренных 90/90", "Тазобедренные, поясница", WorkoutCategory.LFK,
            sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 20,
            videoId = "COO2S7lPBzA", query = "мобильность тазобедренных суставов 90 90",
            videoTitle = "Раскрытие таза и мобильность",
            instructions = listOf("Сядьте с коленями под углом 90°.", "Плавно перекатывайте оба колена из стороны в сторону.", "Держите корпус длинным и помогайте руками при необходимости.")
        )
    )
}
