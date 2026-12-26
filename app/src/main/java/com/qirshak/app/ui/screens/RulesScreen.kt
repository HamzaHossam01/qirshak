package com.qirshak.app.ui.screens

import com.qirshak.app.ui.components.dialogTestTags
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.qirshak.app.ui.components.DashNote
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.components.DashSearchField
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.MerchantRuleEntity
import com.qirshak.app.data.local.entity.RuleSource
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.domain.categorizer.RuleEngine
import com.qirshak.app.ui.components.EmptyStateCard
import com.qirshak.app.ui.components.inputSafeDialogProperties

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RulesScreen(
    rules: List<MerchantRuleEntity>,
    categories: List<CategoryEntity>,
    prefs: UserPreferences,
    onSaveRule: (pattern: String, categoryId: Long, isRegex: Boolean) -> Unit,
    onUpdateRule: (MerchantRuleEntity) -> Unit = {},
    onDeleteRule: (MerchantRuleEntity) -> Unit,
    onBack: () -> Unit,
) {
    val catMap = remember(categories) { categories.associateBy { it.id } }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    val dash = LocalDashColors.current
    var editingRule by remember { mutableStateOf<MerchantRuleEntity?>(null) }
    var deletingRule by remember { mutableStateOf<MerchantRuleEntity?>(null) }

    val filteredRules = remember(rules, searchQuery, catMap) {
        val q = RuleEngine.normalizeArabic(searchQuery)
        if (q.isBlank()) {
            rules
        } else {
            rules.filter { rule ->
                RuleEngine.normalizeArabic(rule.pattern).contains(q) ||
                    (catMap[rule.categoryId]?.name?.let { RuleEngine.normalizeArabic(it).contains(q) } ?: false)
            }
        }
    }

    Scaffold(
        topBar = {
            DashTopAppBar(
                title = { Text(stringResource(R.string.screen_rules)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("rules_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                    }
                },
                actions = {
                    IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("add_rule_btn")) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.rules_add_cd))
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
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (rules.isNotEmpty()) {
                    item {
                        DashSearchField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            hint = stringResource(R.string.rules_search_hint),
                            clearDescription = stringResource(R.string.rules_search_clear),
                            searchDescription = stringResource(R.string.rules_search_cd),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                                .testTag("rules_search_input"),
                        )
                    }
                }

                if (filteredRules.isEmpty()) {
                    item {
                        DashNote(
                            text = if (searchQuery.isNotBlank()) {
                                stringResource(R.string.rules_no_match, searchQuery)
                            } else {
                                stringResource(R.string.rules_empty)
                            },
                        )
                    }
                } else {
                    items(filteredRules, key = { it.id }) { rule ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rule_card_${rule.id}")
                                .clickable { editingRule = rule },
                        ) {
                            DashRule()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.pattern,
                                        style = DashType.rowTitle,
                                        color = dash.ink,
                                    )
                                    val sub = buildString {
                                        append("← ")
                                        append(catMap[rule.categoryId]?.name ?: stringResource(R.string.label_other))
                                        append(" · ")
                                        append(
                                            if (rule.source == RuleSource.USER) {
                                                stringResource(R.string.label_manual)
                                            } else {
                                                stringResource(R.string.rules_learned, NumberFormatter.formatInt(rule.hits, prefs.useArabicDigits))
                                            }
                                        )
                                        if (rule.isRegex) append(" · Regex")
                                    }
                                    Text(
                                        text = sub,
                                        style = DashType.rowSubtitle,
                                        color = dash.ink3,
                                    )
                                }
                                IconButton(onClick = { editingRule = rule }) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = stringResource(R.string.rules_edit_cd),
                                        tint = dash.ink3,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(onClick = { deletingRule = rule }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = stringResource(R.string.rules_delete_cd),
                                        tint = dash.ink3,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var pattern by remember { mutableStateOf("") }
        var selectedCatId by remember { mutableLongStateOf(categories.firstOrNull()?.id ?: 1L) }
        var isRegex by remember { mutableStateOf(false) }
        val context = androidx.compose.ui.platform.LocalContext.current
        var validationError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            properties = inputSafeDialogProperties(pattern.isNotBlank()),

            modifier = Modifier.dialogTestTags(),
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringResource(R.string.rules_new_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pattern,
                        onValueChange = {
                            pattern = it
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.label_merchant_or_word)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_rule_pattern_input"),
                    )
                    Text(stringResource(R.string.label_pick_category), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCatId == cat.id,
                                onClick = { selectedCatId = cat.id },
                                label = { Text(cat.name) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.label_use_regex), style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = isRegex,
                            onCheckedChange = {
                                isRegex = it
                                validationError = null
                            },
                        )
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
                TextButton(
                    onClick = {
                        when {
                            pattern.isBlank() -> validationError = context.getString(R.string.rules_error_empty)
                            isRegex && runCatching { Regex(pattern.trim()) }.isFailure -> {
                                validationError = context.getString(R.string.rules_error_regex)
                            }
                            else -> {
                                onSaveRule(pattern, selectedCatId, isRegex)
                                showAddDialog = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_save_rule_btn"),
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (editingRule != null) {
        val rule = editingRule!!
        var pattern by remember(rule) { mutableStateOf(rule.pattern) }
        var selectedCatId by remember(rule) { mutableLongStateOf(rule.categoryId) }
        var isRegex by remember(rule) { mutableStateOf(rule.isRegex) }
        val context = androidx.compose.ui.platform.LocalContext.current
        var validationError by remember(rule) { mutableStateOf<String?>(null) }

        AlertDialog(
            properties = inputSafeDialogProperties(pattern.isNotBlank()),

            modifier = Modifier.dialogTestTags(),
            onDismissRequest = { editingRule = null },
            title = { Text(stringResource(R.string.rules_edit_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pattern,
                        onValueChange = {
                            pattern = it
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.label_merchant_or_word)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_rule_pattern_input"),
                    )
                    Text(stringResource(R.string.label_pick_category), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCatId == cat.id,
                                onClick = { selectedCatId = cat.id },
                                label = { Text(cat.name) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.label_use_regex), style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = isRegex,
                            onCheckedChange = {
                                isRegex = it
                                validationError = null
                            },
                        )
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
                TextButton(
                    onClick = {
                        when {
                            pattern.isBlank() -> validationError = context.getString(R.string.rules_error_empty)
                            isRegex && runCatching { Regex(pattern.trim()) }.isFailure -> {
                                validationError = context.getString(R.string.rules_error_regex)
                            }
                            else -> {
                                onUpdateRule(
                                    rule.copy(
                                        pattern = pattern.trim(),
                                        categoryId = selectedCatId,
                                        isRegex = isRegex,
                                        source = RuleSource.USER,
                                    )
                                )
                                editingRule = null
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_edit_rule_btn"),
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { editingRule = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (deletingRule != null) {
        val rule = deletingRule!!
        AlertDialog(
            modifier = Modifier.dialogTestTags(),
            onDismissRequest = { deletingRule = null },
            title = { Text(stringResource(R.string.rules_delete_title)) },
            text = {
                Text(stringResource(R.string.rules_delete_body, rule.pattern))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRule(rule)
                        deletingRule = null
                    },
                    modifier = Modifier.testTag("confirm_delete_rule_btn"),
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingRule = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}
