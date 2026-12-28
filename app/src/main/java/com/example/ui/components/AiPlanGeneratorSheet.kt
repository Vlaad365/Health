package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutDifficulty
import com.example.data.model.WorkoutPlan
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintPrimary
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiPlanGeneratorSheet(
    generationState: UiState<WorkoutPlan>?,
    onGenerate: (
        category: WorkoutCategory,
        difficulty: WorkoutDifficulty,
        durationMinutes: Int,
        equipment: String,
        wishes: String,
        exerciseCountRange: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by rememberSaveable { mutableStateOf(WorkoutCategory.HOME.name) }
    var selectedDifficulty by rememberSaveable { mutableStateOf(WorkoutDifficulty.BEGINNER.name) }
    var selectedDuration by rememberSaveable { mutableIntStateOf(25) }
    var selectedCountRange by rememberSaveable { mutableStateOf("6–10") }
    var selectedEquipment by rememberSaveable { mutableStateOf("Без инвентаря") }
    var wishes by rememberSaveable { mutableStateOf("") }

    val durations = listOf(5, 10, 15, 25, 40, 60)
    val countRanges = listOf("4–6" to "Короткий (4–6 упр.)", "6–10" to "Полный (6–10 упр.)")
    val equipmentOptions = listOf("Без инвентаря", "Коврик / ролл", "Гантели / резинки", "Полный зал")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Персональный AI-план", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Gemini учтёт ваш сон, пульс, давление, стресс, шаги и фазу цикла",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть")
                }
            }

            Text("Направление", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WorkoutCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat.name,
                        onClick = { selectedCategory = cat.name },
                        label = { Text(cat.shortLabelRu) },
                        modifier = Modifier.testTag("gen_cat_${cat.name.lowercase()}")
                    )
                }
            }

            Text("Уровень подготовки", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WorkoutDifficulty.entries.forEach { diff ->
                    FilterChip(
                        selected = selectedDifficulty == diff.name,
                        onClick = { selectedDifficulty = diff.name },
                        label = { Text(diff.labelRu) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gen_diff_${diff.name.lowercase()}")
                    )
                }
            }

            Text("Длительность", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                durations.forEach { mins ->
                    FilterChip(
                        selected = selectedDuration == mins,
                        onClick = { selectedDuration = mins },
                        label = { Text("$mins мин") },
                        modifier = Modifier.testTag("gen_dur_$mins")
                    )
                }
            }

            Text("Размер комплекса", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                countRanges.forEach { (value, label) ->
                    FilterChip(
                        selected = selectedCountRange == value,
                        onClick = { selectedCountRange = value },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gen_count_$value")
                    )
                }
            }

            Text("Инвентарь", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                equipmentOptions.forEach { eq ->
                    FilterChip(
                        selected = selectedEquipment == eq,
                        onClick = { selectedEquipment = eq },
                        label = { Text(eq) }
                    )
                }
            }

            OutlinedTextField(
                value = wishes,
                onValueChange = { wishes = it.take(160) },
                label = { Text("Пожелания или ограничения (необязательно)") },
                placeholder = { Text("Например: беречь колени, без прыжков, упор на спину") },
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gen_wishes_input")
            )

            if (generationState is UiState.Error) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = generationState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (generationState is UiState.Loading) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = LavenderContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = LavenderTertiary
                        )
                        Text(
                            "AI-Тренер подбирает упражнения, видео-разборы и безопасный темп...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onGenerate(
                        WorkoutCategory.fromRaw(selectedCategory),
                        WorkoutDifficulty.fromRaw(selectedDifficulty),
                        selectedDuration,
                        selectedEquipment,
                        wishes.trim(),
                        selectedCountRange
                    )
                },
                enabled = generationState !is UiState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = MintPrimary),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_generate_plan_btn")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (generationState is UiState.Loading) "Создаём план..." else "Сгенерировать тренировку")
            }
        }
    }
}
