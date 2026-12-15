# قرشك (Qirshak)

[![جميع الحقوق محفوظة](https://img.shields.io/badge/license-All%20rights%20reserved-555555)](LICENSE)

### الجديد في 1.0.3

- **النسخة الاحتياطية على درايف بقت اختيارك.** في أول تشغيل تختار واحد من اتنين: نسخة مشفّرة بكلمة سر بتفتح على أي موبايل (بتكتب الكلمة مرة واحدة على كل جهاز جديد)، أو نسخة محمية بحساب جوجل بس بترجع من غير ما تكتب حاجة — والملف في الحالتين التانية دي مش متشفّر. كل واحدة مكتوب جنبها تكلفتها.
- **الرفع التلقائي مفتاح بإيدك** في نفس الشاشة وفي الإعدادات. لو قافله، مفيش أي رفع بيحصل، والنسخة اليدوية والاسترجاع شغالين عادي.
- **على موبايل جديد:** التطبيق بيلاقي النسخة اللي على درايف وبيعرضها بتاريخها وحجمها قبل أي استرجاع، وتكتب كلمة السر مرة واحدة بس، وبتتحفظ على الجهاز ده بعد ما الاسترجاع ينجح. كلمة سر غلط مش بتمسح ومش بتغيّر أي حاجة.
- **النسخ القديمة** اللي اتشفّرت بمفتاح الجهاز لسه بتفتح على الموبايل اللي عملتها.
- **تنضيف:** اتشال كود مزامنة قديم مكانش بيتنادى من أي مكان.

### الجديد في 1.0.1
- **استيراد من أي تطبيق مصاريف تاني (Excel و CSV).** تختار ملف `.xlsx` أو `.csv`، وقرشك يدوّر على صف العناوين في أي مكان في الملف، ويعرف الأعمدة من معناها (تاريخ، مبلغ، دخل، مصروف، مدين، دائن، فئة، فئة رئيسية، مستفيد، وصف، رصيد، عملة) بأي ترتيب، ويستنتج صيغة التاريخ من الملف، ويشيل الإيموجي من أسماء الفئات ويسيب العربي، ويحوّل العملة والفئة لصيغة قرشك. الرصيد الافتتاحي بيدخل كأول حركة، والرصيد الختامي بيتقارن بالملف، والصفوف الناقصة بتتخطى بسبب مكتوب. كله على الجهاز، من غير نت ومن غير سيرفر، وفيه معاينة كاملة قبل أي حفظ.
- **أي بنك أو محفظة.** القائمة بقت ٣٣ بنك ومحفظة بأسماء حزم متأكدة من صفحاتها الرسمية على جوجل بلاي، وأي حزمة تانية بتتقبل مع تحذير بسيط بدل الرفض. وزرار «تحديث القائمة» بيعرض التطبيقات اللي بعتت إشعارات آخر ٧ أيام (اسم الحزمة والوقت بس) فتضيف بنكك بضغطة.
- **شرح أول مرة لكل فيتشر.** شاشة شرح أول تشغيل، وشرح قصير أول ما تفتح أي فيتشر (الاستيراد، البنوك، الميزانية، الأقساط، اللمة)، ويظهروا مرة واحدة بس، وتقدر ترجّعهم من الإعدادات ← عن قرشك ← شرح المميزات.

### الجديد في 1.0.0
- اشتراكات: التطبيق بيكشف الاشتراكات المتكررة من حركاتك وبيذكّرك قبل الخصم.
- تصدير CSV: صدّر كل حركاتك في ملف CSV، ومع كل حركة بنود فاتورتها.
- قفل بالبصمة: قفل التطبيق ببصمة الموبايل، مع حجب المحتوى في قائمة التطبيقات المفتوحة.

### What's new in 1.0.3

- **The Drive copy is your choice.** At first run you pick one of two: a copy encrypted with a password that opens on any phone (you type it once on each new device), or a copy protected by your Google account alone that comes back with nothing to type — and in that second case the file is not encrypted. Each states its cost next to it.
- **Automatic upload is your switch**, on the same screen and in Settings. With it off, nothing is uploaded at all, and the manual copy and the restore still work.
- **On a new phone** the app finds the copy in Drive and shows it with its date and size before anything is restored; you type the password once, and it is kept on that device after a successful restore. A wrong password deletes nothing and changes nothing.
- **Older copies** encrypted with the device key still open on the phone that made them.
- **Cleanup:** an old two-way sync module that nothing called is gone.

### What's new in 1.0.1
- **Import from any other expense app (Excel and CSV).** Pick a `.xlsx` or `.csv` export; Qirshak finds the header row wherever it is, recognises columns by meaning (date, amount, income, expense, debit, credit, category, parent category, payee, description, balance, currency) in any order, works out the date order from the file, strips emoji from category names while keeping the Arabic, and maps the currency and category into Qirshak. The opening balance comes in as the first row, the closing balance is checked against the file, and unreadable rows are skipped with a stated reason. On device, no internet, no server, with a full preview before anything is saved.
- **Any bank or wallet.** The built-in list is now 33 banks and wallets whose package names were checked against their official Google Play listings, and any other package is accepted with a short warning instead of being rejected. "Refresh the list" shows the apps that posted a notification in the last seven days (package name and time only), so your bank is one tap away.
- **A first-time explanation per feature.** A first-run tutorial, plus a short explanation the first time you open a feature (import, banks, budgets, instalments, group split), shown once and brought back from Settings → About Qirshak → Feature explanations.

### What's new in 1.0.0
- Subscriptions: detects recurring charges and reminds you before the next one.
- CSV export: export every transaction with its line items.
- Biometric lock: lock the app with your fingerprint, with content hidden in the recents list.

تطبيق مصاريف مصري بيعمل كله على الموبايل: يسجّل العملية من رسالة البنك أو من إشعار المحفظة أو من صوتك أو من صورة الفاتورة، ويحسب الميزانية والحد اليومي والأقساط والاشتراكات، ويطلّع تقارير تفهمها من أول نظرة. كل بياناتك على جهازك. مفيش سيرفر ومفيش حساب مطلوب — والمزامنة مع Google Drive اختيارية بالكامل وبتستخدم حسابك أنت.

الواجهة عربي بالكامل ومن اليمين للشمال، والأرقام غربية، والعملة الأساسية الجنيه المصري. ولو حبّ يقلبها إنجليزي، عنده الاختيار جوه التطبيق.

---

## التحميل

أحدث نسخة دايمًا من نفس اللينك:

https://github.com/HamzaHossam01/qirshak/releases/latest/download/Qirshak.apk

الملف في كل release اسمه `Qirshak.apk` بالظبط، عشان اللينك ما يتغيرش مع كل نسخة.

## لقطات من التطبيق

<div align="center">
  <img src="docs/screenshots/01-home.png" width="300" alt="الشاشة الرئيسية">
  <br>
  <sub><b>الرئيسية</b> — صرف النهاردة والحد اليومي في سطر واحد، وتحتهم الباقي معاك واتصرف ودخل الشهر، وآخر الحركات بأسماء التجار.</sub>
</div>

<div align="center">
  <img src="docs/screenshots/02-add-expense.png" width="300" alt="تسجيل عملية">
  <br>
  <sub><b>تسجيل عملية</b> — المبلغ والنوع والفئة والحساب والتاريخ، وشاشة واحدة تكفي من غير خطوات زيادة.</sub>
</div>

<div align="center">
  <img src="docs/screenshots/03-statistics.png" width="300" alt="الإحصائيات">
  <br>
  <sub><b>الإحصائيات</b> — متوسط اليوم، ونِسَب البنود، ورسم للصرف اليومي، وأعلى التجار اللي بتتعامل معاهم.</sub>
</div>

<div align="center">
  <img src="docs/screenshots/04-subscriptions.png" width="300" alt="الفاتورة الصامتة">
  <br>
  <sub><b>الفاتورة الصامتة</b> — الاشتراكات المتكررة، مع تنبيه قبل الخصم الجاي بيومين، وتأكيد أو تجاهل.</sub>
</div>

<div align="center">
  <img src="docs/screenshots/05-settings.png" width="300" alt="الإعدادات">
  <br>
  <sub><b>الإعدادات</b> — اللغة، والمظهر، والأرقام، وبداية الشهر المالي، وأيقونة التطبيق، والحسابات والبطاقات.</sub>
</div>

كل صورة فوق دي رندر حقيقي من الشاشات اللي في الكود ده، بعرض 390، مش موك-أب.

## اللي بيعمله

**تسجيل الحركات.** إدخال يدوي كامل، وسحب تلقائي من إشعارات تطبيقات البنوك والمحافظ اللي المستخدم يفعّلها بنفسه (InstaPay، فودافون كاش، البنوك)، وتسجيل بالصوت بالعربي على محرك الجهاز، وتصوير فاتورة واستخراج المبلغ منها، واستيراد كشف حساب نصي أو CSV. أي عملية المحلل مش متأكد منها بتتحول لصندوق مراجعة، مش بتتسجل وخلاص. والتصنيف بيجي من اسم التاجر لوحده، وبيتحسّن بقواعد المستخدم.

**الميزانية.** حد شهري لكل فئة مع ترحيل المتبقي للشهر الجاي، وحد يومي بيقول للمستخدم يصرف كام النهاردة، وميزانية أظرف لتقسيم الدخل، وتوقع لنهاية الشهر من واقع معدل الصرف الحالي.

**الاستيراد من صورة.** صورة سكرين شوت واحدة فيها تلات أو أربع رسايل بتتحوّل حركات، كل واحدة بمبلغها، وقرشك بيعرف البنك من اسم المُرسل أو من نص الرسالة لأكتر من تلاتين بنك ومحفظة.

**التقارير.** إحصائيات برسم يومي ونِسَب للبنود وأعلى التجار، وملخص أسبوعي بصياغة عربية، وتقرير شهر كصورة يقدر يبعتها، وتصدير CSV لكل الحركات أو لفترة محددة يفتح على Excel بالعربي.

**الاستيراد من تطبيقات تانية.** من شاشة استيراد كشف الحساب: اختار ملف Excel (xlsx) أو CSV صدّرته من أي تطبيق مصاريف تاني. التطبيق بيدوّر على صف العناوين لوحده، ويعرضلك معاينة فيها كام حركة هتتدخل وكام مكررة وكام اتخطت وليه، وقبل الحفظ بيتأكد إن الرصيد الختامي المحسوب مطابق للرصيد اللي في الملف. مفيش نت ومفيش سيرفر، والملف ما بيفشلش كله عشان صف ناقص.

**الالتزامات.** اكتشاف الاشتراكات المتكررة، وبتتسجل في الدفتر في يومها لوحدها، والتنبيه قبل الخصم، ومتابعة الأقساط شهر بشهر مع تعليم المدفوع، وفواتير البطاقات ومواعيدها.

**الحسابات والناس.** حسابات متعددة (كاش وبنك ومحفظة) وبطاقات، وسلف وديون في الاتجاهين، وجمعيات بأدوارها ومواعيدها، وتقسيم فاتورة بين مجموعة.

**أدوات.** عدّاد غلاء الأسعار، ومقارنة سعر الوحدة، وتسريب الفكة، وتحدي بلا صرف، ورأي في قرار الشراء قبل ما تشتري، وأسعار الذهب مع مدخراتك، وأسعار الصرف مع إجمالي بعملة تانية.

**الأمان والتخصيص.** قفل بالبصمة وإخفاء المحتوى في قائمة التطبيقات المفتوحة، ونسخة احتياطية مشفرة بملف واحد، ونسخ تلقائي اختياري على درايف المستخدم. ولغة ومظهر وأرقام وبداية شهر مالي وأيقونة وويدجتس، كلها باختيار المستخدم.

## التقنيات

التطبيق مكتوب بالكامل بلغة Kotlin (إصدار 2.4) على منصة أندرويد، والواجهة كلها Jetpack Compose مع Material 3، والتنقل بين الشاشات بـNavigation Compose. البيانات محلية على الجهاز عبر Room (إصدار 2.7) مع KSP وترحيلات مكتوبة يدويًا، والإعدادات في DataStore، والمهام الدورية زي التذكيرات والنسخ الاحتياطي والملخصات على WorkManager، وحقن التبعيات بـKoin.

الكاميرا بتاعت تصوير الفواتير بـCameraX، وقفل التطبيق بـBiometricPrompt، والويدجتس بـGlance. قراءة الفواتير نصيًا بتتم بمحرك Tesseract مع Leptonica مبني للأوزان الثلاثة (arm64-v8a وarmeabi-v7a وx86_64) وشغال أوفلاين، والتحليل المالي للرسائل والإشعارات وكشوف الحساب محللات مكتوبة بنفسنا بالكوتلن من غير أي خدمة خارجية. الشبكة مقصورة على مصدرين عامين للقراءة فقط (أسعار الذهب وأسعار الصرف) عبر OkHttp وMoshi، والنسخ الاحتياطي الاختياري بيسجل دخول جوجل ويستخدم Drive REST. الصور بتتحمل بـCoil، والاختبارات JUnit مع Robolectric بترند الشاشات الحقيقية لصور من غير جهاز، والبناء Gradle 9 مع Android Gradle Plugin 9.1.

| الطبقة | التقنية |
| --- | --- |
| اللغة | Kotlin 2.4، وXML للموارد والرسومات |
| الواجهة | Jetpack Compose، Material 3، Navigation Compose، Glance للويدجتس |
| البيانات | Room 2.7 مع KSP، DataStore، WorkManager |
| الربط والحقن | Koin |
| الكاميرا والقفل | CameraX 1.5، BiometricPrompt |
| التحليل المحلي | Tesseract + Leptonica، محللات SMS والإشعارات والكشوف، محرك قواعد للتصنيف |
| الشبكة | OkHttp 4، Moshi، Google Sign-In، Drive REST |
| الاختبار | JUnit 4، Robolectric 4.16 |
| البناء | Gradle 9، AGP 9.1، minSdk 26، target 36 |

## البناء والاختبار

تقدر تبني نسخة لاستخدامك الشخصي غير التجاري. النشر والتوزيع والاستخدام التجاري محتاجين إذن كتابي.

المتطلبات: JDK 21، وأندرويد SDK مع build-tools 36، ومفتاح توقيع لو عايز نسخة release موقعة.

```bash
./gradlew :app:assembleDebug          # نسخة تجريبية
./gradlew :app:testDebugUnitTest      # الاختبارات
./gradlew :app:assembleRelease        # نسخة موقعة
```

التوقيع بيقرا مسار المفتاح والاسم وكلمات السر من متغيرات البيئة `QIRSHAK_STORE_FILE` و`QIRSHAK_KEY_ALIAS` و`QIRSHAK_STORE_PASSWORD` و`QIRSHAK_KEY_PASSWORD`، فمفيش أي سر مكتوب جوه الريبو.

## الخصوصية

كل البيانات المالية في التخزين الخاص بالتطبيق على الجهاز. التحليل والتصنيف وقراءة الفواتير والتعرف على الصوت كله محلي. الوصول للإشعارات مقصور على التطبيقات اللي المستخدم يضيفها بنفسه، وأكواد التحقق مبتتخزنش أبدًا. الشبكة مقصورة على مصدرين عامين لأسعار الذهب والصرف، وعلى درايف المستخدم نفسه لو فعّل النسخ التلقائي. النسخة الاحتياطية اللي بتصدّرها بإيدك محمية بـAES-GCM بمفتاح مشتق من كلمة سر المستخدم. النسخة التلقائية على درايف بتتشفّر بكلمة السر لو اخترت المسار ده، ولو اخترت مسار حساب جوجل فالملف مش متشفّر ومحمي بحسابك على درايف بس.

## الرخصة

جميع الحقوق محفوظة لحمزة حسام. تقدر تشوف السورس وتنسخه وتعدّله لاستخدامك الشخصي غير التجاري فقط. النشر والتوزيع والاستخدام التجاري محتاجين إذن كتابي. التفاصيل في [ملف الرخصة](LICENSE). خط Noto Kufi Arabic موزع تحت SIL Open Font License 1.1، وتفاصيله في [OFL.txt](OFL.txt).

---
---

# Qirshak

An Egyptian personal finance app that does the whole job on the phone: it records a transaction from a bank message, a wallet notification, your voice or a photo of a receipt, then keeps budgets, a daily allowance, installments and subscriptions, and reports that read at a glance. All your data stays on your device. No server and no account required — Google Drive sync is entirely optional and uses your own account.

The interface is Arabic first, right to left, with Western digits and the Egyptian pound as the base currency. An English interface ships as a second locale for anyone who prefers it.

## Download

Always the newest build, from one stable link:

https://github.com/HamzaHossam01/qirshak/releases/latest/download/Qirshak.apk

Every release carries the file as `Qirshak.apk` so the link never changes.

## Screenshots

<div align="center">
  <img src="docs/screenshots/01-home.png" width="300" alt="Home screen">
  <br>
  <sub><b>Home</b> — today's spending and the daily allowance in one line, with the month's remaining, spent and income below, then the latest transactions by merchant.</sub>
</div>

<div align="center">
  <img src="docs/screenshots/02-add-expense.png" width="300" alt="Add expense screen">
  <br>
  <sub><b>Recording a transaction</b> — amount, type, category, account and date on a single screen, with no extra steps.</sub>
</div>

<div align="center">
  <img src="docs/screenshots/03-statistics.png" width="300" alt="Statistics screen">
  <br>
  <sub><b>Statistics</b> — daily average, category shares, a day-by-day spending chart and the merchants you actually use.</sub>
</div>

<div align="center">
  <img src="docs/screenshots/04-subscriptions.png" width="300" alt="Subscriptions screen">
  <br>
  <sub><b>Subscriptions</b> — recurring charges with a two-day warning before the next one, ready to confirm or dismiss.</sub>
</div>

<div align="center">
  <img src="docs/screenshots/05-settings.png" width="300" alt="Settings screen">
  <br>
  <sub><b>Settings</b> — language, theme, digits, fiscal month start, launcher icon, accounts and cards.</sub>
</div>

Every screenshot above is a render of the real screens in this codebase at 390 dp, not a mockup.

## What it does

**Recording transactions.** Full manual entry, automatic capture from the notifications of the bank and wallet apps the user whitelists (InstaPay, Vodafone Cash, banks), voice entry in Egyptian Arabic on the on-device recogniser, receipt photos read by on-device OCR, and statement import from pasted text or CSV. Anything the parser is unsure about goes to a review inbox instead of being posted silently, and categorisation is inferred from the merchant name and refined by the user's own rules.

**Budgeting.** A monthly limit per category with rollover of what is left, a daily allowance that tells the user what they can spend today, envelope budgeting for splitting income, and an end-of-month forecast based on the current burn rate.

**Import from one screenshot.** A single screenshot holding three or four messages becomes transactions, each with its own amount, and Qirshak recognises the bank from the sender name or the message text for more than thirty banks and wallets.

**Reporting.** Statistics with a daily chart, category shares and top merchants; a weekly summary written in Arabic; a monthly report exported as a shareable image; and CSV export of everything or of a chosen date range that opens cleanly in Excel.

**Commitments.** Recurring subscription detection, the charge written into the ledger on its date by itself, and a warning before the next one, installments tracked month by month with paid and unpaid state, and credit-card bills with their due dates.

**Accounts and people.** Multiple accounts (cash, bank, wallet) and cards, money lent and borrowed with settlement, money circles with turn order and dates, and bill splitting for a group.

**Tools.** Price watch on a tracked item, unit-price comparison, small-change leak detection, a no-spend challenge, a before-you-buy verdict, gold prices with a personal holdings tracker, and exchange rates with a secondary-currency total.

**Safety and customisation.** A fingerprint lock with content hidden in the recents screen, an encrypted single-file backup, and an optional automatic backup to the user's own Drive. Language, theme, digits, fiscal month start, launcher icon and home-screen widgets are all the user's choice.

## Adding a bank that is not in the list

1. Open Settings → Notifications and banks.
2. Tap "Refresh the list": it shows the apps that posted a notification in the last seven days, with the package name under each app name. Tap "Add" next to your bank.
3. If your bank is not there yet, make a small transfer or open the bank app so it posts a notification, then refresh again.
4. Or add the package name by hand. You can find it from the Play Store page of the app (`play.google.com/store/apps/details?id=com.example.bank`) or from the app's own info screen. An unknown package is accepted with a warning rather than rejected.
5. Capture also needs notification access for Qirshak, and the notification itself must carry the amount. Apps that only send SMS cannot be read, and we never ask for SMS access.

## Technology

The app is written entirely in Kotlin 2.4 on Android. The interface is Jetpack Compose with Material 3, and navigation runs on Navigation Compose. Data lives on the device in Room 2.7 with KSP and hand-written migrations; settings sit in DataStore; periodic work such as reminders, backups and summaries runs on WorkManager; and dependencies are wired with Koin.

Receipt capture uses CameraX, the app lock uses BiometricPrompt, and the home-screen widgets use Glance. Receipt text is read by Tesseract with Leptonica, built for all three ABIs (arm64-v8a, armeabi-v7a, x86_64) and running fully offline. The parsers for bank SMS, payment notifications, receipts and statements are written in Kotlin in this repository, with no external service involved. Networking is limited to two read-only public sources for gold and exchange rates over OkHttp and Moshi, plus the user's own Google Drive when they enable the optional backup. Images load with Coil, tests run on JUnit with Robolectric and render the real screens to images without a device, and the build runs on Gradle 9 with the Android Gradle Plugin 9.1.

| Layer | Technology |
| --- | --- |
| Language | Kotlin 2.4, XML for resources and vector drawables |
| Interface | Jetpack Compose, Material 3, Navigation Compose, Glance widgets |
| Data | Room 2.7 with KSP, DataStore, WorkManager |
| Wiring | Koin |
| Camera and lock | CameraX 1.5, BiometricPrompt |
| On-device processing | Tesseract and Leptonica, SMS/notification/statement parsers, rule engine for categorisation |
| Networking | OkHttp 4, Moshi, Google Sign-In, Drive REST |
| Testing | JUnit 4, Robolectric 4.16 |
| Build | Gradle 9, AGP 9.1, minSdk 26, target 36 |

## Building and testing

You may build the app for your own non-commercial use. Publishing, distributing, or commercial use requires written permission.

Requirements: JDK 21, the Android SDK with build-tools 36, and a keystore for a signed release build.

```bash
./gradlew :app:assembleDebug          # debug build
./gradlew :app:testDebugUnitTest      # unit and render tests
./gradlew :app:assembleRelease        # signed release build
```

Release signing reads the keystore path, alias and passwords from the `QIRSHAK_STORE_FILE`, `QIRSHAK_KEY_ALIAS`, `QIRSHAK_STORE_PASSWORD` and `QIRSHAK_KEY_PASSWORD` environment variables, so no secret lives in the repository.

## Privacy

All financial data stays in the app's private storage on the device. Parsing, categorisation, receipt reading and speech recognition all run locally. Notification access covers only the apps the user whitelists, and one-time passwords are never stored. Network access is limited to the two public price sources and, if the user enables it, their own Google Drive. A backup you export yourself is protected with AES-GCM using a key derived from your passphrase. The automatic Drive copy is encrypted with your password if you chose that path; if you chose the Google-account path the file is not encrypted and is protected by your Drive account alone.

## License

All rights reserved. You may view, copy, and modify the source for your own personal, non-commercial use. Publishing, distributing, or commercial use requires written permission. See [LICENSE](LICENSE) for permissions and restrictions. The Arabic typeface (Noto Kufi Arabic) is distributed under the SIL Open Font License 1.1; see [OFL.txt](OFL.txt).
