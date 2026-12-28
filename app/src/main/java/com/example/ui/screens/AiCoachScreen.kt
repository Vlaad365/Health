package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.TagChipWrapRow
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.MonoTitleLarge
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageNutrition
import com.example.ui.viewmodel.AiChatMessage
import com.example.ui.viewmodel.AiChatRole
import com.example.ui.viewmodel.AiReportState
import com.example.ui.viewmodel.AiResponseMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext

@Volatile
private var cachedAiBannerBitmap: ImageBitmap? = null

private val ChatHeaderShape20 = RoundedCornerShape(20.dp)
private val ChatEmptyShape22 = RoundedCornerShape(22.dp)
private val ChatBadgeShape10 = RoundedCornerShape(10.dp)
private val ChatBtnShape14 = RoundedCornerShape(14.dp)
private val ChatInputShape18 = RoundedCornerShape(18.dp)
private val ChatErrorShape16 = RoundedCornerShape(16.dp)
private val UserBubbleShape = RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
private val AssistantBubbleShape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
private val ReportCardShape26 = RoundedCornerShape(26.dp)
private val ReportCardShape24 = RoundedCornerShape(24.dp)
private val ReportErrorShape20 = RoundedCornerShape(20.dp)
private val ReportBtnShape16 = RoundedCornerShape(16.dp)
private val ReportChipBadgeShape14 = RoundedCornerShape(14.dp)

private enum class AiTabMode(val label: String) {
    CHAT("Чат Gemini"),
    REPORT("ИИ-Отчёт")
}

