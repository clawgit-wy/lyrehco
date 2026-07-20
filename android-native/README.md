# LyrEcho Android Native (方案 A)

原生 Kotlin + Jetpack Compose 实现的 LyrEcho 应用，针对 dsg spark 定制安卓平板优化。

## 工程结构

```
android-native/
├── app/
│   └── src/main/java/com/lyrecho/app/
│       ├── LyrEchoApp.kt              Application 入口
│       ├── MainActivity.kt            Compose 唯一 Activity
│       ├── core/                       核心能力层（无 UI 依赖）
│       │   ├── audio/                  ExoPlayer/AudioRecord/WAV/Headset
│       │   ├── ffmpeg/                 FFmpeg 混音
│       │   ├── lyric/                  LRC 解析/二分查找/同步引擎
│       │   ├── probe/                  设备探针
│       │   └── scoring/                sherpa-onnx 评分
│       ├── data/                       数据层
│       │   ├── db/                     Room 实体/DAO/Database
│       │   ├── fs/                     歌曲包扫描器
│       │   ├── repo/                   Repository
│       │   └── store/                  DataStore KV
│       ├── ui/                         UI 层
│       │   ├── nav/                    导航
│       │   ├── screens/                4 Tab + 播放器页面
│       │   └── theme/                  Material 3 主题
│       └── vm/                         ViewModel
└── gradle/libs.versions.toml           版本目录
```

## 构建

> 注意：本工程是独立 Gradle 工程，需在 `android-native/` 目录执行。

```bash
cd android-native

# 生成 gradle wrapper（首次）
gradle wrapper --gradle-version 8.9

# 构建 Debug APK
./gradlew assembleDebug

# 运行单元测试
./gradlew test

# 运行 UI 测试
./gradlew connectedAndroidTest
```

## 关键设计

### ABI 兼容性（针对 dsg spark）
- 默认 `abiFilters = ["arm64-v8a", "armeabi-v7a"]`
- 设备探针 [DeviceProbe](app/src/main/java/com/lyrecho/app/core/probe/DeviceProbe.kt) 输出 device-profile.json，作为最终 ABI 决策依据
- 正式分发时通过 `splits.abi` 按 ABI 拆分 APK

### 性能（对应 design-spec.md §9.1）
- 30ms 歌词同步：[LyricSyncEngine](app/src/main/java/com/lyrecho/app/core/lyric/LyricSyncEngine.kt) + [ExoPlayerController](app/src/main/java/com/lyrecho/app/core/audio/ExoPlayerController.kt) 同步提供 currentPosition
- 二分查找 O(log n)：[LyricBinarySearch](app/src/main/java/com/lyrecho/app/core/lyric/LyricBinarySearch.kt)
- 不依赖 MediaSession：适配 dsg spark 定制 ROM 裁剪场景

### 降级路径
- NNAPI 不可用 -> sherpa-onnx CPU 推理
- AI 评分超时（10s）-> mock 评分
- FFmpeg 失败 -> 保留原始 WAV
- 公共 Download 目录不可读 -> App 私有目录降级

## 单元测试覆盖

- [LrcParserTest](app/src/test/java/com/lyrecho/app/core/lyric/LrcParserTest.kt) - 11 个用例
- [LyricBinarySearchTest](app/src/test/java/com/lyrecho/app/core/lyric/LyricBinarySearchTest.kt) - 10 个用例
- [LemonTreeLrcTest](app/src/test/java/com/lyrecho/app/core/lyric/LemonTreeLrcTest.kt) - 14 个用例（Lemon Tree 真实歌词端到端验证）
- [LrcLoaderTest](app/src/test/java/com/lyrecho/app/core/lyric/LrcLoaderTest.kt) - 14 个用例（M2 新增）
- [MixdownCommandTest](app/src/test/java/com/lyrecho/app/core/ffmpeg/MixdownCommandTest.kt) - 8 个用例
- [RecordingStateMachineTest](app/src/test/java/com/lyrecho/app/core/audio/RecordingStateMachineTest.kt) - 10 个用例
- [SongFileLinkerTest](app/src/test/java/com/lyrecho/app/data/fs/SongFileLinkerTest.kt) - 12 个用例（M2 新增）
- [SongPackageScannerTest](app/src/test/java/com/lyrecho/app/data/fs/SongPackageScannerTest.kt) - 16 个用例（M2 新增，含端到端管道）

> 总计 95 个单元测试，全部通过。

## M2 核心功能（已实现）

M2 里程碑完成本地歌曲扫描、歌词解析、播放控制、文件关联 4 个核心模块，并已集成到 UI 层。

### 1. 本地歌曲扫描

**功能说明**：遍历设备本地存储，识别并收集所有 mp3 格式音频文件，支持三种扫描模式自动适配不同目录结构。

**实现**：[SongPackageScanner](app/src/main/java/com/lyrecho/app/data/fs/SongPackageScanner.kt)

**三种扫描模式**：

