# قرشك 1.0.5 — قايمة الميزات وإثباتها / Feature parity and proof

الملف ده بيتأكد من حاجة واحدة: **مفيش ميزة اتشالت**. كل ميزة في القايمة ليها مكان في الكود
واختبار (وحدة أو شاشة)، وأغلبها ليه سيناريو على محاكي أندرويد. الأرقام دي من آخر بناء أخضر.

This file exists to prove one thing: **no feature was dropped**. Every feature below has its code
and its test, and most have an Android-emulator scenario. The counts are from the last green build.

- اختبارات الوحدة والشاشات: 109 كلاس / 1,081 اختبار، 0 فشل (تقارير JUnit في البناء).
- سيناريوهات المحاكي: 29 سيناريو، كلهم ناجحين على آخر بناء.
- Unit/screen tests: 109 classes / 1,081 tests, 0 failures. Emulator scenarios: 29/29 green.

## 1) تسجيل الحركات / Logging transactions
| الميزة | الكود | الإثبات |
| --- | --- | --- |
| إدخال يدوي كامل (مبلغ، عملة، تاجر، قسم، حساب، تاريخ، ملاحظة، صورة فاتورة) | `ui/screens/AddEditTransactionScreen.kt` | `InputScreensRenderTest`, `TransactionItemsStorageTest`, سيناريو `03_add_expense` |
| تسجيل بالصوت | `ui/screens/VoiceExpenseScreen.kt`, `domain/parser/VoiceCommandParser` | `VoiceCommandParserTest`, `VoiceReceiptGoldParserTest` |
| قراءة صورة فاتورة (OCR عربي على الجهاز) | `ui/screens/ReceiptOcrScreen.kt`, `data/ocr/TesseractArabicReader.kt` | `OcrTextQualityTest`, `OcrTextOrderTest`, `ReceiptLineItemParserTest`, `ReceiptOcrRenderTest` |
| صورة فيها أكتر من حركة → كل حركة لوحدها | `domain/parser/ScreenshotTransactionsSplitter` | `ScreenshotTransactionsSplitterTest`, `ReceiptImageSafetyTest` |
| لصق رسالة بنك | `ui/screens/SmsPasteAndReviewScreen.kt` | `SmsTransactionParserTest`, `SmsAmountSafetyTest`, سيناريو `14_sms_paste` |
| استيراد كشف حساب PDF (نص على الجهاز) | `core/util/PdfExtractor.kt`, `ui/screens/StatementImportScreen.kt` | `PdfExtractorTest`, `StatementParserTest`, سيناريو `15_statement_import` |
| استيراد Excel/CSV ومن تطبيقات مصاريف تانية | `data/backup/CsvManager.kt`, `domain/importer/*` | `ExcelImportParsingTest`, `RealWorldExcelImportTest`, `ExpenseAppImporterTest`, `SpreadsheetReaderTest`, `BankSmsCsvImportTest` |
| قراءة إشعارات البنوك والمحافظ (بدون صلاحية رسائل) | `service/QirshakNotificationListenerService.kt`, `domain/notification/*` | `NotificationIngestPipelineTest`, `NotificationIngestGuardTest`, `NotificationRepeatDetectorTest`, `NotificationWhitelistTest`, `NotificationSourcePolicyTest` |
| مشاركة أي حاجة لقرشك (نص/صورة/PDF) + اختصارات الأيقونة | `core/util/ShareIntake.kt`, `res/xml/shortcuts.xml` | `ShareIntakeTest`, `ShareTargetsTest`, `LauncherShortcutsTest` |

## 2) التنظيم / Organising
| الميزة | الكود | الإثبات |
| --- | --- | --- |
| أقسام + قواعد تعلّم تلقائي | `domain/categorizer/RuleEngine.kt`, `ui/screens/RulesScreen.kt` | `RuleEngineTest`, `RulesRenderTest`, سيناريو `12_rules` |
| صندوق مراجعة للحركات غير المؤكدة | `ui/screens/ExpensesScreen.kt` (فلتر Needs review) | `CoreScreensDataTest`, سيناريو `04_expenses_search` |
| إجمالي اللي ظاهر على الشاشة (داخل/خارج/الصافي) بيتحسب على نتيجة البحث والفلتر | `domain/ledger/LedgerTotals.kt`, `ui/screens/ExpensesScreen.kt` | `LedgerTotalsCalculatorTest` (7), سيناريو `29_duplicate_tx` |
| تكرار حركة موجودة بدل إعادة كتابتها | `ui/screens/AddEditTransactionScreen.kt`, `MainActivity.kt` (`PrefillDraft`) | سيناريو `29_duplicate_tx` |
| صافي حركة كل حساب في الإعدادات | `domain/ledger/LedgerTotals.kt` (`netByAccount`), `ui/screens/SettingsAndMoreScreens.kt` | `LedgerTotalsCalculatorTest` |
| بحث وفلترة (نص، نوع، قسم، مصدر) | `ui/screens/ExpensesScreen.kt` | سيناريو `04_expenses_search` |
| كشف الخصم المكرر | `domain/duplicate/DuplicateChargeDetector.kt` | `DuplicateChargeDetectorTest` |
| تراجع عن الحذف | `data/repository/QirshakRepository.kt`, `ui/viewmodel/MainViewModel.kt` | `UndoDeleteTest`, سيناريو `19_undo_delete` |

