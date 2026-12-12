package com.qirshak.app.ui.components

import com.qirshak.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.sp
import com.qirshak.app.ui.theme.DashColors
import com.qirshak.app.ui.theme.ReadexProFontFamily
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors

/** 1dp hairline rule. */
@Composable
fun DashRule(modifier: Modifier = Modifier) {
    val c = LocalDashColors.current
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(c.hair)
    )
}

/**
 * أيقونة عملة مرسومة بإيدينا (مش أيقونة جاهزة): دايرة + حلقة داخلية + شرطة في النص.
 * مفيش حروف جواها خالص.
 */
@Composable
fun CoinMark(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = this.size.minDimension * 0.10f
        drawCircle(
            color = color,
            radius = this.size.minDimension / 2f - stroke / 2f,
            style = Stroke(width = stroke),
        )
        drawCircle(
            color = color.copy(alpha = 0.55f),
            radius = this.size.minDimension * 0.22f,
            style = Stroke(width = stroke * 0.8f),
        )
        drawLine(
            color = color.copy(alpha = 0.65f),
            start = Offset(center.x, this.size.height * 0.32f),
            end = Offset(center.x, this.size.height * 0.68f),
            strokeWidth = stroke * 0.7f,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Header block: أيقونة العملة + الاسم على حرف البداية (يمين في RTL)،
 * وأزرار العين والإعدادات على الحرف التاني، وتحتها التاريخ بخط صغير.
 */
@Composable
fun DashHeader(
    wordmark: String,
    date: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = LocalDashColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoinMark(color = c.gold)
            Spacer(Modifier.width(8.dp))
            Text(text = wordmark, style = DashType.wordmark, color = c.ink, maxLines = 1)
            Spacer(Modifier.weight(1f))
            actions()
        }
        Text(
            text = date,
            style = DashType.date,
            color = c.ink3,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, end = 8.dp),
            textAlign = TextAlign.End,
        )
    }
}

private @Composable
fun HeroMetaText(label: String, value: String, color: Color) {
    Text(
        text = buildAnnotatedString {
            append(label)
            if (value.isNotEmpty()) {
                append(" ")
                withStyle(SpanStyle(fontWeight = FontWeight.Medium)) { append(value) }
            }
        },
        style = DashType.heroMeta,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Full-bleed hero slab: label, big tabular number + unit, meter, and two meta readouts.
 * [ratio] must be computed from real data; it is never a fixed value.
 */
@Composable
fun HeroSlab(
    label: String,
    amount: String,
    ratio: Float,
    metaStartLabel: String,
    metaStartValue: String,
    metaEndLabel: String,
    metaEndValue: String,
    modifier: Modifier = Modifier,
    unit: String = stringResource(R.string.dash_currency_unit),
    compact: Boolean = false,
) {
    val c = LocalDashColors.current
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current

    fun heroAnnotated(sizeSp: Int): androidx.compose.ui.text.AnnotatedString = buildAnnotatedString {
        withStyle(
            SpanStyle(
                fontSize = sizeSp.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.03f).em,
                color = c.heroInk,
            )
        ) { append(amount) }
        append("  ")
        withStyle(SpanStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, color = c.heroInk2)) { append(unit) }
    }

    BoxWithConstraints(
        // هادية: من غير كارت ولا fill، المساحة والخطوط الرفيعة هي الفواصل.
        modifier = modifier.fillMaxWidth()
    ) {
        val available = maxWidth - 40.dp
        val candidates = if (compact) listOf(54, 48, 42, 36, 30) else listOf(70, 62, 54, 46, 40, 34)
        val chosen = candidates.firstOrNull { size ->
            with(density) {
                measurer.measure(heroAnnotated(size), style = TextStyle(fontFamily = ReadexProFontFamily), maxLines = 1)
                    .size.width.toDp() <= available
            }
        } ?: 30

        Column(
            Modifier
                .fillMaxWidth()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = if (compact) 18.dp else 26.dp,
                    bottom = if (compact) 16.dp else 20.dp,
                )
        ) {
            Text(
                text = label,
                style = DashType.heroLabel,
                color = c.heroInk2,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            // الرقم والوحدة في صف واحد بخط أساس واحد: الوحدة مش بتنزل سطر لوحدها في RTL.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (compact) 8.dp else 10.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                // في RTL أول عنصر بيروح يمين، فبنحط الوحدة الأول عشان تظهر بعد الرقم (رقم ثم ج.م).
                // نفس خط الأساس بالظبط، ومش لازق في شريط التقدم.
                Text(
                    text = unit,
                    style = DashType.heroUnit,
                    color = c.heroInk2,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = amount,
                    style = DashType.heroNumber.copy(
                        fontSize = chosen.sp,
                        lineHeight = (chosen + 8).sp,
                    ),
                    color = c.heroInk,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = if (compact) 18.dp else 24.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(c.heroTrack)
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(ratio.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(2.dp))
                        .background(c.meterFill)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                HeroMetaText(label = metaStartLabel, value = metaStartValue, color = c.heroInk2)
                HeroMetaText(label = metaEndLabel, value = metaEndValue, color = c.heroInk2)
            }
        }
    }
}

