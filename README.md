# VoiceNotes - 语音转文字 + 智能提炼

> **免费、离线、准确** 的 Android 语音笔记应用

## ✨ 功能特性

| 功能 | 实现方案 | 离线 | 免费 |
|------|----------|------|------|
| 🎙️ 实时录音转写 | Android `SpeechRecognizer` | ❌ | ✅ |
| 📁 **音频文件转写** | **whisper.cpp (GGML 模型)** | ✅ | ✅ |
| 🧠 **智能重点提炼** | 本地算法 (句子评分 + 关键词) | ✅ | ✅ |
| 💾 历史记录管理 | Room 数据库 | ✅ | ✅ |
| 📤 复制/分享/导出 | 系统分享菜单 | ✅ | ✅ |

## 🚀 快速开始（无需本地环境）

### 方法 1：GitHub Actions 云端构建（推荐）

1. **Fork 本仓库**到你的 GitHub 账号
2. 进入 **Actions** 标签页，点击 **Build VoiceNotes APK**
3. 点击 **Run workflow** → 等待 3-5 分钟
4. 在 **Artifacts** 下载 `voicenotes-debug-apk.zip`，解压得到 `app-debug.apk`
5. 传到手机安装即可

### 方法 2：本地构建

```bash
# 克隆项目
git clone https://github.com/yourname/VoiceNotesApp.git
cd VoiceNotesApp

# 设置环境变量（需安装 Android SDK + NDK r29）
export ANDROID_HOME=$HOME/Android/Sdk
export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools

# 构建 Debug APK
./gradlew assembleDebug

# 输出：app/build/outputs/apk/debug/app-debug.apk
```

## 📱 使用指南

1. **实时录音**：点击底部麦克风按钮 → 说话 → 再次点击停止 → 自动转写 + 提炼重点
2. **导入音频**：点击右下角上传图标 → 选择音频文件 (MP3/WAV/M4A/3GP...) → 自动转写 + 提炼重点
3. **查看记录**：列表显示时间、时长、原文预览、重点提炼
4. **展开详情**：点击卡片展开查看完整原文和重点
5. **复制/分享**：长按或点击卡片右上角图标
6. **设置**：右上角齿轮图标调整提炼提示词、语言、自动提炼开关

## 🔧 核心技术栈

- **UI**: Jetpack Compose + Material 3
- **架构**: MVVM + Hilt DI + Room + Flow
- **实时识别**: Android SpeechRecognizer (系统 API)
- **离线识别**: whisper.cpp (GGML, C++ JNI)
- **模型**: `ggml-tiny.bin` (75MB) / `ggml-base.bin` (142MB) / `ggml-small.bin` (466MB)
- **重点提炼**: 本地启发式算法 (位置权重 + 长度 + 关键词)

## 📦 模型选择建议

| 模型文件 | 大小 | 速度 | 准确度 | 适用场景 |
|----------|------|------|--------|----------|
| `ggml-tiny.bin` | 75 MB | ⚡⚡⚡ 极快 | ⭐⭐ 中等 | 旧手机、弱网、快速预览 |
| `ggml-base.bin` | 142 MB | ⚡⚡ 快 | ⭐⭐⭐ **推荐** | **平衡最佳**，日常使用 |
| `ggml-small.bin` | 466 MB | ⚡ 中等 | ⭐⭐⭐⭐ 高 | 追求准确、新款旗舰机 |

**更换模型**：
1. 下载对应 `.bin` 文件到 `app/src/main/assets/`
2. 修改 `WhisperTranscriber.kt` 中的 `MODEL_FILE_NAME`
3. 重新构建

## 📂 项目结构

```
VoiceNotesApp/
├── .github/workflows/build.yml    # GitHub Actions 自动构建
├── app/
│   ├── src/main/
│   │   ├── assets/ggml-tiny.bin   # Whisper 模型 (需自行下载或 Actions 自动下载)
│   │   ├── jniLibs/arm64-v8a/     # 预编译静态库
│   │   ├── cpp/                   # JNI 桥接代码
│   │   ├── java/com/voicenotes/app/
│   │   │   ├── domain/            # 业务逻辑
│   │   │   │   ├── WhisperTranscriber.kt       # whisper.cpp 封装
│   │   │   │   ├── FileTranscriptionService.kt # 文件转写服务
│   │   │   │   ├── TextProcessor.kt            # 重点提炼算法
│   │   │   │   └── SpeechRecognitionService.kt # 实时录音服务
│   │   │   ├── ui/                # Compose 界面
│   │   │   ├── data/              # Room 数据层
│   │   │   └── di/                # Hilt 依赖注入
│   │   └── res/                   # 资源文件
│   └── build.gradle.kts           # Gradle 配置
├── gradle/libs.versions.toml      # 版本目录
└── gradlew / gradlew.bat          # Gradle Wrapper
```

## 🤝 贡献

欢迎 PR！重点方向：
- [ ] 更智能的重点提炼 (集成本地 LLM 如 Gemma.cpp)
- [ ] 实时流式识别 (AudioRecord + whisper.cpp streaming)
- [ ] 多语言 UI / 导出 Markdown/Notion/Obsidian
- [ ] 云同步 / 备份恢复

## 📄 许可证

MIT License - 免费商用、修改、分发

---

**Star ⭐ 收藏项目，Fork 🍴 自己跑 Actions 出 APK！**