// نور المسلم — إعادة البناء الأصلية بلغة كوتلن (2026-10)
// settings.gradle.kts — جذر المشروع الوحيد: :app
pluginManagement {
    repositories {
        // مرآة عليون أولًا (v2.4.1 — درس بناء v2.4.1: Maven Central
        // يرد 429 Too Many Requests على IP مشتركةٍ من الساندبوكس
        // وعدّادات GitHub Actions معًا ففشل حل الاعتماديات) — المرآة
        // تعكس public وgradle-plugin وgoogle وتُجرَّب أولًا ثم الأصل
        maven { url = uri("https://maven.aliyun.com/repository/public") }
        maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    // KSP: ربط معرف الإضافة بالأرتيفاكت مباشرة — نفس ما يفعله ماركر
    // com.google.devtools.ksp.gradle.plugin تماماً، لكن الماركر نفسه
    // لا يتوفر أحياناً على مرايا Maven فيفشل الحل كله. الأرتيفاكت
    // symbol-processing-gradle-plugin موجود على Maven Central دائماً.
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.google.devtools.ksp") {
                useModule("com.google.devtools.ksp:symbol-processing-gradle-plugin:${requested.version}")
            }
        }
    }
}

// منصّة جافا تلقائية (alpha64 — بيئة الساندبوكس جاءت بجافا-ركن فقط
// بلا javac): محوِّل foojay يتيح لغرادل تنزيل JDK 17 المطابق للـ
// toolchain من اعتماديات المشروع نفسها في بيئات التشغيل التي تفتقر
// للمحوِّل، ولا أثر له في CI حيث JDK 21 مثبت أصلاً.
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
}

dependencyResolutionManagement {
    // PREFER_PROJECT: يسمح لمستودعات المشروع (مرايا عليون بالأسفل)
    // بالتقدم على ما قد يأتي من init scripts للبيئات.
    repositoriesMode.set(RepositoriesMode.PREFER_PROJECT)
    repositories {
        // مرآة عليون أولًا — راجع شرح الدرس أعلاه (429 من Maven
        // Central)، ثم الأصلان الرسميان كاملين كخليّةٍ احتياطية
        maven { url = uri("https://maven.aliyun.com/repository/public") }
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        google()
        mavenCentral()
    }
}

rootProject.name = "NoorAlMuslim"
include(":app")
