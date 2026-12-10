# نصوص النشر على Google Play وإفصاح Data Safety — تطبيق قرشك (Qirshak)

## ١) وصف المتجر (Store Listing)

### العنوان (≤ ٣٠ حرف)
قرشك: تتبع المصاريف

### الوصف المختصر (≤ ٨٠ حرف)
تتبع مصاريفك وميزانيتك وأقساطك وأهداف التوفير وأسعار الذهب على جهازك بخصوصية تامة.

### الوصف الكامل (عربي)
**قرشك** هو رفيقك الشخصي لإدارة المصاريف والميزانيات الشهرية والأقساط وأهداف التوفير ومدخرات الذهب — يعمل بالكامل على جهازك بدون حسابات سحابية وبدون أي اشتراكات أو إعلانات.

**أهم المميزات:**
• **تسجيل تلقائي ذكي من إشعارات البنوك (Notification Access):** عند موافقتك وتفعيل إذن «الوصول للإشعارات»، يقرأ التطبيق إشعارات تطبيقات البنوك والمحافظ المصرية التي تختارها في القائمة البيضاء فقط على جهازك (CIB، البنك الأهلي، بنك مصر، QNB، بنك الإسكندرية، HSBC، InstaPay، فوري، فودافون كاش، اتصالات كاش، أورنج كاش، ValU) لتسجيل مصاريفك فورًا — مع تجاهل أي تطبيق آخر أو أكواد OTP تمامًا.
• **٤ طرق سريعة للإدخال:** الإدخال اليدوي، التسجيل الصوتي بالعربية المصرية، تصوير الفواتير وقراءة الإجمالي محليًا (ML Kit)، ولصق أو مشاركة نصوص الإشعارات والرسائل البنكية كبديل يعمل حتى بدون أي صلاحيات.
• **تصنيف تلقائي يتعلّم منك:** يعتمد على قواعدك الخاصة وقاموس محلي للمتاجر المصرية بدون إرسال بياناتك لأي خادم.
• **الميزانيات والأقساط وأهداف التوفير:** حدد ميزانية للشهر ولكل تصنيف مع تنبيهات محلية عند ٨٠٪ و١٠٠٪، وتابع أقساطك وجدول مواعيدها وتنبيهاتها قبل الاستحقاق، وتابع أهداف التوفير الخاصة بك.
• **أسعار الذهب ومدخراتي:** متابعة عيار ٢٤ / ٢١ / ١٨ والجنيه الذهب مع حاسبة علاوة السوق ومحفظة مدخراتك.
• **خصوصية وأمان كامل:** بياناتك مخزنة محليًا على جهازك فقط، مع قفل بالبصمة، ومنع لقطات الشاشة، وتصدير/استيراد CSV ونسخة احتياطية مشفرة على جهازك.

---

### Store Listing (English)
**Title:** Qirshak: Expense Tracker
**Short Description:** Track expenses, budgets, installments, savings goals, and gold prices privately on-device.

**Full Description:**
Qirshak is a private, offline-first personal expense, budget, installment, savings goals, and gold portfolio tracker built for Egypt. All financial records stay strictly on your device—no cloud accounts, no analytics SDKs, and no third-party data sharing.

• **Whitelisted Bank & Wallet Notification Access (Optional):** With your explicit consent via an in-app prominent disclosure and Android Notification Access permission, Qirshak parses financial alerts strictly from your enabled Egyptian banks and mobile wallets (CIB, NBE, Banque Misr, QNB, AlexBank, HSBC, InstaPay, Fawry, Vodafone Cash, Etisalat Cash, Orange Cash, ValU). Notifications from any non-whitelisted app are ignored before reading content, and OTPs or non-financial texts are never stored.
• **Zero SMS Permissions:** Does not request `READ_SMS` or `RECEIVE_SMS`. Also includes a manual paste/share (`ACTION_SEND`) option using the same unified on-device parser.
• **Voice, Camera & Manual Entry:** Egyptian Arabic voice entry, on-device receipt OCR (`CameraX` + bundled `ML Kit`), monthly budgets with 80%/100% alerts, installment schedules, savings goals, gold portfolio tracking, CSV (`UTF-8 BOM`), and encrypted local ZIP backup.

---

## ٢) إفصاح الأمان والبيانات (Google Play Data Safety & Notification Access Policy)

- **استخدام Notification Access (`BIND_NOTIFICATION_LISTENER_SERVICE`):**
  - **الغرض المشروع:** تجميع الإشعارات المالية لتسجيل المصاريف الشخصية تلقائيًا على الجهاز من تطبيقات البنوك والمحافظ المصرية المحددة في القائمة البيضاء فقط.
  - **القائمة البيضاء وحماية الخصوصية:** يتم فحص `packageName` مقابل القائمة البيضاء التي فعّلها المستخدم قبل قراءة أي محتوى من `Notification.extras`؛ أي تطبيق غير مفعّل في القائمة البيضاء يتم تجاهله فورًا دون قراءة نصه.
  - **الإفصاح البارز (Prominent Disclosure):** تعرض شاشة «الوصول لإشعارات البنوك» إفصاحًا صريحًا يوضح البيانات المقروءة، والمعالجة المحلية، وكيفية الإلغاء، ولا يظهر زر فتح إعدادات `ACTION_NOTIFICATION_LISTENER_SETTINGS` إلا بعد موافقة المستخدم الصريحة. يعمل التطبيق بكامل وظائفه الأخرى حتى إذا رُفضت الصلاحية.
  - **لا تخزين لرموز التحقق (OTP):** المحلل الموحّد يرفض رسائل OTP والإشعارات الترويجية غير المالية فورًا دون حفظ أي نص خام لها.
- **هل يجمع التطبيق أو يشارك أي بيانات مستخدم؟ (Data Safety Declaration):**
  - **لا جمع ولا مشاركة (No data collected / No data shared):** تتم معالجة الإشعارات والعمليات والفواتير والصوت محليًا على الجهاز فقط (`Room` و`DataStore`). لا يحتوي التطبيق على أي تحليلات (`Analytics`) أو خوادم خلفية أو رفع لبيانات المستخدم.
  - **الاستثناء الوحيد للشبكة:** جلب أسعار الذهب وسعر الصرف العام بدون إرسال أي بيانات أو معرفات شخصية.
- **حذف البيانات:**
  - يتوفر زر «احذف كل بياناتي» داخل شاشة «الخصوصية والأمان» لحذف كافة البيانات المحلية فورًا.
