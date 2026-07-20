# 🔄 LyrEcho 关键用户流程图 (User Flows)

> 配套文档：[design-spec.md](./design-spec.md) · [wireframes.md](./wireframes.md)  
> 所有流程图使用 Mermaid 语法，支持 GitHub / VS Code 预览

---

## 流程索引

- [F01 首次启动与权限申请](#f01-首次启动与权限申请)
- [F02 歌曲包扫描与导入](#f02-歌曲包扫描与导入)
- [F03 歌词同步播放（核心）](#f03-歌词同步播放核心)
- [F04 单句 A-B 循环精听](#f04-单句-a-b-循环精听)
- [F05 影子跟读录音](#f05-影子跟读录音)
- [F06 本地 FFmpeg 混音](#f06-本地-ffmpeg-混音)
- [F07 AI 口语打分着色](#f07-ai-口语打分着色)
- [F08 生词本管理](#f08-生词本管理)
- [F09 错误与降级处理](#f09-错误与降级处理)

---

## F01 首次启动与权限申请

```mermaid
flowchart TD
    A[App 冷启动] --> B{是否首次启动?}
    B -->|否| C[加载本地数据库]
    B -->|是| D[显示欢迎引导页]
    D --> E[解释存储权限用途]
    E --> F[申请 READ_MEDIA_AUDIO]
    F --> G{用户授权?}
    G -->|否| H[显示空曲库 + 引导设置]
    G -->|是| I[扫描 Download/LyrEcho/]
    H --> C
    I --> C
    C --> J[恢复上次播放歌曲]
    J --> K[显示曲库列表 P01]
```

**关键说明**：
- 权限申请遵循"先解释后申请"原则
- 用户拒绝权限不阻塞使用，仅无法扫描本地歌曲
- 麦克风权限延后到首次点击录音按钮时申请（详见 F05）

---

## F02 歌曲包扫描与导入

```mermaid
sequenceDiagram
    participant U as 用户
    participant UI as App UI
    participant FS as react-native-fs
    participant DB as SQLite
    participant PR as PermissionGuard

    U->>UI: 点击 FAB [扫描导入]
    UI->>PR: 检查存储权限
    PR-->>UI: 已授权
    UI->>FS: readDir(Download/LyrEcho/)
    FS-->>UI: 子文件夹列表
    loop 每个文件夹
        UI->>FS: readFile(meta.json)
        FS-->>UI: 元数据 JSON
        UI->>FS: exists(original.mp3)?
        FS-->>UI: true/false
        alt 文件齐全
            UI->>DB: INSERT OR REPLACE songs
            DB-->>UI: 成功
        else 文件缺失
            UI->>UI: 收集错误项
        end
    end
    UI->>UI: 刷新曲库列表
    alt 有错误项
        UI->>U: Snackbar: 3 个文件夹格式不正确
    else 全部成功
        UI->>U: Snackbar: ✓ 已导入 N 首歌
    end
```

**校验规则**：
- `meta.json` 必须包含 `title`、`artist` 字段
- 必须存在 `original.mp3` 或 `instrumental.mp3`
- `lyrics.lrc` 缺失时仍可导入，但播放页不显示歌词

---

## F03 歌词同步播放（核心）

```mermaid
flowchart TD
    A[用户点击歌曲] --> B[P03 全屏播放器]
    B --> C[加载 LRC 文件]
    C --> D{解析成功?}
    D -->|否| E[显示纯文本歌词]
    D -->|是| F[生成 LyricLine 数组]
    F --> G[启动 TrackPlayer]
    G --> H[监听 progress 事件 30ms]
    H --> I[读取当前 position*1000]
    I --> J[二分查找当前行 index]
    J --> K{index 变化?}
    K -->|否| H
    K -->|是| L[Ref 驱动 ScrollView 滚动]
    L --> M[Zustand 非渲染订阅更新 activeIndex]
    M --> N[当前句高亮显示]
    N --> H

    style H fill:#EADDFF
    style J fill:#EADDFF
    style L fill:#EADDFF
```

**性能要点**：
- 30ms 频率 ≈ 33fps，足够流畅且不过度
- 二分查找 O(log n)，500 行歌词仅需 9 次比较
- 通过 Ref 直接驱动 `scrollTo`，避免 React Rerender

---

## F04 单句 A-B 循环精听

```mermaid
stateDiagram-v2
    [*] --> 正常播放
    正常播放 --> 选中句子: 点击歌词行
    选中句子 --> A_B循环: seekTo(startMs)
    A_B循环 --> A_B循环: progress >= endMs
    A_B循环 --> 正常播放: 再次点击 / 点击关闭
    A_B循环 --> 暂停: 点击暂停
    暂停 --> A_B循环: 点击播放

    note right of 选中句子
      标记 abLoop = {startMs, endMs}
      高亮该句边框
    end note

    note right of A_B循环
      每次 progress tick:
      if (position >= endMs) seekTo(startMs)
    end note
```

```mermaid
sequenceDiagram
    participant U as 用户
    participant Player as TrackPlayer
    participant AB as ABLoopController

    U->>Player: 点击歌词行 #5
    Player->>AB: 设置 abLoop = {30000, 35000}
    AB->>Player: seekTo(30s)
    Player-->>U: 开始播放该句
    loop 每 30ms
        Player->>AB: progress event
        AB->>AB: position >= 35s ?
        alt 是
            AB->>Player: seekTo(30s)
        else 否
            AB-->>Player: 继续
        end
    end
```

---

## F05 影子跟读录音

```mermaid
flowchart TD
    A[点击 🎤 录音按钮] --> B{麦克风权限?}
    B -->|未授权| C[申请 RECORD_AUDIO]
    C --> D{用户授权?}
    D -->|否| E[提示去设置开启]
    D -->|是| F{耳机检测}
    B -->|已授权| F
    F --> G[HeadsetDetectModule.isConnected]
    G --> H{已戴耳机?}
    H -->|否| I[弹窗强提示]
    I --> J{用户选择?}
    J -->|我知道了| K[中止录音流程]
    J -->|仍要录音| L[继续]
    H -->|是| L
    L --> M[切换至 instrumental.mp3]
    M --> N[启动 AudioRecorder]
    N --> O[显示 P04 录音浮层]
    O --> P{用户操作?}
    P -->|暂停| Q[暂停录制 + 暂停伴奏]
    Q --> O
    P -->|停止| R[保存 user_voice.wav]
    R --> S[关闭浮层]
    S --> T[触发 F07 AI 评分]

    style I fill:#FFCDD2
    style T fill:#C8E6C9
```

**关键设计**：
- 录音与伴奏必须同步启动（误差 < 50ms）
- 录音文件命名 `rec_<songId>_<lineIndex>_<timestamp>.wav`
- 录音期间禁止页面跳转，防止 TrackPlayer 状态混乱

---

## F06 本地 FFmpeg 混音

```mermaid
flowchart TD
    A[点击立即混音] --> B[P05 混音配置页]
    B --> C[读取 user_voice.wav]
    C --> D[读取 instrumental.mp3]
    D --> E[用户调整延迟滑块]
    E --> F[预览 FFmpeg 命令]
    F --> G[点击开始混音]
    G --> H[FFmpegKit.executeAsync]
    H --> I{返回码?}
    I -->|0 成功| J[写入 works 表]
    J --> K[显示作品路径]
    K --> L[Snackbar: ✓ 混音完成]
    L --> M{试听?}
    M -->|是| N[TrackPlayer 播放作品]
    M -->|否| O[返回播放器]
    I -->|非0 失败| P[保留原始录音]
    P --> Q[显示 FFmpeg 日志]
    Q --> R[引导用户调整参数重试]

    style H fill:#EADDFF
    style J fill:#C8E6C9
    style P fill:#FFCDD2
```

**FFmpeg 命令生成示例**：

```bash
# delayMs = +50 (人声延后 50ms)
ffmpeg -y \
  -i /path/to/instrumental.mp3 \
  -itsoffset 0.050 \
  -i /path/to/user_voice.wav \
  -filter_complex "amix=inputs=2:duration=first" \
  /path/to/works/work_1718006400.mp3
```

---

## F07 AI 口语打分着色

```mermaid
sequenceDiagram
    participant U as 用户
    participant JS as JS Layer
    participant Native as SherpaOnnxModule
    participant Model as ONNX Model
    participant DB as SQLite

    U->>JS: 录音停止
    JS->>JS: 获取 wav 路径 + 当前行文本
    JS->>Native: score(wavPath, text, callback)
    Native->>Native: 检查模型是否加载
    alt 模型未加载
        Native->>Native: 从 assets 解压到缓存
        Native->>Native: 配置 NNAPI 加速
        Native->>Native: 加载 ONNX 模型
    end
    Native->>Model: 提取特征 + 强制对齐
    Model-->>Native: 音素级对齐结果
    Native->>Native: 计算逐词得分
    Native-->>JS: callback([{word, score, start, end}, ...])
    JS->>DB: INSERT word_scores
    JS->>JS: 着色映射 (红/橙/绿)
    JS->>U: 显示 P06 评分结果页

    Note over JS,Native: 整个过程无网络请求
    Note over Native,Model: NNAPI 加速，耗时 ≤ 3s
```

**评分着色映射逻辑**：

```mermaid
flowchart LR
    A[WordScore] --> B{score 范围}
    B -->|score < 60| C[红色 #D32F2F + 加粗]
    B -->|60 ≤ score < 85| D[橙色 #F57C00]
    B -->|score ≥ 85| E[绿色 #388E3C + 加粗]
    C --> F[加入待提升列表]
    D --> G[普通显示]
    E --> H[加入优良列表]
```

**超时降级**：
- 若 3 秒内 AI 未返回，显示"评分生成中..." Loading
- 若 10 秒仍未返回，降级显示原始歌词（不着色）+ Snackbar 提示"AI 评分超时"

---

## F08 生词本管理

```mermaid
flowchart TD
    A[用户长按歌词中的单词] --> B[弹出行菜单]
    B --> C{选择操作}
    C -->|加入生词本| D[读取整句作为上下文]
    D --> E[INSERT INTO vocabulary]
    E --> F{word 已存在?}
    F -->|是| G[Snackbar: 已在生词本中]
    F -->|否| H[Snackbar: ✓ 已加入]
    C -->|取消| I[关闭菜单]

    J[进入生词本 P07] --> K[查询 vocabulary 表]
    K --> L[渲染列表]
    L --> M{用户操作?}
    M -->|点击生词| N[展开原句 + 播放片段]
    M -->|左滑| O[删除]
    M -->|右滑| P[标记已掌握]
    M -->|导出| Q[生成 TXT 文件]
```

---

## F09 错误与降级处理

```mermaid
flowchart TD
    A[操作触发] --> B{调用类型}
    B -->|权限| C[引导至系统设置]
    B -->|文件 IO| D[Snackbar 提示 + 写入日志]
    B -->|原生模块| E[Try-Catch 捕获]
    B -->|AI 评分| F[超时降级]
    B -->|FFmpeg| G[显示返回码 + 日志]

    E --> H{模块不可用?}
    H -->|是| I[禁用功能 + 灰显按钮]
    H -->|否| J[重试一次]

    F --> K{10s 内返回?}
    K -->|是| L[正常显示]
    K -->|否| M[降级显示无着色]
    M --> N[Snackbar: AI 评分超时]

    style I fill:#FFCDD2
    style N fill:#FFE0B2
    style L fill:#C8E6C9
```

### 错误码与提示对照表

| 错误码 | 场景 | 用户提示 | 降级动作 |
|--------|------|----------|----------|
| `E_PERMISSION_AUDIO` | 麦克风被拒 | "需要麦克风权限才能录音" | 跳转系统设置 |
| `E_PERMISSION_STORAGE` | 存储被拒 | "需要存储权限扫描歌曲" | 跳转系统设置 |
| `E_HEADSET_NOT_CONNECTED` | 未戴耳机 | "请佩戴耳机避免回音" | 阻止录音 |
| `E_LRC_PARSE` | LRC 格式错误 | "歌词文件格式错误" | 显示纯文本 |
| `E_FFMPEG_FAILED` | 混音失败 | "混音失败，已保留录音" | 保留 WAV |
| `E_AI_TIMEOUT` | AI 超时 | "AI 评分超时" | 不着色显示 |
| `E_AI_MODEL_LOAD` | 模型加载失败 | "AI 模型异常" | 禁用打分功能 |
| `E_DB_CORRUPT` | 数据库损坏 | "数据损坏，已重置" | 重建表结构 |

---

## 流程图版本记录

| 版本 | 日期 | 变更 |
|------|------|------|
| v1.0 | 2026-07-19 | 初版，覆盖 F01-F09 |
