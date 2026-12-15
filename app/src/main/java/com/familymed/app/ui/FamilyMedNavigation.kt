package com.familymed.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.familymed.app.export.PdfExportMode
import com.familymed.app.ui.theme.AppLanguageMode
import com.familymed.app.ui.theme.LocalIsChinese
import com.familymed.app.ui.theme.LocalStyleBColors
import com.familymed.app.ui.theme.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class NavTab(val label: String, val icon: ImageVector)

private sealed interface NavRoute {
    data object Members : NavRoute
    data object Settings : NavRoute
    data class MemberTimeline(val memberId: Long) : NavRoute
    data class MemberIndicators(val memberId: Long) : NavRoute
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyMedAppRoot(
    viewModel: MainViewModel,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    languageMode: AppLanguageMode,
    onChangeLanguageMode: (AppLanguageMode) -> Unit
) {
    val c = LocalStyleBColors.current
    val isZh = LocalIsChinese.current

    val members by viewModel.members.collectAsState()
    val memberStats by viewModel.memberStats.collectAsState()
    val visits by viewModel.visitsForSelected.collectAsState()
    val attachmentsByVisit by viewModel.attachmentsByVisit.collectAsState()
    val indicators by viewModel.indicatorsForSelected.collectAsState()
    val growthRecords by viewModel.childGrowthForSelected.collectAsState()
    val reminders by viewModel.remindersForSelected.collectAsState()
    val visionRecords by viewModel.visionForSelected.collectAsState()
    val dentalRecords by viewModel.dentalForSelected.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val aiConfig by viewModel.aiConfig.collectAsState()
    val availableModels by viewModel.availableModels.collectAsState()
    val isFetchingModels by viewModel.isFetchingModels.collectAsState()
    val isAnalyzingImage by viewModel.isAnalyzingImage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    var homeTab by rememberSaveable { mutableIntStateOf(0) }
    var openedMemberId by rememberSaveable { mutableStateOf<Long?>(null) }
    var detailTab by rememberSaveable { mutableIntStateOf(0) }

    val openedMember = remember(members, openedMemberId) {
        openedMemberId?.let { id -> members.firstOrNull { it.id == id } }
    }
    if (openedMemberId != null && openedMember == null) {
        openedMemberId = null
    }

    BackHandler(enabled = openedMember != null) {
        openedMemberId = null
    }

    val homeTabs = remember(isZh) {
        listOf(
            NavTab(if (isZh) "成员" else "Family", Icons.Rounded.Groups),
            NavTab(if (isZh) "备份与设置" else "Settings", Icons.Rounded.Security)
        )
    }
    val detailTabs = remember(isZh) {
        listOf(
            NavTab(if (isZh) "病历与报告" else "Records", Icons.AutoMirrored.Rounded.EventNote),
            NavTab(if (isZh) "健康与指标" else "Vitals", Icons.AutoMirrored.Rounded.ShowChart)
        )
    }

    var showPdfExportDialog by remember { mutableStateOf(false) }
    var pendingExportMode by remember { mutableStateOf(PdfExportMode.FULL_SUMMARY) }
    val pdfExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val mem = openedMember
        if (uri != null && mem != null) {
            viewModel.exportMemberPdf(mem, pendingExportMode, uri)
        }
    }