@Composable
fun AiCoachScreen(
    reportState: AiReportState,
    activeRole: AiChatRole,
    responseMode: AiResponseMode,
    messagesByRole: Map<AiChatRole, List<AiChatMessage>>,
    streamingRole: AiChatRole?,
    streamingReply: String?,
    chatError: String?,
    healthSnapshot: String,
    onSelectRole: (AiChatRole) -> Unit,
    onSelectResponseMode: (AiResponseMode) -> Unit,
    onGenerateReport: (topic: String, snapshot: String) -> Unit,
    onSendQuestion: (question: String, snapshot: String) -> Unit,
    onClearChat: () -> Unit,
    chatListState: LazyListState = rememberLazyListState(),
    reportListState: LazyListState = rememberLazyListState(),
    rolesRowState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    var tabMode by rememberSaveable { mutableStateOf(AiTabMode.CHAT) }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Segmented Switcher: Chat vs 7-Day Report
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_mode_switcher")
            ) {
                AiTabMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = tabMode == mode,
                        onClick = { tabMode = mode },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = AiTabMode.entries.size
                        ),
                        icon = {
                            SegmentedButtonDefaults.Icon(active = tabMode == mode) {
                                Icon(
                                    imageVector = if (mode == AiTabMode.CHAT) {
                                        Icons.AutoMirrored.Filled.Chat
                                    } else {
                                        Icons.Filled.Assessment
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        modifier = Modifier.testTag(
                            if (mode == AiTabMode.CHAT) "ai_mode_chat" else "ai_mode_report"
                        )
                    ) {
                        Text(mode.label, maxLines = 1)
                    }
                }
            }
        }

        when (tabMode) {
            AiTabMode.CHAT -> {
                val activeMessages = messagesByRole[activeRole].orEmpty()
                val activeStreaming = if (streamingRole == activeRole) streamingReply else null
                val isBusy = streamingRole != null

                GeminiChatPane(
                    activeRole = activeRole,
                    responseMode = responseMode,
                    messages = activeMessages,
                    streamingReply = activeStreaming,
                    isSendingLocked = isBusy,
                    chatError = chatError,
                    healthSnapshot = healthSnapshot,
                    onSelectRole = onSelectRole,
                    onSelectResponseMode = onSelectResponseMode,
                    onSendQuestion = onSendQuestion,
                    onClearChat = onClearChat,
                    listState = chatListState,
                    rolesRowState = rolesRowState,
                    modifier = Modifier.weight(1f)
                )
            }

            AiTabMode.REPORT -> {
                AiReportPane(
                    reportState = reportState,
                    healthSnapshot = healthSnapshot,
                    onGenerateReport = onGenerateReport,
                    listState = reportListState,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun GeminiChatPane(
    activeRole: AiChatRole,
    responseMode: AiResponseMode,
    messages: List<AiChatMessage>,
    streamingReply: String?,
    isSendingLocked: Boolean,
    chatError: String?,
    healthSnapshot: String,
    onSelectRole: (AiChatRole) -> Unit,
    onSelectResponseMode: (AiResponseMode) -> Unit,
    onSendQuestion: (question: String, snapshot: String) -> Unit,
    onClearChat: () -> Unit,
    listState: LazyListState,
    rolesRowState: LazyListState,
    modifier: Modifier = Modifier
) {
    var questionText by remember { mutableStateOf("") }

    val totalScrollItems = 1 +
        (if (messages.isEmpty() && streamingReply == null) 1 else messages.size) +
        (if (streamingReply != null) 1 else 0) +
        (if (chatError != null) 1 else 0)

    LaunchedEffect(activeRole, messages.size) {
        if (totalScrollItems > 0 && messages.isNotEmpty() && !listState.isScrollInProgress) {
            listState.animateScrollToItem(totalScrollItems - 1)
        }
    }

    val latestStreamingReply by rememberUpdatedState(streamingReply)
    // Throttle streaming auto-scroll (~120ms) and yield immediately if the user drags/flings
    LaunchedEffect(streamingReply != null, totalScrollItems) {
        if (latestStreamingReply == null || totalScrollItems <= 0) return@LaunchedEffect
        snapshotFlow { latestStreamingReply?.length ?: 0 }
            .conflate()
            .collect {
                if (!listState.isScrollInProgress) {
                    val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    if (lastVisible >= totalScrollItems - 3) {
                        listState.scrollToItem(totalScrollItems - 1)
                    }
                }
                delay(120L)
            }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Role Selector Strip
        LazyRow(
            state = rolesRowState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(
                items = AiChatRole.entries,
                key = { it.name },
                contentType = { "role_chip" }
            ) { role ->
                val selected = role == activeRole
                val roleAccent = roleAccentColor(role)
                FilterChip(
                    selected = selected,
                    onClick = { onSelectRole(role) },
                    leadingIcon = {
                        Icon(
                            imageVector = roleIcon(role),
                            contentDescription = null,
                            tint = if (selected) roleAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = { Text(role.shortTitle) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = roleAccent.copy(alpha = 0.14f),
                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.testTag("chat_role_${role.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Scrollable Message Thread
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Active Role Context Card + Deep/Fast Toggle + Clear Button
            item(key = "role_header", contentType = "role_header") {
                val accent = roleAccentColor(activeRole)
                Surface(
                    shape = ChatHeaderShape20,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = roleIcon(activeRole),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeRole.fullTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = activeRole.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (messages.isNotEmpty() || streamingReply != null) {
                                IconButton(
                                    onClick = onClearChat,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("clear_chat_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteSweep,
                                        contentDescription = "Очистить историю чата"
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = ChatBadgeShape10,
                                color = SageContainer
                            ) {
                                Text(
                                    text = "Контекст здоровья подключён",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SageNutrition,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            val isDeep = responseMode == AiResponseMode.DEEP
                            FilterChip(
                                selected = isDeep,
                                onClick = {
                                    onSelectResponseMode(if (isDeep) AiResponseMode.FAST else AiResponseMode.DEEP)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Psychology,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = responseMode.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.14f),
                                    selectedLabelColor = accent
                                ),
                                modifier = Modifier.testTag("response_mode_deep")
                            )
                        }
                    }
                }
            }

            // Empty State with Quick Prompts
            if (messages.isEmpty() && streamingReply == null) {
                item(key = "chat_empty_prompts", contentType = "empty_prompts") {
                    Surface(
                        shape = ChatEmptyShape22,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Быстрый старт диалога",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Задайте любой вопрос или выберите готовую тему — Gemini уже видит ваши актуальные записи из облака.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                activeRole.starterPrompts.forEachIndexed { idx, starter ->
                                    OutlinedButton(
                                        onClick = {
                                            if (!isSendingLocked) {
                                                onSendQuestion(starter, healthSnapshot)
                                            }
                                        },
                                        enabled = !isSendingLocked,
                                        shape = ChatBtnShape14,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("starter_prompt_$idx")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                tint = roleAccentColor(activeRole),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = starter,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Message Thread Bubbles
            items(
                items = messages,
                key = { it.id },
                contentType = { if (it.isUser) "user_bubble" else "ai_bubble" }
            ) { msg ->
                ChatMessageBubble(message = msg)
            }

            // Live Streaming Reply Bubble
            if (streamingReply != null) {
                item(key = "streaming_bubble", contentType = "streaming_bubble") {
                    val accent = roleAccentColor(activeRole)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Surface(
                            shape = AssistantBubbleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(0.92f)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 1.8.dp,
                                        color = accent
                                    )
                                    Text(
                                        text = "${activeRole.shortTitle} печатает...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                }
                                Text(
                                    text = streamingReply.ifBlank { "Изучаю показатели здоровья..." },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            // Transparent Error Banner
            if (chatError != null) {
                item(key = "chat_error", contentType = "error_banner") {
                    Surface(
                        shape = ChatErrorShape16,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = chatError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // Pinned Bottom Input Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val placeholderText = when (activeRole) {
                        AiChatRole.THERAPIST -> "Спросите терапевта..."
                        AiChatRole.NUTRITION_FITNESS -> "Спросите нутрициолога..."
                        AiChatRole.SLEEP_STRESS -> "Задайте вопрос о сне и стрессе..."
                        AiChatRole.PHARMACIST -> "Спросите фармацевта..."
                    }
                    OutlinedTextField(
                        value = questionText,
                        onValueChange = { questionText = it },
                        placeholder = { Text(placeholderText) },
                        shape = ChatInputShape18,
                        maxLines = 4,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_chat_input")
                    )
                    val canSend = questionText.isNotBlank() && !isSendingLocked
                    IconButton(
                        onClick = {
                            val q = questionText
                            questionText = ""
                            onSendQuestion(q, healthSnapshot)
                        },
                        enabled = canSend,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSend) MintPrimary else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .testTag("ai_chat_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Отправить сообщение",
                            tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(message: AiChatMessage) {
    val accent = roleAccentColor(message.role)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = if (message.isUser) UserBubbleShape else AssistantBubbleShape,
            color = if (message.isUser) MintContainer else MaterialTheme.colorScheme.surface,
            border = if (message.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(if (message.isUser) 0.86f else 0.94f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (message.isUser) "Вы" else message.role.fullTitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (message.isUser) OnMintContainer else accent
                    )
                    if (!message.isUser && !message.modelLabel.isNullOrBlank()) {
                        Text(
                            text = message.modelLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (message.isUser) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnMintContainer
                    )
                } else {
                    SelectionContainer {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

private val REPORT_TOPICS = listOf(
    "Общий баланс здоровья",
    "Сон и энергия",
    "Питание и вода",
    "Активность и восстановление"
)

@Composable
private fun AiReportPane(
    reportState: AiReportState,
    healthSnapshot: String,
    onGenerateReport: (topic: String, snapshot: String) -> Unit,
    listState: LazyListState,
    modifier: Modifier = Modifier
) {
    val topics = REPORT_TOPICS
    var selectedTopic by remember { mutableStateOf(topics.first()) }
    val context = LocalContext.current
    val bannerBitmap by produceState<ImageBitmap?>(initialValue = cachedAiBannerBitmap, context) {
        if (value == null) {
            val decoded = withContext(Dispatchers.IO) {
                cachedAiBannerBitmap ?: run {
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = 2
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    BitmapFactory.decodeResource(
                        context.resources,
                        R.drawable.img_ai_banner_1796909953074,
                        opts
                    )?.asImageBitmap()?.also { cachedAiBannerBitmap = it }
                }
            }
            value = decoded
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "ai_report_hero", contentType = "report_hero") {
            Card(
                shape = ReportCardShape26,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    Box {
                        val bmp = bannerBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = "ИИ-Аналитика здоровья",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp)
                                    .background(MintContainer)
                            )
                        }
                        Surface(
                            shape = ReportChipBadgeShape14,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ИИ-Аналитик здоровья", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Выберите фокус анализа — ИИ изучит ваши реальные данные из облака за последние 7 дней.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TagChipWrapRow(horizontalSpacing = 8.dp, verticalSpacing = 4.dp) {
                            topics.forEach { t ->
                                FilterChip(
                                    selected = selectedTopic == t,
                                    onClick = { selectedTopic = t },
                                    label = { Text(t) }
                                )
                            }
                        }
                        Button(
                            onClick = { onGenerateReport(selectedTopic, healthSnapshot) },
                            enabled = reportState !is AiReportState.Loading,
                            shape = ReportBtnShape16,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("generate_ai_report_button")
                        ) {
                            if (reportState is AiReportState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Анализирую показатели...")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Сформировать персональный отчёт")
                            }
                        }
                    }
                }
            }
        }

        when (reportState) {
            is AiReportState.Idle -> Unit
            is AiReportState.Loading -> Unit
            is AiReportState.Error -> {
                item(key = "ai_report_error", contentType = "error_banner") {
                    Surface(
                        shape = ReportErrorShape20,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Не удалось получить ИИ-отчёт",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                reportState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            OutlinedButton(onClick = { onGenerateReport(selectedTopic, healthSnapshot) }) {
                                Text("Повторить")
                            }
                        }
                    }
                }
            }
            is AiReportState.Success -> {
                val r = reportState.report
                item(key = "ai_report_success", contentType = "report_body") {
                    Card(
                        shape = ReportCardShape24,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(54.dp).clip(CircleShape).background(MintContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${r.overallScore}",
                                        style = MonoTitleLarge,
                                        color = MintPrimary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.headline, style = MaterialTheme.typography.titleMedium)
                                    Text(reportState.topic, style = MaterialTheme.typography.labelSmall, color = MintPrimary)
                                }
                            }
                            Text(r.summary, style = MaterialTheme.typography.bodyMedium)

                            if (r.strengths.isNotEmpty()) {
                                Text("Сильные стороны", style = MaterialTheme.typography.titleSmall)
                                r.strengths.forEach { s ->
                                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SageNutrition, modifier = Modifier.size(18.dp))
                                        Text(s, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            if (r.watchOuts.isNotEmpty()) {
                                Text("Зоны внимания", style = MaterialTheme.typography.titleSmall)
                                r.watchOuts.forEach { w ->
                                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AmberMedication, modifier = Modifier.size(18.dp))
                                        Text(w, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            if (r.recommendations.isNotEmpty()) {
                                Text("План действий на сегодня", style = MaterialTheme.typography.titleSmall)
                                r.recommendations.forEach { rec ->
                                    val badgeColor = when (rec.priority) {
                                        "HIGH" -> CoralContainer
                                        "LOW" -> SageContainer
                                        else -> AmberContainer
                                    }
                                    val badgeTextColor = when (rec.priority) {
                                        "HIGH" -> CoralSecondary
                                        "LOW" -> SageNutrition
                                        else -> OnAmberContainer
                                    }
                                    Surface(
                                        shape = ReportBtnShape16,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(rec.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                                Surface(shape = ChatBadgeShape10, color = badgeColor) {
                                                    Text(
                                                        rec.category,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = badgeTextColor,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Text(rec.action, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }

                            Text(
                                text = r.disclaimer,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun roleIcon(role: AiChatRole): ImageVector = when (role) {
    AiChatRole.THERAPIST -> Icons.Filled.Favorite
    AiChatRole.NUTRITION_FITNESS -> Icons.Filled.Restaurant
    AiChatRole.SLEEP_STRESS -> Icons.Filled.Bedtime
    AiChatRole.PHARMACIST -> Icons.Filled.Medication
}

private fun roleAccentColor(role: AiChatRole): Color = when (role) {
    AiChatRole.THERAPIST -> CoralSecondary
    AiChatRole.NUTRITION_FITNESS -> SageNutrition
    AiChatRole.SLEEP_STRESS -> LavenderTertiary
    AiChatRole.PHARMACIST -> AmberMedication
}
