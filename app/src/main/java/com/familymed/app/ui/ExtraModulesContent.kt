package com.familymed.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.familymed.app.data.DentalCategories
import com.familymed.app.data.DentalRecord
import com.familymed.app.data.HealthReminder
import com.familymed.app.data.ReminderCategories
import com.familymed.app.data.VisionRecord
import com.familymed.app.ui.theme.AppleCard
import com.familymed.app.ui.theme.AppleEmptyState
import com.familymed.app.ui.theme.ApplePillBadge
import com.familymed.app.ui.theme.LocalStyleBColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun formatDateTime(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(millis))

@Composable
fun RemindersTabContent(
    reminders: List<HealthReminder>,
    onToggleComplete: (HealthReminder) -> Unit,
    onDelete: (HealthReminder) -> Unit
) {
    val c = LocalStyleBColors.current
    if (reminders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AppleEmptyState(
                icon = Icons.Rounded.NotificationsActive,
                title = "暂无复诊或健康提醒",
                subtitle = "点击右上角「加提醒」设置复查、体检、疫苗或洗牙定时通知"
            )
        }
        return
    }

    val now = System.currentTimeMillis()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(reminders, key = { it.id }) { item ->
            val overdue = !item.isCompleted && item.remindAtMillis < now
            AppleCard(cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = item.isCompleted,
                        onCheckedChange = { onToggleComplete(item) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ApplePillBadge(
                                text = item.category,
                                backgroundColor = if (overdue) c.dangerSoft else c.primarySoft,
                                contentColor = if (overdue) c.dangerText else c.primaryText
                            )
                            Text(
                                text = formatDateTime(item.remindAtMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (overdue) c.danger else c.textSecondary
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (item.isCompleted) c.textTertiary else c.textPrimary,
                            textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        )
                        if (item.notes.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                    }
                    IconButton(onClick = { onDelete(item) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "删除",
                            tint = c.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddReminderSheet(
    memberId: Long,
    onDismiss: () -> Unit,
    onConfirm: (HealthReminder) -> Unit
) {
    val c = LocalStyleBColors.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    var category by remember { mutableStateOf(ReminderCategories.FOLLOW_UP) }
    var title by remember { mutableStateOf("") }
    var dateText by remember {
        val cal = Calendar.getInstance().apply { add(Calendar.MONTH, 1) }
        mutableStateOf(formatDate(cal.timeInMillis))
    }
    var timeText by remember { mutableStateOf("09:00") }
    var notes by remember { mutableStateOf("") }

    val fieldShape = RoundedCornerShape(14.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = c.primary,
        unfocusedBorderColor = c.cardBorder,
        focusedContainerColor = c.canvas,
        unfocusedContainerColor = c.canvas,
        focusedTextColor = c.textPrimary,
        unfocusedTextColor = c.textPrimary
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.cardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "添加本地健康提醒",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = c.textPrimary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReminderCategories.ALL.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = c.primarySoft,
                            selectedLabelColor = c.primaryText
                        )
                    )
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("提醒事项（如 复查尿酸 / 半年洗牙 / 接种疫苗）*") },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            // Quick date presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("1个月后" to 1, "3个月后" to 3, "半年后" to 6, "1年后" to 12).forEach { (label, months) ->
                    Surface(
                        onClick = {
                            val cal = Calendar.getInstance().apply { add(Calendar.MONTH, months) }
                            dateText = formatDate(cal.timeInMillis)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = c.subtleSurface
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("日期 (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = timeText,
                    onValueChange = { timeText = it },
                    label = { Text("时间 (HH:mm)") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(0.7f)
                )
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("备注（如 空腹抽血 / 携带旧报告）") },
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) { Text("取消", color = c.textSecondary) }
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        val baseDate = parseDateOrNow(dateText)
                        val parts = timeText.trim().split(":")
                        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
                        val min = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = baseDate
                            set(Calendar.HOUR_OF_DAY, hour)
                            set(Calendar.MINUTE, min)
                            set(Calendar.SECOND, 0)
                        }
                        onConfirm(
                            HealthReminder(
                                memberId = memberId,
                                title = title.trim(),
                                category = category,
                                remindAtMillis = cal.timeInMillis,
                                notes = notes.trim()
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                ) { Text("保存提醒", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun VisionTabContent(
    records: List<VisionRecord>,
    onDelete: (VisionRecord) -> Unit
) {
    val c = LocalStyleBColors.current
    if (records.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AppleEmptyState(
                icon = Icons.Rounded.Visibility,
                title = "暂无视力验光记录",
                subtitle = "点击右上角「记视力」追踪左右眼度数、散光、眼轴与瞳距变化"
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(records.reversed(), key = { it.id }) { rec ->
            AppleCard(cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formatDate(rec.recordedDate),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = c.textPrimary
                            )
                            rec.pupillaryDistance?.let {
                                ApplePillBadge(text = "瞳距 ${it}mm", backgroundColor = c.subtleSurface, contentColor = c.textSecondary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column {
                                Text("左眼 (OS)", style = MaterialTheme.typography.labelSmall, color = c.textTertiary)
                                val lText = buildList {
                                    rec.leftSphere?.let { add("球镜 $it") }
                                    rec.leftCylinder?.let { add("散光 $it") }
                                    rec.leftAxialLength?.let { add("眼轴 ${it}mm") }
                                }.joinToString(" · ").ifBlank { "-" }
                                Text(lText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = c.primary)
                            }
                            Column {
                                Text("右眼 (OD)", style = MaterialTheme.typography.labelSmall, color = c.textTertiary)
                                val rText = buildList {
                                    rec.rightSphere?.let { add("球镜 $it") }
                                    rec.rightCylinder?.let { add("散光 $it") }
                                    rec.rightAxialLength?.let { add("眼轴 ${it}mm") }
                                }.joinToString(" · ").ifBlank { "-" }
                                Text(rText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = c.primary)
                            }
                        }
                        if (rec.notes.isNotBlank()) {
                            Text(text = rec.notes, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                    }
                    IconButton(onClick = { onDelete(rec) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = c.textTertiary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddVisionSheet(
    memberId: Long,
    onDismiss: () -> Unit,
    onConfirm: (VisionRecord) -> Unit
) {
    val c = LocalStyleBColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dateText by remember { mutableStateOf(formatDate(System.currentTimeMillis())) }
    var lSph by remember { mutableStateOf("") }
    var rSph by remember { mutableStateOf("") }
    var lCyl by remember { mutableStateOf("") }
    var rCyl by remember { mutableStateOf("") }
    var lAx by remember { mutableStateOf("") }
    var rAx by remember { mutableStateOf("") }
    var pd by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val fieldShape = RoundedCornerShape(14.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = c.primary,
        unfocusedBorderColor = c.cardBorder,
        focusedContainerColor = c.canvas,
        unfocusedContainerColor = c.canvas,
        focusedTextColor = c.textPrimary,
        unfocusedTextColor = c.textPrimary
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.cardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("记录视力验光数据", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = c.textPrimary)
            OutlinedTextField(
                value = dateText, onValueChange = { dateText = it },
                label = { Text("检查日期 (YYYY-MM-DD)") }, singleLine = true,
                shape = fieldShape, colors = fieldColors, modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = lSph, onValueChange = { lSph = it },
                    label = { Text("左眼球镜(如 -2.25)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = fieldShape, colors = fieldColors, modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = rSph, onValueChange = { rSph = it },
                    label = { Text("右眼球镜(如 -2.00)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = fieldShape, colors = fieldColors, modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = lCyl, onValueChange = { lCyl = it },
                    label = { Text("左眼散光") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = fieldShape, colors = fieldColors, modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = rCyl, onValueChange = { rCyl = it },
                    label = { Text("右眼散光") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = fieldShape, colors = fieldColors, modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = lAx, onValueChange = { lAx = it },
                    label = { Text("左眼眼轴(mm)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = fieldShape, colors = fieldColors, modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = rAx, onValueChange = { rAx = it },
                    label = { Text("右眼眼轴(mm)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = fieldShape, colors = fieldColors, modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = pd, onValueChange = { pd = it },
                label = { Text("瞳距 PD (mm)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = fieldShape, colors = fieldColors, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes, onValueChange = { notes = it },
                label = { Text("备注（如 散瞳验光 / 换新镜片 / OK镜）") },
                shape = fieldShape, colors = fieldColors, modifier = Modifier.fillMaxWidth()
            )

            val hasAny = listOf(lSph, rSph, lAx, rAx).any { it.toDoubleOrNull() != null } || notes.isNotBlank()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("取消", color = c.textSecondary)
                }
                Button(
                    enabled = hasAny,
                    onClick = {
                        onConfirm(
                            VisionRecord(
                                memberId = memberId,
                                recordedDate = parseDateOrNow(dateText),
                                leftSphere = lSph.toDoubleOrNull(),
                                rightSphere = rSph.toDoubleOrNull(),
                                leftCylinder = lCyl.toDoubleOrNull(),
                                rightCylinder = rCyl.toDoubleOrNull(),
                                leftAxialLength = lAx.toDoubleOrNull(),
                                rightAxialLength = rAx.toDoubleOrNull(),
                                pupillaryDistance = pd.toDoubleOrNull(),
                                notes = notes.trim()
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    modifier = Modifier.weight(1.4f).height(48.dp)
                ) { Text("保存视力记录", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun DentalTabContent(
    records: List<DentalRecord>,
    onDelete: (DentalRecord) -> Unit
) {
    val c = LocalStyleBColors.current
    if (records.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AppleEmptyState(
                icon = Icons.Rounded.MedicalServices,
                title = "暂无牙科档案记录",
                subtitle = "点击右上角「记牙科」记录洗牙、涂氟、补牙、正畸与牙位情况"
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(records, key = { it.id }) { rec ->
            AppleCard(cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ApplePillBadge(text = rec.category, backgroundColor = c.primarySoft, contentColor = c.primaryText)
                            Text(formatDate(rec.recordedDate), style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                            if (rec.toothPosition.isNotBlank()) {
                                ApplePillBadge(text = rec.toothPosition, backgroundColor = c.warningSoft, contentColor = c.warningText)
                            }
                        }
                        if (rec.clinic.isNotBlank()) {
                            Text(rec.clinic, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = c.textPrimary)
                        }
                        if (rec.notes.isNotBlank()) {
                            Text(rec.notes, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                    }
                    IconButton(onClick = { onDelete(rec) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = c.textTertiary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDentalSheet(
    memberId: Long,
    onDismiss: () -> Unit,
    onConfirm: (DentalRecord) -> Unit
) {
    val c = LocalStyleBColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember { mutableStateOf("洗牙") }
    var dateText by remember { mutableStateOf(formatDate(System.currentTimeMillis())) }
    var toothPosition by remember { mutableStateOf("") }
    var clinic by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val fieldShape = RoundedCornerShape(14.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = c.primary,
        unfocusedBorderColor = c.cardBorder,
        focusedContainerColor = c.canvas,
        unfocusedContainerColor = c.canvas,
        focusedTextColor = c.textPrimary,
        unfocusedTextColor = c.textPrimary
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.cardSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("记录牙科档案", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = c.textPrimary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DentalCategories.ALL.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = c.primarySoft,
                            selectedLabelColor = c.primaryText
                        )
                    )
                }
            }
            OutlinedTextField(
                value = dateText, onValueChange = { dateText = it },
                label = { Text("就诊日期 (YYYY-MM-DD)") }, singleLine = true,
                shape = fieldShape, colors = fieldColors, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = toothPosition, onValueChange = { toothPosition = it },
                label = { Text("牙位（如 右下6号磨牙 / 全口）") }, singleLine = true,
                shape = fieldShape, colors = fieldColors, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = clinic, onValueChange = { clinic = it },
                label = { Text("诊所 / 口腔医院") }, singleLine = true,
                shape = fieldShape, colors = fieldColors, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes, onValueChange = { notes = it },
                label = { Text("治疗详情与医嘱（如 树脂补牙 / 半年后复查）") },
                shape = fieldShape, colors = fieldColors, modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("取消", color = c.textSecondary)
                }
                Button(
                    onClick = {
                        onConfirm(
                            DentalRecord(
                                memberId = memberId,
                                recordedDate = parseDateOrNow(dateText),
                                category = category,
                                toothPosition = toothPosition.trim(),
                                clinic = clinic.trim(),
                                notes = notes.trim()
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    modifier = Modifier.weight(1.4f).height(48.dp)
                ) { Text("保存牙科记录", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
