# قرشك 1.0.5

نسخة الاستيراد: قرشك بقى يفهم رسايل البنك النصية، ويقرا الصور بنفسه على الجهاز، وملفات Excel بتتقرا كجدول. ومعاها تنضيف واختيار المستخدم في منع تصوير الشاشات.

## اللي اتضاف في النسخة دي

### استيراد من رسايل البنك

- لو صدّرت رسايل بنكك كملف فيه رسالة واحدة في كل سطر، قرشك بيقرا السطر كرسالة بنك ويطلّع منه المبلغ والتاجر والتاريخ والوقت بالكود.
- الأرقام العربية والإنجليزية والفواصل والعملات («جم»، «جنيه»، «EGP») كلها مقروءة.
- أي سطر مش عملية خصم — عرض ترويجي، كود تحقق، سطر رصيد بس — بيتخطى من غير ما يتحسب خطأ.
- التاريخ في الرسالة بييجي من غير سنة («يوم 03-12 الساعة 13:00»)، وقرشك بيسنّته على السنة الحالية، ولو طلع في المستقبل بيبقى من اللي فاتت.

### استيراد من صورة

- صورة رسالة بنك أو فاتورة بتتقرا على الجهاز نفسه، من غير إنترنت ومن غير سيرفر ومن غير أي حساب.
- قراءة النصوص العربي مدمجة في التطبيق، وبتشتغل على الصور العادية واللقطات.
- النص اللي بيتقرا بيدخل نفس معاينة الاستيراد اللي بتطلّع المبلغ والتاجر، فتشوف النتيجة قبل أي حفظ.

### ملفات Excel

- زرار الاستيراد بقى يقرا `.xlsx` كجدول حركات بدل ما يقراه كنص، وبيشتغل مع ملفات أي تطبيق تاني.

### منع تصوير الشاشات

- بقى اختيار المستخدم: سويتش في الإعدادات ← الخصوصية، مطفّي افتراضيًا.
- مش بيتفعّل لوحده لما تشغّل قفل البصمة.
- شاشة الترحيب بتقولك مكانه في سطر واحد، من غير أي قرار إجباري.

### شاشة الأعطال

- لو التطبيق اتقفل، الشاشة اللي بتظهر بقيت قصيرة ومطمّنة: بياناتك سليمة، وزر واحد للتكملة، من غير أي نص تقني.

### تنضيف قبل النشر

- اتشال سجل التشغيل اللي كان بيتكتب على الجهاز، ومعاه النسخة اللي كانت بتتحط في مجلد التنزيلات العام.
- اتشالت شاشة «بصمة الإصدار» اللي كانت بتظهر أول فتحة بعد كل بناء.

## إصلاحات في نفس النسخة (versionCode 59)

- **الاستيراد ما بيرجّعكش للشاشة الرئيسية.** الشاشة اللي انت واقف عليها بقت تفضل زي ما هي بعد ما تقفل الشاشة أو ترجع من منتقي الملفات أو تفتح التطبيق تاني. قبل كده كان بيرجع للرئيسية ويضيّع الصفوف اللي اتقرت.
- **ملف الإكسل بيتقرا صح.** القراءة بقت على خيط منفصل وبحد أقصى للحجم، ونوع الملف بيتعرف من محتواه: ملف إكسل من غير امتداد في اسمه بيتقرا كإكسل برضه، وملف الإكسل القديم بيقولك تحوّله بدل ما يتقرا كنص بايظ.
- **صورة الفاتورة بتتصغّر قبل القراءة.** صور الكاميرا الكبيرة كانت بتتفك بحجمها الكامل فتقفل التطبيق؛ بقت تتفك بحجم أصغر، ولو الكاميرا أو محرك القراءة مش قادرين يشتغلوا بيظهرلك رسالة بدل ما التطبيق يقفل.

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
- **حقول وأزرار النوافذ بقت ظاهرة لأدوات الوصول.** نوافذ إضافة ميزانية أو تقسيط أو هدف توفير أو قاعدة تصنيف أو دين كانت عناصرها مش ظاهرة في شجرة الوصول، فقارئ الشاشة ما كانش بيشوف الحقول. بقت ظاهرة ومسمّاة، وده اللي خلّى اختبار الإيموليتر يقدر يدوس عليها كمان.
- **اختبار على جهاز أندرويد قبل أي نشر.** كل بناء بقى يشغّل التطبيق نفسه على إيموليتر أندرويد ويمشي سيناريوهات مكتوبة على الشاشات والزراير، ويصوّر النتيجة. ده مش ميزة جوه التطبيق، لكنه اللي بيمنع نسخة معطوبة توصلك.

## Fix in the same release (versionCode 63)

- **Month names and dates now follow the app's language, not the phone's.** With the app in English on an Arabic phone, the home screen said "ديسمبر • Week 4"; the other way round, an English date appeared inside an Arabic screen. Date formatting read the device locale instead of the language you picked inside the app. Month names, dates and times now follow the app.
- **Dialog fields and buttons are now visible to accessibility tools.** The fields in the add-budget, instalment, savings-goal, rule and debt dialogs were missing from the accessibility tree, so a screen reader could not see them. They are exposed and labelled now, which is also what lets the emulator suite tap them.
- **The app is driven on an Android device before anything ships.** Every build now installs the app on an Android emulator and runs written scenarios across its screens and buttons, and records the result. That is not a feature inside the app; it is what stops a broken build from reaching you.
