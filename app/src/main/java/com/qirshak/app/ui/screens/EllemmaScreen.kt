package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.FeatureIntroDialog
import com.qirshak.app.ui.components.FeatureIntros
import com.qirshak.app.ui.components.DashTopAppBar
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.EllemmaPersonEntity
import com.qirshak.app.data.local.entity.EllemmaSessionEntity
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.ellemma.EllemmaCalculator
import com.qirshak.app.domain.ellemma.EllemmaPersonInput
import com.qirshak.app.domain.ellemma.EllemmaPlan
import androidx.compose.foundation.background
import com.qirshak.app.ui.components.DashCell
import com.qirshak.app.ui.components.DashHeader
import com.qirshak.app.ui.components.DashListRow
import com.qirshak.app.ui.components.DashPrimaryButton
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.components.DashSectionHeader
import com.qirshak.app.ui.components.HeroSlab
import com.qirshak.app.ui.components.ReadoutGrid
import com.qirshak.app.ui.components.dashMoney
import com.qirshak.app.ui.theme.LocalDashColors
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.filled.Remove
import androidx.compose.ui.graphics.SolidColor
import com.qirshak.app.ui.theme.DashType
import java.util.Locale

private data class EllemmaPersonDraft(
    val name: String = "",
    val adjustment: String = "",
    val paid: String = "",
)

/**
 * اللمة: a saved bill split. Everything is local; nothing leaves the device
 * except the summary text the user chooses to share.
 */
@Composable
fun EllemmaScreen(
    sessions: List<EllemmaSessionEntity>,
    allPeople: List<EllemmaPersonEntity>,
    prefs: UserPreferences,
    onSave: (Long, String, Long, String, List<EllemmaPersonEntity>) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialEditingId: Long? = null,
) {
    FeatureIntroDialog(FeatureIntros.ELLEMLA)
    var editingId by remember { mutableStateOf(initialEditingId) }

    val current = editingId
    if (current == null) {
        EllemmaList(
            sessions = sessions,
            allPeople = allPeople,
            prefs = prefs,
            onOpen = { editingId = it },
            onNew = { editingId = -1L },
            onBack = onBack,
            modifier = modifier,
        )
    } else {
        val session = sessions.firstOrNull { it.id == current }
        val people = remember(current, allPeople) {
            allPeople.filter { it.sessionId == current }.sortedBy { it.position }
        }
        EllemmaEditor(
            session = session,
            initialPeople = people,
            prefs = prefs,
            onSave = { title, totalMinor, note, drafts ->
                val entities = drafts.mapIndexed { index, draft ->
                    EllemmaPersonEntity(
                        sessionId = if (current > 0L) current else 0L,
                        name = draft.name,
                        adjustmentMinor = parseMinor(draft.adjustment),
                        paidMinor = parseMinor(draft.paid),
                        position = index,
                    )
                }
                onSave(if (current > 0L) current else 0L, title, totalMinor, note, entities)
                editingId = null
            },
            onDelete = if (current > 0L) {
                {
                    onDelete(current)
                    editingId = null
                }
            } else {
                null
            },
            onDone = { editingId = null },
            modifier = modifier,
        )
    }
}

