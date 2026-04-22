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
