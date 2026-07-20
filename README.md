# LyrEcho

离线英语歌词跟唱学习应用，基于原生 Kotlin + Jetpack Compose 开发，针对 dsg spark 定制安卓平板优化。

## 项目结构

```
LyrEcho/
├── android-native/              # 原生 Android 工程（方案 A）
│   ├── app/
│   │   └── src/main/java/com/lyrecho/app/
│   │       ├── LyrEchoApp.kt              # Application 入口
│   │       ├── MainActivity.kt            # Compose 唯一 Activity
│   │       ├── core/                      # 核心能力层（无 UI 依赖）
│   │       │   ├── audio/                 # ExoPlayer/AudioRecord/WAV/Headset
│   │       │   ├── ffmpeg/                # FFmpeg 混音命令
│   │       │   ├── lyric/                 # LRC 解析/二分查找/同步引擎
│   │       │   ├── probe/                 # 设备探针
│   │       │   └── scoring/               # sherpa-onnx 评分
│   │       ├── data/                      # 数据层
│   │       │   ├── db/                    # Room 5 表 + DAO
│   │       │   ├── fs/                    # 歌曲包扫描器
│   │       │   ├── repo/                  # Repository
│   │       │   └── store/                 # DataStore KV
│   │       ├── ui/                        # UI 层
│   │       │   ├── components/            # 共享组件
│   │       │   ├── nav/                   # 导航
│   │       │   ├── screens/               # 7 个页面
│   │       │   └── theme/                 # Material 3 主题
│   │       └── vm/                        # ViewModel
│   ├── gradle/libs.versions.toml          # 版本目录
│   └── ...
├── docs/                        # 项目文档
│   ├── prd.md                   # 产品需求文档
│   ├── design-spec.md           # 设计规范
│   ├── user-flows.md            # 用户流程
│   └── wireframes.md            # 线框图
├── samples/                     # 测试歌曲包
│   ├── song_yesterday/          # Yesterday Once More 示例
│   └── song_lemon_tree/         # Lemon Tree 测试用例
└── prototype.html               # 高保真设计原型
```

## 环境要求

| 组件 | 版本 | 说明 |
|------|------|------|
| JDK | 17+ | `JAVA_HOME` 需正确配置 |
| Android SDK | API 26-35 | compileSdk=34, minSdk=26 |
| Build-Tools | 34.0.0+ | |
| Gradle | 8.11.1 | 通过 wrapper 自动下载 |
| Kotlin | 1.9.25 | |
| 宿主机架构 | aarch64/x86_64 | ARM64 需安装 `libc6:amd64` |

## 可用命令

### 环境配置

```bash
# 设置环境变量（已写入 ~/.bashrc，新终端自动生效）
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-arm64
export ANDROID_HOME=$HOME/Android/Sdk
export PATH=$ANDROID_HOME/platform-tools:$PATH
```

### 构建

| 命令 | 功能 | 格式 | 示例 |
|------|------|------|------|
| `./gradlew assembleDebug` | 构建 Debug APK | `./gradlew assembleDebug` | 产出 `app/build/outputs/apk/debug/app-debug.apk` |
| `./gradlew assembleRelease` | 构建 Release APK（含混淆） | `./gradlew assembleRelease` | 产出 `app/build/outputs/apk/release/app-release.apk` |
| `./gradlew clean` | 清理构建产物 | `./gradlew clean` | 删除 `app/build/` 目录 |
| `./gradlew build` | 完整构建（含测试） | `./gradlew build` | 编译 + 单元测试 + 打包 |

### 测试

| 命令 | 功能 | 格式 | 示例 |
|------|------|------|------|
| `./gradlew test` | 运行全部单元测试 | `./gradlew test` | 执行 `src/test/` 下所有测试 |
| `./gradlew testDebugUnitTest` | 仅运行 Debug 单元测试 | `./gradlew testDebugUnitTest` | |
| `./gradlew test --tests "*.LemonTreeLrcTest"` | 运行指定测试类 | `./gradlew test --tests "<类名>"` | 运行 Lemon Tree 测试 |
| `./gradlew connectedAndroidTest` | 运行 Android UI 测试（需连接设备） | `./gradlew connectedAndroidTest` | 执行 `src/androidTest/` |

### 真机调试

