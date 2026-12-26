package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import com.qirshak.app.ui.components.dialogTestTags
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qirshak.app.R
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.JameyaEntity
import com.qirshak.app.data.local.entity.JameyaMemberEntity
import com.qirshak.app.data.local.entity.JameyaRoundEntity
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.data.repository.QirshakRepository
import com.qirshak.app.domain.jameya.JameyaCalculator
import com.qirshak.app.domain.jameya.JameyaRoundInput
import com.qirshak.app.domain.jameya.JameyaStatus
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.components.rememberNotificationPermissionRequester
import com.qirshak.app.ui.components.inputSafeDialogProperties
import com.qirshak.app.ui.theme.LocalQirshakColors
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId

@Composable
private fun formatEpochDayArabic(epochDay: Long, useArabicDigits: Boolean): String {
    val millis = LocalDate.ofEpochDay(epochDay)
        .atTime(12, 0)
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
    return FiscalDateUtils.formatFullArabicDate(millis, useArabicDigits, isArabic = com.qirshak.app.core.util.LocaleController.isArabicUi())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JameyaListScreen(
    jameyas: List<JameyaEntity>,
    allRounds: List<JameyaRoundEntity>,
    prefs: UserPreferences,
    isLoading: Boolean,
    errorMessage: String?,
    onRetrySync: () -> Unit,
    onCreateJameya: (
        name: String,
        monthlyMinor: Long,
        currency: String,
        startDateEpochDay: Long,
        payoutDayOfMonth: Int,
        myTurnIndex: Int,
        reminderDaysBefore: Int,
        note: String,
        members: List<QirshakRepository.JameyaMemberInput>,
    ) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val requestNotifPermission = rememberNotificationPermissionRequester()

    LaunchedEffect(Unit) {
        onRetrySync()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.title_jameya)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("jameya_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                    }
                },
                actions = {
                    IconButton(onClick = { showCreateDialog = true }, modifier = Modifier.testTag("add_jameya_top_btn")) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.jameya_add_cd))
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.testTag("jameya_loading"))
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    item {
                        JameyaErrorCard(
                            message = errorMessage,
                            onRetry = onRetrySync,
                        )
                    }
                }

                if (!isLoading && jameyas.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = stringResource(R.string.jameya_empty_title),
                            subtitle = stringResource(R.string.jameya_empty_subtitle),
                        )
                    }
                    item {
                        Button(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("empty_add_jameya_btn"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.jameya_start_new))
                        }
                    }
                } else {
                    items(jameyas, key = { it.id }) { item ->
                        val rounds = allRounds.filter { it.jameyaId == item.id }.sortedBy { it.roundNumber }
                        JameyaSummaryCard(
                            jameya = item,
                            rounds = rounds,
                            prefs = prefs,
                            onClick = { onOpenDetail(item.id) },
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateJameyaDialog(
            prefs = prefs,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, monthlyMinor, currency, startDay, payoutDay, myTurn, remindDays, note, members ->
                onCreateJameya(name, monthlyMinor, currency, startDay, payoutDay, myTurn, remindDays, note, members)
                showCreateDialog = false
                requestNotifPermission()
            },
        )
    }
}

