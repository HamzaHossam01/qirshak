package com.qirshak.app.ui.components

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qirshak.app.R
import com.qirshak.app.ui.theme.DashType
import com.qirshak.app.ui.theme.LocalDashColors

/**
 * One short explanation per feature, shown the first time someone opens that feature and
 * never again. Same component everywhere; each feature supplies its own words.
 */
data class FeatureIntro(
    val key: String,
    val arabicTitle: String,
    val arabicBody: List<String>,
    val englishTitle: String,
    val englishBody: List<String>,
)

object FeatureIntroStore {

    private const val PREFS = "qirshak_feature_intros"
    private const val KEY = "seen"

    /**
     * اللي اتقفل في نفس التشغيل. الحفظ على القرص بيكتب بشكل غير متزامن، فلو الشاشة
     * اتعملت من جديد في نفس اللحظة كانت الشرح بيرجع تاني وياخد ضغطة زيادة من المستخدم.
     */
    private val seenThisRun = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    fun seenKeys(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY, emptySet())
            ?.toSet()
            .orEmpty()

    fun isSeen(context: Context, key: String): Boolean =
        seenThisRun.contains(key) || seenKeys(context).contains(key)

    fun markSeen(context: Context, key: String) {
        seenThisRun.add(key)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY, emptySet()).orEmpty().toMutableSet()
        current.add(key)
        // commit وليس apply: القفل لازم يبان للحفظ قبل أي إعادة رسم للشاشة.
        prefs.edit().putStringSet(KEY, current).commit()
    }

    /** Brings every explanation back, for the "شرح المميزات" row in settings. */
    fun resetAll(context: Context) {
        seenThisRun.clear()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().commit()
    }
}

object FeatureIntros {

    const val IMPORT = "import"
    const val BANKS = "banks"
    const val BUDGETS = "budgets"
    const val INSTALLMENTS = "installments"
    const val ELLEMLA = "ellemla"
    const val EXPORT = "export"
    const val BACKUP_RESTORE = "backup_restore"

