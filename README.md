# Family Health — فاميلي هيلث

تطبيق أندرويد لتنظيم السجل الطبي للعائلة، على الجهاز، بلا إنترنت وبلا حسابات.

- الحزمة: `com.hazem.familyhealth`
- minSdk 26 · targetSdk/compileSdk 36
- Kotlin + Jetpack Compose + Material 3 · Room (schema v4) · DataStore · WorkManager · Biometric
- مفيش صلاحية إنترنت ولا إعلانات ولا تحليلات

## سياسة الخصوصية

- [PRIVACY.md](PRIVACY.md)
- نسخة الويب: https://hazem-elkashef.github.io/familyhealth/privacy.html

## التشغيل والبناء

1. افتح فولدر المشروع في Android Studio (File → Open) واستنى Gradle Sync.
2. أو من الطرفية:

```
export JAVA_HOME=<jdk17+>
export ANDROID_HOME=<android-sdk>
./gradlew :app:assembleDebug
```

### بناء نسخة release موقّعة

أنشئ ملف `keystore.properties` في جذر المشروع (مستثنى من Git ولا يُرفع أبدًا):

```
storeFile=/absolute/path/to/familyhealth.jks
storePassword=...
keyAlias=familyhealth
keyPassword=...
```

ثم:

```
./gradlew :app:assembleRelease :app:bundleRelease
```

لو `keystore.properties` مش موجود، نسخة الـrelease بتتوقّع بمفتاح debug للتجربة المحلية فقط.

### R8

البناء الافتراضي بيشغّل R8 وshrinkResources. على جهاز ذاكرته محدودة:

```
./gradlew :app:assembleRelease -Pfh.minify=false
```

## الاختبارات

```
./gradlew :app:testDebugUnitTest
```

## بنية المشروع

```
com.hazem.familyhealth
├── FamilyHealthApp.kt        Application + حاوية الاعتماديات
├── MainActivity.kt
├── data/
│   ├── db/                   Room: AppDatabase, Entities, DAOs
│   ├── family/               مستودع أفراد الأسرة
│   ├── records/              مستودع السجلات والمرفقات
│   ├── security/             AppLock (PIN + بصمة)
│   ├── settings/             DataStore للثيم والخط واللغة
│   └── backup/               النسخ الاحتياطي والتشفير
└── ui/                       الشاشات والمكونات والثيم
```

## الرخصة

GPL-3.0 — انظر [LICENSE](LICENSE).

«فاميلي هيلث» أحد تطبيقات [مبادرة صدقة التقنية الخيرية](https://sadaqah-tech.github.io/) — مجاني بالكامل، بلا إعلانات ولا اشتراكات.

**تنبيه:** التطبيق أداة لتنظيم السجلات، وليس جهازًا طبيًا، ولا يقدّم تشخيصًا أو نصيحة طبية.
