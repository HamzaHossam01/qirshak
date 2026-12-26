package com.qirshak.app.ui.screens

import com.qirshak.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qirshak.app.core.util.LocaleController
import com.qirshak.app.ui.components.DashRule
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors

/**
 * The first-run explanation: how قرشك catches expenses, what it needs from the person,
 * and what stops working when a permission is missing. Arabic first, English under it.
 */
private data class TutorialPage(
    val arabicTitle: String,
    val englishTitle: String,
    val arabicBody: List<String>,
    val englishBody: List<String>,
)

private val pages = listOf(
    TutorialPage(
        arabicTitle = "قرشك بيسجّل مصاريفك من غير ما تفتحه",
        englishTitle = "Qirshak records your spending without you opening it",
        arabicBody = listOf(
            "لما بنكك أو محفظتك تبعت إشعار فيه مبلغ، قرشك يقراه ويسجّله حركة على طول، ويصنّفها من اسم التاجر.",
            "ولو حبيت تسجّل بإيدك: زرار الإضافة، أو بالكلام، أو بصورة فاتورة، أو باستيراد كشف حساب أو ملف Excel من تطبيق مصاريف تاني.",
        ),
        englishBody = listOf(
            "When your bank or wallet posts a notification with an amount, Qirshak reads it, saves the expense and files it under a category from the merchant name.",
            "You can also add by hand, by voice, from a receipt photo, or by importing a statement or an Excel export from another expense app.",
        ),
    ),
    TutorialPage(
        arabicTitle = "إيه اللي قرشك محتاجه منك",
        englishTitle = "What Qirshak needs from you",
        arabicBody = listOf(
            "صلاحية «قراءة الإشعارات»: من غيرها مفيش لقط تلقائي. بتتفعّل من إعدادات أندرويد مرة واحدة.",
            "صلاحية الإشعارات: عشان ينبهك قبل ما تعدّي الميزانية، وللأقساط والفواتير.",
            "اختياري: استثناء قرشك من توفير البطارية، عشان ما يتقفلش في الخلفية.",
            "مش بنطلب رسايل SMS خالص، ومش بنقرا أي تطبيق مش انت ضفته بنفسك.",
        ),
        englishBody = listOf(
            "Notification access: without it there is no automatic capture. It is switched on once in Android settings.",
            "Notification permission: so the app can warn you before you pass a budget, and remind you about instalments and card bills.",
            "Optional: keep Qirshak out of battery optimisation so Android does not stop it in the background.",
            "We never ask for SMS access, and we never read an app you did not add yourself.",
        ),
    ),
    TutorialPage(
        arabicTitle = "إيه اللي مش هيشتغل من غير إذن",
        englishTitle = "What will not work without permission",
        arabicBody = listOf(
            "من غير «قراءة الإشعارات»: مفيش لقط تلقائي من البنك. الإضافة اليدوية والصوت وصورة الفاتورة والاستيراد شغالين عادي.",
            "من غير صلاحية الإشعارات: مفيش تنبيهات ميزانية ولا أقساط، بس كل الحسابات والتقارير شغالة.",
            "من غير استثناء البطارية: ممكن تتأخر بعض الحركات لحد ما تفتح التطبيق.",
        ),
        englishBody = listOf(
            "Without notification access: no automatic capture from your bank. Manual entry, voice, receipt photos and import still work.",
            "Without the notification permission: no budget or instalment alerts, but every total and report still works.",
            "Without the battery exception: some expenses may arrive late, when you next open the app.",
        ),
    ),
    TutorialPage(
        arabicTitle = "كل حاجة على جهازك",
        englishTitle = "Everything stays on your device",
        arabicBody = listOf(
            "مفيش حساب ومفيش سيرفر: حركاتك وفئاتك وميزانياتك متخزنة على الموبايل بس.",
            "النسخة الاحتياطية اختيارية ومشفّرة، ومزامنة درايف اختيارية وبتقفلها وقت ما تحب.",
            "سعر الذهب والعملات بس بيسألوا على النت، ولو مفيش نت بيفضل آخر سعر محفوظ.",
        ),
        englishBody = listOf(
            "No account, no server: your transactions, categories and budgets live on the phone only.",
            "Backup is optional and encrypted, and Drive sync is optional and can be switched off whenever you like.",
            "Only gold and currency prices go online, and the last saved price is used when you are offline.",
        ),
    ),
)

@Composable
fun OnboardingTutorialScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pageIndex by remember { mutableIntStateOf(0) }
    val page = pages[pageIndex.coerceIn(0, pages.lastIndex)]
    val colors = LocalDashColors.current
    val isLast = pageIndex >= pages.lastIndex
    // لغة واحدة بس: العربي لو الواجهة عربية، والإنجليزي لو الواجهة إنجليزية. قبل كده
    // كانت الصفحة بتعرض العربي وبعده نفس الكلام بالإنجليزي، فكان بيبان كأنه مكرر.
    val isArabicUi = LocaleController.isArabicUi()
    val pageTitle = if (isArabicUi) page.arabicTitle else page.englishTitle
    val pageBody = if (isArabicUi) page.arabicBody else page.englishBody
    val bullet = if (isArabicUi) "• " else "- "

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            // الشاشة دي بتتعرض بره الهيكل الأساسي، فلازم تاخد حواف النظام بنفسها:
            // من غيرها زرار «التالي» بيقع تحت شريط التنقل على أجهزة الإيماءات.
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp)
            .testTag("onboarding_tutorial"),
    ) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = DashType.heroNumberCompact,
            color = colors.ink,
        )
        Text(
            text = stringResource(R.string.tutorial_step, pageIndex + 1, pages.size),
            style = DashType.cellLabel,
            color = colors.ink3,
        )
        Spacer(modifier = Modifier.height(18.dp))
        DashRule()
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = pageTitle,
                style = DashType.sectionTitle.copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
                textAlign = TextAlign.Start,
            )
            pageBody.forEach { line ->
                Text(
                    text = bullet + line,
                    style = DashType.rowTitle,
                    color = colors.ink,
                )
            }
        }
        Text(
            text = stringResource(R.string.onboarding_flag_secure_note),
            style = DashType.rowSubtitle,
            color = colors.ink3,
        )
        DashRule()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onFinish,
                modifier = Modifier.testTag("tutorial_skip_btn"),
            ) {
                Text(stringResource(R.string.tutorial_skip), style = DashType.cellLabel, color = colors.ink3)
            }
            Spacer(modifier = Modifier.weight(1f))
            if (pageIndex > 0) {
                TextButton(
                    onClick = { pageIndex -= 1 },
                    modifier = Modifier.testTag("tutorial_back_btn"),
                ) {
                    Text(stringResource(R.string.tutorial_prev), style = DashType.cellLabel, color = colors.ink3)
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Button(
                onClick = {
                    if (isLast) onFinish() else pageIndex += 1
                },
                shape = RoundedCornerShape(3.dp),
                modifier = Modifier.testTag("tutorial_next_btn"),
            ) {
                Text(if (isLast) stringResource(R.string.tutorial_start) else stringResource(R.string.tutorial_next))
            }
        }
    }
}
