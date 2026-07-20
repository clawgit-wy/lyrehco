# Lemon Tree 测试歌曲包

## 文件清单

```
song_lemon_tree/
├── meta.json          # 歌曲元数据
├── lyrics.lrc         # LRC 歌词（26 行）
├── README.md          # 本文件
```

> 注意：`original.mp3` 和 `instrumental.mp3` 因版权原因不包含在仓库中。
> 测试时请自行放入合法获取的音频文件。

## 测试场景

| 场景 | 步骤 | 预期结果 |
|------|------|---------|
| LRC 解析 | 解析 lyrics.lrc | 26 行歌词，首行 timeMs=0，第二行 timeMs=4000 |
| 元数据提取 | 解析 meta.json | title="Lemon Tree", artist="Fool's Garden" |
| 二分查找 | positionMs=56000 | 返回 index=14 ("I'm turning my head up and down") |
| 歌曲包扫描 | 扫描此目录 | 识别为有效歌曲包（hasLyrics=true） |
| 混音命令 | delayMs=+50 | 生成 `-itsoffset 0.050` 参数 |
| 评分着色 | score=92 | 返回绿色（scoringHigh） |
| 评分着色 | score=55 | 返回红色（scoringLow） |
| 评分着色 | score=70 | 返回橙色（scoringMid） |

## 使用方法

将此文件夹复制到设备的 `Download/LyrEcho/` 目录：

```bash
adb shell mkdir -p /sdcard/Download/LyrEcho/
adb push samples/song_lemon_tree/ /sdcard/Download/LyrEcho/lemon_tree/
```

然后在应用曲库页点击"扫描导入"按钮。