    val all: Map<String, FeatureIntro> = listOf(
        FeatureIntro(
            key = IMPORT,
            arabicTitle = "استيراد من تطبيق تاني",
            arabicBody = listOf(
                "بتجيب حركاتك من ملف Excel (xlsx) أو CSV صدّرته من أي تطبيق مصاريف تاني.",
                "التطبيق بيدوّر على صف العناوين في أي مكان في الملف، ويتعرّف على الأعمدة لوحده، ويعرضلك معاينة قبل أي حفظ: كام حركة هتتدخل، كام مكررة، وكام اتخطت وليه.",
                "محتاج الملف بس. مفيش نت ومفيش سيرفر، وكل حاجة بتتحسب على جهازك.",
            ),
            englishTitle = "Import from another app",
            englishBody = listOf(
                "Brings your transactions in from an Excel (xlsx) or CSV file exported by any other expense app.",
                "The app finds the header row wherever it is, works out the columns itself, and shows a preview before anything is saved: how many rows will come in, how many are duplicates, and what was skipped and why.",
                "It needs the file only. No internet, no server, everything is worked out on your device.",
            ),
        ),
        FeatureIntro(
            key = BANKS,
            arabicTitle = "البنوك والإشعارات",
            arabicBody = listOf(
                "قرشك بيقرا إشعارات بنكك أو محفظتك اللي فيها مبلغ، ويسجّل الحركة لوحده.",
                "محتاج حاجتين: صلاحية «قراءة الإشعارات» من إعدادات أندرويد، واسم حزمة البنك مضاف في القائمة. أي بنك مش في القائمة تقدر تضيفه بضغطة من «التطبيقات اللي بعتت إشعارات آخر ٧ أيام».",
                "من غير الصلاحية دي مفيش لقط تلقائي، بس الإضافة اليدوية والصوت وصورة الفاتورة والاستيراد شغالين عادي.",
            ),
            englishTitle = "Banks and notifications",
            englishBody = listOf(
                "Qirshak reads your bank or wallet notification when it carries an amount, and records the expense for you.",
                "It needs two things: notification access in Android settings, and the bank's package name in the list. Any bank that is not listed can be added with one tap from the apps that posted a notification in the last seven days.",
                "Without that permission there is no automatic capture, but manual entry, voice, receipt photos and import all still work.",
            ),
        ),
        FeatureIntro(
            key = BUDGETS,
            arabicTitle = "الميزانية",
            arabicBody = listOf(
                "حد شهري لكل فئة، وحد يومي، وتوقّع لنهاية الشهر على أساس صرفك الحقيقي.",
                "محتاج إنك تحدّد مبلغ الحد. مش محتاج أي صلاحية، وبينبّهك برسالة على الموبايل لما تقرّب من الحد.",
                "لو قفلت التنبيهات، الحساب والتوقّع بيفضلوا شغالين في الشاشة.",
            ),
            englishTitle = "Budgets",
            englishBody = listOf(
                "A monthly limit per category, a daily limit, and an end-of-month forecast built from what you actually spend.",
                "It needs you to set the limit amount. No permission is involved, and it notifies you as you approach the limit.",
                "If you switch notifications off, the totals and the forecast still work on screen.",
            ),
        ),
        FeatureIntro(
            key = INSTALLMENTS,
            arabicTitle = "الأقساط وفواتير البطاقات",
            arabicBody = listOf(
                "بتسجّل قسط أو فاتورة بطاقة بموعدها، وقرشك يفضل يوريك المستحق قبل ميعاده.",
                "محتاج المبلغ والميعاد وعدد الأقساط. مش محتاج صلاحية.",
                "القسط بيتحسب في توقّع نهاية الشهر عشان تعرف فلوسك الحقيقية.",
            ),
            englishTitle = "Instalments and card bills",
            englishBody = listOf(
                "You add an instalment or a card bill with its due date, and Qirshak keeps showing what is due before it is due.",
                "It needs the amount, the date and the number of instalments. No permission is involved.",
                "Instalments are counted in the end-of-month forecast, so the number you see is the money you really have.",
            ),
        ),
        FeatureIntro(
            key = ELLEMLA,
            arabicTitle = "اللمة",
            arabicBody = listOf(
                "تقسيم فاتورة جماعة: الإجمالي، عدد الناس، نصيب كل واحد، ولو حد دفع أكتر أو أقل الفرق بيتوزّع على الباقي.",
                "وفي الآخر تسوية: مين يدفع لمين بأقل عدد تحويلات. نصيبك انت بيتسجّل مصروف عادي.",
                "محتاج الإجمالي وعدد الناس بس، وباقي التفاصيل اختيارية.",
            ),
            englishTitle = "Group bill split",
            englishBody = listOf(
                "Split a group bill: the total, how many people, each person's share, and if someone paid more or less the difference is spread over the rest.",
                "Then a settlement: who pays whom with the fewest transfers. Your own share is saved as a normal expense.",
                "It needs the total and the number of people only; the rest is optional.",
            ),
        ),
        FeatureIntro(
            key = EXPORT,
            arabicTitle = "التصدير",
            arabicBody = listOf(
                "بتطلّع حركاتك في ملف CSV تقدر تفتحه في Excel أو ترجّعه لقرشك تاني.",
                "بيحفظ الملف على جهازك في المكان اللي تختاره، مش بيبعته لأي حد.",
            ),
            englishTitle = "Export",
            englishBody = listOf(
                "Writes your transactions to a CSV file you can open in Excel or bring back into Qirshak.",
                "The file is saved on your device where you choose it; nothing is sent anywhere.",
            ),
        ),
        FeatureIntro(
            key = BACKUP_RESTORE,
            arabicTitle = "الاسترجاع من نسخة احتياطية",
            arabicBody = listOf(
                "قرشك بيحفظ نسخة أسبوعية على جوجل درايف، وآخر ٨ نسخ بتفضل موجودة.",
                "من هنا بتشوف النسخ بالتاريخ والحجم، وتختار واحدة، وتشوف ملخصها قبل ما ترجّعها: كام حركة ومن إمتى لإمتى.",
                "قبل أي استرجاع، قرشك بياخد نسخة أمان من حالتك الحالية، ومش بيمسح حاجة إلا بعد ما الاسترجاع ينجح. وشغال كمان من ملف محلي لو مفيش نسخة سحابية.",
            ),
            englishTitle = "Restore from a backup",
            englishBody = listOf(
                "Qirshak saves a weekly backup to Google Drive and keeps the last eight.",
                "Here you see the backups with their date and size, pick one, and see a summary before restoring: how many transactions and the date range.",
                "Before any restore it takes a safety copy of your current data, and it deletes nothing until the restore has succeeded. A local file works too when there is no cloud copy.",
            ),
        ),
    ).associateBy { it.key }
}

/**
 * Shows [featureKey]'s explanation the first time, then never again.
 * Put it at the top of the feature's screen; it renders nothing once seen.
 */
@Composable
fun FeatureIntroDialog(
    featureKey: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val intro = FeatureIntros.all[featureKey]
    var visible by remember(featureKey) {
        mutableStateOf(intro != null && !FeatureIntroStore.isSeen(context, featureKey))
    }
    if (intro == null || !visible) return
    val colors = LocalDashColors.current
    val isArabic = com.qirshak.app.core.util.LocaleController.isArabicActive(context)
    val onDismiss: () -> Unit = {
        FeatureIntroStore.markSeen(context, featureKey)
        visible = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag("feature_intro_$featureKey").dialogTestTags(),
        title = {
            Text(
                text = if (isArabic) intro.arabicTitle else intro.englishTitle,
                style = DashType.sectionTitle,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // أي دوسة جوه الكارت بتقفله: قبل كده أول دوسة كانت بتضيع على حركة
                    // الشاشة، وكان لازم دوسة تانية على الزرار.
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onDismiss() }
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // لغة واحدة بس: لغة الواجهة. قبل كده كان بيعرض العربي وبعده نفس الكلام
                // بالإنجليزي، فكان بيبان كأنه مكرر أو ترجمة مش مطلوبة.
                (if (isArabic) intro.arabicBody else intro.englishBody).forEach { line ->
                    Text(text = "• $line", style = DashType.rowTitle, color = colors.ink)
                }
                Text(
                    text = stringResource(R.string.feature_intro_footer),
                    style = DashType.cellLabel,
                    color = colors.ink3,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("feature_intro_ok_$featureKey"),
            ) {
                Text(stringResource(R.string.feature_intro_ok))
            }
        },
    )
}
