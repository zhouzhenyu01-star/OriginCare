package com.familymed.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familymed.app.data.FamilyMember
import com.familymed.app.ui.theme.AppleCard
import com.familymed.app.ui.theme.AppleEmptyState
import com.familymed.app.ui.theme.ApplePillBadge
import com.familymed.app.ui.theme.LocalIsChinese
import com.familymed.app.ui.theme.LocalStyleBColors
import com.familymed.app.ui.theme.tr
import kotlinx.coroutines.launch
import java.util.Calendar

fun formatAgeLabel(birthDate: Long?, birthYear: Int?, atMillis: Long = System.currentTimeMillis()): String? {
    if (birthDate != null && birthDate <= atMillis) {
        val start = Calendar.getInstance().apply { timeInMillis = birthDate }
        val end = Calendar.getInstance().apply { timeInMillis = atMillis }
        var years = end.get(Calendar.YEAR) - start.get(Calendar.YEAR)
        var months = end.get(Calendar.MONTH) - start.get(Calendar.MONTH)
        if (end.get(Calendar.DAY_OF_MONTH) < start.get(Calendar.DAY_OF_MONTH)) {
            months -= 1
        }
        if (months < 0) {
            years -= 1
            months += 12
        }
        return when {
            years <= 0 -> "${months.coerceAtLeast(0)}个月"
            years < 6 -> "${years}岁${if (months > 0) "${months}个月" else ""}"
            else -> "${years}岁"
        }
    }
    if (birthYear != null) {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val age = (currentYear - birthYear).coerceAtLeast(0)
        return "${age}岁"
    }
    return null
}

