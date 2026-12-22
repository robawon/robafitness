package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.getLocalDebugTokenForRegistration
import com.example.data.AiChatSession
import com.example.data.AiMessage
import com.example.ui.components.EstimateBanner
import com.example.ui.components.PillBadge
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCoachScreen(
    messages: List<AiMessage>,
    activeSessionId: String,
    streamingReply: String?,
    isLoading: Boolean,
    errorMessage: String?,
    canRetry: Boolean = false,
    onSendMessage: (String) -> Unit,
    onRetryLastMessage: () -> Unit = {},
    onNewChat: () -> Unit = {},
    onSelectSession: (String) -> Unit = {},
    onDeleteSession: (String) -> Unit = {},
    onClearChat: () -> Unit = {},
    onDismissError: () -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
    var tokenCopied by remember { mutableStateOf(false) }

    val sortedAll = remember(messages) {
        messages.sortedWith(compareBy({ it.createdAt?.seconds ?: 0L }, { it.createdAt?.nanoseconds ?: 0 }))
    }

    val sessions = remember(sortedAll) {
        sortedAll
            .groupBy { it.sessionId.ifBlank { "legacy" } }
            .map { (sid, msgs) ->
                val firstUser = msgs.firstOrNull { it.role == "USER" }?.content?.trim().orEmpty()
                val lastMsg = msgs.last()
                val title = when {
                    sid == "legacy" && firstUser.isBlank() -> "Previous Conversation"
                    firstUser.isNotBlank() -> firstUser.lineSequence().first().take(48)
                    else -> "Coach Conversation"
                }
                AiChatSession(
                    sessionId = sid,
                    title = title,
                    preview = lastMsg.content.replace('\n', ' ').trim().take(100),
                    messageCount = msgs.size,
                    lastUpdatedSeconds = lastMsg.createdAt?.seconds ?: 0L,
                    lastUpdatedNanos = lastMsg.createdAt?.nanoseconds ?: 0
                )
            }
            .sortedWith(compareByDescending<AiChatSession> { it.lastUpdatedSeconds }.thenByDescending { it.lastUpdatedNanos })
    }

    val activeMessages = remember(sortedAll, activeSessionId) {
        sortedAll.filter { it.sessionId.ifBlank { "legacy" } == activeSessionId }
    }
    val activeSessionTitle = remember(sessions, activeSessionId) {
        sessions.firstOrNull { it.sessionId == activeSessionId }?.title
    }
    val listState = rememberLazyListState()

    val quickPrompts = listOf(
        "Build me a 4-day workout plan",
        "High-protein affordable Ethiopian meals",
        "I missed 2 workouts — adapt my week",
        "Explain proper squat form",
        "How should I recover after leg day?"
    )

    val dispatchInput = {
        val toSend = input.trim()
        if (toSend.isNotEmpty() && !isLoading) {
            input = ""
            onSendMessage(toSend)
        }
    }

    LaunchedEffect(activeSessionId, activeMessages.size, streamingReply) {
        val totalItems = activeMessages.size + if (streamingReply != null) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Session control bar: current thread + History + New Chat
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeSessionTitle ?: "New Conversation",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (activeSessionTitle == null) "Fresh session • auto-saved to history" else "${activeMessages.size} ${if (activeMessages.size == 1) "message" else "messages"} in history",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showHistorySheet = true },
                    modifier = Modifier.testTag("coach_history_btn")
                ) {
                    if (sessions.isNotEmpty()) {
                        BadgedBox(
                            badge = {
                                Badge {
                                    Text(if (sessions.size > 99) "99+" else sessions.size.toString())
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "View chat history"
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "View chat history"
                        )
                    }
                }
                IconButton(
                    onClick = onNewChat,
                    enabled = !isLoading && (activeMessages.isNotEmpty() || errorMessage != null),
                    modifier = Modifier.testTag("coach_new_chat_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddComment,
                        contentDescription = "Start new conversation",
                        tint = if (!isLoading && activeMessages.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        EstimateBanner(
            text = "RobaCoach uses Gemini AI for fitness guidance only — not medical diagnosis.",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickPrompts) { prompt ->
                FilterChip(
                    selected = false,
                    onClick = { onSendMessage(prompt) },
                    enabled = !isLoading,
                    label = { Text(prompt, maxLines = 1) }
                )
            }
        }

        if (errorMessage != null) {
            val isAppCheckError = remember(errorMessage) {
                val lower = errorMessage.lowercase()
                "app check" in lower || "attestation" in lower || "403" in lower
            }
            val localDebugToken = remember(errorMessage, isAppCheckError) {
                if (isAppCheckError) getLocalDebugTokenForRegistration(context) else null
            }

            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (localDebugToken != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "To activate AI Coach on this phone, register this device's debug token in Firebase Console → App Check → Apps → com.aistudio.robafitness.rbtfvn → Manage debug tokens, then tap Retry:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SelectionContainer(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = localDebugToken,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("App Check debug token", localDebugToken))
                                        tokenCopied = true
                                    },
                                    modifier = Modifier.testTag("copy_debug_token_btn")
                                ) {
                                    Icon(
                                        imageVector = if (tokenCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (tokenCopied) "Copied" else "Copy")
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (canRetry) {
                            TextButton(
                                onClick = {
                                    tokenCopied = false
                                    onRetryLastMessage()
                                },
                                enabled = !isLoading,
                                modifier = Modifier.testTag("coach_retry_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Retry")
                            }
                        }
                        TextButton(onClick = {
                            tokenCopied = false
                            onDismissError()
                        }) { Text("Dismiss") }
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (activeMessages.isEmpty() && streamingReply == null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Meet RobaCoach", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Every visit starts a fresh conversation. Ask me anything about workouts, exercise form, recovery, or affordable local meal plans — your chats are saved automatically in History.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (sessions.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                TextButton(
                                    onClick = { showHistorySheet = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("coach_open_history_inline_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.History,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Browse ${sessions.size} past ${if (sessions.size == 1) "chat" else "chats"}"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(activeMessages, key = { it.id.ifBlank { "${it.role}_${it.hashCode()}" } }) { msg ->
                CoachBubble(isUser = msg.role == "USER", text = msg.content)
            }

            if (streamingReply != null) {
                item(key = "streaming_bubble") {
                    if (streamingReply.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("RobaCoach is thinking...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else {
                        CoachBubble(isUser = false, text = streamingReply)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask RobaCoach...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("coach_input_field"),
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { dispatchInput() })
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = dispatchInput,
                enabled = !isLoading && input.isNotBlank(),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("coach_send_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message")
            }
        }
    }

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Chat History",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${sessions.size} saved ${if (sessions.size == 1) "conversation" else "conversations"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (sessions.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    onClearChat()
                                    showHistorySheet = false
                                },
                                enabled = !isLoading,
                                modifier = Modifier.testTag("coach_clear_all_btn")
                            ) {
                                Text("Clear All", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Button(
                            onClick = {
                                onNewChat()
                                showHistorySheet = false
                            },
                            enabled = !isLoading,
                            modifier = Modifier.testTag("history_new_chat_btn")
                        ) {
                            Icon(Icons.Rounded.AddComment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New")
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))

                if (sessions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "No past conversations yet",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Every chat you start is automatically saved here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(sessions, key = { it.sessionId }) { session ->
                            val isActive = session.sessionId == activeSessionId
                            HistorySessionRow(
                                session = session,
                                isActive = isActive,
                                isLoading = isLoading,
                                onSelect = {
                                    onSelectSession(session.sessionId)
                                    showHistorySheet = false
                                },
                                onDelete = { onDeleteSession(session.sessionId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySessionRow(
    session: AiChatSession,
    isActive: Boolean,
    isLoading: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val timeLabel = remember(session.lastUpdatedSeconds) {
        if (session.lastUpdatedSeconds <= 0L) "Just now"
        else {
            val fmt = SimpleDateFormat("MMM d • HH:mm", Locale.getDefault())
            fmt.format(Date(session.lastUpdatedSeconds * 1000L))
        }
    }

    Surface(
        onClick = onSelect,
        enabled = !isLoading,
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_session_${session.sessionId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isActive) {
                        PillBadge("Open", MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = session.preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "$timeLabel • ${session.messageCount} ${if (session.messageCount == 1) "msg" else "msgs"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onDelete,
                enabled = !isLoading,
                modifier = Modifier.testTag("delete_session_${session.sessionId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete conversation",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CoachBubble(isUser: Boolean, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(14.dp)
            )
        }
    }
}
