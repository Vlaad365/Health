package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AiAdvisorRepository
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "AiCoachVM"

class AiCoachViewModel(
    private val aiRepository: AiAdvisorRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _reportState = MutableStateFlow<AiReportState>(AiReportState.Idle)
    val reportState: StateFlow<AiReportState> = _reportState.asStateFlow()

    private val _activeRole = MutableStateFlow(AiChatRole.THERAPIST)
    val activeRole: StateFlow<AiChatRole> = _activeRole.asStateFlow()

    private val _responseMode = MutableStateFlow(AiResponseMode.DEEP)
    val responseMode: StateFlow<AiResponseMode> = _responseMode.asStateFlow()

    private val _messagesByRole = MutableStateFlow<Map<AiChatRole, List<AiChatMessage>>>(emptyMap())
    val messagesByRole: StateFlow<Map<AiChatRole, List<AiChatMessage>>> = _messagesByRole.asStateFlow()

    private val _streamingRole = MutableStateFlow<AiChatRole?>(null)
    val streamingRole: StateFlow<AiChatRole?> = _streamingRole.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val conversationHistories = mutableMapOf<AiChatRole, MutableList<Content>>()
    private val lastInjectedSnapshot = mutableMapOf<AiChatRole, String>()
    private var activeChatJob: Job? = null
    private var chatGeneration: Long = 0L

    fun selectRole(role: AiChatRole) {
        _activeRole.value = role
        _chatError.value = null
    }

    fun selectResponseMode(mode: AiResponseMode) {
        _responseMode.value = mode
    }

    fun generateReport(focusTopic: String, healthSnapshot: String) {
        viewModelScope.launch {
            _reportState.value = AiReportState.Loading
            try {
                val report = aiRepository.generateHealthReport(focusTopic, healthSnapshot)
                _reportState.value = AiReportState.Success(report, focusTopic)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI report generation timed out", e)
                _reportState.value = AiReportState.Error(
                    "ИИ-анализ занял слишком много времени. Проверьте сеть и попробуйте ещё раз."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI report generation failed for user $currentUserId", e)
                _reportState.value = AiReportState.Error(
                    e.localizedMessage ?: "Не удалось сформировать ИИ-отчёт."
                )
            }
        }
    }

    fun sendQuestion(question: String, healthSnapshot: String) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty() || _streamingRole.value != null) return

        val role = _activeRole.value
        val mode = _responseMode.value
        _chatError.value = null

        val userMsg = AiChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = cleanQuestion,
            role = role
        )
        val currentList = _messagesByRole.value[role].orEmpty()
        _messagesByRole.value = _messagesByRole.value + (role to (currentList + userMsg))
        _streamingRole.value = role
        _streamingReply.value = ""

        val roleHistory = conversationHistories.getOrPut(role) { mutableListOf() }
        val contextChanged = lastInjectedSnapshot[role] != healthSnapshot
        val promptWithContext = if (roleHistory.isEmpty() || contextChanged) {
            "Актуальный контекст показателей здоровья пользователя:\n$healthSnapshot\n\nСообщение пользователя: $cleanQuestion"
        } else {
            cleanQuestion
        }

        val gen = ++chatGeneration
        activeChatJob?.cancel()
        activeChatJob = viewModelScope.launch {
            try {
                var lastEmitTime = 0L
                val replyResult = aiRepository.streamRoleChat(
                    role = role,
                    responseMode = mode,
                    history = roleHistory.toList(),
                    promptWithContext = promptWithContext,
                    onChunk = { partial ->
                        val now = android.os.SystemClock.uptimeMillis()
                        if (gen == chatGeneration && (now - lastEmitTime >= 50L || lastEmitTime == 0L)) {
                            lastEmitTime = now
                            _streamingReply.value = partial
                        }
                    }
                )
                if (gen != chatGeneration) return@launch
                if (replyResult.text.isNotBlank()) {
                    lastInjectedSnapshot[role] = healthSnapshot
                    roleHistory.add(content("user") { text(promptWithContext) })
                    roleHistory.add(content("model") { text(replyResult.text) })

                    val updatedList = _messagesByRole.value[role].orEmpty()
                    _messagesByRole.value = _messagesByRole.value + (
                        role to (
                            updatedList + AiChatMessage(
                                id = "m_${System.currentTimeMillis()}",
                                isUser = false,
                                text = replyResult.text,
                                role = role,
                                modelLabel = replyResult.modelLabel
                            )
                        )
                    )
                } else {
                    _chatError.value = "ИИ вернул пустой ответ. Попробуйте переформулировать вопрос."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out for role $role", e)
                if (gen == chatGeneration) {
                    _chatError.value = "Время ожидания ответа истекло. Попробуйте ещё раз."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed for role $role", e)
                if (gen == chatGeneration) {
                    _chatError.value = e.localizedMessage ?: "Ошибка обращения к ИИ-помощнику."
                }
            } finally {
                if (gen == chatGeneration) {
                    _streamingReply.value = null
                    _streamingRole.value = null
                    activeChatJob = null
                }
            }
        }
    }

    fun clearActiveChat() {
        val role = _activeRole.value
        conversationHistories.remove(role)
        lastInjectedSnapshot.remove(role)
        _messagesByRole.value = _messagesByRole.value - role
        _chatError.value = null
        if (_streamingRole.value == role) {
            chatGeneration++
            activeChatJob?.cancel()
            activeChatJob = null
            _streamingReply.value = null
            _streamingRole.value = null
        }
    }

    override fun onCleared() {
        chatGeneration++
        activeChatJob?.cancel()
        super.onCleared()
    }
}
