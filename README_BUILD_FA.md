راهنمای اجرای پروژه ElvinApp

1) پروژه را از ZIP خارج کنید.
2) در Android Studio پوشه اصلی ElvinApp را با Open باز کنید.
3) در Settings > Build, Execution, Deployment > Build Tools > Gradle،
   گزینه Gradle JDK را روی JDK 17 قرار دهید.
4) مطمئن شوید Gradle Offline work خاموش است.
5) گزینه File > Sync Project with Gradle Files را اجرا کنید.
6) پس از Sync موفق، از Build > Build Bundle(s) / APK(s) > Build APK(s) استفاده کنید.

نسخه‌ها:
- Android Gradle Plugin: 8.5.2
- Gradle distribution: 8.7
- Java: 17

توجه:
این اصلاحات ساختار و تنظیمات Gradle پروژه را مرتب می‌کند، اما اگر اتصال سیستم
به مخزن Google Maven یا services.gradle.org مسدود/ناپایدار باشد، دانلود وابستگی‌ها
همچنان ممکن است شکست بخورد. در این حالت باید دسترسی اینترنت/پروکسی/DNS را اصلاح کنید.
