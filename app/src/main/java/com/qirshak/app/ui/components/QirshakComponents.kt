package com.qirshak.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Atm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.core.graphics.toColorInt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.core.util.CurrencyConverter
import com.qirshak.app.core.util.FiscalDateUtils
import com.qirshak.app.core.util.NumberFormatter
import com.qirshak.app.data.local.entity.AccountEntity
import com.qirshak.app.data.local.entity.CategoryEntity
import com.qirshak.app.data.local.entity.TransactionEntity
import com.qirshak.app.data.local.entity.TransactionSource
import com.qirshak.app.data.local.entity.TransactionType
import com.qirshak.app.data.preferences.AppIconChoice
import com.qirshak.app.data.preferences.UserPreferences
import com.qirshak.app.ui.theme.LocalQirshakColors
import com.qirshak.app.ui.theme.QirshakGreenDeep
import androidx.compose.ui.res.stringResource

object CategoryIconMapper {
    fun iconFor(key: String): ImageVector = when (key) {
        "restaurant" -> Icons.Filled.Restaurant
        "shopping_cart" -> Icons.Filled.ShoppingCart
        "directions_car" -> Icons.Filled.DirectionsCar
        "local_gas_station" -> Icons.Filled.LocalGasStation
        "receipt_long" -> Icons.AutoMirrored.Filled.ReceiptLong
        "wifi" -> Icons.Filled.Wifi
        "home" -> Icons.Filled.Home
        "medical_services" -> Icons.Filled.MedicalServices
        "school" -> Icons.Filled.School
        "movie" -> Icons.Filled.Movie
        "checkroom" -> Icons.Filled.Checkroom
        "volunteer_activism" -> Icons.Filled.VolunteerActivism
        "calendar_month" -> Icons.Filled.CalendarMonth
        "swap_horiz" -> Icons.Filled.SwapHoriz
        "atm" -> Icons.Filled.Atm
        "payments" -> Icons.Filled.Payments
        "call_received" -> Icons.AutoMirrored.Filled.CallReceived
        "savings" -> Icons.Filled.Savings
        else -> Icons.Filled.Category
    }

    fun colorFor(hex: String, fallback: Color = QirshakGreenDeep): Color =
        runCatching { Color(hex.toColorInt()) }
            .getOrDefault(fallback)

