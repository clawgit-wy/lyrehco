package com.lyrecho.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lyrecho.app.ui.components.LyrSwitch

/**
 * P09 设置（对齐 prototype #page-settings）
 */
@Composable
fun SettingsScreen() {
    var headsetCheck by remember { mutableStateOf(true) }
    var nnapiEnabled by remember { mutableStateOf(true) }
    var dynamicColor by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp),
    ) {
        item {
            Spacer(Modifier.height(8.dp))
            Text("LyrEcho", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 8.dp))
            Spacer(Modifier.height(16.dp))
        }
        // 音频源
        item { SettingsSection("音频源") }
        item {
            SettingsCard {
                SettingsItem("扫描目录", "/storage/.../Download/LyrEcho/")
            }
        }
        // 录音
        item { SettingsSection("录音") }
        item {
            SettingsCard {
                SettingsItem("默认延迟补偿", "+0 ms")
                Divider()
                SettingsItemWithSwitch("耳机检测", headsetCheck) { headsetCheck = it }
            }
        }
        // AI 模型
        item { SettingsSection("AI 模型") }
        item {
            SettingsCard {
                SettingsItem("模型状态", "已加载", valueColor = com.lyrecho.app.ui.theme.colorForScore(90f))
                Divider()
                SettingsItem("模型大小", "48 MB")
                Divider()
                SettingsItemWithSwitch("硬件加速 (NNAPI)", nnapiEnabled) { nnapiEnabled = it }
                Divider()
                SettingsItem("评分阈值", "低<60 · 高≥85")
            }
        }
        // 外观
        item { SettingsSection("外观") }
        item {
            SettingsCard {
                SettingsItem("主题模式", "跟随系统 ▾")
                Divider()
                SettingsItemWithSwitch("动态取色 (Android 12+)", dynamicColor) { dynamicColor = it }
            }
        }
        // 关于
        item { SettingsSection("关于") }
        item {
            SettingsCard {
                SettingsItem("版本", "v1.0.0")
                Divider()
                SettingsItem("隐私政策", "›")
                Divider()
                SettingsItem("开源许可", "›", showDivider = false)
            }
        }
        item {
            Text(
                text = "⚠ 本应用完全离线，零网络、零收集",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SettingsSection(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),
    ) {
        Column(Modifier.padding(horizontal = 8.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingsItem(name: String, value: String, valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant, showDivider: Boolean = true) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall, color = valueColor)
    }
    if (showDivider) Divider()
}

@Composable
private fun SettingsItemWithSwitch(name: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.weight(1f))
        LyrSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun Divider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}
