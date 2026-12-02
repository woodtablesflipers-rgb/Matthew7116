package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AthleteProfile
import com.example.data.ChatMessage
import com.example.data.WorkoutTemplate
import com.example.ui.AiPlanUiState
import com.example.ui.StrideViewModel
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.VoltLime
import kotlin.math.roundToInt

@Composable
fun AiCoachScreen(
    profile: AthleteProfile,
    chatMessages: List<ChatMessage>,
    isChatStreaming: Boolean,
    coachError: String?,
    aiPlanState: AiPlanUiState,
    onSendChatMessage: (String) -> Unit,
    onGenerateWorkoutPlan: (String, Int) -> Unit,
    onStartGeneratedWorkout: (WorkoutTemplate) -> Unit,
    onOpenMembershipPass: () -> Unit,
    onDismissCoachError: () -> Unit
) {
    var selectedMode by remember { mutableIntStateOf(0) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            // Coach Header
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_coach_emblem),
                        contentDescription = "StrideCoach AI emblem",
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "StrideCoach AI",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "16+ Coaching • Context-aware from your runs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = if (profile.hasProAccess) VoltLime else ElectricCyan.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = if (profile.hasProAccess) "PRO" else "${profile.aiPlansUsedToday}/${StrideViewModel.FREE_AI_PLAN_LIMIT} PLANS",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (profile.hasProAccess) ObsidianBg else ElectricCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedMode,
                containerColor = ObsidianBg,
                contentColor = VoltLime,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Tab(
                    selected = selectedMode == 0,
                    onClick = { selectedMode = 0 },
                    text = { Text("Coach Chat") },
                    modifier = Modifier.testTag("coach_chat_tab")
                )
                Tab(
                    selected = selectedMode == 1,
                    onClick = { selectedMode = 1 },
                    text = { Text("Workout Builder") },
                    modifier = Modifier.testTag("coach_builder_tab")
                )
            }

            if (selectedMode == 0) {
                CoachChatPane(
                    messages = chatMessages,
                    isStreaming = isChatStreaming,
                    coachError = coachError,
                    onSend = onSendChatMessage,
                    onDismissError = onDismissCoachError,
                    modifier = Modifier.weight(1f)
                )
            } else {
                AiWorkoutBuilderPane(
                    profile = profile,
                    aiPlanState = aiPlanState,
                    onGenerate = onGenerateWorkoutPlan,
                    onStartWorkout = onStartGeneratedWorkout,
                    onOpenMembershipPass = onOpenMembershipPass,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoachChatPane(
    messages: List<ChatMessage>,
    isStreaming: Boolean,
    coachError: String?,
    onSend: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val quickPrompts = listOf(
        "Improve my 1-mile pace safely",
        "15-min pre-run dynamic warm-up",
        "Strength session for runners",
        "Post-run hydration & recovery"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatBubble(msg = msg)
            }
        }

        if (coachError != null) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = coachError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = onDismissError) {
                        Text("Dismiss")
                    }
                }
            }
        }

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickPrompts.forEach { suggestion ->
                AssistChip(
                    onClick = { if (!isStreaming) onSend(suggestion) },
                    label = { Text(suggestion, style = MaterialTheme.typography.bodyMedium) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask your AI coach...") },
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("coach_chat_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val toSend = inputText
                    inputText = ""
                    onSend(toSend)
                },
                enabled = inputText.isNotBlank() && !isStreaming,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = VoltLime,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("send_coach_message_button")
            ) {
                if (isStreaming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = ObsidianBg
                    )
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send to AI Coach")
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(msg: ChatMessage) {
    val isUser = msg.isFromUser
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isUser) VoltLime else ObsidianSurfaceElevated,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = msg.text.ifBlank { "Thinking..." },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isUser) ObsidianBg else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiWorkoutBuilderPane(
    profile: AthleteProfile,
    aiPlanState: AiPlanUiState,
    onGenerate: (String, Int) -> Unit,
    onStartWorkout: (WorkoutTemplate) -> Unit,
    onOpenMembershipPass: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusOptions = listOf(
        "Explosive Runner Legs",
        "Upper Body Push & Pull",
        "20-Min Track HIIT",
        "Core & Hip Mobility",
        "Full Body Athletic Conditioning"
    )
    var selectedFocus by remember { mutableStateOf(focusOptions.first()) }
    var customNote by remember { mutableStateOf("") }
    var durationSlider by remember { mutableFloatStateOf(30f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Build a Structured 16+ Workout",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            focusOptions.forEach { focus ->
                FilterChip(
                    selected = selectedFocus == focus,
                    onClick = { selectedFocus = focus },
                    label = { Text(focus) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VoltLime,
                        selectedLabelColor = ObsidianBg
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
        }

        OutlinedTextField(
            value = customNote,
            onValueChange = { if (it.length <= 140) customNote = it },
            label = { Text("Equipment or focus note (optional)") },
            placeholder = { Text("Bodyweight only, focus on ankle stability") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceElevated),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Target Duration",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${durationSlider.roundToInt()} min",
                        style = MaterialTheme.typography.labelLarge,
                        color = VoltLime
                    )
                }
                Slider(
                    value = durationSlider,
                    onValueChange = { durationSlider = it },
                    valueRange = 15f..60f,
                    colors = SliderDefaults.colors(
                        thumbColor = VoltLime,
                        activeTrackColor = VoltLime
                    )
                )
            }
        }

        Button(
            onClick = {
                val prompt = if (customNote.isBlank()) selectedFocus else "$selectedFocus ($customNote)"
                onGenerate(prompt, durationSlider.roundToInt())
            },
            enabled = aiPlanState !is AiPlanUiState.Loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("generate_ai_workout_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (aiPlanState is AiPlanUiState.Loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.5.dp,
                    color = ObsidianBg
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Designing Workout...")
            } else {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate AI Workout", fontWeight = FontWeight.Bold)
            }
        }

        when (aiPlanState) {
            is AiPlanUiState.Idle -> {}
            is AiPlanUiState.Loading -> {}
            is AiPlanUiState.Error -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = aiPlanState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        if (!profile.hasProAccess) {
                            Button(
                                onClick = onOpenMembershipPass,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.WorkspacePremium, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Unlock Pro Pass ($5.99/mo)")
                            }
                        }
                    }
                }
            }
            is AiPlanUiState.Success -> {
                val plan = aiPlanState.plan
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = plan.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = VoltLime,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${plan.durationMinutes} min",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricCyan
                            )
                        }

                        plan.exercises.forEach { ex ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianSurfaceElevated)
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FitnessCenter,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(ex.name, style = MaterialTheme.typography.titleMedium)
                                        Text(ex.setsReps, style = MaterialTheme.typography.labelMedium, color = VoltLime)
                                    }
                                    Text(
                                        text = ex.focusTip,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { onStartWorkout(plan) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("start_generated_ai_workout_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start & Log This Workout", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
