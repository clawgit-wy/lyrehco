# 歌曲包格式说明

将一个文件夹放入 `Download/LyrEcho/` 即可被 App 识别为歌曲包。

## 文件结构

```
Download/LyrEcho/
├── yesterday_once_more/      ← 文件夹名（建议英文/拼音）
│   ├── meta.json             ← 元数据（必需）
│   ├── original.mp3          ← 原唱（必需）
│   ├── instrumental.mp3      ← 伴奏（影子跟读时使用，必需）
│   └── lyrics.lrc            ← 歌词（LRC 格式，必需）
└── hey_jude/
    └── ...
```

## meta.json 格式

```json
{
  "title": "Yesterday Once More",
  "artist": "Carpenters",
  "album": "Now & Then",
  "year": 1973
}
```

- `title`（必填）：歌曲标题，会显示在曲库列表
- `artist`（可选）：歌手
- `album`（可选）：专辑
- `year`（可选）：发行年份

## lyrics.lrc 格式

标准 LRC 文本格式，时间戳精度到毫秒：

```
[ti:歌曲名]
[ar:歌手]
[00:00.00]第一句歌词
[00:08.50]第二句歌词
[01:23.45]第三句歌词
```

- 时间戳 `[mm:ss.xx]` 表示该句的开始时间
- 同一行可有多个时间戳：`[00:01.00][00:15.00] 重复句`
- `[ti:]`、`[ar:]` 等元数据行可选

## 获取伴奏的方法

1. 使用 Audacity 等工具对原曲做人声消除
2. 从伴奏网站下载（注意版权）
3. 自己演奏/录制

## 示例

本目录下的 `song_yesterday/` 是一个示例歌曲包（不含音频文件，需自行放入 `original.mp3` 和 `instrumental.mp3`）。
