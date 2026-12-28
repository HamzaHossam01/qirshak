# سجل بناء 1.0.6 (versionCode 64 حتى 73)

التفاصيل بناءً ببناء للشغل اللي اتحوّل لقرشك 1.0.6. ملخص النسخة للناس في [RELEASE-1.0.6-body.md](RELEASE-1.0.6-body.md).

# Build log 1.0.6 (versionCode 64 to 73)

Build-by-build detail of the work that became Qirshak 1.0.6. The release summary for readers is in [RELEASE-1.0.6-body.md](RELEASE-1.0.6-body.md).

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

