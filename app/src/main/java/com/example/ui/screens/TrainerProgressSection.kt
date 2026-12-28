package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AchievementBadge
import com.example.data.model.ExerciseProgressRecord
import com.example.data.model.MuscleZone
import com.example.data.model.TrainerUserState
import com.example.data.model.WorkoutSession
import com.example.data.trainer.AchievementEngine
import com.example.data.trainer.MuscleReadinessInfo
import com.example.data.trainer.ProgressPeriod
import com.example.data.trainer.ProgressionEngine
import com.example.data.trainer.TrainerAnalyticsEngine
import com.example.ui.components.TagChipWrapRow
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintDark
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.MonoLabelLarge
import com.example.ui.theme.MonoLabelSmall
import com.example.ui.theme.MonoTitleMedium
import com.example.ui.theme.MonoTitleSmall
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageNutrition
import com.example.util.DateUtils

private val ProgressHeroShape24 = RoundedCornerShape(24.dp)
private val ProgressCardShape22 = RoundedCornerShape(22.dp)
private val ProgressSurfaceShape16 = RoundedCornerShape(16.dp)
private val ProgressRowShape14 = RoundedCornerShape(14.dp)
private val ProgressZoneShape10 = RoundedCornerShape(10.dp)
private val ProgressBarShape6 = RoundedCornerShape(6.dp)
private val ProgressBarShape5 = RoundedCornerShape(4.dp)
private val BODY_SIDE_LABELS = listOf("Спереди", "Сзади")
private val FRONT_ZONES = MuscleZone.entries.filter { it.showFront }
private val BACK_ZONES = MuscleZone.entries.filter { it.showBack }
private val HERO_GRADIENT_BRUSH = Brush.linearGradient(colors = listOf(MintDark, MintPrimary, LavenderTertiary))

/**
 * Fully virtualized Trainer Progress items emitted directly into the parent LazyColumn.
 * Preserves 100% of existing visuals while ensuring PR rows, achievements, muscle map,
 * level banner, and period stats are measured and recycled individually.
 */