    Scaffold(
        containerColor = c.canvas,
        topBar = {
            if (openedMember == null) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = c.canvas,
                        titleContentColor = c.textPrimary
                    ),
                    title = {
                        Column {
                            Text(
                                text = if (homeTab == 0) tr("初安", "OriginCare") else tr("备份与设置", "Backup & Settings"),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (homeTab == 0)
                                    tr("本地 AES 加密 · 守护全家初心与健康", "Local-first AES encrypted family health")
                                else
                                    tr("语言、AI 识图与加密备份包", "Language, AI API & encrypted backups"),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                    },
                    actions = {
                        Surface(
                            onClick = onToggleDarkMode,
                            shape = CircleShape,
                            color = c.cardSurface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier
                                .padding(end = 14.dp)
                                .size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (isDarkMode) "切换亮色" else "切换深色",
                                    tint = c.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                )
            } else {
                val age = formatAgeLabel(openedMember.birthDate, openedMember.birthYear)
                val subtitle = buildList {
                    add(openedMember.relation)
                    age?.let { add(it) }
                    if (openedMember.bloodType != "未知") {
                        add(if (openedMember.bloodType.contains("型")) openedMember.bloodType else "${openedMember.bloodType}型血")
                    }
                }.joinToString(" · ")

                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = c.canvas,
                        titleContentColor = c.textPrimary
                    ),
                    navigationIcon = {
                        Surface(
                            onClick = { openedMemberId = null },
                            shape = CircleShape,
                            color = c.cardSurface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "返回家庭成员列表",
                                    tint = c.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    },
                    title = {
                        Column(modifier = Modifier.padding(start = 8.dp)) {
                            Text(
                                text = if (isZh) "${openedMember.name}的档案" else "${openedMember.name}'s Profile",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (subtitle.isNotEmpty()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                        }
                    },
                    actions = {
                        Surface(
                            onClick = { showPdfExportDialog = true },
                            shape = CircleShape,
                            color = c.cardSurface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = "导出 PDF 病历摘要",
                                    tint = c.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = onToggleDarkMode,
                            shape = CircleShape,
                            color = c.cardSurface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier
                                .padding(end = 14.dp)
                                .size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (isDarkMode) "切换亮色" else "切换深色",
                                    tint = c.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                )
            }
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        bottomBar = {
            val activeTabs = if (openedMember == null) homeTabs else detailTabs
            val activeIndex = if (openedMember == null) homeTab else detailTab
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.canvas)
                    .navigationBarsPadding()
                    .padding(top = 6.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                FloatingPillBottomBar(
                    tabs = activeTabs,
                    selectedIndex = activeIndex,
                    onSelect = { idx ->
                        if (openedMember == null) homeTab = idx else detailTab = idx
                    }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.canvas)
                .padding(padding)
        ) {
            val currentRoute: NavRoute = when {
                openedMember == null && homeTab == 0 -> NavRoute.Members
                openedMember == null -> NavRoute.Settings
                detailTab == 0 -> NavRoute.MemberTimeline(openedMember.id)
                else -> NavRoute.MemberIndicators(openedMember.id)
            }
            AnimatedContent(
                targetState = currentRoute,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "screen_transition",
                modifier = Modifier.fillMaxSize()
            ) { route ->
                when (route) {
                    NavRoute.Members -> MembersScreen(
                        members = members,
                        memberStats = memberStats,
                        onOpenMember = { id ->
                            viewModel.selectMember(id)
                            openedMemberId = id
                            detailTab = 0
                        },
                        onSaveMember = { viewModel.saveMember(it) },
                        onDeleteMember = { viewModel.deleteMember(it) }
                    )

                    NavRoute.Settings -> SettingsBackupScreen(
                        openCvReady = viewModel.openCvReady,
                        languageMode = languageMode,
                        onChangeLanguageMode = onChangeLanguageMode,
                        aiConfig = aiConfig,
                        availableModels = availableModels,
                        isFetchingModels = isFetchingModels,
                        onSaveAiConfig = { viewModel.saveAiConfig(it) },
                        onFetchModels = { url, key -> viewModel.fetchAiModels(url, key) },
                        onExportBackup = { pwd, uri -> viewModel.exportEncryptedBackup(pwd, uri) },
                        onImportBackup = { pwd, uri -> viewModel.importEncryptedBackup(pwd, uri) }
                    )

                    is NavRoute.MemberTimeline -> {
                        val targetMember = members.firstOrNull { it.id == route.memberId } ?: openedMember
                        if (targetMember != null) {
                            TimelineScreen(
                                member = targetMember,
                                visits = visits,
                                attachmentsByVisit = attachmentsByVisit,
                                openCvReady = viewModel.openCvReady,
                                isAnalyzingImage = isAnalyzingImage,
                                reportFileProvider = { viewModel.reportFile(it) },
                                onSaveVisit = { viewModel.saveVisit(it) },
                                onDeleteVisit = { viewModel.deleteVisit(it) },
                                onSaveScannedReport = { vId, mId, title, bmp ->
                                    viewModel.saveScannedReport(vId, mId, title, bmp)
                                },
                                onSavePdfAttachment = { vId, mId, title, uri ->
                                    viewModel.savePdfAttachment(vId, mId, title, uri)
                                },
                                onUpdateAttachmentOcr = { att, text ->
                                    viewModel.updateAttachmentOcrText(att, text)
                                },
                                onReRunOcr = { att -> viewModel.reRunOcrForAttachment(att) },
                                onMergeOcrToSummary = { v -> viewModel.mergeAllOcrToVisitSummary(v) },
                                onDeleteAttachment = { att -> viewModel.deleteAttachment(att) },
                                onAnalyzeImageWithAi = { bmp, mem, cb ->
                                    viewModel.analyzeImageWithAi(bmp, mem, cb)
                                },
                                onSaveAiParsedBundle = { mId, bmp, parsed, incG, incI ->
                                    viewModel.saveAiParsedBundle(mId, bmp, parsed, incG, incI)
                                },
                                onAnalyzePdfWithAi = { uri, mem, cb ->
                                    viewModel.analyzePdfWithAi(uri, mem, cb)
                                },
                                onSaveAiParsedPdfBundle = { mId, uri, parsed, incG, incI ->
                                    viewModel.saveAiParsedPdfBundle(mId, uri, parsed, incG, incI)
                                }
                            )
                        }
                    }

                    is NavRoute.MemberIndicators -> {
                        val targetMember = members.firstOrNull { it.id == route.memberId } ?: openedMember
                        if (targetMember != null) {
                            IndicatorsScreen(
                                member = targetMember,
                                indicators = indicators,
                                growthRecords = growthRecords,
                                reminders = reminders,
                                visionRecords = visionRecords,
                                dentalRecords = dentalRecords,
                                onAddIndicator = { viewModel.addIndicator(it) },
                                onDeleteIndicator = { viewModel.deleteIndicator(it) },
                                onNormalizeIndicators = { viewModel.normalizeAndMergeIndicators() },
                                onAddChildGrowth = { viewModel.addChildGrowth(it) },
                                onDeleteChildGrowth = { viewModel.deleteChildGrowth(it) },
                                onAddReminder = { viewModel.addReminder(it, targetMember.name) },
                                onToggleReminder = { viewModel.toggleReminderCompleted(it, targetMember.name) },
                                onDeleteReminder = { viewModel.deleteReminder(it) },
                                onAddVision = { viewModel.addVisionRecord(it) },
                                onDeleteVision = { viewModel.deleteVisionRecord(it) },
                                onAddDental = { viewModel.addDentalRecord(it) },
                                onDeleteDental = { viewModel.deleteDentalRecord(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPdfExportDialog && openedMember != null) {
        val stamp = SimpleDateFormat("yyyyMMdd", Locale.CHINA).format(Date())
        AlertDialog(
            onDismissRequest = { showPdfExportDialog = false },
            containerColor = c.cardSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text(tr("导出 PDF 报告", "Export PDF Report"), fontWeight = FontWeight.Bold, color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = tr(
                            "本机离线生成 A4 排版 PDF，方便发给医生复诊查看、打印或理赔。",
                            "Generates an A4 PDF offline on your device for doctor visits or printing."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                    Surface(
                        onClick = {
                            pendingExportMode = PdfExportMode.FULL_SUMMARY
                            showPdfExportDialog = false
                            val prefix = if (isZh) "${openedMember.name}_初安病历摘要" else "${openedMember.name}_OriginCare_Summary"
                            pdfExportLauncher.launch("${prefix}_$stamp.pdf")
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = c.primarySoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(tr("完整病历与指标摘要 PDF", "Full Medical & Vitals PDF"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = c.primaryText)
                            Text(tr("包含基本信息、过敏史、最新指标表及历次就诊病历", "Profile, allergies, latest labs, and visit history"), style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        }
                    }
                    Surface(
                        onClick = {
                            pendingExportMode = PdfExportMode.INDICATORS_ONLY
                            showPdfExportDialog = false
                            val prefix = if (isZh) "${openedMember.name}_初安指标明细" else "${openedMember.name}_OriginCare_Labs"
                            pdfExportLauncher.launch("${prefix}_$stamp.pdf")
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = c.subtleSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(tr("仅检验指标历史明细 PDF", "Lab Indicators Only PDF"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = c.textPrimary)
                            Text(tr("按指标列出历次数值、参考范围及偏高/偏低标记", "Historical lab results, reference ranges, and flags"), style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPdfExportDialog = false }) {
                    Text(tr("取消", "Cancel"), color = c.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun FloatingPillBottomBar(
    tabs: List<NavTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStyleBColors.current
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = c.pillNavBg,
        border = BorderStroke(1.dp, c.pillNavBorder),
        shadowElevation = 10.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { idx, tab ->
                val selected = idx == selectedIndex
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (selected) c.pillActiveBg else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable { onSelect(idx) }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) c.pillActiveText else c.pillInactiveText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) c.pillActiveText else c.pillInactiveText
                    )
                }
            }
        }
    }
}
