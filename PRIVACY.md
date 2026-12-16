# سياسة الخصوصية — فاميلي هيلث (Family Health)

آخر تحديث: 16 ديسمبر 2026

## بالعربي

«فاميلي هيلث» تطبيق أندرويد لتنظيم السجلات الطبية لأفراد الأسرة على جهازك.

### إيه اللي بيتخزن وفين
- أسماء أفراد الأسرة وبياناتهم (تاريخ الميلاد، فصيلة الدم، الحالات المزمنة، الحساسية… إلخ) اللي بتدخلها بنفسك.
- السجلات الطبية: كشوفات، تحاليل، روشتات، تطعيمات، وأي أقسام تضيفها، ومعاها المرفقات (صور، PDF).
- صورك الشخصية لأفراد الأسرة اللي بتاخدها من داخل التطبيق.
- جهات اتصال الدليل الطبي (أطباء، صيدليات، معامل) اللي بتضيفها.

**كل البيانات دي بتتخزن على جهازك فقط، داخل مساحة التطبيق الخاصة.** التطبيق **مش بيبعت أي بيانات لأي سيرفر**، و**مش عنده صلاحية إنترنت أصلًا** (لا يوجد إذن `INTERNET` في المانيفست). مفيش حسابات، مفيش تسجيل دخول على سيرفر، ومفيش نسخة سحابية عندنا.

### الصور والملفات
- الصور اللي بتتصور من جوه التطبيق بتتحفظ في مساحة التطبيق الخاصة، **ومش بتتحفظ في معرض الصور المشترك** على الجهاز.
- الملفات اللي بتختارها من الجهاز (صور أو PDF) بتتنسخ جوه التطبيق عشان تفضل متاحة.
- لو شاركت مرفق مع تطبيق تاني، ده بيحصل بمبادرة منك وباختيارك، والتطبيق التاني بيبقى مسؤول عن اللي بيحصله.

### القفل والحماية
- تقدر تحمي التطبيق بـPIN (4-6 أرقام) + بصمة.
- الـPIN **مش بيتخزن كنص**؛ بيتخزن كـhash مملّح بـPBKDF2.
- فيه قفل تلقائي لما تسيب التطبيق حسب المدة اللي تختارها.

### النسخ الاحتياطي
- التطبيق بيعمل نسخة احتياطية في **فولدر بتختاره أنت** على جهازك أو على حسابك في Google Drive (عن طريق منتقي الفولدرات في أندرويد).
- لو فعّلت التشفير، النسخة بتتشفّر بكلمة سر **منفصلة** تختارها أنت (PBKDF2 بـ150 ألف دورة + AES-256 + HMAC-SHA256). المفتاح ده مش مستمد من الـPIN.
- إحنا مش بنشوف النسخ دي ولا بنحتفظ بأي منها؛ هي في مكانها اللي اخترته أنت.

### مفيش إعلانات ومفيش تتبع
- مفيش إعلانات، مفيش مشتريات داخلية، مفيش اشتراكات.
- مفيش أدوات تحليلات ولا معرّفات إعلانية ولا أي SDK بيجمع بيانات.

### حقوقك
- تقدر تعدّل أو تمسح أي بيانات من داخل التطبيق.
- مسح التطبيق بيمسح كل بياناته من الجهاز (خُد نسخة احتياطية الأول).
- مفيش بيانات عندنا عشان نمسحها، لأن مفيش بيانات بتوصلنا.

### الأطفال
التطبيق مش موجّه للأطفال، ومش بيجمع بيانات من أي حد.

### التواصل
لأي سؤال عن الخصوصية: hazem.elkashef@gmail.com

---

## English

Family Health is an Android app for keeping your family's medical records **on your device**.

- **Stored data:** family members and their details, medical records (visits, labs, prescriptions, vaccinations, custom categories) with attachments (photos, PDFs), profile photos taken inside the app, and directory contacts you add.
- **Where:** only in the app's private storage on your device. The app has **no INTERNET permission** and sends nothing to any server. There are no accounts and no cloud copy held by the developer.
- **Camera:** photos taken in the app are saved in private app storage, never in the shared gallery. Files you pick are copied into the app.
- **Lock:** optional PIN (4–6 digits, stored only as a salted PBKDF2 hash) plus biometric unlock, with an auto-lock timeout.
- **Backup:** to a folder you choose (local or your own Google Drive via Android's folder picker). Optional encryption with a **separate** password you choose (PBKDF2 150k rounds + AES-256 + HMAC-SHA256); it is never derived from the PIN. The developer never sees these backups.
- **No ads, no analytics, no trackers, no purchases.**
- **Your rights:** edit or delete any data in the app; uninstalling removes everything from the device.
- **Contact:** hazem.elkashef@gmail.com
