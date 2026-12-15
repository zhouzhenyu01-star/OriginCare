package com.familymed.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.familymed.app.ai.AiApiConfig
import com.familymed.app.ui.theme.AppLanguageMode
import com.familymed.app.ui.theme.AppleCard
import com.familymed.app.ui.theme.ApplePillBadge
import com.familymed.app.ui.theme.LocalIsChinese
import com.familymed.app.ui.theme.LocalStyleBColors
import com.familymed.app.ui.theme.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val API_PRESETS = listOf(
    "硅基流动" to "https://api.siliconflow.cn/v1",
    "智谱GLM" to "https://open.bigmodel.cn/api/paas/v4",
    "通义千问" to "https://dashscope.aliyuncs.com/compatible-mode/v1",
    "OpenAI" to "https://api.openai.com/v1"
)

@Composable
fun SettingsBackupScreen(
    openCvReady: Boolean,
    languageMode: AppLanguageMode,
    onChangeLanguageMode: (AppLanguageMode) -> Unit,
    aiConfig: AiApiConfig,
    availableModels: List<String>,
    isFetchingModels: Boolean,
    onSaveAiConfig: (AiApiConfig) -> Unit,
    onFetchModels: (baseUrl: String, apiKey: String) -> Unit,
    onExportBackup: (password: String, targetUri: Uri) -> Unit,
    onImportBackup: (password: String, sourceUri: Uri) -> Unit
) {
    val c = LocalStyleBColors.current
    val isZh = LocalIsChinese.current
    var baseUrl by remember(aiConfig.baseUrl) { mutableStateOf(aiConfig.baseUrl) }
    var apiKey by remember(aiConfig.apiKey) { mutableStateOf(aiConfig.apiKey) }
    var model by remember(aiConfig.model) { mutableStateOf(aiConfig.model) }
    var showModelPicker by remember { mutableStateOf(false) }

    LaunchedEffect(availableModels) {
        if (availableModels.isNotEmpty() && !isFetchingModels) {
            showModelPicker = true
        }
    }

    var masterPassword by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null && masterPassword.isNotBlank()) {
            onExportBackup(masterPassword, uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && masterPassword.isNotBlank()) {
            onImportBackup(masterPassword, uri)
        }
    }

    val fieldShape = RoundedCornerShape(14.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = c.primary,
        unfocusedBorderColor = c.cardBorder,
        focusedContainerColor = c.canvas,
        unfocusedContainerColor = c.canvas,
        focusedTextColor = c.textPrimary,
        unfocusedTextColor = c.textPrimary
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Card 0: Language Switcher
        AppleCard(cornerRadius = 24.dp) {
            Column(modifier = Modifier.padding(18.dp)) {
                CardSectionHeader(
                    icon = Icons.Rounded.Language,
                    iconBg = c.warningSoft,
                    iconTint = c.warning,
                    title = tr("界面语言 / Language", "Language / 界面语言"),
                    subtitle = tr("支持跟随系统或手动切换中英文", "Follow system or switch between Chinese & English")
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        AppLanguageMode.SYSTEM to tr("跟随系统", "System"),
                        AppLanguageMode.ZH to "简体中文",
                        AppLanguageMode.EN to "English"
                    ).forEach { (mode, label) ->
                        val selected = languageMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onChangeLanguageMode(mode) },
                            label = { Text(label, maxLines = 1) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.primarySoft,
                                selectedLabelColor = c.primaryText
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        AppleCard(cornerRadius = 24.dp) {
            Column(modifier = Modifier.padding(18.dp)) {
                CardSectionHeader(
                    icon = Icons.Rounded.Lock,
                    iconBg = c.primarySoft,
                    iconTint = c.primary,
                    title = tr("本地端到端加密备份", "Local End-to-End Encrypted Backup"),
                    subtitle = tr(
                        "无需预设密码：导出时自定义任意 ≥4 位密码，导入该文件时输入同一密码即可解密（若系统自动加 .bin 后缀不影响导入）",
                        "No fixed password: set any 4+ char password on export and use the same password to decrypt on import"
                    )
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = masterPassword,
                    onValueChange = { masterPassword = it },
                    label = { Text(tr("自定义加密/解密密码（≥4 位，导出导入一致即可）", "Custom Password (4+ chars, same for export & import)")) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                if (masterPassword.isNotEmpty() && masterPassword.length < 4) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr("主密码至少需要 4 位字符", "Password must be at least 4 characters"),
                        style = MaterialTheme.typography.labelSmall,
                        color = c.danger
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        enabled = masterPassword.length >= 4,
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.CHINA).format(Date())
                            val prefix = if (isZh) "初安加密备份" else "OriginCare_Backup"
                            exportLauncher.launch("${prefix}_$stamp.medbak")
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.primary,
                            contentColor = c.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("导出加密包", "Export"), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        enabled = masterPassword.length >= 4,
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("导入解密", "Import"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        AppleCard(cornerRadius = 24.dp) {
            Column(modifier = Modifier.padding(18.dp)) {
                CardSectionHeader(
                    icon = Icons.Rounded.AutoAwesome,
                    iconBg = c.indigoSoft,
                    iconTint = c.indigo,
                    title = tr("AI 视觉识图配置（可选）", "AI Vision API Config (Optional)"),
                    subtitle = tr("兼容 OpenAI 接口的多模态视觉模型，API Key 仅存本机", "OpenAI-compatible multimodal API. Key stays on device.")
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    API_PRESETS.forEach { (label, url) ->
                        val selected = baseUrl.trim().trimEnd('/') == url
                        FilterChip(
                            selected = selected,
                            onClick = { baseUrl = url },
                            label = { Text(label) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.primarySoft,
                                selectedLabelColor = c.primaryText
                            )
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("API Base URL") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key (sk-...)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("视觉模型名称（可点下方自动拉取）") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        enabled = !isFetchingModels && baseUrl.isNotBlank() && apiKey.isNotBlank(),
                        onClick = { onFetchModels(baseUrl, apiKey) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(46.dp)
                    ) {
                        if (isFetchingModels) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isFetchingModels) tr("拉取中...", "Fetching...") else tr("拉取模型", "Fetch Models")
                        )
                    }
                    Button(
                        enabled = baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank(),
                        onClick = {
                            onSaveAiConfig(AiApiConfig(baseUrl.trim(), apiKey.trim(), model.trim()))
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.primary,
                            contentColor = c.onPrimary
                        ),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("保存配置", "Save"), fontWeight = FontWeight.Bold)
                    }
                }
                if (availableModels.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { showModelPicker = true }) {
                        Text(
                            tr("已拉取 ${availableModels.size} 个模型，点击重新选择", "${availableModels.size} models fetched, tap to pick"),
                            color = c.primary
                        )
                    }
                }
            }
        }

        AppleCard(cornerRadius = 24.dp) {
            Column(modifier = Modifier.padding(18.dp)) {
                CardSectionHeader(
                    icon = Icons.Rounded.Memory,
                    iconBg = c.blueSoft,
                    iconTint = c.blue,
                    title = tr("本地引擎状态", "On-Device Engine Status"),
                    subtitle = tr("核心识别与存储能力全部在设备离线运行", "Core OCR, PDF and storage run 100% offline")
                )
                Spacer(Modifier.height(14.dp))
                EngineStatusRow(
                    name = tr("本地 PDF 逐页解析", "Local PDF Renderer"),
                    status = tr("已就绪", "Ready"),
                    active = true
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    thickness = 1.dp,
                    color = c.cardBorder
                )
                EngineStatusRow(
                    name = tr("离线 OCR 文字识别", "Offline OCR Engine"),
                    status = tr("已就绪", "Ready"),
                    active = true
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    thickness = 1.dp,
                    color = c.cardBorder
                )
                val aiConfigured = aiConfig.apiKey.isNotBlank() && aiConfig.model.isNotBlank()
                EngineStatusRow(
                    name = tr("AI 视觉自动建档", "AI Auto-Structuring"),
                    status = if (aiConfigured) aiConfig.model else tr("未配置", "Not Set"),
                    active = aiConfigured
                )
            }
        }

        // Subtle Brand Footer
        Text(
            text = tr(
                "初安 (OriginCare) v2.0.0 · 由 Peter 为家人打造 · 开源本地隐私优先",
                "OriginCare (初安) v2.0.0 · Built by Peter · Open-Source & Local-First"
            ),
            style = MaterialTheme.typography.labelSmall,
            color = c.textTertiary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }

    if (showModelPicker && availableModels.isNotEmpty()) {
        var filter by remember { mutableStateOf("") }
        val filtered = remember(availableModels, filter) {
            val q = filter.trim().lowercase()
            if (q.isEmpty()) availableModels
            else availableModels.filter { it.lowercase().contains(q) }
        }
        AlertDialog(
            onDismissRequest = { showModelPicker = false },
            containerColor = c.cardSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("选择 AI 模型（共 ${availableModels.size} 个）", fontWeight = FontWeight.Bold, color = c.textPrimary) },
            text = {
                Column {
                    OutlinedTextField(
                        value = filter,
                        onValueChange = { filter = it },
                        placeholder = { Text("搜索模型（如 vl / vision / gemini / 4o）") },
                        singleLine = true,
                        shape = fieldShape,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 340.dp)) {
                        items(filtered) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        model = item
                                        onSaveAiConfig(AiApiConfig(baseUrl.trim(), apiKey.trim(), item))
                                        showModelPicker = false
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (item == model) FontWeight.Bold else FontWeight.Normal,
                                    color = if (item == model) c.primary else c.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (item == model) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = c.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = c.cardBorder)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModelPicker = false }) { Text("关闭", color = c.primary) }
            }
        )
    }
}

@Composable
private fun CardSectionHeader(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String
) {
    val c = LocalStyleBColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
        }
    }
}

@Composable
private fun EngineStatusRow(
    name: String,
    status: String,
    active: Boolean
) {
    val c = LocalStyleBColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (active) c.primary else c.textTertiary)
            )
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textPrimary
            )
        }
        ApplePillBadge(
            text = status,
            backgroundColor = if (active) c.primarySoft else c.subtleSurface,
            contentColor = if (active) c.primaryText else c.textSecondary
        )
    }
}