| 模式 | 目录结构 | 处理方式 |
| --- | --- | --- |
| A — 歌曲包目录 | `LyrEcho/SongA/{meta.json, original.mp3, instrumental.mp3, lyrics.lrc}` | 整个目录视为一个包，含 `meta.json` / 含 `original.mp3` 命名 / 仅 1 个 mp3 时识别 |
| B — 散文件 | `LyrEcho/lemon_tree.mp3` + `LyrEcho/lemon_tree.lrc` | 同目录 mp3 与 lrc 通过文件名匹配 |
| C — 嵌套子目录 | `LyrEcho/Artist/hey_jude.mp3` | 多 mp3 子目录逐文件扫描，folderName 取 mp3 文件名 |

**降级路径**：公共 `Download/LyrEcho/` 不可读（教育管控）时自动降级到 App 私有目录 `external-files-dir/Music/LyrEcho/`。

**识别规则要点**：
- 顶层子目录含 `meta.json`、或含 `original.mp3`/`instrumental.mp3` 命名、或仅有 1 个 mp3 → 模式 A
- 顶层子目录有多个无约定命名的 mp3 → 交给模式 C 逐文件处理
- 隐藏目录（`.开头`）跳过
- 同一 `originalPath` 去重，避免模式 A 与模式 C 重复

**使用方式**：

```kotlin
val scanner = SongPackageScanner(context)
val packages: List<SongPackageScanner.SongPackage> = scanner.scan()
// 或针对任意根目录扫描（便于测试 / 自定义路径）
val packages = scanner.scanRoot(File("/sdcard/Download/LyrEcho"))
```

`SongPackage` 字段：`folderName`、`folderPath`、`meta`、`originalPath`、`instrumentalPath`、`lyricsPath`。

### 2. 歌词解析

**功能说明**：解析 `.lrc` 格式歌词文件，识别 ID 标签（`[ti:]`、`[ar:]`、`[al:]`）、时间戳（`[mm:ss.xx]`）与歌词文本，并支持多时间戳行、空行降级。

**实现**：
- [LrcParser](app/src/main/java/com/lyrecho/app/core/lyric/LrcParser.kt) — 纯解析器（无 IO 依赖，便于单元测试）
- [LrcLoader](app/src/main/java/com/lyrecho/app/core/lyric/LrcLoader.kt) — 文件 IO 包装，加载磁盘 lrc 文件并降级处理
- [LyricBinarySearch](app/src/main/java/com/lyrecho/app/core/lyric/LyricBinarySearch.kt) — 二分查找定位当前行（O(log n)）
- [LyricSyncEngine](app/src/main/java/com/lyrecho/app/core/lyric/LyricSyncEngine.kt) — 30ms 轮询同步引擎，驱动 `activeIndex` StateFlow

**解析结果数据结构**：

```kotlin
data class ParsedLrc(val meta: LrcMeta, val lines: List<LyricLine>)
data class LrcMeta(val title: String?, val artist: String?, val album: String?)
data class LyricLine(val timeMs: Long, val text: String)
```

**降级路径**：lrc 路径为 null / 文件不存在 / 解析异常 → 返回空 `ParsedLrc`，UI 显示占位歌词。

**使用方式**：

```kotlin
// 直接加载文件
val parsed: ParsedLrc = LrcLoader.load(File("/path/lemon_tree.lrc"))
// 通过路径字符串加载（含 null 安全检查）
val parsed = LrcLoader.load(song.lyricsPath)
// 校验路径可用性
if (LrcLoader.isAvailable(song.lyricsPath)) { ... }
```

### 3. 歌曲播放

**功能说明**：基于 ExoPlayer 的音频播放控制模块，支持播放/暂停/进度调整/上下首/原伴奏切换/A-B 循环/倍速。

**实现**：
- [ExoPlayerController](app/src/main/java/com/lyrecho/app/core/audio/ExoPlayerController.kt) — 播放器封装，暴露 StateFlow 状态
- [PlayerViewModel](app/src/main/java/com/lyrecho/app/vm/PlayerViewModel.kt) — 编排 ExoPlayer + LrcLoader + LyricSyncEngine

**支持的操作**：

| 操作 | 方法 | 说明 |
| --- | --- | --- |
| 播放/暂停 | `play()` / `pause()` / `togglePlayPause()` | |
| 进度跳转 | `seekTo(ms)` / `seekBy(deltaMs)` / `rewind10s()` / `forward30s()` | clamp 到 `[0, duration]` |
| 播放列表 | `setPlaylist(tracks, startIndex)` / `next()` / `previous()` | 多曲模式 |
| 音轨切换 | `toggleTrack()` / `setOriginalTrack()` / `setInstrumentalTrack()` | 保持当前位置无缝切轨 |
| A-B 循环 | `setAbLoop(startMs, endMs)` / `clearAbLoop()` | 用于跟唱练习片段循环 |
| 倍速 | `setPlaybackRate(rate)` | 0.75 / 1.0 / 1.25 / 1.5 |

