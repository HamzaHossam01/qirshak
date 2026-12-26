**النسخة المرفقة: versionCode 64** — نفس 1.0.5، بتحديث فوقها. · **Attached build: versionCode 64**, still 1.0.5 with the update on top.

## الجديد في 1.0.5
- **استيراد من رسايل البنك.** لو صدّرت رسايل بنكك كملف فيه رسالة في كل سطر، قرشك بيقرا السطر كرسالة بنك ويطلّع منه المبلغ والتاجر والتاريخ والوقت بالكود. أي سطر مش خصم (عرض، كود تحقق، رصيد) بيتخطى بدل ما يتحسب خطأ.
- **استيراد من صورة.** صورة رسالة بنك أو فاتورة بتتقرا على الجهاز نفسه: قراءة نصوص عربي مدمجة في التطبيق، من غير إنترنت ومن غير سيرفر ومن غير أي حساب. النص اللي بيتقرا بيدخل نفس معاينة الاستيراد اللي بتطلّع المبلغ والتاجر.
- **ملف Excel بقى بيتقرا كجدول** من نفس زرار الاستيراد، مش كنص بايظ، وبيشتغل مع ملفات أي تطبيق تاني مش ملفات قرشك بس.
- **منع تصوير الشاشات بقى اختيارك.** سويتش في الإعدادات ← الخصوصية، مطفّي افتراضيًا، ومش بيتفعّل لوحده لما تشغّل قفل البصمة. وشاشة الترحيب بتقولك مكانه في سطر واحد.
- **شاشة العطل بقت قصيرة ومطمّنة:** «حصل خطأ والتطبيق اتقفل، وبياناتك سليمة ومحفوظة زي ما هي» وزر واحد للتكملة، من غير أي نص تقني على الشاشة.
- **تنضيف قبل النشر:** اتشال سجل التشغيل اللي كان بيتكتب على الجهاز (ومنه نسخة في مجلد التنزيلات العام)، وشاشة «بصمة الإصدار» اللي كانت بتظهر أول فتحة بعد كل بناء.
- **سؤال نسخة الدرايف بقى مرة واحدة.** كان بيسأل «لقينا نسخة على الدرايف» كل ما التطبيق يفتح؛ بقى يسأل مرة واحدة بس، والجواب بيتحفظ، ومش بيرجع يسأل لوحده تاني. شاشة «استرجاع من نسخ درايف» اللي تفتحها بنفسك شغالة زي ما هي.

## What's new in 1.0.5
- **Import from bank messages.** Export your bank's messages as a file with one message per line and Qirshak reads each line as a bank message, pulling out the amount, merchant, date and time by code. Any line that is not a debit (an offer, a verification code, a balance) is skipped rather than counted as an error.
- **Import from a photo.** A picture of a bank message or a receipt is read on the device itself: Arabic text recognition built into the app, with no internet, no server and no account. What it reads goes into the same import preview that pulls out the amount and the merchant.
- **Excel now reads as a table** from the same import button instead of arriving as text, and it works with other apps' exports, not only Qirshak's own files.
- **Blocking screenshots is your choice.** A switch in Settings, Privacy, off by default, and it no longer turns itself on when you enable the fingerprint lock. The welcome screen tells you where it is in one line.
- **A shorter, calmer crash screen:** "Something went wrong and the app closed. Your data is safe and saved as it was." with one button to carry on, and no technical text on screen.
- **Cleanup before publishing:** the startup log the app used to write on the device (including a copy in the public Downloads folder) is gone, and so is the build-stamp screen that appeared on the first open after every build.
- **The Drive restore question is asked once.** It used to ask about a copy on Drive on every launch; now it asks once, the answer is saved, and it never asks by itself again. The Drive restore screen you open yourself works as before.

## إصلاحات في نفس النسخة (versionCode 59)

- **الاستيراد ما بيرجّعكش للشاشة الرئيسية.** الشاشة اللي انت واقف عليها بقت تفضل زي ما هي بعد ما تقفل الشاشة أو ترجع من منتقي الملفات أو تفتح التطبيق تاني. قبل كده كان بيرجع للرئيسية ويضيّع الصفوف اللي اتقرت.
- **ملف الإكسل بيتقرا صح.** القراءة بقت على خيط منفصل وبحد أقصى للحجم، ونوع الملف بيتعرف من محتواه: ملف إكسل من غير امتداد في اسمه بيتقرا كإكسل برضه، وملف الإكسل القديم بيقولك تحوّله بدل ما يتقرا كنص بايظ.
- **صورة الفاتورة بتتصغّر قبل القراءة.** صور الكاميرا الكبيرة كانت بتتفك بحجمها الكامل فتقفل التطبيق؛ بقت تتفك بحجم أصغر، ولو الكاميرا أو محرك القراءة مش قادرين يشتغلوا بيظهرلك رسالة بدل ما التطبيق يقفل.


