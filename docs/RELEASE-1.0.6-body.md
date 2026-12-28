**الإصدار 1.0.6 — versionCode 74** · **Release 1.0.6 — versionCode 74**

# قرشك 1.0.6

أول إصدار عام بعد 1.0.5: استيراد كشوف الحساب بصيغة PDF، والمشاركة من أي تطبيق، واختصارات من أيقونة التطبيق، وإجماليات على شاشة الحركات، والتراجع عن الحذف، وتأكيد قبل كل حذف، مع إصلاحات لمشكلات ظهرت أثناء التشغيل على جهاز حقيقي.

## الجديد

### استيراد كشف الحساب PDF
- يقرأ التطبيق ملف كشف الحساب بصيغة PDF على الجهاز نفسه: تختار الملف من زر الاستيراد، فيستخرج التطبيق نص الصفحات على الهاتف ويعرضه في معاينة الحركات التي تُعدّلها قبل الحفظ.
- إذا كان الملف محميًّا بكلمة سر، أو كان صورة ممسوحة بلا طبقة نصية، يوضح التطبيق السبب والبديل (صورة، أو لصق النص) بدل أن يتوقف بلا نتيجة.
- الاستخراج يجري داخل التطبيق: دون إنترنت، ودون خادم، ودون حساب.

### المشاركة إلى قرشك
- من زر المشاركة في أي تطبيق (واتساب، معرض الصور، مدير الملفات): تنتقل رسالة البنك إلى شاشة اللصق، وتنتقل الصورة إلى قراءة الصور، ويدخل كشف الحساب PDF إلى الاستيراد مباشرة.
- مشاركة عدة لقطات شاشة معًا: تُقرأ كلها وتُدمج في معاينة استيراد واحدة.
- يمكن كذلك فتح كشف حساب من مجلد التنزيلات واختيار قرشك لفتحه.

### اختصارات ووصول أسرع
- ضغطة مطولة على أيقونة قرشك تعرض أربعة اختصارات: مصروف جديد، تسجيل بالصوت، تصوير فاتورة، الحركات. كل اختصار يفتح الشاشة نفسها داخل التطبيق، لا نسخة ثانية منها.
- بلاطة في شريط الإعدادات السريع تفتح شاشة «مصروف جديد» بضغطة واحدة.

### الحركات
- صف إجماليات تحت رأس شاشة الحركات يعرض المصروف والدخل والصافي لما هو معروض، ويتغير مع البحث وعوامل التصفية، ويحوّل العملات الأخرى إلى الجنيه المصري مع ملاحظة عند التحويل.
- «تكرار» حركة من الشريط العلوي: يفتح حركة جديدة بالمبلغ والتاجر والفئة والحساب والعملة والملاحظة نفسها، بتاريخ اليوم.
- التراجع عن حذف حركة من الرسالة التي تظهر بعد الحذف: تعود الحركة بمعرّفها وبياناتها إلى موضعها الأصلي.

### الحذف
- كل حذف يسأل أولًا ويسمّي العنصر: الظروف، ومدخرات الذهب، وأهداف الادخار، والميزانيات، ودفعات الديون، وقراءات الأسعار، وأسعار الأصناف. ويمكن الإلغاء في كل مرة.

### الحسابات
- يعرض كل حساب في الإعدادات صافي حركته بالجنيه المصري، ويُسمّى «صافي الحركة» لأن التطبيق لا يحتفظ برصيد افتتاحي.

## الإصلاحات
- **لا يُفقد ما يكتبه المستخدم.** النوافذ التي تحتوي حقول إدخال (23 نافذة في 13 شاشة) لا تُغلق بضغطة خارجها أو بزر الرجوع ما دام فيها نص. وشاشة الإدخال الكاملة وشاشة لصق رسالة البنك تسألان «أتترك ما كتبته؟» قبل الخروج، مع «أكمل» للبقاء في الشاشة.
- **شاشة الشرح الأول.** زر «التالي» لم يعد تحت شريط التنقل، وتُعرض بلغة واحدة بدل العربية والإنجليزية معًا.
- **العلامات الإرشادية.** تُغلق بضغطة واحدة، وتُعرض بلغة واحدة.
- **شاشة الأذونات** تعيد قراءة حالة النظام عند العودة إليها، فتظهر الأذونات الممنوحة من إعدادات أندرويد كما هي.
- **حقول متابعة الأسعار** أصبحت ظاهرة لقارئ الشاشة.