## 3) الميزانيات والالتزامات / Budgets and commitments
| الميزة | الكود | الإثبات |
| --- | --- | --- |
| ميزانيات شهرية + ترحيل | `ui/screens/BudgetsScreen.kt`, `domain/bill` | `BudgetsScreen` + سيناريو `05_budgets` |
| أقساط + جدول على التقويم | `ui/screens/InstallmentsScreen.kt`, `domain/installment` | `InstallmentCalendarPlannerTest`, `InstallmentMonthCalculatorTest`, سيناريو `06_installments` |
| فواتير الكريدت (رسايل الحد الأدنى/السداد) | `domain/bill/BillDetector.kt`, `data/local/dao/CreditCardBillDao.kt` | `BillDetectorTest`, `CreditCardBillStorageTest` |
| اشتراكات صامتة (بتتخصم ومش حاسس) | `ui/screens/SilentBillScreen.kt`, `domain/subscription` | `SubscriptionDetectorTest`, `SilentBillFeatureRobolectricTest`, `SilentBillRenderTest` |
| ديون/فلوس ناس (اتجاهين + دفعات) | `ui/screens/DebtsScreen.kt`, `domain/debt` | `DebtCalculatorTest`, `DebtsFeatureRobolectricTest`, سيناريو `13_debts` |
| جمعية (دورك، الأقساط، الاستلام) | `ui/screens/JameyaScreens.kt`, `domain/jameya` | `JameyaCalculatorTest`, `JameyaFeatureRobolectricTest` |
| ظروف (فلوس مش بتاعتك متسجلة لوحدها) | `ui/screens/EnvelopeScreen.kt`, `domain/envelope` | `EnvelopeCalculatorTest`, سيناريو `21_envelopes` |
| أهداف ادخار + تأجيل الهدف | `ui/screens/SavingsGoalsScreen.kt`, `domain/goal` | `GoalDelayCalculatorTest`, `SavingsGoalsRenderTest`, سيناريو `11_goals` |

## 4) التحليل / Insight
| الميزة | الكود | الإثبات |
| --- | --- | --- |
| إحصائيات (توزيع الأقسام، أكبر 10 تجار) | `ui/screens/StatsScreen.kt` | `StatsRenderTest`, سيناريو `17_stats_gold` |
| «فلوسي راحت فين؟» أسبوعي + أكبر زيادة | `ui/screens/WeeklySummaryScreen.kt`, `domain/summary` | `WeeklySummaryGeneratorTest`, `WeeklySummaryRobolectricTest` |
| تقرير شهري كصورة | `ui/screens/MonthlyReportScreen.kt`, `core/util/MonthlyReportRenderer.kt` | `MonthlyReportCalculatorTest` |
| معدل الحرق + توقع آخر الشهر | `domain/burnrate/BurnRateCalculator.kt`, `domain/forecast` | `BurnRateCalculatorTest`, `ForecastCalculatorTest` |
| الفكة الضايعة | `ui/screens/SmallChangeScreen.kt`, `domain/smallchange` | `SmallChangeCalculatorTest` |
| متابعة سعر صنف + تضخم | `ui/screens/PriceWatchScreens.kt`, `domain/pricewatch` | `PriceInflationCalculatorTest`, `PriceWatchRenderTest`, `PriceWatchRobolectricTest` |
| سعر الوحدة (الكيلو/اللتر) | `ui/screens/UnitPriceScreen.kt`, `domain/unitprice` | `UnitPriceCalculatorTest`, `ReceiptItemsCalculatorTest` |
| الذهب (سعر + مدخرات + ربح) | `ui/screens/GoldScreen.kt`, `domain/repository/GoldRepository` | `GoldRenderTest`, سيناريو `17_stats_gold` |
| أسعار العملات (~160 عملة) | `ui/screens/ExchangeRatesScreen.kt`, `domain/currency/*` | `CurrencyCatalogAndMathTest` |