## Fixes in the same release (versionCode 59)

- **Import no longer drops you back on the home screen.** The screen you are on stays where it is after the screen locks, after you come back from the file picker, or after the app is reopened. It used to jump to Home and lose the rows it had read.
- **Excel files read properly.** Reading happens off the main thread and is bounded in size, and the file kind is recognised from its content: a workbook whose name has no extension still imports, and an old .xls tells you to convert it instead of being read as garbage text.
- **Receipt photos are sampled down before reading.** Large camera photos used to be decoded at full size and could close the app; they are decoded smaller now, and a camera or OCR engine that cannot start shows a message instead of closing the app.


## تنضيف واستقرار (versionCode 60)

- **قراءة الصور من نفس زرار الاستيراد.** اخترت صورة؟ بتتفك بحجم محدود وبتتقرا على الجهاز، ولو مش مقروءة بيقولك جرّب صورة أوضح أو الصق النص في خانة اللصق — مش شاشة ساكتة.
- **اسم المتجر والتاريخ في رسايل البنك بقوا مظبوطين.** اسم المتجر بيتقرا من اللي بعد «عند» بدل «من بطاقة الائتمان»، والتاريخ اللي زي ٠٣-١٢ بيتقرا ٣ ديسمبر (يوم-شهر) زي ما البنوك هنا بتكتب.
- **ملف فيه رسالة واحدة** بيتقرا كرسالة، والسطر اللي مش حركة بيتخطى بدل ما يتحسب خطأ.
- **أرقام صفوف الإكسل بقت صح.** لو العناوين في السطر ١١، التطبيق بيقول ١١ بدل رقم مضغوط.
- **الفئة المقترحة بقت فئة موجودة فعلاً** في التطبيق، مش رقم فئة مش موجود.
- **تنضيف:** ٢٢ دالة مش مستخدمة اتشالت، وتنسيق المبالغ والتواريخ وفحص نوع الملف بقى في مكان واحد، وكل `catch` بيسكت بقى مكتوب عنده ليه بيسكت وإيه اللي بيشوفه المستخدم بعده.
- **الاختبارات بقت هي البوابة:** ٤٧٥ اختبار بصفر فشل، والبناء بيفشل لو أي اختبار فشل — قبل كده كان ممكن يعدّي وهو فيه فشل.

## Cleanup and stability (versionCode 60)

- **Photos read from the same import button.** Pick a picture and it is decoded at a bounded size and read on the device; if it cannot be read you are told to try a sharper photo or paste the text, instead of facing a silent screen.
- **Bank message merchant and date are right.** The merchant is read from what follows "عند" instead of "من بطاقة الائتمان", and a date like 03-12 is read as 3 December (day-month), the way banks here write it.
- **A file with a single message** is read as a message, and a line that is not a transaction is skipped instead of counted as an error.
- **Excel row numbers are right.** When the headers are on row 11 the app says 11, not a compacted index.
- **The suggested category is one that actually exists** in the app, not an id that is not there.
- **Cleanup:** 22 unused functions removed, amount and date formatting and file-kind detection live in one place, and every silent `catch` now says why it stays quiet and what the user sees next.
- **Tests are the gate:** 475 tests, zero failures, and the build fails if any test fails — it used to be able to pass with failures.
## إشعارات البنوك (versionCode 61)