@Composable
fun MembersScreen(
    members: List<FamilyMember>,
    memberStats: Map<Long, MemberStats>,
    onOpenMember: (Long) -> Unit,
    onSaveMember: (FamilyMember) -> Unit,
    onDeleteMember: (FamilyMember) -> Unit
) {
    val c = LocalStyleBColors.current
    val isZh = LocalIsChinese.current
    var editingMember by remember { mutableStateOf<FamilyMember?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var deletingMember by remember { mutableStateOf<FamilyMember?>(null) }

    val totalVisits = remember(memberStats) { memberStats.values.sumOf { it.visitCount } }
    val totalIndicators = remember(memberStats) { memberStats.values.sumOf { it.indicatorCount + it.growthCount } }

    val avatarPalettes = remember(c) {
        listOf(
            c.primarySoft to c.primaryText,
            c.dangerSoft to c.danger,
            c.warningSoft to c.warning,
            c.indigoSoft to c.indigo,
            c.blueSoft to c.blue
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (members.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AppleEmptyState(
                        icon = Icons.Rounded.Groups,
                        title = tr("还没有家庭成员档案", "No Family Profiles Yet"),
                        subtitle = tr(
                            "点击下方按钮创建第一位家人，或在「备份与设置」中导入加密包",
                            "Add your first family member below, or import an encrypted backup in Settings"
                        )
                    )
                    Button(
                        onClick = { showAddSheet = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.primary,
                            contentColor = c.onPrimary
                        ),
                        modifier = Modifier.height(46.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("添加第一位成员", "Add First Member"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Summary Banner + Quick Add Button
                item(key = "hero_banner") {
                    AppleCard(cornerRadius = 24.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("家庭健康资产", "Family Health Overview"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.textSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (isZh) "${members.size} 位成员 · $totalVisits 份病历 · $totalIndicators 项数据"
                                    else "${members.size} Members · $totalVisits Visits · $totalIndicators Metrics",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = c.textPrimary
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                onClick = { showAddSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                color = c.primary
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = tr("添加成员", "Add Member"),
                                        tint = c.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = tr("添加", "Add"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = c.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                itemsIndexed(members, key = { idx, m -> "member_${m.id}_$idx" }) { _, member ->
                    val stats = memberStats[member.id] ?: MemberStats()
                    val ageLabel = formatAgeLabel(member.birthDate, member.birthYear)

                    AppleCard(
                        onClick = { onOpenMember(member.id) },
                        cornerRadius = 24.dp
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MemberAvatarView(
                                    avatarKey = member.avatarKey,
                                    relation = member.relation,
                                    gender = member.gender,
                                    size = 50.dp,
                                    cornerRadius = 16.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = member.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = c.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        ApplePillBadge(
                                            text = member.relation,
                                            backgroundColor = c.subtleSurface,
                                            contentColor = c.textSecondary
                                        )
                                        val bloodLabel = if (member.bloodType != "未知") {
                                            if (member.bloodType.contains("型")) member.bloodType else "${member.bloodType}型"
                                        } else ""
                                        if (bloodLabel.isNotEmpty() && bloodLabel.length <= 4) {
                                            ApplePillBadge(
                                                text = bloodLabel,
                                                backgroundColor = c.primarySoft,
                                                contentColor = c.primaryText
                                            )
                                        }
                                    }
                                    val meta = buildList {
                                        if (member.gender != "未知") add(member.gender)
                                        ageLabel?.let { add(it) }
                                        if (member.bloodType != "未知" && member.bloodType.length > 4) {
                                            add(member.bloodType)
                                        }
                                        member.birthDate?.let { add("生日 ${formatDate(it)}") }
                                            ?: member.birthYear?.let { add("${it}年生") }
                                    }.joinToString(" · ")
                                    if (meta.isNotEmpty()) {
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { editingMember = member },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "编辑",
                                        tint = c.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { deletingMember = member },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "删除",
                                        tint = c.textTertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            if (member.allergies.isNotBlank() || member.chronicConditions.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (member.allergies.isNotBlank()) {
                                        ApplePillBadge(
                                            text = "过敏：${member.allergies.replace('\n', ' ')}",
                                            backgroundColor = c.dangerSoft,
                                            contentColor = c.dangerText,
                                            maxLines = 1
                                        )
                                    }
                                    if (member.chronicConditions.isNotBlank()) {
                                        Surface(
                                            color = c.subtleSurface,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "备注：${member.chronicConditions.replace('\n', ' ')}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.textSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(thickness = 1.dp, color = c.cardBorder)
                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    StatInlineItem(tr("病历", "Visits"), stats.visitCount)
                                    if (member.enableChildGrowth) {
                                        StatInlineItem(tr("儿保", "Growth"), stats.growthCount)
                                    }
                                    StatInlineItem(tr("指标", "Labs"), stats.indicatorCount)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = tr("进入档案", "Open"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = c.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        MemberEditSheet(
            initial = null,
            onDismiss = { showAddSheet = false },
            onConfirm = {
                onSaveMember(it)
                showAddSheet = false
            }
        )
    }

    editingMember?.let { member ->
        MemberEditSheet(
            initial = member,
            onDismiss = { editingMember = null },
            onConfirm = {
                onSaveMember(it)
                editingMember = null
            }
        )
    }

    deletingMember?.let { member ->
        AlertDialog(
            onDismissRequest = { deletingMember = null },
            containerColor = c.cardSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("确认删除成员", fontWeight = FontWeight.Bold, color = c.textPrimary) },
            text = {
                Text(
                    "删除「${member.name}」会同时删除其名下所有病历、报告、儿保和指标记录，此操作不可恢复。",
                    color = c.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteMember(member)
                    deletingMember = null
                }) {
                    Text("确认删除", color = c.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingMember = null }) {
                    Text("取消", color = c.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatInlineItem(label: String, count: Int) {
    val c = LocalStyleBColors.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = c.textPrimary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberEditSheet(
    initial: FamilyMember?,
    onDismiss: () -> Unit,
    onConfirm: (FamilyMember) -> Unit
) {
    val c = LocalStyleBColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var relation by remember { mutableStateOf(initial?.relation ?: "女儿") }
    var gender by remember { mutableStateOf(initial?.gender ?: "女") }
    var avatarKey by remember {
        mutableStateOf(
            initial?.avatarKey?.ifBlank { MemberAvatars.inferPresetKey(initial.relation, initial.gender) }
                ?: MemberAvatars.inferPresetKey("女儿", "女")
        )
    }
    var birthDateText by remember {
        mutableStateOf(
            initial?.birthDate?.let { formatDate(it) }
                ?: initial?.birthYear?.let { "$it-01-01" }
                ?: ""
        )
    }
    var bloodType by remember { mutableStateOf(initial?.bloodType ?: "未知") }
    var allergies by remember { mutableStateOf(initial?.allergies ?: "") }
    var chronic by remember { mutableStateOf(initial?.chronicConditions ?: "") }
    var enableChildGrowth by remember { mutableStateOf(initial?.enableChildGrowth ?: true) }
    var enableVision by remember { mutableStateOf(initial?.enableVision ?: false) }
    var enableDental by remember { mutableStateOf(initial?.enableDental ?: false) }

    val pickAvatarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedKey = MemberAvatars.saveCustomAvatar(context, uri)
                if (savedKey != null) {
                    avatarKey = savedKey
                }
            }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "添加家庭成员" else "编辑成员信息",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = c.textPrimary
            )

            // Avatar Preview + Preset Picker + Custom Upload
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MemberAvatarView(
                    avatarKey = avatarKey,
                    relation = relation,
                    gender = gender,
                    size = 64.dp,
                    cornerRadius = 20.dp,
                    modifier = Modifier.border(2.dp, c.primary, RoundedCornerShape(20.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "选择默认头像或上传照片",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textSecondary
                    )
                    Surface(
                        onClick = { pickAvatarLauncher.launch("image/*") },
                        shape = RoundedCornerShape(12.dp),
                        color = c.primarySoft,
                        border = BorderStroke(1.dp, c.primary)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = c.primaryText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("从相册上传自定义头像", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = c.primaryText)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MemberAvatars.PRESETS.forEach { preset ->
                    val selected = avatarKey == preset.key
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { avatarKey = preset.key }
                            .padding(2.dp)
                    ) {
                        PresetAvatarIllustration(
                            preset = preset,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .then(
                                    if (selected) Modifier.border(2.dp, c.primary, RoundedCornerShape(14.dp))
                                    else Modifier.border(1.dp, c.cardBorder, RoundedCornerShape(14.dp))
                                )
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) c.primary else c.textSecondary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("姓名 / 称呼 *") },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = relation,
                    onValueChange = { relation = it },
                    label = { Text("关系（女儿/本人/配偶）") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1.25f)
                )
                OutlinedTextField(
                    value = gender,
                    onValueChange = { gender = it },
                    label = { Text("性别") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(0.75f)
                )
            }
            OutlinedTextField(
                value = birthDateText,
                onValueChange = { birthDateText = it },
                label = { Text("出生日期 (YYYY-MM-DD，自动计算月龄)") },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bloodType,
                onValueChange = { bloodType = it },
                label = { Text("血型（A / B / AB / O / 未知）") },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = allergies,
                onValueChange = { allergies = it },
                label = { Text("药物 / 食物过敏史") },
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = chronic,
                onValueChange = { chronic = it },
                label = { Text("基础病 / 出生情况备注") },
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                color = c.subtleSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = "档案模块显示开关",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    ModuleSwitchRow("儿保生长发育（身长/体重/头围）", enableChildGrowth) { enableChildGrowth = it }
                    ModuleSwitchRow("视力验光档案（度数/散光/眼轴）", enableVision) { enableVision = it }
                    ModuleSwitchRow("牙科档案（洗牙/涂氟/补牙/正畸）", enableDental) { enableDental = it }
                }
            }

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
                ) {
                    Text("取消", color = c.textSecondary)
                }
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val parsedDate = parseDateOrNull(birthDateText)
                        val parsedYear = parsedDate?.let {
                            Calendar.getInstance().apply { timeInMillis = it }.get(Calendar.YEAR)
                        } ?: birthDateText.take(4).toIntOrNull()

                        onConfirm(
                            (initial ?: FamilyMember(name = name.trim())).copy(
                                name = name.trim(),
                                relation = relation.trim().ifBlank { "家庭成员" },
                                gender = gender.trim().ifBlank { "未知" },
                                birthYear = parsedYear,
                                birthDate = parsedDate,
                                bloodType = bloodType.trim().ifBlank { "未知" },
                                allergies = allergies.trim(),
                                chronicConditions = chronic.trim(),
                                enableChildGrowth = enableChildGrowth,
                                enableVision = enableVision,
                                enableDental = enableDental,
                                avatarKey = avatarKey
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.primary,
                        contentColor = c.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                ) {
                    Text("保存成员", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ModuleSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = LocalStyleBColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = c.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
