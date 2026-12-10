package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.DashTopAppBar
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.AchievementEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.ChallengeDayEntity
import com.qirshak.app.data.local.entity.ChallengeEntity
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.challenge.AchievementKey
import com.qirshak.app.domain.challenge.ChallengeDayEvaluation
import com.qirshak.app.domain.challenge.ChallengeDayStatus
import com.qirshak.app.domain.challenge.ChallengeEvaluator
import com.qirshak.app.domain.challenge.ChallengeMode
import com.qirshak.app.domain.challenge.ChallengeStatus
import com.qirshak.app.domain.challenge.ChallengeType
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.theme.LocalQirshakColors
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChallengesScreen(
    challenges: List<ChallengeEntity>,
    allDays: List<ChallengeDayEntity>,
    achievements: List<AchievementEntity>,
    categories: List<CategoryEntity>,
    prefs: UserPreferences,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onCreateChallenge: (
        title: String,
        type: ChallengeType,
        mode: ChallengeMode,
        blockedCategoryIds: Set<Long>,
    ) -> Unit,
    onDeleteChallenge: (ChallengeEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val qirshakColors = LocalQirshakColors.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ChallengeEntity?>(null) }
    var gridWindowDays by remember { mutableIntStateOf(7) }

    val daysByChallenge = remember(allDays) { allDays.groupBy { it.challengeId } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val expenseCategories = remember(categories) {
        categories.filter { it.type == TransactionType.EXPENSE }
    }
    val unlockedByKey = remember(achievements) { achievements.associateBy { it.key } }

    val activeChallenges = remember(challenges) {
        challenges.filter { ChallengeEvaluator.parseStatus(it.status) == ChallengeStatus.ACTIVE }
    }
    val finishedChallenges = remember(challenges) {
        challenges.filter { ChallengeEvaluator.parseStatus(it.status) != ChallengeStatus.ACTIVE }
    }

    val portfolioMetrics = remember(allDays) {
        val cleanDates = allDays
            .filter { ChallengeEvaluator.parseDayStatus(it.status) == ChallengeDayStatus.CLEAN }
            .map { it.date }
            .toSortedSet()
        val spentDates = allDays
            .filter { ChallengeEvaluator.parseDayStatus(it.status) == ChallengeDayStatus.SPENT }
            .map { it.date }
            .toSet()
        val effectiveClean = cleanDates - spentDates
        val today = LocalDate.now().toEpochDay()
        var current = 0
        if (today !in spentDates) {
            var cursor = if (today in effectiveClean) today else today - 1L
            while (cursor in effectiveClean) {
                current++
                cursor--
            }
        }
        var best = 0
        var run = 0
        var prevDay: Long? = null
        for (d in effectiveClean) {
            run = if (prevDay != null && d == prevDay + 1L) run + 1 else 1
            if (run > best) best = run
            prevDay = d
        }
        Triple(current, best, effectiveClean.size)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_challenges)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("challenges_back_btn")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.challenges_back_desc),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("challenges_add_btn"),
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = stringResource(R.string.challenges_new_btn),
                        )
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
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.testTag("challenges_loading"))
                            Text(stringResource(R.string.challenges_loading_text))
                        }
                    }
                }

                errorMessage != null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            modifier = Modifier
                                .padding(24.dp)
                                .widthIn(max = 420.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onRetry,
                                modifier = Modifier.testTag("challenges_retry_btn"),
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.challenges_retry_btn))
                            }
                        }
                    }
                }

                challenges.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            modifier = Modifier.widthIn(max = 480.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            EmptyStateCard(
                                title = stringResource(R.string.challenges_empty_title),
                                subtitle = stringResource(R.string.challenges_empty_subtitle),
                            )
                            Button(
                                onClick = { showCreateDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("challenges_empty_start_btn"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.challenges_start_first_btn))
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        item {
                            StreakHeroCard(
                                currentStreak = portfolioMetrics.first,
                                bestStreak = portfolioMetrics.second,
                                totalCleanDays = portfolioMetrics.third,
                                useArabicDigits = prefs.useArabicDigits,
                                onStartNew = { showCreateDialog = true },
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.challenges_active_section),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                OutlinedButton(
                                    onClick = { gridWindowDays = if (gridWindowDays == 7) 30 else 7 },
                                    modifier = Modifier.testTag("challenges_grid_toggle"),
                                ) {
                                    Text(
                                        text = if (gridWindowDays == 7) {
                                            stringResource(R.string.challenges_grid_mode_month)
                                        } else {
                                            stringResource(R.string.challenges_grid_mode_week)
                                        },
                                    )
                                }
                            }
                        }

                        if (activeChallenges.isEmpty()) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.challenges_no_active_hint),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Button(
                                            onClick = { showCreateDialog = true },
                                            modifier = Modifier.testTag("challenges_new_when_none_btn"),
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.challenges_new_btn))
                                        }
                                    }
                                }
                            }
                        } else {
                            items(activeChallenges, key = { "active_${it.id}" }) { challenge ->
                                ActiveChallengeCard(
                                    challenge = challenge,
                                    days = daysByChallenge[challenge.id].orEmpty(),
                                    categoryMap = categoryMap,
                                    gridWindowDays = gridWindowDays,
                                    prefs = prefs,
                                    onDelete = { deleteTarget = challenge },
                                )
                            }
                        }

                        item {
                            CalendarPortfolioGridCard(
                                allDays = allDays,
                                windowDays = gridWindowDays,
                                useArabicDigits = prefs.useArabicDigits,
                            )
                        }

                        if (finishedChallenges.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.challenges_history_section),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            items(finishedChallenges, key = { "hist_${it.id}" }) { challenge ->
                                FinishedChallengeCard(
                                    challenge = challenge,
                                    days = daysByChallenge[challenge.id].orEmpty(),
                                    prefs = prefs,
                                    onDelete = { deleteTarget = challenge },
                                )
                            }
                        }

                        item {
                            Text(
                                text = stringResource(R.string.challenges_achievements_section),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        item {
                            AchievementsGridCard(
                                unlockedByKey = unlockedByKey,
                                useArabicDigits = prefs.useArabicDigits,
                            )
                        }

                        item {
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        StartChallengeDialog(
            expenseCategories = expenseCategories,
            onDismiss = { showCreateDialog = false },
            onStart = { title, type, mode, catIds ->
                onCreateChallenge(title, type, mode, catIds)
                showCreateDialog = false
            },
        )
    }

    val toDelete = deleteTarget
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.challenges_delete_btn)) },
            text = { Text(stringResource(R.string.challenges_delete_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteChallenge(toDelete)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = qirshakColors.expense),
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun StreakHeroCard(
    currentStreak: Int,
    bestStreak: Int,
    totalCleanDays: Int,
    useArabicDigits: Boolean,
    onStartNew: () -> Unit,
) {
    val qirshakColors = LocalQirshakColors.current
    val gradient = Brush.linearGradient(
        colors = listOf(qirshakColors.heroStart, qirshakColors.heroEnd),
    )
    Card(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = qirshakColors.onHero,
                    )
                    Text(
                        text = stringResource(R.string.challenges_current_streak),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = qirshakColors.onHero,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = qirshakColors.heroPillContainer,
                    onClick = onStartNew,
                    modifier = Modifier.testTag("challenges_hero_new_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = null,
                            tint = qirshakColors.onHero,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.challenges_new_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = qirshakColors.onHero,
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = NumberFormatter.formatInt(currentStreak, useArabicDigits),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = qirshakColors.onHero,
                    modifier = Modifier.testTag("challenges_current_streak_value"),
                )
                Text(
                    text = if (currentStreak in 3..10) {
                        stringResource(R.string.challenges_days_unit)
                    } else {
                        stringResource(R.string.challenges_day_unit)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = qirshakColors.onHeroSecondary,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = qirshakColors.heroPillContainer,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = stringResource(R.string.challenges_best_streak),
                            style = MaterialTheme.typography.labelMedium,
                            color = qirshakColors.onHeroSecondary,
                        )
                        Text(
                            text = "${NumberFormatter.formatInt(bestStreak, useArabicDigits)} ${stringResource(R.string.challenges_day_unit)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = qirshakColors.onHero,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = qirshakColors.heroPillContainer,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = stringResource(R.string.challenges_clean_days_total),
                            style = MaterialTheme.typography.labelMedium,
                            color = qirshakColors.onHeroSecondary,
                        )
                        Text(
                            text = "${NumberFormatter.formatInt(totalCleanDays, useArabicDigits)} ${stringResource(R.string.challenges_day_unit)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = qirshakColors.onHero,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveChallengeCard(
    challenge: ChallengeEntity,
    days: List<ChallengeDayEntity>,
    categoryMap: Map<Long, CategoryEntity>,
    gridWindowDays: Int,
    prefs: UserPreferences,
    onDelete: () -> Unit,
) {
    val qirshakColors = LocalQirshakColors.current
    val mode = ChallengeEvaluator.parseMode(challenge.mode)
    val type = ChallengeEvaluator.parseType(challenge.type)
    val blockedIds = remember(challenge.categoryFilter) {
        ChallengeEvaluator.parseCategoryFilter(challenge.categoryFilter)
    }
    val todayEpoch = LocalDate.now().toEpochDay()

    val evals = remember(days) {
        days.sortedBy { it.date }.map {
            ChallengeDayEvaluation(
                challengeId = it.challengeId,
                dateEpochDay = it.date,
                status = ChallengeEvaluator.parseDayStatus(it.status),
                spentAmountMinor = it.spentAmount,
            )
        }
    }
    val currentRun = remember(evals, todayEpoch) {
        ChallengeEvaluator.computeCurrentStreakForChallenge(evals, todayEpoch)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = challenge.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = buildString {
                            append(
                                if (type == ChallengeType.DAY) {
                                    stringResource(R.string.challenges_type_day)
                                } else {
                                    stringResource(R.string.challenges_type_week)
                                },
                            )
                            append(" • ")
                            append(
                                if (mode == ChallengeMode.BLOCK_ALL) {
                                    stringResource(R.string.challenges_mode_all)
                                } else {
                                    stringResource(R.string.challenges_mode_categories)
                                },
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = qirshakColors.income.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = "${NumberFormatter.formatInt(currentRun, prefs.useArabicDigits)} ${stringResource(R.string.challenges_day_unit)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = qirshakColors.income,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.challenges_delete_btn),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (mode == ChallengeMode.BLOCK_CATEGORIES && blockedIds.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.challenges_blocked_categories_prefix),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                    blockedIds.forEach { catId ->
                        val catName = categoryMap[catId]?.name ?: return@forEach
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = catName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            val visibleDays = if (evals.size > gridWindowDays) {
                evals.takeLast(gridWindowDays)
            } else {
                evals
            }
            ChallengeDayCellsGrid(
                days = visibleDays,
                useArabicDigits = prefs.useArabicDigits,
            )
        }
    }
}

@Composable
private fun CalendarPortfolioGridCard(
    allDays: List<ChallengeDayEntity>,
    windowDays: Int,
    useArabicDigits: Boolean,
) {
    val today = LocalDate.now().toEpochDay()
    val startEpoch = today - (windowDays - 1).toLong()
    val grouped = remember(allDays) { allDays.groupBy { it.date } }

    val windowCells = remember(allDays, windowDays, today) {
        (startEpoch..today).map { day ->
            val records = grouped[day].orEmpty()
            val status = when {
                records.any { ChallengeEvaluator.parseDayStatus(it.status) == ChallengeDayStatus.SPENT } ->
                    ChallengeDayStatus.SPENT
                records.any { ChallengeEvaluator.parseDayStatus(it.status) == ChallengeDayStatus.CLEAN } ->
                    ChallengeDayStatus.CLEAN
                else -> ChallengeDayStatus.PENDING
            }
            val totalSpent = records.sumOf { it.spentAmount }
            ChallengeDayEvaluation(
                challengeId = 0L,
                dateEpochDay = day,
                status = status,
                spentAmountMinor = totalSpent,
            )
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (windowDays == 7) {
                    stringResource(R.string.challenges_grid_mode_week)
                } else {
                    stringResource(R.string.challenges_grid_mode_month)
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            ChallengeDayCellsGrid(
                days = windowCells,
                useArabicDigits = useArabicDigits,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LegendPill(
                    label = stringResource(R.string.challenges_day_clean),
                    status = ChallengeDayStatus.CLEAN,
                )
                LegendPill(
                    label = stringResource(R.string.challenges_day_spent),
                    status = ChallengeDayStatus.SPENT,
                )
                LegendPill(
                    label = stringResource(R.string.challenges_day_pending),
                    status = ChallengeDayStatus.PENDING,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChallengeDayCellsGrid(
    days: List<ChallengeDayEvaluation>,
    useArabicDigits: Boolean,
) {
    val qirshakColors = LocalQirshakColors.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        days.forEach { dayEval ->
            val localDate = LocalDate.ofEpochDay(dayEval.dateEpochDay)
            val dayNumberText = NumberFormatter.formatInt(localDate.dayOfMonth, useArabicDigits)
            val bg = when (dayEval.status) {
                ChallengeDayStatus.CLEAN -> qirshakColors.income.copy(alpha = 0.16f)
                ChallengeDayStatus.SPENT -> qirshakColors.expense.copy(alpha = 0.16f)
                ChallengeDayStatus.PENDING -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val borderColor = when (dayEval.status) {
                ChallengeDayStatus.CLEAN -> qirshakColors.income
                ChallengeDayStatus.SPENT -> qirshakColors.expense
                ChallengeDayStatus.PENDING -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            }
            val icon = when (dayEval.status) {
                ChallengeDayStatus.CLEAN -> Icons.Filled.Check
                ChallengeDayStatus.SPENT -> Icons.Filled.Close
                ChallengeDayStatus.PENDING -> Icons.Filled.HourglassTop
            }
            val tint = when (dayEval.status) {
                ChallengeDayStatus.CLEAN -> qirshakColors.income
                ChallengeDayStatus.SPENT -> qirshakColors.expense
                ChallengeDayStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Column(
                modifier = Modifier
                    .size(width = 40.dp, height = 52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = dayNumberText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun LegendPill(
    label: String,
    status: ChallengeDayStatus,
) {
    val qirshakColors = LocalQirshakColors.current
    val dotColor = when (status) {
        ChallengeDayStatus.CLEAN -> qirshakColors.income
        ChallengeDayStatus.SPENT -> qirshakColors.expense
        ChallengeDayStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FinishedChallengeCard(
    challenge: ChallengeEntity,
    days: List<ChallengeDayEntity>,
    prefs: UserPreferences,
    onDelete: () -> Unit,
) {
    val qirshakColors = LocalQirshakColors.current
    val status = ChallengeEvaluator.parseStatus(challenge.status)
    val cleanCount = days.count { ChallengeEvaluator.parseDayStatus(it.status) == ChallengeDayStatus.CLEAN }
    val brokenSpent = days.filter { ChallengeEvaluator.parseDayStatus(it.status) == ChallengeDayStatus.SPENT }
        .sumOf { it.spentAmount }
    val statusLabel = when (status) {
        ChallengeStatus.DONE -> stringResource(R.string.challenges_status_done)
        ChallengeStatus.FAILED -> stringResource(R.string.challenges_status_failed)
        ChallengeStatus.ACTIVE -> stringResource(R.string.challenges_status_active)
    }
    val statusColor = when (status) {
        ChallengeStatus.DONE -> qirshakColors.income
        ChallengeStatus.FAILED -> qirshakColors.expense
        ChallengeStatus.ACTIVE -> MaterialTheme.colorScheme.primary
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = challenge.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${stringResource(R.string.challenges_clean_days_total)}: ${NumberFormatter.formatInt(cleanCount, prefs.useArabicDigits)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (status == ChallengeStatus.FAILED && brokenSpent > 0L) {
                    val spentStr = if (prefs.isPrivacyMaskEnabled) {
                        "••••"
                    } else {
                        NumberFormatter.formatMinorAmount(brokenSpent, "EGP", prefs.useArabicDigits)
                    }
                    Text(
                        text = "${stringResource(R.string.challenges_spent_on_break)} $spentStr",
                        style = MaterialTheme.typography.labelMedium,
                        color = qirshakColors.expense,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.challenges_delete_btn),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AchievementsGridCard(
    unlockedByKey: Map<String, AchievementEntity>,
    useArabicDigits: Boolean,
) {
    val qirshakColors = LocalQirshakColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AchievementKey.entries.forEach { key ->
            val unlocked = unlockedByKey[key.key]
            val titleRes = when (key) {
                AchievementKey.FIRST_CHALLENGE -> R.string.achievement_first_challenge_title
                AchievementKey.STREAK_3 -> R.string.achievement_streak_3_title
                AchievementKey.STREAK_7 -> R.string.achievement_streak_7_title
                AchievementKey.STREAK_14 -> R.string.achievement_streak_14_title
                AchievementKey.STREAK_30 -> R.string.achievement_streak_30_title
                AchievementKey.CLEAN_DAYS_10 -> R.string.achievement_clean_10_title
                AchievementKey.CLEAN_DAYS_50 -> R.string.achievement_clean_50_title
            }
            val descRes = when (key) {
                AchievementKey.FIRST_CHALLENGE -> R.string.achievement_first_challenge_desc
                AchievementKey.STREAK_3 -> R.string.achievement_streak_3_desc
                AchievementKey.STREAK_7 -> R.string.achievement_streak_7_desc
                AchievementKey.STREAK_14 -> R.string.achievement_streak_14_desc
                AchievementKey.STREAK_30 -> R.string.achievement_streak_30_desc
                AchievementKey.CLEAN_DAYS_10 -> R.string.achievement_clean_10_desc
                AchievementKey.CLEAN_DAYS_50 -> R.string.achievement_clean_50_desc
            }
            val isUnlocked = unlocked != null
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isUnlocked) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                ),
                border = if (isUnlocked) {
                    BorderStroke(1.dp, qirshakColors.gold.copy(alpha = 0.6f))
                } else {
                    null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("achievement_${key.key}"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isUnlocked) {
                            qirshakColors.gold.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isUnlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (isUnlocked) qirshakColors.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(titleRes),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(descRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (unlocked != null) {
                            val dateStr = FiscalDateUtils.formatArabicDate(
                                epochMillis = unlocked.unlockedAt,
                                useArabicDigits = useArabicDigits,
                            )
                            Text(
                                text = "${stringResource(R.string.challenges_unlocked_label)} • $dateStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = qirshakColors.income,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isUnlocked) {
                            qirshakColors.income.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ) {
                        Text(
                            text = if (isUnlocked) {
                                stringResource(R.string.challenges_unlocked_label)
                            } else {
                                stringResource(R.string.challenges_locked_label)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isUnlocked) qirshakColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StartChallengeDialog(
    expenseCategories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onStart: (
        title: String,
        type: ChallengeType,
        mode: ChallengeMode,
        blockedCategoryIds: Set<Long>,
    ) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(ChallengeType.WEEK) }
    var selectedMode by remember { mutableStateOf(ChallengeMode.BLOCK_ALL) }
    var selectedCategoryIds by remember { mutableStateOf(emptySet<Long>()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val needCategoryMsg = stringResource(R.string.challenges_dialog_need_category)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.challenges_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.challenges_dialog_name_label)) },
                    placeholder = { Text(stringResource(R.string.challenges_dialog_name_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("challenge_title_input"),
                )

                Text(
                    text = stringResource(R.string.challenges_dialog_duration_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedType == ChallengeType.DAY,
                        onClick = { selectedType = ChallengeType.DAY },
                        label = { Text(stringResource(R.string.challenges_type_day)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("challenge_type_day"),
                    )
                    FilterChip(
                        selected = selectedType == ChallengeType.WEEK,
                        onClick = { selectedType = ChallengeType.WEEK },
                        label = { Text(stringResource(R.string.challenges_type_week)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("challenge_type_week"),
                    )
                }

                Text(
                    text = stringResource(R.string.challenges_dialog_scope_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedMode == ChallengeMode.BLOCK_ALL,
                        onClick = {
                            selectedMode = ChallengeMode.BLOCK_ALL
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.challenges_mode_all)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("challenge_mode_all"),
                    )
                    FilterChip(
                        selected = selectedMode == ChallengeMode.BLOCK_CATEGORIES,
                        onClick = {
                            selectedMode = ChallengeMode.BLOCK_CATEGORIES
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.challenges_mode_categories)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("challenge_mode_categories"),
                    )
                }

                if (selectedMode == ChallengeMode.BLOCK_CATEGORIES) {
                    Text(
                        text = stringResource(R.string.challenges_dialog_pick_categories),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        expenseCategories.forEach { cat ->
                            val isSelected = cat.id in selectedCategoryIds
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedCategoryIds = if (isSelected) {
                                        selectedCategoryIds - cat.id
                                    } else {
                                        selectedCategoryIds + cat.id
                                    }
                                    validationError = null
                                },
                                label = { Text(cat.name) },
                                modifier = Modifier.testTag("challenge_cat_${cat.id}"),
                            )
                        }
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedMode == ChallengeMode.BLOCK_CATEGORIES && selectedCategoryIds.isEmpty()) {
                        validationError = needCategoryMsg
                    } else {
                        onStart(title, selectedType, selectedMode, selectedCategoryIds)
                    }
                },
                modifier = Modifier.testTag("challenges_start_submit_btn"),
            ) {
                Text(stringResource(R.string.challenges_dialog_start_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
