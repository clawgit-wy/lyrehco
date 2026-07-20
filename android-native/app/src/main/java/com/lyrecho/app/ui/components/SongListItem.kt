package com.lyrecho.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lyrecho.app.ui.theme.coverGradientBlue
import com.lyrecho.app.ui.theme.coverGradientGreen
import com.lyrecho.app.ui.theme.coverGradientOrange
import com.lyrecho.app.ui.theme.coverGradientPurple
import com.lyrecho.app.ui.theme.colorForScore
import com.lyrecho.app.ui.theme.scoreBackground

/** 按索引返回封面渐变（对齐 prototype songs[].color） */
@Composable
fun coverGradientByIndex(index: Int): Brush = when (index % 4) {
    0 -> coverGradientPurple
    1 -> coverGradientBlue
    2 -> coverGradientGreen
    else -> coverGradientOrange
}

/**
 * 封面方块（对齐 prototype .item-cover）
 * @param sizeDp 尺寸，默认 56
 * @param gradient 渐变画刷
 */
@Composable
fun CoverBox(
    sizeDp: Int = 56,
    gradient: Brush,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(gradient),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Filled.MusicNote,
            contentDescription = null,
            tint = androidx.compose.ui.graphics.Color.White,
            modifier = Modifier.size((sizeDp * 0.43).dp),
        )
    }
}

/**
 * 评分徽章（对齐 prototype .score-badge）
 * @param score 0~100
 */
@Composable
fun ScoreBadge(
    score: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(scoreBackground(score))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = "${score.toInt()}",
            style = MaterialTheme.typography.labelSmall,
            color = colorForScore(score),
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        )
    }
}

/**
 * 歌曲列表项（对齐 prototype .list-item）
 */
@Composable
fun SongListItem(
    title: String,
    subtitle: String,
    score: Float,
    coverGradient: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverBox(sizeDp = 56, gradient = coverGradient)
        androidx.compose.foundation.layout.Spacer(Modifier.size(12.dp))
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (score > 0) {
            androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
            ScoreBadge(score = score)
        }
    }
}