private fun parseMinor(raw: String): Long {
    if (raw.isBlank()) return 0L
    val negative = raw.trim().startsWith("-")
    val cleaned = raw.trim().removePrefix("-")
    val parsed = NumberFormatter.parseAmountToMinor(cleaned, "EGP") ?: 0L
    return if (negative) -parsed else parsed
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EllemmaList(
    sessions: List<EllemmaSessionEntity>,
    allPeople: List<EllemmaPersonEntity>,
    prefs: UserPreferences,
    onOpen: (Long) -> Unit,
    onNew: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.ellemma_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            Button(onClick = onNew, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.ellemma_new))
            }
            if (sessions.isEmpty()) {
                Text(
                    text = stringResource(R.string.ellemma_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                )
            } else {
                sessions.forEach { session ->
                    val people = allPeople.filter { it.sessionId == session.id }
                    val plan = remember(session, people) {
                        EllemmaCalculator.plan(
                            totalMinor = session.totalMinor,
                            people = people.map {
                                EllemmaPersonInput(it.name, it.adjustmentMinor, it.paidMinor)
                            },
                        )
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = money(session.totalMinor, prefs),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = stringResource(R.string.ellemma_people_count, people.size),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (plan.outstandingMinor > 0L) {
                                Text(
                                    text = stringResource(R.string.ellemma_outstanding) + ": " +
                                        money(plan.outstandingMinor, prefs),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { onOpen(session.id) }) {
                                    Text(stringResource(R.string.ellemma_shares))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EllemmaEditor(
    session: EllemmaSessionEntity?,
    initialPeople: List<EllemmaPersonEntity>,
    prefs: UserPreferences,
    onSave: (String, Long, String, List<EllemmaPersonDraft>) -> Unit,
    onDelete: (() -> Unit)?,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var title by remember { mutableStateOf(session?.title ?: "") }
    var totalText by remember {
        mutableStateOf(
            session?.let { minorToInput(it.totalMinor) } ?: "",
        )
    }
    var note by remember { mutableStateOf(session?.note ?: "") }
    val drafts = remember {
        mutableStateListOf<EllemmaPersonDraft>().apply {
            if (initialPeople.isEmpty()) {
                add(EllemmaPersonDraft())
                add(EllemmaPersonDraft())
            } else {
                initialPeople.forEach {
                    add(
                        EllemmaPersonDraft(
                            name = it.name,
                            adjustment = minorToInput(it.adjustmentMinor),
                            paid = minorToInput(it.paidMinor),
                        ),
                    )
                }
            }
        }
    }

    val totalMinor = parseMinor(totalText)
    val namedDrafts = drafts.filter { it.name.isNotBlank() }
    val plan = remember(totalMinor, drafts.toList()) {
        EllemmaCalculator.plan(
            totalMinor = totalMinor,
            people = namedDrafts.map {
                EllemmaPersonInput(it.name.trim(), parseMinor(it.adjustment), parseMinor(it.paid))
            },
        )
    }

    val context = LocalContext.current
    val shareTitle = if (title.isBlank()) stringResource(R.string.ellemma_title) else title
    val shareText = shareSummary(shareTitle, plan, prefs)

    val dash = LocalDashColors.current
    var showEditor by remember { mutableStateOf(session == null) }
    val hasTotal = plan.totalMinor > 0L
    val paidCount = if (hasTotal) plan.shares.count { it.paidMinor > 0L } else 0
    val collectedDisplay = if (hasTotal) plan.collectedMinor else 0L
    val outstandingDisplay = if (hasTotal) plan.outstandingMinor else 0L
    val ratio = if (hasTotal) {
        plan.collectedMinor.toFloat() / plan.totalMinor.toFloat()
    } else {
        0f
    }

    fun shareNow() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, shareTitle))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(dash.bg)
            .verticalScroll(rememberScrollState()),
    ) {
        DashHeader(
            wordmark = stringResource(R.string.ellemma_title),
            date = shareTitle,
        ) {
            IconButton(onClick = { shareNow() }) {
                Icon(
                    Icons.Filled.Share,
                    contentDescription = stringResource(R.string.ellemma_share),
                    tint = dash.ink3,
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.ellemma_delete),
                        tint = dash.ink3,
                    )
                }
            }
        }

        HeroSlab(
            label = stringResource(R.string.ellemma_you_are_owed),
            amount = dashMoney(outstandingDisplay),
            ratio = ratio,
            metaStartLabel = stringResource(R.string.ellemma_collected_short),
            metaStartValue = dashMoney(collectedDisplay),
            metaEndLabel = stringResource(R.string.ellemma_total_short),
            metaEndValue = dashMoney(plan.totalMinor),
            compact = true,
        )

        ReadoutGrid(
            cells = listOf(
                DashCell(
                    label = stringResource(R.string.ellemma_per_person),
                    value = dashMoney(plan.baseShareMinor),
                    meta = stringResource(R.string.ellemma_paid_count, paidCount),
                ),
                DashCell(
                    label = stringResource(R.string.ellemma_people_total),
                    value = NumberFormatter.formatInt(namedDrafts.size, prefs.useArabicDigits),
                ),
                DashCell(
                    label = stringResource(R.string.ellemma_collected_short),
                    value = dashMoney(collectedDisplay),
                ),
                DashCell(
                    label = stringResource(R.string.ellemma_waiting),
                    value = dashMoney(outstandingDisplay),
                    accent = outstandingDisplay > 0L,
                ),
            )
        )

        DashSectionHeader(
            title = stringResource(R.string.ellemma_people),
            action = if (showEditor) null else stringResource(R.string.ellemma_edit),
            onAction = if (showEditor) null else ({ showEditor = true }),
        )
        if (plan.shares.isEmpty()) {
            DashListRow(
                title = stringResource(R.string.ellemma_empty),
                muted = true,
            )
            DashRule()
        } else {
            plan.shares.forEach { share ->
                DashListRow(
                    title = share.name,
                    subtitle = if (share.paidMinor > 0L) {
                        stringResource(R.string.ellemma_paid)
                    } else {
                        stringResource(R.string.ellemma_waiting)
                    },
                    amount = dashMoney(share.shareMinor),
                    muted = share.paidMinor > 0L,
                )
            }
            DashRule()
        }

        if (plan.transfers.isNotEmpty()) {
            DashSectionHeader(title = stringResource(R.string.ellemma_transfers))
            plan.transfers.forEach { transfer ->
                DashListRow(
                    title = transfer.fromName + " ← " + transfer.toName,
                    amount = dashMoney(transfer.amountMinor),
                    muted = true,
                )
            }
            DashRule()
        }

        if (showEditor) {
            DashSectionHeader(
                title = stringResource(R.string.ellemma_edit),
                action = stringResource(R.string.ellemma_add_person),
                onAction = { drafts.add(EllemmaPersonDraft()) },
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                DashField(
                    label = stringResource(R.string.ellemma_title),
                    value = title,
                    onValueChange = { title = it },
                )
                DashField(
                    label = stringResource(R.string.ellemma_total),
                    value = totalText,
                    onValueChange = { totalText = it },
                    keyboardType = KeyboardType.Decimal,
                )
            }

            drafts.forEachIndexed { index, draft ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .padding(start = 20.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DashField(
                        label = stringResource(R.string.ellemma_person_name),
                        value = draft.name,
                        onValueChange = { drafts[index] = draft.copy(name = it) },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.ellemma_adjustment),
                            style = DashType.cellLabel,
                            color = dash.ink3,
                            maxLines = 1,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val next = parseMinor(draft.adjustment) - 100L
                            drafts[index] = draft.copy(adjustment = minorToInput(next))
                        },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = null, tint = dash.ink3)
                    }
                    Text(
                        text = if (draft.adjustment.isBlank()) "0" else dashMoney(parseMinor(draft.adjustment)),
                        style = DashType.cellLabel,
                        color = dash.ink2,
                        maxLines = 1,
                    )
                    IconButton(
                        onClick = {
                            val next = parseMinor(draft.adjustment) + 100L
                            drafts[index] = draft.copy(adjustment = minorToInput(next))
                        },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = dash.ink3)
                    }
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    DashField(
                        label = stringResource(R.string.ellemma_paid),
                        value = draft.paid,
                        onValueChange = { drafts[index] = draft.copy(paid = it) },
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.width(72.dp),
                    )
                    IconButton(
                        onClick = { if (drafts.size > 1) drafts.removeAt(index) },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.ellemma_delete), tint = dash.ink3)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            DashField(
                label = stringResource(R.string.ellemma_note),
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.padding(start = 20.dp, end = 20.dp),
            )
        }

        DashPrimaryButton(
            text = if (showEditor) stringResource(R.string.ellemma_save_cta) else stringResource(R.string.ellemma_share),
            onClick = {
                if (showEditor) {
                    onSave(
                        title.ifBlank { shareTitle },
                        totalMinor,
                        note,
                        namedDrafts.map { it.copy(name = it.name.trim()) },
                    )
                } else {
                    shareNow()
                }
            },
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DashField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val c = LocalDashColors.current
    Column(modifier) {
        Text(text = label, style = DashType.cellLabel, color = c.ink3, maxLines = 1)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = DashType.rowTitle.copy(color = c.ink),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 6.dp),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(c.hair)
        )
    }
}

