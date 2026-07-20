package com.lyrecho.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lyrecho.app.ui.components.SampleData
import com.lyrecho.app.ui.components.coverGradientByIndex
import com.lyrecho.app.ui.theme.coverGradientGreen
import com.lyrecho.app.ui.theme.coverGradientOrange
import com.lyrecho.app.ui.components.formatDate
import com.lyrecho.app.ui.components.formatDuration

/**
 * P08 作品库（对齐 prototype #page-works）
 */
@Composable
fun WorksScreen(
    onMixdown: (String) -> Unit,
) {
    val works = SampleData.works

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        // AppBar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "作品库",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = {}) {
                Icon(Icons.Filled.MoreVert, contentDescription = "更多")
            }
        }

        Text(
            text = "${works.size} 个作品",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(works, key = { it.id }) { work ->
                // 找到对应歌曲获取标题
                val song = SampleData.songs.find { it.id == work.songId }
                val gradient = when (work.songId) {
                    "yesterday_once_more" -> coverGradientGreen
                    "hey_jude" -> coverGradientOrange
                    else -> coverGradientByIndex(0)
                }
                WorkCard(
                    filename = work.outputPath.substringAfterLast('/'),
                    songTitle = song?.title ?: "未知",
                    delayMs = work.delayMs,
                    durationMs = work.durationMs ?: 0L,
                    createdAt = work.createdAt,
                    gradient = gradient,
                    onPreview = {},
                    onRemix = { onMixdown(work.songId) },
                )
            }
        }
    }
}

@Composable
private fun WorkCard(
    filename: String,
    songTitle: String,
    delayMs: Float,
    durationMs: Long,
    createdAt: Long,
    gradient: Brush,
    onPreview: () -> Unit,
    onRemix: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(gradient),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("🎼", color = Color.White)
                }
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = filename,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "$songTitle · 延迟${if (delayMs >= 0) "+" else ""}${delayMs.toInt()}ms · ${formatDuration(durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Text(
                        text = formatDate(createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onPreview,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text("试听", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onRemix,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text("重混", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text("分享", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