- **الإشعار اللي مش حركة مش بيتحسب مصروف.** التطبيق كان بياخد اسم التطبيق اللي بعت الإشعار كدليل إن فيه حركة، فأي رقم في أي إشعار من تطبيق مفعّل كان بيتسجل مصروف — «تم تثبيت ٣ تطبيقات» من نظام أندرويد بقت ٣ جنيه. بقى لازم النص نفسه يقول حركة: عملة مكتوبة مع المبلغ، أو فعل خصم/سحب/شراء/دفع/تحويل/إيداع. اسم التطبيق لوحده مش دليل.
- **تطبيقات النظام مالهاش طريق.** أي حزمة بتاعة النظام أو تطبيق مش بنكي بتترفض قبل ما يتقرا منها أي نص، ومش بتظهر أصلًا في قايمة التطبيقات اللي تعرّف منها اسم بنكك، وبتتشال من أي قايمة محفوظة قبل كده. بنوك ومحافظ مصر اللي في القايمة زي ما هي.
- **نفس الإشعار بيتسجل مرة واحدة.** البنك بيعيد يبعت الإشعار أو يحدّثه؛ بقى بيتحسب نفس الحركة، مش حركة تانية ولا إشعار تاني في الشريط.
- **المبلغ بقى صح مع الأرقام العربية بفواصلها.** رسالة زي «١٬٢٥٠٫٥٠ جنيه» كانت بتتقرا ٥٠ جنيه قبل كده؛ بقت تتقرا ١٢٥٠٫٥٠.
- **رقم العملية مش مبلغ.** الرقم اللي بعد «رقم العملية» أو «مرجع» أو «reference» مبقاش يتقرا مبلغ.
- **الإشعار اللي مش مفهوم بيتسجل في لوج جوه التطبيق** بسبب رفضه، بدل ما يتخمّن مصروف.

## Bank notifications (versionCode 61)

- **A notification that is not a money movement is no longer an expense.** The app took the name of the app that posted a notification as proof of a transaction, so any number in any notification from an enabled app became an expense — "3 apps updated" from Android System became 3 pounds. The text itself now has to say money moved: a currency written with the amount, or a debit, withdrawal, purchase, payment, transfer or deposit verb. The app name alone is not proof.
- **System apps have no path in.** A system or non-bank package is refused before any of its text is read, it no longer appears in the list you pick your bank from, and it is dropped from any list saved earlier. The 18 Egyptian banks and wallets in the list are unchanged.
- **One notification, one transaction.** A bank re-posting or updating a notification is the same purchase, not a second one and not a second alert in the shade.
- **Amounts are right with Arabic separators too.** A message like «١٬٢٥٠٫٥٠ جنيه» used to be read as 50 pounds; it is read as 1,250.50 now.
- **A transaction reference is not an amount.** The number after "رقم العملية", "مرجع" or "reference" is no longer read as money.
- **A notification that is not understood is kept in an in-app log** with its reason, instead of being guessed into an expense.

## إصلاح في نفس النسخة (versionCode 62)

- **حركتين حقيقيتين بنفس السعر من نفس المحل مبقوش يتحسبوا حركة واحدة.** فحص التكرار كان بيقارن المبلغ والاتجاه والتاجر بس، فلو اشتريت حاجتين بنفس السعر من نفس المحل في أقل من ربع ساعة، التانية كانت بتختفي من الدفتر من غير أثر. بقى الفحص بيقرا رقم العملية اللي في نص الإشعار: رقمين مختلفين = حركتين منفصلتين، ونفس الرقم = نفس الحركة.
- **ولو مفيش رقم عملية، النص هو اللي بيقرر.** نفس النص = نفس الإشعار (البنك بيعيد إرساله، أو يحدّثه بمعلومة زيادة زي الرصيد)، ونص مختلف في حاجة حقيقية — وقت تاني، فرع تاني — = حركة تانية.
- **نفس المبلغ على كرتين مختلفتين بيتسجل حركتين**، مش حركة واحدة.
- **الحماية القديمة زي ما هي:** الإشعار الواحد بيتسجل مرة واحدة، تطبيقات النظام مالهاش طريق، والنص لازم يقول حركة، ورقم العملية مش مبلغ.
- **مفيش صف قديم اتغيّر أو اتمسح:** الدفتر زي ما هو، والفحص الجديد بيمسك الإشعارات اللي بتوصل بعد التحديث.

## Fix in the same release (versionCode 62)

- **Two real purchases at the same price from the same shop are no longer counted as one.** The repeat check compared the amount, the direction and the merchant only, so a second purchase at the same shop for the same price inside a quarter of an hour disappeared from the ledger without a trace. It now reads the transaction reference in the notification: two different references are two separate purchases, the same reference is the same purchase.
- **With no reference, the text decides.** The same text is the same notification (the bank re-posting it, or updating it with something added such as the balance); a text that differs in something real — another time, another branch — is a second purchase.
- **The same amount on two different cards is two purchases**, not one.
- **The older protection is unchanged:** one notification is filed once, system apps have no way in, the text has to say money moved, and a transaction reference is not an amount.
- **No stored row was changed or deleted:** the ledger stays as it is, and the new check applies to the notifications that arrive after the update.

