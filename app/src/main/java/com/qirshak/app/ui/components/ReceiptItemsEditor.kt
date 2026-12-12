package com.qirshak.app.ui.components

import com.qirshak.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qirshak.app.domain.receipt.ReceiptItemDraft
import com.qirshak.app.domain.receipt.ReceiptItemsCalculator
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors

/**
 * The receipt line editor. Typing by hand is the main way a receipt gets
 * recorded, so every row is one tap away from being filled: name, optional
 * quantity, price. The footer shows what the lines add up to and, when that
 * differs from the total typed above, the gap.
 */
@Composable
fun ReceiptItemsEditor(
    items: List<ReceiptItemDraft>,
    totalMinor: Long,
    currencyLabel: String,
    onChange: (List<ReceiptItemDraft>) -> Unit,
    onUseSum: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalDashColors.current
    val sumMinor = ReceiptItemsCalculator.sumMinor(items)
    val diff = ReceiptItemsCalculator.differenceMinor(sumMinor, totalMinor)
    val focusRequesters = remember { mutableStateMapOf<Int, FocusRequester>() }
    var lastAdded by remember { mutableStateOf(-1) }

    LaunchedEffect(items.size, lastAdded) {
        if (lastAdded in items.indices) focusRequesters[lastAdded]?.requestFocus()
    }

    fun update(index: Int, transform: (ReceiptItemDraft) -> ReceiptItemDraft) {
        onChange(items.mapIndexed { i, draft -> if (i == index) transform(draft) else draft })
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.items_section_title),
                style = DashType.sectionTitle,
                color = colors.ink,
            )
            Text(
                text = stringResource(R.string.items_add),
                style = DashType.sectionAction,
                color = colors.accent,
                modifier = Modifier
                    .testTag("add_item_btn")
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .then(
                        Modifier.clickable {
                            lastAdded = items.size
                            onChange(items + ReceiptItemDraft())
                        },
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.hair2.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
                .testTag("receipt_items_editor"),
        ) {
            items.forEachIndexed { index, draft ->
                if (index > 0) DashRule()
                ItemRow(
                    index = index,
                    draft = draft,
                    focusRequester = focusRequesters.getOrPut(index) { FocusRequester() },
                    onNameChange = { v -> update(index) { it.copy(name = v) } },
                    onQuantityChange = { v -> update(index) { it.copy(quantityText = v) } },
                    onPriceChange = { v -> update(index) { it.copy(priceText = v) } },
                    onRemove = { onChange(items.filterIndexed { i, _ -> i != index }) },
                )
            }

            if (items.isEmpty()) {
                Text(
                    text = stringResource(R.string.items_hint_empty),
                    style = DashType.rowSubtitle,
                    color = colors.ink3,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                )
            }

            if (items.isNotEmpty()) {
                DashRule()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.items_sum), style = DashType.rowSubtitle, color = colors.ink2)
                    Text(
                        text = "\u2066${ReceiptItemsCalculator.formatMinor(sumMinor)} $currencyLabel\u2069",
                        style = DashType.rowAmount,
                        color = colors.ink,
                    )
                }
                if (diff != 0L) {
                    val signed = if (diff > 0) "+${ReceiptItemsCalculator.formatMinor(diff)}" else
                        "-${ReceiptItemsCalculator.formatMinor(-diff)}"
                    val label = if (diff > 0) stringResource(R.string.items_over_total) else stringResource(R.string.items_under_total)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, style = DashType.rowSubtitle, color = colors.accent)
                        Text(
                            text = "\u2066$signed $currencyLabel\u2069",
                            style = DashType.rowAmount,
                            color = colors.accent,
                            modifier = Modifier.testTag("items_difference"),
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Text(
                        text = stringResource(R.string.items_use_sum),
                        style = DashType.sectionAction,
                        color = colors.accent,
                        modifier = Modifier
                            .testTag("use_sum_btn")
                            .padding(vertical = 4.dp)
                            .then(
                                Modifier.clickable { onUseSum(sumMinor) },
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemRow(
    index: Int,
    draft: ReceiptItemDraft,
    focusRequester: FocusRequester,
    onNameChange: (String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onRemove: () -> Unit,
) {
    val colors = LocalDashColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompactField(
            value = draft.name,
            placeholder = stringResource(R.string.items_name_ph),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .testTag("item_name_$index"),
            onValueChange = onNameChange,
            keyboardType = KeyboardType.Text,
        )
        Spacer(modifier = Modifier.width(6.dp))
        CompactField(
            value = draft.quantityText,
            placeholder = stringResource(R.string.items_qty_ph),
            modifier = Modifier
                .width(52.dp)
                .testTag("item_qty_$index"),
            onValueChange = onQuantityChange,
            keyboardType = KeyboardType.Decimal,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.width(6.dp))
        CompactField(
            value = draft.priceText,
            placeholder = stringResource(R.string.items_price_ph),
            modifier = Modifier
                .width(66.dp)
                .testTag("item_price_$index"),
            onValueChange = onPriceChange,
            keyboardType = KeyboardType.Decimal,
            textAlign = TextAlign.End,
        )
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .size(30.dp)
                .testTag("item_remove_$index"),
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.items_remove),
                tint = colors.ink3,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun CompactField(
    value: String,
    placeholder: String,
    modifier: Modifier,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    textAlign: TextAlign = TextAlign.Start,
) {
    val colors = LocalDashColors.current
    Box(
        modifier = modifier
            .height(38.dp)
            .background(colors.bg, RoundedCornerShape(3.dp))
            .border(1.dp, colors.hair2.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = DashType.rowSubtitle,
                color = colors.ink3,
                textAlign = textAlign,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = DashType.rowTitle.merge(TextStyle(color = colors.ink, textAlign = textAlign)),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