| 命令 | 功能 | 格式 | 示例 |
|------|------|------|------|
| `adb devices -l` | 列出已连接设备 | `adb devices -l` | |
| `adb install -r <apk>` | 安装/更新 APK | `adb install -r app/build/outputs/apk/debug/app-debug.apk` | |
| `adb shell am start -n <pkg>/<activity>` | 启动应用 | `adb shell am start -n com.lyrecho.app.debug/com.lyrecho.app.MainActivity` | |
| `adb logcat` | 查看日志 | `adb logcat \| grep lyrecho` | 过滤 lyrecho 相关日志 |
| `adb logcat -c` | 清空日志 | `adb logcat -c` | |
| `adb shell screencap -p <path>` | 截图 | `adb shell screencap -p /sdcard/s.png && adb pull /sdcard/s.png` | |
| `adb push <local> <remote>` | 推送文件到设备 | `adb push samples/song_lemon_tree/ /sdcard/Download/LyrEcho/lemon_tree/` | 推送测试歌曲包 |

### 常用组合命令

```bash
# 一键构建 + 安装 + 启动
cd android-native
./gradlew assembleDebug && \
adb install -r app/build/outputs/apk/debug/app-debug.apk && \
adb shell am start -n com.lyrecho.app.debug/com.lyrecho.app.MainActivity

# 构建并运行测试
./gradlew test

# 查看崩溃日志
adb logcat -c && adb shell am start -n com.lyrecho.app.debug/com.lyrecho.app.MainActivity && sleep 3 && adb logcat -d | grep -E "FATAL|Exception"
```

## 测试歌曲包

### Lemon Tree（ Fool's Garden ）

测试文件位于 [samples/song_lemon_tree/](../samples/song_lemon_tree/)，包含：

| 文件 | 说明 |
|------|------|
| `meta.json` | 歌曲元数据（标题/艺术家/专辑/年份） |
| `lyrics.lrc` | 26 行 LRC 歌词，覆盖 0~156 秒 |
| `README.md` | 测试场景说明 |

**推送到设备：**
```bash
adb shell mkdir -p /sdcard/Download/LyrEcho/
adb push samples/song_lemon_tree/ /sdcard/Download/LyrEcho/lemon_tree/
```

**单元测试覆盖：**
- [LemonTreeLrcTest.kt](app/src/test/java/com/lyrecho/app/core/lyric/LemonTreeLrcTest.kt) - 13 个用例
- [LrcParserTest.kt](app/src/test/java/com/lyrecho/app/core/lyric/LrcParserTest.kt) - 11 个用例
- [LyricBinarySearchTest.kt](app/src/test/java/com/lyrecho/app/core/lyric/LyricBinarySearchTest.kt) - 10 个用例
- [MixdownCommandTest.kt](app/src/test/java/com/lyrecho/app/core/ffmpeg/MixdownCommandTest.kt) - 8 个用例
- [RecordingStateMachineTest.kt](app/src/test/java/com/lyrecho/app/core/audio/RecordingStateMachineTest.kt) - 10 个用例

## 关键设计

### ABI 兼容性（dsg spark）
- 默认 `abiFilters = ["arm64-v8a", "armeabi-v8a"]`
- 设备探针 [DeviceProbe.kt](app/src/main/java/com/lyrecho/app/core/probe/DeviceProbe.kt) 输出 device-profile.json

### 性能指标
- 30ms 歌词同步：[LyricSyncEngine.kt](app/src/main/java/com/lyrecho/app/core/lyric/LyricSyncEngine.kt)
- O(log n) 二分查找：[LyricBinarySearch.kt](app/src/main/java/com/lyrecho/app/core/lyric/LyricBinarySearch.kt)

### 降级路径
- NNAPI 不可用 → sherpa-onnx CPU 推理
- AI 评分超时（10s）→ mock 评分
- FFmpeg 失败 → 保留原始 WAV
- 公共 Download 目录不可读 → App 私有目录降级

## UI 页面清单

| 页面 | 文件 | 对应原型 |
|------|------|---------|
| P01 曲库列表 | [LibraryScreen.kt](app/src/main/java/com/lyrecho/app/ui/screens/LibraryScreen.kt) | prototype #page-library |
| P03 全屏播放器 | [PlayerScreen.kt](app/src/main/java/com/lyrecho/app/ui/screens/PlayerScreen.kt) | prototype #page-player |
| P05 混音配置 | [MixdownScreen.kt](app/src/main/java/com/lyrecho/app/ui/screens/MixdownScreen.kt) | prototype #page-mixdown |
| P07 生词本 | [VocabularyScreen.kt](app/src/main/java/com/lyrecho/app/ui/screens/VocabularyScreen.kt) | prototype #page-vocabulary |
| P08 作品库 | [WorksScreen.kt](app/src/main/java/com/lyrecho/app/ui/screens/WorksScreen.kt) | prototype #page-works |
| P09 设置 | [SettingsScreen.kt](app/src/main/java/com/lyrecho/app/ui/screens/SettingsScreen.kt) | prototype #page-settings |