private fun minorToInput(minor: Long): String = when {
    minor == 0L -> ""
    minor % 100L == 0L -> (minor / 100L).toString()
    else -> String.format(Locale.US, "%.2f", minor / 100.0)
}

@Composable
private fun ResultCard(plan: EllemmaPlan, prefs: UserPreferences) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.ellemma_even_share) + ": " + money(plan.baseShareMinor, prefs),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.ellemma_collected) + ": " + money(plan.collectedMinor, prefs) +
                    "  •  " + stringResource(R.string.ellemma_outstanding) + ": " +
                    money(plan.outstandingMinor, prefs),
                style = MaterialTheme.typography.bodySmall,
            )
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Text(
                text = stringResource(R.string.ellemma_shares),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            plan.shares.forEach { share ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(share.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(
                        text = money(share.shareMinor, prefs) +
                            if (share.paidMinor > 0L) "  (" + stringResource(R.string.ellemma_paid) + " " +
                            money(share.paidMinor, prefs) + ")" else "",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            if (plan.unpaid.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text(
                    text = stringResource(R.string.ellemma_unpaid),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                )
                plan.unpaid.forEach { share ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(share.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(
                            text = money(-share.balanceMinor, prefs),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Text(
                text = stringResource(R.string.ellemma_transfers),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            if (plan.transfers.isEmpty()) {
                Text(
                    text = stringResource(R.string.ellemma_all_settled),
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                plan.transfers.forEach { transfer ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = transfer.fromName + " ← " + transfer.toName,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(money(transfer.amountMinor, prefs), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun shareSummary(title: String, plan: EllemmaPlan, prefs: UserPreferences): String {
    val lines = mutableListOf<String>()
    lines += stringResource(R.string.ellemma_share_summary_title, title)
    lines += stringResource(R.string.ellemma_share_total, money(plan.totalMinor, prefs))
    lines += stringResource(R.string.ellemma_share_people, plan.shares.size)
    lines += stringResource(R.string.ellemma_share_even, money(plan.baseShareMinor, prefs))
    lines += ""
    plan.shares.forEach { share ->
        val amount = money(share.shareMinor, prefs)
        lines += if (share.paidMinor >= share.shareMinor && share.shareMinor > 0L) {
            stringResource(R.string.ellemma_share_paid, share.name, amount)
        } else {
            stringResource(R.string.ellemma_share_owes, share.name, amount)
        }
    }
    lines += ""
    lines += stringResource(R.string.ellemma_share_settlement)
    if (plan.transfers.isEmpty()) {
        lines += stringResource(R.string.ellemma_share_none)
    } else {
        plan.transfers.forEach { transfer ->
            lines += stringResource(
                R.string.ellemma_share_transfer,
                transfer.fromName,
                transfer.toName,
                money(transfer.amountMinor, prefs),
            )
        }
    }
    return lines.joinToString("\n")
}

@Composable
private fun money(amountMinor: Long, prefs: UserPreferences): String =
    NumberFormatter.formatMinorAmount(amountMinor, "EGP", prefs.useArabicDigits)
