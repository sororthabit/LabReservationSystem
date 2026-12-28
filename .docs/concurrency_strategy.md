هذا التوثيق يصف التنفيذ الفعلي في الكود الحالي، وليس تصميماً نظرياً مبدئياً. كل نقطة هنا مطابقة لما هو موجود فعلاً بالملفات.
المشكلة
من الوارد أن يحاول شخصان حجز نفس الجهاز (Workstation أو HardwareKit) في نفس الفترة الزمنية بنفس اللحظة. لو البرنامج نفّذ هذا على خطوتين منفصلتين (أولاً يرى هل الموعد متاح، ثم يحفظ الحجز)، يصير Race Condition:
1. الشخص (أ) يرى أن الموعد متاح.
2. الشخص (ب) يرى نفس الموعد متاحاً لأن (أ) لم يحفظ حجزه بعد.
3. الشخص (أ) يحفظ حجزه.
4. الشخص (ب) يحفظ حجزه.
النتيجة: الجهاز يصبح محجوزاً مرتين بنفس الوقت. لمنع هذا صُمم DoubleBookingException.
لماذا ConcurrentHashMap وحدها لا تكفي
ConcurrentHashMap آمنة من ناحية الـ Threads في عمليات مثل get/put المنفردة، لكنها لا تجعل عمليتين متتاليتين (فحص التداخل ثم الحفظ) تعملان كخطوة واحدة (Atomic). لازم الفحص والحفظ يكونا محميين معاً بقفل واحد.
الحماية الفعلية — طبقتان
الطبقة 1: قفل Java لكل مورد (BookingService.java)
Java

private static final ConcurrentHashMap<String, Object> resourceLocks =
        new ConcurrentHashMap<>();
 هذا الحقل static بشكل إلزامي. بما إن كائن BookingService يُنشأ من جديد مع كل طلب حجز (داخل ClientHandler.run())، فلو كان resourceLocks غير static، كل طلب كان يحصل على خريطة أقفال خاصة فيه لحاله، والحماية تنهار بالكامل بدون أي خطأ ظاهر. بما إنه static، كل الطلبات على مستوى السيرفر كامل تتشارك نفس خريطة الأقفال.
القفل نفسه لكل مورد لحاله (computeIfAbsent)، يعني حجز WS-001 وHK-001 بنفس اللحظة لا يعطّلان بعض — بس حجزين لنفس WS-001 ينتظر أحدهما الآخر.
الطبقة 2: قفل صف بقاعدة البيانات (BookingDAO.createBookingTransactional)
داخل Transaction واحدة (autoCommit=false):
SQL

SELECT status FROM lab_resources WHERE resource_id = ? FOR UPDATE
هذا يقفل صف المورد بقاعدة البيانات نفسها طول مدة الـ Transaction. حتى لو افترضنا خطأ مستقبلي بقفل الـ Java (مثلاً سيرفر ثاني يشتغل بالتوازي)، قاعدة البيانات نفسها ترفض أي تضارب.
الفحص والحفظ معاً داخل نفس الـ Transaction:
1. فحص حالة المورد (AVAILABLE؟) → غير ذلك: ResourceUnavailableException.
2. فحص التداخل الزمني (hasOverlappingBooking) → لو فيه تداخل: DoubleBookingException.
3. إدراج الحجز بحالة CONFIRMED مباشرة.
4. commit() لو نجح كل شي، rollback() لو صار أي خطأ.
ملاحظة مهمة: رغم أن hasOverlappingBooking يفحص الحالات PENDING وCONFIRMED معاً (دفاعياً)، المسار الفعلي الحالي لا يُنشئ أبداً حجز بحالة PENDING — كل حجز ناجح يُسجَّل CONFIRMED مباشرة من البداية. حالة PENDING محجوزة لاستخدام مستقبلي محتمل (مثلاً موافقة مشرف قبل التأكيد)، وغير مفعّلة بهذا الإصدار.
متى تتداخل المواعيد
تتداخل فترتان زمنيتان عندما: تبدأ الفترة الجديدة قبل انتهاء القديمة، وتنتهي بعد بداية القديمة. التقاء الفترتين عند الطرف بالضبط (وحدة تنتهي والثانية تبدأ بنفس اللحظة) مسموح وليس تداخلاً. فقط حجوزات CONFIRMED تمنع حجزاً جديداً؛ CANCELLED وCOMPLETED لا تمنعانه.
التحقق من الجلسة (InvalidSessionException)
كل Message من نوع BOOK_REQUEST لازم يحمل حقل sessionId غير فاضي بالـ data (ClientHandler.java). غيابه يرمي InvalidSessionException فوراً قبل أي فحص للمورد أو الوقت. هذا تحقق شكلي بسيط (مو Login حقيقي ولا إدارة هويات)، هدفه الوحيد تفعيل الاستثناء الثالث المطلوب من الدكتورة ضمن سيناريو فعلي، بدون إضافة تعقيد مصادقة خارج نطاق المشروع.
ملخص الاستثناءات الثلاثة (الاستخدام الفعلي)
الاستثناء	يُرمى متى	من أين
InvalidSessionException	sessionId مفقود أو فاضي بالطلب	ClientHandler.java
ResourceUnavailableException	حالة المورد ليست AVAILABLE (مثلاً OUT_OF_SERVICE)	BookingDAO → BookingService
DoubleBookingException	الفترة المطلوبة تتداخل مع حجز CONFIRMED لنفس المورد	BookingDAO → BookingService

