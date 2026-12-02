package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AthleteProfile
import com.example.data.ExperienceLevel
import com.example.data.FitnessGoal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EnergyCoral
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.VoltLime
import kotlin.math.roundToInt

@Composable
fun MembershipPassScreen(
    profile: AthleteProfile,
    isGuestMode: Boolean,
    onActivateProPass: () -> Unit,
    onCancelProPass: () -> Unit,
    onUpdateGoals: (String, FitnessGoal, ExperienceLevel, Double) -> Unit,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit
) {
    var showSubscribeDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showEditGoalsDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                DigitalMembershipPassCard(profile = profile)
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "StrideCoach Pro Pass",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Monthly 16+ All-Access Membership",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$5.99",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = VoltLime
                                )
                                Text(
                                    text = "/ month",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        PassPerkRow("Unlimited AI Coach workout plans & split breakdowns")
                        PassPerkRow("Custom weekly mile pacing feedback saved to every run")
                        PassPerkRow("Digital Member Pass ID for club & track check-in")
                        PassPerkRow("Cancel anytime with zero lock-in fees")

                        Spacer(modifier = Modifier.height(4.dp))

                        if (profile.hasProAccess) {
                            OutlinedButton(
                                onClick = { showCancelDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("cancel_pro_pass_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, EnergyCoral.copy(alpha = 0.6f))
                            ) {
                                Text("Manage / Cancel Pro Pass", color = EnergyCoral)
                            }
                        } else {
                            Button(
                                onClick = { showSubscribeDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("activate_pro_pass_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Filled.WorkspacePremium, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Activate Pro Pass • $5.99 / mo",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceElevated)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Athlete Profile & Settings",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Focus: ${profile.goalEnum.label} • Level: ${profile.levelEnum.label} • Weekly Target: ${profile.weeklyMileGoal.toInt()} mi",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showEditGoalsDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("edit_goals_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Goals")
                            }
                            if (isGuestMode) {
                                Button(
                                    onClick = onSignInWithGoogle,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("guest_sign_in_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCyan,
                                        contentColor = ObsidianBg
                                    )
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cloud Sync")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onSignOut,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sign_out_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sign Out")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }

        if (showSubscribeDialog) {
            AlertDialog(
                onDismissRequest = { showSubscribeDialog = false },
                title = { Text("Activate Pro Pass ($5.99/mo)") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Plan: StrideCoach Pro Monthly Membership",
                            style = MaterialTheme.typography.titleMedium,
                            color = VoltLime
                        )
                        Text(
                            text = "Rate: $5.99 USD / month (renews monthly until cancelled). Unlocks unlimited AI Coach workout builder plans and full Pro Pass badge status.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Note: Membership state syncs to your cloud profile immediately; connect your Google Play Console subscription SKU to process live Play Store billing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showSubscribeDialog = false
                            onActivateProPass()
                        },
                        modifier = Modifier.testTag("confirm_activate_pro_button")
                    ) {
                        Text("Activate $5.99/mo Pass")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSubscribeDialog = false }) {
                        Text("Not Now")
                    }
                }
            )
        }

        if (showCancelDialog) {
            AlertDialog(
                onDismissRequest = { showCancelDialog = false },
                title = { Text("Cancel Pro Pass?") },
                text = {
                    Text("Cancelling ends your $5.99/month Pro Pass renewal and switches your digital pass back to the Free Athlete tier.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showCancelDialog = false
                            onCancelProPass()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EnergyCoral)
                    ) {
                        Text("Confirm Cancel")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCancelDialog = false }) {
                        Text("Keep Pro Pass")
                    }
                }
            )
        }

        if (showEditGoalsDialog) {
            EditGoalsDialog(
                profile = profile,
                onDismiss = { showEditGoalsDialog = false },
                onSave = { name, goal, level, miles ->
                    showEditGoalsDialog = false
                    onUpdateGoals(name, goal, level, miles)
                }
            )
        }
    }
}

@Composable
private fun DigitalMembershipPassCard(profile: AthleteProfile) {
    val isPro = profile.hasProAccess
    val cardBrush = if (isPro) {
        Brush.linearGradient(
            colors = listOf(Color(0xFF1A2510), Color(0xFF131D29), Color(0xFF0E2B33))
        )
    } else {
        Brush.linearGradient(
            colors = listOf(Color(0xFF151C26), Color(0xFF1B2432))
        )
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, if (isPro) VoltLime else MaterialTheme.colorScheme.outline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = (if (isPro) VoltLime else ElectricCyan).copy(alpha = 0.08f),
                    radius = size.width * 0.45f,
                    center = Offset(size.width * 0.88f, size.height * 0.18f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isPro) VoltLime else ElectricCyan.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = "Membership Pass Emblem",
                                tint = if (isPro) ObsidianBg else ElectricCyan
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "STRIDECOACH PASS",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isPro) VoltLime else ElectricCyan
                            )
                            Text(
                                text = if (isPro) "PRO MEMBER • $5.99/MO" else "FREE ATHLETE TIER",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        color = if (isPro) MintSuccess.copy(alpha = 0.18f) else ObsidianSurfaceElevated,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = if (isPro) MintSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "16+",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPro) MintSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "PASS ID: ${profile.membershipPassCode}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isPro) VoltLime else ElectricCyan
                    )
                }

                // Scannable style member barcode bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianBg.copy(alpha = 0.7f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = "Member check-in pass code",
                            tint = if (isPro) VoltLime else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isPro) "ACTIVE ACCESS" else "UPGRADE TO UNLOCK",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPro) MintSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isPro) "Billed at $5.99 / month" else "Upgrade for $5.99 / month",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    PassBarcodeStripes(
                        seed = profile.membershipPassCode,
                        accent = if (isPro) VoltLime else Color(0xFF4F5D73)
                    )
                }
            }
        }
    }
}

@Composable
private fun PassBarcodeStripes(seed: String, accent: Color) {
    Canvas(modifier = Modifier.size(width = 64.dp, height = 28.dp)) {
        val count = 12
        val step = size.width / count
        for (i in 0 until count) {
            val charCode = seed.getOrElse(i % seed.length.coerceAtLeast(1)) { 'S' }.code
            val widthFactor = if ((charCode + i) % 3 == 0) 0.65f else 0.35f
            drawRect(
                color = accent,
                topLeft = Offset(i * step, 0f),
                size = Size(step * widthFactor, size.height)
            )
        }
    }
}

@Composable
private fun PassPerkRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = VoltLime,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditGoalsDialog(
    profile: AthleteProfile,
    onDismiss: () -> Unit,
    onSave: (String, FitnessGoal, ExperienceLevel, Double) -> Unit
) {
    var name by remember { mutableStateOf(profile.displayName) }
    var goal by remember { mutableStateOf(profile.goalEnum) }
    var level by remember { mutableStateOf(profile.levelEnum) }
    var miles by remember { mutableFloatStateOf(profile.weeklyMileGoal.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Training Goals") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text("Athlete Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FitnessGoal.entries.forEach { option ->
                        FilterChip(
                            selected = goal == option,
                            onClick = { goal = option },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VoltLime,
                                selectedLabelColor = ObsidianBg
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExperienceLevel.entries.forEach { option ->
                        FilterChip(
                            selected = level == option,
                            onClick = { level = option },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = ObsidianBg
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text("Weekly Mile Target: ${miles.roundToInt()} mi/wk")
                Slider(
                    value = miles,
                    onValueChange = { miles = it },
                    valueRange = 3f..50f,
                    colors = SliderDefaults.colors(thumbColor = VoltLime, activeTrackColor = VoltLime)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, goal, level, miles.roundToInt().toDouble()) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
