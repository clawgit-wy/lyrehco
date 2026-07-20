# 🎨 LyrEcho 安卓应用设计规范文档 (Design Specification)

> 文档版本：v1.0  
> 适用平台：Android 8.0 (API 26) 及以上  
> 设计标准：Material Design 3 (Material You)  
> 配套文档：[wireframes.md](./wireframes.md) · [user-flows.md](./user-flows.md) · [prototype.html](../prototype.html)

---

## 目录

1. [设计概览](#1-设计概览)
2. [用户角色与场景](#2-用户角色与场景)
3. [信息架构图](#3-信息架构图)
4. [应用架构方案](#4-应用架构方案)
5. [界面设计规范](#5-界面设计规范)
6. [主要页面与交互逻辑](#6-主要页面与交互逻辑)
7. [数据模型设计](#7-数据模型设计)
8. [技术选型与实现路径](#8-技术选型与实现路径)
9. [非功能性需求与约束](#9-非功能性需求与约束)
10. [开发里程碑](#10-开发里程碑)

---

## 1. 设计概览

### 1.1 设计目标

| 维度 | 目标 |
|------|------|
| **功能完整性** | 覆盖 PRD 五大模块（导入/同步/录音/混音/AI打分） |
| **离线优先** | 零网络依赖，飞行模式下全功能可用 |
| **性能体验** | 歌词同步 ≤ 30ms 延迟；混音 ≤ 5s 完成；AI 打分 ≤ 3s |
| **安卓原生感** | 严格遵循 Material Design 3，支持动态取色 |
| **可访问性** | 触摸目标 ≥ 48dp；支持系统字体缩放；对比度 ≥ 4.5:1 |

### 1.2 设计原则

1. **沉浸式听歌**：播放界面去芜存菁，歌词为视觉主角
2. **单手可达**：核心操作（录音/播放/暂停）集中在屏幕底部 1/3
3. **状态显性**：录音、混音、AI 评分等耗时操作必须有进度反馈
4. **错误预防**：未戴耳机禁止录音；混音前自动备份原始人声

---

## 2. 用户角色与场景

### 2.1 用户角色

LyrEcho 是单用户本地应用，无角色权限划分，但可按使用情境区分模式：

| 模式 | 描述 | 主要操作 |
|------|------|----------|
| **听歌模式（Listener）** | 被动欣赏并精读歌词 | 浏览曲库、播放、A-B 循环、查生词 |
| **跟读模式（Shadowing）** | 主动口语练习 | 单句循环、戴耳机录音、回放对比 |
| **创作模式（Creator）** | 混音产出作品 | 延迟补偿、FFmpeg 混音、作品归档 |
| **学习模式（Learner）** | 复盘发音问题 | 查看 AI 评分、复习生词本 |

### 2.2 典型使用场景

- **场景 A**：通勤地铁（无网络）→ 打开 App 听英文歌 → 点击生词加入生词本
- **场景 B**：戴蓝牙耳机家中 → 选定一句难句 → 反复跟读录音 → AI 打分着色
- **场景 C**：完整跟唱一首歌 → 调整延迟补偿滑块 → 本地混音导出作品

---

## 3. 信息架构图

```mermaid
graph TD
    A[LyrEcho App] --> B[曲库 Library]
    A --> C[播放器 Player]
    A --> D[生词本 Vocabulary]
    A --> E[作品 Works]
    A --> F[设置 Settings]

    B --> B1[歌曲列表]
    B --> B2[扫描导入]
    B --> B3[元数据详情]

    C --> C1[歌词同步视图]
    C --> C2[播放控制条]
    C --> C3[A-B 循环]
    C --> C4[录音面板]
    C --> C5[延迟补偿]
    C --> C6[AI 打分着色]

    D --> D1[生词列表]
    D --> D2[原句上下文]
    D --> D3[删除/导出]

    E --> E1[作品列表]
    E --> E2[播放试听]
    E --> E3[重新混音]

    F --> F1[音频源路径]
    F --> F2[默认延迟]
    F --> F3[AI 模型状态]
    F --> F4[关于/隐私]
```

### 3.1 导航结构（底部 Tab + 二级页面）

```
┌─────────────────────────────────────┐
│  顶部 AppBar（页面标题/操作）         │
├─────────────────────────────────────┤
│                                     │
│         页面内容区                   │
│                                     │
├─────────────────────────────────────┤
│  [曲库] [生词本] [作品] [设置]        │ ← BottomNavigation
└─────────────────────────────────────┘
```

播放器作为全局浮层（Mini Player）常驻底部 Tab 上方，点击展开为全屏播放视图。

---

## 4. 应用架构方案

### 4.1 整体分层架构

```
┌──────────────────────────────────────────────────┐
│   Presentation Layer (React Native + NativeWind) │
│  ┌──────────┬──────────┬──────────┬───────────┐  │
│  │ Library  │ Player   │ Vocab    │ Settings  │  │
│  └──────────┴──────────┴──────────┴───────────┘  │
├──────────────────────────────────────────────────┤
│   State Layer (Zustand Stores)                   │
│  ┌────────────┬─────────────┬─────────────────┐  │
│  │ playerStore│ libraryStore│ recordingStore  │  │
│  └────────────┴─────────────┴─────────────────┘  │
├──────────────────────────────────────────────────┤
│   Domain Layer (Business Logic / Hooks)          │
│  ┌───────────┬───────────┬────────────────────┐  │
│  │ LyricSync │ ABLoop    │ MixdownService     │  │
│  │ Engine    │ Controller│                    │  │
│  └───────────┴───────────┴────────────────────┘  │
├──────────────────────────────────────────────────┤
│   Data Layer                                      │
│  ┌────────────┬───────────────┬────────────────┐  │
│  │ SQLite     │ MMKV          │ File System    │  │
│  │ (songs/voc)│ (configs)     │ (audio/wav)    │  │
│  └────────────┴───────────────┴────────────────┘  │
├──────────────────────────────────────────────────┤
│   Native Bridge Layer                            │
│  ┌──────────────┬──────────────┬───────────────┐  │
│  │ TrackPlayer  │ AudioRecorder│ FFmpegKit     │  │
│  │ (RN)         │ (RN)         │ (RN)          │  │
│  ├──────────────┼──────────────┼───────────────┤  │
│  │ SherpaOnnx   │ HeadsetDetect│ Permission    │  │
│  │ (Native Mod) │ (Native Mod) │ (RN)          │  │
│  └──────────────┴──────────────┴───────────────┘  │
└──────────────────────────────────────────────────┘
```

### 4.2 关键模块职责

| 模块 | 职责 | 关键技术 |
|------|------|----------|
| `LyricSyncEngine` | LRC 解析 + 30ms 轮询 + 二分查找 | Hook + Ref + Zustand 订阅 |
| `ABLoopController` | 单句循环边界检测与 seekTo | TrackPlayer.ProgressEvent |
| `RecordingService` | 伴奏播放与麦克风录音同步 | react-native-audio-recorder-player |
| `MixdownService` | 调用 FFmpeg 命令行混音 | ffmpeg-kit-react-native |
| `ScoringService` | 桥接 sherpa-onnx 返回逐词得分 | NativeModules + NativeEventEmitter |
| `PermissionGuard` | 动态申请麦克风/存储权限 | react-native-permissions |

### 4.3 状态机：录音流程

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> CheckingHeadset: 点击录音
    CheckingHeadset --> Denied: 未戴耳机
    Denied --> Idle: 关闭弹窗
    CheckingHeadset --> Ready: 已戴耳机
    Ready --> Recording: 启动伴奏+麦克风
    Recording --> Stopped: 点击停止
    Stopped --> Mixing: 触发 FFmpeg
    Mixing --> Scoring: 混音完成
    Scoring --> Result: AI 返回结果
    Result --> Idle: 用户确认
    Scoring --> Result: 超时降级显示
```

---

## 5. 界面设计规范

### 5.1 设计令牌（Design Tokens）

#### 色板（Material 3 Tonal Palette，主色取自"音乐"语义的紫罗兰）

| Token | 颜色 | Hex | 用途 |
|-------|------|-----|------|
| `primary` | 紫 | `#6750A4` | 主按钮、激活态 |
| `onPrimary` | 白 | `#FFFFFF` | 主色上的文字 |
| `primaryContainer` | 浅紫 | `#EADDFF` | 选中行背景 |
| `surface` | 暗灰 | `#1C1B1F` | 播放器背景（深色模式） |
| `surfaceVariant` | 灰 | `#CAC4D0` | 卡片背景 |
| `error` | 红 | `#B3261E` | 低分单词、错误状态 |
| `scoringLow` | 红 | `#D32F2F` | AI 评分 < 60 |
| `scoringMid` | 橙 | `#F57C00` | 60 ≤ 评分 < 85 |
| `scoringHigh` | 绿 | `#388E3C` | AI 评分 ≥ 85 |

#### 排版（Roboto + 思源黑体）

| 类型 | 字号 | 字重 | 行高 | 用途 |
|------|------|------|------|------|
| `displayLarge` | 32sp | 700 | 40sp | 当前播放歌词句 |
| `titleLarge` | 22sp | 600 | 28sp | 页面标题 |
| `bodyLarge` | 16sp | 400 | 24sp | 列表项主文本 |
| `bodyMedium` | 14sp | 400 | 20sp | 辅助文本 |
| `labelSmall` | 11sp | 500 | 16sp | 时间戳/标签 |

#### 间距与圆角

- 基准间距单位：4dp
- 卡片圆角：`Medium = 12dp`，`Large = 16dp`，`ExtraLarge = 28dp`
- 屏幕边距：左右 16dp，上下 12dp
- 触摸目标最小：48dp × 48dp

### 5.2 组件规范

#### 按钮（Button）

| 类型 | 使用场景 | 规格 |
|------|----------|------|
| `Filled` | 主要 CTA（开始录音、开始混音） | 高 48dp，圆角 12dp |
| `Tonal` | 次要操作（保存、归档） | 同上，背景 primaryContainer |
| `Outlined` | 取消、删除 | 同上，仅边框 |
| `Icon` | 播放/暂停/上一句/下一句 | 48dp × 48dp |

#### 歌词行（LyricLine Item）

```
┌─────────────────────────────────────┐
│  ▸ This is the current line         │  ← 当前句：24sp 紫色加粗
│    The previous line                │  ← 已唱：14sp 灰色 50% 透明
│    The next line                    │  ← 未唱：14sp 灰色 80%
└─────────────────────────────────────┘
```

#### 录音浮层（Recording Sheet）

- 高度：屏幕 60%
- 顶部：脉冲圆环动画（红色，频率 1Hz）
- 中部：实时波形（来自麦克风振幅）
- 底部：停止按钮 + 已录时长 `00:12.34`

### 5.3 动效规范

| 交互 | 动效 | 时长/曲线 |
|------|------|-----------|
| 页面切换 | 共享元素过渡 + 淡入淡出 | 300ms Emphasized |
| 歌词滚动 | ScrollView 平滑滚动至居中 | 200ms EaseOut |
| 录音脉冲 | Scale 1.0 → 1.2 + Opacity | 1000ms 循环 |
| 进度条 | LinearProgress 缓动 | 跟随 30ms tick |
| 错误抖动 | ShakeAnimation | 300ms |

---

## 6. 主要页面与交互逻辑

> 详细线框图见 [wireframes.md](./wireframes.md)；用户流程见 [user-flows.md](./user-flows.md)

### 6.1 页面清单

| 编号 | 页面 | 路由 | 主要功能 |
|------|------|------|----------|
| P01 | 曲库列表 | `/library` | 展示本地歌曲，扫描导入 |
| P02 | 歌曲详情 | `/library/:id` | 元数据 + 进入播放 |
| P03 | 全屏播放器 | `/player/:id` | 歌词同步 + 录音入口 |
| P04 | 录音浮层 | Sheet | 伴奏录音 |
| P05 | 混音配置 | `/player/:id/mix` | 延迟补偿滑块 |
| P06 | AI 评分结果 | Sheet | 逐词着色 + 总分 |
| P07 | 生词本 | `/vocabulary` | 生词列表 + 上下文 |
| P08 | 作品库 | `/works` | 混音作品列表 |
| P09 | 设置 | `/settings` | 路径、权限、模型状态 |

### 6.2 核心交互逻辑

#### 6.2.1 歌词同步滚动（LyricSyncEngine）

```typescript
// 伪代码：30ms 高频更新
TrackPlayer.addEventListener('progress-updated', async (event) => {
  const positionMs = event.position * 1000;
  // 二分查找当前行
  const newIndex = binarySearchLyric(lyrics, positionMs);
  if (newIndex !== currentIndexRef.current) {
    currentIndexRef.current = newIndex;
    // 通过 Ref 直接驱动 ScrollView 滚动，避免 Rerender
    scrollViewRef.current?.scrollTo({
      y: newIndex * LINE_HEIGHT - SCREEN_HEIGHT / 3,
      animated: true,
    });
    // 非渲染订阅更新高亮状态
    useLyricStore.getState().setActiveIndex(newIndex);
  }
});
```

#### 6.2.2 单句 A-B 循环

```typescript
TrackPlayer.addEventListener('progress-updated', (event) => {
  if (!abLoopRef.current) return;
  const { startMs, endMs } = abLoopRef.current;
  if (event.position * 1000 >= endMs) {
    TrackPlayer.seekTo(startMs / 1000);
  }
});
```

#### 6.2.3 耳机检测强校验

```typescript
async function startRecording() {
  const isWiredOrBT = await HeadsetDetectModule.isConnected();
  if (!isWiredOrBT) {
    showDialog({
      title: '请佩戴耳机',
      content: '录音需要佩戴有线或蓝牙耳机，避免伴奏外放产生回音。',
      actions: [{ text: '我知道了' }],
    });
    return;
  }
  // 进入录音流程
}
```

#### 6.2.4 AI 评分着色

```typescript
// 评分结果数据结构
type WordScore = {
  word: string;
  startMs: number;
  endMs: number;
  score: number;        // 0-100
  phonemeErrors?: string[];
};

function colorForScore(score: number): string {
  if (score < 60) return '#D32F2F'; // 红
  if (score >= 85) return '#388E3C'; // 绿
  return '#F57C00';                  // 橙
}
```

---

## 7. 数据模型设计

### 7.1 实体关系图（ER Diagram）

```mermaid
erDiagram
    SONGS ||--o{ VOCABULARY : "触发"
    SONGS ||--o{ WORKS : "产出"
    SONGS ||--o{ RECORDINGS : "包含"
    SONGS ||--|| LYRICS : "对应"
    RECORDINGS ||--o| WORD_SCORES : "评分"

    SONGS {
        text id PK
        text title
        text artist
        text folder_path
        real high_score
        integer added_at
    }
    VOCABULARY {
        integer id PK
        text word
        text context_sentence
        text song_id FK
        integer add_time
    }
    WORKS {
        text id PK
        text song_id FK
        text output_path
        real delay_ms
        integer created_at
        real duration
    }
    RECORDINGS {
        text id PK
        text song_id FK
        text wav_path
        integer line_index
        integer created_at
    }
    WORD_SCORES {
        integer id PK
        text recording_id FK
        text word
        integer start_ms
        integer end_ms
        real score
    }
    LYRICS {
        text song_id PK_FK
        text raw_lrc
        text json_path
    }
```

### 7.2 SQL DDL（基于 react-native-quick-sqlite）

```sql
-- 歌曲表（PRD 3.1 扩展）
CREATE TABLE IF NOT EXISTS songs (
    id TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    artist TEXT,
    folder_path TEXT NOT NULL,
    duration_ms INTEGER DEFAULT 0,
    high_score REAL DEFAULT 0.0,
    added_at INTEGER DEFAULT (strftime('%s','now') * 1000)
);

-- 生词本（PRD 3.2）
CREATE TABLE IF NOT EXISTS vocabulary (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    word TEXT UNIQUE NOT NULL,
    context_sentence TEXT,
    song_id TEXT,
    add_time INTEGER DEFAULT (strftime('%s','now') * 1000),
    FOREIGN KEY (song_id) REFERENCES songs(id) ON DELETE SET NULL
);
CREATE INDEX IF NOT EXISTS idx_vocab_word ON vocabulary(word);
CREATE INDEX IF NOT EXISTS idx_vocab_song ON vocabulary(song_id);

-- 作品表（新增）
CREATE TABLE IF NOT EXISTS works (
    id TEXT PRIMARY KEY,
    song_id TEXT NOT NULL,
    output_path TEXT NOT NULL,
    delay_ms REAL DEFAULT 0,
    duration_ms INTEGER,
    created_at INTEGER DEFAULT (strftime('%s','now') * 1000),
    FOREIGN KEY (song_id) REFERENCES songs(id) ON DELETE CASCADE
);

-- 录音片段表（新增，对应单句录音）
CREATE TABLE IF NOT EXISTS recordings (
    id TEXT PRIMARY KEY,
    song_id TEXT NOT NULL,
    line_index INTEGER NOT NULL,
    wav_path TEXT NOT NULL,
    duration_ms INTEGER,
    created_at INTEGER DEFAULT (strftime('%s','now') * 1000),
    FOREIGN KEY (song_id) REFERENCES songs(id) ON DELETE CASCADE
);

-- 单词评分表（新增，AI 返回结果）
CREATE TABLE IF NOT EXISTS word_scores (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    recording_id TEXT NOT NULL,
    word TEXT NOT NULL,
    start_ms INTEGER,
    end_ms INTEGER,
    score REAL NOT NULL,
    phoneme_errors TEXT, -- JSON 数组字符串
    created_at INTEGER DEFAULT (strftime('%s','now') * 1000),
    FOREIGN KEY (recording_id) REFERENCES recordings(id) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_ws_recording ON word_scores(recording_id);
```

### 7.3 MMKV 键值对配置

| Key | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `audio_source_path` | string | `/storage/emulated/0/Download/LyrEcho/` | 歌曲包扫描根目录 |
| `default_delay_ms` | number | `0` | 默认延迟补偿值 |
| `last_played_song_id` | string | `''` | 启动恢复播放 |
| `playback_rate` | number | `1.0` | 播放倍速 |
| `scoring_threshold_low` | number | `60` | 红色阈值 |
| `scoring_threshold_high` | number | `85` | 绿色阈值 |
| `theme_mode` | string | `system` | `light` / `dark` / `system` |
| `ai_model_status` | string | `unknown` | `loaded` / `failed` / `unknown` |

### 7.4 文件目录结构

```
/storage/emulated/0/Download/LyrEcho/      ← 用户投放歌曲包
├── song_001/
│   ├── original.mp3
│   ├── instrumental.mp3
│   ├── lyrics.lrc
│   └── meta.json
└── song_002/
    └── ...

/data/data/com.lyrecho.app/files/          ← App 私有目录
├── recordings/                             ← 用户录音 WAV
│   └── rec_<timestamp>.wav
├── works/                                  ← 混音作品
│   └── work_<timestamp>.mp3
├── cache/                                  ← 临时文件
└── db/lyrecho.sqlite                       ← SQLite 数据库

android/app/src/main/assets/                ← 内置资源
└── sherpa_onnx_models/                     ← AI 模型
    ├── model.onnx
    ├── tokens.txt
    └── ...
```

---

## 8. 技术选型与实现路径

### 8.1 技术栈总览

| 层 | 技术 | 版本 | 选型理由 |
|----|------|------|----------|
| 框架 | React Native | 0.74+ | 跨平台、JS Bridge 性能可接受 |
| 语言 | TypeScript | 5.x | 类型安全，降低 RN 动态错误 |
| UI | NativeWind + TailwindCSS | 4.x | 原生化样式系统，符合 Material |
| 状态 | Zustand | 4.x | 轻量、非渲染订阅适合高频更新 |
| 路由 | React Navigation | 6.x | 安卓原生返回手势支持 |
| 音频 | react-native-track-player | 3.x | 进度事件 30ms 可达 |
| 录音 | react-native-audio-recorder-player | 3.x | WAV 录制支持 |
| 混音 | ffmpeg-kit-react-native | 6.x | 离线 FFmpeg 命令行 |
| AI | sherpa-onnx (Android AAR) | 1.10+ | 端侧 ONNX 推理 + NNAPI |
| 文件 | react-native-fs | 2.x | 扫描本地目录 |
| 数据库 | react-native-quick-sqlite | 8.x | JSI 同步调用，性能优 |
| KV | react-native-mmkv | 2.x | C++ 实现，毫秒级读写 |
| 权限 | react-native-permissions | 4.x | 统一权限申请流程 |

### 8.2 原生模块清单

需要自行编写或封装的原生模块：

| 模块名 | 平台 | 接口签名 | 用途 |
|--------|------|----------|------|
| `HeadsetDetectModule` | Android Native | `isConnected(): Promise<boolean>` | 检测有线/蓝牙耳机 |
| `SherpaOnnxModule` | Android Native | `score(audioPath: string, text: string, callback: (result: WordScore[]) => void): void` | 调用 ONNX 模型 |
| `NNApiHelper` | Android Native | 内部启用 | 启用 NNAPI 硬件加速 |

#### `SherpaOnnxModule` Java 实现要点

```java
public class SherpaOnnxModule extends ReactContextBaseJavaModule {
    private OfflineSpeechLanguageModel model;

    @ReactMethod
    public void score(String audioPath, String text, Callback callback) {
        // 1. 加载 assets 下的 ONNX 模型（首次调用时懒加载）
        // 2. 配置 NNAPI 加速
        // 3. 读取 WAV 文件 → 提取特征
        // 4. 与 text 强制对齐，输出逐词得分
        // 5. callback.invoke(parseWordScores(alignmentResult));
    }
}
```

### 8.3 关键算法实现路径

#### 8.3.1 LRC 解析器

```typescript
const LRC_REGEX = /\[(\d{2}):(\d{2})\.(\d{2,3})\](.*)/;

function parseLRC(content: string): LyricLine[] {
  return content.split('\n')
    .map(line => LRC_REGEX.exec(line))
    .filter(Boolean)
    .map(match => ({
      timeMs: (+match[1]) * 60_000 + (+match[2]) * 1000 + (+match[3].padEnd(3, '0')),
      text: match[4].trim(),
    }))
    .sort((a, b) => a.timeMs - b.timeMs);
}
```

#### 8.3.2 二分查找当前行

```typescript
function binarySearchLyric(lyrics: LyricLine[], positionMs: number): number {
  let lo = 0, hi = lyrics.length - 1, ans = 0;
  while (lo <= hi) {
    const mid = (lo + hi) >> 1;
    if (lyrics[mid].timeMs <= positionMs) {
      ans = mid;
      lo = mid + 1;
    } else {
      hi = mid - 1;
    }
  }
  return ans;
}
```

#### 8.3.3 FFmpeg 混音命令（带延迟补偿）

```typescript
async function mixdown(
  instrumentalPath: string,
  vocalPath: string,
  outputPath: string,
  delayMs: number,
): Promise<void> {
  // delayMs > 0：人声延后；< 0：人声提前
  const offsetSec = (delayMs / 1000).toFixed(3);
  const cmd = [
    '-y',
    '-i', instrumentalPath,
    '-itsoffset', offsetSec,
    '-i', vocalPath,
    '-filter_complex', 'amix=inputs=2:duration=first',
    outputPath,
  ];
  await FFmpegKit.executeAsync(cmd.join(' '));
}
```

### 8.4 权限申请策略

| 权限 | 时机 | Android 版本 |
|------|------|--------------|
| `READ_EXTERNAL_STORAGE` | 首次进入曲库 | < API 33 |
| `READ_MEDIA_AUDIO` | 首次进入曲库 | ≥ API 33 |
| `RECORD_AUDIO` | 首次点击录音按钮 | 全版本 |
| `POST_NOTIFICATIONS` | App 启动后台播放 | ≥ API 33 |
| `FOREGROUND_SERVICE` | 后台播放 | 全版本 |

使用 `react-native-permissions` 统一封装，遵循"先解释 → 后申请 → 拒则引导设置"模式。

---

## 9. 非功能性需求与约束

### 9.1 性能指标

| 指标 | 目标值 | 验证方式 |
|------|--------|----------|
| 歌词同步延迟 | ≤ 30ms | TrackPlayer 进度事件 |
| 歌词滚动 FPS | ≥ 60 | ScrollView scrollTo 不触发 Rerender |
| 启动到首屏可交互 | ≤ 1.5s | 冷启动测试 |
| AI 模型加载 | ≤ 2s（懒加载首次） | 首次打分时 |
| 单次混音耗时 | ≤ 5s（3 分钟歌曲） | FFmpegKit.executeAsync |
| 单次 AI 打分 | ≤ 3s（单句 5 秒音频） | SherpaOnnxModule.score |
| 内存峰值 | ≤ 300MB | Android Profiler |

### 9.2 可靠性约束

- **零崩溃**：所有原生桥接调用必须 try-catch 并降级
- **数据完整**：混音失败时保留 `user_voice.wav` 原始文件
- **离线可用**：除 Onnx 模型首次解压外，全程无网络
- **存储限额**：单个作品 ≤ 10MB；自动清理 30 天前的临时录音

### 9.3 安全与隐私

- 不收集任何用户数据，不上传任何文件
- 录音文件仅存于 App 私有目录，不对外暴露
- AI 模型与音频数据不离开设备
- 在设置页明示《隐私政策》：零网络、零收集

### 9.4 兼容性

- 最低 Android 8.0 (API 26)
- 目标 Android 14 (API 34)
- 支持 ARM64 / ARMv7 架构
- 适配刘海屏、折叠屏、深色模式

---

## 10. 开发里程碑

| 里程碑 | 内容 | 验收标准 |
|--------|------|----------|
| M1 - UI 骨架 | 曲库/播放器/生词本/设置 4 Tab + 路由 | 4 个空页面可切换 |
| M2 - 歌词同步引擎 | LRC 解析 + 30ms 同步 + 二分查找 | 真机播放歌词丝滑滚动 |
| M3 - 权限与录音 | 麦克风/存储权限 + 耳机检测 + WAV 录制 | 真机戴耳机录下 WAV |
| M4 - FFmpeg 混音 | 延迟滑块 + amix 命令 + 作品归档 | 蓝牙耳机测试人声不滞后 |
| M5 - AI 评分 | sherpa-onnx 集成 + 逐词着色 | 真机返回得分 JSON |
| M6 - 打磨发布 | 动效、深色模式、可访问性、性能调优 | 通过 Material 3 检查清单 |

---

## 附录 A：Material 3 合规检查清单

- [x] 使用 Dynamic Color（Android 12+ 自动取色）
- [x] 支持深色/浅色/跟随系统
- [x] 所有按钮高度 ≥ 48dp
- [x] 文本对比度 WCAG AA（≥ 4.5:1）
- [x] 使用 `MaterialAlertDialog` 而非自定义弹窗
- [x] 顶部使用 `LargeTopAppBar`，底部使用 `NavigationBar`
- [x] Sheet 使用 `ModalBottomSheet` 规范
- [x] 列表项使用 `ListItem` 组件

## 附录 B：术语表

| 术语 | 含义 |
|------|------|
| LRC | LyRIC 文本格式，含时间戳的歌词 |
| A-B Loop | 在 A 点与 B 点之间循环播放 |
| Shadowing | 影子跟读法，跟原声几乎同步地模仿发音 |
| itsoffset | FFmpeg 输入时间偏移参数 |
| NNAPI | Android Neural Networks API，端侧硬件加速 |
| ONNX | Open Neural Network Exchange 跨框架模型格式 |

---

**文档维护**：本规范随 PRD 变更同步更新，最新版本位于 `docs/design-spec.md`。