/** صف hairline واحد: التسمية على اليمين والرقم على الشمال، من غير أي كارت حواليهم. */
@Composable
fun DashStatRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val c = LocalDashColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base }
    ) {
        DashRule()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 20.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = DashType.rowTitle,
                color = c.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                style = DashType.rowAmount,
                color = if (accent) c.accent else c.ink,
                maxLines = 1,
                textAlign = TextAlign.End,
            )
        }
    }
}

data class DashCell(
    val label: String,
    val value: String,
    val meta: String? = null,
    val accent: Boolean = false,
)

/** 2 x N readout grid: 1dp gaps over a hair background are the rules. */
@Composable
fun ReadoutGrid(cells: List<DashCell>, modifier: Modifier = Modifier) {
    val c = LocalDashColors.current
    val rows = cells.chunked(2)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.hair)
            .padding(top = 1.dp)
    ) {
        rows.forEachIndexed { rowIndex, rowCells ->
            if (rowIndex > 0) {
                Spacer(Modifier.height(1.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                rowCells.forEachIndexed { cellIndex, cell ->
                    if (cellIndex > 0) {
                        Spacer(Modifier.width(1.dp))
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(c.bg)
                            .padding(start = 20.dp, end = 20.dp, top = 15.dp, bottom = 16.dp)
                    ) {
                        Text(text = cell.label, style = DashType.cellLabel, color = c.ink3, maxLines = 1)
                        Text(
                            text = cell.value,
                            style = DashType.cellValue,
                            color = if (cell.accent) c.accent else c.ink,
                            maxLines = 1,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                        if (cell.meta != null) {
                            Text(
                                text = cell.meta,
                                style = DashType.cellMeta,
                                color = c.ink3,
                                maxLines = 1,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
                if (rowCells.size == 1) {
                    Spacer(Modifier.width(1.dp))
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(c.bg)
                    )
                }
            }
        }
    }
}

@Composable
fun DashSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val c = LocalDashColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = DashType.sectionTitle, color = c.ink, maxLines = 1)
        Spacer(Modifier.weight(1f))
        if (action != null) {
            Text(
                text = action,
                style = DashType.sectionAction,
                color = c.accent,
                maxLines = 1,
                modifier = if (onAction != null) Modifier.clickable { onAction() } else Modifier,
            )
        }
    }
}

/** Flat list row: title · subtitle on one line, amount at the inline-end, top hairline rule. */
@Composable
fun DashListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    amount: String? = null,
    muted: Boolean = false,
    accentAmount: Boolean = false,
    showTopRule: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val c = LocalDashColors.current
    Column(modifier.fillMaxWidth()) {
        if (showTopRule) DashRule()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
                .padding(start = 20.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = DashType.rowTitle,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.width(7.dp))
                Text(
                    text = subtitle,
                    style = DashType.rowSubtitle,
                    color = c.ink3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!amount.isNullOrBlank()) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = amount,
                    style = DashType.rowAmount,
                    color = when {
                        accentAmount -> c.accent
                        muted -> c.ink2
                        else -> c.ink
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

/** Upcoming block: 3dp accent bar on the inline-start edge, title/sub and amount. */
@Composable
fun UpcomingBlock(
    title: String,
    sub: String,
    amount: String,
    modifier: Modifier = Modifier,
) {
    val c = LocalDashColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(start = 20.dp, end = 20.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(c.accent)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = DashType.upcomingTitle, color = c.ink, maxLines = 1)
            if (sub.isNotBlank()) {
                Text(
                    text = sub,
                    style = DashType.upcomingSub,
                    color = c.ink3,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(text = amount, style = DashType.upcomingAmount, color = c.ink, maxLines = 1)
    }
}

data class DashBill(val label: String, val value: String)

/** Bill strip: 4 equal cells, 1dp gaps over hair, rules top and bottom. */
@Composable
fun BillStrip(items: List<DashBill>, modifier: Modifier = Modifier) {
    val c = LocalDashColors.current
    Column(modifier.fillMaxWidth()) {
        DashRule()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .background(c.hair)
                .padding(top = 1.dp, bottom = 1.dp),
        ) {
            items.forEachIndexed { index, item ->
                if (index > 0) {
                    Spacer(Modifier.width(1.dp))
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(c.bg)
                        .padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 10.dp)
                ) {
                    Text(text = item.label, style = DashType.billLabel, color = c.ink3, maxLines = 1)
                    Text(
                        text = item.value,
                        style = DashType.billValue,
                        color = c.ink,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
        DashRule()
    }
}

/** Report category row: fixed label column, proportional bar, amount + percentage. */
@Composable
fun DashCategoryRow(
    label: String,
    amount: String,
    pct: String,
    ratio: Float,
    modifier: Modifier = Modifier,
) {
    val c = LocalDashColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .padding(start = 20.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = DashType.catLabel,
            color = c.ink2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(62.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(c.hair)
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(3.dp))
                    .background(c.accent)
            )
        }
        Spacer(Modifier.width(10.dp))
        Row(
            modifier = Modifier.width(86.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = pct, style = DashType.catPct, color = c.ink3, maxLines = 1)
            Spacer(Modifier.width(6.dp))
            Text(text = amount, style = DashType.catAmount, color = c.ink, maxLines = 1)
        }
    }
}

/** Primary CTA: 48dp, 4dp radius, accent fill, white label, trailing arrow. */
@Composable
fun DashPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalDashColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(c.accent)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = DashType.button, color = Color.White, maxLines = 1)
        Spacer(Modifier.width(9.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp),
        )
    }
}

/** Small print under a screen. */
@Composable
fun DashNote(text: String, modifier: Modifier = Modifier) {
    val c = LocalDashColors.current
    Text(
        text = text,
        style = DashType.note,
        color = c.ink3,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
    )
}

/** Vertical breathing room between sections. */
@Composable
fun DashGap(height: Int = 12) {
    Spacer(Modifier.height(height.dp))
}

/** Unit label used next to a hero number, kept here so screens stay consistent. */

/** Plain tabular amount: western digits, 2 decimals, comma thousands. No currency unit. */
fun dashMoney(minor: Long): String {
    val nf = java.text.NumberFormat.getNumberInstance(java.util.Locale.US)
    nf.minimumFractionDigits = 2
    nf.maximumFractionDigits = 2
    nf.isGroupingUsed = true
    return nf.format(minor / 100.0)
}

data class DashNavItem(
    val label: String,
    val icon: ImageVector,
    val testTag: String,
)

/** Bottom nav: 56dp, hairline top, 5 equal items, active item in accent. */
@Composable
fun DashNavBar(
    items: List<DashNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val c = LocalDashColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.navBg)
            .navigationBarsPadding()
    ) {
        DashRule()
        Row(Modifier
            .fillMaxWidth()
            .height(56.dp)
        ) {
            items.forEachIndexed { index, item ->
                val active = index == selectedIndex
                val tint = if (active) c.accent else c.ink3
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(index) }
                        .testTag(item.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        style = if (active) DashType.navLabelActive else DashType.navLabel,
                        color = tint,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            if (action != null) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(68.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    action()
                }
            }
        }
    }
}