## إصلاح في نفس النسخة (versionCode 63)

- **اسم الشهر والتواريخ بقوا بلغة التطبيق، مش بلغة الجهاز.** لو التطبيق إنجليزي والموبايل عربي، الشاشة الرئيسية كانت تكتب «ديسمبر • Week 4»؛ ولو العكس، التاريخ كان يطلع إنجليزي جوه واجهة عربية. السبب إن تنسيق التواريخ كان بياخد لغة الجهاز مش اللغة اللي انت اخترتها من التطبيق. بقى اسم الشهر والتاريخ والوقت في كل الشاشات على لغة التطبيق.
- **رمز العملة بقى بلغة الواجهة.** في الواجهة الإنجليزية كانت المبالغ بتتكتب «ج.م» جنبها؛ بقت EGP. والعربي زي ما هو.
- **حقول وأزرار النوافذ بقت ظاهرة لأدوات الوصول.** نوافذ إضافة ميزانية أو تقسيط أو هدف توفير أو قاعدة تصنيف أو دين كانت عناصرها مش ظاهرة في شجرة الوصول، فقارئ الشاشة ما كانش بيشوف الحقول. بقت ظاهرة ومسمّاة، وده اللي خلّى اختبار الإيموليتر يقدر يدوس عليها كمان.
- **اختبار على جهاز أندرويد قبل أي نشر.** كل بناء بقى يشغّل التطبيق نفسه على إيموليتر أندرويد ويمشي سيناريوهات مكتوبة على الشاشات والزراير، ويصوّر النتيجة. ده مش ميزة جوه التطبيق، لكنه اللي بيمنع نسخة معطوبة توصلك.

## Fix in the same release (versionCode 63)

- **Month names and dates now follow the app's language, not the phone's.** With the app in English on an Arabic phone, the home screen said "ديسمبر • Week 4"; the other way round, an English date appeared inside an Arabic screen. Date formatting read the device locale instead of the language you picked inside the app. Month names, dates and times now follow the app.
- **The currency symbol follows the interface language.** English screens were writing "ج.م" next to every amount; they say EGP now. Arabic is unchanged.
- **Dialog fields and buttons are now visible to accessibility tools.** The fields in the add-budget, instalment, savings-goal, rule and debt dialogs were missing from the accessibility tree, so a screen reader could not see them. They are exposed and labelled now, which is also what lets the emulator suite tap them.
- **The app is driven on an Android device before anything ships.** Every build now installs the app on an Android emulator and runs written scenarios across its screens and buttons, and records the result. That is not a feature inside the app; it is what stops a broken build from reaching you.


## كشف الحساب والمشاركة والاختصارات (versionCode 64)

- **كشف حساب PDF بقى بيتقرا جوه قرشك.** من نفس زرار الاستيراد: تختار ملف الـPDF، وقرشك يطلّع نص الصفحات على جهازك ويحطه في نفس معاينة الحركات اللي بتعدّلها قبل الحفظ. لو الملف مقفول بكلمة سر أو صور مش نص، بيقولك السبب والبديل (صورة أو لصق النص) بدل ما يفضل ساكت.
- **ابعت أي حاجة لقرشك من أي تطبيق.** من زرار «مشاركة» في واتساب أو المعرض أو مدير الملفات: رسالة بنك بتروح لشاشة اللصق، صورة بتروح لقراءة الصورة، وكشف حساب PDF بيدخل الاستيراد على طول. وكمان تقدر تفتح كشف حساب من التنزيلات وتختار قرشك.
- **اختصارات من أيقونة التطبيق.** ضغطة مطوّلة على أيقونة قرشك: مصروف جديد، تسجيل بالصوت، تصوير فاتورة، والحركات. كل اختصار بيفتح نفس الشاشة اللي في التطبيق، مفيش نسخة تانية منها.

## Statement PDF, sharing and shortcuts (versionCode 64)