**状态暴露**（StateFlow，可被 Compose 直接订阅）：`isPlaying`、`currentPositionMs`、`durationMs`、`trackMode`（ORIGINAL/INSTRUMENTAL）、`abLoop`、`hasNext`、`hasPrevious`、`currentMediaIndex`。

**使用方式**：

```kotlin
// 在 PlayerViewModel 中
fun loadSong(songId: String) {
    val song = repo.getSong(songId) ?: return
    player.setTrack(
        path = song.originalPath,
        title = song.title,
        artist = song.artist,
        instrumentalPath = song.instrumentalPath,
    )
    val parsed = LrcLoader.load(song.lyricsPath)
    syncEngine.bind(parsed.lines)
}
```

### 4. 文件关联处理

**功能说明**：建立 mp3 音频文件与对应歌词文件（及伴奏文件）的关联机制，确保正确匹配同一首歌曲的音频与歌词。

**实现**：[SongFileLinker](app/src/main/java/com/lyrecho/app/data/fs/SongFileLinker.kt) — 无状态纯函数对象，便于单元测试。

**lrc 匹配规则**（按优先级）：

1. **同名匹配**：`foo.mp3` ↔ `foo.lrc`（大小写不敏感）
2. **唯一 lrc 匹配**：目录中只有 1 个 `.lrc` 文件时直接关联（适用于 `original.mp3` + `lyrics.lrc` 包结构）
3. **前缀匹配**：文件名首单词前缀匹配（如 `lemon_tree_v2.mp3` ↔ `lemon_tree.lrc`）

**instrumental 匹配规则**（按优先级）：

1. **后缀匹配**：`foo_instrumental.mp3` / `foo-inst.mp3` ↔ `foo.mp3`
2. **纯伴奏文件**：目录中存在 `instrumental.mp3`（无前缀）时作为通用伴奏
3. **前缀匹配**：`instrumental_foo.mp3` ↔ `foo.mp3`

**使用方式**：

```kotlin
val mp3 = File("/sdcard/Download/LyrEcho/lemon_tree.mp3")
val lrc: File? = SongFileLinker.findMatchingLrc(mp3, mp3.parentFile)
val inst: File? = SongFileLinker.findMatchingInstrumental(mp3, mp3.parentFile)
```

### UI 集成

- [LibraryScreen](app/src/main/java/com/lyrecho/app/ui/screens/LibraryScreen.kt) — FAB"扫描导入"按钮触发 `LibraryViewModel.scanLocalPackages()`，扫描中显示"扫描中…"，完成后 Snackbar 提示
- [PlayerScreen](app/src/main/java/com/lyrecho/app/ui/screens/PlayerScreen.kt) — 集成 `PlayerViewModel`，自动加载歌曲、歌词 LazyColumn 自动滚动到当前行、进度条拖拽 seek、音轨切换 UI、倍速 chip、A-B 循环控制

### 数据库 Schema 变更

[SongEntity](app/src/main/java/com/lyrecho/app/data/db/entity/SongEntity.kt) 新增 3 列以承载扫描结果：
- `originalPath: String?` — 原唱 mp3 绝对路径
- `instrumentalPath: String?` — 伴奏 mp3 绝对路径
- `lyricsPath: String?` — lrc 文件绝对路径

[AppDatabase](app/src/main/java/com/lyrecho/app/data/db/AppDatabase.kt) 版本号 `1 → 2`，使用 `fallbackToDestructiveMigration`。

### 端到端工作流

```
用户点击 LibraryScreen FAB"扫描导入"
        ↓
LibraryViewModel.scanLocalPackages()
        ↓
SongPackageScanner.scan()  →  List<SongPackage>
        ↓
SongFileLinker（扫描器内部已调用，关联 lrc/inst）
        ↓
SongRepository.insertOrUpdate(...)  →  SongEntity 持久化到 Room
        ↓
用户点击歌曲进入 PlayerScreen
        ↓
PlayerViewModel.loadSong(songId)
        ├─ player.setTrack(originalPath, instrumentalPath)
        └─ LrcLoader.load(lyricsPath)  →  LyricSyncEngine.bind(lines)
        ↓
播放器启动，LyricSyncEngine 以 30ms 频率驱动 activeIndex StateFlow
        ↓
PlayerScreen LazyColumn 自动滚动到当前歌词行
```

## 待办（对应里程碑）

- M3：FFmpeg 自编译 libav* 静态库 + JNI 封装（当前为系统 ffmpeg 过渡实现）
- M5：sherpa-onnx AAR 集成（当前为 mock 评分）
- M2-M6：剩余 UI 页面（全屏播放器/混音）+ UI 测试 + Macrobenchmark 性能基线

> M2 已完成：本地歌曲扫描、歌词解析、播放控制、文件关联 4 个核心模块及 UI 集成（详见上文「M2 核心功能」章节）。
