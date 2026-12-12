# قرشك 1.0.1

نسخة صغيرة في حجمها، كبيرة في اللي كانت ناقصة: قرشك بقى يقدر ياخد حركاتك من تطبيق مصاريف تاني، ويقبل أي بنك أو محفظة، وكل فيتشر بقى ليه شرح أول مرة.

## اللي اتضاف في النسخة دي

### استيراد من تطبيق مصاريف تاني (Excel و CSV)

- تختار ملف `.xlsx` أو `.csv` صدّرته من أي تطبيق مصاريف تاني، وقرشك يقراه على جهازك من غير نت ومن غير أي مكتبة خارجية.
- بيدوّر على صف العناوين في أي مكان في الملف، مش شرط يكون أول صف. بيشتغل مع ملفات فيها عنوان التقرير والفترة والإجماليات فوق الجدول.
- بيعرف الأعمدة من معناها مش من ترتيبها: التاريخ، الوقت، الدخل، المصروف، المدين، الدائن، المبلغ، الرصيد، الفئة، الفئة الرئيسية، المستفيد، الوصف، العملة. أي ترتيب مقبول.
- بيستنتج صيغة التاريخ من الملف نفسه (يوم/شهر/سنة أو شهر/يوم/سنة)، ولو الملف ملتبس بيفترض اليوم الأول زي مصر.
- بيشيل الإيموجي من أسماء الفئات ويسيب العربي زي ما هو، ويطابق الفئة مع فئات قرشك، ولو ملقاش يستخدم التصنيف الذكي من اسم التاجر.
- العملة بتتقرا من الملف (مثلاً `Currency: EGP`) وبتتحفظ مع كل حركة.
- عمود الرصيد بيتقرا للمراجعة بس، مش بيتحوّل لحركة. والرصيد الافتتاحي بيدخل كأول حركة باسم «رصيد افتتاحي» عشان رصيدك يطابق الملف، وتقدر تشيلها من التحديد لو مش عايزها.
- معاينة قبل أي حفظ: اسم الورقة، رقم صف العناوين، العملة، صيغة التاريخ، الأعمدة اللي اتعرّفت، كام حركة هتتدخل، كام مكررة عندك، كام صف اتخطى وليه، ومراجعة إن الرصيد الختامي المحسوب مطابق للرصيد اللي في الملف.
- الصفوف الناقصة بتتخطى بسبب مكتوب، والملف ما بيفشلش كله عشان صف واحد.

### أي بنك أو محفظة

- قائمة البنوك والمحافظ بقت ١٨ اسم، وكل اسم حزمة فيها متأكد من صفحة التطبيق الرسمية على جوجل بلاي. الأسماء القديمة كانت مش مطابقة للتطبيقات الحقيقية، فالإشعارات ما كانتش بتتقرا أصلًا.
- أي اسم حزمة بتضيفه بيتقبل، ولو مش في القائمة المعروفة بيظهر تحذير بسيط بدل ما يترفض في صمت.
- زرار «تحديث القائمة» بيعرض التطبيقات اللي بعتت إشعارات آخر ٧ أيام (اسم الحزمة والوقت بس، من غير أي نص إشعار)، فتضيف بنكك بضغطة بدل ما تكتب `com.ايه`.
- شرح جوّه التطبيق لإزاي تلاقي اسم الحزمة (من لينك جوجل بلاي، أو من إعدادات التطبيق، أو من الإشعارات)، وإيه الشروط اللي لازم تتوفر عشان الإشعار يتقرا.
- لو كانت عندك القائمة القديمة مفعّلة، الأسماء الصح بتتضاف مرة واحدة لوحدها.

### شرح أول مرة

- شاشة شرح أول تشغيل: ٤ صفحات عربي وتحتها إنجليزي — إزاي قرشك بيلقط المصاريف، محتاج إيه منك، إيه اللي مش هيشتغل من غير إذن، وإن كل حاجة على جهازك.
- كل فيتشر بقى ليه شرح قصير أول ما تفتحه أول مرة، ويظهر مرة واحدة وبس: الاستيراد، البنوك والإشعارات، الميزانية، الأقساط، واللمة.
- عايز تشوفهم تاني؟ الإعدادات ← عن قرشك ← شرح المميزات.

## الملف

- اسم الحزمة: `com.qirshak.app`
- versionCode: 3 / versionName: 1.0.1
- أقل إصدار أندرويد: 8.0 (API 26)
- بيتركب فوق 1.0.0 من غير مسح بيانات: نفس مفتاح التوقيع، وقاعدة البيانات زي ما هي من غير أي تغيير في الجداول.

## لسه مش في النسخة دي

- تصدير Excel و PDF من جوه التطبيق.
- شاشة استرجاع النسخ الاحتياطية من درايف (النسخ الأسبوعية شغالة، والاسترجاع لسه مش موجود).
- سطر «أكبر بند زاد» في الملخص الأسبوعي.

---

# Qirshak 1.0.1

Small release, big gap closed: Qirshak can now take your transactions from another expense app, accept any bank or wallet, and every feature explains itself the first time.

## What is new

### Import from another expense app (Excel and CSV)

- Pick a `.xlsx` or `.csv` file exported by any other expense app; Qirshak reads it on your device, with no internet and no external library.
- The header row is found wherever it is, not only at the top. Files with a report title, a period and totals above the table work.
- Columns are recognised by meaning, not by order: date, time, income, expense, debit, credit, amount, balance, category, parent category, payee, description, currency. Any order is accepted.
- The date order is worked out from the file itself (day first or month first); when a file is ambiguous it assumes day first, as Egypt writes dates.
- Emoji are stripped from category names and the Arabic name is kept, then matched to your Qirshak categories, falling back to smart categorising from the merchant name.
- The currency is read from the file (for example `Currency: EGP`) and stored with each transaction.
- The balance column is read for checking only and never becomes a transaction. The opening balance comes in as the first row named "opening balance" so your balance matches the file, and you can unselect it.
- A preview before anything is saved: sheet name, header row, currency, date order, the columns recognised, how many rows will come in, how many are duplicates, how many were skipped and why, and whether the computed closing balance matches the file.
- Rows that cannot be read are skipped with a stated reason; one bad row never fails the whole file.

### Any bank or wallet

- The built-in list now holds 18 banks and wallets, each package name checked against that app's official Google Play listing. The older names did not match the real apps, so notifications were never read at all.
- Any package name you add is accepted; an unknown one gets a short warning instead of a silent rejection.
- "Refresh the list" shows the apps that posted a notification in the last seven days (package name and time only, never notification text), so you add your bank with one tap instead of typing `com.something`.
- An in-app explainer covers how to find a package name (from the Play Store link, the app's own settings, or the notification list) and what capture needs.
- If the old list was switched on, the verified names are merged in once automatically.

### First-time explanations

- A first-run tutorial: four pages in Arabic with English underneath, covering how Qirshak captures expenses, what it needs from you, what does not work without a permission, and that everything stays on your device.
- Every feature now has a short explanation the first time you open it, shown once and never again: import, banks and notifications, budgets, instalments, and the group bill split.
- Want them again? Settings → About Qirshak → Feature explanations.

## The file

- Package: `com.qirshak.app`
- versionCode 3 / versionName 1.0.1
- Minimum Android: 8.0 (API 26)
- Installs over 1.0.0 with no data loss: same signing key, and the database schema is unchanged.

## Not in this release

- Export to Excel and PDF from inside the app.
- A restore screen for the Drive backups (weekly backups run; restoring is not built yet).
- The "biggest category that went up" line in the weekly summary.