/**
 * Direction 2 top bar: flat page colour, ink title, no elevation, one hairline underneath.
 * Same parameter surface as Material3 TopAppBar so screens can swap it in place.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DashTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    expandedHeight: androidx.compose.ui.unit.Dp = androidx.compose.material3.TopAppBarDefaults.TopAppBarExpandedHeight,
    windowInsets: androidx.compose.foundation.layout.WindowInsets = androidx.compose.material3.TopAppBarDefaults.windowInsets,
    colors: androidx.compose.material3.TopAppBarColors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(),
    scrollBehavior: androidx.compose.material3.TopAppBarScrollBehavior? = null,
) {
    val c = LocalDashColors.current
    Column {
        androidx.compose.material3.TopAppBar(
            title = title,
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            expandedHeight = expandedHeight,
            windowInsets = windowInsets,
            colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                containerColor = c.bg,
                scrolledContainerColor = c.bg,
                titleContentColor = c.ink,
                navigationIconContentColor = c.ink,
                actionIconContentColor = c.ink,
            ),
            scrollBehavior = scrollBehavior,
        )
        DashRule()
    }
}

/** Flat filter chip: accent fill when selected, hairline outline otherwise. 3dp radius. */
@Composable
fun DashChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalDashColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(if (selected) c.accent else Color.Transparent)
            .then(
                if (selected) Modifier
                else Modifier.border(1.dp, c.hair2, RoundedCornerShape(3.dp))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            style = DashType.rowSubtitle,
            color = if (selected) c.heroInk else c.ink2,
            maxLines = 1,
        )
    }
}

/** Flat search row: glyph, placeholder/value, clear, and a hairline underneath. */
@Composable
fun DashSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    clearDescription: String = "",
    searchDescription: String = "",
) {
    val c = LocalDashColors.current
    Column(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = searchDescription,
                tint = c.ink3,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = DashType.rowTitle.copy(color = c.ink),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(c.accent),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (value.isEmpty()) {
                        Text(text = hint, style = DashType.rowTitle, color = c.ink3, maxLines = 1)
                    }
                    inner()
                },
            )
            if (value.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = clearDescription,
                    tint = c.ink3,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onValueChange("") },
                )
            }
        }
        DashRule()
    }
}
