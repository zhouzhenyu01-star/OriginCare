package com.familymed.app.ui

import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familymed.app.data.ChildGrowthRecord
import com.familymed.app.data.DentalRecord
import com.familymed.app.data.FamilyMember
import com.familymed.app.data.HealthReminder
import com.familymed.app.data.LabIndicator
import com.familymed.app.data.StandardIndicators
import com.familymed.app.data.VisionRecord
import com.familymed.app.ui.theme.AppleCard
import com.familymed.app.ui.theme.AppleEmptyState
import com.familymed.app.ui.theme.ApplePillBadge
import com.familymed.app.ui.theme.LocalIsChinese
import com.familymed.app.ui.theme.LocalStyleBColors
import com.familymed.app.ui.theme.displayIndicatorCategory
import com.familymed.app.ui.theme.displayIndicatorName
import com.familymed.app.ui.theme.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private enum class HealthModuleTab(val labelZh: String, val labelEn: String, val addZh: String, val addEn: String) {
    INDICATORS("检验指标", "Labs", "录指标", "Add"),
    REMINDERS("复诊提醒", "Reminders", "加提醒", "Add"),
    CHILD_GROWTH("儿保生长", "Growth", "记儿保", "Add"),
    VISION("视力验光", "Vision", "记视力", "Add"),
    DENTAL("牙科档案", "Dental", "记牙科", "Add")
}