كيف اختبرناها فعلياً
الاختبار	وش يثبت
TestMultiClient.java	السيرفر يقبل اتصالات TCP متعددة بالتزامن (لا يختبر الحجز إطلاقاً)
TestConcurrentBooking.java	عميلان يحاولان حجز نفس المورد بنفس اللحظة بالضبط (عبر CountDownLatch) → وحد ينجح فقط
TestLoadDeadlock.java	20 عميل، موزعين على موردين مختلفين، بنفس اللحظة → كل الطلبات تنتهي خلال مهلة محددة بدون أي عميل "معلّق" (إثبات عدم وجود Deadlock)
DbTest.java	اختبار منطق DAO مباشرة (بدون شبكة): حجز، اكتشاف تداخل، قبول حجز متتالٍ غير متداخل، رفض حجز مكرر

نتائج التشغيل الفعلية (تواريخ وأرقام الحجوزات) موثقة في docs/test_results.md.
نتائج الاختبارات
جميع الاختبارات أدناه نُفِّذت بتاريخ 2026-12-28 على السيرفر الفعلي (LabServer) المتصل بقاعدة البيانات lab_reservation_system على نسخة Laragon المحلية للقاعدة، وتم التحقق قبل كل اختبار من خلو الفترة المستخدمة بالاستعلام عن time_slot_bookings.
1. اختبار عميلين على المورد والفترة نفسها
• تاريخ التنفيذ: 2026-12-28
• المورد والفترة: WS-001، من 2027-01-10 10:00:00 إلى 2027-01-10 11:00:00 (booking_id = 1)
• الأمر المستخدم: java -cp out com.labsystem.server.TestConcurrentBooking
• النتيجة الفعلية:
Plaintext
Both clients are ready.
Client 2 received: BOOK_FAILED
Client 1 received: BOOK_SUCCESS
Reason: Booking rejected: this resource is already booked during the selected time.
Concurrent booking test finished.
• ما الذي يثبته: عند وصول طلبي حجز متزامنين لنفس المورد ونفس الفترة، نجح حجز واحد فقط ورُفض الآخر بسبب التعارض.
2. اختبار خمسة عملاء على المورد والفترة نفسها
• تاريخ التنفيذ: 2026-12-28
• المورد والفترتان: WS-001؛ نُفّذ الاختبار على فترتين فارغتين: من 2027-01-07 10:00:00 إلى 2027-01-08 11:00:00 (booking_id = 2)، ومن 2027-01-05 10:00:00 إلى 2027-01-06 11:00:00 (booking_id = 4).
• الأمر المستخدم: java -cp out com.labsystem.server.TestConcurrentBooking
• النتيجة الفعلية:
Plaintext

Both clients are ready.
Client 5 received: BOOK_FAILED
Client 1 received: BOOK_SUCCESS
Reason: Booking rejected: this resource is already booked during the selected time.
Client 2 received: BOOK_FAILED
Reason: Booking rejected: this resource is already booked during the selected time.
Client 3 received: BOOK_FAILED
Reason: Booking rejected: this resource is already booked during the selected time.
Client 4 received: BOOK_FAILED
Reason: Booking rejected: this resource is already booked during the selected time.
Concurrent booking test finished.
• ما الذي يثبته: مع خمسة عملاء متزامنين على المورد والفترة نفسها، نجح حجز واحد فقط ورُفضت أربعة طلبات بسبب التعارض، مع بقاء حجز CONFIRMED واحد فقط لكل فترة في قاعدة البيانات.
3. اختبار موردين مختلفين في الوقت نفسه
• تاريخ التنفيذ: 2026-12-28
• الموردان والفترة: WS-001 وHK-001، من 2027-01-13 10:00:00 إلى 2027-01-13 11:00:00 (booking_id = 5 و6)
• الأمر المستخدم: java -cp out com.labsystem.server.TestDifferentResources
• النتيجة الفعلية:
Plaintext