fun LazyListScope.trainerProgressItems(
    trainerState: TrainerUserState,
    sessions: List<WorkoutSession>,
    todayKey: String,
    selectedPeriod: ProgressPeriod,
    onSelectPeriod: (ProgressPeriod) -> Unit,
    bodySide: Int,
    onSelectBodySide: (Int) -> Unit,
    selectedZone: MuscleZone,
    onSelectZone: (MuscleZone) -> Unit
) {
    val prList = trainerState.exerciseProgress.values
        .filter { it.bestWeightKg > 0.0 || it.bestReps > 0L }
        .sortedByDescending { it.lastDateKey }
        .take(12)

    item(key = "progress_level_hero", contentType = "progress_hero") {
        val levelInfo = remember(trainerState.totalXp) { TrainerAnalyticsEngine.computeLevel(trainerState.totalXp) }
        val effectiveStreak = remember(trainerState, todayKey) { TrainerAnalyticsEngine.computeEffectiveStreak(trainerState, todayKey) }
        val unlockedCount = remember(sessions, trainerState) {
            AchievementEngine.evaluateAll(sessions, trainerState).count { it.isUnlocked }
        }
        val totalBadges = remember(sessions, trainerState) {
            AchievementEngine.evaluateAll(sessions, trainerState).size
        }

        Card(
            shape = ProgressHeroShape24,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HERO_GRADIENT_BRUSH)
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Уровень ${levelInfo.level} • ${levelInfo.titleRu}",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${levelInfo.currentXp} / ${levelInfo.nextLevelXp} XP",
                                style = MonoLabelLarge,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        Surface(
                            shape = ProgressRowShape14,
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = AmberMedication, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "$effectiveStreak дн.",
                                    style = MonoLabelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { levelInfo.progressFraction },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.28f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(ProgressBarShape6)
                    )
                    Text(
                        text = "Лучшая серия: ${trainerState.bestStreak} дн. • Открыто наград: $unlockedCount / $totalBadges",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }

    item(key = "progress_period_summary", contentType = "progress_summary") {
        val summary = remember(sessions, selectedPeriod, todayKey) {
            TrainerAnalyticsEngine.summarizePeriod(sessions, selectedPeriod, todayKey)
        }
        Card(
            shape = ProgressCardShape22,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProgressPeriod.entries.forEach { p ->
                        FilterChip(
                            selected = selectedPeriod == p,
                            onClick = { onSelectPeriod(p) },
                            label = { Text(p.labelRu) },
                            modifier = Modifier.testTag("progress_period_${p.name.lowercase()}")
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniTile("Тренировки", "${summary.sessionsCount}", MintPrimary, MintContainer, Modifier.weight(1f))
                    StatMiniTile("Минуты", "${summary.totalMinutes}", LavenderTertiary, LavenderContainer, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniTile("Калории", "${summary.totalCalories}", CoralSecondary, CoralContainer, Modifier.weight(1f))
                    StatMiniTile("Тоннаж", "${summary.totalVolumeKg.toInt()} кг", SageNutrition, SageContainer, Modifier.weight(1f))
                }
            }
        }
    }

    item(key = "progress_muscle_heatmap", contentType = "progress_muscle_map") {
        val readiness = remember(sessions, todayKey) {
            TrainerAnalyticsEngine.computeMuscleReadiness(sessions, todayKey)
        }
        val visibleZones = if (bodySide == 0) FRONT_ZONES else BACK_ZONES

        Card(
            shape = ProgressCardShape22,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Карта восстановления мышц", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    BODY_SIDE_LABELS.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = bodySide == idx,
                            onClick = {
                                onSelectBodySide(idx)
                                onSelectZone(if (idx == 0) MuscleZone.CORE else MuscleZone.GLUTES)
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                        ) {
                            Text(label)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MuscleBodyCanvas(
                        isFront = bodySide == 0,
                        readiness = readiness,
                        selectedZone = selectedZone,
                        modifier = Modifier
                            .width(140.dp)
                            .height(250.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val activeInfo = readiness[selectedZone]
                        Surface(
                            shape = ProgressSurfaceShape16,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(selectedZone.labelRu, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Готовность: ${activeInfo?.recoveryPercent ?: 100}%",
                                    style = MonoLabelLarge,
                                    color = if ((activeInfo?.recoveryPercent ?: 100) >= 65) MintPrimary else CoralSecondary
                                )
                                Text(
                                    text = activeInfo?.statusRu ?: "Свежая",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                activeInfo?.lastTrainedDateKey?.let {
                                    Text(
                                        text = "Посл.: ${DateUtils.shortDateLabel(it)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        TagChipWrapRow(
                            horizontalSpacing = 6.dp,
                            verticalSpacing = 6.dp
                        ) {
                            visibleZones.forEach { zone ->
                                val isSel = zone == selectedZone
                                val pct = readiness[zone]?.recoveryPercent ?: 100
                                Surface(
                                    shape = ProgressZoneShape10,
                                    color = if (isSel) MintPrimary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(ProgressZoneShape10)
                                        .clickable { onSelectZone(zone) }
                                ) {
                                    Text(
                                        text = "${zone.labelRu} $pct%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Personal Records header + virtualized rows
    item(key = "progress_pr_header", contentType = "progress_card_header") {
        Surface(
            shape = ProgressCardShape22,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = SageNutrition)
                    Text("Личные рекорды (PR) и авто-прогрессия", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                if (prList.isEmpty()) {
                    Text(
                        "Завершите тренировку и укажите рабочий вес в зале или с гирями — здесь появятся ваши рекорды и рекомендации следующей нагрузки.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (prList.isNotEmpty()) {
        items(
            items = prList,
            key = { "pr_${it.exerciseId.ifBlank { it.exerciseName }}" },
            contentType = { "progress_pr_row" }
        ) { rec ->
            PersonalRecordRow(rec = rec)
        }
    }

    // Achievement Badges header + virtualized rows
    val badges = AchievementEngine.evaluateAll(sessions, trainerState)
    val unlockedBadgesCount = badges.count { it.isUnlocked }
    item(key = "progress_badges_header", contentType = "progress_card_header") {
        Surface(
            shape = ProgressCardShape22,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = AmberMedication)
                Text("Достижения ($unlockedBadgesCount/${badges.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }

    items(
        items = badges,
        key = { "badge_${it.id}" },
        contentType = { "progress_badge_row" }
    ) { badge ->
        AchievementBadgeRow(badge = badge)
    }
}

@Composable
private fun PersonalRecordRow(rec: ExerciseProgressRecord) {
    val nextText = remember(rec.suggestedWeightKg, rec.suggestedReps) {
        buildString {
            if (rec.suggestedWeightKg > 0.0) append("след.: ${ProgressionEngine.formatKg(rec.suggestedWeightKg)}")
            if (rec.suggestedReps > 0L) {
                if (isNotEmpty()) append(" • ")
                append("${rec.suggestedReps} повт.")
            }
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SageContainer.copy(alpha = 0.4f), ProgressRowShape14)
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(rec.exerciseName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (nextText.isNotEmpty()) {
                Text(nextText, style = MaterialTheme.typography.labelSmall, color = SageNutrition)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (rec.bestWeightKg > 0.0) ProgressionEngine.formatKg(rec.bestWeightKg)
                else "${rec.bestReps} повт.",
                style = MonoTitleSmall,
                color = MintPrimary
            )
            Text("рекорд", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AchievementBadgeRow(badge: AchievementBadge) {
    val lockedBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (badge.isUnlocked) AmberContainer.copy(alpha = 0.5f) else lockedBg, ProgressRowShape14)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (badge.isUnlocked) AmberMedication else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (badge.isUnlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                contentDescription = null,
                tint = if (badge.isUnlocked) OnAmberContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(badge.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "+${badge.xpReward} XP",
                    style = MonoLabelSmall,
                    color = if (badge.isUnlocked) OnAmberContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(badge.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(
                progress = { (badge.current.toFloat() / badge.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                color = if (badge.isUnlocked) AmberMedication else MintPrimary,
                trackColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(ProgressBarShape5)
            )
        }
    }
}

@Composable
private fun StatMiniTile(
    label: String,
    value: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = ProgressSurfaceShape16,
        color = container.copy(alpha = 0.5f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MonoTitleMedium,
                color = accent
            )
        }
    }
}

@Composable
private fun MuscleBodyCanvas(
    isFront: Boolean,
    readiness: Map<MuscleZone, MuscleReadinessInfo>,
    selectedZone: MuscleZone,
    modifier: Modifier = Modifier
) {
    val outlineColor = MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val cx = w / 2f

            fun zoneColor(zone: MuscleZone): Color {
                val fatigue = readiness[zone]?.fatigueRatio ?: 0f
                val base = lerp(MintPrimary, CoralSecondary, fatigue.coerceIn(0f, 1f))
                return if (zone == selectedZone) base else base.copy(alpha = 0.72f)
            }

            val headCenter = Offset(cx, h * 0.08f)
            val headR = w * 0.13f
            val shColor = zoneColor(MuscleZone.SHOULDERS)
            val shCorner = CornerRadius(18f, 18f)
            val chestCorner = CornerRadius(22f, 22f)
            val armCorner = CornerRadius(16f, 16f)
            val legCorner = CornerRadius(20f, 20f)
            val gluteCorner = CornerRadius(24f, 24f)
            val cColor = zoneColor(MuscleZone.CALVES)

            val chestColor = zoneColor(MuscleZone.CHEST)
            val coreColor = zoneColor(MuscleZone.CORE)
            val biColor = zoneColor(MuscleZone.BICEPS)
            val qColor = zoneColor(MuscleZone.QUADS)
            val backColor = zoneColor(MuscleZone.BACK)
            val triColor = zoneColor(MuscleZone.TRICEPS)
            val gluteColor = zoneColor(MuscleZone.GLUTES)
            val hamColor = zoneColor(MuscleZone.HAMSTRINGS)

            onDrawBehind {
                drawCircle(color = outlineColor, radius = headR, center = headCenter)
                drawRoundRect(shColor, Offset(w * 0.14f, h * 0.16f), Size(w * 0.16f, h * 0.09f), shCorner)
                drawRoundRect(shColor, Offset(w * 0.70f, h * 0.16f), Size(w * 0.16f, h * 0.09f), shCorner)

                if (isFront) {
                    drawRoundRect(chestColor, Offset(w * 0.31f, h * 0.17f), Size(w * 0.38f, h * 0.13f), chestCorner)
                    drawRoundRect(coreColor, Offset(w * 0.33f, h * 0.31f), Size(w * 0.34f, h * 0.18f), shCorner)
                    drawRoundRect(biColor, Offset(w * 0.12f, h * 0.26f), Size(w * 0.13f, h * 0.17f), armCorner)
                    drawRoundRect(biColor, Offset(w * 0.75f, h * 0.26f), Size(w * 0.13f, h * 0.17f), armCorner)
                    drawRoundRect(qColor, Offset(w * 0.28f, h * 0.51f), Size(w * 0.19f, h * 0.24f), legCorner)
                    drawRoundRect(qColor, Offset(w * 0.53f, h * 0.51f), Size(w * 0.19f, h * 0.24f), legCorner)
                } else {
                    drawRoundRect(backColor, Offset(w * 0.31f, h * 0.17f), Size(w * 0.38f, h * 0.24f), chestCorner)
                    drawRoundRect(triColor, Offset(w * 0.12f, h * 0.26f), Size(w * 0.13f, h * 0.17f), armCorner)
                    drawRoundRect(triColor, Offset(w * 0.75f, h * 0.26f), Size(w * 0.13f, h * 0.17f), armCorner)
                    drawRoundRect(gluteColor, Offset(w * 0.28f, h * 0.42f), Size(w * 0.44f, h * 0.11f), gluteCorner)
                    drawRoundRect(hamColor, Offset(w * 0.28f, h * 0.54f), Size(w * 0.19f, h * 0.21f), legCorner)
                    drawRoundRect(hamColor, Offset(w * 0.53f, h * 0.54f), Size(w * 0.19f, h * 0.21f), legCorner)
                }

                drawRoundRect(cColor, Offset(w * 0.30f, h * 0.77f), Size(w * 0.15f, h * 0.19f), shCorner)
                drawRoundRect(cColor, Offset(w * 0.55f, h * 0.77f), Size(w * 0.15f, h * 0.19f), shCorner)
            }
        }
    )
}
