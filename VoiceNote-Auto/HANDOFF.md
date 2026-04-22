# VoiceNote-Auto — AI 交接文档

> 生成时间：2026-04-22
> 用途：让另一个 AI 或开发者快速理解项目全貌并接手工作
> 项目路径：`C:\Users\17608\.openclaw-autoclaw\workspace\VoiceNote-Auto\`

---

## 一、项目简介

**VoiceNote-Auto** 是一款 Android 应用，实现从录音文件检测、语音转文字、AI 分类、智能文档生成到云盘备份的全链路自动化。

核心流程：`录音 → 手机 → 自动检测 → STT转写 → AI分类 → 生成文档 → 云盘备份`

目标用户：有频繁录音需求的知识工作者、学生、记者（中文为主）

---

## 二、架构概览

```
┌──────────────────────────────────────────────────┐
│                  Presentation                     │
│          (Compose UI / ViewModel / Navigation)    │
├──────────────────────────────────────────────────┤
│                   Domain                          │
│     (Use Cases / Repository Interfaces / Models)  │  ← 纯 Kotlin，零框架依赖
├──────────────────────────────────────────────────┤
│                    Data                           │
│   (Repository Impl / Room DB / Retrofit / File)   │
├──────────────────────────────────────────────────┤
│                  Framework                        │
│    (STT Engine / Doc Generator / Cloud / Observer)│  ← 可插拔组件，Registry 模式
└──────────────────────────────────────────────────┘
```

### 关键设计模式

| 模式 | 用途 | 代码位置 |
|------|------|---------|
| Clean Architecture | 分层解耦，Domain 无框架依赖 | domain/ 层零 import 框架 |
| Repository Pattern | 统一数据访问抽象 | domain/repository/ 接口 → data/repository/ 实现 |
| State Machine | 任务状态流转 | ProcessingTask.TaskStatus + TaskRepository.transitionStatus() |
| Registry Pattern | STT/文档生成器可插拔注册 | SttEngineRegistry / DocGeneratorRegistry |
| AppResult<T> | 强制错误处理，无遗漏 | domain/model/AppResult.kt |
| Hilt DI | 依赖注入 | di/ 模块 |

---

## 三、技术栈

| 层级 | 技术 | 版本 |
|------|------|------|
| 语言 | Kotlin | 2.0+ |
| UI | Jetpack Compose + Material 3 | BOM 2024.12 |
| 架构 | MVVM + Clean Architecture | — |
| DI | Hilt | 2.53 |
| 数据库 | Room | 2.6 |
| 网络 | Retrofit + OkHttp | 2.11 / 4.12 |
| 异步 | Coroutines + Flow | 1.9 |
| 后台 | Foreground Service | — |
| 本地 STT | whisper.cpp (模拟) | NDK |
| 云端 STT | 讯飞 / 通义听悟 | WebAPI |
| 文档 | Apache POI (Word) | 5.3 |
| 思维导图 | 自定义 XMind 生成器 | ZIP+JSON |
| 日志 | Timber + VLog | 5.0 |
| 配置 | EncryptedSharedPreferences | — |
| 最低 SDK | Android 10 (API 29) | — |

---

## 四、数据流

```
录音文件 → AudioFileObserver (MediaStore监听)
    ↓
DetectAudioUseCase → 去重(hash) → 创建 ProcessingTask(PENDING)
    ↓
TranscribeUseCase → SttRepository → SttEngine (Whisper/Xfyun/Tongyi)
    ↓                               自动降级：本地→云端
ClassifyUseCase → ClassificationRepository → LlmApiClient → GLM-4 API
    ↓                               置信度<0.7 → 通知用户确认
GenerateDocsUseCase → DocumentRepository → DocGenerators (Word/XMind/...)
    ↓
BackupUseCase → CloudRepository → 云盘上传（非阻塞，失败不影响主流程）
    ↓
通知用户处理完成
```

### 任务状态机

```
PENDING → TRANSCRIBING → CLASSIFYING → GENERATING → BACKING_UP → DONE
              ↓              ↓              ↓              ↓
           FAILED ←─────────┘              ┘              ┘
              ↓ (retryCount < 3)
           重试回对应步骤
```

---

## 五、数据库设计 (Room)

4 张核心表：

| 表 | 主键 | 关键字段 | 说明 |
|---|------|---------|------|
| processing_task | id (UUID) | audioHash(唯一索引), status, category, confidence, coreTopic | 任务状态机 |
| transcript | id | taskId(FK), engine, fullText, segmentsJson, speakersJson | 转写结果 |
| generated_doc | id | taskId(FK), docType, filePath | 生成的文档 |
| cloud_backup | id | taskId(FK), provider, remotePath, status | 云端备份 |

---

## 六、当前完成状态

### ✅ 已完成（可直接使用）

| 模块 | 文件 | 状态 |
|------|------|------|
| 构建配置 | build.gradle.kts, libs.versions.toml, proguard | ✅ 完整 |
| Application | VoiceNoteApp.kt | ✅ 完整 |
| 日志系统 | VLog, DebugTree, ReleaseTree | ✅ 完整 |
| 崩溃日志 | CrashLogTree (自动持久化+轮转) | ✅ 完整 |
| 配置中心 | AppConfig (加密存储API Key) | ✅ 完整 |
| 扩展函数 | Flow扩展, 通用扩展 | ✅ 完整 |
| Domain 模型 | AppResult, AudioFile, Transcript, Category, ProcessingTask | ✅ 完整 |
| Domain 仓库接口 | 6个 Repository 接口 | ✅ 完整 |
| Domain 用例 | 6个 UseCase (含编排) | ✅ 完整 |
| 数据库实体+DAO | 4 Entity + 3 DAO + AppDatabase + Converters | ✅ 完整 |
| 仓库实现 | 6个 RepositoryImpl | ✅ 完整 |
| STT 引擎 | WhisperEngine(模拟), XfyunEngine, TongyiEngine | ✅ 完整 |
| STT 注册表 | SttEngineRegistry | ✅ 完整 |
| 文档生成器 | Word, XMind, Anki, Todo, InsightSummary | ✅ 完整 |
| 文档注册表 | DocGeneratorRegistry | ✅ 完整 |
| LLM 客户端 | LlmApiClient + LlmApiService (GLM-4 API) | ✅ 完整 |
| 文件监听 | AudioFileObserver (MediaStore) | ✅ 完整 |
| 前台服务 | AudioProcessService | ✅ 完整 |
| 通知管理 | NotificationHelper (3渠道) | ✅ 完整 |
| DI 模块 | AppModule, DataModule, FrameworkModule | ✅ 完整 |
| 主题 | VoiceNoteTheme (Material 3) | ✅ 完整 |
| BaseViewModel | 通用状态管理 | ✅ 完整 |

### ⚠️ 需要完成/补全

| 任务 | 优先级 | 说明 |
|------|--------|------|
| **ActionItemsGenerator** | P0 | framework/docgen/ActionItemsGenerator.kt 未创建 |
| **完整 UI 界面** | P0 | MainActivity/MainScreen 需重写，History/Settings/Detail 界面未创建 |
| **Navigation 导航** | P0 | NavHost + 底部导航栏未实现 |
| **VSCode 调试配置** | P0 | .vscode/launch.json, tasks.json 未创建 |
| **运行时权限请求** | P0 | READ_MEDIA_AUDIO, POST_NOTIFICATIONS |
| **FrameworkModule 注册** | P1 | SttEngine 和 DocumentGenerator 的 @IntoSet 注入未完成 |
| **ClassificationRepository 接入 LLM** | P1 | 当前用关键词匹配，需接入 LlmApiClient |
| **AudioRepository 文件扫描** | P1 | getAllAudio() 和 getDuration() 是空实现 |
| **文件选择器** | P1 | 手动选择录音文件的 Activity/Intent |
| **Whisper NDK 集成** | P2 | 当前是模拟实现，需编译 whisper.cpp |
| **云盘备份实现** | P2 | CloudRepositoryImpl 是桩代码 |
| **Room Migration** | P2 | 数据库版本升级策略 |
| **Anki .apkg 格式** | P2 | 当前用 CSV 替代，需实现真正的 .apkg |
| **单元测试** | P2 | test/ 目录为空 |

---

## 七、接手工作指引

### 立即需要做的事（让 app 能编译运行）

1. **创建 ActionItemsGenerator.kt** — 参考 InsightSummaryGenerator 的模式
2. **完善 FrameworkModule.kt** — 添加 @IntoSet 注入：
   ```kotlin
   @Provides @IntoSet @Singleton
   fun provideWhisperEngine(impl: WhisperEngine): SttEngine = impl
   // 同理其他引擎和生成器
   ```
3. **重写 MainActivity.kt** — 添加导航、权限请求、完整 UI
4. **创建缺失的 ViewModel** — HistoryViewModel, SettingsViewModel, DetailViewModel
5. **创建缺失的 Screen** — HistoryScreen, SettingsScreen, DetailScreen
6. **创建 .vscode/ 配置** — launch.json, tasks.json, settings.json

### 编译项目

```bash
cd VoiceNote-Auto
./gradlew assembleDebug    # 编译 Debug APK
./gradlew installDebug     # 安装到设备
./gradlew test             # 运行单元测试
```

### 注意事项

- 所有错误通过 `AppResult<T>` 返回，不使用异常控制流程
- 日志统一使用 `VLog.d("模块名") { "消息" }`
- 配置读取通过 `AppConfig`，API Key 存储在加密 SharedPreferences
- STT/文档生成器通过 Registry 注册，新增引擎只需实现接口 + 注册
- 任务状态机：所有状态变更通过 `TaskRepository.transitionStatus()`
- UI 字符串引用 `R.string`，不硬编码

---

## 八、项目文件索引

以下是所有源代码文件的完整内容，按架构层级组织。


---

## FILE: build.gradle.kts

```kts
// Top-level build file
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.ktlint) apply false
}

// Detekt configuration
subprojects {
    plugins.withType<io.gitlab.arturbosch.detekt.DetektPlugin> {
        extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
            config.setFrom(rootProject.file("config/detekt/detekt.yml"))
            buildUponDefaultConfig = true
            autoCorrect = true
        }
    }
}

```

---

## FILE: settings.gradle.kts

```kts
pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolution {
    @Suppress("UnstableApiUsage")
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "VoiceNote-Auto"
include(":app")

```

---

## FILE: gradle.properties

```properties
# Project-wide Gradle settings

# JVM memory
org.gradle.jvmargs=-Xmx4096m -XX:+UseParallelGC -Dfile.encoding=UTF-8

# AndroidX
android.useAndroidX=true

# Kotlin code style
kotlin.code.style=official

# Non-transitive R classes
android.nonTransitiveRClass=true

# Parallel builds
org.gradle.parallel=true

# Build cache
org.gradle.caching=true

# Configuration cache
org.gradle.configuration-cache=true

```

---

## FILE: gradle/libs.versions.toml

```toml
[versions]
# SDK
compileSdk = "34"
minSdk = "29"
targetSdk = "34"

# Kotlin
kotlin = "2.0.21"
ksp = "2.0.21-1.0.28"

# Android
agp = "8.7.3"
coreKtx = "1.15.0"
appCompat = "1.7.0"
activityCompose = "1.9.3"
composeBom = "2024.12.01"
lifecycle = "2.8.7"
navigation = "2.8.5"

# DI
hilt = "2.53.1"
hiltNavigation = "1.2.0"

# Network
retrofit = "2.11.0"
okhttp = "4.12.0"
kotlinxSerialization = "1.7.3"
retrofitSerialization = "1.0.0"

# Database
room = "2.6.1"

# Async
coroutines = "1.9.0"

# Work
workManager = "2.10.0"

# Document
poi = "5.3.0"

# Logging
timber = "5.0.1"

# Testing
junit = "5.11.3"
mockk = "1.13.13"
turbine = "1.2.0"
truth = "1.4.4"
espresso = "3.6.1"

# Code Quality
detekt = "1.23.7"
ktlint = "12.1.2"

[libraries]
# Android Core
core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
appcompat = { group = "androidx.appcompat", name = "appcompat", version.ref = "appCompat" }
material = { group = "com.google.android.material", name = "material", version = "1.12.0" }

# Compose
compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
compose-ui = { group = "androidx.compose.ui", name = "ui" }
compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
compose-material3 = { group = "androidx.compose.material3", name = "material3" }
compose-material-icons = { group = "androidx.compose.material", name = "material-icons-extended" }
activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }

# Lifecycle
lifecycle-runtime = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycle" }
lifecycle-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycle" }
lifecycle-viewmodel = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }
lifecycle-service = { group = "androidx.lifecycle", name = "lifecycle-service", version.ref = "lifecycle" }

# Navigation
navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigation" }

# Hilt
hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-android-compiler", version.ref = "hilt" }
hilt-navigation = { group = "androidx.hilt", name = "hilt-navigation-compose", version.ref = "hiltNavigation" }
hilt-work = { group = "androidx.hilt", name = "hilt-work", version = "1.2.0" }
hilt-work-compiler = { group = "androidx.hilt", name = "hilt-compiler", version = "1.2.0" }

# Network
retrofit = { group = "com.squareup.retrofit2", name = "retrofit", version.ref = "retrofit" }
retrofit-kotlinx = { group = "com.jakewharton.retrofit", name = "retrofit2-kotlinx-serialization-converter", version.ref = "retrofitSerialization" }
okhttp = { group = "com.squareup.okhttp3", name = "okhttp", version.ref = "okhttp" }
okhttp-logging = { group = "com.squareup.okhttp3", name = "logging-interceptor", version.ref = "okhttp" }
kotlinx-serialization = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "kotlinxSerialization" }

# Room
room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }

# Coroutines
coroutines-core = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-core", version.ref = "coroutines" }
coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }

# WorkManager
work-runtime = { group = "androidx.work", name = "work-runtime-ktx", version.ref = "workManager" }

# Document
poi = { group = "org.apache.poi", name = "poi-ooxml", version.ref = "poi" }

# Logging
timber = { group = "com.jakewharton.timber", name = "timber", version.ref = "timber" }

# Testing
junit-api = { group = "org.junit.jupiter", name = "junit-jupiter-api", version.ref = "junit" }
junit-engine = { group = "org.junit.jupiter", name = "junit-jupiter-engine", version.ref = "junit" }
mockk = { group = "io.mockk", name = "mockk", version.ref = "mockk" }
turbine = { group = "app.cash.turbine", name = "turbine", version.ref = "turbine" }
truth = { group = "com.google.common.truth", name = "truth", version.ref = "truth" }
coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version.ref = "coroutines" }
room-testing = { group = "androidx.room", name = "room-testing", version.ref = "room" }
espresso = { group = "androidx.test.espresso", name = "espresso-core", version.ref = "espresso" }
compose-test = { group = "androidx.compose.ui", name = "ui-test-junit4" }
compose-manifest = { group = "androidx.compose.ui", name = "ui-test-manifest" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
detekt = { id = "io.gitlab.arturbosch.detekt", version.ref = "detekt" }
ktlint = { id = "org.jlleitschuh.gradle.ktlint", version.ref = "ktlint" }

```

---

## FILE: app/build.gradle.kts

```kts
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
}

android {
    namespace = "com.voicenote.auto"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.voicenote.auto"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Room schema export
        ksp {
            arg("room.schemaLocation", "$projectDir/schemas")
            arg("room.incremental", "true")
            arg("room.expandProjection", "true")
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            isDebuggable = true
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            buildConfigField("Boolean", "ENABLE_CRASH_LOG", "true")
            buildConfigField("Boolean", "LOG_LEVEL_VERBOSE", "true")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("Boolean", "ENABLE_CRASH_LOG", "true")
            buildConfigField("Boolean", "LOG_LEVEL_VERBOSE", "false")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf(
            "-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi",
            "-opt-in=kotlinx.coroutines.FlowPreview",
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api"
        )
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = libs.versions.kotlin.get()
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/versions/9/OSGI-INF/MANIFEST.MF"
        }
    }

    lint {
        abortOnError = true
        warningsAsErrors = true
        xmlReport = true
        htmlReport = true
        xmlOutput = file("build/reports/lint/lint-results.xml")
        htmlOutput = file("build/reports/lint/lint-results.html")
    }

    ktlint {
        android = true
        outputColorName = "RED"
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    // Android Core
    implementation(libs.core.ktx)
    implementation(libs.appcompat)
    implementation(libs.material)

    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.activity.compose)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.manifest)

    // Lifecycle
    implementation(libs.lifecycle.runtime)
    implementation(libs.lifecycle.compose)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.service)

    // Navigation
    implementation(libs.navigation.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation)
    implementation(libs.hilt.work)
    ksp(libs.hilt.work.compiler)

    // Network
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Coroutines
    implementation(libs.coroutines.core)
    implementation(libs.coroutines.android)

    // WorkManager
    implementation(libs.work.runtime)

    // Document Generation
    implementation(libs.poi)

    // Logging
    implementation(libs.timber)

    // Testing
    testImplementation(libs.junit.api)
    testRuntimeOnly(libs.junit.engine)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.truth)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(libs.espresso)
    androidTestImplementation(libs.compose.test)
    androidTestImplementation(libs.truth)
}

```

---

## FILE: app/proguard-rules.pro

```pro
# VoiceNote-Auto ProGuard Rules

# ===== General =====
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ===== Kotlin =====
-keep class kotlin.** { *; }
-keepclassmembers class **$WhenMappings {
    <fields>;
}
-dontwarn kotlin.concurrent.**
-dontwarn kotlin.coroutines.**

# ===== Coroutines =====
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# ===== Serialization =====
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.voicenote.auto.**$$serializer { *; }
-keepclassmembers class com.voicenote.auto.** {
    *** Companion;
}
-keepclasseswithmembers class com.voicenote.auto.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# ===== Retrofit =====
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# ===== OkHttp =====
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# ===== Room =====
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# ===== Hilt =====
-dontwarn dagger.hilt.**
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }

# ===== Apache POI =====
-keep class org.apache.poi.** { *; }
-dontwarn org.apache.poi.**
-keep class org.apache.xmlbeans.** { *; }
-dontwarn org.apache.xmlbeans.**
-keep class org.openxmlformats.** { *; }
-dontwarn org.openxmlformats.**
-keep class schemaorg_apache_xmlbeans.** { *; }
-dontwarn schemaorg_apache_xmlbeans.**

# ===== Timber =====
-dontwarn timber.log.Timber

```

---

## FILE: app/src/main/androidmanifest.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <!-- Permissions -->
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"
        android:maxSdkVersion="32" />
    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE"
        android:maxSdkVersion="29" />
    <uses-permission android:name="android.permission.READ_MEDIA_AUDIO" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />

    <application
        android:name=".VoiceNoteApp"
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.VoiceNoteAuto"
        tools:targetApi="34">

        <activity
            android:name=".presentation.main.MainActivity"
            android:exported="true"
            android:theme="@style/Theme.VoiceNoteAuto">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <service
            android:name=".service.AudioProcessService"
            android:foregroundServiceType="dataSync"
            android:exported="false" />

    </application>
</manifest>

```

---

## FILE: app/src/main/java/com/voicenote/auto/voicenoteapp.kt

```kt
package com.voicenote.auto

import android.app.Application
import com.voicenote.auto.core.crash.CrashLogTree
import com.voicenote.auto.core.logging.ReleaseLogTree
import com.voicenote.auto.core.logging.VoicenoteDebugTree
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

/**
 * Application entry point.
 *
 * Responsibilities:
 * - Initialize logging (Timber)
 * - Initialize crash reporting
 * - Hilt DI entry point
 */
@HiltAndroidApp
class VoiceNoteApp : Application() {

    override fun onCreate() {
        super.onCreate()
        initLogging()
        initCrashReporting()
        Timber.i("VoiceNote-Auto v${BuildConfig.VERSION_NAME} started")
    }

    private fun initLogging() {
        if (BuildConfig.DEBUG) {
            Timber.plant(VoicenoteDebugTree())
        } else {
            Timber.plant(ReleaseLogTree())
        }
    }

    private fun initCrashReporting() {
        if (BuildConfig.ENABLE_CRASH_LOG) {
            Timber.plant(CrashLogTree(this))
        }
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/core/logging/vlog.kt

```kt
package com.voicenote.auto.core.logging

import timber.log.Timber

/**
 * Structured logging helper.
 * Provides consistent log format across the app.
 *
 * Usage:
 *   VLog.d("AudioDetect") { "New file detected: $path" }
 *   VLog.e("STT") { "Transcription failed" } exception=e
 */
object VLog {

    /** Debug log — tagged by module */
    inline fun d(module: String, lazyMessage: () -> String) {
        Timber.tag(TAG_PREFIX + module).d(lazyMessage())
    }

    /** Info log */
    inline fun i(module: String, lazyMessage: () -> String) {
        Timber.tag(TAG_PREFIX + module).i(lazyMessage())
    }

    /** Warning log */
    inline fun w(module: String, lazyMessage: () -> String) {
        Timber.tag(TAG_PREFIX + module).w(lazyMessage())
    }

    /** Warning log with throwable */
    inline fun w(module: String, throwable: Throwable, lazyMessage: () -> String) {
        Timber.tag(TAG_PREFIX + module).w(throwable, lazyMessage())
    }

    /** Error log */
    inline fun e(module: String, lazyMessage: () -> String) {
        Timber.tag(TAG_PREFIX + module).e(lazyMessage())
    }

    /** Error log with throwable */
    inline fun e(module: String, throwable: Throwable, lazyMessage: () -> String) {
        Timber.tag(TAG_PREFIX + module).e(throwable, lazyMessage())
    }

    /** Log method entry (debug only) */
    inline fun enter(module: String, methodName: String) {
        Timber.tag(TAG_PREFIX + module).d("→ $methodName()")
    }

    /** Log method exit (debug only) */
    inline fun exit(module: String, methodName: String) {
        Timber.tag(TAG_PREFIX + module).d("← $methodName()")
    }

    /** Log performance timing */
    inline fun timing(module: String, operation: String, durationMs: Long) {
        Timber.tag(TAG_PREFIX + module + ":Perf").i("$operation took ${durationMs}ms")
    }

