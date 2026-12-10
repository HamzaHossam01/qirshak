package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.SavingsGoalEntity
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.goal.GoalDelayCalculator
import com.qirshak.app.domain.goal.GoalPaceStatus
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.theme.LocalQirshakColors
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsGoalsScreen(
    goals: List<SavingsGoalEntity>,
    prefs: UserPreferences,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onAddGoal: (
        title: String,
        targetMinor: Long,
        initialSavedMinor: Long,
        deadlineDays: Int?,
        monthlyContributionMinor: Long,
        isPrimary: Boolean,
    ) -> Unit,
    onContribute: (SavingsGoalEntity, Long) -> Unit,
    onSetPrimary: (Long) -> Unit = {},
    onDeleteGoal: (SavingsGoalEntity) -> Unit,
    onBack: () -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var contributeTarget by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    val qirshakColors = LocalQirshakColors.current

    fun maskOrAmount(minor: Long): String =
        if (prefs.isPrivacyMaskEnabled) "••••"
        else NumberFormatter.formatMinorAmount(minor, "EGP", prefs.useArabicDigits)

    val totalSaved = goals.sumOf { it.savedAmountMinor }
    val totalTarget = goals.sumOf { it.targetAmountMinor }

    Scaffold(
        modifier = Modifier.testTag("savings_goals_screen"),
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_savings_goals)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("savings_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("add_savings_goal_btn"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "إضافة هدف توفير")
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when {
                isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp),
                        )
                    }
                }

                errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Savings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "إجمالي المدخر في الأهداف",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                        Text(
                                            text = "${maskOrAmount(totalSaved)} من ${maskOrAmount(totalTarget)}",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                    Button(
                                        onClick = { showAddDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text("هدف جديد")
                                    }
                                }
                            }
                        }

                        if (goals.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "مفيش أهداف توفير لسه",
                                    subtitle = "حدد هدفك الجاي (طوارئ، سفر، لابتوب، فرح...) وتابع تقدمه وأثر مصاريفك عليه.",
                                )
                            }
                        } else {
                            items(goals, key = { it.id }) { goal ->
                                val paceInfo = remember(goal, prefs.useArabicDigits, prefs.isPrivacyMaskEnabled) {
                                    GoalDelayCalculator.evaluateGoalPace(
                                        goal = goal,
                                        useArabicDigits = prefs.useArabicDigits,
                                        isPrivacyMasked = prefs.isPrivacyMaskEnabled,
                                    )
                                }
                                val reached = paceInfo.paceStatus == GoalPaceStatus.REACHED

                                Card(
                                    modifier = Modifier.testTag("savings_goal_card_${goal.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = goal.title,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                    if (goal.isPrimary) {
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = MaterialTheme.colorScheme.primaryContainer,
                                                        ) {
                                                            Text(
                                                                text = stringResource(R.string.goal_primary_badge),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                                goal.deadlineMillis?.let { dl ->
                                                    val date = java.time.Instant.ofEpochMilli(dl)
                                                        .atZone(ZoneId.systemDefault())
                                                        .toLocalDate()
                                                    val days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), date).toInt()
                                                    val label = if (days > 0) {
                                                        "متبقي ${NumberFormatter.formatInt(days, prefs.useArabicDigits)} يوم"
                                                    } else if (days == 0) {
                                                        "الموعد المستهدف النهاردة"
                                                    } else {
                                                        "تجاوز الموعد المستهدف"
                                                    }
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = NumberFormatter.formatPercent(paceInfo.progressPercent, prefs.useArabicDigits),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (reached) qirshakColors.income else MaterialTheme.colorScheme.primary,
                                                )
                                                IconButton(
                                                    onClick = { onSetPrimary(goal.id) },
                                                    modifier = Modifier.testTag("set_primary_goal_${goal.id}"),
                                                ) {
                                                    Icon(
                                                        imageVector = if (goal.isPrimary) Icons.Filled.Star else Icons.Filled.StarOutline,
                                                        contentDescription = stringResource(R.string.goal_set_primary_desc),
                                                        tint = if (goal.isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                IconButton(onClick = { onDeleteGoal(goal) }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "حذف الهدف")
                                                }
                                            }
                                        }

                                        LinearProgressIndicator(
                                            progress = { paceInfo.progressRatio },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(6.dp)),
                                            color = if (reached) qirshakColors.income else MaterialTheme.colorScheme.primary,
                                            trackColor = qirshakColors.progressTrack,
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "المدخر: ${maskOrAmount(goal.savedAmountMinor)}",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                            Text(
                                                text = "الهدف: ${maskOrAmount(goal.targetAmountMinor)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }

                                        // السطر الثابت
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("goal_persistent_line_${goal.id}"),
                                        ) {
                                            Text(
                                                text = paceInfo.persistentStatusLineAr,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (reached) qirshakColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = if (reached) {
                                                    "مبروك! حققت الهدف بالكامل"
                                                } else {
                                                    "متبقي ${maskOrAmount(paceInfo.remainingMinor)}"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (reached) qirshakColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            OutlinedButton(
                                                onClick = { contributeTarget = goal },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.testTag("deposit_goal_${goal.id}"),
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = null)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("إيداع")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var targetStr by remember { mutableStateOf("") }
        var initialStr by remember { mutableStateOf("0") }
        var deadlineDaysStr by remember { mutableStateOf("") }
        var monthlyStr by remember { mutableStateOf("") }
        var isPrimary by remember { mutableStateOf(goals.isEmpty()) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("إضافة هدف توفير") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("اسم الهدف (مثلاً: صندوق الطوارئ)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("savings_title_input"),
                    )
                    OutlinedTextField(
                        value = targetStr,
                        onValueChange = { targetStr = it },
                        label = { Text("المبلغ المستهدف (ج.م)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("savings_target_input"),
                    )
                    OutlinedTextField(
                        value = initialStr,
                        onValueChange = { initialStr = it },
                        label = { Text("المبلغ المدخر حاليًا (ج.م)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = monthlyStr,
                        onValueChange = { monthlyStr = it },
                        label = { Text(stringResource(R.string.goal_monthly_saving_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("savings_monthly_input"),
                    )
                    OutlinedTextField(
                        value = deadlineDaysStr,
                        onValueChange = { deadlineDaysStr = it },
                        label = { Text("المدة بالأيام (اختياري، مثلاً ٩٠)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.goal_mark_primary_label),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = isPrimary,
                            onCheckedChange = { isPrimary = it },
                            modifier = Modifier.testTag("savings_primary_switch"),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val targetMinor = NumberFormatter.parseAmountToMinor(targetStr) ?: 0L
                        val initMinor = NumberFormatter.parseAmountToMinor(initialStr) ?: 0L
                        val monthlyMinor = NumberFormatter.parseAmountToMinor(monthlyStr) ?: 0L
                        val days = NumberFormatter.normalizeToLatinDigits(deadlineDaysStr).toIntOrNull()?.takeIf { it > 0 }
                        if (title.isNotBlank() && targetMinor > 0L) {
                            onAddGoal(title.trim(), targetMinor, initMinor, days, monthlyMinor, isPrimary)
                            showAddDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_save_goal_btn"),
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    contributeTarget?.let { goal ->
        var amountStr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { contributeTarget = null },
            title = { Text("إيداع في «${goal.title}»") },
            text = {
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("مبلغ الإيداع (ج.م)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contribute_amount_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val minor = NumberFormatter.parseAmountToMinor(amountStr) ?: 0L
                        if (minor > 0L) {
                            onContribute(goal, minor)
                            contributeTarget = null
                        }
                    },
                    modifier = Modifier.testTag("confirm_contribute_btn"),
                ) { Text("إضافة") }
            },
            dismissButton = {
                TextButton(onClick = { contributeTarget = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
