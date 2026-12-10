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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("add_rule_btn")) {
                        Icon(Icons.Filled.Add, contentDescription = "إضافة قاعدة")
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
                item {
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إضافة قاعدة تصنيف جديدة")
                    }
                }

                if (rules.isNotEmpty()) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("بحث في قواعد التصنيف...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "مسح")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rules_search_input"),
                            shape = RoundedCornerShape(14.dp),
                        )
                    }
                }

                if (filteredRules.isEmpty()) {
                    item {
                        if (searchQuery.isNotBlank()) {
                            EmptyStateCard(
                                title = "لم يتم العثور على نتائج",
                                subtitle = "لا توجد قواعد تطابق كلمة البحث «$searchQuery».",
                            )
                        } else {
                            EmptyStateCard(
                                title = "مفيش قواعد مخصصة لسه",
                                subtitle = "أضف قواعد هنا أو اضغط «علّمني» داخل أي حركة ليتعلّم التطبيق تصنيف العمليات تلقائيًا على جهازك.",
                            )
                        }
                    }
                } else {
                    items(filteredRules, key = { it.id }) { rule ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rule_card_${rule.id}")
                                .clickable { editingRule = rule },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.pattern,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "← ${catMap[rule.categoryId]?.name ?: "أخرى"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                        ) {
                                            Text(
                                                text = if (rule.source == RuleSource.USER) "يدوي" else "متعلمة (${NumberFormatter.formatInt(rule.hits, prefs.useArabicDigits)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                        if (rule.isRegex) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                            ) {
                                                Text(
                                                    text = "Regex",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { editingRule = rule }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "تعديل القاعدة")
                                    }
                                    IconButton(onClick = { deletingRule = rule }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف القاعدة")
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
        var pattern by remember { mutableStateOf("") }
        var selectedCatId by remember { mutableLongStateOf(categories.firstOrNull()?.id ?: 1L) }
        var isRegex by remember { mutableStateOf(false) }
        var validationError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("قاعدة تصنيف جديدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pattern,
                        onValueChange = {
                            pattern = it
                            validationError = null
                        },
                        label = { Text("اسم التاجر أو الكلمة") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_rule_pattern_input"),
                    )
                    Text("اختر التصنيف:", style = MaterialTheme.typography.labelMedium)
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
                        Text("استخدام تعبير نمطي (Regex)", style = MaterialTheme.typography.bodyMedium)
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
                            pattern.isBlank() -> validationError = "يرجى إدخال اسم التاجر أو الكلمة"
                            isRegex && runCatching { Regex(pattern.trim()) }.isFailure -> {
                                validationError = "صيغة التعبير النمطي (Regex) غير صحيحة"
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
        var validationError by remember(rule) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingRule = null },
            title = { Text("تعديل قاعدة التصنيف") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pattern,
                        onValueChange = {
                            pattern = it
                            validationError = null
                        },
                        label = { Text("اسم التاجر أو الكلمة") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_rule_pattern_input"),
                    )
                    Text("اختر التصنيف:", style = MaterialTheme.typography.labelMedium)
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
                        Text("استخدام تعبير نمطي (Regex)", style = MaterialTheme.typography.bodyMedium)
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
                            pattern.isBlank() -> validationError = "يرجى إدخال اسم التاجر أو الكلمة"
                            isRegex && runCatching { Regex(pattern.trim()) }.isFailure -> {
                                validationError = "صيغة التعبير النمطي (Regex) غير صحيحة"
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
            onDismissRequest = { deletingRule = null },
            title = { Text("تأكيد حذف القاعدة") },
            text = {
                Text("هل أنت متأكد من حذف قاعدة «${rule.pattern}»؟ لن يتم تصنيف العمليات القادمة بهذا الاسم تلقائيًا.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRule(rule)
                        deletingRule = null
                    },
                    modifier = Modifier.testTag("confirm_delete_rule_btn"),
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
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