## التحقق قبل النشر
- **الاختبارات:** @@TESTS@@ اختبارًا بلا فشل؛ والبناء يفشل إذا فشل أي اختبار.
- **الجهاز:** @@SCENARIOS@@ سيناريو على محاكي أندرويد داخل البناء نفسه، مع لقطة لكل خطوة.
- **التوقيع:** المفتاح نفسه المستخدم في 1.0.5 (بصمة الشهادة تبدأ بـc399aad0)، فيُثبَّت التحديث فوق النسخة المثبتة.
- **الحزمة:** versionCode 74، وversionName 1.0.6، والحجم @@SIZE@@، وبصمة sha256: `@@SHA@@`.

---

# Qirshak 1.0.6

The first public release after 1.0.5: PDF bank-statement import, sharing into Qirshak from any app, launcher shortcuts, a totals row on the transactions screen, undo for a deleted transaction, and a confirmation before every delete, along with fixes for problems found while running on a real device.

## New

### PDF statement import
- Qirshak reads a bank statement PDF on the device itself: pick the file from the import button and the app pulls the page text out on the phone and shows it in the same transaction preview you edit before saving.
- A file protected by a password, or a scan with no text layer, states the reason and the alternative (a picture, or paste the text) instead of stopping with no result.
- Extraction runs inside the app: no internet, no server, no account.

### Sharing into Qirshak
- From the share button in any app (WhatsApp, the gallery, a file manager): a bank message goes to the paste screen, a picture goes to picture reading, and a statement PDF goes straight into the import.
- Sharing several screenshots at once reads all of them and merges them into a single import preview.
- A statement can also be opened from the Downloads folder and given to Qirshak.

### Shortcuts and quicker access
- A long press on the Qirshak icon shows four shortcuts: new expense, log by voice, scan a receipt, transactions. Each opens the same screen inside the app, never a second copy of it.
- A quick settings tile opens the new-expense screen in one tap.

### Transactions
- A totals row under the transactions header shows expenses, income and net for what is on screen; it follows the search and the filters, and converts other currencies to Egyptian pounds with a note when a conversion happened.
- "Duplicate" in the top bar opens a new transaction with the same amount, merchant, category, account, currency and note, dated today.
- Undo a deleted transaction from the message shown after the delete: the transaction returns with its id and its data, in its original place.

### Deleting
- Every delete asks first and names the item: envelopes, gold holdings, savings goals, budgets, debt payments, price readings and item prices. Cancelling is always available.

### Accounts
- Each account in Settings shows its net movement in Egyptian pounds, labelled "net movement" because the app keeps no opening balance.

## Fixes
- **Typed input is never lost.** Dialogs with input fields (23 dialogs across 13 screens) no longer close on an outside tap or the back button while a field holds text. The full-screen entry form and the bank-message paste screen ask "Leave what you typed?" before closing, with "Keep editing" to stay.
- **First-run tutorial.** The "Next" button is no longer under the navigation bar, and the tutorial shows one language instead of Arabic and English together.
- **Coach marks** close in one tap and show one language.
- **The permissions screen** re-reads the system state when you return to it, so permissions granted in Android settings show as allowed.
- **Price watch fields** are now visible to screen readers.

## Verification before publishing
- **Tests:** @@TESTS@@ tests, zero failures; the build fails if any test fails.
- **Device:** @@SCENARIOS@@ scenarios on an Android emulator inside the same build, with a screenshot per step.
- **Signing:** the same key used for 1.0.5 (certificate digest starting c399aad0), so the update installs over the copy already on the phone.
- **Package:** versionCode 74, versionName 1.0.6, size @@SIZE@@, sha256 `@@SHA@@`.
