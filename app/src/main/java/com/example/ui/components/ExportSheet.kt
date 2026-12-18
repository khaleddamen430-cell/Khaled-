package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ExportConfig
import com.example.model.ExportFrameRate
import com.example.model.ExportResolution
import com.example.model.ExportState
import com.example.model.TimeFormatter
import com.example.model.VideoProject
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TimecodeFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    project: VideoProject,
    config: ExportConfig,
    exportState: ExportState,
    onSelectResolution: (ExportResolution) -> Unit,
    onSelectFrameRate: (ExportFrameRate) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onShareFile: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "تصدير الفيديو",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${project.aspectRatio.label} • ${TimeFormatter.formatMs(project.totalDurationMs)} • ${project.clips.size} مقطع",
                        fontFamily = TimecodeFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            when (exportState) {
                is ExportState.Idle -> {
                    // Free no-watermark badge
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldContainer,
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = EmeraldSuccess)
                            Column {
                                Text("تصدير مجاني بالكامل بدون علامة مائية", style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                                Text("سيُحفظ الفيديو مباشرةً في معرض جهازك بصيغة MP4", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                            }
                        }
                    }

                    // Resolution Picker
                    Text("دقة الفيديو", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExportResolution.entries.forEach { res ->
                            val selected = config.resolution == res
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) CyanContainer else ObsidianSurfaceHigh,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) CyanAccent else ObsidianOutline),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectResolution(res) }
                                    .testTag("export_res_${res.id}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = res.id.uppercase(),
                                        fontFamily = TimecodeFontFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) CyanAccent else Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = when (res) {
                                            ExportResolution.HD_720 -> "سريع وخفيف"
                                            ExportResolution.FHD_1080 -> "جودة عالية"
                                            ExportResolution.UHD_4K -> "فائق الوضوح"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    // FPS Picker
                    Text("معدل الإطارات", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExportFrameRate.entries.forEach { fps ->
                            val selected = config.frameRate == fps
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) CyanContainer else ObsidianSurfaceHigh,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) CyanAccent else ObsidianOutline),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectFrameRate(fps) }
                                    .testTag("export_fps_${fps.fps}"),
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = fps.label,
                                        fontFamily = TimecodeFontFamily,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) CyanAccent else Color.White,
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onStartExport,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_export_button"),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("ابدأ التصدير مجاناً", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }

                is ExportState.Running -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { exportState.progressPercent / 100f },
                                color = CyanAccent,
                                trackColor = ObsidianOutline,
                                strokeWidth = 6.dp,
                                modifier = Modifier.size(92.dp),
                            )
                            Text(
                                text = "${exportState.progressPercent}%",
                                fontFamily = TimecodeFontFamily,
                                style = MaterialTheme.typography.titleLarge,
                                color = CyanAccent,
                            )
                        }
                        Text(exportState.stageLabel, style = MaterialTheme.typography.titleMedium)
                        LinearProgressIndicator(
                            progress = { exportState.progressPercent / 100f },
                            color = CyanAccent,
                            trackColor = ObsidianOutline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                        Text(
                            text = "لا تغلق التطبيق حتى يكتمل التصدير",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(onClick = onCancelExport, modifier = Modifier.testTag("cancel_export_button")) {
                            Text("إلغاء التصدير", color = CoralAccent)
                        }
                    }
                }

                is ExportState.Completed -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(EmeraldContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(40.dp))
                        }
                        Text("تم التصدير والحفظ بنجاح!", style = MaterialTheme.typography.headlineSmall, color = EmeraldSuccess)
                        Text(
                            text = buildString {
                                append(exportState.resolutionLabel)
                                append(" • ")
                                append(TimeFormatter.formatFileSize(exportState.fileSizeBytes))
                                if (exportState.galleryUriString != null) append("\nتم الحفظ في معرض Movies/Kader")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { onShareFile(exportState.filePath) },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = ObsidianBg),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("share_exported_button"),
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("مشاركة")
                            }
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                            ) {
                                Text("تم")
                            }
                        }
                    }
                }

                is ExportState.Failed -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(48.dp))
                        Text("تعذر إتمام التصدير", style = MaterialTheme.typography.titleLarge, color = CoralAccent)
                        Text(
                            text = exportState.messageAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = {
                                onSelectResolution(ExportResolution.HD_720)
                                onStartExport()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = ObsidianBg),
                        ) {
                            Text("إعادة المحاولة بدقة 720p HD")
                        }
                    }
                }
            }
        }
    }
}