    fun sourceLabel(source: TransactionSource, context: android.content.Context): String = when (source) {
        TransactionSource.MANUAL -> context.getString(R.string.src_manual)
        TransactionSource.SMS -> context.getString(R.string.src_sms)
        TransactionSource.NOTIFICATION -> context.getString(R.string.src_notification)
        TransactionSource.VOICE -> context.getString(R.string.src_voice)
        TransactionSource.RECEIPT -> context.getString(R.string.src_receipt)
        TransactionSource.SUBSCRIPTION -> context.getString(R.string.source_subscription)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionItemCard(
    tx: TransactionEntity,
    category: CategoryEntity?,
    account: AccountEntity?,
    prefs: UserPreferences,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isArabicUi = com.qirshak.app.core.util.LocaleController.isArabicUi()
    val qirshakColors = LocalQirshakColors.current
    val catColor = category?.let { CategoryIconMapper.colorFor(it.colorHex, MaterialTheme.colorScheme.primary) }
        ?: MaterialTheme.colorScheme.primary
    val isIncome = tx.type == TransactionType.INCOME
    // direction 2: spending is ink, only income carries a colour
    val amountColor = if (isIncome) qirshakColors.income else com.qirshak.app.ui.theme.LocalDashColors.current.ink
    val sign = if (isIncome) "+" else "-"
    val formattedPrimary = if (prefs.isPrivacyMaskEnabled) {
        "••••"
    } else {
        "\u2066$sign${NumberFormatter.formatMinorAmount(tx.amount, tx.currency, prefs.useArabicDigits, isArabicLocale = isArabicUi)}\u2069"
    }

    val convertedSecondary = if (prefs.isPrivacyMaskEnabled) {
        null
    } else if (prefs.secondaryCurrencyEnabled && tx.currency != prefs.secondaryCurrency) {
        val egp = CurrencyConverter.toEgpMinor(tx.amount, tx.currency, prefs.ratesMap())
        val sec = CurrencyConverter.fromEgpMinor(egp, prefs.secondaryCurrency, prefs.ratesMap())
        NumberFormatter.formatMinorAmount(sec, prefs.secondaryCurrency, prefs.useArabicDigits, isArabicLocale = isArabicUi)
    } else if (tx.currency != "EGP") {
        val egp = CurrencyConverter.toEgpMinor(tx.amount, tx.currency, prefs.ratesMap())
        NumberFormatter.formatMinorAmount(egp, "EGP", prefs.useArabicDigits, isArabicLocale = isArabicUi)
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("transaction_item_${tx.id}")
            .clickable(onClick = onClick),
    ) {
        com.qirshak.app.ui.components.DashRule()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(26.dp),
                contentAlignment = Alignment.Center,
            ) {
                QirshakGlyphIcon(
                    glyph = categoryGlyph(category?.icon ?: "category"),
                    tint = catColor,
                    size = 19.dp,
                )
            }
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.merchant.ifBlank { category?.let { com.qirshak.app.core.util.LocaleController.localizedCategoryName(it, context) } ?: stringResource(R.string.tx_unknown_title) },
                    style = com.qirshak.app.ui.theme.DashType.rowTitle,
                    color = com.qirshak.app.ui.theme.LocalDashColors.current.ink,
                )
                Spacer(modifier = Modifier.height(2.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = category?.let { com.qirshak.app.core.util.LocaleController.localizedCategoryName(it, context) } ?: stringResource(R.string.label_other),
                        style = com.qirshak.app.ui.theme.DashType.rowSubtitle,
                        color = com.qirshak.app.ui.theme.LocalDashColors.current.ink3,
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = FiscalDateUtils.formatArabicDate(tx.timestamp, prefs.useArabicDigits, isArabic = com.qirshak.app.core.util.LocaleController.isArabicUi()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (tx.source != TransactionSource.MANUAL) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = CategoryIconMapper.sourceLabel(tx.source, context),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (tx.needsReview) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = qirshakColors.warning.copy(alpha = 0.18f),
                        ) {
                            Text(
                                text = stringResource(R.string.tx_needs_review),
                                style = MaterialTheme.typography.labelSmall,
                                color = qirshakColors.warning,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (account != null || tx.note.isNotBlank()) {
                    Text(
                        text = listOfNotNull(account?.name, tx.note.takeIf { it.isNotBlank() }).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = amountColor,
                )
                if (convertedSecondary != null) {
                    Text(
                        text = "≈ $convertedSecondary",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun ExpandableSpeedDialFab(
    expanded: Boolean,
    onToggle: () -> Unit,
    onManual: () -> Unit,
    onVoice: () -> Unit,
    onCamera: () -> Unit,
    onPasteSms: () -> Unit,
    modifier: Modifier = Modifier,
    showButton: Boolean = true,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "fab_rotation",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SpeedDialItem(
                    label = stringResource(R.string.fab_paste_sms),
                    icon = Icons.Filled.Sms,
                    tag = "fab_paste_sms",
                    onClick = {
                        onToggle()
                        onPasteSms()
                    },
                )
                SpeedDialItem(
                    label = stringResource(R.string.fab_camera),
                    icon = Icons.Filled.CameraAlt,
                    tag = "fab_camera",
                    onClick = {
                        onToggle()
                        onCamera()
                    },
                )
                SpeedDialItem(
                    label = stringResource(R.string.fab_voice),
                    icon = Icons.Filled.Mic,
                    tag = "fab_voice",
                    onClick = {
                        onToggle()
                        onVoice()
                    },
                )
                SpeedDialItem(
                    label = stringResource(R.string.label_manual),
                    icon = Icons.Filled.Edit,
                    tag = "fab_manual",
                    onClick = {
                        onToggle()
                        onManual()
                    },
                )
            }
        }

        if (showButton) {
            FloatingActionButton(
                onClick = onToggle,
                // أصغر وأهدى: زمردي غامق بدل الأخضر الفاتح، وradius متناسق مع باقي العناصر.
                containerColor = com.qirshak.app.ui.theme.QirshakGreenDeep,
                contentColor = androidx.compose.ui.graphics.Color.White,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("main_add_fab"),
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.Close else Icons.Filled.Add,
                    contentDescription = stringResource(R.string.fab_add_tx),
                    modifier = Modifier.rotate(rotation),
                )
            }
        }
    }
}

@Composable
private fun SpeedDialItem(
    label: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 3.dp,
            modifier = Modifier.clickable(onClick = onClick),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.testTag(tag),
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_wallet),
                contentDescription = title,
                modifier = Modifier
                    .size(148.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun QirshakLogoImage(
    appIcon: AppIconChoice,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp,
    contentDescription: String? = null,
) {
    val isDark = LocalQirshakColors.current.isDark
    val resId = when (appIcon) {
        AppIconChoice.WALLET_C2 -> if (isDark) R.drawable.qirshak_c2_dark_logo_ else R.drawable.qirshak_c2_light_logo_
        AppIconChoice.COINS_C1 -> if (isDark) R.drawable.qirshak_c1_dark_logo_ else R.drawable.qirshak_c1_light_logo_
    }
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius)),
        contentScale = ContentScale.Crop,
    )
}
