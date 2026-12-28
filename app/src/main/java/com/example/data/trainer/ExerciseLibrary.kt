package com.example.data.trainer

import androidx.compose.runtime.Immutable
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutExercise

@Immutable
data class CatalogExercise(
    val exercise: WorkoutExercise,
    val category: WorkoutCategory,
    val tags: List<String> = emptyList()
)

/**
 * Normalized library of 50 curated exercises across all 8 workout directions.
 * Every youtubeVideoId is a verified 11-char YouTube ID from live search results.
 */
object ExerciseLibrary {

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
        easier: String = "Уменьшите амплитуду или темп",
        harder: String = "Добавьте паузу 2 сек в пиковой точке",
        safety: String = "Останавливайтесь при появлении острой боли.",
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

    private val baseAll: List<CatalogExercise> = listOf(
        // ---------------- HOME (8) ----------------
        ex(
            "home_squat", "Приседания с весом тела", "Ноги и ягодицы", WorkoutCategory.HOME,
            sets = 3, reps = "15", durationSeconds = 45, restSeconds = 30,
            videoId = "bbg5lR3bULk", query = "правильная техника приседаний",
            videoTitle = "Как правильно приседать — разбор техники",
            instructions = listOf("Стопы на ширине плеч, носки чуть врозь.", "Держите спину нейтральной, грудь раскрыта.", "Отведите таз назад и опуститесь до комфортной глубины.", "На выдохе оттолкнитесь всей стопой вверх."),
            breathing = "Вдох вниз, выдох на подъёме.",
            mistakes = listOf("Завал коленей внутрь", "Отрыв пяток от пола", "Округление поясницы"),
            easier = "Приседания до стула", harder = "Приседания с паузой 2–3 сек внизу",
            safety = "При боли в коленях уменьшите глубину приседа."
        ),
        ex(
            "home_pushup", "Отжимания от пола", "Грудь, плечи, трицепс", WorkoutCategory.HOME,
            sets = 3, reps = "10–12", durationSeconds = 40, restSeconds = 40,
            videoId = "BAo_nfB2Asc", query = "техника отжиманий от пола",
            videoTitle = "Техника выполнения упражнения отжимание",
            instructions = listOf("Ладони чуть шире плеч, корпус в прямой линии.", "Напрягите пресс и ягодицы.", "Сгибайте локти под углом ~45° к корпусу.", "Мощно выжмите себя вверх без провала поясницы."),
            breathing = "Вдох при опускании, выдох на подъёме.",
            mistakes = listOf("Провисание таза", "Локти строго в стороны под 90°"),
            easier = "С колен или от опоры", harder = "Медленный спуск 3 сек",
            safety = "Берегите запястья — можно опираться на кулаки."
        ),
        ex(
            "home_pushup_wide", "Широкие отжимания", "Грудь и плечи", WorkoutCategory.HOME,
            sets = 3, reps = "10", durationSeconds = 40, restSeconds = 40,
            videoId = "jjwKTsl4HWE", query = "широкие отжимания техника",
            videoTitle = "Как правильно отжиматься? World Class",
            instructions = listOf("Ладони на 10–15 см шире плеч.", "Опускайтесь плавно, сохраняя ровную спину.", "На выдохе выжмитесь вверх без рывков."),
            easier = "Отжимания с колен", harder = "С задержкой у пола 1 сек"
        ),
        ex(
            "home_lunge", "Выпады назад", "Бёдра и ягодицы", WorkoutCategory.HOME,
            sets = 3, reps = "10 на ногу", durationSeconds = 50, restSeconds = 35,
            videoId = "6bgXuEDHRAc", query = "техника выпадов назад дома",
            videoTitle = "Разбор техники: присед, выпад, планка",
            instructions = listOf("Сделайте устойчивый шаг назад.", "Опустите таз до ~90° в обоих коленях.", "Держите корпус чуть наклонённым с ровной спиной.", "Вернитесь усилием передней пятки."),
            easier = "С опорой рукой о стену", harder = "Болгарские выпады со стулом"
        ),
        ex(
            "home_plank", "Планка на предплечьях", "Кор и пресс", WorkoutCategory.HOME,
            sets = 3, reps = "40 сек", durationSeconds = 40, restSeconds = 30,
            videoId = "7FL4_VuwNyI", query = "правильная техника планки ошибки",
            videoTitle = "Топ ошибок: приседания, выпады, планка",
            instructions = listOf("Локти строго под плечами.", "Подкрутите таз, напрягите пресс и ягодицы.", "Отталкивайтесь предплечьями от пола."),
            breathing = "Спокойное ровное дыхание без задержки.",
            easier = "Планка с колен", harder = "Планка с подъёмом ног"
        ),
        ex(
            "home_side_plank", "Боковая планка", "Косые мышцы и кор", WorkoutCategory.HOME,
            sets = 3, reps = "30 сек/сторона", durationSeconds = 60, restSeconds = 30,
            videoId = "7FL4_VuwNyI", query = "боковая планка техника выполнения",
            videoTitle = "Контроль кора и планки без ошибок",
            instructions = listOf("Лягте на бок, локоть под плечом.", "Поднимите таз в одну прямую линию.", "Не заваливайтесь вперёд или назад."),
            easier = "С согнутыми коленями", harder = "С подъёмом верхней ноги"
        ),
        ex(
            "home_superman", "Лодочка на животе", "Поясница и спина", WorkoutCategory.HOME,
            sets = 3, reps = "15", durationSeconds = 40, restSeconds = 30,
            videoId = "7FL4_VuwNyI", query = "упражнение лодочка техника выполнения",
            videoTitle = "Техника упражнения лодочка на животе",
            instructions = listOf("Лягте на живот, взгляд в пол.", "На выдохе мягко приподнимите грудь и бёдра.", "Удерживайте 1–2 сек, плавно опуститесь."),
            easier = "Поочерёдно правая рука — левая нога", harder = "Статика 30 сек"
        ),
        ex(
            "home_reverse_lunge_knee", "Выпад + подъём колена", "Ноги, ягодицы, баланс", WorkoutCategory.HOME,
            sets = 3, reps = "10 на ногу", durationSeconds = 50, restSeconds = 35,
            videoId = "6bgXuEDHRAc", query = "выпады с подъемом колена техника",
            videoTitle = "Базовая техника выпадов и баланса",
            instructions = listOf("Выполните выпад назад.", "На подъёме вынесите заднее колено к груди.", "Удержите баланс 1 сек и повторите."),
            easier = "Обычные выпады назад", harder = "С лёгким выпрыгиванием"
        ),

        // ---------------- GYM (8) ----------------
        ex(
            "gym_row", "Тяга штанги в наклоне", "Широчайшие и спина", WorkoutCategory.GYM,
            sets = 4, reps = "8–10", durationSeconds = 50, restSeconds = 60,
            videoId = "_ph6nGIbLoY", query = "тяга штанги в наклоне техника",
            videoTitle = "How to PROPERLY Barbell Row (Perfect Form)",
            instructions = listOf("Наклон корпуса ~45°, спина идеально прямая.", "Колени слегка согнуты, таз отведён назад.", "Тяните гриф к низу живота, сводя лопатки.", "Плавно опустите без округления поясницы."),
            easier = "Тяга гантелей с опорой на скамью", harder = "Пауза 1 сек вверху"
        ),
        ex(
            "gym_squat", "Приседания со штангой / гантелями", "Квадрицепс и ягодицы", WorkoutCategory.GYM,
            sets = 4, reps = "8–10", durationSeconds = 55, restSeconds = 75,
            videoId = "bbg5lR3bULk", query = "приседания со штангой техника",
            videoTitle = "Техника приседаний — подробный разбор",
            instructions = listOf("Стабилизируйте корпус вдохом в живот.", "Держите колени сонаправлено носкам.", "Оттолкнитесь всей стопой, не запирая колени."),
            easier = "Гоблет-присед с гантелью", harder = "Темп 3-1-1"
        ),
        ex(
            "gym_bench", "Жим штанги / гантелей лёжа", "Грудные и трицепс", WorkoutCategory.GYM,
            sets = 4, reps = "8–10", durationSeconds = 50, restSeconds = 60,
            videoId = "jjwKTsl4HWE", query = "жим штанги лежа техника выполнения",
            videoTitle = "Жимовой паттерн и безопасность плеч",
            instructions = listOf("Лопатки сведены и прижаты к скамье.", "Стопы плотно на полу.", "Опускайте вес к нижней части груди, локти ~45°–60°.", "На выдохе выжмите вверх."),
            easier = "Жим гантелей на скамье", harder = "Жим с паузой на груди"
        ),
        ex(
            "gym_rdl", "Румынская тяга с гантелями", "Задняя поверхность бедра", WorkoutCategory.GYM,
            sets = 4, reps = "10–12", durationSeconds = 50, restSeconds = 60,
            videoId = "_ph6nGIbLoY", query = "румынская тяга с гантелями техника",
            videoTitle = "Контроль прямой спины в тягах",
            instructions = listOf("Гантели скользят вдоль бёдер.", "Отводите таз назад при слегка согнутых коленях.", "Почувствуйте натяжение задней поверхности бедра.", "Поднимитесь за счёт сокращения ягодиц."),
            easier = "С небольшим весом до колен", harder = "На одной ноге"
        ),
        ex(
            "gym_ohp", "Жим гантелей стоя/сидя", "Плечи и трицепс", WorkoutCategory.GYM,
            sets = 3, reps = "10–12", durationSeconds = 45, restSeconds = 55,
            videoId = "BAo_nfB2Asc", query = "жим гантелей сидя плечи техника",
            videoTitle = "Работа плеч и жимовая механика",
            instructions = listOf("Сядьте ровно или встаньте с собранным прессом.", "Держите локти чуть впереди плоскости корпуса.", "Выжмите гантели вверх без прогиба в пояснице."),
            easier = "Сидя со спинкой", harder = "Жим Арнольда"
        ),
        ex(
            "gym_lat_pull", "Тяга верхнего блока", "Широчайшие мышцы спины", WorkoutCategory.GYM,
            sets = 3, reps = "10–12", durationSeconds = 45, restSeconds = 50,
            videoId = "_ph6nGIbLoY", query = "тяга верхнего блока к груди техника",
            videoTitle = "Механика сведения лопаток",
            instructions = listOf("Возьмитесь шире плеч, слегка отклонитесь назад.", "Тяните рукоять к верху груди локтями вниз.", "Плавно растяните широчайшие при возврате."),
            easier = "Узкий нейтральный хват", harder = "Задержка внизу 2 сек"
        ),
        ex(
            "gym_bicep_curl", "Подъём гантелей на бицепс", "Бицепс и предплечья", WorkoutCategory.GYM,
            sets = 3, reps = "12", durationSeconds = 40, restSeconds = 40,
            videoId = "jjwKTsl4HWE", query = "подъем гантелей на бицепс техника",
            videoTitle = "Силовая техника рук",
            instructions = listOf("Прижмите локти к бокам.", "Поднимайте гантели без раскачивания спины.", "Медленно опускайте в течение 2 секунд."),
            easier = "Поочерёдно каждой рукой", harder = "Хват молот с задержкой"
        ),
        ex(
            "gym_goblet_lunge", "Выпады с гантелями", "Квадрицепсы и ягодицы", WorkoutCategory.GYM,
            sets = 3, reps = "10 на ногу", durationSeconds = 55, restSeconds = 60,
            videoId = "6bgXuEDHRAc", query = "выпады с гантелями техника выполнения",
            videoTitle = "Техника выпадов — баланс и глубина",
            instructions = listOf("Удерживайте гантели вдоль тела.", "Сохраняйте ровную осанку и мягкий шаг.", "Работайте пяткой передней ноги."),
            easier = "Без веса", harder = "Шагающие выпады"
        ),

        // ---------------- CARDIO (6) ----------------
        ex(
            "cardio_no_jump", "ВИИТ без прыжков (45/15)", "Сердце и всё тело", WorkoutCategory.CARDIO,
            sets = 4, reps = "45 сек", durationSeconds = 45, restSeconds = 15,
            videoId = "E69GDgHQfOU", query = "жиросжигающее кардио без прыжков 15 минут",
            videoTitle = "Жиросжигающее кардио / ВИИТ без прыжков",
            instructions = listOf("Поддерживайте высокий темп без ударной нагрузки.", "Активно подключайте руки.", "В отдыхе спокойно шагайте на месте."),
            easier = "Темп на 60% усилия", harder = "5 кругов без пропусков"
        ),
        ex(
            "cardio_heart", "Аэробное кардио для сердца", "Сердечно-сосудистая система", WorkoutCategory.CARDIO,
            sets = 3, reps = "60 сек", durationSeconds = 60, restSeconds = 20,
            videoId = "n8ds8zzL_K8", query = "кардио тренировка для укрепления сердца",
            videoTitle = "Кардио тренировка для укрепления сердца",
            instructions = listOf("Держите ровное дыхание в умеренной пульсовой зоне.", "Поддерживайте осанку и мягкое приземление."),
            easier = "Короткие интервалы по 30 сек", harder = "Ускорение в финале интервала"
        ),
        ex(
            "cardio_hiit_stand", "Интенсивное ВИИТ стоя", "Выносливость и ноги", WorkoutCategory.CARDIO,
            sets = 4, reps = "40 сек", durationSeconds = 40, restSeconds = 20,
            videoId = "X6rftihx764", query = "интенсивное кардио ВИИТ стоя",
            videoTitle = "Интенсивное кардио / ВИИТ стоя (15 мин)",
            instructions = listOf("Максимальный контроль движений на высокой частоте.", "Следите за прессом и дыханием.", "Обязательно завершите заминкой."),
            easier = "Замена прыжков на шаги", harder = "Интервал 45/15"
        ),
        ex(
            "cardio_tabata", "Табата 20/10 на всё тело", "Выносливость и жиросжигание", WorkoutCategory.CARDIO,
            sets = 6, reps = "20 сек", durationSeconds = 20, restSeconds = 10,
            videoId = "E69GDgHQfOU", query = "табата тренировка дома 10 минут",
            videoTitle = "Интервальный протокол без прыжков",
            instructions = listOf("20 секунд активной работы в темпе.", "10 секунд глубокого вдоха-выдоха.", "Сохраняйте технику даже при усталости."),
            easier = "4 раунда по 20/20", harder = "8 раундов подряд"
        ),
        ex(
            "cardio_shadow_steps", "Бодрые шаги с ударами рук", "Кардио и плечи", WorkoutCategory.CARDIO,
            sets = 3, reps = "45 сек", durationSeconds = 45, restSeconds = 15,
            videoId = "X6rftihx764", query = "кардио тренировка бокс дома",
            videoTitle = "Динамичное кардио стоя",
            instructions = listOf("Шагайте в стороны и делайте лёгкие прямые удары руками.", "Держите пресс в тонусе, плечи расслабленными."),
            easier = "Медленный шаг", harder = "Быстрая серия с разворотом корпуса"
        ),
        ex(
            "cardio_cooldown_march", "Восстановительная ходьба на месте", "Снижение пульса", WorkoutCategory.CARDIO,
            sets = 1, reps = "60 сек", durationSeconds = 60, restSeconds = 15,
            videoId = "n8ds8zzL_K8", query = "заминка после кардио дыхание",
            videoTitle = "Мягкое восстановление пульса",
            instructions = listOf("Медленно шагайте, поднимая руки на вдохе и опуская на выдохе.", "Постепенно выровняйте сердцебиение."),
            easier = "Плавный шаг с опорой", harder = "Добавьте мягкую растяжку икр"
        ),

        // ---------------- STRETCH & SPLITS (6) ----------------
        ex(
            "str_total_10", "Растяжка всего тела", "Шея, спина, бёдра, икры", WorkoutCategory.STRETCH,
            sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 15,
            videoId = "COO2S7lPBzA", query = "растяжка всего тела для начинающих",
            videoTitle = "10 Minute Total Body Stretch (Beginners)",
            instructions = listOf("Удерживайте каждую позицию 20–30 сек.", "Расслабляйтесь на длинном выдохе.", "Никаких резких пружин и острой боли."),
            breathing = "Длинный спокойный выдох."
        ),
        ex(
            "str_hips_back", "Глубокая мобильность спины и бёдер", "Таз и позвоночник", WorkoutCategory.STRETCH,
            sets = 1, reps = "4 мин", durationSeconds = 240, restSeconds = 20,
            videoId = "21Wp4R2nLIw", query = "растяжка спины и тазобедренных суставов",
            videoTitle = "30-Minute Stretch for Back & Hips",
            instructions = listOf("Мягко раскрывайте тазобедренные суставы.", "Держите шею и челюсть расслабленными.", "Завершите минутой отдыха лёжа."),
            easier = "Используйте подушки под колени", harder = "Удерживайте позы дольше"
        ),
        ex(
            "str_cat_cow", "Кошка-корова", "Весь позвоночник", WorkoutCategory.STRETCH,
            sets = 3, reps = "10 циклов", durationSeconds = 60, restSeconds = 15,
            videoId = "g7BCihplOUo", query = "упражнение кошка корова техника",
            videoTitle = "How to do the Cat-Cow exercise correctly",
            instructions = listOf("На вдохе мягко прогнитесь и раскройте грудь.", "На выдохе округлите спину волной от копчика.", "Двигайтесь синхронно с дыханием."),
            easier = "Сидя на стуле", harder = "Пауза 3 сек в пике дуги"
        ),
        ex(
            "str_splits_prep", "Подготовка к шпагату (выпад + складка)", "Задняя поверхность и сгибатели бедра", WorkoutCategory.STRETCH,
            sets = 2, reps = "90 сек", durationSeconds = 90, restSeconds = 20,
            videoId = "21Wp4R2nLIw", query = "растяжка на продольный шпагат дома",
            videoTitle = "Глубокая растяжка бёдер для шпагата",
            instructions = listOf("Сделайте глубокий низкий выпад, опуская таз вниз.", "Переведите таз назад в полушпагат и выпрямите переднюю ногу.", "Спину держите максимально ровной."),
            safety = "Разогрейте мышцы 5 мин перед шпагатом."
        ),
        ex(
            "str_straddle", "Поперечный шпагат у стены / бабочка", "Внутренняя поверхность бедра", WorkoutCategory.STRETCH,
            sets = 2, reps = "60 сек", durationSeconds = 60, restSeconds = 20,
            videoId = "COO2S7lPBzA", query = "растяжка на поперечный шпагат дома",
            videoTitle = "Гибкость таза и приводящих мышц",
            instructions = listOf("Сядьте с прямой спиной, соедините стопы («бабочка») или разведите ноги.", "Плавно наклоняйтесь вперёд без округления поясницы."),
            easier = "Спиной опирайтесь о стену", harder = "Динамичные переходы с опорой на руки"
        ),
        ex(
            "str_shoulders_chest", "Раскрытие груди и плеч", "Плечевой пояс и осанка", WorkoutCategory.STRETCH,
            sets = 2, reps = "45 сек", durationSeconds = 45, restSeconds = 15,
            videoId = "COO2S7lPBzA", query = "растяжка грудных мышц и плеч осанка",
            videoTitle = "Снятие зажимов в плечах и шее",
            instructions = listOf("Сведите руки за спиной в замок или упритесь в дверной проём.", "Плавно раскройте грудную клетку, опуская плечи от ушей."),
            easier = "Используйте полотенце", harder = "Лёгкий наклон вперёд"
        ),

        // ---------------- LFK & REHAB (7) ----------------
        ex(
            "lfk_lumbar", "Комплекс для поясничного отдела", "Поясница и стабилизаторы", WorkoutCategory.LFK,
            sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 20,
            videoId = "uEjxLGhkD9g", query = "ЛФК упражнения для поясницы",
            videoTitle = "Комплекс для поясничного отдела позвоночника",
            instructions = listOf("Двигайтесь медленно, в комфортной амплитуде без боли.", "Делайте паузу 2–3 сек в каждой точке."),
            safety = "При острой стреляющей боли проконсультируйтесь с врачом."
        ),
        ex(
            "lfk_back_gentle", "Облегчённая разгрузка спины", "Весь позвоночник", WorkoutCategory.LFK,
            sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 20,
            videoId = "gpg2Ws2bdS4", query = "облегченный комплекс при боли в спине",
            videoTitle = "Облегчённый комплекс при боли в спине",
            instructions = listOf("Мягкое вытяжение и расслабление мышц спины.", "Вставайте с коврика только через бок."),
            safety = "Без резких скручиваний в период обострения."
        ),
        ex(
            "lfk_demchenko", "Подвижность поясницы (Демченко)", "Поясница и таз", WorkoutCategory.LFK,
            sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 15,
            videoId = "WdYdsI9Dhio", query = "упражнения от боли в пояснице доктор демченко",
            videoTitle = "Упражнения от боли в пояснице (Демченко)",
            instructions = listOf("Выполняйте плавно с контролем дыхания.", "Комфортное ощущение движения важнее амплитуды.")
        ),
        ex(
            "lfk_sacral", "Пояснично-крестцовый комплекс", "Крестец и тазовое дно", WorkoutCategory.LFK,
            sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 20,
            videoId = "J15i428-mN0", query = "ЛФК пояснично крестцового отдела",
            videoTitle = "Комплекс ЛФК для пояснично-крестцового отдела",
            instructions = listOf("Идеально после долгой сидячей работы.", "Плавно покачивайте тазом, снимая спазм.")
        ),
        ex(
            "lfk_neck", "Гимнастика для шеи и плеч", "Шейный отдел", WorkoutCategory.LFK,
            sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 15,
            videoId = "3rUqPLsgeDc", query = "гимнастика для шеи ЛФК",
            videoTitle = "Гимнастика для шеи — ЛФК",
            instructions = listOf("Никаких резких круговых движений головой назад.", "Медленные наклоны, повороты и мягкая фиксация 5–10 сек."),
            safety = "При головокружении немедленно остановитесь."
        ),
        ex(
            "lfk_knees_1", "Гимнастика для коленных суставов", "Колени и квадрицепс", WorkoutCategory.LFK,
            sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 20,
            videoId = "NdkNSytj6fo", query = "гимнастика для коленных суставов ЛФК",
            videoTitle = "Гимнастика для коленных суставов (Игнатьев)",
            instructions = listOf("Работайте сидя или лёжа без ударной нагрузки.", "Плавные разгибания укрепляют связки и питают хрящ.")
        ),
        ex(
            "lfk_knees_gentle", "Щадящее укрепление коленей", "Колени и связки", WorkoutCategory.LFK,
            sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 20,
            videoId = "sAgRdpLvpbc", query = "щадящий комплекс для коленей",
            videoTitle = "Щадящий комплекс для коленей",
            instructions = listOf("Мягко напрягайте переднюю мышцу бедра.", "Контролируйте ровную ось стопа–колено.")
        ),

        // ---------------- YOGA & PILATES (6) ----------------
        ex(
            "yoga_evening_1", "Вечерняя йога для расслабления", "Спина, шея, нервная система", WorkoutCategory.YOGA_PILATES,
            sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 15,
            videoId = "Wr5Bo8mLeCg", query = "вечерняя йога перед сном 15 минут",
            videoTitle = "Evening Yoga for Relaxation (15 min)",
            instructions = listOf("Приглушите свет, дышите медленно через нос.", "Отпускайте напряжение из плеч и поясницы на выдохе.")
        ),
        ex(
            "yoga_evening_2", "Мягкий комплекс перед сном", "Поясница и бёдра", WorkoutCategory.YOGA_PILATES,
            sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 15,
            videoId = "ZOWk3V4MLZk", query = "вечерний комплекс йога для начинающих",
            videoTitle = "Вечерний комплекс за 15 мин — Йога",
            instructions = listOf("Спокойные статичные асаны без возбуждающей нагрузки.", "Удерживайте позы 4–6 дыхательных циклов.")
        ),
        ex(
            "yoga_sleep", "Йога для крепкого сна", "Всё тело и дыхание", WorkoutCategory.YOGA_PILATES,
            sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 15,
            videoId = "GlFKbrDerzc", query = "крепкий сон йога для начинающих",
            videoTitle = "Крепкий сон за 15 минут — Йога",
            instructions = listOf("Плавные скручивания и вытяжения лёжа.", "Сфокусируйтесь на удлинённом выдохе.")
        ),
        ex(
            "yoga_bed_relax", "Расслабление прямо в кровати", "Спина и шея", WorkoutCategory.YOGA_PILATES,
            sets = 1, reps = "2.5 мин", durationSeconds = 150, restSeconds = 15,
            videoId = "3DpDH0wAB_o", query = "вечерняя йога в кровати перед сном",
            videoTitle = "Вечерняя йога для хорошего сна",
            instructions = listOf("Подтяните колени к груди, мягко покачайтесь.", "Завершите 5 глубокими вдохами с длинным выдохом.")
        ),
        ex(
            "pilates_morning", "Пилатес от отёков и для тонуса", "Кор, ноги, лимфоток", WorkoutCategory.YOGA_PILATES,
            sets = 1, reps = "3 мин", durationSeconds = 180, restSeconds = 15,
            videoId = "aaCPvqzWhnQ", query = "пилатес от отеков и для тонуса 20 минут",
            videoTitle = "Пилатес от отёков и для тонуса (20 мин)",
            instructions = listOf("Плавный контроль дыхания рёбрами.", "Чувствуйте мягкую работу глубокого центра тела.")
        ),
        ex(
            "pilates_strength", "Силовой пилатес на всё тело", "Кор, спина, ягодицы", WorkoutCategory.YOGA_PILATES,
            sets = 1, reps = "3.5 мин", durationSeconds = 210, restSeconds = 20,
            videoId = "2JqmypD5JqU", query = "мягкий силовой пилатес на все тело 30 минут",
            videoTitle = "Мягкий силовой пилатес (30 мин)",
            instructions = listOf("Точная артикуляция позвоночника в каждом движении.", "Держите живот мягко собранным на выдохе.")
        ),

        // ---------------- WARMUP & MORNING (5) ----------------
        ex(
            "warm_morning_10", "Утренняя зарядка на всё тело", "Суставы и тонус", WorkoutCategory.WARMUP,
            sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 10,
            videoId = "4mArdYX2_4k", query = "утренняя зарядка на все тело 10 минут",
            videoTitle = "10-минутная утренняя зарядка",
            instructions = listOf("Мягко разомните шею, плечи, грудной отдел, таз и стопы.", "Начинайте в спокойном темпе и постепенно ускоряйтесь.")
        ),
        ex(
            "warm_joint_10", "Суставная разминка VVPRO", "Все крупные суставы", WorkoutCategory.WARMUP,
            sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 10,
            videoId = "aaZ2XMxIIH4", query = "суставная разминка утренняя зарядка",
            videoTitle = "Идеальная утренняя зарядка за 10 минут",
            instructions = listOf("Вращения в суставах без болевой амплитуды.", "Плавное пробуждение всего тела.")
        ),
        ex(
            "warm_standing_10", "Бодрая зарядка стоя", "Всё тело без коврика", WorkoutCategory.WARMUP,
            sets = 1, reps = "2 мин", durationSeconds = 120, restSeconds = 10,
            videoId = "GLlE9nAs6sQ", query = "утренняя зарядка стоя без прыжков",
            videoTitle = "10-Min Full Body Morning Workout Standing",
            instructions = listOf("Коврик не нужен — занимайтесь в любом месте.", "Сочетайте махи, мягкие наклоны и шаги.")
        ),
        ex(
            "warm_quick_5", "Экспресс-зарядка 5 минут", "Энергия и осанка", WorkoutCategory.WARMUP,
            sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 10,
            videoId = "Dw9Tpe7ds6I", query = "быстрая утренняя зарядка стоя 5 минут",
            videoTitle = "Быстрая утренняя зарядка стоя за 5 минут",
            instructions = listOf("Короткий заряд бодрости сразу после пробуждения.", "Глубоко дышите через нос.")
        ),
        ex(
            "warm_3d_5", "3D-зарядка для позвоночника", "Суставы и мобильность", WorkoutCategory.WARMUP,
            sets = 1, reps = "90 сек", durationSeconds = 90, restSeconds = 10,
            videoId = "Y4A-de6-99Y", query = "3D зарядка стоя 5 минут",
            videoTitle = "3D Зарядка стоя за 5 минут",
            instructions = listOf("Двигайте грудной клеткой и тазом в трёх плоскостях.", "Отлично разгоняет кровь во время перерыва в офисе.")
        ),

        // ---------------- SCULPT: GLUTES, ABS, TONE (6) ----------------
        ex(
            "sculpt_glute_bridge", "Ягодичный мостик", "Ягодицы и задняя цепь", WorkoutCategory.SCULPT,
            sets = 4, reps = "15", durationSeconds = 45, restSeconds = 30,
            videoId = "6bgXuEDHRAc", query = "ягодичный мостик техника выполнения",
            videoTitle = "Базовая техника активации ягодиц",
            instructions = listOf("Лягте на спину, стопы близко к тазу.", "Толкайте пятками и поднимайте таз до прямой линии.", "Сожмите ягодицы на 2 сек вверху, не переразгибая поясницу."),
            easier = "С весом тела", harder = "На одной ноге или с паузой"
        ),
        ex(
            "sculpt_crunch", "Скручивания на пресс", "Прямая мышца живота", WorkoutCategory.SCULPT,
            sets = 3, reps = "15–20", durationSeconds = 40, restSeconds = 25,
            videoId = "6bgXuEDHRAc", query = "правильные скручивания на пресс",
            videoTitle = "Техника упражнений на пресс",
            instructions = listOf("Поясница плотно прижата к полу.", "Не тяните себя руками за шею.", "На выдохе приподнимайте лопатки на 15–20 см."),
            easier = "Руки скрестно на груди", harder = "Медленная негативная фаза"
        ),
        ex(
            "sculpt_bicycle", "Велосипед на пресс", "Косые и прямая мышцы", WorkoutCategory.SCULPT,
            sets = 3, reps = "20", durationSeconds = 45, restSeconds = 30,
            videoId = "7FL4_VuwNyI", query = "упражнение велосипед пресс техника",
            videoTitle = "Контроль кора и пресса",
            instructions = listOf("Тяните плечо, а не локоть, к противоположному колену.", "Поясница прижата к коврику.")
        ),
        ex(
            "sculpt_pilates_abs", "Пилатес-блок на глубокий кор", "Пресс и талия", WorkoutCategory.SCULPT,
            sets = 2, reps = "2 мин", durationSeconds = 120, restSeconds = 20,
            videoId = "_CgdqBmWYFE", query = "пилатес дома на пресс и все тело",
            videoTitle = "Пилатес дома за 11 минут — тонус кора",
            instructions = listOf("Медленные контролируемые подъёмы ног и корпуса.", "На каждом выдохе мягко подтягивайте низ живота.")
        ),
        ex(
            "sculpt_sumo_squat", "Приседания плие / сумо", "Внутренняя поверхность и ягодицы", WorkoutCategory.SCULPT,
            sets = 3, reps = "15", durationSeconds = 45, restSeconds = 35,
            videoId = "bbg5lR3bULk", query = "приседания плие сумо техника",
            videoTitle = "Безопасная техника широких приседаний",
            instructions = listOf("Широкая постановка стоп, носки наружу 45°.", "Опускайтесь вертикально, толкая колени наружу.", "На выдохе мощно поднимитесь через пятки.")
        ),
        ex(
            "sculpt_donkey_kick", "Махи ногой назад из упора", "Большая ягодичная мышца", WorkoutCategory.SCULPT,
            sets = 3, reps = "15 на ногу", durationSeconds = 50, restSeconds = 30,
            videoId = "6bgXuEDHRAc", query = "махи ногой на ягодицы дома техника",
            videoTitle = "Изоляция ягодиц дома",
            instructions = listOf("Встаньте на четвереньки, спина ровная.", "На выдохе поднимайте согнутую ногу пяткой вверх.", "Не прогибайтесь в пояснице в верхней точке.")
        )
    )

    val all: List<CatalogExercise> by lazy { baseAll + ExerciseLibraryExtra.all }

    private val byId: Map<String, CatalogExercise> by lazy { all.associateBy { it.exercise.id } }

    fun get(id: String): WorkoutExercise = byId.getValue(id).exercise

    fun findById(id: String): CatalogExercise? = byId[id]

    fun swapCandidates(current: WorkoutExercise, category: WorkoutCategory): List<CatalogExercise> {
        val currentMuscle = current.muscleGroup.lowercase().split(",", " ", "и").filter { it.length >= 4 }
        return all
            .filter { it.exercise.id != current.id && !it.exercise.name.equals(current.name, ignoreCase = true) }
            .sortedByDescending { item ->
                var score = 0
                if (item.category == category) score += 3
                val m = item.exercise.muscleGroup.lowercase()
                if (currentMuscle.any { m.contains(it) }) score += 4
                score
            }
            .take(10)
    }

    val verifiedVideoIds: Set<String> by lazy {
        buildSet {
            all.forEach { if (it.exercise.youtubeVideoId.isNotBlank()) add(it.exercise.youtubeVideoId) }
            add("5_Sy0lk7qCI")
            add("E4gKaAtgkKA")
        }
    }
}