@Composable
private fun JameyaSummaryCard(
    jameya: JameyaEntity,
    rounds: List<JameyaRoundEntity>,
    prefs: UserPreferences,
    onClick: () -> Unit,
) {
    val qirshakColors = LocalQirshakColors.current
    val summary = JameyaCalculator.summarize(
        monthlyAmountMinor = jameya.monthlyAmount,
        membersCount = jameya.membersCount,
        myTurnIndex = jameya.myTurnIndex,
        rounds = rounds.map { JameyaRoundInput(it.roundNumber, it.dueDate, it.paidByMe, it.payoutReceived) },
    )
    val nextRound = rounds.firstOrNull { !it.paidByMe }
    val today = LocalDate.now()
    val myRound = rounds.firstOrNull { it.roundNumber == jameya.myTurnIndex }
    val isMyTurnThisMonth = myRound != null && !myRound.payoutReceived && (
        (nextRound?.roundNumber == jameya.myTurnIndex) ||
            LocalDate.ofEpochDay(myRound.dueDate).let { it.year == today.year && it.month == today.month }
        )

    val amountText = if (prefs.isPrivacyMaskEnabled) {
        "••••"
    } else {
        NumberFormatter.formatMinorAmount(jameya.monthlyAmount, jameya.currency, prefs.useArabicDigits)
    }
    val ratio = if (summary.roundsCount > 0) {
        (summary.paidCount.toFloat() / summary.roundsCount.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("jameya_card_${jameya.id}")
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = jameya.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (isMyTurnThisMonth) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = qirshakColors.income.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = stringResource(R.string.jameya_your_turn_now),
                            style = MaterialTheme.typography.labelSmall,
                            color = qirshakColors.income,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                } else if (jameya.status == JameyaStatus.CLOSED.name) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = stringResource(R.string.jameya_closed),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Text(
                text = stringResource(
                    R.string.jameya_monthly_and_turn,
                    amountText,
                    NumberFormatter.formatInt(jameya.myTurnIndex, prefs.useArabicDigits),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (nextRound != null) {
                Text(
                    text = stringResource(
                        R.string.jameya_next_round,
                        NumberFormatter.formatInt(nextRound.roundNumber, prefs.useArabicDigits),
                        formatEpochDayArabic(nextRound.dueDate, prefs.useArabicDigits),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                Text(
                    text = stringResource(R.string.jameya_all_rounds_paid),
                    style = MaterialTheme.typography.bodySmall,
                    color = qirshakColors.income,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                trackColor = qirshakColors.progressTrack,
            )

            Text(
                text = stringResource(
                    R.string.jameya_paid_of_rounds,
                    NumberFormatter.formatInt(summary.paidCount, prefs.useArabicDigits),
                    NumberFormatter.formatInt(summary.roundsCount, prefs.useArabicDigits),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JameyaDetailScreen(
    jameyaId: Long,
    jameya: JameyaEntity?,
    membersFlow: Flow<List<JameyaMemberEntity>>,
    roundsFlow: Flow<List<JameyaRoundEntity>>,
    prefs: UserPreferences,
    isLoading: Boolean,
    errorMessage: String?,
    onSync: () -> Unit,
    onClearError: () -> Unit,
    onPayRound: (JameyaEntity, JameyaRoundEntity) -> Unit,
    onReceivePayout: (JameyaEntity, JameyaRoundEntity) -> Unit,
    onUpdateMembers: (Long, List<QirshakRepository.JameyaMemberInput>, Int) -> Unit,
    onToggleClosed: (JameyaEntity, Boolean) -> Unit,
    onDeleteJameya: (JameyaEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val members by membersFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val rounds by roundsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var showEditMembersDialog by remember { mutableStateOf(false) }
    var editBlockedMessage by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val qirshakColors = LocalQirshakColors.current

    LaunchedEffect(jameyaId) {
        onSync()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            DashTopAppBar(
                title = { Text(jameya?.name ?: stringResource(R.string.jameya_details_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("jameya_detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                    }
                },
                actions = {
                    if (jameya != null) {
                        IconButton(onClick = {
                            onDeleteJameya(jameya)
                            onBack()
                        }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.jameya_delete_cd))
                        }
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                val shownError = errorMessage ?: editBlockedMessage
                if (!shownError.isNullOrBlank()) {
                    item {
                        JameyaErrorCard(
                            message = shownError,
                            onRetry = {
                                editBlockedMessage = null
                                onClearError()
                                onSync()
                            },
                        )
                    }
                }

                if (jameya == null && !isLoading) {
                    item {
                        EmptyStateCard(
                            title = stringResource(R.string.jameya_missing_title),
                            subtitle = stringResource(R.string.jameya_missing_subtitle),
                        )
                    }
                    item {
                        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.jameya_back_to_list))
                        }
                    }
                } else if (jameya != null) {
                    val summary = JameyaCalculator.summarize(
                        monthlyAmountMinor = jameya.monthlyAmount,
                        membersCount = jameya.membersCount,
                        myTurnIndex = jameya.myTurnIndex,
                        rounds = rounds.map {
                            JameyaRoundInput(it.roundNumber, it.dueDate, it.paidByMe, it.payoutReceived)
                        },
                    )
                    val canEditMembers = JameyaCalculator.canEditMembers(
                        rounds.map { JameyaRoundInput(it.roundNumber, it.dueDate, it.paidByMe, it.payoutReceived) },
                    )
                    val memberMap = members.associateBy { it.id }

                    // Summary Card
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val payoutStr = if (prefs.isPrivacyMaskEnabled) "••••" else {
                                    NumberFormatter.formatMinorAmount(summary.payoutAmountMinor, jameya.currency, prefs.useArabicDigits)
                                }
                                val paidStr = if (prefs.isPrivacyMaskEnabled) "••••" else {
                                    NumberFormatter.formatMinorAmount(summary.paidTotalMinor, jameya.currency, prefs.useArabicDigits)
                                }
                                val remStr = if (prefs.isPrivacyMaskEnabled) "••••" else {
                                    NumberFormatter.formatMinorAmount(summary.remainingTotalMinor, jameya.currency, prefs.useArabicDigits)
                                }
                                Text(stringResource(R.string.jameya_payout_value, payoutStr), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = stringResource(
                                        R.string.jameya_your_turn_number,
                                        NumberFormatter.formatInt(jameya.myTurnIndex, prefs.useArabicDigits),
                                    ) + (
                                        summary.myTurnDueDateEpochDay?.let {
                                            stringResource(
                                                R.string.jameya_expected_payout,
                                                formatEpochDayArabic(it, prefs.useArabicDigits),
                                            )
                                        } ?: ""
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(stringResource(R.string.jameya_paid_so_far, paidStr), style = MaterialTheme.typography.bodySmall, color = qirshakColors.income, fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.jameya_remaining, remStr), style = MaterialTheme.typography.bodySmall, color = qirshakColors.warning, fontWeight = FontWeight.Bold)
                                }
                                if (jameya.note.isNotBlank()) {
                                    Text(stringResource(R.string.jameya_note, jameya.note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onToggleClosed(jameya, jameya.status == JameyaStatus.ACTIVE.name)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        if (jameya.status == JameyaStatus.ACTIVE.name) {
                                            stringResource(R.string.jameya_close)
                                        } else {
                                            stringResource(R.string.jameya_reopen)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Members Header + Edit button
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.jameya_members_by_turn,
                                    NumberFormatter.formatInt(members.size, prefs.useArabicDigits),
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            OutlinedButton(
                                onClick = {
                                    if (!canEditMembers) {
                                        editBlockedMessage = context.getString(R.string.jameya_members_locked)
                                    } else {
                                        editBlockedMessage = null
                                        showEditMembersDialog = true
                                    }
                                },
                                modifier = Modifier.testTag("edit_jameya_members_btn"),
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.jameya_edit_members))
                            }
                        }
                    }

                    items(members, key = { it.id }) { m ->
                        val isMe = m.turnIndex == jameya.myTurnIndex
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "${NumberFormatter.formatInt(m.turnIndex, prefs.useArabicDigits)}. ${m.name}" + if (isMe) {
                                            " " + stringResource(R.string.jameya_is_you_suffix)
                                        } else {
                                            ""
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isMe) FontWeight.Bold else FontWeight.Medium,
                                    )
                                    if (!m.phone.isNullOrBlank()) {
                                        Text(
                                            text = NumberFormatter.toDisplayDigits(m.phone, prefs.useArabicDigits),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Rounds Timeline
                    item {
                        Text(
                            text = stringResource(R.string.jameya_timeline),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }

                    items(rounds, key = { it.id }) { round ->
                        val recipientName = round.recipientMemberId?.let { memberMap[it]?.name }
                            ?: stringResource(R.string.jameya_round_label, round.roundNumber)
                        val isMyTurn = round.roundNumber == jameya.myTurnIndex
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(
                                            R.string.jameya_month_and_recipient,
                                            NumberFormatter.formatInt(round.roundNumber, prefs.useArabicDigits),
                                            recipientName,
                                        ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = formatEpochDayArabic(round.dueDate, prefs.useArabicDigits),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (isMyTurn) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = qirshakColors.income.copy(alpha = 0.16f),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.jameya_your_turn_badge),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = qirshakColors.income,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (!round.paidByMe) {
                                        Button(
                                            onClick = { onPayRound(jameya, round) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("pay_round_${round.roundNumber}"),
                                            shape = RoundedCornerShape(12.dp),
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.jameya_pay_round))
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = qirshakColors.income.copy(alpha = 0.14f),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.jameya_round_paid),
                                                color = qirshakColors.income,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 10.dp),
                                            )
                                        }
                                    }

                                    if (isMyTurn) {
                                        if (!round.payoutReceived) {
                                            OutlinedButton(
                                                onClick = { onReceivePayout(jameya, round) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("receive_payout_${round.roundNumber}"),
                                                shape = RoundedCornerShape(12.dp),
                                            ) {
                                                Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(stringResource(R.string.jameya_receive_payout))
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.jameya_payout_received),
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(vertical = 10.dp),
                                                )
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

    if (showEditMembersDialog && jameya != null) {
        EditMembersDialog(
            initialMembers = members.map { QirshakRepository.JameyaMemberInput(it.name, it.phone, it.turnIndex) },
            initialMyTurn = jameya.myTurnIndex,
            useArabicDigits = prefs.useArabicDigits,
            onDismiss = { showEditMembersDialog = false },
            onConfirm = { newMembers, newTurn ->
                onUpdateMembers(jameya.id, newMembers, newTurn)
                showEditMembersDialog = false
            },
        )
    }
}

@Composable
private fun JameyaErrorCard(
    message: String,
    onRetry: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedButton(onClick = onRetry) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateJameyaDialog(
    prefs: UserPreferences,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        monthlyMinor: Long,
        currency: String,
        startEpochDay: Long,
        payoutDayOfMonth: Int,
        myTurnIndex: Int,
        reminderDaysBefore: Int,
        note: String,
        members: List<QirshakRepository.JameyaMemberInput>,
    ) -> Unit,
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    var name by remember { mutableStateOf("") }
    var monthlyStr by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("EGP") }
    var payoutDayStr by remember { mutableStateOf(today.dayOfMonth.toString()) }
    var remindDaysStr by remember { mutableStateOf("2") }
    var note by remember { mutableStateOf("") }
    var myTurn by remember { mutableIntStateOf(1) }
    var startDate by remember { mutableStateOf(today) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val members = remember {
        mutableStateListOf(
            context.getString(R.string.jameya_member_me) to "",
            context.getString(R.string.jameya_member_placeholder, NumberFormatter.formatInt(2, prefs.useArabicDigits)) to "",
            context.getString(R.string.jameya_member_placeholder, NumberFormatter.formatInt(3, prefs.useArabicDigits)) to "",
        )
    }

    AlertDialog(
        properties = inputSafeDialogProperties(name.isNotBlank() || monthlyStr.isNotBlank() || payoutDayStr.isNotBlank() || remindDaysStr.isNotBlank() || members.any { it.second.isNotBlank() } || note.isNotBlank()),
        onDismissRequest = onDismiss,
        modifier = Modifier.dialogTestTags(),
        title = { Text(stringResource(R.string.jameya_create_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = null },
                    label = { Text(stringResource(R.string.jameya_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("jameya_name_input"),
                )
                OutlinedTextField(
                    value = monthlyStr,
                    onValueChange = { monthlyStr = it; validationError = null },
                    label = { Text(stringResource(R.string.jameya_monthly_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("jameya_amount_input"),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("EGP", "USD", "SAR", "AED", "EUR").forEach { code ->
                        FilterChip(
                            selected = currency == code,
                            onClick = { currency = code },
                            label = { Text(NumberFormatter.currencySymbol(code)) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = payoutDayStr,
                        onValueChange = { payoutDayStr = it },
                        label = { Text(stringResource(R.string.jameya_payout_day_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = remindDaysStr,
                        onValueChange = { remindDaysStr = it },
                        label = { Text(stringResource(R.string.jameya_reminder_days_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            R.string.jameya_start_date,
                            formatEpochDayArabic(startDate.toEpochDay(), prefs.useArabicDigits),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row {
                        TextButton(onClick = { startDate = startDate.minusMonths(1) }) { Text(stringResource(R.string.jameya_month_minus)) }
                        TextButton(onClick = { startDate = startDate.plusMonths(1) }) { Text(stringResource(R.string.jameya_month_plus)) }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.jameya_members_count, NumberFormatter.formatInt(members.size, prefs.useArabicDigits)), fontWeight = FontWeight.Bold)
                    Row {
                        IconButton(onClick = {
                            if (members.size > 2) {
                                members.removeAt(members.lastIndex)
                                if (myTurn > members.size) myTurn = members.size
                            }
                        }) {
                            Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.action_remove_member))
                        }
                        IconButton(onClick = {
                            members.add(
                                context.getString(
                                    R.string.jameya_member_placeholder,
                                    NumberFormatter.formatInt(members.size + 1, prefs.useArabicDigits),
                                ) to ""
                            )
                        }) {
                            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_add_member))
                        }
                    }
                }

                members.forEachIndexed { idx, pair ->
                    val turnNum = idx + 1
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = myTurn == turnNum,
                            onClick = { myTurn = turnNum },
                            label = { Text(stringResource(R.string.jameya_my_turn_chip, NumberFormatter.formatInt(turnNum, prefs.useArabicDigits))) },
                        )
                        OutlinedTextField(
                            value = pair.first,
                            onValueChange = { members[idx] = it to pair.second },
                            label = { Text(stringResource(R.string.label_name)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.label_note_optional)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val monthlyMinor = NumberFormatter.parseAmountToMinor(monthlyStr) ?: 0L
                    val payoutDay = NumberFormatter.normalizeToLatinDigits(payoutDayStr).toIntOrNull()?.coerceIn(1, 31)
                        ?: startDate.dayOfMonth
                    val remindDays = NumberFormatter.normalizeToLatinDigits(remindDaysStr).toIntOrNull()?.coerceIn(0, 15) ?: 2
                    when {
                        name.isBlank() -> validationError = context.getString(R.string.jameya_error_name)
                        monthlyMinor <= 0L -> validationError = context.getString(R.string.jameya_error_amount)
                        members.size < 2 -> validationError = context.getString(R.string.jameya_error_members)
                        else -> {
                            val inputs = members.mapIndexed { idx, p ->
                                QirshakRepository.JameyaMemberInput(
                                    name = p.first.ifBlank { context.getString(R.string.jameya_member_placeholder, NumberFormatter.formatInt(idx + 1, prefs.useArabicDigits)) },
                                    phone = p.second.ifBlank { null },
                                    turnIndex = idx + 1,
                                )
                            }
                            onConfirm(
                                name,
                                monthlyMinor,
                                currency,
                                startDate.toEpochDay(),
                                payoutDay,
                                myTurn.coerceIn(1, inputs.size),
                                remindDays,
                                note,
                                inputs,
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("confirm_save_jameya_btn"),
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun EditMembersDialog(
    initialMembers: List<QirshakRepository.JameyaMemberInput>,
    initialMyTurn: Int,
    useArabicDigits: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (List<QirshakRepository.JameyaMemberInput>, Int) -> Unit,
) {
    val editable = remember {
        mutableStateListOf<QirshakRepository.JameyaMemberInput>().apply { addAll(initialMembers) }
    }
    var myTurn by remember { mutableIntStateOf(initialMyTurn.coerceIn(1, initialMembers.size.coerceAtLeast(1))) }
    val context = LocalContext.current

    AlertDialog(
        properties = inputSafeDialogProperties(
            editable.size > initialMembers.size ||
                editable.withIndex().any { (i, m) -> m.name != initialMembers.getOrNull(i)?.name },
        ),
        onDismissRequest = onDismiss,
        modifier = Modifier.dialogTestTags(),
        title = { Text(stringResource(R.string.jameya_edit_members_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.jameya_members_count, NumberFormatter.formatInt(editable.size, useArabicDigits)))
                    Row {
                        IconButton(onClick = {
                            if (editable.size > 2) {
                                editable.removeAt(editable.lastIndex)
                                if (myTurn > editable.size) myTurn = editable.size
                            }
                        }) { Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.action_remove_member)) }
                        IconButton(onClick = {
                            val nextIdx = editable.size + 1
                            editable.add(
                                QirshakRepository.JameyaMemberInput(
                                    context.getString(R.string.jameya_member_placeholder, NumberFormatter.formatInt(nextIdx, useArabicDigits)),
                                    null,
                                    nextIdx,
                                )
                            )
                        }) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_add_member)) }
                    }
                }
                editable.forEachIndexed { idx, member ->
                    val turnNum = idx + 1
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = myTurn == turnNum,
                            onClick = { myTurn = turnNum },
                            label = { Text(stringResource(R.string.jameya_my_turn_chip, NumberFormatter.formatInt(turnNum, useArabicDigits))) },
                        )
                        OutlinedTextField(
                            value = member.name,
                            onValueChange = { editable[idx] = member.copy(name = it, turnIndex = turnNum) },
                            label = { Text(stringResource(R.string.label_name)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cleaned = editable.mapIndexed { idx, m ->
                    m.copy(
                                    name = m.name.ifBlank { context.getString(R.string.jameya_member_placeholder, NumberFormatter.formatInt(idx + 1, useArabicDigits)) },
                                    turnIndex = idx + 1,
                                )
                }
                onConfirm(cleaned, myTurn.coerceIn(1, cleaned.size))
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