- **Bank statement PDFs now read inside Qirshak.** From the same import button: pick the PDF and Qirshak pulls the page text out on your phone and puts it into the same transaction preview you edit before saving. A file locked with a password, or a scan with no text layer, says why and what to do instead (a picture, or paste the text) rather than staying silent.
- **Send anything to Qirshak from any app.** Share from WhatsApp, the gallery or a file manager: a bank message goes to the paste screen, a picture goes to picture reading, and a statement PDF goes straight into the import. You can also open a statement from Downloads and choose Qirshak.
- **Shortcuts from the app icon.** Long-press the Qirshak icon: new expense, log by voice, scan a receipt, transactions. Every shortcut opens the same screen the app has, never a second copy of it.

## بناء 65: تراجع بعد الحذف
- **مسحت حركة بالغلط؟** الرسالة اللي بتظهر تحت بقت فيها زرار «تراجع»، وبيرجّع الحركة بنفس رقمها وكل بياناتها في مكانها الأصلي. لو سبتها تعدّي، الحذف بيفضل زي ما هو.

## Build 65: undo a delete
- **Deleted a transaction by mistake?** The message at the bottom now carries an Undo button that puts it back with the same id and all its data, in its original place. Leave the message alone and the delete stands.

## بناء 66: بلاطة الإعدادات السريع
- **ضغطة واحدة من شريط الإعدادات السريع** تفتح شاشة «مصروف جديد» على طول، من غير ما تدور على الأيقونة.

## Build 66: quick settings tile
- **One tap in the quick settings shade** opens the new-expense screen directly, without hunting for the icon.

## بناء 67: مفيش حذف من غير سؤال
- **الحذف بقى بيسأل الأول في الظروف ومدخرات الذهب وأهداف الادخار والميزانيات.** كان ضغطة واحدة على السلة بتمسح الظرف أو المدخرة أو الهدف أو الميزانية على طول، من غير سؤال ومن غير رجوع؛ دلوقتي بيطلع تأكيد باسم العنصر وزرار إلغاء، ومفيش حاجة بتتمسح غير لما توافق.
- **الظروف وشاشة «قبل ما تشتري» بقوا بيتجربوا على جهاز أندرويد فعلي** مع باقي الشاشات في كل بناء: بتتعمل ظروف جديدة، تتحط فيها فلوس، ويتأكد إن التأكيد بيظهر قبل الحذف.

## Build 67: nothing is deleted without a question
- **Deleting now asks first in envelopes, gold holdings, savings goals and budgets.** One tap on the bin used to wipe the envelope, the gold purchase, the goal or the budget, with no question and no way back; now a confirmation names the item (Delete "Travel"?) with a cancel button, and nothing goes until you agree.
- **Envelopes and the before-you-buy screen are now driven on a real Android device** with the rest of the screens on every build: a new envelope is created, money is added to it, and the delete confirmation is checked before anything is removed.

## بناء 68: الحذف بيسأل في كل مكان
- **حذف دفعة من سجل الدين، أو قراءة سعر، أو سعر صنف، بقى بيسأل الأول** بنفس التأكيد اللي في الظروف والذهب والأهداف والميزانيات: بيقولك بتحذف إيه، وبيقبل الإلغاء.

## Build 68: deleting asks everywhere
- **Deleting a payment from a debt record, a price reading, or an item's price now asks first**, with the same confirmation the envelopes, gold, goals and budgets use: it names what is going, and you can cancel.

## بناء 69: التقرير الشهري على جهاز حقيقي
- **شاشة التقرير الشهري بقت جزء من الاختبار على جهاز أندرويد**: بتتفتح، بتتراجع شهر لورا، وبيتأكد إن زرار المشاركة موجود. مفيش تغيير في الشكل.

## Build 69: the monthly report on a real device
- **The monthly report screen is now part of the on-device test**: it opens, steps one month back, and the share button is checked. No visual change.

## بناء 70: متابعة الأسعار على جهاز حقيقي
- **متابعة الأسعار بقت جزء من الاختبار على جهاز أندرويد**: بيتعمل صنف جديد، بتتضاف له قراءة سعر، وبيتأكد إن الشاشة رجعت سليمة. وكمان حقول النافذتين بقيت متاحة لقارئ الشاشة.

## Build 70: price watch on a real device
- **The price-watch feature is now part of the on-device test**: a new item is created, a price reading is added, and the screen is checked. The fields in its two dialogs are now exposed to screen readers too.

