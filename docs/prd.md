

# 📄 LyrEcho (歌词回声) - 需求与研发规格文档

## 1. 产品定位与研发目标

* **定位**：一款**完全单机运行**的英文歌曲“精听、断句、配音、AI打分”口语学习安卓应用。
* **底线原则**：零服务器依赖、零网络请求（Airplane Mode 可用）、所有计算均在 Android 侧端完成。

---

## 2. 系统功能模块与核心需求 (Core Requirements)

### 模块一：本地歌曲包导入与管理

* **需求描述**：由于版权原因，App 不内置在线曲库。App 需提供读取本地特定目录下“歌曲包”的功能。
* **核心逻辑**：
* 用户将包含 `original.mp3`（原唱）、`instrumental.mp3`（伴奏）、`lyrics.lrc`（歌词）和 `meta.json`（元数据）的文件夹放入手机指定目录（如 `Download/LyrEcho/`）。
* App 启动时，使用 `react-native-fs` 扫描该目录，解析 `meta.json` 并存入本地轻量数据库。


* **安卓权限需求**：
* 需动态申请 `READ_EXTERNAL_STORAGE` 或使用新版安卓的 `READ_MEDIA_AUDIO` 权限。



### 模块二：毫秒级歌词同步驱动引擎

* **需求描述**：听歌时，歌词必须随音乐进度丝滑滚动，且当前句高亮。
* **核心逻辑**：
* **解析器**：用 JS 写一个标准 LRC 正则解析器，将时间戳（如 `[01:23.45]`）转换为毫秒数，生成 `LyricLine` 数组。
* **驱动机制**：通过 `react-native-track-player` 的进度监听钩子（建议频率设为 30ms），获取当前播放的 `position`（秒）。
* **二分查找**：在 `LyricLine` 数组中高频进行二分查找，定位到当前播放句的 `index`。
* **滚动策略**：为避免 React 全页触发 Rerender 导致界面卡顿，利用 Zustand 的非渲染订阅或 Ref 操作，直接驱动 `<ScrollView>` 滚动，让当前句始终保持在屏幕垂直居中 1/3 处。



### 模块三：影子跟读（Shadowing）与配音录制

* **需求描述**：用户可以锁定某一句歌词反复精听，并戴耳机进行配音录制。
* **核心逻辑**：
* **单句循环**：点击歌词某一行，播放器无缝跳转（`seekTo`）到该句起点，并开启 A-B Loop 模式（当进度超过该句 `endTime` 时，自动跳转回 `startTime`）。
* **耳机强检测**：开始录音前，调用原生接口检测用户是否佩戴耳机（避免伴奏外放产生回音噪音）。若未戴耳机，弹窗强提示。
* **伴奏录音同步**：点击录音时，App 播放 `instrumental.mp3`（伴奏），同时调用 `react-native-audio-recorder-player` 录制麦克风输入，保存为 `user_voice.wav`。


* **安卓权限需求**：
* 需动态申请 `RECORD_AUDIO`（麦克风权限）。



### 模块四：本地 FFmpeg 混音与延迟补偿

* **需求描述**：将用户录制的人声与伴奏在本地合成为最终作品，并允许用户微调因蓝牙耳机带来的物理延迟。
* **核心逻辑**：
* **延迟补偿滑块**：界面提供一个 `-300ms` 到 `+300ms` 的滑块（Slider）。
* **混音命令**：调用 `ffmpeg-kit-react-native`，根据滑块值动态设定 `-itsoffset`。
* **FFmpeg 命令行设计**：
```bash
ffmpeg -y -i instrumental.mp3 -itsoffset [滑块秒数] -i user_voice.wav -filter_complex "amix=inputs=2:duration=first" output_work.mp3

```


* **作品归档**：合成成功后，将作品路径和时间写入本地持久化存储。



### 模块五：边缘端（端侧）离线 AI 口语打分

* **需求描述**：不依赖任何云端算力，在本地对用户配音的每个单词进行发音精准度分析。
* **核心逻辑**：
* **模型内置**：将 `sherpa-onnx` 官方推荐的轻量化离线口语评测 ONNX 模型（约 50MB）放置在安卓原生目录 `android/app/src/main/assets/` 下。
* **桥接调用**：当用户结束配音，JS 层将 `user_voice.wav` 的本地绝对路径和该句歌词的英文标准文本（String）传给 Android 原生封装好的 `SherpaOnnxModule`。
* **硬件加速**：开启 Android NNAPI 加速，利用手机 NPU 进行高阶计算。
* **结果着色**：AI 异步返回逐词的打分 JSON，前端拿到数据后，将低于 60 分的单词在歌词面板中**加粗标红**，高于 85 分的**标绿**。



---

## 3. 数据结构与持久化模型 (Storage Schema)

推荐使用基于 C++ 极其轻量的键值对存储 `MMKV` 处理配置，使用 `react-native-quick-sqlite` 处理复杂结构：

### 3.1 歌曲元数据（Songs Table）

```sql
CREATE TABLE IF NOT EXISTS songs (
    id TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    artist TEXT,
    folder_path TEXT NOT NULL,
    high_score REAL DEFAULT 0.0
);

```

### 3.2 离线生词本（Vocabulary Table）

```sql
CREATE TABLE IF NOT EXISTS vocabulary (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    word TEXT UNIQUE NOT NULL,
    context_sentence TEXT, -- 触发该生词的整句歌词
    song_id TEXT,
    add_time INTEGER
);

```

---

## 4. 技术栈推荐配置 (package.json Checklist)

你在初始化 React Native 项目后，可以直接按照以下组合安装依赖：

* **UI 骨架**：`nativewind` + `tailwindcss`
* **状态管理**：`zustand`
* **音频基础**：`react-native-track-player`
* **录音组件**：`react-native-audio-recorder-player`
* **混音引擎**：`ffmpeg-kit-react-native`
* **离线AI底层**：`sherpa-onnx` (需在 Android 原生端配置 AAR 依赖)
* **文件操作**：`react-native-fs`

---

## 5. 开发建议与避坑里程碑

1. **第一步（UI与播放驱动）**：优先用 Zustand 建立播放状态机，把歌词解析和毫秒级同步滚动的算法在纯前端跑通。这是最能立刻看到成果的一步。
2. **第二步（安卓原生桥接）**：先不要上复杂的混音和 AI。用 Android Studio 配合真机，把麦克风权限、外部文件夹读取权限彻底搞定，确保能正常录下一个 WAV 文件。
3. **第三步（FFmpeg集成）**：引入 FFmpeg 进行本地混音。这时候最核心的调试是戴上你的**蓝牙耳机**，测试延迟滑块的功能，确保混音出来的音频人声不滞后。
4. **第四步（AI模型注入）**：最后啃硬骨头，把 ONNX 模型塞进 assets 目录，打通 Java 到 JS 的数据传输，实现点击单词查词和整句发音着色。