@Composable
fun IndicatorsScreen(
    member: FamilyMember,
    indicators: List<LabIndicator>,
    growthRecords: List<ChildGrowthRecord>,
    reminders: List<HealthReminder>,
    visionRecords: List<VisionRecord>,
    dentalRecords: List<DentalRecord>,
    onAddIndicator: (LabIndicator) -> Unit,
    onDeleteIndicator: (LabIndicator) -> Unit,
    onNormalizeIndicators: () -> Unit,
    onAddChildGrowth: (ChildGrowthRecord) -> Unit,
    onDeleteChildGrowth: (ChildGrowthRecord) -> Unit,
    onAddReminder: (HealthReminder) -> Unit,
    onToggleReminder: (HealthReminder) -> Unit,
    onDeleteReminder: (HealthReminder) -> Unit,
    onAddVision: (VisionRecord) -> Unit,
    onDeleteVision: (VisionRecord) -> Unit,
    onAddDental: (DentalRecord) -> Unit,
    onDeleteDental: (DentalRecord) -> Unit
) {
    val c = LocalStyleBColors.current
    val isZh = LocalIsChinese.current
    val enabledTabs = remember(member.enableChildGrowth, member.enableVision, member.enableDental) {
        buildList {
            add(HealthModuleTab.INDICATORS)
            add(HealthModuleTab.REMINDERS)
            if (member.enableChildGrowth) add(HealthModuleTab.CHILD_GROWTH)
            if (member.enableVision) add(HealthModuleTab.VISION)
            if (member.enableDental) add(HealthModuleTab.DENTAL)
        }
    }
    var activeTabName by rememberSaveable(member.id) { mutableStateOf(HealthModuleTab.INDICATORS.name) }
    val activeTab = enabledTabs.firstOrNull { it.name == activeTabName } ?: HealthModuleTab.INDICATORS
    if (activeTab.name != activeTabName) {
        activeTabName = activeTab.name
    }

    var showAddIndicator by remember { mutableStateOf(false) }
    var showAddGrowth by remember { mutableStateOf(false) }
    var showAddReminder by remember { mutableStateOf(false) }
    var showAddVision by remember { mutableStateOf(false) }
    var showAddDental by remember { mutableStateOf(false) }
    var selectedIndicatorName by rememberSaveable { mutableStateOf<String?>(null) }

    val pendingReminderCount = remember(reminders) { reminders.count { !it.isCompleted } }

    Column(modifier = Modifier.fillMaxSize()) {
        // Hide top module strip when inside Level-2 single-indicator detail view
        if (activeTab != HealthModuleTab.INDICATORS || selectedIndicatorName == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    enabledTabs.forEach { tab ->
                        val selected = tab == activeTab
                        val baseLabel = if (isZh) tab.labelZh else tab.labelEn
                        val tabText = if (tab == HealthModuleTab.REMINDERS && pendingReminderCount > 0) {
                            "$baseLabel ($pendingReminderCount)"
                        } else {
                            baseLabel
                        }
                        Surface(
                            onClick = { activeTabName = tab.name },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) c.cardSurface else c.subtleSurface,
                            border = if (selected) BorderStroke(1.dp, c.primary) else null
                        ) {
                            Text(
                                text = tabText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) c.textPrimary else c.textSecondary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
                Surface(
                    onClick = {
                        when (activeTab) {
                            HealthModuleTab.INDICATORS -> showAddIndicator = true
                            HealthModuleTab.REMINDERS -> showAddReminder = true
                            HealthModuleTab.CHILD_GROWTH -> showAddGrowth = true
                            HealthModuleTab.VISION -> showAddVision = true
                            HealthModuleTab.DENTAL -> showAddDental = true
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = c.primary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (isZh) activeTab.addZh else activeTab.addEn,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = c.onPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        when (activeTab) {
            HealthModuleTab.INDICATORS -> LabIndicatorsTabContent(
                indicators = indicators,
                selectedIndicatorName = selectedIndicatorName,
                onSelectIndicator = { selectedIndicatorName = it },
                onDeleteIndicator = onDeleteIndicator,
                onNormalizeIndicators = onNormalizeIndicators
            )
            HealthModuleTab.REMINDERS -> RemindersTabContent(
                reminders = reminders,
                onToggleComplete = onToggleReminder,
                onDelete = onDeleteReminder
            )
            HealthModuleTab.CHILD_GROWTH -> ChildGrowthTabContent(
                member = member,
                records = growthRecords,
                onDelete = onDeleteChildGrowth
            )
            HealthModuleTab.VISION -> VisionTabContent(
                records = visionRecords,
                onDelete = onDeleteVision
            )
            HealthModuleTab.DENTAL -> DentalTabContent(
                records = dentalRecords,
                onDelete = onDeleteDental
            )
        }
    }

    if (showAddGrowth) {
        AddChildGrowthSheet(
            memberId = member.id,
            onDismiss = { showAddGrowth = false },
            onConfirm = {
                onAddChildGrowth(it)
                showAddGrowth = false
            }
        )
    }

    if (showAddIndicator) {
        AddIndicatorSheet(
            memberId = member.id,
            onDismiss = { showAddIndicator = false },
            onConfirm = {
                onAddIndicator(it)
                showAddIndicator = false
            }
        )
    }

    if (showAddReminder) {
        AddReminderSheet(
            memberId = member.id,
            onDismiss = { showAddReminder = false },
            onConfirm = {
                onAddReminder(it)
                showAddReminder = false
            }
        )
    }

    if (showAddVision) {
        AddVisionSheet(
            memberId = member.id,
            onDismiss = { showAddVision = false },
            onConfirm = {
                onAddVision(it)
                showAddVision = false
            }
        )
    }

    if (showAddDental) {
        AddDentalSheet(
            memberId = member.id,
            onDismiss = { showAddDental = false },
            onConfirm = {
                onAddDental(it)
                showAddDental = false
            }
        )
    }
}

@Composable
private fun SegmentedTabButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStyleBColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) c.cardSurface else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, c.cardBorder) else null,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) c.textPrimary else c.textSecondary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ChildGrowthTabContent(
    member: FamilyMember?,
    records: List<ChildGrowthRecord>,
    onDelete: (ChildGrowthRecord) -> Unit
) {
    val c = LocalStyleBColors.current
    if (records.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            AppleEmptyState(
                icon = Icons.Rounded.ChildCare,
                title = "暂无儿保生长数据",
                subtitle = "点击右上角「记儿保」记录身长、体重、头围与发育评估"
            )
        }
        return
    }

    var metricIndex by rememberSaveable { mutableIntStateOf(0) }
    val metricLabels = listOf("身长/身高" to "cm", "体重" to "kg", "头围" to "cm")

    val chartPoints = remember(records, metricIndex) {
        records.mapNotNull { rec ->
            val v = when (metricIndex) {
                0 -> rec.heightCm
                1 -> rec.weightKg
                else -> rec.headCircCm
            } ?: return@mapNotNull null
            ChartPoint(date = rec.recordedDate, value = v, isAbnormal = false)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                metricLabels.forEachIndexed { idx, (label, _) ->
                    val selected = metricIndex == idx
                    Surface(
                        onClick = { metricIndex = idx },
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) c.primarySoft else c.cardSurface,
                        border = BorderStroke(1.dp, if (selected) c.primary else c.cardBorder)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) c.primaryText else c.textSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        if (chartPoints.isNotEmpty()) {
            item {
                val (label, unit) = metricLabels[metricIndex]
                val latestVal = chartPoints.lastOrNull()?.value
                GenericTrendChartCard(
                    title = "${member?.name ?: "宝宝"} · $label",
                    latestValueText = latestVal?.toString() ?: "-",
                    unit = unit,
                    statusLabel = "共 ${chartPoints.size} 次记录",
                    isAbnormal = false,
                    deltaText = null,
                    subtitle = null,
                    points = chartPoints,
                    refLow = null,
                    refHigh = null
                )
            }
        }

        items(records.reversed(), key = { it.id }) { rec ->
            val ageAtCheck = formatAgeLabel(member?.birthDate, member?.birthYear, rec.recordedDate)
            AppleCard(cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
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
                            ageAtCheck?.let {
                                ApplePillBadge(
                                    text = it,
                                    backgroundColor = c.primarySoft,
                                    contentColor = c.primaryText
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            rec.heightCm?.let { GrowthValuePill("身长", "${it} cm") }
                            rec.weightKg?.let { GrowthValuePill("体重", "${it} kg") }
                            rec.headCircCm?.let { GrowthValuePill("头围", "${it} cm") }
                        }
                        if (rec.milestoneNotes.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(text = "发育评估：${rec.milestoneNotes}", style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
                        }
                        if (rec.feedingNotes.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(text = "喂养指导：${rec.feedingNotes}", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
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

@Composable
private fun GrowthValuePill(label: String, value: String) {
    val c = LocalStyleBColors.current
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = c.textTertiary)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = c.primary)
    }
}

private data class IndicatorOverviewItem(
    val name: String,
    val category: String,
    val records: List<LabIndicator>, // sorted oldest -> newest
    val latest: LabIndicator,
    val isHigh: Boolean,
    val isLow: Boolean
) {
    val isAbnormal: Boolean get() = isHigh || isLow
}

@Composable
private fun LabIndicatorsTabContent(
    indicators: List<LabIndicator>,
    selectedIndicatorName: String?,
    onSelectIndicator: (String?) -> Unit,
    onDeleteIndicator: (LabIndicator) -> Unit,
    onNormalizeIndicators: () -> Unit
) {
    val c = LocalStyleBColors.current

    // If user selected a specific indicator, verify it still exists
    val activeDetailList = remember(indicators, selectedIndicatorName) {
        if (selectedIndicatorName == null) emptyList()
        else indicators.filter { it.indicatorName == selectedIndicatorName }.sortedBy { it.recordedDate }
    }
    if (selectedIndicatorName != null && activeDetailList.isEmpty()) {
        onSelectIndicator(null)
    }

    // Level 2: Detail view for a single indicator
    if (selectedIndicatorName != null && activeDetailList.isNotEmpty()) {
        BackHandler { onSelectIndicator(null) }
        IndicatorDetailView(
            indicatorName = selectedIndicatorName,
            records = activeDetailList,
            onBack = { onSelectIndicator(null) },
            onDeleteIndicator = onDeleteIndicator
        )
        return
    }

    // Level 1: Overview list with search, abnormal filter, category tabs, and sparklines
    if (indicators.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            AppleEmptyState(
                icon = Icons.AutoMirrored.Rounded.ShowChart,
                title = "暂无化验指标记录",
                subtitle = "点击右上角「录指标」手动录入，或在病历页用 AI 拍照/PDF 自动提取"
            )
        }
        return
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var onlyAbnormal by rememberSaveable { mutableStateOf(false) }
    var selectedCategory by rememberSaveable { mutableStateOf("全部") }

    val mergeableCount = remember(indicators) {
        val groupedKeys = indicators.groupBy {
            StandardIndicators.normalizeKey(StandardIndicators.match(it.indicatorName).canonicalName)
        }
        indicators.count { item ->
            val match = StandardIndicators.match(item.indicatorName)
            val key = StandardIndicators.normalizeKey(match.canonicalName)
            val hasDifferentAliasInGroup = (groupedKeys[key]?.map { it.indicatorName }?.distinct()?.size ?: 0) > 1
            (match.isStandard && item.indicatorName != match.canonicalName) || hasDifferentAliasInGroup
        }
    }

    val allOverviews = remember(indicators) {
        val categoryOrder = StandardIndicators.ALL.map { it.category }.distinct() + "其他"
        indicators.groupBy { it.indicatorName }
            .map { (name, list) ->
                val sorted = list.sortedBy { it.recordedDate }
                val latest = sorted.last()
                val match = StandardIndicators.match(name)
                val cat = match.definition?.category ?: "其他"
                val isHigh = latest.refHigh != null && latest.value > latest.refHigh
                val isLow = latest.refLow != null && latest.value < latest.refLow
                IndicatorOverviewItem(
                    name = name,
                    category = cat,
                    records = sorted,
                    latest = latest,
                    isHigh = isHigh,
                    isLow = isLow
                )
            }
            .sortedWith(
                compareBy<IndicatorOverviewItem>(
                    { categoryOrder.indexOf(it.category).let { idx -> if (idx < 0) 999 else idx } },
                    { !it.isAbnormal },
                    { -it.records.size },
                    { it.name }
                )
            )
    }

    val abnormalCount = remember(allOverviews) { allOverviews.count { it.isAbnormal } }
    val availableCategories = remember(allOverviews) {
        listOf("全部") + allOverviews.map { it.category }.distinct()
    }
    if (selectedCategory !in availableCategories) {
        selectedCategory = "全部"
    }

    val filteredOverviews = remember(allOverviews, searchQuery, onlyAbnormal, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        allOverviews.filter { item ->
            if (onlyAbnormal && !item.isAbnormal) return@filter false
            if (selectedCategory != "全部" && item.category != selectedCategory) return@filter false
            if (q.isEmpty()) return@filter true
            item.name.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                StandardIndicators.normalizeKey(item.name).contains(StandardIndicators.normalizeKey(q))
        }
    }

    val groupedOverviews = remember(filteredOverviews) {
        filteredOverviews.groupBy { it.category }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // One-click merge banner if duplicate/non-standard indicator names exist
        if (mergeableCount > 0) {
            Surface(
                color = c.warningSoft,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "检测到 $mergeableCount 条可规范/重复命名的指标",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = c.warningText,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        onClick = onNormalizeIndicators,
                        shape = RoundedCornerShape(10.dp),
                        color = c.primary
                    ) {
                        Text(
                            text = "一键归并",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = c.onPrimary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Indicator Search Box
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    tr("搜索指标名或缩写（如 BMI / 尿酸 / ALT）...", "Search lab name or code (BMI / UA / ALT)..."),
                    color = c.textTertiary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = c.textTertiary)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "清除搜索", tint = c.textSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = c.cardSurface,
                unfocusedContainerColor = c.cardSurface,
                focusedBorderColor = c.primary,
                unfocusedBorderColor = c.cardBorder,
                focusedTextColor = c.textPrimary,
                unfocusedTextColor = c.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        // All vs Abnormal Filter Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = { onlyAbnormal = false },
                shape = RoundedCornerShape(12.dp),
                color = if (!onlyAbnormal) c.cardSurface else c.subtleSurface,
                border = if (!onlyAbnormal) BorderStroke(1.dp, c.primary) else null,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tr("全部指标 (${allOverviews.size})", "All (${allOverviews.size})"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (!onlyAbnormal) FontWeight.Bold else FontWeight.Medium,
                        color = if (!onlyAbnormal) c.textPrimary else c.textSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Surface(
                onClick = { onlyAbnormal = true },
                shape = RoundedCornerShape(12.dp),
                color = if (onlyAbnormal) c.dangerSoft else c.subtleSurface,
                border = if (onlyAbnormal) BorderStroke(1.dp, c.danger) else null,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tr("异常项 ($abnormalCount)", "Abnormal ($abnormalCount)"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (onlyAbnormal) FontWeight.Bold else FontWeight.Medium,
                        color = if (onlyAbnormal) c.dangerText else if (abnormalCount > 0) c.danger else c.textSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Category Filter Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            availableCategories.forEach { cat ->
                val selected = selectedCategory == cat
                Surface(
                    onClick = { selectedCategory = cat },
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) c.primarySoft else c.cardSurface,
                    border = BorderStroke(1.dp, if (selected) c.primary else c.cardBorder)
                ) {
                    Text(
                        text = displayIndicatorCategory(cat, LocalIsChinese.current),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) c.primaryText else c.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (filteredOverviews.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                AppleEmptyState(
                    icon = Icons.Rounded.Search,
                    title = if (onlyAbnormal) "没有异常指标" else "未找到匹配的指标",
                    subtitle = if (onlyAbnormal) "当前筛选范围内所有指标均在正常参考区间" else "试试更换搜索关键词或切换全部分类"
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                groupedOverviews.forEach { (category, itemsInCat) ->
                    item(key = "cat_header_$category") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = displayIndicatorCategory(category, LocalIsChinese.current),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = c.textSecondary
                            )
                            Text(
                                text = tr("${itemsInCat.size} 项", "${itemsInCat.size}"),
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textTertiary
                            )
                        }
                    }

                    item(key = "cat_card_$category") {
                        AppleCard(cornerRadius = 20.dp) {
                            Column {
                                itemsInCat.forEachIndexed { idx, overview ->
                                    IndicatorOverviewRow(
                                        item = overview,
                                        onClick = { onSelectIndicator(overview.name) }
                                    )
                                    if (idx < itemsInCat.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            thickness = 1.dp,
                                            color = c.cardBorder
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IndicatorOverviewRow(
    item: IndicatorOverviewItem,
    onClick: () -> Unit
) {
    val c = LocalStyleBColors.current
    val latest = item.latest
    val refRangeText = when {
        latest.refLow != null && latest.refHigh != null ->
            "${latest.refLow} – ${latest.refHigh} ${latest.unit}".trim()
        latest.refLow != null -> "≥ ${latest.refLow} ${latest.unit}".trim()
        latest.refHigh != null -> "≤ ${latest.refHigh} ${latest.unit}".trim()
        else -> formatDate(latest.recordedDate)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Name + Reference Range
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayIndicatorName(item.name, LocalIsChinese.current),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = refRangeText,
                style = MaterialTheme.typography.labelSmall,
                color = c.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Middle: Mini Sparkline (if >= 2 data points)
        if (item.records.size >= 2) {
            Spacer(Modifier.width(8.dp))
            MiniSparkline(
                values = item.records.map { it.value },
                lineColor = if (item.isAbnormal) c.danger else c.primary,
                modifier = Modifier
                    .width(46.dp)
                    .height(24.dp)
            )
        }

        Spacer(Modifier.width(10.dp))

        // Right: Value + Status/Unit + Chevron
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = latest.value.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (item.isAbnormal) c.danger else c.textPrimary,
                maxLines = 1,
                softWrap = false
            )
            val subRight = when {
                item.isHigh -> "偏高 ↑"
                item.isLow -> "偏低 ↓"
                latest.unit.isNotBlank() -> latest.unit
                else -> "${item.records.size}次"
            }
            Text(
                text = subRight,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (item.isAbnormal) FontWeight.Bold else FontWeight.Normal,
                color = if (item.isAbnormal) c.danger else c.textTertiary,
                maxLines = 1,
                softWrap = false
            )
        }

        Spacer(Modifier.width(4.dp))
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "查看趋势",
            tint = c.textTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun MiniSparkline(
    values: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val minV = values.minOrNull() ?: 0.0
        val maxV = values.maxOrNull() ?: 1.0
        val range = (maxV - minV).coerceAtLeast(0.0001)
        val padY = 4f
        val h = (size.height - padY * 2).coerceAtLeast(1f)
        val w = size.width.coerceAtLeast(1f)

        val pts = values.mapIndexed { idx, v ->
            val x = w * idx / (values.size - 1).toFloat()
            val ratio = ((v - minV) / range).toFloat().coerceIn(0f, 1f)
            val y = padY + h * (1f - ratio)
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(pts.last().x, size.height)
            lineTo(pts.first().x, size.height)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun IndicatorDetailView(
    indicatorName: String,
    records: List<LabIndicator>,
    onBack: () -> Unit,
    onDeleteIndicator: (LabIndicator) -> Unit
) {
    val c = LocalStyleBColors.current
    val latest = records.last()
    val previous = if (records.size >= 2) records[records.size - 2] else null

    val unit = latest.unit
    val refLow = latest.refLow
    val refHigh = latest.refHigh
    val isHigh = refHigh != null && latest.value > refHigh
    val isLow = refLow != null && latest.value < refLow
    val isAbnormal = isHigh || isLow
    val statusLabel = when {
        isHigh -> "偏高 ↑"
        isLow -> "偏低 ↓"
        refLow != null || refHigh != null -> "正常"
        else -> "共 ${records.size} 次"
    }

    val deltaText = previous?.let { prev ->
        val diff = latest.value - prev.value
        val sign = if (diff > 0) "+" else ""
        "较上次 $sign${String.format(Locale.US, "%.2f", diff).trimEnd('0').trimEnd('.')} $unit".trim()
    }

    val spanSubtitle = if (records.size >= 2) {
        "${formatDate(records.first().recordedDate)} ~ ${formatDate(latest.recordedDate)} · 共 ${records.size} 次记录"
    } else {
        "${formatDate(latest.recordedDate)} · 1 次记录"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Level-2 Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = c.cardSurface,
                border = BorderStroke(1.dp, c.cardBorder),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回指标列表",
                        tint = c.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayIndicatorName(indicatorName, LocalIsChinese.current),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spanSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GenericTrendChartCard(
                    title = "最新结果 · ${formatDate(latest.recordedDate)}",
                    latestValueText = latest.value.toString(),
                    unit = unit,
                    statusLabel = statusLabel,
                    isAbnormal = isAbnormal,
                    deltaText = deltaText,
                    subtitle = if (refLow != null && refHigh != null)
                        "正常参考带：$refLow – $refHigh $unit"
                    else null,
                    points = records.map { item ->
                        val abn = (item.refLow != null && item.value < item.refLow) ||
                            (item.refHigh != null && item.value > item.refHigh)
                        ChartPoint(item.recordedDate, item.value, abn)
                    },
                    refLow = refLow,
                    refHigh = refHigh
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "历史记录",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = c.textSecondary
                    )
                    Text(
                        text = "${records.size} 条",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textTertiary
                    )
                }
            }

            items(records.reversed(), key = { it.id }) { item ->
                val itemHigh = item.refHigh != null && item.value > item.refHigh
                val itemLow = item.refLow != null && item.value < item.refLow
                val itemAbn = itemHigh || itemLow
                AppleCard(cornerRadius = 20.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${item.value} ${item.unit}".trim(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (itemAbn) c.danger else c.textPrimary
                                )
                                if (itemHigh || itemLow) {
                                    ApplePillBadge(
                                        text = if (itemHigh) "偏高 ↑" else "偏低 ↓",
                                        backgroundColor = c.dangerSoft,
                                        contentColor = c.dangerText
                                    )
                                } else if (item.refLow != null || item.refHigh != null) {
                                    ApplePillBadge(
                                        text = "正常",
                                        backgroundColor = c.primarySoft,
                                        contentColor = c.primaryText
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            val dateStr = formatDate(item.recordedDate)
                            val refText = if (item.refLow != null || item.refHigh != null) {
                                " · 参考 ${item.refLow ?: "-"} – ${item.refHigh ?: "-"}"
                            } else ""
                            Text(text = "$dateStr$refText", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            if (item.notes.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(text = item.notes, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                        }
                        IconButton(onClick = { onDeleteIndicator(item) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = c.textTertiary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

private data class ChartPoint(val date: Long, val value: Double, val isAbnormal: Boolean)

@Composable
private fun GenericTrendChartCard(
    title: String,
    latestValueText: String,
    unit: String,
    statusLabel: String,
    isAbnormal: Boolean,
    deltaText: String?,
    subtitle: String?,
    points: List<ChartPoint>,
    refLow: Double?,
    refHigh: Double?
) {
    val c = LocalStyleBColors.current
    AppleCard(cornerRadius = 24.dp) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = latestValueText,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isAbnormal) c.danger else c.textPrimary
                        )
                        if (unit.isNotBlank()) {
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = unit,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                }
                ApplePillBadge(
                    text = statusLabel,
                    backgroundColor = if (isAbnormal) c.dangerSoft else c.primarySoft,
                    contentColor = if (isAbnormal) c.dangerText else c.primaryText
                )
            }

            if (!deltaText.isNullOrBlank() || !subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                val metaLine = listOfNotNull(deltaText, subtitle).joinToString(" · ")
                Text(text = metaLine, style = MaterialTheme.typography.bodySmall, color = c.textTertiary)
            }

            Spacer(Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                if (points.isEmpty()) return@Canvas

                val padLeft = 78f
                val padRight = 32f
                val padTop = 26f
                val padBottom = 48f
                val chartW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                val allVals = buildList {
                    points.forEach { add(it.value) }
                    refLow?.let { add(it) }
                    refHigh?.let { add(it) }
                }
                val rawMin = allVals.minOrNull() ?: 0.0
                val rawMax = allVals.maxOrNull() ?: 1.0
                val span = max(rawMax - rawMin, 1.0)
                val minVal = rawMin - span * 0.16
                val maxVal = rawMax + span * 0.16
                val range = (maxVal - minVal).coerceAtLeast(0.001)

                fun yFor(v: Double): Float {
                    val ratio = ((v - minVal) / range).toFloat().coerceIn(0f, 1f)
                    return padTop + chartH * (1f - ratio)
                }

                if (refLow != null && refHigh != null) {
                    val topY = yFor(refHigh)
                    val bottomY = yFor(refLow)
                    drawRect(
                        color = c.chartRefBand,
                        topLeft = Offset(padLeft, topY),
                        size = Size(chartW, (bottomY - topY).coerceAtLeast(2f))
                    )
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    drawLine(
                        color = c.chartRefBorder,
                        start = Offset(padLeft, topY),
                        end = Offset(padLeft + chartW, topY),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )
                    drawLine(
                        color = c.chartRefBorder,
                        start = Offset(padLeft, bottomY),
                        end = Offset(padLeft + chartW, bottomY),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )
                }

                val axisPaint = Paint().apply {
                    color = android.graphics.Color.parseColor(c.chartAxisTextHex)
                    textSize = 25f
                    isAntiAlias = true
                }
                val valuePaint = Paint().apply {
                    color = android.graphics.Color.parseColor(c.chartValueTextHex)
                    textSize = 24f
                    isAntiAlias = true
                    isFakeBoldText = true
                }

                for (i in 0..3) {
                    val v = minVal + (range * i / 3.0)
                    val y = yFor(v)
                    drawLine(
                        color = c.chartGrid,
                        start = Offset(padLeft, y),
                        end = Offset(padLeft + chartW, y),
                        strokeWidth = 2f
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        String.format(Locale.US, "%.1f", v),
                        4f,
                        y + 8f,
                        axisPaint
                    )
                }

                val coords = points.mapIndexed { idx, item ->
                    val x = if (points.size == 1) {
                        padLeft + chartW / 2f
                    } else {
                        padLeft + chartW * idx / (points.size - 1).toFloat()
                    }
                    Offset(x, yFor(item.value))
                }

                if (coords.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.size - 1) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, padTop + chartH)
                        lineTo(coords.first().x, padTop + chartH)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(c.chartFillTop, Color.Transparent),
                            startY = padTop,
                            endY = padTop + chartH
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = c.primary,
                        style = Stroke(width = 6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                val dateFmt = SimpleDateFormat("yy/MM", Locale.CHINA)
                coords.forEachIndexed { idx, pt ->
                    val item = points[idx]
                    val dotColor = if (item.isAbnormal) c.danger else c.primary
                    if (item.isAbnormal || idx == coords.lastIndex) {
                        drawCircle(color = dotColor.copy(alpha = 0.25f), radius = 17f, center = pt)
                    }
                    drawCircle(color = c.cardSurface, radius = 11f, center = pt)
                    drawCircle(color = dotColor, radius = 7.5f, center = pt)

                    drawContext.canvas.nativeCanvas.drawText(
                        item.value.toString(),
                        (pt.x - 18f).coerceAtLeast(padLeft),
                        (pt.y - 18f).coerceAtLeast(22f),
                        valuePaint
                    )
                    if (points.size <= 6 || idx == 0 || idx == points.lastIndex || idx % max(1, points.size / 4) == 0) {
                        drawContext.canvas.nativeCanvas.drawText(
                            dateFmt.format(Date(item.date)),
                            min(pt.x - 28f, size.width - 72f).coerceAtLeast(padLeft - 10f),
                            size.height - 10f,
                            axisPaint
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddChildGrowthSheet(
    memberId: Long,
    onDismiss: () -> Unit,
    onConfirm: (ChildGrowthRecord) -> Unit
) {
    val c = LocalStyleBColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dateText by remember { mutableStateOf(formatDate(System.currentTimeMillis())) }
    var heightText by remember { mutableStateOf("") }
    var weightText by remember { mutableStateOf("") }
    var headText by remember { mutableStateOf("") }
    var milestones by remember { mutableStateOf("") }
    var feeding by remember { mutableStateOf("") }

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
                text = "记录儿童保健数据",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = c.textPrimary
            )
            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text("儿保日期 (YYYY-MM-DD)") },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { heightText = it },
                    label = { Text("身长/身高(cm)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("体重(kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = headText,
                onValueChange = { headText = it },
                label = { Text("头围(cm)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = milestones,
                onValueChange = { milestones = it },
                label = { Text("发育评估（大运动/精细动作/语言/出牙）") },
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = feeding,
                onValueChange = { feeding = it },
                label = { Text("喂养与医生指导（如维D/铁剂/辅食）") },
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            val h = heightText.toDoubleOrNull()
            val w = weightText.toDoubleOrNull()
            val hc = headText.toDoubleOrNull()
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
                    enabled = h != null || w != null || hc != null || milestones.isNotBlank(),
                    onClick = {
                        onConfirm(
                            ChildGrowthRecord(
                                memberId = memberId,
                                recordedDate = parseDateOrNow(dateText),
                                heightCm = h,
                                weightKg = w,
                                headCircCm = hc,
                                milestoneNotes = milestones.trim(),
                                feedingNotes = feeding.trim()
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                ) { Text("保存儿保记录", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddIndicatorSheet(
    memberId: Long,
    onDismiss: () -> Unit,
    onConfirm: (LabIndicator) -> Unit
) {
    val c = LocalStyleBColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("血红蛋白(Hb)") }
    var valueText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("g/L") }
    var refLow by remember { mutableStateOf("120.0") }
    var refHigh by remember { mutableStateOf("160.0") }
    var dateText by remember { mutableStateOf(formatDate(System.currentTimeMillis())) }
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
                text = "录入检验指标",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = c.textPrimary
            )
            Text("选择标准体检指标：", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StandardIndicators.ALL.forEach { preset ->
                    FilterChip(
                        selected = name == preset.canonicalName,
                        onClick = {
                            name = preset.canonicalName
                            unit = preset.defaultUnit
                            refLow = preset.defaultRefLow?.toString() ?: ""
                            refHigh = preset.defaultRefHigh?.toString() ?: ""
                        },
                        label = { Text(preset.canonicalName) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = c.primarySoft,
                            selectedLabelColor = c.primaryText
                        )
                    )
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("指标名称 *") },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = { Text("检测数值 *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("单位") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = refLow,
                    onValueChange = { refLow = it },
                    label = { Text("参考下限") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = refHigh,
                    onValueChange = { refHigh = it },
                    label = { Text("参考上限") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text("检查日期 (YYYY-MM-DD)") },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("备注") },
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            val numericValue = valueText.toDoubleOrNull()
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
                    enabled = name.isNotBlank() && numericValue != null,
                    onClick = {
                        onConfirm(
                            LabIndicator(
                                memberId = memberId,
                                indicatorName = name.trim(),
                                value = numericValue!!,
                                unit = unit.trim(),
                                refLow = refLow.toDoubleOrNull(),
                                refHigh = refHigh.toDoubleOrNull(),
                                recordedDate = parseDateOrNow(dateText),
                                notes = notes.trim()
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                ) { Text("保存指标", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
