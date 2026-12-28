package com.example.data.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.example.data.model.ExerciseAiBreakdown
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutDifficulty
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutPlan
import com.example.data.model.WorkoutSession
import com.example.data.model.WorkoutSessionReview
import com.example.data.trainer.ExerciseLibrary
import com.example.data.trainer.WorkoutCatalog
import com.example.ui.viewmodel.AiChatRole
import com.example.ui.viewmodel.AiResponseMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

data class HealthAiRecommendation(
    val category: String,
    val title: String,
    val action: String,
    val priority: String
)

data class HealthAiReport(
    val overallScore: Int,
    val headline: String,
    val summary: String,
    val strengths: List<String>,
    val watchOuts: List<String>,
    val recommendations: List<HealthAiRecommendation>,
    val disclaimer: String
)

data class ChatReplyResult(
    val text: String,
    val modelLabel: String
)

private const val TAG = "AiAdvisorRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MODEL_HYDROGEN = "gemini-4-hydrogen"
private const val MODEL_FLASH_LITE = "gemini-3.5-flash-lite"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiAdvisorRepository {

    private val reportSchema = Schema.obj(
        properties = mapOf(
            "overallScore" to Schema.integer(description = "Wellness balance score from 0 to 100"),
            "headline" to Schema.string(description = "Short uplifting Russian summary headline"),
            "summary" to Schema.string(description = "2-3 sentence holistic analysis in Russian referencing real metrics"),
            "strengths" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 positive patterns observed in the user's metrics"
            ),
            "watchOuts" to Schema.array(
                items = Schema.string(),
                description = "1 to 3 gentle areas needing attention"
            ),
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.string(description = "Module name in Russian (Сон, Вода, Активность, Питание, Баланс, Показатели)"),
                        "title" to Schema.string(description = "Short action title in Russian"),
                        "action" to Schema.string(description = "Specific practical step for today in Russian"),
                        "priority" to Schema.enumeration(listOf("HIGH", "MEDIUM", "LOW"))
                    )
                ),
                description = "3 to 4 concrete actionable recommendations"
            ),
            "disclaimer" to Schema.string(description = "Brief reminder in Russian that recommendations are informational and not a medical diagnosis")
        )
    )

    private val reportSystemPrompt = content {
        text(
            "Ты — внимательный и научно грамотный ИИ-аналитик персонального благополучия в приложении «Здоровье». " +
                "Отвечай исключительно на русском языке. Анализируй предоставленные реальные метрики пользователя " +
                "(активность, сон и его фазы/эффективность, вода, питание и микронутриенты, лекарства, пульс/пульс покоя/давление/SpO2/температура/ЧД/глюкоза/HRV/VO2 max, " +
                "состав тела/ИМТ/WHR, анализы крови и отклонения от нормы, энергия/фокус/боль/кофеин/привычки, настроение/стресс, цикл). " +
                "Находи практические взаимосвязи между показателями. Не ставь медицинских диагнозов и при отклонениях в анализах, " +
                "тревожных симптомах или высоком давлении мягко рекомендуй обратиться к врачу."
        )
    }

    private fun systemInstructionFor(role: AiChatRole): Content {
        val baseSafety = "Отвечай исключительно на русском языке, структурно и по делу, опираясь на переданные реальные показатели пользователя. " +
            "Помни всю историю диалога. Не ставь медицинских диагнозов и не назначай рецептурные препараты; при тревожных симптомах, боли, отклонениях анализов или опасном давлении рекомендуй обратиться к врачу."
        val roleDirective = when (role) {
            AiChatRole.THERAPIST ->
                "Твоя роль — внимательный терапевт-аналитик приложения «Здоровье». " +
                    "Сопоставляй пульс покоя, давление, SpO2, температуру, глюкозу, HRV, VO2 max, ИМТ/WHR, состав тела, анализы крови, сон, активность, симптомы, боль и цикл, помогая пользователю понять общую картину самочувствия и подготовиться к приёму врача."
            AiChatRole.NUTRITION_FITNESS ->
                "Твоя роль — персональный нутрициолог и тренер по движению. " +
                    "Анализируй калории, баланс БЖУ, микронутриенты (клетчатка, сахар, натрий, насыщенные жиры, омега-3), норму воды, кофеин, состав тела, шаги, тренировки и давай конкретные, выполнимые советы без жёстких диет."
            AiChatRole.SLEEP_STRESS ->
                "Твоя роль — специалист по сну, ментальному здоровью и восстановлению. " +
                    "Помогай улучшать гигиену и эффективность сна (глубокий/REM/лёгкий сон, засыпание, дневной сон), анализируй влияние кофеина, экранов, прогулок, HRV, энергии/усталости и стресса."
            AiChatRole.PHARMACIST ->
                "Твоя роль — аккуратный фармацевт-консультант. " +
                    "Помогай упорядочить расписание приёма лекарств и витаминов пользователя, учитывай анализы и самочувствие только справочно, напоминай про общие правила приёма (до/после еды, интервалы, вода) и предупреждай о необходимости уточнять совместимость и дозировки у лечащего врача."
        }
        return content {
            text("$roleDirective $baseSafety")
        }
    }

    private fun reportConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = reportSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryReportModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_HYDROGEN,
            generationConfig = reportConfig(ThinkingLevel.LOW),
            systemInstruction = reportSystemPrompt
        )
    }

    private val fallbackReportModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH_LITE,
            generationConfig = reportConfig(ThinkingLevel.MINIMAL),
            systemInstruction = reportSystemPrompt
        )
    }

    private val deepChatModels: Map<AiChatRole, GenerativeModel> by lazy {
        AiChatRole.entries.associateWith { role ->
            Firebase.ai.generativeModel(
                modelName = MODEL_HYDROGEN,
                generationConfig = chatConfig(ThinkingLevel.LOW),
                systemInstruction = systemInstructionFor(role)
            )
        }
    }

    private val fastChatModels: Map<AiChatRole, GenerativeModel> by lazy {
        AiChatRole.entries.associateWith { role ->
            Firebase.ai.generativeModel(
                modelName = MODEL_FLASH_LITE,
                generationConfig = chatConfig(ThinkingLevel.MINIMAL),
                systemInstruction = systemInstructionFor(role)
            )
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (model: GenerativeModel, usedFallback: Boolean) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, false) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, true) }
    }

    suspend fun generateHealthReport(
        focusTopic: String,
        healthSnapshotPrompt: String
    ): HealthAiReport {
        val fullPrompt = "Тема анализа: $focusTopic\n\nАктуальная сводка данных пользователя:\n$healthSnapshotPrompt"
        val jsonString = runWithFallback(
            primary = primaryReportModel,
            fallback = fallbackReportModel
        ) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Модель вернула пустой ответ.")
        }

        val json = JSONObject(stripJsonFences(jsonString))
        val strengthsArr = json.optJSONArray("strengths")
        val strengths = buildList {
            if (strengthsArr != null) {
                for (i in 0 until strengthsArr.length()) {
                    add(strengthsArr.getString(i))
                }
            }
        }
        val watchOutsArr = json.optJSONArray("watchOuts")
        val watchOuts = buildList {
            if (watchOutsArr != null) {
                for (i in 0 until watchOutsArr.length()) {
                    add(watchOutsArr.getString(i))
                }
            }
        }
        val recsArr = json.optJSONArray("recommendations")
        val recs = buildList {
            if (recsArr != null) {
                for (i in 0 until recsArr.length()) {
                    val obj = recsArr.getJSONObject(i)
                    add(
                        HealthAiRecommendation(
                            category = obj.optString("category", "Здоровье"),
                            title = obj.optString("title", "Рекомендация"),
                            action = obj.optString("action", ""),
                            priority = obj.optString("priority", "MEDIUM")
                        )
                    )
                }
            }
        }

        return HealthAiReport(
            overallScore = json.optInt("overallScore", 75).coerceIn(0, 100),
            headline = json.optString("headline", "Анализ состояния здоровья"),
            summary = json.optString("summary", ""),
            strengths = strengths,
            watchOuts = watchOuts,
            recommendations = recs,
            disclaimer = json.optString(
                "disclaimer",
                "Рекомендации носят информационный характер и не заменяют консультацию врача."
            )
        )
    }

    suspend fun streamRoleChat(
        role: AiChatRole,
        responseMode: AiResponseMode,
        history: List<Content>,
        promptWithContext: String,
        onChunk: (String) -> Unit
    ): ChatReplyResult {
        val fastModel = fastChatModels.getValue(role)

        if (responseMode == AiResponseMode.FAST) {
            val reply = withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = fastModel.startChat(history = history)
                val accumulated = StringBuilder()
                chat.sendMessageStream(promptWithContext).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
            return ChatReplyResult(text = reply, modelLabel = MODEL_FLASH_LITE)
        }

        val deepModel = deepChatModels.getValue(role)
        return runWithFallback(
            primary = deepModel,
            fallback = fastModel
        ) { model, usedFallback ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(promptWithContext).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            ChatReplyResult(
                text = accumulated.toString(),
                modelLabel = if (usedFallback) MODEL_FLASH_LITE else MODEL_HYDROGEN
            )
        }
    }

    // -------------------------------------------------------------------------
    // AI Trainer: Personalized Workout Plan & Deep Exercise Technique Breakdown
    // -------------------------------------------------------------------------

    private val trainerPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy Russian workout plan title"),
            "category" to Schema.enumeration(
                listOf(
                    "HOME", "GYM", "STRETCH", "CARDIO", "LFK", "YOGA_PILATES", "WARMUP", "SCULPT",
                    "DANCE", "BANDS", "KETTLEBELL", "CALISTHENICS", "RUN_WALK", "BREATH_ANTI"
                )
            ),
            "difficulty" to Schema.enumeration(listOf("BEGINNER", "INTERMEDIATE", "ADVANCED")),
            "durationMinutes" to Schema.integer(description = "Total estimated minutes (10-90)"),
            "estimatedCalories" to Schema.integer(description = "Estimated calories burned (40-900)"),
            "equipment" to Schema.string(description = "Equipment summary in Russian"),
            "aiRationale" to Schema.string(description = "Why this workout fits the user's real health metrics today (2-3 sentences in Russian)"),
            "safetyNotes" to Schema.string(description = "Personalized safety tips referencing pulse, BP, sleep, stress, or cycle in Russian"),
            "exercises" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Exercise name in Russian"),
                        "muscleGroup" to Schema.string(description = "Target muscle group in Russian"),
                        "sets" to Schema.integer(description = "Number of sets (1-6)"),
                        "reps" to Schema.string(description = "Reps or time label in Russian, e.g. '12' or '40 сек'"),
                        "durationSeconds" to Schema.integer(description = "Timer duration for one set in seconds (20-240)"),
                        "restSeconds" to Schema.integer(description = "Rest between sets in seconds (15-90)"),
                        "youtubeVideoId" to Schema.string(description = "Exact 11-char videoId ONLY from the provided verified list, or empty string if none matches well"),
                        "youtubeSearchQuery" to Schema.string(description = "Clean Russian YouTube search query for this exercise technique"),
                        "videoTitle" to Schema.string(description = "Short Russian video title"),
                        "instructions" to Schema.array(
                            items = Schema.string(),
                            description = "3 to 4 crisp step-by-step execution cues in Russian"
                        ),
                        "breathingCue" to Schema.string(description = "Short breathing guidance in Russian"),
                        "commonMistakes" to Schema.array(
                            items = Schema.string(),
                            description = "2 to 3 common mistakes to avoid in Russian"
                        ),
                        "easierOption" to Schema.string(description = "Easier regression in Russian"),
                        "harderOption" to Schema.string(description = "Harder progression in Russian"),
                        "safetyNote" to Schema.string(description = "Short joint/health safety tip in Russian")
                    )
                ),
                description = "4 to 10 structured exercises for the workout"
            )
        )
    )

    private val trainerSystemPrompt = content {
        text(
            "Ты — сертифицированный AI-Тренер и специалист по ЛФК и восстановлению в приложении «Здоровье». " +
                "Отвечай исключительно на русском языке. Составляй безопасные, реалистичные и сбалансированные тренировки, " +
                "обязательно учитывая реальные показатели здоровья пользователя (сон и фазы/эффективность, пульс покоя, давление, SpO2, HRV, VO2 max, глюкоза, " +
                "состав тела/ИМТ, боль/усталость/энергия, стресс, шаги, отклонения в анализах и цикл). " +
                "КРИТИЧЕСКИ ВАЖНО: никогда не выдумывай YouTube videoId — используй только переданные проверенные ID или оставляй строку пустой, " +
                "всегда заполняя точный русский поисковый запрос youtubeSearchQuery."
        )
    }

    private fun trainerPlanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = trainerPlanSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryTrainerPlanModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_HYDROGEN,
            generationConfig = trainerPlanConfig(ThinkingLevel.LOW),
            systemInstruction = trainerSystemPrompt
        )
    }

    private val fallbackTrainerPlanModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH_LITE,
            generationConfig = trainerPlanConfig(ThinkingLevel.MINIMAL),
            systemInstruction = trainerSystemPrompt
        )
    }

    private val breakdownSchema = Schema.obj(
        properties = mapOf(
            "exerciseName" to Schema.string(description = "Exercise name in Russian"),
            "setupSteps" to Schema.array(items = Schema.string(), description = "2 to 3 starting position cues in Russian"),
            "executionSteps" to Schema.array(items = Schema.string(), description = "3 to 5 detailed biomechanical movement steps in Russian"),
            "breathing" to Schema.string(description = "Exact breathing pattern and tempo in Russian"),
            "targetMuscles" to Schema.array(items = Schema.string(), description = "3 to 5 primary and stabilizer muscles in Russian"),
            "commonMistakes" to Schema.array(items = Schema.string(), description = "3 to 4 mistakes and how to fix them in Russian"),
            "easierVariant" to Schema.string(description = "Safe simplified variation in Russian"),
            "harderVariant" to Schema.string(description = "Progression variation in Russian"),
            "personalizedSafety" to Schema.string(description = "Safety recommendation adapted to user's health snapshot in Russian"),
            "youtubeSearchQuery" to Schema.string(description = "Precise Russian YouTube search query for video tutorial")
        )
    )

    private fun breakdownConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = breakdownSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryBreakdownModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_HYDROGEN,
            generationConfig = breakdownConfig(ThinkingLevel.LOW),
            systemInstruction = trainerSystemPrompt
        )
    }

    private val fallbackBreakdownModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH_LITE,
            generationConfig = breakdownConfig(ThinkingLevel.MINIMAL),
            systemInstruction = trainerSystemPrompt
        )
    }

    private fun JSONArray?.toStringList(): List<String> = buildList {
        if (this@toStringList != null) {
            for (i in 0 until length()) {
                val item = optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private val validVideoIds: Set<String> get() = ExerciseLibrary.verifiedVideoIds

    suspend fun generateWorkoutPlan(
        category: WorkoutCategory,
        difficulty: WorkoutDifficulty,
        durationMinutes: Int,
        equipment: String,
        wishes: String,
        healthSnapshotPrompt: String,
        exerciseCountRange: String = "6–10"
    ): WorkoutPlan {
        val prompt = buildString {
            appendLine("Составь персональный план тренировки на сегодня:")
            appendLine("- Направление: ${category.labelRu} (${category.name})")
            appendLine("- Уровень сложности: ${difficulty.labelRu} (${difficulty.name})")
            appendLine("- Целевая длительность: $durationMinutes мин")
            appendLine("- Количество упражнений: $exerciseCountRange")
            appendLine("- Доступный инвентарь: $equipment")
            if (wishes.isNotBlank()) {
                appendLine("- Пожелания и ограничения пользователя: $wishes")
            }
            appendLine()
            appendLine("Актуальные показатели здоровья пользователя:")
            appendLine(healthSnapshotPrompt)
            appendLine()
            appendLine(WorkoutCatalog.verifiedVideoMenuForPrompt())
            appendLine("Дай ровно $exerciseCountRange упражнений в логичном порядке (разминка/активация → основа → финиш/заминка).")
        }

        val jsonString = runWithFallback(
            primary = primaryTrainerPlanModel,
            fallback = fallbackTrainerPlanModel
        ) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("ИИ-Тренер вернул пустой ответ. Попробуйте ещё раз.")
        }

        val json = JSONObject(stripJsonFences(jsonString))
        val exercisesArr = json.optJSONArray("exercises")
        val parsedExercises = buildList {
            if (exercisesArr != null) {
                for (i in 0 until exercisesArr.length()) {
                    val obj = exercisesArr.getJSONObject(i)
                    val rawVideoId = obj.optString("youtubeVideoId", "").trim()
                    val safeVideoId = if (rawVideoId in validVideoIds) rawVideoId else ""
                    val exName = obj.optString("name", "Упражнение ${i + 1}").trim()
                    add(
                        WorkoutExercise(
                            id = "ai_ex_${System.currentTimeMillis()}_${i + 1}",
                            name = exName,
                            muscleGroup = obj.optString("muscleGroup", category.shortLabelRu),
                            sets = obj.optLong("sets", 3L).coerceIn(1L, 8L),
                            reps = obj.optString("reps", "12").ifBlank { "12" },
                            durationSeconds = obj.optLong("durationSeconds", 45L).coerceIn(15L, 300L),
                            restSeconds = obj.optLong("restSeconds", 30L).coerceIn(10L, 120L),
                            youtubeVideoId = safeVideoId,
                            youtubeSearchQuery = obj.optString("youtubeSearchQuery", "$exName техника выполнения").trim(),
                            videoTitle = obj.optString("videoTitle", "Видео-разбор: $exName").trim(),
                            instructions = obj.optJSONArray("instructions").toStringList(),
                            breathingCue = obj.optString("breathingCue", "Ровное дыхание без задержки"),
                            commonMistakes = obj.optJSONArray("commonMistakes").toStringList(),
                            easierOption = obj.optString("easierOption", "Снизьте темп или амплитуду"),
                            harderOption = obj.optString("harderOption", "Добавьте паузу 2 секунды"),
                            safetyNote = obj.optString("safetyNote", "Останавливайтесь при острой боли.")
                        )
                    )
                }
            }
        }

        if (parsedExercises.isEmpty()) {
            throw IllegalStateException("Не удалось сформировать список упражнений. Повторите попытку.")
        }

        return WorkoutPlan(
            title = json.optString("title", "${category.labelRu} • ${durationMinutes} мин").trim().take(120),
            category = WorkoutCategory.fromRaw(json.optString("category", category.name)).name,
            difficulty = WorkoutDifficulty.fromRaw(json.optString("difficulty", difficulty.name)).name,
            durationMinutes = json.optLong("durationMinutes", durationMinutes.toLong()).coerceIn(5L, 180L),
            estimatedCalories = json.optLong("estimatedCalories", 160L).coerceIn(20L, 2000L),
            equipment = json.optString("equipment", equipment).trim().take(120),
            aiRationale = json.optString("aiRationale", "").trim().take(1000).ifEmpty { null },
            safetyNotes = json.optString("safetyNotes", "").trim().take(600).ifEmpty { null },
            source = "AI",
            exercises = parsedExercises,
            completedCount = 0L
        )
    }

    suspend fun generateExerciseBreakdown(
        exercise: WorkoutExercise,
        categoryLabel: String,
        healthSnapshotPrompt: String
    ): ExerciseAiBreakdown {
        val prompt = buildString {
            appendLine("Сделай глубокий, понятный и практичный разбор техники упражнения:")
            appendLine("- Упражнение: ${exercise.name}")
            appendLine("- Направление: $categoryLabel")
            appendLine("- Группа мышц: ${exercise.muscleGroup}")
            appendLine("- Формат: ${exercise.sets} × ${exercise.reps}")
            appendLine()
            appendLine("Показатели здоровья пользователя (учти в блоке безопасности):")
            appendLine(healthSnapshotPrompt)
        }

        val jsonString = runWithFallback(
            primary = primaryBreakdownModel,
            fallback = fallbackBreakdownModel
        ) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Модель вернула пустой разбор техники.")
        }

        val json = JSONObject(stripJsonFences(jsonString))
        return ExerciseAiBreakdown(
            exerciseName = json.optString("exerciseName", exercise.name),
            setupSteps = json.optJSONArray("setupSteps").toStringList(),
            executionSteps = json.optJSONArray("executionSteps").toStringList(),
            breathing = json.optString("breathing", exercise.breathingCue),
            targetMuscles = json.optJSONArray("targetMuscles").toStringList(),
            commonMistakes = json.optJSONArray("commonMistakes").toStringList(),
            easierVariant = json.optString("easierVariant", exercise.easierOption),
            harderVariant = json.optString("harderVariant", exercise.harderOption),
            personalizedSafety = json.optString("personalizedSafety", exercise.safetyNote),
            youtubeSearchQuery = json.optString("youtubeSearchQuery", exercise.youtubeSearchQuery.ifBlank { "${exercise.name} техника выполнения" })
        )
    }

    private val postWorkoutReviewSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short motivating Russian headline (3-6 words)"),
            "summary" to Schema.string(description = "2-3 sentence objective coaching review in Russian referencing duration, sets, feeling, PRs, and user metrics"),
            "recoveryTip" to Schema.string(description = "Concrete recovery tip (stretching, sleep, mobility, shower) in Russian"),
            "nutritionTip" to Schema.string(description = "Practical post-workout hydration/protein tip in Russian"),
            "tomorrowPlanId" to Schema.string(description = "Exact ID of ONE recommended workout for tomorrow strictly from the provided list"),
            "tomorrowPlanTitle" to Schema.string(description = "Title of that tomorrow workout in Russian"),
            "tomorrowRationale" to Schema.string(description = "Why this workout is ideal for tomorrow in Russian (1-2 sentences)")
        )
    )

    private val primaryReviewModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_HYDROGEN,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = postWorkoutReviewSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = trainerSystemPrompt
        )
    }

    private val fallbackReviewModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH_LITE,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = postWorkoutReviewSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = trainerSystemPrompt
        )
    }

    suspend fun generatePostWorkoutReview(
        session: WorkoutSession,
        healthSnapshotPrompt: String
    ): WorkoutSessionReview {
        val candidatePlans = WorkoutCategory.entries.flatMap { cat ->
            WorkoutCatalog.presets.filter { it.resolvedCategory() == cat }.take(2)
        }
        val menuText = candidatePlans.joinToString("\n") {
            "- ${it.id} : ${it.title} (${it.resolvedCategory().shortLabelRu}, ${it.durationMinutes} мин, ${it.resolvedDifficulty().labelRu})"
        }
        val prompt = buildString {
            appendLine("Пользователь только что завершил тренировку. Сделай живой, точный AI-разбор и предложи план на завтра.")
            appendLine("- Программа: ${session.planTitle} (${session.resolvedCategory().labelRu})")
            appendLine("- Длительность: ${session.durationMinutes} мин, подходов: ${session.completedSets}, ~${session.caloriesBurned} ккал")
            appendLine("- Тоннаж: ${session.totalVolumeKg.toInt()} кг, новых рекордов (PR): ${session.prCount}")
            appendLine("- Оценка тяжести/самочувствия: ${session.feelingRating}/5")
            if (!session.note.isNullOrBlank()) appendLine("- Заметка: ${session.note}")
            appendLine()
            appendLine("Актуальный контекст здоровья:")
            appendLine(healthSnapshotPrompt)
            appendLine()
            appendLine("Выбери tomorrowPlanId СТРОГО из списка ниже:")
            appendLine(menuText)
        }

        val jsonString = runWithFallback(
            primary = primaryReviewModel,
            fallback = fallbackReviewModel
        ) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("ИИ-Тренер вернул пустой разбор тренировки.")
        }

        val json = JSONObject(stripJsonFences(jsonString))
        val rawTomorrowId = json.optString("tomorrowPlanId", "").trim()
        val matched = WorkoutCatalog.findPresetById(rawTomorrowId)
            ?: candidatePlans.firstOrNull { it.id == "preset_breath_stress_reset" }
            ?: WorkoutCatalog.presets.first()

        return WorkoutSessionReview(
            headline = json.optString("headline", "Отличная тренировка!").trim(),
            summary = json.optString("summary", "Вы уверенно выполнили план и укрепили привычку движения.").trim(),
            recoveryTip = json.optString("recoveryTip", "Сделайте 5 минут лёгкой растяжки и дайте мышцам отдохнуть.").trim(),
            nutritionTip = json.optString("nutritionTip", "Выпейте 300–400 мл воды и добавьте порцию белка.").trim(),
            tomorrowPlanId = matched.id,
            tomorrowPlanTitle = matched.title,
            tomorrowRationale = json.optString("tomorrowRationale", "Оптимальное восстановление и баланс нагрузки на завтра.").trim()
        )
    }

    private fun stripJsonFences(raw: String): String {
        val trimmed = raw.trim()
        val unfenced = if (trimmed.startsWith("```")) {
            trimmed
                .removePrefix("```json")
                .removePrefix("```JSON")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
        } else {
            trimmed
        }
        val firstBrace = unfenced.indexOf('{')
        val lastBrace = unfenced.lastIndexOf('}')
        return if (firstBrace >= 0 && lastBrace > firstBrace) {
            unfenced.substring(firstBrace, lastBrace + 1)
        } else {
            unfenced
        }
    }
}

