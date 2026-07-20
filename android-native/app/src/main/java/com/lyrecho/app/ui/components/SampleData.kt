package com.lyrecho.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lyrecho.app.data.db.entity.SongEntity
import com.lyrecho.app.data.db.entity.VocabEntity
import com.lyrecho.app.data.db.entity.WorkEntity

/**
 * 示例数据（对齐 prototype.js 的 songs/vocabData）
 * 当数据库为空时展示，验证 UI 像素级还原
 */
object SampleData {
    val songs = listOf(
        SongEntity(
            id = "yesterday_once_more",
            title = "Yesterday Once More",
            artist = "Carpenters",
            folderPath = "",
            originalPath = null,
            lyricsPath = null,
            durationMs = 228_000L,
            highScore = 92f,
        ),
        SongEntity(
            id = "hey_jude",
            title = "Hey Jude",
            artist = "The Beatles",
            folderPath = "",
            originalPath = null,
            lyricsPath = null,
            durationMs = 273_000L,
            highScore = 78f,
        ),
        SongEntity(
            id = "shape_of_you",
            title = "Shape of You",
            artist = "Ed Sheeran",
            folderPath = "",
            originalPath = null,
            lyricsPath = null,
            durationMs = 234_000L,
            highScore = 86f,
        ),
        SongEntity(
            id = "imagine",
            title = "Imagine",
            artist = "John Lennon",
            folderPath = "",
            originalPath = null,
            lyricsPath = null,
            durationMs = 187_000L,
            highScore = 0f,
        ),
        SongEntity(
            id = "lemon_tree",
            title = "Lemon Tree",
            artist = "Fool's Garden",
            folderPath = "/storage/emulated/0/Download/LyrEcho/lemon_tree/",
            originalPath = "/storage/emulated/0/Download/LyrEcho/lemon_tree/original.mp3",
            lyricsPath = "/storage/emulated/0/Download/LyrEcho/lemon_tree/lyrics.lrc",
            durationMs = 256_000L,
            highScore = 0f,
        ),
    )

    val vocabularies = listOf(
        VocabEntity(id = 1, word = "wo-o-wo-o", contextSentence = "...every wo-o-wo-o still shines", songId = "yesterday_once_more", addTime = 1721433600000L),
        VocabEntity(id = 2, word = "shing-a-ling", contextSentence = "...Every shing-a-ling-a-ling", songId = "yesterday_once_more", addTime = 1721433600000L),
        VocabEntity(id = 3, word = "wonderful", contextSentence = "...such a wonderful...", songId = "hey_jude", addTime = 1721347200000L),
    )

    val works = listOf(
        WorkEntity(
            id = "work_1718006400",
            songId = "yesterday_once_more",
            outputPath = "/data/data/com.lyrecho.app/files/works/work_1718006400.mp3",
            delayMs = 20f,
            durationMs = 228_000L,
            createdAt = 1721433600000L,
        ),
        WorkEntity(
            id = "work_1717918000",
            songId = "hey_jude",
            outputPath = "/data/data/com.lyrecho.app/files/works/work_1717918000.mp3",
            delayMs = -50f,
            durationMs = 273_000L,
            createdAt = 1721347200000L,
        ),
    )
}

/** 格式化时长 mm:ss */
fun formatDuration(ms: Long): String {
    val totalSec = ms / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    return "%02d:%02d".format(m, s)
}

/** 格式化时间戳为 MM-dd */
fun formatDate(timestampMs: Long): String {
    val sdf = java.text.SimpleDateFormat("MM-dd", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(timestampMs))
}