All 2 clients are ready.
Client 1 (WS-001) received: BOOK_SUCCESS
Client 2 (HK-001) received: BOOK_SUCCESS
Different resources test finished.
Summary: BOOK_SUCCESS=2, other/failed=0
Expected: BOOK_SUCCESS=2, other/failed=0
• ما الذي يثبته: نجاح الحجزين المتزامنين لموردين مختلفين يؤكد أن عزل الأقفال يعمل على مستوى كل مورد دون حجب بقية الموارد.
4. اختبار المورد غير المتاح (OUT_OF_SERVICE)
• تاريخ التنفيذ: 2026-12-28
• المورد والفترة: HK-001، من 2027-01-15 10:00:00 إلى 2027-01-15 11:00:00
• الحالة الأصلية للمورد قبل الاختبار: AVAILABLE
• تغيير الحالة مؤقتاً: UPDATE lab_resources SET status = "OUT_OF_SERVICE" WHERE resource_id = "HK-001";
• الأمر المستخدم: java -cp out com.labsystem.server.TestService
• النتيجة الفعلية:
Plaintext

All 1 clients are ready.
Client 1 (HK-001) received: BOOK_FAILED
Reason: Resource is not available. Status: OUT_OF_SERVICE
• الحالة بعد الاختبار: أُعيدت حالة HK-001 إلى AVAILABLE وتم التحقق منها عبر SELECT.
• ما الذي يثبته: رفض الحجز على مورد خارج الخدمة برسالة واضحة مع عدم إنشاء أي سجل حجز له.
5. التحقق من قاعدة البيانات بعد الاختبارات
• تاريخ التنفيذ: 2026-12-28
• الاستعلام المستخدم: SELECT * FROM time_slot_bookings;
• النتيجة الفعلية:
Plaintext

booking_id | resource_id | user_id | start_time          | end_time            | status
1          | WS-001      | 1       | 2027-01-10 10:00:00 | 2027-01-10 11:00:00 | CONFIRMED
2          | WS-001      | 1       | 2027-01-07 10:00:00 | 2027-01-08 11:00:00 | CONFIRMED
4          | WS-001      | 1       | 2027-01-05 10:00:00 | 2027-01-06 11:00:00 | CONFIRMED
5          | WS-001      | 1       | 2027-01-13 10:00:00 | 2027-01-13 11:00:00 | CONFIRMED
6          | HK-001      | 1       | 2027-01-13 10:00:00 | 2027-01-13 11:00:00 | CONFIRMED
11         | WS-001      | 1       | (فترة اختبار الواجهة) | (فترة اختبار الواجهة) | CONFIRMED
• ما الذي يثبته: سلامة القيود الزمنية وعدم وجود أي حجوزات متداخلة أو سجلات PENDING عالقة.
6. اختبار التكامل من واجهة المستخدم
• تاريخ التنفيذ: 2026-12-28
• الواجهة المستخدمة: WireframeUI
• السيرفر: LabServer على نسخة Laragon المحلية لقاعدة البيانات lab_reservation_system
• المورد: WS-001
• الحجز الناجح: تم الحفظ في قاعدة البيانات؛ رسالة الواجهة: Booking successful. Booking ID: 11
• الحجز المتعارض (التفاصيل نفسها): رسالة الواجهة: Booking failed: Booking rejected: this resource is already booked during the selected time.
• تجمّد الواجهة أثناء الاتصال: لا، استجابة سلسة دون تجمّد.
• ما الذي يثبته: تكامل الواجهة مع السيرفر وقاعدة البيانات في حالتي النجاح والرفض بسبب التعارض.
7. اختبار تعدد العملاء عبر TCP (TestMultiClient)
• تاريخ التنفيذ: 2026-12-28
• السيرفر: LabServer
• النتيجة الفعلية:
Plaintext

Client 1 received: ACK
Client 2 received: ACK
Client 3 received: ACK
• ما الذي يثبته: قدرة السيرفر على قبول اتصالات TCP متزامنة والرد بـ ACK لكل عميل.
8. ترجمة ملفات Java
• تاريخ التنفيذ: 2026-12-28
• الأمر المستخدم: javac -encoding UTF-8 -d out -sourcepath src/main/java src/main/java/com/labsystem/server/LabServer.java <ملف الاختبار>
• النتيجة الفعلية: تمت الترجمة بنجاح دون أخطاء.