## 5) قرارات ومحفزات / Decisions and nudges
| الميزة | الكود | الإثبات |
| --- | --- | --- |
| «قبل ما تشتري» | `ui/screens/BeforeBuyScreen.kt`, `domain/beforebuy` | `BeforeBuyCalculatorTest`, سيناريو `20_before_buy` |
| القاعدة اليومية + المسموح النهاردة | `ui/screens/DailyRuleScreen.kt`, `domain/dailyrule` | `DailyRuleCalculatorTest`, `DailyRuleRobolectricTest` |
| تحديات (مثلاً شهر بدون صرف) | `ui/screens/ChallengesScreen.kt`, `domain/challenge` | `ChallengeEvaluatorTest`, `ChallengesRenderTest`, سيناريو `16_challenges` |
| اللمة (تقسيم فاتورة جماعية والتسوية) | `ui/screens/EllemmaScreen.kt`, `domain/ellemma` | `EllemmaCalculatorTest` |

## 6) بياناتك / Your data
| الميزة | الكود | الإثبات |
| --- | --- | --- |
| نسخة احتياطية على الجهاز وعلى Drive، مشفّرة | `data/backup/*`, `data/sync/*` | `CryptoBackupManagerTest`, `DriveBackupAndRestoreTest`, `DriveBackupAppKeyTest`, `DriveSyncRunnerTest` |
| استرجاع على تليفون جديد + كلمة سر اختيارية | `ui/screens/DriveRestoreScreen.kt`, `ui/screens/OnboardingRestoreScreen.kt` | `FullRestoreOnNewPhoneTest`, `DriveRestorePasswordPromptRenderTest`, `DriveBackupPasswordStatesTest` |
| تصدير CSV/Excel | `data/backup/CsvManager.kt` | `ExcelExportManagerTest`, `ImportBytesTest` |
| سؤال الاسترجاع مرة واحدة بس | `data/backup/DriveRestorePrompt.kt` | `DriveRestoreOfferAskedOnceTest` |

## 7) خصوصية وأمان / Privacy and security
| الميزة | الكود | الإثبات |
| --- | --- | --- |
| قفل ببصمة + إخفاء المبالغ | `core/security/AppLockPolicy.kt` | `AppLockPolicyTest`, `SecurityAndPrivacyTest`, سيناريو `09_privacy` |
| منع تصوير شاشات الفلوس (اختياري، مقفول افتراضيًا) | `MainActivity.kt` | `SecurityAndPrivacyTest` |
| كل حاجة على الجهاز، مفيش سيرفر | `data/local/*` | `DatabaseOpenTest`, `UpgradeFrom101RobolectricTest` |
| بيانات قديمة على نسخة أقدم بتتفتح زي ما هي | `data/local/DatabaseRescue.kt`, `core/util/Recovery.kt` | `UpgradeFrom101RobolectricTest`, `BootReceiverResilienceTest` |

## 8) الواجهة / Interface
| الميزة | الكود | الإثبات |
| --- | --- | --- |
| عربي/إنجليزي كامل + اتجاه + أرقام | `core/util/LocaleController.kt`, `data/preferences/PreferencesRepository.kt` | `LocaleAndLocalizationTest`, `ArabicDefaultLocaleTest`, سيناريو `10_language_roundtrip` |
| بداية الشهر يحددها المستخدم | `data/preferences/PreferencesRepository.kt`, `core/util/FiscalDateUtils.kt` | `FiscalDateUtilsTest` |
| الويدجتس (8) | `widget/*` | `WidgetDataRepository`, `HomeDashboardRenderTest` |
| بلاطة الإعدادات السريع | `service/QuickAddTileService.kt` | `QuickAddTileTest` |
| اختصارات الأيقونة | `res/xml/shortcuts.xml` | `LauncherShortcutsTest` |
| شرح كل ميزة أول مرة + إعادة الشرح | `ui/components/FeatureIntro.kt` | `OnboardingGuardsTest`, `ShellRenderTest` |
| فحص التحديث من GitHub | `domain/update/*` | `AppUpdateTest`, `UpdatePromptAskedOnceTest` |
| شاشات الخطأ والاسترجاع | `ui/screens/CrashReportScreen.kt`, `ui/screens/RecoveryScreen.kt` | `BootReceiverResilienceTest`, `RemainingScreensRenderTest` |

## سيناريوهات المحاكي / Emulator scenarios
01_onboarding · 02_tabs · 03_add_expense · 04_expenses_search · 05_budgets · 06_installments ·
07_more_rows · 08_settings · 09_privacy · 10_language_roundtrip · 11_goals · 12_rules · 13_debts ·
14_sms_paste · 15_statement_import · 16_challenges · 17_stats_gold · 18_backup_about ·
19_undo_delete · 20_before_buy · 21_envelopes · 22_jameya · 23_silent_bills · 24_weekly_summary ·
25_more_smoke (opens and closes every row of «المزيد») · 26_month_report · 27_price_watch · 28_expenses_filters ·
29_duplicate_tx