    private const val TAG_PREFIX = "VN-"
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/core/logging/voicenotedebugtree.kt

```kt
package com.voicenote.auto.core.logging

import timber.log.Timber

/**
 * Debug tree with rich formatting.
 * Tag format: [CLASS_NAME] — easier to filter in Logcat.
 */
class VoicenoteDebugTree : Timber.DebugTree() {

    override fun createStackElementTag(element: StackTraceElement): String {
        val tag = super.createStackElementTag(element) ?: return DEFAULT_TAG
        return "[$tag]"
    }

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        val threadName = Thread.currentThread().name
        val formattedMessage = "[$threadName] $message"
        super.log(priority, tag, formattedMessage, t)
    }

    companion object {
        private const val DEFAULT_TAG = "VoiceNote"
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/core/logging/releaselogtree.kt

```kt
package com.voicenote.auto.core.logging

import android.util.Log
import timber.log.Timber

/**
 * Release tree: only logs WARN/ERROR, strips debug info.
 * Also persists error logs to local file for user-initiated bug reports.
 */
class ReleaseLogTree : Timber.Tree() {

    override fun isLoggable(tag: String?, priority: Int): Boolean {
        return priority >= Log.WARN
    }

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        // In release, only severe logs go through
        // CrashLogTree handles persistence separately
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/core/crash/crashlogtree.kt

```kt
package com.voicenote.auto.core.crash

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Crash log persistence tree.
 *
 * Writes ERROR level logs (with stack traces) to local files.
 * Logs are stored in app-private storage, auto-rotated (keep last 10).
 * Users can submit these logs for bug reports.
 *
 * File location: /data/data/com.voicenote.auto/files/crash_logs/
 */
class CrashLogTree(private val context: Context) : Timber.Tree() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)

    override fun isLoggable(tag: String?, priority: Int): Boolean {
        return priority >= android.util.Log.ERROR
    }

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        scope.launch {
            writeCrashLog(priority, tag, message, t)
        }
    }

    private fun writeCrashLog(priority: Int, tag: String?, message: String, t: Throwable?) {
        val crashDir = File(context.filesDir, CRASH_DIR).also { it.mkdirs() }
        val timestamp = dateFormat.format(Date())
        val logFile = File(crashDir, "crash_${timestamp}.log")

        FileWriter(logFile, true).use { writer ->
            PrintWriter(writer).use { pw ->
                pw.println("========== CRASH LOG ==========")
                pw.println("Time: ${Date()}")
                pw.println("Priority: ${logLevelString(priority)}")
                pw.println("Tag: $tag")
                pw.println("Message: $message")
                if (t != null) {
                    pw.println("Exception:")
                    t.printStackTrace(pw)
                }
                pw.println("================================")
                pw.println()
            }
        }

        // Rotate: keep last MAX_LOG_FILES
        rotateLogs(crashDir)
    }

    private fun rotateLogs(crashDir: File) {
        val logs = crashDir.listFiles()
            ?.filter { it.name.startsWith("crash_") && it.name.endsWith(".log") }
            ?.sortedByDescending { it.name }
            ?: return

        if (logs.size > MAX_LOG_FILES) {
            logs.drop(MAX_LOG_FILES).forEach { oldFile ->
                if (!oldFile.delete()) {
                    Timber.w("Failed to delete old crash log: ${oldFile.name}")
                }
            }
        }
    }

    private fun logLevelString(priority: Int): String = when (priority) {
        android.util.Log.ERROR -> "ERROR"
        android.util.Log.ASSERT -> "ASSERT"
        else -> "UNKNOWN($priority)"
    }

    companion object {
        private const val CRASH_DIR = "crash_logs"
        private const val MAX_LOG_FILES = 10

        /** Get all crash log files for bug report submission */
        fun getCrashLogs(context: Context): List<File> {
            val crashDir = File(context.filesDir, CRASH_DIR)
            if (!crashDir.exists()) return emptyList()
            return crashDir.listFiles()
                ?.filter { it.name.startsWith("crash_") && it.name.endsWith(".log") }
                ?.sortedByDescending { it.name }
                ?: emptyList()
        }

        /** Clear all crash logs */
        fun clearCrashLogs(context: Context) {
            val crashDir = File(context.filesDir, CRASH_DIR)
            crashDir.listFiles()?.forEach { it.delete() }
        }
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/core/config/appconfig.kt

```kt
package com.voicenote.auto.core.config

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.Category
import com.voicenote.auto.domain.model.SttEngineType
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Centralized app configuration manager.
 *
 * Two storage layers:
 * - [appPrefs]: General settings (unencrypted)
 * - [securePrefs]: Sensitive data like API keys (encrypted)
 *
 * All reads/writes go through this class — no direct SharedPreferences access elsewhere.
 */
@Singleton
class AppConfig @Inject constructor(
    @ApplicationContext context: Context
) {
    private val appPrefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val securePrefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            SECURE_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    // ===== STT Engine =====

    var sttEngine: SttEngineType
        get() = SttEngineType.fromString(
            appPrefs.getString(KEY_STT_ENGINE, SttEngineType.AUTO.value) ?: SttEngineType.AUTO.value
        )
        set(value) = appPrefs.edit().putString(KEY_STT_ENGINE, value.value).apply()

    var xfyunAppId: String
        get() = securePrefs.getString(KEY_XFYUN_APP_ID, "") ?: ""
        set(value) = securePrefs.edit().putString(KEY_XFYUN_APP_ID, value).apply()

    var xfyunApiKey: String
        get() = securePrefs.getString(KEY_XFYUN_API_KEY, "") ?: ""
        set(value) = securePrefs.edit().putString(KEY_XFYUN_API_KEY, value).apply()

    var tongyiToken: String
        get() = securePrefs.getString(KEY_TONGYI_TOKEN, "") ?: ""
        set(value) = securePrefs.edit().putString(KEY_TONGYI_TOKEN, value).apply()

    var llmApiKey: String
        get() = securePrefs.getString(KEY_LLM_API_KEY, "") ?: ""
        set(value) = securePrefs.edit().putString(KEY_LLM_API_KEY, value).apply()

    var llmBaseUrl: String
        get() = appPrefs.getString(KEY_LLM_BASE_URL, "https://open.bigmodel.cn/api/paas/v4/") ?: ""
        set(value) = appPrefs.edit().putString(KEY_LLM_BASE_URL, value).apply()

    var llmModel: String
        get() = appPrefs.getString(KEY_LLM_MODEL, "glm-4-flash") ?: ""
        set(value) = appPrefs.edit().putString(KEY_LLM_MODEL, value).apply()

    // ===== Storage =====

    var storageRootPath: String
        get() = appPrefs.getString(KEY_STORAGE_ROOT, "/storage/emulated/0/VoiceNote") ?: "/storage/emulated/0/VoiceNote"
        set(value) = appPrefs.edit().putString(KEY_STORAGE_ROOT, value).apply()

    var audioWatchDirs: Set<String>
        get() = appPrefs.getStringSet(KEY_WATCH_DIRS, DEFAULT_WATCH_DIRS) ?: DEFAULT_WATCH_DIRS
        set(value) = appPrefs.edit().putStringSet(KEY_WATCH_DIRS, value).apply()

    // ===== Cloud Backup =====

    var cloudBackupEnabled: Boolean
        get() = appPrefs.getBoolean(KEY_CLOUD_ENABLED, false)
        set(value) = appPrefs.edit().putBoolean(KEY_CLOUD_ENABLED, value).apply()

    var cloudProvider: String
        get() = appPrefs.getString(KEY_CLOUD_PROVIDER, "") ?: ""
        set(value) = appPrefs.edit().putString(KEY_CLOUD_PROVIDER, value).apply()

    var wifiOnlyUpload: Boolean
        get() = appPrefs.getBoolean(KEY_WIFI_ONLY, true)
        set(value) = appPrefs.edit().putBoolean(KEY_WIFI_ONLY, value).apply()

    // ===== Classification =====

    var classificationConfidenceThreshold: Float
        get() = appPrefs.getFloat(KEY_CLASSIFY_THRESHOLD, 0.7f)
        set(value) = appPrefs.edit().putFloat(KEY_CLASSIFY_THRESHOLD, value.coerceIn(0f, 1f)).apply()

    // ===== Notification =====

    var notifyOnComplete: Boolean
        get() = appPrefs.getBoolean(KEY_NOTIFY_COMPLETE, true)
        set(value) = appPrefs.edit().putBoolean(KEY_NOTIFY_COMPLETE, value).apply()

    var notifyOnError: Boolean
        get() = appPrefs.getBoolean(KEY_NOTIFY_ERROR, true)
        set(value) = appPrefs.edit().putBoolean(KEY_NOTIFY_ERROR, value).apply()

    // ===== Version Tracking (for migrations) =====

    var lastVersionCode: Int
        get() = appPrefs.getInt(KEY_LAST_VERSION_CODE, 0)
        set(value) = appPrefs.edit().putInt(KEY_LAST_VERSION_CODE, value).apply()

    /** Run version-specific migrations. Call in Application.onCreate() */
    fun runMigrations(currentVersionCode: Int) {
        val last = lastVersionCode
        if (last < currentVersionCode) {
            VLog.i("Config") { "Migrating config: v$last → v$currentVersionCode" }
            // Add migration logic here for future versions
            // Example: if (last < 2) { migrateV1toV2() }
            lastVersionCode = currentVersionCode
        }
    }

    companion object {
        private const val PREFS_NAME = "voicenote_prefs"
        private const val SECURE_PREFS_NAME = "voicenote_secure_prefs"

        // STT
        private const val KEY_STT_ENGINE = "stt_engine"
        private const val KEY_XFYUN_APP_ID = "xfyun_app_id"
        private const val KEY_XFYUN_API_KEY = "xfyun_api_key"
        private const val KEY_TONGYI_TOKEN = "tongyi_token"
        private const val KEY_LLM_API_KEY = "llm_api_key"
        private const val KEY_LLM_BASE_URL = "llm_base_url"
        private const val KEY_LLM_MODEL = "llm_model"

        // Storage
        private const val KEY_STORAGE_ROOT = "storage_root"
        private const val KEY_WATCH_DIRS = "watch_dirs"
        private val DEFAULT_WATCH_DIRS = setOf(
            "/storage/emulated/0/Music",
            "/storage/emulated/0/Recordings",
            "/storage/emulated/0/Bluetooth"
        )

        // Cloud
        private const val KEY_CLOUD_ENABLED = "cloud_enabled"
        private const val KEY_CLOUD_PROVIDER = "cloud_provider"
        private const val KEY_WIFI_ONLY = "wifi_only"

        // Classification
        private const val KEY_CLASSIFY_THRESHOLD = "classify_threshold"

        // Notification
        private const val KEY_NOTIFY_COMPLETE = "notify_complete"
        private const val KEY_NOTIFY_ERROR = "notify_error"

        // Version
        private const val KEY_LAST_VERSION_CODE = "last_version_code"
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/core/extension/flowextensions.kt

```kt
package com.voicenote.auto.core.extension

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import com.voicenote.auto.domain.model.AppResult

/**
 * Flow extensions for consistent error handling and state management.
 */

/**
 * Convert a Flow<T> into Flow<AppResult<T>> with loading/error states.
 */
fun <T> Flow<T>.asAppResult(): Flow<AppResult<T>> = this
    .map<T, AppResult<T>> { AppResult.Success(it) }
    .onStart { emit(AppResult.Loading) }
    .catch { e -> emit(AppResult.Error(e.toAppError())) }

/**
 * Retry a suspend block with exponential backoff.
 *
 * @param maxRetries maximum number of retries
 * @param initialDelayMs initial delay before first retry
 * @param maxDelayMs maximum delay cap
 * @param predicate only retry if this returns true for the exception
 */
suspend fun <T> retryWithBackoff(
    maxRetries: Int = 3,
    initialDelayMs: Long = 1000L,
    maxDelayMs: Long = 30_000L,
    predicate: (Throwable) -> Boolean = { true },
    block: suspend () -> T
): T {
    var currentDelay = initialDelayMs
    var lastException: Throwable? = null
    repeat(maxRetries) { attempt ->
        try {
            return block()
        } catch (e: Throwable) {
            lastException = e
            if (!predicate(e)) throw e
            if (attempt < maxRetries - 1) {
                kotlinx.coroutines.delay(currentDelay)
                currentDelay = (currentDelay * 2).coerceAtMost(maxDelayMs)
            }
        }
    }
    throw lastException ?: IllegalStateException("Retry failed with no exception")
}

/**
 * Convert Throwable to typed AppError.
 */
fun Throwable.toAppError(): com.voicenote.auto.domain.model.AppError {
    return when (this) {
        is java.io.IOException -> com.voicenote.auto.domain.model.AppError.NetworkError(message ?: "Network error")
        is java.util.concurrent.TimeoutException -> com.voicenote.auto.domain.model.AppError.TimeoutError(message ?: "Request timed out")
        is com.voicenote.auto.domain.model.AppError -> this
        else -> com.voicenote.auto.domain.model.AppError.UnknownError(message ?: "Unknown error", this)
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/core/extension/generalextensions.kt

```kt
package com.voicenote.auto.core.extension

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * General-purpose extension functions.
 */

// ===== String =====

/** Compute MD5 hash of a string */
fun String.md5(): String {
    val digest = MessageDigest.getInstance("MD5")
    val bytes = digest.digest(this.toByteArray())
    return bytes.joinToString("") { "%02x".format(it) }
}

/** Sanitize string for file/folder name (remove illegal characters) */
fun String.sanitizeFileName(): String {
    return replace(Regex("[/\\\\:*?\"<>|]"), "_")
        .trim()
        .takeIf { it.isNotEmpty() } ?: "unnamed"
}

/** Truncate string to max length with ellipsis */
fun String.truncate(maxLength: Int, ellipsis: String = "..."): String {
    return if (length <= maxLength) this
    else take(maxLength - ellipsis.length) + ellipsis
}

// ===== File =====

/** Format file size as human-readable string */
fun Long.formatFileSize(): String = when {
    this < 1024 -> "$this B"
    this < 1024 * 1024 -> "%.1f KB".format(this / 1024.0)
    this < 1024 * 1024 * 1024 -> "%.1f MB".format(this / (1024.0 * 1024.0))
    else -> "%.1f GB".format(this / (1024.0 * 1024.0 * 1024.0))
}

// ===== Date =====

/** Format date as ISO date string (YYYY-MM-DD) */
fun Date.toIsoDateString(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(this)
}

/** Format date as datetime string (YYYY-MM-DD_HH-mm-ss) */
fun Date.toIsoDateTimeString(): String {
    return SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(this)
}

/** Current timestamp in ISO date format */
fun currentIsoDate(): String = Date().toIsoDateString()

// ===== Duration =====

/** Format duration in seconds to MM:SS or HH:MM:SS */
fun Long.formatDuration(): String {
    val hours = this / 3600
    val minutes = (this % 3600) / 60
    val seconds = this % 60
    return if (hours > 0) {
        "%02d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/model/appresult.kt

```kt
package com.voicenote.auto.domain.model

/**
 * Unified result wrapper for all operations.
 * Enforces explicit error handling — no silent failures.
 */
sealed class AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>()
    data class Error(val error: AppError) : AppResult<Nothing>()
    data object Loading : AppResult<Nothing>()

    /** Map success value, propagate errors */
    fun <R> map(transform: (T) -> R): AppResult<R> = when (this) {
        is Success -> Success(transform(data))
        is Error -> this
        is Loading -> Loading
    }

    /** Get value or null */
    fun getOrNull(): T? = when (this) {
        is Success -> data
        else -> null
    }

    /** Get value or default */
    fun getOrDefault(default: T): T = when (this) {
        is Success -> data
        else -> default
    }

    /** Check if success */
    val isSuccess: Boolean get() = this is Success

    /** Check if error */
    val isError: Boolean get() = this is Error

    /** Check if loading */
    val isLoading: Boolean get() = this is Loading
}

/**
 * Typed error hierarchy.
 * Each error carries context for debugging and user messaging.
 */
sealed class AppError : Exception() {
    /** STT engine errors */
    sealed class SttError : AppError() {
        data class EngineUnavailable(val engine: String, override val message: String) : SttError()
        data class TranscriptionFailed(val engine: String, override val message: String) : SttError()
        data class LowAccuracy(val engine: String, val accuracy: Float) : SttError()
        data class FileNotSupported(val format: String) : SttError()
    }

    /** Classification errors */
    sealed class ClassifyError : AppError() {
        data class LlmFailed(override val message: String) : ClassifyError()
        data class LowConfidence(val confidence: Float) : ClassifyError()
    }

    /** Document generation errors */
    sealed class DocGenError : AppError() {
        data class TemplateNotFound(val category: String) : DocGenError()
        data class GenerationFailed(val format: String, override val message: String) : DocGenError()
        data class StorageFull(val requiredBytes: Long) : DocGenError()
    }

    /** Cloud backup errors */
    sealed class CloudError : AppError() {
        data class AuthFailed(val provider: String) : CloudError()
        data class UploadFailed(val provider: String, override val message: String) : CloudError()
        data class NetworkUnavailable(val provider: String) : CloudError()
        data class QuotaExceeded(val provider: String) : CloudError()
    }

    /** File system errors */
    sealed class FileError : AppError() {
        data class NotFound(val path: String) : FileError()
        data class PermissionDenied(val path: String) : FileError()
        data class ReadFailed(val path: String, override val message: String) : FileError()
        data class WriteFailed(val path: String, override val message: String) : FileError()
    }

    /** Network errors */
    data class NetworkError(override val message: String) : AppError()
    data class TimeoutError(override val message: String) : AppError()

    /** Unknown / unexpected errors */
    data class UnknownError(override val message: String, val cause: Throwable? = null) : AppError()

    /** User-visible error message (safe to show in UI) */
    fun userMessage(): String = when (this) {
        is SttError.EngineUnavailable -> "语音转写引擎 ${engine} 不可用"
        is SttError.TranscriptionFailed -> "语音转写失败，请重试"
        is SttError.LowAccuracy -> "转写准确率较低 (${(accuracy * 100).toInt()}%)，建议切换引擎"
        is SttError.FileNotSupported -> "不支持 ${format} 格式的录音文件"
        is ClassifyError.LlmFailed -> "AI 分类失败，已归入「其他」"
        is ClassifyError.LowConfidence -> "AI 不确定分类，请手动确认"
        is DocGenError.TemplateNotFound -> "未找到模板，使用默认格式"
        is DocGenError.GenerationFailed -> "文档生成失败：$message"
        is DocGenError.StorageFull -> "存储空间不足"
        is CloudError.AuthFailed -> "云盘认证失败，请重新登录"
        is CloudError.UploadFailed -> "云盘上传失败"
        is CloudError.NetworkUnavailable -> "网络不可用，稍后自动重试"
        is CloudError.QuotaExceeded -> "云盘空间已满"
        is FileError.NotFound -> "文件不存在"
        is FileError.PermissionDenied -> "没有文件访问权限"
        is FileError.ReadFailed -> "文件读取失败"
        is FileError.WriteFailed -> "文件写入失败"
        is NetworkError -> "网络错误，请检查连接"
        is TimeoutError -> "请求超时，请重试"
        is UnknownError -> "发生未知错误"
    }

    /** Whether this error is retryable */
    val isRetryable: Boolean get() = when (this) {
        is SttError.TranscriptionFailed -> true
        is SttError.LowAccuracy -> true
        is ClassifyError.LlmFailed -> true
        is CloudError.UploadFailed -> true
        is CloudError.NetworkUnavailable -> true
        is NetworkError -> true
        is TimeoutError -> true
        else -> false
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/model/audiofile.kt

```kt
package com.voicenote.auto.domain.model

/**
 * Recording file representation.
 */
data class AudioFile(
    val path: String,
    val name: String,
    val size: Long,
    val durationMs: Long,
    val format: AudioFormat,
    val addedAt: Long = System.currentTimeMillis(),
    val hash: String = ""
) {
    val sizeFormatted: String get() = size.formatFileSize()
    val durationFormatted: String get() = (durationMs / 1000).formatDuration()
}

enum class AudioFormat(val extension: String, val mimeType: String) {
    MP3("mp3", "audio/mpeg"),
    WAV("wav", "audio/wav"),
    M4A("m4a", "audio/mp4"),
    AAC("aac", "audio/aac"),
    OGG("ogg", "audio/ogg"),
    FLAC("flac", "audio/flac"),
    AMR("amr", "audio/amr"),
    UNKNOWN("", "application/octet-stream");

    companion object {
        fun fromExtension(ext: String): AudioFormat =
            entries.find { it.extension.equals(ext, ignoreCase = true) } ?: UNKNOWN

        val supportedExtensions: Set<String> = entries
            .filter { it != UNKNOWN }
            .map { it.extension }
            .toSet()
    }
}

private fun Long.formatFileSize(): String = when {
    this < 1024 -> "$this B"
    this < 1024 * 1024 -> "%.1f KB".format(this / 1024.0)
    this < 1024 * 1024 * 1024 -> "%.1f MB".format(this / (1024.0 * 1024.0))
    else -> "%.1f GB".format(this / (1024.0 * 1024.0 * 1024.0))
}

private fun Long.formatDuration(): String {
    val hours = this / 3600
    val minutes = (this % 3600) / 60
    val seconds = this % 60
    return if (hours > 0) "%02d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/model/transcript.kt

```kt
package com.voicenote.auto.domain.model

/**
 * Transcription result from STT engine.
 */
data class Transcript(
    val id: String,
    val taskId: String,
    val engine: String,
    val fullText: String,
    val segments: List<Segment>,
    val speakers: List<Speaker>?,
    val estimatedAccuracy: Float,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Timestamped text segment.
 */
data class Segment(
    val index: Int,
    val text: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val speakerId: String? = null
)

/**
 * Identified speaker.
 */
data class Speaker(
    val id: String,
    val label: String,
    val totalDurationMs: Long = 0
)

/**
 * STT configuration.
 */
data class SttConfig(
    val language: String = "zh-CN",
    val enablePunctuation: Boolean = true,
    val enableDiarization: Boolean = true,
    val enableTimestamps: Boolean = true
)

/**
 * STT engine type enum.
 */
enum class SttEngineType(val value: String, val displayName: String) {
    AUTO("auto", "自动选择"),
    LOCAL("local", "本地 Whisper"),
    XFYUN("xfyun", "讯飞语音"),
    TONGYI("tongyi", "通义听悟");

    companion object {
        fun fromString(value: String): SttEngineType =
            entries.find { it.value == value } ?: AUTO
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/model/category.kt

```kt
package com.voicenote.auto.domain.model

/**
 * Content category classification.
 */
enum class Category(
    val folderName: String,
    val displayName: String,
    val icon: String,
    val keywords: List<String>
) {
    MEETING(
        folderName = "会议纪要",
        displayName = "会议纪要",
        icon = "📋",
        keywords = listOf("会议", "讨论", "决议", "待办", "汇报", "同步", "评审", "周会", "复盘", "对齐")
    ),
    STUDY(
        folderName = "学习笔记",
        displayName = "学习笔记",
        icon = "📚",
        keywords = listOf("课程", "笔记", "公式", "定理", "讲解", "知识点", "复习", "考试", "章节", "练习")
    ),
    INTERVIEW(
        folderName = "采访访谈",
        displayName = "采访/访谈",
        icon = "🎤",
        keywords = listOf("采访", "受访者", "请问", "您觉得", "感受", "经历", "当时", "背景", "故事")
    ),
    INSPIRATION(
        folderName = "个人灵感",
        displayName = "个人灵感",
        icon = "💡",
        keywords = listOf("想法", "觉得", "突然", "灵感", "也许", "可以试试", "如果", "不如", "说不定")
    ),
    OTHER(
        folderName = "其他",
        displayName = "其他",
        icon = "📁",
        keywords = emptyList()
    );

    companion object {
        fun fromFolderName(name: String): Category =
            entries.find { it.folderName == name } ?: OTHER

        fun fromName(name: String): Category =
            entries.find { it.name.equals(name, ignoreCase = true) } ?: OTHER
    }
}

/**
 * Classification result with confidence and extracted topic.
 */
data class ClassifyResult(
    val category: Category,
    val confidence: Float,
    val coreTopic: String,
    val suggestedDocFormats: List<DocFormat>,
    val needsConfirmation: Boolean = confidence < 0.7f
)

/**
 * Document output format types.
 */
enum class DocFormat(val extension: String, val displayName: String) {
    WORD("docx", "Word 文档"),
    XMIND("xmind", "思维导图"),
    TODO("docx", "待办清单"),
    ANKI("apkg", "Anki 卡片"),
    INSIGHT_SUMMARY("md", "洞察摘要"),
    ACTION_ITEMS("md", "行动项");
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/model/processingtask.kt

```kt
package com.voicenote.auto.domain.model

/**
 * Processing task state machine.
 *
 * State transitions:
 * PENDING → TRANSCRIBING → CLASSIFYING → GENERATING → BACKING_UP → DONE
 *                    ↓            ↓            ↓            ↓
 *                FAILED       FAILED       FAILED       FAILED
 *                    ↓            ↓            ↓            ↓
 *              (retry → TRANSCRIBING / CLASSIFYING / GENERATING / BACKING_UP)
 */
enum class TaskStatus {
    PENDING,
    TRANSCRIBING,
    CLASSIFYING,
    GENERATING,
    BACKING_UP,
    DONE,
    FAILED;

    fun isTerminal(): Boolean = this == DONE
    fun isFailed(): Boolean = this == FAILED
    fun isActive(): Boolean = !isTerminal() && !isFailed()

    /** Next state in happy path */
    fun next(): TaskStatus? = when (this) {
        PENDING -> TRANSCRIBING
        TRANSCRIBING -> CLASSIFYING
        CLASSIFYING -> GENERATING
        GENERATING -> BACKING_UP
        BACKING_UP -> DONE
        DONE, FAILED -> null
    }
}

/**
 * Core processing task entity.
 */
data class ProcessingTask(
    val id: String,
    val audioPath: String,
    val audioHash: String,
    val status: TaskStatus = TaskStatus.PENDING,
    val category: Category? = null,
    val confidence: Float = 0f,
    val coreTopic: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val errorMsg: String? = null,
    val retryCount: Int = 0,
    val maxRetries: Int = 3
) {
    val canRetry: Boolean get() = status.isFailed() && retryCount < maxRetries
    val needsConfirmation: Boolean get() = category != null && confidence < 0.7f

    /** Create a copy with status updated and timestamp refreshed */
    fun withStatus(newStatus: TaskStatus, error: String? = null): ProcessingTask =
        copy(
            status = newStatus,
            updatedAt = System.currentTimeMillis(),
            errorMsg = error
        )

    /** Create a retry copy */
    fun forRetry(): ProcessingTask? {
        if (!canRetry) return null
        val retryStatus = when {
            errorMsg?.contains("transcri") == true -> TaskStatus.TRANSCRIBING
            errorMsg?.contains("classif") == true -> TaskStatus.CLASSIFYING
            errorMsg?.contains("generat") == true -> TaskStatus.GENERATING
            errorMsg?.contains("backup") == true -> TaskStatus.BACKING_UP
            else -> TaskStatus.TRANSCRIBING
        }
        return copy(
            status = retryStatus,
            retryCount = retryCount + 1,
            updatedAt = System.currentTimeMillis(),
            errorMsg = null
        )
    }
}

/**
 * Generated document entity.
 */
data class GeneratedDoc(
    val id: String,
    val taskId: String,
    val docType: DocFormat,
    val filePath: String,
    val fileSize: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/repository/audiorepository.kt

```kt
package com.voicenote.auto.domain.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AudioFile
import kotlinx.coroutines.flow.Flow

/**
 * Repository for audio file detection and management.
 *
 * Responsibilities:
 * - Monitor file system for new recordings
 * - Read audio file metadata
 * - Compute file hashes for deduplication
 * - Manage audio file lifecycle
 */
interface AudioRepository {

    /** Observe new audio files in watched directories */
    fun observeNewAudio(): Flow<AudioFile>

    /** Get all detected audio files */
    suspend fun getAllAudio(): AppResult<List<AudioFile>>

    /** Get a single audio file by path */
    suspend fun getAudioByPath(path: String): AppResult<AudioFile>

    /** Compute MD5 hash of an audio file for deduplication */
    suspend fun computeHash(path: String): AppResult<String>

    /** Check if an audio file (by hash) has already been processed */
    suspend fun isAlreadyProcessed(hash: String): Boolean

    /** Delete audio file record */
    suspend fun deleteAudio(path: String): AppResult<Unit>

    /** Get audio file duration in milliseconds */
    suspend fun getDuration(path: String): AppResult<Long>

    /** Add a watch directory */
    suspend fun addWatchDirectory(path: String)

    /** Remove a watch directory */
    suspend fun removeWatchDirectory(path: String)

    /** Get current watch directories */
    fun getWatchDirectories(): Flow<Set<String>>
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/repository/sttrepository.kt

```kt
package com.voicenote.auto.domain.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.SttConfig
import com.voicenote.auto.domain.model.SttEngineType
import com.voicenote.auto.domain.model.Transcript

/**
 * Repository for speech-to-text transcription.
 *
 * Abstracts over different STT engines (Whisper, Xfyun, Tongyi).
 * The caller does not know which engine is used.
 */
interface SttRepository {

    /** Transcribe an audio file using the configured engine */
    suspend fun transcribe(audioPath: String, config: SttConfig = SttConfig()): AppResult<Transcript>

    /** Transcribe with a specific engine */
    suspend fun transcribeWithEngine(
        audioPath: String,
        engine: SttEngineType,
        config: SttConfig = SttConfig()
    ): AppResult<Transcript>

    /** Check if an engine is available (local = model loaded, cloud = network + credentials) */
    suspend fun isEngineAvailable(engine: SttEngineType): Boolean

    /** Get the default engine based on current config and availability */
    suspend fun getDefaultEngine(): SttEngineType

    /** Get list of available engines with their status */
    suspend fun getAvailableEngines(): List<EngineStatus>
}

data class EngineStatus(
    val engine: SttEngineType,
    val isAvailable: Boolean,
    val reason: String? = null
)

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/repository/classificationrepository.kt

```kt
package com.voicenote.auto.domain.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.Category
import com.voicenote.auto.domain.model.ClassifyResult

/**
 * Repository for content classification and topic extraction.
 *
 * Uses LLM to analyze transcript text and determine:
 * - Content category (meeting, study, interview, etc.)
 * - Confidence score
 * - Core topic summary (≤10 chars for folder naming)
 * - Suggested document formats
 */
interface ClassificationRepository {

    /** Classify transcript text and extract core topic */
    suspend fun classify(text: String): AppResult<ClassifyResult>

    /** Re-classify with user correction (for learning/fine-tuning) */
    suspend fun reclassify(text: String, correctedCategory: Category): AppResult<ClassifyResult>

    /** Update classification confidence threshold */
    suspend fun setConfidenceThreshold(threshold: Float)

    /** Get current confidence threshold */
    suspend fun getConfidenceThreshold(): Float
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/repository/documentrepository.kt

```kt
package com.voicenote.auto.domain.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.ClassifyResult
import com.voicenote.auto.domain.model.DocFormat
import com.voicenote.auto.domain.model.GeneratedDoc
import com.voicenote.auto.domain.model.Transcript

/**
 * Repository for document generation.
 *
 * Generates various document formats (Word, XMind, Anki, etc.)
 * based on transcript content and classification result.
 */
interface DocumentRepository {

    /** Generate all documents for a processed recording */
    suspend fun generateAll(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<List<GeneratedDoc>>

    /** Generate a single document by format */
    suspend fun generateByFormat(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        format: DocFormat,
        outputDir: String
    ): AppResult<GeneratedDoc>

    /** Get supported formats for a category */
    fun getFormatsForCategory(category: com.voicenote.auto.domain.model.Category): List<DocFormat>

    /** Delete a generated document */
    suspend fun deleteDocument(docId: String): AppResult<Unit>

    /** Get all generated documents for a task */
    suspend fun getDocumentsForTask(taskId: String): AppResult<List<GeneratedDoc>>

    /** Save transcript raw text to file */
    suspend fun saveTranscriptText(transcript: Transcript, outputDir: String): AppResult<String>
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/repository/cloudrepository.kt

```kt
package com.voicenote.auto.domain.repository

import com.voicenote.auto.domain.model.AppResult

/**
 * Repository for cloud backup operations.
 *
 * Abstracts over different cloud providers (Baidu, OneDrive, Nutstore, WebDAV).
 * Handles auth, upload, retry, and status tracking.
 */
interface CloudRepository {

    /** Check if a cloud provider is configured and authenticated */
    suspend fun isAuthenticated(provider: String): Boolean

    /** Authenticate with a cloud provider (may launch browser/OAuth flow) */
    suspend fun authenticate(provider: String): AppResult<Unit>

    /** Upload a file to the configured cloud provider */
    suspend fun uploadFile(localPath: String, remotePath: String): AppResult<String>

    /** Upload an entire folder recursively */
    suspend fun uploadFolder(localDir: String, remoteDir: String): AppResult<Unit>

    /** Check if a remote path exists */
    suspend fun remotePathExists(remotePath: String): AppResult<Boolean>

    /** Get available cloud providers */
    fun getAvailableProviders(): List<CloudProvider>

    /** Get currently configured provider */
    fun getConfiguredProvider(): CloudProvider?

    /** Disconnect from cloud provider */
    suspend fun disconnect(provider: String): AppResult<Unit>
}

data class CloudProvider(
    val id: String,
    val displayName: String,
    val icon: String,
    val isConfigured: Boolean
)

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/repository/taskrepository.kt

```kt
package com.voicenote.auto.domain.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

/**
 * Repository for processing task persistence and state management.
 *
 * Single source of truth for task state machine.
 * All task state transitions go through this repository.
 */
interface TaskRepository {

    /** Observe all tasks */
    fun observeAllTasks(): Flow<List<ProcessingTask>>

    /** Observe tasks by status */
    fun observeByStatus(status: TaskStatus): Flow<List<ProcessingTask>>

    /** Observe a single task by ID */
    fun observeTask(taskId: String): Flow<ProcessingTask?>

    /** Get task by ID */
    suspend fun getTask(taskId: String): AppResult<ProcessingTask>

    /** Get task by audio hash (for dedup check) */
    suspend fun getTaskByHash(hash: String): AppResult<ProcessingTask?>

    /** Create a new task */
    suspend fun createTask(task: ProcessingTask): AppResult<ProcessingTask>

    /** Update task (enforces valid state transitions) */
    suspend fun updateTask(task: ProcessingTask): AppResult<ProcessingTask>

    /** Transition task to next status */
    suspend fun transitionStatus(taskId: String, newStatus: TaskStatus, error: String? = null): AppResult<ProcessingTask>

    /** Mark task as failed */
    suspend fun markFailed(taskId: String, error: String): AppResult<ProcessingTask>

    /** Retry a failed task */
    suspend fun retryTask(taskId: String): AppResult<ProcessingTask>

    /** Delete a task and its associated files */
    suspend fun deleteTask(taskId: String): AppResult<Unit>

    /** Get active (non-terminal) tasks — for recovery after restart */
    suspend fun getActiveTasks(): AppResult<List<ProcessingTask>>

    /** Get failed tasks that can be retried */
    suspend fun getRetryableTasks(): AppResult<List<ProcessingTask>>

    /** Count tasks by status */
    suspend fun countByStatus(): Map<TaskStatus, Int>
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/usecase/detectaudiousecase.kt

```kt
package com.voicenote.auto.domain.usecase

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AudioFile
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.repository.AudioRepository
import com.voicenote.auto.domain.repository.TaskRepository
import com.voicenote.auto.core.logging.VLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Use case: Detect new audio files and create processing tasks.
 *
 * Flow:
 * 1. Observe file system for new recordings
 * 2. Deduplicate by file hash
 * 3. Create a PENDING ProcessingTask
 * 4. Return task for pipeline consumption
 */
class DetectAudioUseCase @Inject constructor(
    private val audioRepository: AudioRepository,
    private val taskRepository: TaskRepository
) {

    /** Observe new audio files and auto-create tasks */
    fun observeAndEnqueue(): Flow<ProcessingTask> = audioRepository.observeNewAudio()
        .map { audioFile ->
            val existing = taskRepository.getTaskByHash(audioFile.hash)
            if (existing is AppResult.Success && existing.data != null) {
                VLog.d("Detect") { "Skipping duplicate: ${audioFile.name}" }
                null
            } else {
                val task = ProcessingTask(
                    id = java.util.UUID.randomUUID().toString(),
                    audioPath = audioFile.path,
                    audioHash = audioFile.hash
                )
                val result = taskRepository.createTask(task)
                when (result) {
                    is AppResult.Success -> {
                        VLog.i("Detect") { "New task created: ${task.id} for ${audioFile.name}" }
                        result.data
                    }
                    is AppResult.Error -> {
                        VLog.e("Detect") { "Failed to create task: ${result.error.userMessage()}" }
                        null
                    }
                    is AppResult.Loading -> null
                }
            }
        }.map { it ?: ProcessingTask(id = "", audioPath = "", audioHash = "") }
        // Filter out empty placeholder tasks
        .let { flow ->
            kotlinx.coroutines.flow.transform { value ->
                if (value.id.isNotEmpty()) emit(value)
            }
        }

    /** Manually select and enqueue audio files */
    suspend fun enqueueManual(audioPaths: List<String>): AppResult<List<ProcessingTask>> {
        val tasks = mutableListOf<ProcessingTask>()
        val errors = mutableListOf<String>()

        for (path in audioPaths) {
            val audioResult = audioRepository.getAudioByPath(path)
            when (audioResult) {
                is AppResult.Success -> {
                    val audio = audioResult.data
                    if (audioRepository.isAlreadyProcessed(audio.hash)) {
                        VLog.d("Detect") { "Skipping already processed: ${audio.name}" }
                        continue
                    }
                    val task = ProcessingTask(
                        id = java.util.UUID.randomUUID().toString(),
                        audioPath = audio.path,
                        audioHash = audio.hash
                    )
                    when (val createResult = taskRepository.createTask(task)) {
                        is AppResult.Success -> tasks.add(createResult.data)
                        is AppResult.Error -> errors.add("${audio.name}: ${createResult.error.userMessage()}")
                        is AppResult.Loading -> {}
                    }
                }
                is AppResult.Error -> errors.add("$path: ${audioResult.error.userMessage()}")
                is AppResult.Loading -> {}
            }
        }

        return if (tasks.isNotEmpty()) AppResult.Success(tasks)
        else AppResult.Error(com.voicenote.auto.domain.model.AppError.FileError.ReadFailed(
            path = audioPaths.firstOrNull() ?: "",
            message = errors.joinToString("; ")
        ))
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/usecase/transcribeusecase.kt

```kt
package com.voicenote.auto.domain.usecase

import com.voicenote.auto.core.extension.retryWithBackoff
import com.voicenote.auto.core.extension.toAppError
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.SttConfig
import com.voicenote.auto.domain.model.SttEngineType
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.model.Transcript
import com.voicenote.auto.domain.repository.SttRepository
import com.voicenote.auto.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Use case: Transcribe audio file to text.
 *
 * Strategy:
 * 1. Try default engine (based on config)
 * 2. If accuracy < threshold, try alternative engine
 * 3. If all fail, mark task as failed with retry info
 *
 * Respects the task state machine:
 * PENDING → TRANSCRIBING → (next) or FAILED
 */
class TranscribeUseCase @Inject constructor(
    private val sttRepository: SttRepository,
    private val taskRepository: TaskRepository
) {
    companion object {
        private const val MIN_ACCURACY = 0.80f
    }

    /**
     * Transcribe audio for a given task.
     * Updates task status throughout the process.
     */
    suspend operator fun invoke(taskId: String): AppResult<Transcript> {
        val task = when (val r = taskRepository.getTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }

        // Transition to TRANSCRIBING
        taskRepository.transitionStatus(taskId, TaskStatus.TRANSCRIBING)
        VLog.i("Transcribe") { "Starting transcription for task: $taskId" }

        val startTime = System.currentTimeMillis()

        // Step 1: Try default engine with retry
        val defaultEngine = sttRepository.getDefaultEngine()
        val result = transcribeWithRetry(task.audioPath, defaultEngine)

        if (result is AppResult.Success) {
            val transcript = result.data
            val elapsed = System.currentTimeMillis() - startTime
            VLog.timing("Transcribe", "STT [${transcript.engine}]", elapsed)

            // Check accuracy
            if (transcript.estimatedAccuracy < MIN_ACCURACY) {
                VLog.w("Transcribe") {
                    "Low accuracy ${(transcript.estimatedAccuracy * 100).toInt()}% from ${transcript.engine}, trying fallback"
                }
                // Step 2: Try fallback engine
                val fallback = getFallbackEngine(defaultEngine)
                if (fallback != null) {
                    val fallbackResult = transcribeWithRetry(task.audioPath, fallback)
                    if (fallbackResult is AppResult.Success &&
                        fallbackResult.data.estimatedAccuracy >= transcript.estimatedAccuracy
                    ) {
                        VLog.i("Transcribe") { "Fallback ${fallback.displayName} gave better result" }
                        return AppResult.Success(fallbackResult.data)
                    }
                }
            }
            return AppResult.Success(transcript)
        }

        // All attempts failed
        val error = (result as AppResult.Error).error
        taskRepository.markFailed(taskId, "Transcription failed: ${error.userMessage()}")
        return AppResult.Error(error)
    }

    private suspend fun transcribeWithRetry(
        audioPath: String,
        engine: SttEngineType
    ): AppResult<Transcript> {
        return try {
            val transcript = retryWithBackoff(
                maxRetries = 2,
                initialDelayMs = 2000L,
                predicate = { it is java.io.IOException || it is java.util.concurrent.TimeoutException }
            ) {
                when (val r = sttRepository.transcribeWithEngine(audioPath, engine)) {
                    is AppResult.Success -> r.data
                    is AppResult.Error -> throw r.error
                    is AppResult.Loading -> throw IllegalStateException("Unexpected loading state")
                }
            }
            AppResult.Success(transcript)
        } catch (e: Exception) {
            VLog.e("Transcribe") { "Engine ${engine.displayName} failed: ${e.message}" }
            AppResult.Error(e.toAppError())
        }
    }

    private suspend fun getFallbackEngine(current: SttEngineType): SttEngineType? {
        val fallbackOrder = when (current) {
            SttEngineType.LOCAL -> listOf(SttEngineType.XFYUN, SttEngineType.TONGYI)
            SttEngineType.XFYUN -> listOf(SttEngineType.LOCAL, SttEngineType.TONGYI)
            SttEngineType.TONGYI -> listOf(SttEngineType.LOCAL, SttEngineType.XFYUN)
            SttEngineType.AUTO -> listOf(SttEngineType.XFYUN, SttEngineType.LOCAL)
        }
        return fallbackOrder.firstOrNull { sttRepository.isEngineAvailable(it) }
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/usecase/classifyusecase.kt

```kt
package com.voicenote.auto.domain.usecase

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.Category
import com.voicenote.auto.domain.model.ClassifyResult
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.repository.ClassificationRepository
import com.voicenote.auto.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Use case: Classify transcript text and extract core topic.
 *
 * Flow:
 * 1. Send transcript to LLM for classification
 * 2. Extract core topic (≤10 chars) for folder naming
 * 3. Determine suggested document formats
 * 4. If confidence < threshold → mark as "needs confirmation"
 * 5. Update task with classification result
 */
class ClassifyUseCase @Inject constructor(
    private val classificationRepository: ClassificationRepository,
    private val taskRepository: TaskRepository
) {

    suspend operator fun invoke(taskId: String, transcriptText: String): AppResult<ClassifyResult> {
        val task = when (val r = taskRepository.getTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }

        taskRepository.transitionStatus(taskId, TaskStatus.CLASSIFYING)
        VLog.i("Classify") { "Classifying transcript for task: $taskId (${transcriptText.length} chars)" }

        val startTime = System.currentTimeMillis()

        val result = classificationRepository.classify(transcriptText)
        when (result) {
            is AppResult.Success -> {
                val classifyResult = result.data
                val elapsed = System.currentTimeMillis() - startTime
                VLog.timing("Classify", "LLM classification", elapsed)

                VLog.i("Classify") {
                    "Result: ${classifyResult.category.displayName} " +
                        "(${(classifyResult.confidence * 100).toInt()}%) " +
                        "topic: ${classifyResult.coreTopic}"
                }

                if (classifyResult.needsConfirmation) {
                    VLog.w("Classify") { "Low confidence, needs user confirmation" }
                }

                // Update task with classification
                taskRepository.updateTask(
                    task.copy(
                        category = classifyResult.category,
                        confidence = classifyResult.confidence,
                        coreTopic = classifyResult.coreTopic
                    )
                )

                return AppResult.Success(classifyResult)
            }
            is AppResult.Error -> {
                VLog.e("Classify") { "Classification failed: ${result.error.userMessage()}" }
                // Fallback: put in "OTHER" category
                val fallback = ClassifyResult(
                    category = Category.OTHER,
                    confidence = 0f,
                    coreTopic = "未分类",
                    suggestedDocFormats = com.voicenote.auto.domain.model.DocFormat.entries
                        .filter { it == com.voicenote.auto.domain.model.DocFormat.WORD || it == com.voicenote.auto.domain.model.DocFormat.XMIND },
                    needsConfirmation = true
                )
                taskRepository.updateTask(
                    task.copy(
                        category = Category.OTHER,
                        confidence = 0f,
                        coreTopic = "未分类"
                    )
                )
                return AppResult.Success(fallback)
            }
            is AppResult.Loading -> return AppResult.Loading
        }
    }

    /** Re-classify with user correction */
    suspend fun reclassify(taskId: String, correctedCategory: Category): AppResult<ClassifyResult> {
        val task = when (val r = taskRepository.getTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }

        VLog.i("Classify") { "Re-classifying task $taskId to ${correctedCategory.displayName}" }

        val result = classificationRepository.reclassify(
            text = "",  // In real impl, fetch transcript text from repository
            correctedCategory = correctedCategory
        )

        if (result is AppResult.Success) {
            taskRepository.updateTask(
                task.copy(
                    category = correctedCategory,
                    confidence = 1.0f,  // User-confirmed = full confidence
                    coreTopic = result.data.coreTopic
                )
            )
        }
        return result
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/usecase/generatedocsusecase.kt

```kt
package com.voicenote.auto.domain.usecase

import com.voicenote.auto.core.extension.currentIsoDate
import com.voicenote.auto.core.extension.sanitizeFileName
import com.voicenote.auto.core.extension.truncate
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.ClassifyResult
import com.voicenote.auto.domain.model.GeneratedDoc
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.model.Transcript
import com.voicenote.auto.domain.repository.DocumentRepository
import com.voicenote.auto.domain.repository.TaskRepository
import java.io.File
import javax.inject.Inject

/**
 * Use case: Generate all documents for a processed recording.
 *
 * Flow:
 * 1. Create output directory: {root}/{category}/{date}_{topic}/
 * 2. Save raw transcript text
 * 3. Generate Word document
 * 4. Generate XMind mind map
 * 5. Generate extra formats based on category (todo, anki, etc.)
 * 6. Update task status
 */
class GenerateDocsUseCase @Inject constructor(
    private val documentRepository: DocumentRepository,
    private val taskRepository: TaskRepository
) {

    suspend operator fun invoke(
        taskId: String,
        transcript: Transcript,
        classifyResult: ClassifyResult,
        storageRoot: String
    ): AppResult<List<GeneratedDoc>> {
        val task = when (val r = taskRepository.getTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }

        taskRepository.transitionStatus(taskId, TaskStatus.GENERATING)
        VLog.i("DocGen") { "Generating documents for task: $taskId" }

        val startTime = System.currentTimeMillis()

        // Step 1: Create output directory
        val outputDir = buildOutputPath(storageRoot, classifyResult)
        createOutputDirectory(outputDir)
        VLog.d("DocGen") { "Output dir: $outputDir" }

        // Step 2: Generate all documents
        val result = documentRepository.generateAll(transcript, classifyResult, outputDir)
        when (result) {
            is AppResult.Success -> {
                val docs = result.data
                val elapsed = System.currentTimeMillis() - startTime
                VLog.timing("DocGen", "All documents", elapsed)
                VLog.i("DocGen") {
                    "Generated ${docs.size} documents: ${docs.map { it.docType.displayName }}"
                }
                return AppResult.Success(docs)
            }
            is AppResult.Error -> {
                VLog.e("DocGen") { "Document generation failed: ${result.error.userMessage()}" }
                taskRepository.markFailed(taskId, "Doc gen failed: ${result.error.userMessage()}")
                return AppResult.Error(result.error)
            }
            is AppResult.Loading -> return AppResult.Loading
        }
    }

    /**
     * Build output directory path:
     * {storageRoot}/{categoryFolder}/{YYYY-MM-DD}_{coreTopic}/
     */
    private fun buildOutputPath(storageRoot: String, classifyResult: ClassifyResult): String {
        val date = currentIsoDate()
        val topic = classifyResult.coreTopic.sanitizeFileName().truncate(10)
        val categoryFolder = classifyResult.category.folderName
        return File(storageRoot, "$categoryFolder/${date}_$topic").absolutePath
    }

    private fun createOutputDirectory(path: String) {
        val dir = File(path)
        if (!dir.exists()) {
            val created = dir.mkdirs()
            if (!created) {
                VLog.e("DocGen") { "Failed to create directory: $path" }
            }
        }
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/usecase/backupusecase.kt

```kt
package com.voicenote.auto.domain.usecase

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.repository.CloudRepository
import com.voicenote.auto.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Use case: Upload processed documents to cloud storage.
 *
 * Flow:
 * 1. Check if cloud backup is enabled and configured
 * 2. Upload the task's output folder to cloud
 * 3. Handle auth failures, network issues, quota exceeded
 * 4. Update task status
 */
class BackupUseCase @Inject constructor(
    private val cloudRepository: CloudRepository,
    private val taskRepository: TaskRepository
) {

    suspend operator fun invoke(taskId: String, localOutputDir: String): AppResult<Unit> {
        val task = when (val r = taskRepository.getTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }

        val provider = cloudRepository.getConfiguredProvider()
        if (provider == null || !provider.isConfigured) {
            VLog.i("Backup") { "Cloud backup not configured, skipping" }
            // No backup = still mark as done
            taskRepository.transitionStatus(taskId, TaskStatus.DONE)
            return AppResult.Success(Unit)
        }

        taskRepository.transitionStatus(taskId, TaskStatus.BACKING_UP)
        VLog.i("Backup") { "Uploading to ${provider.displayName}: $localOutputDir" }

        val startTime = System.currentTimeMillis()

        val result = cloudRepository.uploadFolder(localOutputDir, buildRemotePath(task.coreTopic))
        when (result) {
            is AppResult.Success -> {
                val elapsed = System.currentTimeMillis() - startTime
                VLog.timing("Backup", "Cloud upload [${provider.displayName}]", elapsed)
                taskRepository.transitionStatus(taskId, TaskStatus.DONE)
                VLog.i("Backup") { "Upload complete for task: $taskId" }
                return AppResult.Success(Unit)
            }
            is AppResult.Error -> {
                VLog.e("Backup") { "Upload failed: ${result.error.userMessage()}" }
                // Don't fail the whole task — backup failure is non-critical
                // Mark as DONE but log the error
                taskRepository.transitionStatus(taskId, TaskStatus.DONE)
                return AppResult.Error(result.error)
            }
            is AppResult.Loading -> return AppResult.Loading
        }
    }

    private fun buildRemotePath(coreTopic: String): String {
        val date = com.voicenote.auto.core.extension.currentIsoDate()
        return "/VoiceNote/$date${coreTopic}/"
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/domain/usecase/processaudiousecase.kt

```kt
package com.voicenote.auto.domain.usecase

import com.voicenote.auto.core.config.AppConfig
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.repository.TaskRepository
import javax.inject.Inject

/**
 * Orchestrator use case: Full audio processing pipeline.
 *
 * Chains all sub-use-cases in order:
 *   Detect → Transcribe → Classify → Generate Docs → Backup
 *
 * Each step updates the task status.
 * On failure, the task is marked FAILED and can be retried from the failed step.
 *
 * This is the main entry point for the processing service.
 */
class ProcessAudioUseCase @Inject constructor(
    private val transcribeUseCase: TranscribeUseCase,
    private val classifyUseCase: ClassifyUseCase,
    private val generateDocsUseCase: GenerateDocsUseCase,
    private val backupUseCase: BackupUseCase,
    private val taskRepository: TaskRepository,
    private val appConfig: AppConfig
) {

    /**
     * Execute the full pipeline for a task.
     * Resumes from the current task status (supports retry from mid-pipeline).
     */
    suspend operator fun invoke(taskId: String): AppResult<ProcessingTask> {
        val task = when (val r = taskRepository.getTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }

        VLog.i("Pipeline") { "=== Starting pipeline for task: $taskId (status: ${task.status}) ===" }
        val pipelineStart = System.currentTimeMillis()

        // Resume from current status — allows retry from mid-pipeline
        var currentTask = task
        var transcript: com.voicenote.auto.domain.model.Transcript? = null
        var classifyResult: com.voicenote.auto.domain.model.ClassifyResult? = null

        // Step 1: Transcribe (if not yet classified or later)
        if (currentTask.status.ordinal <= TaskStatus.TRANSCRIBING.ordinal) {
            when (val r = transcribeUseCase(taskId)) {
                is AppResult.Success -> transcript = r.data
                is AppResult.Error -> return AppResult.Error(r.error)
                is AppResult.Loading -> return AppResult.Loading
            }
        }

        // Step 2: Classify (if not yet generating or later)
        if (currentTask.status.ordinal <= TaskStatus.CLASSIFYING.ordinal && transcript != null) {
            when (val r = classifyUseCase(taskId, transcript.fullText)) {
                is AppResult.Success -> classifyResult = r.data
                is AppResult.Error -> return AppResult.Error(r.error)
                is AppResult.Loading -> return AppResult.Loading
            }
        }

        // Step 3: Generate documents
        if (currentTask.status.ordinal <= TaskStatus.GENERATING.ordinal &&
            transcript != null && classifyResult != null
        ) {
            val outputDir = buildOutputDir(classifyResult)
            when (val r = generateDocsUseCase(taskId, transcript, classifyResult, appConfig.storageRootPath)) {
                is AppResult.Success -> { /* docs generated */ }
                is AppResult.Error -> return AppResult.Error(r.error)
                is AppResult.Loading -> return AppResult.Loading
            }
        }

        // Step 4: Cloud backup
        if (currentTask.status.ordinal <= TaskStatus.BACKING_UP.ordinal) {
            if (classifyResult != null) {
                val outputDir = buildOutputDir(classifyResult)
                backupUseCase(taskId, outputDir)  // Non-critical, don't fail pipeline
            } else {
                taskRepository.transitionStatus(taskId, TaskStatus.DONE)
            }
        }

        // Final
        val finalTask = when (val r = taskRepository.getTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }

        val elapsed = System.currentTimeMillis() - pipelineStart
        VLog.timing("Pipeline", "Full processing", elapsed)
        VLog.i("Pipeline") { "=== Pipeline complete for task: $taskId (${finalTask.status}) ===" }

        return AppResult.Success(finalTask)
    }

    /**
     * Retry a failed task from its last failed step.
     */
    suspend fun retry(taskId: String): AppResult<ProcessingTask> {
        val retryTask = when (val r = taskRepository.retryTask(taskId)) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return AppResult.Error(r.error)
            is AppResult.Loading -> return AppResult.Loading
        }
        VLog.i("Pipeline") { "Retrying task: $taskId from status: ${retryTask.status}" }
        return invoke(taskId)
    }

    /**
     * Process all active/retryable tasks (for recovery after app restart).
     */
    suspend fun recoverActiveTasks(): List<AppResult<ProcessingTask>> {
        val activeTasks = when (val r = taskRepository.getActiveTasks()) {
            is AppResult.Success -> r.data
            is AppResult.Error -> return listOf(AppResult.Error(r.error))
            is AppResult.Loading -> return listOf(AppResult.Loading)
        }

        val retryableTasks = when (val r = taskRepository.getRetryableTasks()) {
            is AppResult.Success -> r.data
            else -> emptyList()
        }

        val allTasks = (activeTasks + retryableTasks).distinctBy { it.id }
        VLog.i("Pipeline") { "Recovering ${allTasks.size} tasks after restart" }

        return allTasks.map { invoke(it.id) }
    }

    private fun buildOutputDir(classifyResult: com.voicenote.auto.domain.model.ClassifyResult): String {
        val date = com.voicenote.auto.core.extension.currentIsoDate()
        val topic = classifyResult.coreTopic.take(10)
        return "${appConfig.storageRootPath}/${classifyResult.category.folderName}/${date}_$topic"
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/local/db/appdatabase.kt

```kt
package com.voicenote.auto.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.voicenote.auto.data.local.db.dao.GeneratedDocDao
import com.voicenote.auto.data.local.db.dao.ProcessingTaskDao
import com.voicenote.auto.data.local.db.dao.TranscriptDao
import com.voicenote.auto.data.local.db.entity.CloudBackupEntity
import com.voicenote.auto.data.local.db.entity.GeneratedDocEntity
import com.voicenote.auto.data.local.db.entity.ProcessingTaskEntity
import com.voicenote.auto.data.local.db.entity.TranscriptEntity

@Database(
    entities = [
        ProcessingTaskEntity::class,
        TranscriptEntity::class,
        GeneratedDocEntity::class,
        CloudBackupEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun processingTaskDao(): ProcessingTaskDao
    abstract fun transcriptDao(): TranscriptDao
    abstract fun generatedDocDao(): GeneratedDocDao

    companion object {
        const val DATABASE_NAME = "voicenote.db"
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/local/db/converters.kt

```kt
package com.voicenote.auto.data.local.db

import androidx.room.TypeConverter
import java.util.Date

/**
 * Room type converters for complex types.
 */
class Converters {

    @TypeConverter
    fun fromTimestamp(value: Long?): Date? = value?.let { Date(it) }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? = date?.time

    @TypeConverter
    fun fromStringList(value: String?): List<String> {
        if (value.isNullOrEmpty()) return emptyList()
        return value.split("||")
    }

    @TypeConverter
    fun toStringList(list: List<String>?): String? {
        return list?.joinToString("||")
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/local/db/entity/processingtaskentity.kt

```kt
package com.voicenote.auto.data.local.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.voicenote.auto.domain.model.Category
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus

@Entity(
    tableName = "processing_task",
    indices = [
        Index(value = ["audioHash"], unique = true),
        Index(value = ["status"]),
        Index(value = ["createdAt"])
    ]
)
data class ProcessingTaskEntity(
    @PrimaryKey val id: String,
    val audioPath: String,
    val audioHash: String,
    val status: String,
    val category: String? = null,
    val confidence: Float = 0f,
    val coreTopic: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val errorMsg: String? = null,
    val retryCount: Int = 0,
    val maxRetries: Int = 3
)

fun ProcessingTaskEntity.toDomain(): ProcessingTask = ProcessingTask(
    id = id,
    audioPath = audioPath,
    audioHash = audioHash,
    status = TaskStatus.valueOf(status),
    category = category?.let { Category.fromName(it) },
    confidence = confidence,
    coreTopic = coreTopic,
    createdAt = createdAt,
    updatedAt = updatedAt,
    errorMsg = errorMsg,
    retryCount = retryCount,
    maxRetries = maxRetries
)

fun ProcessingTask.toEntity(): ProcessingTaskEntity = ProcessingTaskEntity(
    id = id,
    audioPath = audioPath,
    audioHash = audioHash,
    status = status.name,
    category = category?.name,
    confidence = confidence,
    coreTopic = coreTopic,
    createdAt = createdAt,
    updatedAt = updatedAt,
    errorMsg = errorMsg,
    retryCount = retryCount,
    maxRetries = maxRetries
)

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/local/db/entity/transcriptentity.kt

```kt
package com.voicenote.auto.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.voicenote.auto.domain.model.Segment
import com.voicenote.auto.domain.model.Speaker
import com.voicenote.auto.domain.model.Transcript
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(
    tableName = "transcript",
    foreignKeys = [
        ForeignKey(
            entity = ProcessingTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["taskId"])]
)
data class TranscriptEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val engine: String,
    val fullText: String,
    val segmentsJson: String,    // JSON-serialized List<Segment>
    val speakersJson: String?,   // JSON-serialized List<Speaker>
    val estimatedAccuracy: Float,
    val createdAt: Long
)

private val json = Json { ignoreUnknownKeys = true }

fun TranscriptEntity.toDomain(): Transcript = Transcript(
    id = id,
    taskId = taskId,
    engine = engine,
    fullText = fullText,
    segments = json.decodeFromString<List<Segment>>(segmentsJson),
    speakers = speakersJson?.let { json.decodeFromString<List<Speaker>>(it) },
    estimatedAccuracy = estimatedAccuracy,
    createdAt = createdAt
)

fun Transcript.toEntity(): TranscriptEntity = TranscriptEntity(
    id = id,
    taskId = taskId,
    engine = engine,
    fullText = fullText,
    segmentsJson = json.encodeToString(segments),
    speakersJson = speakers?.let { json.encodeToString(it) },
    estimatedAccuracy = estimatedAccuracy,
    createdAt = createdAt
)

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/local/db/entity/generateddocentity.kt

```kt
package com.voicenote.auto.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.voicenote.auto.domain.model.DocFormat
import com.voicenote.auto.domain.model.GeneratedDoc

@Entity(
    tableName = "generated_doc",
    foreignKeys = [
        ForeignKey(
            entity = ProcessingTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["taskId"])]
)
data class GeneratedDocEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val docType: String,
    val filePath: String,
    val fileSize: Long = 0,
    val createdAt: Long
)

fun GeneratedDocEntity.toDomain(): GeneratedDoc = GeneratedDoc(
    id = id,
    taskId = taskId,
    docType = DocFormat.valueOf(docType),
    filePath = filePath,
    fileSize = fileSize,
    createdAt = createdAt
)

fun GeneratedDoc.toEntity(): GeneratedDocEntity = GeneratedDocEntity(
    id = id,
    taskId = taskId,
    docType = docType.name,
    filePath = filePath,
    fileSize = fileSize,
    createdAt = createdAt
)

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/local/db/entity/cloudbackupentity.kt

```kt
package com.voicenote.auto.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cloud_backup",
    foreignKeys = [
        ForeignKey(
            entity = ProcessingTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["taskId"])]
)
data class CloudBackupEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val provider: String,
    val remotePath: String,
    val status: String,       // PENDING / UPLOADING / DONE / FAILED
    val uploadedAt: Long? = null,
    val errorMsg: String? = null
)

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/local/db/dao/processingtaskdao.kt

```kt
package com.voicenote.auto.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.voicenote.auto.data.local.db.entity.ProcessingTaskEntity
import com.voicenote.auto.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ProcessingTaskDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: ProcessingTaskEntity)

    @Update
    suspend fun update(task: ProcessingTaskEntity)

    @Delete
    suspend fun delete(task: ProcessingTaskEntity)

    @Query("SELECT * FROM processing_task WHERE id = :taskId")
    suspend fun getById(taskId: String): ProcessingTaskEntity?

    @Query("SELECT * FROM processing_task WHERE audioHash = :hash")
    suspend fun getByHash(hash: String): ProcessingTaskEntity?

    @Query("SELECT * FROM processing_task ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ProcessingTaskEntity>>

    @Query("SELECT * FROM processing_task WHERE status = :status ORDER BY createdAt DESC")
    fun observeByStatus(status: String): Flow<List<ProcessingTaskEntity>>

    @Query("SELECT * FROM processing_task WHERE id = :taskId")
    fun observeById(taskId: String): Flow<ProcessingTaskEntity?>

    @Query("SELECT * FROM processing_task WHERE status NOT IN ('DONE', 'FAILED') ORDER BY createdAt")
    suspend fun getActiveTasks(): List<ProcessingTaskEntity>

    @Query("SELECT * FROM processing_task WHERE status = 'FAILED' AND retryCount < maxRetries")
    suspend fun getRetryableTasks(): List<ProcessingTaskEntity>

    @Query("DELETE FROM processing_task WHERE id = :taskId")
    suspend fun deleteById(taskId: String)

    @Query("SELECT status, COUNT(*) as count FROM processing_task GROUP BY status")
    suspend fun countByStatus(): List<StatusCount>

    data class StatusCount(val status: String, val count: Int)
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/local/db/dao/transcriptdao.kt

```kt
package com.voicenote.auto.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.voicenote.auto.data.local.db.entity.TranscriptEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TranscriptDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transcript: TranscriptEntity)

    @Query("SELECT * FROM transcript WHERE taskId = :taskId")
    suspend fun getByTaskId(taskId: String): TranscriptEntity?

    @Query("SELECT * FROM transcript WHERE taskId = :taskId")
    fun observeByTaskId(taskId: String): Flow<TranscriptEntity?>

    @Query("DELETE FROM transcript WHERE taskId = :taskId")
    suspend fun deleteByTaskId(taskId: String)
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/local/db/dao/generateddocdao.kt

```kt
package com.voicenote.auto.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.voicenote.auto.data.local.db.entity.GeneratedDocEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GeneratedDocDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(doc: GeneratedDocEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(docs: List<GeneratedDocEntity>)

    @Delete
    suspend fun delete(doc: GeneratedDocEntity)

    @Query("SELECT * FROM generated_doc WHERE taskId = :taskId")
    suspend fun getByTaskId(taskId: String): List<GeneratedDocEntity>

    @Query("SELECT * FROM generated_doc WHERE taskId = :taskId")
    fun observeByTaskId(taskId: String): Flow<List<GeneratedDocEntity>>

    @Query("DELETE FROM generated_doc WHERE id = :docId")
    suspend fun deleteById(docId: String)

    @Query("DELETE FROM generated_doc WHERE taskId = :taskId")
    suspend fun deleteByTaskId(taskId: String)
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/remote/llm/llmapiservice.kt

```kt
package com.voicenote.auto.data.remote.llm

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * GLM API Retrofit service interface.
 */
interface LlmApiService {

    @POST("chat/completions")
    suspend fun chatCompletions(
        @Header("Authorization") authorization: String,
        @Body request: LlmChatRequest
    ): LlmChatResponse
}

@Serializable
data class LlmChatRequest(
    val model: String,
    val messages: List<LlmMessage>,
    val temperature: Float = 0.1f,
    val responseFormat: LlmResponseFormat? = LlmResponseFormat("json_object")
)

@Serializable
data class LlmMessage(
    val role: String,
    val content: String
)

@Serializable
data class LlmResponseFormat(
    val type: String
)

@Serializable
data class LlmChatResponse(
    val id: String = "",
    val choices: List<LlmChoice> = emptyList(),
    val usage: LlmUsage? = null
)

@Serializable
data class LlmChoice(
    val index: Int = 0,
    val message: LlmMessage = LlmMessage("", ""),
    val finishReason: String = ""
)

@Serializable
data class LlmUsage(
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val totalTokens: Int = 0
)

@Serializable
data class ClassifyLlmResult(
    val category: String,
    val confidence: Float,
    val coreTopic: String,
    val keywords: List<String> = emptyList()
)

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/remote/llm/llmapiclient.kt

```kt
package com.voicenote.auto.data.remote.llm

import com.voicenote.auto.core.config.AppConfig
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.Category
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * LLM API client for GLM-4 classification and content extraction.
 *
 * Used for:
 * - Classifying transcript text into categories
 * - Extracting core topic (≤10 chars) for folder naming
 * - Generating structured content for document templates
 */
@Singleton
class LlmApiClient @Inject constructor(
    private val appConfig: AppConfig,
    private val okHttpClient: OkHttpClient
) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }

    /**
     * Classify transcript text and extract core topic.
     */
    suspend fun classify(text: String): Result<ClassifyLlmResult> = withContext(Dispatchers.IO) {
        if (appConfig.llmApiKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("LLM API Key not configured"))
        }

        val prompt = buildClassifyPrompt(text)
        VLog.d("LLM") { "Sending classification request (${text.length} chars)" }
        val startTime = System.currentTimeMillis()

        try {
            val response = callLlm(prompt)
            val elapsed = System.currentTimeMillis() - startTime
            VLog.timing("LLM", "Classification", elapsed)

            val result = parseClassifyResult(response)
            VLog.i("LLM") { "Classified as: ${result.category} (${(result.confidence * 100).toInt()}%)" }
            Result.success(result)
        } catch (e: Exception) {
            VLog.e("LLM") { "Classification failed: ${e.message}" }
            Result.failure(e)
        }
    }

    /**
     * Extract structured content for document generation.
     */
    suspend fun extractStructure(text: String, category: Category): Result<String> =
        withContext(Dispatchers.IO) {
            val prompt = buildStructurePrompt(text, category)
            VLog.d("LLM") { "Sending structure extraction request" }

            try {
                val response = callLlm(prompt)
                Result.success(response)
            } catch (e: Exception) {
                VLog.e("LLM") { "Structure extraction failed: ${e.message}" }
                Result.failure(e)
            }
        }

    private fun callLlm(userContent: String): String {
        val request = LlmChatRequest(
            model = appConfig.llmModel,
            messages = listOf(
                LlmMessage(role = "system", content = SYSTEM_PROMPT),
                LlmMessage(role = "user", content = userContent)
            ),
            temperature = 0.1f,
            responseFormat = LlmResponseFormat("json_object")
        )

        val requestBody = json.encodeToString(request)
            .toRequestBody("application/json".toMediaType())

        val httpRequest = Request.Builder()
            .url("${appConfig.llmBaseUrl}chat/completions")
            .addHeader("Authorization", "Bearer ${appConfig.llmApiKey}")
            .addHeader("Content-Type", "application/json")
            .post(requestBody)
            .build()

        val httpResponse = okHttpClient.newCall(httpRequest).execute()
        val body = httpResponse.body?.string()
            ?: throw Exception("Empty response from LLM")

        if (!httpResponse.isSuccessful) {
            throw Exception("LLM API error: ${httpResponse.code} - $body")
        }

        val responseJson = JSONObject(body)
        val choices = responseJson.optJSONArray("choices")
        if (choices == null || choices.length() == 0) {
            throw Exception("No choices in LLM response")
        }

        return choices.getJSONObject(0)
            .getJSONObject("message")
            .optString("content", "")
    }

    private fun buildClassifyPrompt(text: String): String {
        val truncatedText = text.take(3000)
        return """
            请分析以下录音转写文本，完成两个任务：

            1. 分类：将文本归入以下5个类别之一：
               - MEETING（会议纪要）：包含会议、讨论、决议、汇报、评审等内容
               - STUDY（学习笔记）：包含课程、知识点、公式、讲解、复习等内容
               - INTERVIEW（采访访谈）：包含采访、访谈、问答、经历分享等内容
               - INSPIRATION（个人灵感）：包含个人想法、灵感、创意、计划等内容
               - OTHER（其他）：不属于以上任何类别

            2. 提取核心主题：用不超过10个中文字符概括这段录音的核心内容，用于文件夹命名。

            请以JSON格式返回结果：
            {
              "category": "MEETING",
              "confidence": 0.95,
              "coreTopic": "Q2规划会议",
              "keywords": ["会议", "规划", "Q2"]
            }

            转写文本：
            $truncatedText
        """.trimIndent()
    }

    private fun buildStructurePrompt(text: String, category: Category): String {
        val truncatedText = text.take(3000)
        val categoryInstruction = when (category) {
            Category.MEETING -> "请提取：会议主题、参会人、讨论要点（列表）、决议事项、待办事项（含负责人）"
            Category.STUDY -> "请提取：学习主题、核心知识点（列表，含详解）、重点公式/概念、学习总结"
            Category.INTERVIEW -> "请提取：采访主题、问答要点（按Q&A格式）、关键洞察"
            Category.INSPIRATION -> "请提取：灵感主题、核心想法、可能关联、行动建议"
            Category.OTHER -> "请提取：主要话题、关键要点、总结"
        }

        return """
            请分析以下文本，提取结构化内容。

            $categoryInstruction

            请以JSON格式返回，适合生成思维导图和文档：
            {
              "title": "标题",
              "sections": [
                {
                  "title": "章节标题",
                  "points": ["要点1", "要点2"]
                }
              ]
            }

            转写文本：
            $truncatedText
        """.trimIndent()
    }

    private fun parseClassifyResult(response: String): ClassifyLlmResult {
        return try {
            json.decodeFromString<ClassifyLlmResult>(response)
        } catch (e: Exception) {
            VLog.w("LLM") { "JSON parse failed, trying fallback: ${e.message}" }
            try {
                val jo = JSONObject(response)
                ClassifyLlmResult(
                    category = jo.optString("category", "OTHER"),
                    confidence = jo.optDouble("confidence", 0.5).toFloat(),
                    coreTopic = jo.optString("coreTopic", "未分类"),
                    keywords = jo.optJSONArray("keywords")?.let { arr ->
                        (0 until arr.length()).map { arr.getString(it) }
                    } ?: emptyList()
                )
            } catch (e2: Exception) {
                ClassifyLlmResult("OTHER", 0.3f, "未分类", emptyList())
            }
        }
    }

    companion object {
        private const val SYSTEM_PROMPT = """你是一个专业的中文录音内容分析助手。你的任务是准确分类录音内容并提取核心主题。你总是以JSON格式返回结果，字段包括category、confidence、coreTopic和keywords。coreTopic必须不超过10个中文字符。"""
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/repository/audiorepositoryimpl.kt

```kt
package com.voicenote.auto.data.repository

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.AudioFile
import com.voicenote.auto.domain.model.AudioFormat
import com.voicenote.auto.domain.repository.AudioRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudioRepositoryImpl @Inject constructor() : AudioRepository {

    private val _newAudioFlow = MutableSharedFlow<AudioFile>()

    override fun observeNewAudio(): Flow<AudioFile> = _newAudioFlow.asSharedFlow()

    override suspend fun getAllAudio(): AppResult<List<AudioFile>> = try {
        // TODO: Scan watched directories for audio files
        AppResult.Success(emptyList())
    } catch (e: Exception) {
        AppResult.Error(AppError.FileError.ReadFailed("/", e.message ?: "Unknown"))
    }

    override suspend fun getAudioByPath(path: String): AppResult<AudioFile> = try {
        val file = File(path)
        if (!file.exists()) {
            AppResult.Error(AppError.FileError.NotFound(path))
        } else {
            val ext = path.substringAfterLast('.', "")
            AppResult.Success(
                AudioFile(
                    path = path,
                    name = file.name,
                    size = file.length(),
                    durationMs = 0,  // TODO: use MediaMetadataRetriever
                    format = AudioFormat.fromExtension(ext),
                    hash = computeHash(path).let { (it as? AppResult.Success)?.data ?: "" }
                )
            )
        }
    } catch (e: Exception) {
        AppResult.Error(AppError.FileError.ReadFailed(path, e.message ?: "Unknown"))
    }

    override suspend fun computeHash(path: String): AppResult<String> = try {
        val file = File(path)
        val digest = MessageDigest.getInstance("MD5")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        val hash = digest.digest().joinToString("") { "%02x".format(it) }
        AppResult.Success(hash)
    } catch (e: Exception) {
        AppResult.Error(AppError.FileError.ReadFailed(path, e.message ?: "Hash failed"))
    }

    override suspend fun isAlreadyProcessed(hash: String): Boolean {
        // TODO: Check task repository for existing hash
        return false
    }

    override suspend fun deleteAudio(path: String): AppResult<Unit> = try {
        val file = File(path)
        if (file.delete()) AppResult.Success(Unit)
        else AppResult.Error(AppError.FileError.WriteFailed(path, "Delete failed"))
    } catch (e: Exception) {
        AppResult.Error(AppError.FileError.WriteFailed(path, e.message ?: "Unknown"))
    }

    override suspend fun getDuration(path: String): AppResult<Long> = try {
        // TODO: Use MediaMetadataRetriever to get duration
        AppResult.Success(0L)
    } catch (e: Exception) {
        AppResult.Error(AppError.FileError.ReadFailed(path, e.message ?: "Unknown"))
    }

    override suspend fun addWatchDirectory(path: String) {
        // TODO: Persist to AppConfig
    }

    override suspend fun removeWatchDirectory(path: String) {
        // TODO: Remove from AppConfig
    }

    override fun getWatchDirectories(): Flow<Set<String>> {
        // TODO: Read from AppConfig
        return kotlinx.coroutines.flow.flowOf(emptySet())
    }

    /** Internal: notify observers of a new audio file */
    suspend fun notifyNewAudio(audioFile: AudioFile) {
        _newAudioFlow.emit(audioFile)
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/repository/sttrepositoryimpl.kt

```kt
package com.voicenote.auto.data.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.EngineStatus
import com.voicenote.auto.domain.model.SttConfig
import com.voicenote.auto.domain.model.SttEngineType
import com.voicenote.auto.domain.model.Transcript
import com.voicenote.auto.domain.repository.SttRepository
import com.voicenote.auto.framework.stt.SttEngineRegistry
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SttRepositoryImpl @Inject constructor(
    private val engineRegistry: SttEngineRegistry
) : SttRepository {

    override suspend fun transcribe(audioPath: String, config: SttConfig): AppResult<Transcript> {
        val engine = getDefaultEngine()
        return transcribeWithEngine(audioPath, engine, config)
    }

    override suspend fun transcribeWithEngine(
        audioPath: String,
        engine: SttEngineType,
        config: SttConfig
    ): AppResult<Transcript> {
        val sttEngine = engineRegistry.get(engine)
            ?: return AppResult.Error(AppError.SttError.EngineUnavailable(
                engine.displayName,
                "Engine not registered"
            ))

        if (!sttEngine.isAvailable()) {
            return AppResult.Error(AppError.SttError.EngineUnavailable(
                engine.displayName,
                "Engine not available"
            ))
        }

        return sttEngine.transcribe(audioPath, config)
    }

    override suspend fun isEngineAvailable(engine: SttEngineType): Boolean {
        return engineRegistry.get(engine)?.isAvailable() ?: false
    }

    override suspend fun getDefaultEngine(): SttEngineType {
        // TODO: Read from AppConfig, fallback to AUTO
        val available = engineRegistry.getAvailable()
        return when {
            available.isEmpty() -> SttEngineType.AUTO
            available.any { it.engineType == SttEngineType.LOCAL } -> SttEngineType.LOCAL
            else -> available.first().engineType
        }
    }

    override suspend fun getAvailableEngines(): List<EngineStatus> {
        return SttEngineType.entries.map { type ->
            val engine = engineRegistry.get(type)
            EngineStatus(
                engine = type,
                isAvailable = engine?.isAvailable() ?: false,
                reason = if (engine == null) "Not registered" else null
            )
        }
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/repository/classificationrepositoryimpl.kt

```kt
package com.voicenote.auto.data.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.Category
import com.voicenote.auto.domain.model.ClassifyResult
import com.voicenote.auto.domain.model.DocFormat
import com.voicenote.auto.domain.repository.ClassificationRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClassificationRepositoryImpl @Inject constructor() : ClassificationRepository {

    override suspend fun classify(text: String): AppResult<ClassifyResult> {
        // TODO: Call LLM API for classification
        // Placeholder: keyword-based classification
        val category = classifyByKeywords(text)
        val coreTopic = extractCoreTopic(text)
        val suggestedFormats = getSuggestedFormats(category)

        return AppResult.Success(
            ClassifyResult(
                category = category,
                confidence = 0.85f,
                coreTopic = coreTopic,
                suggestedDocFormats = suggestedFormats
            )
        )
    }

    override suspend fun reclassify(
        text: String,
        correctedCategory: Category
    ): AppResult<ClassifyResult> {
        return AppResult.Success(
            ClassifyResult(
                category = correctedCategory,
                confidence = 1.0f,
                coreTopic = extractCoreTopic(text),
                suggestedDocFormats = getSuggestedFormats(correctedCategory),
                needsConfirmation = false
            )
        )
    }

    override suspend fun setConfidenceThreshold(threshold: Float) {
        // TODO: Persist to AppConfig
    }

    override suspend fun getConfidenceThreshold(): Float = 0.7f

    private fun classifyByKeywords(text: String): Category {
        return Category.entries
            .filter { it != Category.OTHER }
            .maxByOrNull { category ->
                category.keywords.count { keyword -> text.contains(keyword) }
            }?.takeIf { category ->
                category.keywords.any { keyword -> text.contains(keyword) }
            } ?: Category.OTHER
    }

    private fun extractCoreTopic(text: String): String {
        // TODO: Use LLM to extract ≤10 char summary
        val firstLine = text.lines().firstOrNull()?.trim() ?: "未命名"
        return firstLine.take(10)
    }

    private fun getSuggestedFormats(category: Category): List<DocFormat> = when (category) {
        Category.MEETING -> listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.TODO)
        Category.STUDY -> listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.ANKI)
        Category.INTERVIEW -> listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.INSIGHT_SUMMARY)
        Category.INSPIRATION -> listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.ACTION_ITEMS)
        Category.OTHER -> listOf(DocFormat.WORD, DocFormat.XMIND)
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/repository/documentrepositoryimpl.kt

```kt
package com.voicenote.auto.data.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.ClassifyResult
import com.voicenote.auto.domain.model.DocFormat
import com.voicenote.auto.domain.model.GeneratedDoc
import com.voicenote.auto.domain.model.Transcript
import com.voicenote.auto.domain.repository.DocumentRepository
import com.voicenote.auto.framework.docgen.DocGeneratorRegistry
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DocumentRepositoryImpl @Inject constructor(
    private val generatorRegistry: DocGeneratorRegistry
) : DocumentRepository {

    override suspend fun generateAll(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<List<GeneratedDoc>> {
        val docs = mutableListOf<GeneratedDoc>()
        val errors = mutableListOf<String>()

        for (format in classifyResult.suggestedDocFormats) {
            val generator = generatorRegistry.get(format)
            if (generator == null) {
                errors.add("No generator for ${format.displayName}")
                continue
            }

            when (val result = generator.generate(transcript, classifyResult, outputDir)) {
                is AppResult.Success -> docs.add(result.data)
                is AppResult.Error -> errors.add("${format.displayName}: ${result.error.userMessage()}")
                is AppResult.Loading -> {}
            }
        }

        return if (docs.isNotEmpty()) AppResult.Success(docs)
        else AppResult.Error(AppError.DocGenError.GenerationFailed("all", errors.joinToString("; ")))
    }

    override suspend fun generateByFormat(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        format: DocFormat,
        outputDir: String
    ): AppResult<GeneratedDoc> {
        val generator = generatorRegistry.get(format)
            ?: return AppResult.Error(AppError.DocGenError.GenerationFailed(
                format.name, "No generator registered"
            ))
        return generator.generate(transcript, classifyResult, outputDir)
    }

    override fun getFormatsForCategory(
        category: com.voicenote.auto.domain.model.Category
    ): List<DocFormat> = when (category) {
        com.voicenote.auto.domain.model.Category.MEETING ->
            listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.TODO)
        com.voicenote.auto.domain.model.Category.STUDY ->
            listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.ANKI)
        com.voicenote.auto.domain.model.Category.INTERVIEW ->
            listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.INSIGHT_SUMMARY)
        com.voicenote.auto.domain.model.Category.INSPIRATION ->
            listOf(DocFormat.WORD, DocFormat.XMIND, DocFormat.ACTION_ITEMS)
        com.voicenote.auto.domain.model.Category.OTHER ->
            listOf(DocFormat.WORD, DocFormat.XMIND)
    }

    override suspend fun deleteDocument(docId: String): AppResult<Unit> {
        // TODO: Delete from DB and file system
        return AppResult.Success(Unit)
    }

    override suspend fun getDocumentsForTask(taskId: String): AppResult<List<GeneratedDoc>> {
        // TODO: Query from DB
        return AppResult.Success(emptyList())
    }

    override suspend fun saveTranscriptText(transcript: Transcript, outputDir: String): AppResult<String> {
        return try {
            val file = File(outputDir, "transcript.txt")
            file.parentFile?.mkdirs()
            file.writeText(transcript.fullText)
            AppResult.Success(file.absolutePath)
        } catch (e: Exception) {
            AppResult.Error(AppError.FileError.WriteFailed(
                "$outputDir/transcript.txt", e.message ?: "Write failed"
            ))
        }
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/repository/cloudrepositoryimpl.kt

```kt
package com.voicenote.auto.data.repository

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.CloudProvider
import com.voicenote.auto.domain.repository.CloudRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CloudRepositoryImpl @Inject constructor() : CloudRepository {

    override suspend fun isAuthenticated(provider: String): Boolean = false

    override suspend fun authenticate(provider: String): AppResult<Unit> =
        AppResult.Error(AppError.CloudError.AuthFailed(provider))

    override suspend fun uploadFile(localPath: String, remotePath: String): AppResult<String> =
        AppResult.Error(AppError.CloudError.UploadFailed("none", "Not implemented"))

    override suspend fun uploadFolder(localDir: String, remoteDir: String): AppResult<Unit> =
        AppResult.Error(AppError.CloudError.UploadFailed("none", "Not implemented"))

    override suspend fun remotePathExists(remotePath: String): AppResult<Boolean> =
        AppResult.Success(false)

    override fun getAvailableProviders(): List<CloudProvider> = listOf(
        CloudProvider("baidu", "百度网盘", "☁️", false),
        CloudProvider("onedrive", "OneDrive", "💠", false),
        CloudProvider("nutstore", "坚果云", "🌰", false),
        CloudProvider("webdav", "WebDAV", "🔗", false)
    )

    override fun getConfiguredProvider(): CloudProvider? = null

    override suspend fun disconnect(provider: String): AppResult<Unit> =
        AppResult.Success(Unit)
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/data/repository/taskrepositoryimpl.kt

```kt
package com.voicenote.auto.data.repository

import com.voicenote.auto.core.config.AppConfig
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.data.local.db.dao.ProcessingTaskDao
import com.voicenote.auto.data.local.db.entity.toDomain
import com.voicenote.auto.data.local.db.entity.toEntity
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val taskDao: ProcessingTaskDao
) : TaskRepository {

    override fun observeAllTasks(): Flow<List<ProcessingTask>> =
        taskDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeByStatus(status: TaskStatus): Flow<List<ProcessingTask>> =
        taskDao.observeByStatus(status.name).map { list -> list.map { it.toDomain() } }

    override fun observeTask(taskId: String): Flow<ProcessingTask?> =
        taskDao.observeById(taskId).map { it?.toDomain() }

    override suspend fun getTask(taskId: String): AppResult<ProcessingTask> = try {
        val entity = taskDao.getById(taskId)
        if (entity != null) AppResult.Success(entity.toDomain())
        else AppResult.Error(AppError.FileError.NotFound("Task: $taskId"))
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "DB error", e))
    }

    override suspend fun getTaskByHash(hash: String): AppResult<ProcessingTask?> = try {
        val entity = taskDao.getByHash(hash)
        AppResult.Success(entity?.toDomain())
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "DB error", e))
    }

    override suspend fun createTask(task: ProcessingTask): AppResult<ProcessingTask> = try {
        taskDao.insert(task.toEntity())
        VLog.i("TaskRepo") { "Task created: ${task.id}" }
        AppResult.Success(task)
    } catch (e: Exception) {
        VLog.e("TaskRepo") { "Failed to create task: ${e.message}" }
        AppResult.Error(AppError.UnknownError(e.message ?: "Insert failed", e))
    }

    override suspend fun updateTask(task: ProcessingTask): AppResult<ProcessingTask> = try {
        taskDao.update(task.toEntity())
        AppResult.Success(task)
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "Update failed", e))
    }

    override suspend fun transitionStatus(
        taskId: String,
        newStatus: TaskStatus,
        error: String?
    ): AppResult<ProcessingTask> = try {
        val entity = taskDao.getById(taskId) ?: return AppResult.Error(
            AppError.FileError.NotFound("Task: $taskId")
        )
        val updated = entity.copy(
            status = newStatus.name,
            updatedAt = System.currentTimeMillis(),
            errorMsg = error
        )
        taskDao.update(updated)
        VLog.d("TaskRepo") { "Task $taskId: ${entity.status} → ${newStatus.name}" }
        AppResult.Success(updated.toDomain())
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "Transition failed", e))
    }

    override suspend fun markFailed(taskId: String, error: String): AppResult<ProcessingTask> =
        transitionStatus(taskId, TaskStatus.FAILED, error)

    override suspend fun retryTask(taskId: String): AppResult<ProcessingTask> = try {
        val entity = taskDao.getById(taskId) ?: return AppResult.Error(
            AppError.FileError.NotFound("Task: $taskId")
        )
        val domain = entity.toDomain()
        val retry = domain.forRetry() ?: return AppResult.Error(
            AppError.UnknownError("Task cannot be retried (max retries reached)")
        )
        taskDao.update(retry.toEntity())
        VLog.i("TaskRepo") { "Task $taskId: retry #${retry.retryCount}" }
        AppResult.Success(retry)
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "Retry failed", e))
    }

    override suspend fun deleteTask(taskId: String): AppResult<Unit> = try {
        taskDao.deleteById(taskId)
        VLog.i("TaskRepo") { "Task deleted: $taskId" }
        AppResult.Success(Unit)
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "Delete failed", e))
    }

    override suspend fun getActiveTasks(): AppResult<List<ProcessingTask>> = try {
        AppResult.Success(taskDao.getActiveTasks().map { it.toDomain() })
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "Query failed", e))
    }

    override suspend fun getRetryableTasks(): AppResult<List<ProcessingTask>> = try {
        AppResult.Success(taskDao.getRetryableTasks().map { it.toDomain() })
    } catch (e: Exception) {
        AppResult.Error(AppError.UnknownError(e.message ?: "Query failed", e))
    }

    override suspend fun countByStatus(): Map<TaskStatus, Int> = try {
        taskDao.countByStatus().associate { TaskStatus.valueOf(it.status) to it.count }
    } catch (e: Exception) {
        emptyMap()
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/framework/stt/sttengine.kt

```kt
package com.voicenote.auto.framework.stt

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.SttConfig
import com.voicenote.auto.domain.model.Transcript

/**
 * STT engine abstraction.
 * Each engine (Whisper, Xfyun, Tongyi) implements this interface.
 *
 * Engines are registered via [SttEngineRegistry] and selected by [com.voicenote.auto.domain.model.SttEngineType].
 */
interface SttEngine {

    /** Engine identifier */
    val engineType: com.voicenote.auto.domain.model.SttEngineType

    /** Human-readable name */
    val displayName: String

    /** Check if this engine is currently available */
    suspend fun isAvailable(): Boolean

    /** Transcribe an audio file */
    suspend fun transcribe(audioPath: String, config: SttConfig): AppResult<Transcript>

    /** Get estimated accuracy for a given audio file (quick check, may return null) */
    suspend fun estimateAccuracy(audioPath: String): Float?
}

/**
 * Registry for STT engines.
 * Allows dynamic registration and lookup of engines.
 */
class SttEngineRegistry {

    private val engines = mutableMapOf<com.voicenote.auto.domain.model.SttEngineType, SttEngine>()

    fun register(engine: SttEngine) {
        engines[engine.engineType] = engine
    }

    fun get(type: com.voicenote.auto.domain.model.SttEngineType): SttEngine? =
        engines[type]

    fun getAll(): List<SttEngine> = engines.values.toList()

    fun getAvailable(): List<SttEngine> = engines.values.filter { runCatching { it.isAvailable() }.getOrDefault(false) }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/framework/stt/whisperengine.kt

```kt
package com.voicenote.auto.framework.stt

import com.voicenote.auto.core.config.AppConfig
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.Segment
import com.voicenote.auto.domain.model.Speaker
import com.voicenote.auto.domain.model.SttConfig
import com.voicenote.auto.domain.model.SttEngineType
import com.voicenote.auto.domain.model.Transcript
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local Whisper STT engine.
 *
 * TODO: Integrate whisper.cpp NDK for real on-device inference.
 * Currently returns simulated results for development and testing.
 */
@Singleton
class WhisperEngine @Inject constructor() : SttEngine {

    override val engineType = SttEngineType.LOCAL
    override val displayName = "本地 Whisper"

    override suspend fun isAvailable(): Boolean = true

    override suspend fun transcribe(audioPath: String, config: SttConfig): AppResult<Transcript> {
        val file = File(audioPath)
        if (!file.exists()) {
            return AppResult.Error(AppError.FileError.NotFound(audioPath))
        }

        VLog.i("Whisper") { "Starting local transcription: ${file.name} (${file.length()} bytes)" }
        val startTime = System.currentTimeMillis()

        // TODO: Replace with real whisper.cpp NDK call
        // Simulated transcription for development
        val simulatedText = generateSimulatedTranscript(audioPath)
        val segments = buildSimulatedSegments(simulatedText)

        val elapsed = System.currentTimeMillis() - startTime
        VLog.timing("Whisper", "Local transcription", elapsed)

        return AppResult.Success(
            Transcript(
                id = UUID.randomUUID().toString(),
                taskId = "",
                engine = engineType.name,
                fullText = simulatedText,
                segments = segments,
                speakers = if (config.enableDiarization) listOf(
                    Speaker(id = "spk1", label = "说话人1"),
                    Speaker(id = "spk2", label = "说话人2")
                ) else null,
                estimatedAccuracy = 0.90f
            )
        )
    }

    override suspend fun estimateAccuracy(audioPath: String): Float? = 0.90f

    private fun generateSimulatedTranscript(audioPath: String): String {
        // TODO: Replace with real whisper.cpp output
        val fileName = File(audioPath).nameWithoutExtension.lowercase()
        return when {
            fileName.contains("meeting") || fileName.contains("会议") ->
                "今天我们召开Q2规划会议。首先回顾上季度的业绩，整体完成率达到95%。接下来讨论本季度的重点方向。产品方面，我们需要在五月底前完成2.0版本的发布。技术方面，微服务架构的迁移需要加快推进。资源分配上，建议增加两名前端工程师。最后，各部门需要在周五前提交详细计划。"
            fileName.contains("study") || fileName.contains("学习") || fileName.contains("笔记") ->
                "今天学习线性代数第三章矩阵运算。首先讲矩阵加法，两个同阶矩阵对应元素相加。然后是矩阵乘法，注意不满足交换律。转置矩阵的性质：(AB)转置等于B转置乘A转置。单位矩阵在乘法中相当于1的作用。逆矩阵存在的充要条件是行列式不为零。"
            fileName.contains("interview") || fileName.contains("采访") || fileName.contains("访谈") ->
                "请问您当时是怎么想到这个创意的？其实这个想法来源于一次偶然的旅行经历。在那个小镇上，我看到了一种完全不同的生活方式。您觉得这次经历对您后来的创业有什么影响？影响非常大，它让我意识到用户体验的核心不是功能，而是情感连接。"
            else ->
                "这是一段录音的转写内容。包含了多个要点和讨论。需要进一步分析和整理。这段录音主要涉及一些想法和计划。"
        }
    }

    private fun buildSimulatedSegments(text: String): List<Segment> {
        val sentences = text.split("(?<=。|？|！)".toRegex()).filter { it.isNotBlank() }
        return sentences.mapIndexed { index, sentence ->
            Segment(
                index = index,
                text = sentence.trim(),
                startTimeMs = index * 3000L,
                endTimeMs = (index + 1) * 3000L,
                speakerId = if (index % 2 == 0) "spk1" else "spk2"
            )
        }
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/framework/stt/xfyunengine.kt

```kt
package com.voicenote.auto.framework.stt

import com.voicenote.auto.core.config.AppConfig
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.Segment
import com.voicenote.auto.domain.model.SttConfig
import com.voicenote.auto.domain.model.SttEngineType
import com.voicenote.auto.domain.model.Transcript
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Xfyun (iFLYTEK) cloud STT engine.
 *
 * Uses Xfyun WebAPI for file transcription.
 * API docs: https://www.xfyun.cn/doc/asr/lfasr/API.html
 */
@Singleton
class XfyunEngine @Inject constructor(
    private val appConfig: AppConfig,
    private val okHttpClient: OkHttpClient
) : SttEngine {

    override val engineType = SttEngineType.XFYUN
    override val displayName = "讯飞语音"

    override suspend fun isAvailable(): Boolean {
        return appConfig.xfyunAppId.isNotEmpty() && appConfig.xfyunApiKey.isNotEmpty()
    }

    override suspend fun transcribe(audioPath: String, config: SttConfig): AppResult<Transcript> {
        if (!isAvailable()) {
            return AppResult.Error(AppError.SttError.EngineUnavailable(
                displayName, "未配置讯飞 API Key"
            ))
        }

        val file = File(audioPath)
        if (!file.exists()) {
            return AppResult.Error(AppError.FileError.NotFound(audioPath))
        }

        VLog.i("Xfyun") { "Starting cloud transcription: ${file.name}" }
        val startTime = System.currentTimeMillis()

        return try {
            withContext(Dispatchers.IO) {
                // Step 1: Upload file
                val uploadResult = uploadFile(file)
                if (!uploadResult.optBoolean("ok", false)) {
                    return@withContext AppResult.Error<Transcript>(
                        AppError.SttError.TranscriptionFailed(displayName, uploadResult.optString("failed", "Upload failed"))
                    )
                }
                val orderId = uploadResult.optString("data", "")

                // Step 2: Poll for result
                val result = pollResult(orderId)

                val elapsed = System.currentTimeMillis() - startTime
                VLog.timing("Xfyun", "Cloud transcription", elapsed)

                AppResult.Success(
                    Transcript(
                        id = java.util.UUID.randomUUID().toString(),
                        taskId = "",
                        engine = engineType.name,
                        fullText = result,
                        segments = parseSegments(result),
                        speakers = null,
                        estimatedAccuracy = 0.95f
                    )
                )
            }
        } catch (e: Exception) {
            VLog.e("Xfyun") { "Transcription failed: ${e.message}" }
            AppResult.Error(AppError.SttError.TranscriptionFailed(displayName, e.message ?: "Unknown"))
        }
    }

    override suspend fun estimateAccuracy(audioPath: String): Float? = 0.95f

    private fun uploadFile(file: File): JSONObject {
        val ts = System.currentTimeMillis() / 1000
        val signa = generateSigna(ts)

        val requestBody = file.readBytes().toRequestBody("application/octet-stream".toMediaType())

        val url = buildString {
            append("$BASE_URL/upapi")
            append("?appId=${appConfig.xfyunAppId}")
            append("&signa=${URLEncoder.encode(signa, "UTF-8")}")
            append("&ts=$ts")
            append("&fileName=${URLEncoder.encode(file.name, "UTF-8")}")
            append("&fileSize=${file.length()}")
        }

        val request = Request.Builder().url(url).post(requestBody).build()
        val response = okHttpClient.newCall(request).execute()
        val body = response.body?.string() ?: """{"ok":false,"failed":"Empty response"}"""
        return JSONObject(body)
    }

    private fun pollResult(orderId: String): String {
        val ts = System.currentTimeMillis() / 1000
        val signa = generateSigna(ts)

        var attempts = 0
        val maxAttempts = 60  // 5 min max (5s interval)

        while (attempts < maxAttempts) {
            val url = buildString {
                append("$BASE_URL/getResult")
                append("?appId=${appConfig.xfyunAppId}")
                append("&signa=${URLEncoder.encode(signa, "UTF-8")}")
                append("&ts=$ts")
                append("&orderId=$orderId")
            }

            val request = Request.Builder().url(url).get().build()
            val response = okHttpClient.newCall(request).execute()
            val body = response.body?.string() ?: continue
            val json = JSONObject(body)

            val status = json.optInt("status", -1)
            when (status) {
                4 -> { // Completed
                    val data = json.optString("data", "")
                    return parseXfyunResult(data)
                }
                3 -> { // Processing
                    Thread.sleep(5000)
                    attempts++
                    continue
                }
                else -> {
                    if (status == -1) continue
                    throw Exception("Xfyun error: status=$status, msg=${json.optString("failed")}")
                }
            }
        }
        throw Exception("Xfyun polling timeout")
    }

    private fun generateSigna(ts: Long): String {
        val md5 = MessageDigest.getInstance("MD5")
        val base = "${appConfig.xfyunAppId}${ts}"
        val md5Hex = md5.digest(base.toByteArray()).joinToString("") { "%02x".format(it) }

        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(appConfig.xfyunApiKey.toByteArray(), "HmacSHA1"))
        val hmac = mac.doFinal(md5Hex.toByteArray())

        return Base64.getEncoder().encodeToString(hmac)
    }

    private fun parseXfyunResult(data: String): String {
        return try {
            val results = JSONObject(data).optJSONArray("lfasrResult")
                ?: return data
            val sb = StringBuilder()
            for (i in 0 until results.length()) {
                val item = results.getJSONObject(i)
                sb.append(item.optString("onebest", ""))
            }
            sb.toString()
        } catch (e: Exception) {
            VLog.w("Xfyun") { "Parse result fallback: ${e.message}" }
            data
        }
    }

    private fun parseSegments(text: String): List<Segment> {
        val sentences = text.split("(?<=。|？|！)".toRegex()).filter { it.isNotBlank() }
        return sentences.mapIndexed { index, sentence ->
            Segment(
                index = index,
                text = sentence.trim(),
                startTimeMs = index * 3000L,
                endTimeMs = (index + 1) * 3000L
            )
        }
    }

    companion object {
        private const val BASE_URL = "https://raasr.xfyun.cn/v2/api"
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/framework/stt/tongyiengine.kt

```kt
package com.voicenote.auto.framework.stt

import com.voicenote.auto.core.config.AppConfig
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.Segment
import com.voicenote.auto.domain.model.SttConfig
import com.voicenote.auto.domain.model.SttEngineType
import com.voicenote.auto.domain.model.Transcript
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tongyi Tingwu (通义听悟) cloud STT engine.
 *
 * Uses Alibaba Cloud Tongyi Tingwu API.
 * API docs: https://tingwu.aliyun.com/document
 */
@Singleton
class TongyiEngine @Inject constructor(
    private val appConfig: AppConfig,
    private val okHttpClient: OkHttpClient
) : SttEngine {

    override val engineType = SttEngineType.TONGYI
    override val displayName = "通义听悟"

    override suspend fun isAvailable(): Boolean = appConfig.tongyiToken.isNotEmpty()

    override suspend fun transcribe(audioPath: String, config: SttConfig): AppResult<Transcript> {
        if (!isAvailable()) {
            return AppResult.Error(AppError.SttError.EngineUnavailable(
                displayName, "未配置通义听悟 Token"
            ))
        }

        val file = File(audioPath)
        if (!file.exists()) {
            return AppResult.Error(AppError.FileError.NotFound(audioPath))
        }

        VLog.i("Tongyi") { "Starting cloud transcription: ${file.name}" }
        val startTime = System.currentTimeMillis()

        return try {
            withContext(Dispatchers.IO) {
                // Step 1: Create transcription task
                val taskId = createTask(file)
                VLog.d("Tongyi") { "Task created: $taskId" }

                // Step 2: Poll for result
                val resultText = pollTask(taskId)

                val elapsed = System.currentTimeMillis() - startTime
                VLog.timing("Tongyi", "Cloud transcription", elapsed)

                AppResult.Success(
                    Transcript(
                        id = UUID.randomUUID().toString(),
                        taskId = "",
                        engine = engineType.name,
                        fullText = resultText,
                        segments = parseSegments(resultText),
                        speakers = null,
                        estimatedAccuracy = 0.93f
                    )
                )
            }
        } catch (e: Exception) {
            VLog.e("Tongyi") { "Transcription failed: ${e.message}" }
            AppResult.Error(AppError.SttError.TranscriptionFailed(displayName, e.message ?: "Unknown"))
        }
    }

    override suspend fun estimateAccuracy(audioPath: String): Float? = 0.93f

    private fun createTask(file: File): String {
        val jsonBody = JSONObject().apply {
            put("input", JSONObject().apply {
                put("source", JSONObject().apply {
                    put("fileUrl", "") // TODO: Upload file to OSS first
                    put("fileType", getFileType(file.name))
                })
            })
            put("parameters", JSONObject().apply {
                put("format", getFileFormat(file.name))
            })
        }

        val requestBody = jsonBody.toString()
            .toRequestBody okhttp3.MediaType.Companion.toMediaType("application/json")

        val request = Request.Builder()
            .url("$BASE_URL/openapi/tingwu/create-task")
            .addHeader("Authorization", "Bearer ${appConfig.tongyiToken}")
            .addHeader("Content-Type", "application/json")
            .post(requestBody)
            .build()

        val response = okHttpClient.newCall(request).execute()
        val body = response.body?.string() ?: throw Exception("Empty response")
        val json = JSONObject(body)

        if (json.optString("code") != "200") {
            throw Exception("Tongyi create task failed: ${json.optString("message")}")
        }

        return json.getJSONObject("data").optString("taskId", "")
    }

    private fun pollTask(taskId: String): String {
        var attempts = 0
        val maxAttempts = 60

        while (attempts < maxAttempts) {
            val request = Request.Builder()
                .url("$BASE_URL/openapi/tingwu/query-task?taskId=$taskId")
                .addHeader("Authorization", "Bearer ${appConfig.tongyiToken}")
                .get()
                .build()

            val response = okHttpClient.newCall(request).execute()
            val body = response.body?.string() ?: continue
            val json = JSONObject(body)

            val taskStatus = json.optJSONObject("data")?.optString("taskStatus") ?: "unknown"

            when (taskStatus) {
                "SUCCEEDED" -> {
                    val results = json.optJSONObject("data")?.optJSONObject("results")
                    return results?.optString("transcript", "") ?: ""
                }
                "FAILED" -> {
                    throw Exception("Tongyi task failed: $json")
                }
                else -> {
                    Thread.sleep(5000)
                    attempts++
                }
            }
        }
        throw Exception("Tongyi polling timeout")
    }

    private fun getFileType(fileName: String): String = when {
        fileName.endsWith(".mp3", true) -> "mp3"
        fileName.endsWith(".wav", true) -> "wav"
        fileName.endsWith(".m4a", true) -> "m4a"
        fileName.endsWith(".aac", true) -> "aac"
        fileName.endsWith(".flac", true) -> "flac"
        fileName.endsWith(".ogg", true) -> "ogg"
        else -> "wav"
    }

    private fun getFileFormat(fileName: String): String = getFileType(fileName)

    private fun parseSegments(text: String): List<Segment> {
        val sentences = text.split("(?<=。|？|！)".toRegex()).filter { it.isNotBlank() }
        return sentences.mapIndexed { index, sentence ->
            Segment(
                index = index,
                text = sentence.trim(),
                startTimeMs = index * 3000L,
                endTimeMs = (index + 1) * 3000L
            )
        }
    }

    companion object {
        private const val BASE_URL = "https://tingwu.aliyuncs.com"
    }
}

private fun String.toRequestBody(mediaType: okhttp3.MediaType) =
    okhttp3.RequestBody.Companion.create(mediaType, this.toByteArray())

```

---

## FILE: app/src/main/java/com/voicenote/auto/framework/docgen/documentgenerator.kt

```kt
package com.voicenote.auto.framework.docgen

import com.voicenote.auto.domain.model.AppResult
import com.voicenote.auto.domain.model.ClassifyResult
import com.voicenote.auto.domain.model.DocFormat
import com.voicenote.auto.domain.model.GeneratedDoc
import com.voicenote.auto.domain.model.Transcript

/**
 * Document generator abstraction.
 * Each format (Word, XMind, Anki, etc.) implements this interface.
 */
interface DocumentGenerator {

    /** Document format this generator handles */
    val format: DocFormat

    /** Generate a document from transcript and classification data */
    suspend fun generate(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<GeneratedDoc>

    /** Check if this generator supports the given category */
    fun supportsCategory(category: com.voicenote.auto.domain.model.Category): Boolean = true
}

/**
 * Registry for document generators.
 */
class DocGeneratorRegistry {

    private val generators = mutableMapOf<DocFormat, DocumentGenerator>()

    fun register(generator: DocumentGenerator) {
        generators[generator.format] = generator
    }

    fun get(format: DocFormat): DocumentGenerator? = generators[format]

    fun getAll(): List<DocumentGenerator> = generators.values.toList()

    fun getForCategory(category: com.voicenote.auto.domain.model.Category): List<DocumentGenerator> =
        generators.values.filter { it.supportsCategory(category) }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/framework/docgen/wordgenerator.kt

```kt
package com.voicenote.auto.framework.docgen

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.*
import org.apache.poi.xwpf.usermodel.*
import org.apache.poi.util.Units
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WordGenerator @Inject constructor() : DocumentGenerator {

    override val format = DocFormat.WORD

    override suspend fun generate(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<GeneratedDoc> = try {
        val fileName = "${classifyResult.coreTopic.sanitize()}.docx"
        val filePath = File(outputDir, fileName)

        File(outputDir).mkdirs()

        val doc = XWPFDocument()

        // Page setup
        val pageMargin = 1440 // 1 inch = 1440 twips
        doc.document.body.sectPr?.let { sectPr ->
            val pgMar = sectPr.addNewPgMar()
            pgMar.left = (2.54 * 1440 / 2.54).toInt()
            pgMar.right = (3.17 * 1440 / 2.54).toInt()
            pgMar.top = (2.54 * 1440 / 2.54).toInt()
            pgMar.bottom = (2.54 * 1440 / 2.54).toInt()
        }

        // Header
        val header = doc.createHeaderFooterPolicy().createHeader(XWPFHeaderFooterPolicy.DEFAULT)
        header.createParagraph().apply {
            alignment = ParagraphAlignment.RIGHT
            createRun().apply {
                setText("VoiceNote-Auto | ${classifyResult.category.displayName} | ${transcript.createdAt}")
                fontSize = 9
                color = "999999"
            }
        }

        // Footer
        val footer = doc.createHeaderFooterPolicy().createFooter(XWPFHeaderFooterPolicy.DEFAULT)
        footer.createParagraph().apply {
            alignment = ParagraphAlignment.CENTER
            createRun().apply {
                setText("第 1 页")
                fontSize = 9
                color = "999999"
            }
        }

        // Title
        doc.createParagraph().apply {
            alignment = ParagraphAlignment.CENTER
            spacingAfter = 200
            createRun().apply {
                setText(getTitle(classifyResult))
                bold = true
                fontSize = 16
                fontFamily = "微软雅黑"
            }
        }

        // Divider line
        doc.createParagraph().apply {
            spacingAfter = 200
            createRun().apply {
                setText("─".repeat(40))
                color = "CCCCCC"
            }
        }

        // Meta info
        addMetaInfo(doc, transcript, classifyResult)

        // Content based on category template
        when (classifyResult.category) {
            Category.MEETING -> addMeetingTemplate(doc, transcript)
            Category.STUDY -> addStudyTemplate(doc, transcript)
            Category.INTERVIEW -> addInterviewTemplate(doc, transcript)
            Category.INSPIRATION -> addInspirationTemplate(doc, transcript)
            Category.OTHER -> addGenericTemplate(doc, transcript)
        }

        // Write file
        FileOutputStream(filePath).use { doc.write(it) }
        doc.close()

        VLog.i("WordGen") { "Generated: $filePath (${filePath.length()} bytes)" }
        AppResult.Success(
            GeneratedDoc(
                id = UUID.randomUUID().toString(),
                taskId = transcript.taskId,
                docType = format,
                filePath = filePath.absolutePath,
                fileSize = filePath.length()
            )
        )
    } catch (e: Exception) {
        VLog.e("WordGen") { "Generation failed: ${e.message}" }
        AppResult.Error(AppError.DocGenError.GenerationFailed("docx", e.message ?: "Unknown"))
    }

    private fun getTitle(classifyResult: ClassifyResult): String = when (classifyResult.category) {
        Category.MEETING -> "📋 会议纪要"
        Category.STUDY -> "📚 学习笔记"
        Category.INTERVIEW -> "🎤 采访记录"
        Category.INSPIRATION -> "💡 灵感记录"
        Category.OTHER -> "📝 记录"
    }

    private fun addMetaInfo(doc: XWPFDocument, transcript: Transcript, classifyResult: ClassifyResult) {
        val metaPara = doc.createParagraph()
        metaPara.spacingAfter = 100
        with(metaPara.createRun()) {
            setText("📌 主题：${classifyResult.coreTopic}    📅 日期：${transcript.createdAt}    ⏱ 引擎：${transcript.engine}")
            fontSize = 10
            color = "666666"
        }
    }

    private fun addMeetingTemplate(doc: XWPFDocument, transcript: Transcript) {
        addSection(doc, "一、会议背景", transcript.fullText.take(200))
        addSection(doc, "二、讨论要点", formatAsList(transcript))
        addSection(doc, "三、决议事项", "（请根据录音内容补充）")
        addSection(doc, "四、待办事项", "☐ _______________ — 负责人: _______")
    }

    private fun addStudyTemplate(doc: XWPFDocument, transcript: Transcript) {
        addSection(doc, "一、核心知识点", formatAsList(transcript))
        addSection(doc, "二、重点公式/概念", "（请根据录音内容补充）")
        addSection(doc, "三、学习总结", transcript.fullText.take(300))
    }

    private fun addInterviewTemplate(doc: XWPFDocument, transcript: Transcript) {
        addSection(doc, "采访内容", transcript.fullText)
        addSection(doc, "💡 关键洞察", "1. （请根据录音内容提取）")
    }

    private fun addInspirationTemplate(doc: XWPFDocument, transcript: Transcript) {
        addSection(doc, "灵感内容", transcript.fullText)
        addSection(doc, "🔗 可能关联", "（请根据录音内容补充）")
    }

    private fun addGenericTemplate(doc: XWPFDocument, transcript: Transcript) {
        addSection(doc, "内容", transcript.fullText)
    }

    private fun addSection(doc: XWPFDocument, title: String, content: String) {
        // Section title
        doc.createParagraph().apply {
            spacingBefore = 200
            spacingAfter = 100
            createRun().apply {
                setText(title)
                bold = true
                fontSize = 14
                fontFamily = "微软雅黑"
            }
        }

        // Section content
        val lines = content.split("\n")
        for (line in lines) {
            doc.createParagraph().apply {
                spacingAfter = 80
                val trimmed = line.trim()
                if (trimmed.isEmpty()) return@apply

                val isListItem = trimmed.matches(Regex("^[\\d一二三四五六七八九十]+[.、．].*"))
                if (isListItem) {
                    createRun().apply {
                        setText("  $trimmed")
                        fontSize = 12
                        fontFamily = "微软雅黑"
                    }
                } else {
                    createRun().apply {
                        setText(trimmed)
                        fontSize = 12
                        fontFamily = "微软雅黑"
                    }
                }
            }
        }
    }

    private fun formatAsList(transcript: Transcript): String {
        val sentences = transcript.fullText.split("(?<=。|？|！)".toRegex())
            .filter { it.isNotBlank() }
            .take(10)
        return sentences.mapIndexed { i, s -> "${i + 1}. ${s.trim()}" }.joinToString("\n")
    }

    private fun String.sanitize(): String = replace(Regex("[/\\\\:*?\"<>|]"), "_").trim()
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/framework/docgen/xmindgenerator.kt

```kt
package com.voicenote.auto.framework.docgen

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class XmindGenerator @Inject constructor() : DocumentGenerator {

    override val format = DocFormat.XMIND

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    override suspend fun generate(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<GeneratedDoc> = try {
        val fileName = "${classifyResult.coreTopic.sanitize()}.xmind"
        val filePath = File(outputDir, fileName)
        File(outputDir).mkdirs()

        val structure = buildStructure(transcript, classifyResult)
        val xmindContent = json.encodeToString(structure)

        // XMind format: ZIP containing content.json and metadata.json
        ZipOutputStream(FileOutputStream(filePath)).use { zos ->
            zos.putNextEntry(ZipEntry("content.json"))
            zos.write(xmindContent.toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("metadata.json"))
            zos.write("""{"creator":{"name":"VoiceNote-Auto","version":"1.0"}}""".toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write("""{"file-entries":{"content.json":{},"metadata.json":{}}}""".toByteArray())
            zos.closeEntry()
        }

        VLog.i("XMindGen") { "Generated: $filePath (${filePath.length()} bytes)" }
        AppResult.Success(
            GeneratedDoc(
                id = UUID.randomUUID().toString(),
                taskId = transcript.taskId,
                docType = format,
                filePath = filePath.absolutePath,
                fileSize = filePath.length()
            )
        )
    } catch (e: Exception) {
        VLog.e("XMindGen") { "Generation failed: ${e.message}" }
        AppResult.Error(AppError.DocGenError.GenerationFailed("xmind", e.message ?: "Unknown"))
    }

    private fun buildStructure(transcript: Transcript, classifyResult: ClassifyResult): XMindSheet {
        val sentences = transcript.fullText.split("(?<=。|？|！)".toRegex())
            .filter { it.isNotBlank() }

        // Group sentences into 3-7 main branches
        val groupSize = maxOf(1, sentences.size / 5)
        val groups = sentences.chunked(groupSize)

        val children = groups.mapIndexed { index, group ->
            XMindNode(
                id = "branch_${index + 1}",
                title = extractBranchTitle(group.first(), index),
                children = group.take(5).mapIndexed { subIndex, sentence ->
                    XMindNode(
                        id = "sub_${index}_${subIndex}",
                        title = sentence.trim().take(50)
                    )
                }
            )
        }

        return XMindSheet(
            id = "sheet_1",
            title = classifyResult.coreTopic,
            rootTopic = XMindNode(
                id = "root",
                title = classifyResult.coreTopic,
                children = children
            )
        )
    }

    private fun extractBranchTitle(firstSentence: String, index: Int): String {
        val keywords = when (index) {
            0 -> listOf("背景", "概述", "引言")
            1 -> listOf("要点", "核心", "主要")
            2 -> listOf("分析", "讨论", "详情")
            3 -> listOf("结论", "总结", "结果")
            else -> listOf("补充", "其他", "附加")
        }
        val keyword = keywords[index % keywords.size]
        return "${keyword}${index + 1}"
    }

    private fun String.sanitize(): String = replace(Regex("[/\\\\:*?\"<>|]"), "_").trim()
}

@Serializable
data class XMindSheet(
    val id: String,
    val title: String,
    val rootTopic: XMindNode
)

@Serializable
data class XMindNode(
    val id: String,
    val title: String,
    val children: List<XMindNode> = emptyList()
)

```

---

## FILE: app/src/main/java/com/voicenote/auto/framework/docgen/ankigenerator.kt

```kt
package com.voicenote.auto.framework.docgen

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.*
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnkiGenerator @Inject constructor() : DocumentGenerator {

    override val format = DocFormat.ANKI

    override fun supportsCategory(category: Category): Boolean = category == Category.STUDY

    override suspend fun generate(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<GeneratedDoc> = try {
        val fileName = "${classifyResult.coreTopic.sanitize()}_anki.csv"
        val filePath = File(outputDir, fileName)
        File(outputDir).mkdirs()

        // Generate CSV that Anki can import
        // Format: front;back;tags (semicolon-separated for Anki)
        val sentences = transcript.fullText.split("(?<=。|？|！)".toRegex())
            .filter { it.isNotBlank() }

        val cards = mutableListOf<String>()
        // Header
        cards.add("#separator:semicolon")
        cards.add("#html:false")
        cards.add("#tags column:3")

        for ((index, sentence) in sentences.withIndex()) {
            val trimmed = sentence.trim()
            if (trimmed.length < 5) continue
            // Create Q&A style card
            val question = "知识点${index + 1}：${trimmed.take(20)}..."
            val answer = trimmed
            val tags = classifyResult.coreTopic.replace(" ", "_")
            cards.add("$question;$answer;$tags")
        }

        filePath.writeText(cards.joinToString("\n"), Charsets.UTF_8)

        VLog.i("AnkiGen") { "Generated ${cards.size - 3} cards: $filePath" }
        AppResult.Success(
            GeneratedDoc(
                id = UUID.randomUUID().toString(),
                taskId = transcript.taskId,
                docType = format,
                filePath = filePath.absolutePath,
                fileSize = filePath.length()
            )
        )
    } catch (e: Exception) {
        VLog.e("AnkiGen") { "Generation failed: ${e.message}" }
        AppResult.Error(AppError.DocGenError.GenerationFailed("apkg", e.message ?: "Unknown"))
    }

    private fun String.sanitize(): String = replace(Regex("[/\\\\:*?\"<>|]"), "_").trim()
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/framework/docgen/todogenerator.kt

```kt
package com.voicenote.auto.framework.docgen

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.*
import org.apache.poi.xwpf.usermodel.*
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TodoGenerator @Inject constructor() : DocumentGenerator {

    override val format = DocFormat.TODO

    override fun supportsCategory(category: Category): Boolean = category == Category.MEETING

    override suspend fun generate(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<GeneratedDoc> = try {
        val fileName = "${classifyResult.coreTopic.sanitize()}_待办清单.docx"
        val filePath = File(outputDir, fileName)
        File(outputDir).mkdirs()

        val doc = XWPFDocument()

        // Title
        doc.createParagraph().apply {
            alignment = ParagraphAlignment.CENTER
            createRun().apply {
                setText("📋 待办清单 — ${classifyResult.coreTopic}")
                bold = true
                fontSize = 16
                fontFamily = "微软雅黑"
            }
        }

        // Divider
        doc.createParagraph().apply {
            createRun().apply { setText("─".repeat(40)); color = "CCCCCC" }
        }

        // Extract potential todo items from transcript
        val sentences = transcript.fullText.split("(?<=。|？|！)".toRegex())
            .filter { it.isNotBlank() }

        val todoKeywords = listOf("需要", "要", "必须", "应该", "计划", "安排", "完成", "推进", "提交", "确认", "负责", "跟进", "落实")
        val todos = sentences.filter { s -> todoKeywords.any { s.contains(it) } }
        val speakers = transcript.speakers?.map { it.label } ?: listOf("待指定")

        if (todos.isEmpty()) {
            doc.createParagraph().apply {
                createRun().apply {
                    setText("（未自动检测到待办事项，请根据录音内容手动添加）")
                    fontSize = 12; color = "999999"; fontFamily = "微软雅黑"
                }
            }
        } else {
            todos.forEachIndexed { index, todo ->
                val speaker = speakers.getOrNull(index % speakers.size) ?: "待指定"
                doc.createParagraph().apply {
                    spacingAfter = 120
                    createRun().apply {
                        setText("☐ ${todo.trim()}")
                        fontSize = 12; fontFamily = "微软雅黑"
                    }
                    createRun().apply {
                        setText("  — 负责人: $speaker")
                        fontSize = 10; color = "666666"; fontFamily = "微软雅黑"
                    }
                }
            }
        }

        // Blank lines for manual additions
        doc.createParagraph().apply {
            spacingBefore = 200
            createRun().apply { setText("手动添加："); bold = true; fontSize = 12; fontFamily = "微软雅黑" }
        }
        repeat(5) {
            doc.createParagraph().apply {
                createRun().apply { setText("☐ _______________  — 负责人: _______"); fontSize = 12; fontFamily = "微软雅黑" }
            }
        }

        FileOutputStream(filePath).use { doc.write(it) }
        doc.close()

        VLog.i("TodoGen") { "Generated: $filePath" }
        AppResult.Success(
            GeneratedDoc(
                id = UUID.randomUUID().toString(),
                taskId = transcript.taskId,
                docType = format,
                filePath = filePath.absolutePath,
                fileSize = filePath.length()
            )
        )
    } catch (e: Exception) {
        VLog.e("TodoGen") { "Generation failed: ${e.message}" }
        AppResult.Error(AppError.DocGenError.GenerationFailed("todo", e.message ?: "Unknown"))
    }

    private fun String.sanitize(): String = replace(Regex("[/\\\\:*?\"<>|]"), "_").trim()
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/framework/docgen/insightsummarygenerator.kt

```kt
package com.voicenote.auto.framework.docgen

import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.*
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InsightSummaryGenerator @Inject constructor() : DocumentGenerator {

    override val format = DocFormat.INSIGHT_SUMMARY

    override fun supportsCategory(category: Category): Boolean = category == Category.INTERVIEW

    override suspend fun generate(
        transcript: Transcript,
        classifyResult: ClassifyResult,
        outputDir: String
    ): AppResult<GeneratedDoc> = try {
        val fileName = "${classifyResult.coreTopic.sanitize()}_洞察摘要.md"
        val filePath = File(outputDir, fileName)
        File(outputDir).mkdirs()

        val sentences = transcript.fullText.split("(?<=。|？|！)".toRegex())
            .filter { it.isNotBlank() }

        val sb = StringBuilder()
        sb.appendLine("# 💡 关键洞察 — ${classifyResult.coreTopic}")
        sb.appendLine()
        sb.appendLine("> 自动生成于 VoiceNote-Auto | ${transcript.createdAt}")
        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine()

        // Extract insights (sentences with opinion/value keywords)
        val insightKeywords = listOf("关键", "重要", "核心", "根本", "发现", "意义", "影响", "启示", "本质", "实际上", "其实")
        val insights = sentences.filter { s -> insightKeywords.any { s.contains(it) } }

        if (insights.isNotEmpty()) {
            insights.forEachIndexed { index, insight ->
                sb.appendLine("${index + 1}. ${insight.trim()}")
            }
        } else {
            // Fallback: pick most substantial sentences
            sentences.sortedByDescending { it.length }.take(5).forEachIndexed { index, s ->
                sb.appendLine("${index + 1}. ${s.trim()}")
            }
        }

        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine()
        sb.appendLine("## 完整文本")
        sb.appendLine()
        sb.appendLine(transcript.fullText)

        filePath.writeText(sb.toString(), Charsets.UTF_8)

        VLog.i("InsightGen") { "Generated: $filePath" }
        AppResult.Success(
            GeneratedDoc(
                id = UUID.randomUUID().toString(),
                taskId = transcript.taskId,
                docType = format,
                filePath = filePath.absolutePath,
                fileSize = filePath.length()
            )
        )
    } catch (e: Exception) {
        VLog.e("InsightGen") { "Generation failed: ${e.message}" }
        AppResult.Error(AppError.DocGenError.GenerationFailed("md", e.message ?: "Unknown"))
    }

    private fun String.sanitize(): String = replace(Regex("[/\\\\:*?\"<>|]"), "_").trim()
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/framework/observer/audiofileobserver.kt

```kt
package com.voicenote.auto.framework.observer

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.AudioFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Audio file observer using MediaStore ContentObserver.
 *
 * Monitors the system media store for new audio files.
 * More reliable than FileObserver for broad directory monitoring.
 *
 * Also supports watching specific directories via [watchDirectory].
 */
@Singleton
class AudioFileObserver @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val handler = Handler(Looper.getMainLooper())
    private var contentObserver: ContentObserver? = null
    private val listeners = mutableListOf<(String) -> Unit>()

    /** Start observing media store for new audio files */
    fun startObserving() {
        if (contentObserver != null) {
            VLog.w("Observer") { "Already observing" }
            return
        }

        contentObserver = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                super.onChange(selfChange, uri)
                uri?.let { detectedUri ->
                    val path = resolvePath(detectedUri)
                    if (path != null && isSupportedAudio(path)) {
                        VLog.d("Observer") { "New audio detected: $path" }
                        listeners.forEach { it(path) }
                    }
                }
            }
        }

        context.contentResolver.registerContentObserver(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            true,
            contentObserver!!
        )

        VLog.i("Observer") { "Started observing media store" }
    }

    /** Stop observing */
    fun stopObserving() {
        contentObserver?.let {
            context.contentResolver.unregisterContentObserver(it)
            VLog.i("Observer") { "Stopped observing" }
        }
        contentObserver = null
    }

    /** Add listener for new audio file detection */
    fun addOnAudioDetectedListener(listener: (String) -> Unit) {
        listeners.add(listener)
    }

    /** Remove listener */
    fun removeOnAudioDetectedListener(listener: (String) -> Unit) {
        listeners.remove(listener)
    }

    private fun resolvePath(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(MediaStore.Audio.Media.DATA), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getString(0)
                    } else null
                }
        } catch (e: Exception) {
            VLog.e("Observer") { "Failed to resolve URI: $uri" }
            null
        }
    }

    private fun isSupportedAudio(path: String): Boolean {
        val ext = path.substringAfterLast('.', "").lowercase()
        return ext in AudioFormat.supportedExtensions
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/service/notificationhelper.kt

```kt
package com.voicenote.auto.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.voicenote.auto.R
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.presentation.main.MainActivity
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Centralized notification manager.
 *
 * Handles all app notifications with consistent styling.
 * Creates notification channels on init.
 */
@Singleton
class NotificationHelper @Inject constructor(
    private val context: Context
) {
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createChannels()
    }

    // ===== Foreground Service Notification =====

    fun buildForegroundNotification(): Notification {
        return NotificationCompat.Builder(context, CHANNEL_PROCESSING)
            .setContentTitle("VoiceNote 正在处理录音")
            .setContentText("请勿关闭应用")
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppPendingIntent())
            .build()
    }

    // ===== Processing Notifications =====

    fun notifyProcessingStarted(task: ProcessingTask) {
        val name = task.coreTopic.ifEmpty { "录音文件" }
        notify(
            id = task.id.hashCode(),
            channel = CHANNEL_PROCESSING,
            title = "正在处理：$name",
            text = statusText(task.status),
            priority = NotificationCompat.PRIORITY_LOW,
            ongoing = true
        )
    }

    fun notifyProcessingProgress(task: ProcessingTask) {
        val name = task.coreTopic.ifEmpty { "录音文件" }
        notify(
            id = task.id.hashCode(),
            channel = CHANNEL_PROCESSING,
            title = "正在处理：$name",
            text = statusText(task.status),
            priority = NotificationCompat.PRIORITY_LOW,
            ongoing = true
        )
    }

    fun notifyProcessingComplete(task: ProcessingTask) {
        val name = task.coreTopic.ifEmpty { "录音文件" }
        val category = task.category?.displayName ?: ""
        notify(
            id = task.id.hashCode(),
            channel = CHANNEL_RESULT,
            title = "处理完成：$name",
            text = "已归入「$category」",
            priority = NotificationCompat.PRIORITY_DEFAULT,
            ongoing = false,
            autoCancel = true
        )
    }

    fun notifyProcessingFailed(task: ProcessingTask) {
        val name = task.coreTopic.ifEmpty { "录音文件" }
        val action = if (task.canRetry) "点击重试" else "处理失败"
        notify(
            id = task.id.hashCode(),
            channel = CHANNEL_ERROR,
            title = "处理失败：$name",
            text = "${task.errorMsg ?: "未知错误"} — $action",
            priority = NotificationCompat.PRIORITY_HIGH,
            ongoing = false,
            autoCancel = true
        )
    }

    fun notifyClassifyNeedsConfirmation(task: ProcessingTask) {
        val name = task.coreTopic.ifEmpty { "录音文件" }
        notify(
            id = task.id.hashCode() + 1000,
            channel = CHANNEL_RESULT,
            title = "分类待确认：$name",
            text = "AI 分类不确定，请点击确认",
            priority = NotificationCompat.PRIORITY_DEFAULT,
            ongoing = false,
            autoCancel = true
        )
    }

    // ===== Helpers =====

    private fun notify(
        id: Int,
        channel: String,
        title: String,
        text: String,
        priority: Int,
        ongoing: Boolean = false,
        autoCancel: Boolean = false
    ) {
        val notification = NotificationCompat.Builder(context, channel)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(priority)
            .setOngoing(ongoing)
            .setAutoCancel(autoCancel)
            .setContentIntent(openAppPendingIntent())
            .build()

        notificationManager.notify(id, notification)
    }

    private fun openAppPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun statusText(status: TaskStatus): String = when (status) {
        TaskStatus.PENDING -> "等待处理"
        TaskStatus.TRANSCRIBING -> "正在转写文字"
        TaskStatus.CLASSIFYING -> "正在智能分类"
        TaskStatus.GENERATING -> "正在生成文档"
        TaskStatus.BACKING_UP -> "正在云端备份"
        TaskStatus.DONE -> "处理完成"
        TaskStatus.FAILED -> "处理失败"
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_PROCESSING,
                    "处理进度",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "录音处理进度通知"
                    setShowBadge(false)
                },
                NotificationChannel(
                    CHANNEL_RESULT,
                    "处理结果",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "录音处理完成通知"
                },
                NotificationChannel(
                    CHANNEL_ERROR,
                    "处理异常",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "录音处理失败通知"
                }
            )
            notificationManager.createNotificationChannels(channels)
        }
    }

    companion object {
        const val CHANNEL_PROCESSING = "voicenote_processing"
        const val CHANNEL_RESULT = "voicenote_result"
        const val CHANNEL_ERROR = "voicenote_error"
        const val FOREGROUND_NOTIFICATION_ID = 10001
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/service/audioprocessservice.kt

```kt
package com.voicenote.auto.service

import android.content.Intent
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.voicenote.auto.core.logging.VLog
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.usecase.ProcessAudioUseCase
import com.voicenote.auto.domain.repository.TaskRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Foreground service that orchestrates audio processing.
 *
 * Lifecycle:
 * 1. Start foreground with persistent notification
 * 2. Observe for pending tasks
 * 3. Process each task through the pipeline
 * 4. Stop self when no more tasks
 *
 * Survives app being backgrounded.
 * Recovers in-progress tasks on restart.
 */
@AndroidEntryPoint
class AudioProcessService : LifecycleService() {

    @Inject lateinit var processAudioUseCase: ProcessAudioUseCase
    @Inject lateinit var taskRepository: TaskRepository
    @Inject lateinit var notificationHelper: NotificationHelper

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing = _isProcessing.asStateFlow()

    private var processingJob: Job? = null
    private val activeTasks = mutableSetOf<String>()

    override fun onCreate() {
        super.onCreate()
        VLog.i("Service") { "AudioProcessService created" }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        VLog.d("Service") { "onStartCommand: action=${intent?.action}" }

        when (intent?.action) {
            ACTION_START -> startProcessing()
            ACTION_STOP -> stopProcessing()
            ACTION_RETRY -> {
                val taskId = intent.getStringExtra(EXTRA_TASK_ID)
                if (taskId != null) retryTask(taskId)
                else startProcessing()
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        processingJob?.cancel()
        VLog.i("Service") { "AudioProcessService destroyed" }
        super.onDestroy()
    }

    private fun startProcessing() {
        startForeground(
            NotificationHelper.FOREGROUND_NOTIFICATION_ID,
            notificationHelper.buildForegroundNotification()
        )
        _isProcessing.value = true

        // Recover any interrupted tasks first
        lifecycleScope.launch {
            VLog.i("Service") { "Recovering active tasks" }
            processAudioUseCase.recoverActiveTasks()
        }

        // Then observe for new tasks
        lifecycleScope.launch {
            taskRepository.observeByStatus(TaskStatus.PENDING).collect { tasks ->
                tasks.forEach { task ->
                    if (task.id !in activeTasks) {
                        processTask(task)
                    }
                }
            }
        }
    }

    private fun processTask(task: ProcessingTask) {
        if (task.id in activeTasks) return
        activeTasks.add(task.id)

        lifecycleScope.launch {
            VLog.i("Service") { "Processing task: ${task.id}" }
            notificationHelper.notifyProcessingStarted(task)

            val result = processAudioUseCase(task.id)
            activeTasks.remove(task.id)

            when (result) {
                is com.voicenote.auto.domain.model.AppResult.Success -> {
                    val finalTask = result.data
                    when (finalTask.status) {
                        TaskStatus.DONE -> notificationHelper.notifyProcessingComplete(finalTask)
                        TaskStatus.FAILED -> notificationHelper.notifyProcessingFailed(finalTask)
                        else -> {}
                    }
                    if (finalTask.needsConfirmation) {
                        notificationHelper.notifyClassifyNeedsConfirmation(finalTask)
                    }
                }
                is com.voicenote.auto.domain.model.AppResult.Error -> {
                    notificationHelper.notifyProcessingFailed(
                        task.copy(status = TaskStatus.FAILED, errorMsg = result.error.userMessage())
                    )
                }
                is com.voicenote.auto.domain.model.AppResult.Loading -> {}
            }

            // Stop service if no more active tasks
            if (activeTasks.isEmpty()) {
                stopSelf()
            }
        }
    }

    private fun retryTask(taskId: String) {
        lifecycleScope.launch {
            VLog.i("Service") { "Retrying task: $taskId" }
            processAudioUseCase.retry(taskId)
        }
    }

    private fun stopProcessing() {
        processingJob?.cancel()
        _isProcessing.value = false
        stopSelf()
        VLog.i("Service") { "Processing stopped" }
    }

    companion object {
        const val ACTION_START = "com.voicenote.auto.ACTION_START"
        const val ACTION_STOP = "com.voicenote.auto.ACTION_STOP"
        const val ACTION_RETRY = "com.voicenote.auto.ACTION_RETRY"
        const val EXTRA_TASK_ID = "task_id"
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/di/appmodule.kt

```kt
package com.voicenote.auto.di

import android.content.Context
import androidx.room.Room
import com.voicenote.auto.data.local.db.AppDatabase
import com.voicenote.auto.data.local.db.dao.GeneratedDocDao
import com.voicenote.auto.data.local.db.dao.ProcessingTaskDao
import com.voicenote.auto.data.local.db.dao.TranscriptDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideProcessingTaskDao(db: AppDatabase): ProcessingTaskDao =
        db.processingTaskDao()

    @Provides
    fun provideTranscriptDao(db: AppDatabase): TranscriptDao =
        db.transcriptDao()

    @Provides
    fun provideGeneratedDocDao(db: AppDatabase): GeneratedDocDao =
        db.generatedDocDao()
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/di/datamodule.kt

```kt
package com.voicenote.auto.di

import com.voicenote.auto.data.repository.AudioRepositoryImpl
import com.voicenote.auto.data.repository.SttRepositoryImpl
import com.voicenote.auto.data.repository.ClassificationRepositoryImpl
import com.voicenote.auto.data.repository.DocumentRepositoryImpl
import com.voicenote.auto.data.repository.CloudRepositoryImpl
import com.voicenote.auto.data.repository.TaskRepositoryImpl
import com.voicenote.auto.domain.repository.AudioRepository
import com.voicenote.auto.domain.repository.SttRepository
import com.voicenote.auto.domain.repository.ClassificationRepository
import com.voicenote.auto.domain.repository.DocumentRepository
import com.voicenote.auto.domain.repository.CloudRepository
import com.voicenote.auto.domain.repository.TaskRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindAudioRepository(impl: AudioRepositoryImpl): AudioRepository

    @Binds
    @Singleton
    abstract fun bindSttRepository(impl: SttRepositoryImpl): SttRepository

    @Binds
    @Singleton
    abstract fun bindClassificationRepository(impl: ClassificationRepositoryImpl): ClassificationRepository

    @Binds
    @Singleton
    abstract fun bindDocumentRepository(impl: DocumentRepositoryImpl): DocumentRepository

    @Binds
    @Singleton
    abstract fun bindCloudRepository(impl: CloudRepositoryImpl): CloudRepository

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: TaskRepositoryImpl): TaskRepository
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/di/frameworkmodule.kt

```kt
package com.voicenote.auto.di

import com.voicenote.auto.framework.stt.SttEngine
import com.voicenote.auto.framework.stt.SttEngineRegistry
import com.voicenote.auto.framework.stt.WhisperEngine
import com.voicenote.auto.framework.stt.XfyunEngine
import com.voicenote.auto.framework.stt.TongyiEngine
import com.voicenote.auto.framework.docgen.DocumentGenerator
import com.voicenote.auto.framework.docgen.DocGeneratorRegistry
import com.voicenote.auto.framework.docgen.WordGenerator
import com.voicenote.auto.framework.docgen.XmindGenerator
import com.voicenote.auto.framework.docgen.AnkiGenerator
import com.voicenote.auto.framework.docgen.TodoGenerator
import com.voicenote.auto.framework.docgen.InsightSummaryGenerator
import com.voicenote.auto.framework.docgen.ActionItemsGenerator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FrameworkModule {

    // ===== STT Engines =====

    @Provides
    @Singleton
    fun provideSttEngineRegistry(
        // All SttEngine implementations are collected via @IntoSet
        engines: Set<@JvmSuppressWildcards SttEngine>
    ): SttEngineRegistry {
        val registry = SttEngineRegistry()
        engines.forEach { registry.register(it) }
        return registry
    }

    // ===== Document Generators =====

    @Provides
    @Singleton
    fun provideDocGeneratorRegistry(
        generators: Set<@JvmSuppressWildcards DocumentGenerator>
    ): DocGeneratorRegistry {
        val registry = DocGeneratorRegistry()
        generators.forEach { registry.register(it) }
        return registry
    }
}

/**
 * Separate module for STT engine bindings.
 * Each engine is provided as a Set element for registry consumption.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class SttEngineModule {

    companion object {
        // Placeholder — each engine will have its own @Provides @IntoSet method
        // Example:
        // @Provides @IntoSet @Singleton
        // fun provideWhisperEngine(impl: WhisperEngine): SttEngine = impl
    }
}

/**
 * Separate module for document generator bindings.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DocGeneratorModule {

    companion object {
        // Placeholder — each generator will have its own @Provides @IntoSet method
        // Example:
        // @Provides @IntoSet @Singleton
        // fun provideWordGenerator(impl: WordGenerator): DocumentGenerator = impl
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/presentation/common/baseviewmodel.kt

```kt
package com.voicenote.auto.presentation.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voicenote.auto.domain.model.AppError
import com.voicenote.auto.domain.model.AppResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Base ViewModel with common state management patterns.
 *
 * Provides:
 * - Typed UI state management
 * - One-time event (side effect) handling
 * - Error propagation
 * - Loading state tracking
 */
abstract class BaseViewModel<UiState, UiEvent>(
    initialState: UiState
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    /** Update UI state atomically */
    protected fun updateState(reducer: UiState.() -> UiState) {
        _uiState.value = _uiState.value.reducer()
    }

    /** Emit a one-time event (navigation, toast, etc.) */
    protected fun emitEvent(event: UiEvent) {
        viewModelScope.launch {
            _events.emit(event)
        }
    }

    /** Launch a coroutine with automatic loading and error handling */
    protected fun <T> launchWithState(
        block: suspend () -> AppResult<T>,
        onSuccess: (T) -> Unit = {},
        onError: (AppError) -> Unit = { emitError(it) }
    ) {
        viewModelScope.launch {
            when (val result = block()) {
                is AppResult.Success -> onSuccess(result.data)
                is AppResult.Error -> onError(result.error)
                is AppResult.Loading -> { /* handled by caller */ }
            }
        }
    }

    /** Collect a Flow and update state */
    protected fun <T> collectFlow(
        flow: Flow<AppResult<T>>,
        onSuccess: (T) -> Unit = {},
        onError: (AppError) -> Unit = { emitError(it) },
        onLoading: () -> Unit = {}
    ) {
        viewModelScope.launch {
            flow.collect { result ->
                when (result) {
                    is AppResult.Success -> onSuccess(result.data)
                    is AppResult.Error -> onError(result.error)
                    is AppResult.Loading -> onLoading()
                }
            }
        }
    }

    /** Default error handler — override for custom handling */
    protected open fun emitError(error: AppError) {
        // Default: child ViewModels override this for UI-specific error display
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/presentation/main/mainactivity.kt

```kt
package com.voicenote.auto.presentation.main

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.voicenote.auto.presentation.theme.VoiceNoteTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VoiceNoteTheme {
                MainScreen()
            }
        }
    }
}

@Composable
fun MainScreen(viewModel: MainViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.let { state ->
        // Collect as state for Compose
        androidx.compose.runtime.remember { state }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Text(
            text = "VoiceNote-Auto",
            modifier = Modifier.padding(innerPadding)
        )
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/presentation/main/mainviewmodel.kt

```kt
package com.voicenote.auto.presentation.main

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voicenote.auto.domain.model.ProcessingTask
import com.voicenote.auto.domain.model.TaskStatus
import com.voicenote.auto.domain.repository.TaskRepository
import com.voicenote.auto.domain.usecase.DetectAudioUseCase
import com.voicenote.auto.domain.usecase.ProcessAudioUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MainUiState(
    val tasks: List<ProcessingTask> = emptyList(),
    val isProcessing: Boolean = false,
    val pendingConfirmations: List<ProcessingTask> = emptyList(),
    val error: String? = null
)

sealed class MainEvent {
    data class ShowToast(val message: String) : MainEvent()
    data class NavigateToDetail(val taskId: String) : MainEvent()
    data class RequestPermissions(val permissions: List<String>) : MainEvent()
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val detectAudioUseCase: DetectAudioUseCase,
    private val processAudioUseCase: ProcessAudioUseCase,
    private val taskRepository: TaskRepository
) : ViewModel() {

    var uiState by mutableStateOf(MainUiState())
        private set

    private val _events = MutableSharedFlow<MainEvent>()
    val events: SharedFlow<MainEvent> = _events.asSharedFlow()

    val allTasks = taskRepository.observeAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        observeTasks()
    }

    private fun observeTasks() {
        viewModelScope.launch {
            taskRepository.observeAllTasks().collect { tasks ->
                uiState = uiState.copy(
                    tasks = tasks,
                    isProcessing = tasks.any { it.status.isActive() },
                    pendingConfirmations = tasks.filter { it.needsConfirmation }
                )
            }
        }
    }

    fun retryTask(taskId: String) {
        viewModelScope.launch {
            processAudioUseCase.retry(taskId)
        }
    }

    fun reclassify(taskId: String, category: com.voicenote.auto.domain.model.Category) {
        viewModelScope.launch {
            // Will be implemented with ClassifyUseCase.reclassify
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            taskRepository.deleteTask(taskId)
        }
    }

    fun dismissError() {
        uiState = uiState.copy(error = null)
    }
}

```

---

## FILE: app/src/main/java/com/voicenote/auto/presentation/theme/theme.kt

```kt
package com.voicenote.auto.presentation.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val VoiceNotePrimary = Color(0xFF1A73E8)
private val VoiceNoteOnPrimary = Color.White
private val VoiceNotePrimaryContainer = Color(0xFFD3E3FD)
private val VoiceNoteOnPrimaryContainer = Color(0xFF041E49)
private val VoiceNoteSecondary = Color(0xFF5F6368)
private val VoiceNoteBackground = Color(0xFFF8F9FA)
private val VoiceNoteSurface = Color.White
private val VoiceNoteError = Color(0xFFD93025)

private val LightColorScheme = lightColorScheme(
    primary = VoiceNotePrimary,
    onPrimary = VoiceNoteOnPrimary,
    primaryContainer = VoiceNotePrimaryContainer,
    onPrimaryContainer = VoiceNoteOnPrimaryContainer,
    secondary = VoiceNoteSecondary,
    background = VoiceNoteBackground,
    surface = VoiceNoteSurface,
    error = VoiceNoteError
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF0842A0),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFFC4C7C5),
    background = Color(0xFF1F1F1F),
    surface = Color(0xFF2D2D2D),
    error = Color(0xFFF28B82)
)

@Composable
fun VoiceNoteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

```

---

## FILE: app/src/main/res/values/strings.xml

```xml
<resources>
    <string name="app_name">VoiceNote</string>
    <string name="notification_channel_processing">处理进度</string>
    <string name="notification_channel_result">处理结果</string>
    <string name="notification_channel_error">处理异常</string>

    <!-- Task Status -->
    <string name="status_pending">等待处理</string>
    <string name="status_transcribing">正在转写</string>
    <string name="status_classifying">正在分类</string>
    <string name="status_generating">正在生成文档</string>
    <string name="status_backing_up">正在备份</string>
    <string name="status_done">已完成</string>
    <string name="status_failed">处理失败</string>

    <!-- Categories -->
    <string name="category_meeting">会议纪要</string>
    <string name="category_study">学习笔记</string>
    <string name="category_interview">采访/访谈</string>
    <string name="category_inspiration">个人灵感</string>
    <string name="category_other">其他</string>

    <!-- Errors -->
    <string name="error_stt_unavailable">语音转写引擎不可用</string>
    <string name="error_stt_failed">语音转写失败</string>
    <string name="error_classify_failed">AI 分类失败</string>
    <string name="error_docgen_failed">文档生成失败</string>
    <string name="error_cloud_auth">云盘认证失败</string>
    <string name="error_cloud_upload">云盘上传失败</string>
    <string name="error_network">网络错误</string>
    <string name="error_timeout">请求超时</string>
    <string name="error_storage_full">存储空间不足</string>
    <string name="error_permission_denied">权限被拒绝</string>

    <!-- Actions -->
    <string name="action_retry">重试</string>
    <string name="action_confirm_classify">确认分类</string>
    <string name="action_reclassify">重新分类</string>
    <string name="action_delete">删除</string>
    <string name="action_open">打开</string>
    <string name="action_share">分享</string>
</resources>

```

---

## FILE: app/src/main/res/values/themes.xml

```xml
<resources>
    <style name="Theme.VoiceNoteAuto" parent="android:Theme.Material.Light.NoActionBar" />
</resources>

```

---

## FILE: app/src/main/res/drawable/ic_notification.xml

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24"
    android:tint="#FFFFFF">
    <path
        android:fillColor="@android:color/white"
        android:pathData="M12,14c1.66,0 3,-1.34 3,-3L15,5c0,-1.66 -1.34,-3 -3,-3S9,3.34 9,5v6c0,1.66 1.34,3 3,3zM17.3,11c0,3 -2.54,5.1 -5.3,5.1S6.7,14 6.7,11L5,11c0,3.41 2.72,6.23 6,6.72L11,21h2v-3.28c3.28,-0.49 6,-3.31 6,-6.72h-1.7z"/>
</vector>

```

---

## FILE: readme.md

```md
# VoiceNote-Auto 🎙️

> 安卓录音智能处理应用 — 录音 → 转写 → 分类 → 文档，全自动

## 项目架构

```
┌──────────────────────────────────────────────────┐
│                  Presentation                     │
│          (Compose UI / ViewModel / Navigation)    │
├──────────────────────────────────────────────────┤
│                   Domain                          │
│     (Use Cases / Repository Interfaces / Models)  │
├──────────────────────────────────────────────────┤
│                    Data                           │
│   (Repository Impl / Room DB / Retrofit / File)   │
├──────────────────────────────────────────────────┤
│                  Framework                        │
│    (STT Engine / Doc Generator / Cloud / Observer)│
└──────────────────────────────────────────────────┘
```

## 核心特性

- **全自动处理**：录音到手机后自动检测→转写→分类→生成文档
- **双引擎 STT**：本地 Whisper + 云端（讯飞/通义），保证准确率 ≥ 80%
- **AI 智能分类**：5 类自动分类（会议/学习/采访/灵感/其他），支持手动纠错
- **多格式输出**：Word + XMind + 扩展格式（待办/Anki/洞察/行动项）
- **云盘备份**：支持百度网盘/OneDrive/坚果云/WebDAV
- **健壮性**：任务状态机、断点续处理、失败重试、崩溃日志

## 技术栈

| 层级 | 技术 |
|------|------|
| 语言 | Kotlin 2.0+ |
| UI | Jetpack Compose + Material 3 |
| 架构 | MVVM + Clean Architecture |
| DI | Hilt |
| 数据库 | Room |
| 网络 | Retrofit + OkHttp |
| 异步 | Coroutines + Flow |
| 后台 | Foreground Service + WorkManager |
| 本地 STT | whisper.cpp (NDK) |
| 云端 STT | 讯飞 / 通义听悟 |
| 文档 | Apache POI (Word) + 自定义生成器 (XMind/Anki) |
| 日志 | Timber + 本地崩溃日志 |

## 项目结构

```
app/src/main/java/com/voicenote/auto/
├── core/                   # 核心基础
│   ├── logging/            # VLog 统一日志 + Debug/Release Tree
│   ├── crash/              # 崩溃日志持久化
│   ├── config/             # AppConfig 配置中心 (加密存储)
│   ├── extension/          # 通用扩展函数
│   └── util/               # 工具类
├── domain/                 # 领域层 (纯 Kotlin，无框架依赖)
│   ├── model/              # 领域模型
│   │   ├── AppResult.kt    # 统一结果包装 + 错误体系
│   │   ├── AudioFile.kt    # 音频文件模型
│   │   ├── Transcript.kt   # 转写结果模型
│   │   ├── Category.kt     # 分类 + 文档格式枚举
│   │   └── ProcessingTask.kt # 任务状态机
│   ├── repository/         # 仓库接口 (6 个)
│   └── usecase/            # 用例 (6 个，含编排用例)
├── data/                   # 数据层
│   ├── local/db/           # Room 数据库 (4 表 + 3 DAO)
│   ├── repository/         # 仓库实现 (6 个)
│   ├── remote/             # 远程 API (讯飞/通义/LLM)
│   └── mapper/             # Entity ↔ Domain 映射
├── framework/              # 框架层 (可替换组件)
│   ├── stt/                # STT 引擎接口 + 注册表
│   ├── docgen/             # 文档生成器接口 + 注册表
│   ├── cloud/              # 云盘备份接口
│   └── observer/           # 音频文件监听
├── service/                # Android 服务
│   ├── AudioProcessService # 前台处理服务
│   └── NotificationHelper  # 通知管理
├── presentation/           # UI 层
│   ├── main/               # 主界面
│   ├── history/            # 历史记录
│   ├── settings/           # 设置
│   ├── detail/             # 详情
│   ├── common/             # 共享组件 + BaseViewModel
│   └── theme/              # Material 3 主题
└── di/                     # Hilt 模块
    ├── AppModule.kt        # 数据库等单例
    ├── DataModule.kt       # 仓库绑定
    └── FrameworkModule.kt  # 引擎/生成器注册
```

## 构建与运行

```bash
# 1. 克隆项目
git clone <repo-url>
cd VoiceNote-Auto

# 2. 构建 Debug 版本
./gradlew assembleDebug

# 3. 安装到设备
./gradlew installDebug

# 4. 运行测试
./gradlew test
./gradlew connectedAndroidTest

# 5. 代码检查
./gradlew ktlintCheck
./gradlew detekt
./gradlew lint
```

## 设计原则

1. **高内聚低耦合**：Domain 层零框架依赖，Data/Framework 可独立替换
2. **错误不遗漏**：AppResult<T> 强制处理错误，不使用异常控制流
3. **可扩展**：引擎/生成器通过 Registry 注册，新增引擎不改核心代码
4. **可恢复**：任务状态机 + 断点续处理，杀进程不丢进度
5. **可诊断**：VLog 模块化日志 + CrashLogTree 崩溃持久化
6. **可迭代**：AppConfig 版本迁移机制，数据库 Room Migration

## 版本规划

| 版本 | 内容 |
|------|------|
| v0.1.0 | MVP：云端 STT + 分类 + Word + 存储 + 通知 |
| v0.2.0 | 本地 STT + 双引擎 + XMind + 智能模板 + 扩展格式 |
| v1.0.0 | 云盘备份 + 手动干预 + 中断恢复 + 设置 + 历史 |

## License

Private — All rights reserved.

```
