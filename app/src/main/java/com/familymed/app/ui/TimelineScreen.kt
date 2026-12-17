package com.familymed.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.familymed.app.ai.AiParsedRecord
import com.familymed.app.data.FamilyMember
import com.familymed.app.data.MedicalVisit
import com.familymed.app.data.ReportAttachment
import com.familymed.app.data.VisitCategories
import com.familymed.app.ocr.PdfOcrHelper
import com.familymed.app.scanner.DocumentScannerEngine
import com.familymed.app.ui.theme.AppleCard
import com.familymed.app.ui.theme.AppleEmptyState
import com.familymed.app.ui.theme.ApplePillBadge
import com.familymed.app.ui.theme.LocalIsChinese
import com.familymed.app.ui.theme.LocalStyleBColors
import com.familymed.app.ui.theme.StyleBColors
import com.familymed.app.ui.theme.displayVisitCategory
import com.familymed.app.ui.theme.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun formatDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(millis))

fun parseDateOrNow(text: String): Long =
    parseDateOrNull(text) ?: System.currentTimeMillis()

fun parseDateOrNull(text: String): Long? {
    val clean = text.trim()
    if (clean.isEmpty()) return null
    return try {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).apply { isLenient = false }
        fmt.parse(clean)?.time
    } catch (_: Exception) {
        null
    }
}

private fun yearOf(millis: Long): Int =
    Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.YEAR)

private fun categoryBadgeColors(category: String, c: StyleBColors): Triple<Color, Color, Color> = when (category) {
    VisitCategories.INPATIENT -> Triple(c.dangerSoft, c.dangerText, c.danger)
    VisitCategories.ANNUAL_CHECKUP -> Triple(c.indigoSoft, c.indigo, c.indigo)
    VisitCategories.CHILD_HEALTH -> Triple(c.primarySoft, c.primaryText, c.primary)
    VisitCategories.VACCINATION -> Triple(c.warningSoft, c.warningText, c.warning)
    else -> Triple(c.blueSoft, c.blue, c.blue)
}

@Composable
fun MemberSelectorBar(
    members: List<FamilyMember>,
    selectedMemberId: Long?,
    onSelectMember: (Long) -> Unit
) {
    if (members.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        members.forEach { member ->
            val age = formatAgeLabel(member.birthDate, member.birthYear)
            FilterChip(
                selected = member.id == selectedMemberId,
                onClick = { onSelectMember(member.id) },
                label = {
                    Text(
                        if (age != null) "${member.name} · $age"
                        else "${member.name} (${member.relation})"
                    )
                }
            )
        }
    }
}

@Composable
fun TimelineScreen(
    member: FamilyMember,
    visits: List<MedicalVisit>,
    attachmentsByVisit: Map<Long, List<ReportAttachment>>,
    openCvReady: Boolean,
    isAnalyzingImage: Boolean,
    reportFileProvider: (String) -> File,
    onSaveVisit: (MedicalVisit) -> Unit,
    onDeleteVisit: (MedicalVisit) -> Unit,
    onSaveScannedReport: (visitId: Long, memberId: Long, title: String, flatBitmap: Bitmap) -> Unit,
    onSavePdfAttachment: (visitId: Long, memberId: Long, title: String, sourceUri: Uri) -> Unit,
    onUpdateAttachmentOcr: (ReportAttachment, String) -> Unit,
    onReRunOcr: (ReportAttachment) -> Unit,
    onMergeOcrToSummary: (MedicalVisit) -> Unit,
    onDeleteAttachment: (ReportAttachment) -> Unit,
    onAnalyzeImageWithAi: (Bitmap, FamilyMember, (AiParsedRecord) -> Unit) -> Unit,
    onSaveAiParsedBundle: (memberId: Long, bitmap: Bitmap, parsed: AiParsedRecord, includeGrowth: Boolean, includeIndicators: Boolean) -> Unit,
    onAnalyzePdfWithAi: (Uri, FamilyMember, (AiParsedRecord) -> Unit) -> Unit,
    onSaveAiParsedPdfBundle: (memberId: Long, pdfUri: Uri, parsed: AiParsedRecord, includeGrowth: Boolean, includeIndicators: Boolean) -> Unit
) {
    val c = LocalStyleBColors.current
    val isZh = LocalIsChinese.current
    val selectedMemberId: Long = member.id
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("全部") }
    var openedVisitId by rememberSaveable { mutableStateOf<Long?>(null) }

    val openedVisit = remember(visits, openedVisitId) {
        openedVisitId?.let { id -> visits.firstOrNull { it.id == id } }
    }
    if (openedVisitId != null && openedVisit == null) {
        openedVisitId = null
    }

    var showAddVisit by remember { mutableStateOf(false) }
    var editingVisit by remember { mutableStateOf<MedicalVisit?>(null) }
    var deletingVisit by remember { mutableStateOf<MedicalVisit?>(null) }

    var isAiAutoCreateMode by remember { mutableStateOf(false) }
    var targetVisitForAttach by remember { mutableStateOf<MedicalVisit?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingFlatBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var aiPendingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var aiPendingPdfUri by remember { mutableStateOf<Uri?>(null) }
    var aiParsedResult by remember { mutableStateOf<AiParsedRecord?>(null) }
    var viewingAttachmentId by remember { mutableStateOf<Long?>(null) }

    val allAttachmentsFlat = remember(attachmentsByVisit) {
        attachmentsByVisit.values.flatten()
    }
    val viewingAttachment = remember(viewingAttachmentId, allAttachmentsFlat) {
        viewingAttachmentId?.let { id -> allAttachmentsFlat.firstOrNull { it.id == id } }
    }

    val filteredVisits = remember(visits, attachmentsByVisit, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        visits.filter { visit ->
            val catOk = selectedCategory == "全部" || visit.category == selectedCategory
            if (!catOk) return@filter false
            if (q.isEmpty()) return@filter true

            val visitMatch = visit.hospital.lowercase().contains(q) ||
                visit.department.lowercase().contains(q) ||
                visit.doctorName.lowercase().contains(q) ||
                visit.diagnosis.lowercase().contains(q) ||
                visit.medications.lowercase().contains(q) ||
                visit.summaryText.lowercase().contains(q) ||
                visit.notes.lowercase().contains(q) ||
                visit.category.lowercase().contains(q)

            if (visitMatch) return@filter true

            attachmentsByVisit[visit.id].orEmpty().any { att ->
                att.title.lowercase().contains(q) || att.ocrText.lowercase().contains(q)
            }
        }
    }

    val groupedByYear = remember(filteredVisits) {
        filteredVisits.groupBy { yearOf(it.visitDate) }
            .entries
            .sortedByDescending { it.key }
    }

    fun loadUriAndProceed(uri: Uri) {
        scope.launch {
            val bmp = withContext(Dispatchers.IO) {
                DocumentScannerEngine.loadNormalizedBitmap(context, uri)
            }
            if (bmp != null) {
                if (isAiAutoCreateMode) {
                    isAiAutoCreateMode = false
                    aiPendingPdfUri = null
                    aiPendingBitmap = bmp
                    onAnalyzeImageWithAi(bmp, member) { parsed ->
                        aiParsedResult = parsed
                    }
                } else {
                    pendingFlatBitmap = bmp
                }
            } else {
                isAiAutoCreateMode = false
                Toast.makeText(context, "读取图片失败", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            loadUriAndProceed(uri)
        }
    }

    fun launchCameraInternal() {
        val cacheDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val photoFile = File(cacheDir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
        pendingCameraUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && (isAiAutoCreateMode || targetVisitForAttach != null)) {
            launchCameraInternal()
        } else {
            Toast.makeText(context, "需要相机权限才能拍照扫描报告", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestCameraAndScan(visit: MedicalVisit) {
        isAiAutoCreateMode = false
        targetVisitForAttach = visit
        val hasPerm = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            launchCameraInternal()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun requestCameraForAiCreate() {
        isAiAutoCreateMode = true
        targetVisitForAttach = null
        val hasPerm = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            launchCameraInternal()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            loadUriAndProceed(uri)
        }
    }

    val pickAiFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            if (PdfOcrHelper.isPdfUri(context, uri)) {
                isAiAutoCreateMode = false
                aiPendingBitmap = null
                aiPendingPdfUri = uri
                onAnalyzePdfWithAi(uri, member) { parsed ->
                    aiParsedResult = parsed
                }
            } else {
                isAiAutoCreateMode = true
                targetVisitForAttach = null
                loadUriAndProceed(uri)
            }
        }
    }

    val pickPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val visit = targetVisitForAttach
        if (uri != null && visit != null) {
            if (PdfOcrHelper.isPdfUri(context, uri)) {
                onSavePdfAttachment(visit.id, visit.memberId, "PDF检查报告", uri)
            } else {
                Toast.makeText(context, "请选择 .pdf 格式的文件", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (isAnalyzingImage) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = c.cardSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("AI 正在智能识别报告...", fontWeight = FontWeight.Bold, color = c.textPrimary) },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(color = c.primary)
                    Text(
                        "正在提取就诊分类、医院、诊断、儿保生长与化验指标，请稍候...",
                        color = c.textSecondary
                    )
                }
            },
            confirmButton = {}
        )
    }

    val parsedRecord = aiParsedResult
    val parsedBmp = aiPendingBitmap
    val parsedPdf = aiPendingPdfUri
    if (parsedRecord != null && (parsedBmp != null || parsedPdf != null)) {
        AiResultConfirmSheet(
            initial = parsedRecord,
            onDismiss = {
                aiParsedResult = null
                aiPendingBitmap = null
                aiPendingPdfUri = null
            },
            onConfirm = { edited, includeGrowth, includeIndicators ->
                if (parsedPdf != null) {
                    onSaveAiParsedPdfBundle(selectedMemberId, parsedPdf, edited, includeGrowth, includeIndicators)
                } else if (parsedBmp != null) {
                    onSaveAiParsedBundle(selectedMemberId, parsedBmp, edited, includeGrowth, includeIndicators)
                }
                aiParsedResult = null
                aiPendingBitmap = null
                aiPendingPdfUri = null
            }
        )
    }

    val readyFlat = pendingFlatBitmap
    val activeVisit = targetVisitForAttach
    if (readyFlat != null && activeVisit != null) {
        val nextPageNum = (attachmentsByVisit[activeVisit.id]?.size ?: 0) + 1
        var reportTitle by remember(readyFlat) {
            mutableStateOf(
                if (activeVisit.category == VisitCategories.INPATIENT) "出院小结-第${nextPageNum}页"
                else "检查报告-第${nextPageNum}页"
            )
        }
        AlertDialog(
            onDismissRequest = { pendingFlatBitmap = null },
            containerColor = c.cardSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("保存报告并离线识别文字", fontWeight = FontWeight.Bold, color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = reportTitle,
                        onValueChange = { reportTitle = it },
                        label = { Text("报告/页码名称") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "保存后将在手机本地自动离线识别中文全文（不联网、不上传），方便日后全文搜索。",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        onSaveScannedReport(activeVisit.id, activeVisit.memberId, reportTitle, readyFlat)
                        pendingFlatBitmap = null
                        requestCameraAndScan(activeVisit)
                    }) { Text("保存并拍下一页", color = c.primary) }
                    TextButton(onClick = {
                        onSaveScannedReport(activeVisit.id, activeVisit.memberId, reportTitle, readyFlat)
                        pendingFlatBitmap = null
                    }) { Text("保存完成", fontWeight = FontWeight.Bold, color = c.primary) }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingFlatBitmap = null }) {
                    Text("取消", color = c.textSecondary)
                }
            }
        )
    }

    fun openExternalPdf(att: ReportAttachment) {
        val file = reportFileProvider(att.fileName)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            Toast.makeText(context, "未找到可打开 PDF 的应用", Toast.LENGTH_SHORT).show()
        }
    }

    fun openAttachmentItem(att: ReportAttachment) {
        viewingAttachmentId = att.id
    }

    if (openedVisit != null) {
        BackHandler { openedVisitId = null }
        VisitDetailView(
            visit = openedVisit,
            member = member,
            attachments = attachmentsByVisit[openedVisit.id].orEmpty(),
            reportFileProvider = reportFileProvider,
            onBack = { openedVisitId = null },
            onEdit = { editingVisit = openedVisit },
            onDelete = { deletingVisit = openedVisit },
            onScanCamera = { requestCameraAndScan(openedVisit) },
            onPickImage = {
                isAiAutoCreateMode = false
                targetVisitForAttach = openedVisit
                pickImageLauncher.launch("image/*")
            },
            onPickPdf = {
                targetVisitForAttach = openedVisit
                pickPdfLauncher.launch(arrayOf("*/*"))
            },
            onMergeOcr = { onMergeOcrToSummary(openedVisit) },
            onOpenAttachment = { openAttachmentItem(it) }
        )
    } else {
    Column(modifier = Modifier.fillMaxSize()) {
        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    tr("搜索医院、诊断、用药或报告全文...", "Search hospital, diagnosis, meds or OCR..."),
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

        // Category Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (listOf("全部") + VisitCategories.ALL).forEach { cat ->
                val selected = selectedCategory == cat
                Surface(
                    onClick = { selectedCategory = cat },
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) c.primarySoft else c.cardSurface,
                    border = BorderStroke(1.dp, if (selected) c.primary else c.cardBorder)
                ) {
                    Text(
                        text = if (cat == "全部") "${displayVisitCategory(cat, isZh)} (${visits.size})" else displayVisitCategory(cat, isZh),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) c.primaryText else c.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Action Bar: AI Camera / AI Gallery / Manual Add
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = { requestCameraForAiCreate() },
                shape = RoundedCornerShape(14.dp),
                color = c.primary,
                modifier = Modifier.weight(1.1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(tr("AI 拍照", "AI Scan"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = c.onPrimary, maxLines = 1, softWrap = false)
                }
            }
            Surface(
                onClick = {
                    pickAiFileLauncher.launch(arrayOf("*/*"))
                },
                shape = RoundedCornerShape(14.dp),
                color = c.cardSurface,
                border = BorderStroke(1.dp, c.cardBorder),
                modifier = Modifier.weight(1.05f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(tr("AI 图/PDF", "AI File"), style = MaterialTheme.typography.labelLarge, color = c.textPrimary, maxLines = 1, softWrap = false)
                }
            }
            Surface(
                onClick = { showAddVisit = true },
                shape = RoundedCornerShape(14.dp),
                color = c.cardSurface,
                border = BorderStroke(1.dp, c.cardBorder),
                modifier = Modifier.weight(0.95f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = c.primary, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("记病历", "Add"), style = MaterialTheme.typography.labelLarge, color = c.textPrimary, maxLines = 1, softWrap = false)
                }
            }
        }

        if (filteredVisits.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                AppleEmptyState(
                    icon = Icons.Rounded.FolderOpen,
                    title = if (searchQuery.isNotBlank() || selectedCategory != "全部") "没有找到匹配的记录" else "还没有病历记录",
                    subtitle = if (searchQuery.isNotBlank() || selectedCategory != "全部")
                        "试试更换关键词或切换全部分类"
                    else
                        "点击上方「AI 拍照」或「记病历」开始归档"
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                groupedByYear.forEach { (year, yearVisits) ->
                    item(key = "year_$year") {
                        Text(
                            text = "${year} 年",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.textSecondary,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp)
                        )
                    }
                    items(yearVisits, key = { it.id }) { visit ->
                        val attachments = attachmentsByVisit[visit.id].orEmpty()
                        VisitOverviewTimelineRow(
                            visit = visit,
                            member = member,
                            attachments = attachments,
                            searchQuery = searchQuery.trim(),
                            onClick = { openedVisitId = visit.id }
                        )
                    }
                }
            }
        }
    }
    }

    if (showAddVisit) {
        VisitEditSheet(
            memberId = selectedMemberId,
            defaultCategory = if (selectedCategory == "全部") VisitCategories.OUTPATIENT else selectedCategory,
            initial = null,
            onDismiss = { showAddVisit = false },
            onConfirm = {
                onSaveVisit(it)
                showAddVisit = false
            }
        )
    }

    editingVisit?.let { visit ->
        VisitEditSheet(
            memberId = visit.memberId,
            defaultCategory = visit.category,
            initial = visit,
            onDismiss = { editingVisit = null },
            onConfirm = {
                onSaveVisit(it)
                editingVisit = null
            }
        )
    }

    deletingVisit?.let { visit ->
        AlertDialog(
            onDismissRequest = { deletingVisit = null },
            containerColor = c.cardSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("确认删除病历记录", fontWeight = FontWeight.Bold, color = c.textPrimary) },
            text = {
                Text(
                    "将删除「${visit.hospital}」的这条${visit.category}记录及全部报告附件，确定吗？",
                    color = c.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteVisit(visit)
                    deletingVisit = null
                }) { Text("删除", color = c.danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deletingVisit = null }) {
                    Text("取消", color = c.textSecondary)
                }
            }
        )
    }

    viewingAttachment?.let { att ->
        if (att.mimeType == "application/pdf") {
            InAppPdfViewerDialog(
                attachment = att,
                file = reportFileProvider(att.fileName),
                onDismiss = { viewingAttachmentId = null },
                onOpenExternal = { openExternalPdf(att) },
                onSaveOcrText = { newText -> onUpdateAttachmentOcr(att, newText) },
                onDelete = {
                    onDeleteAttachment(att)
                    viewingAttachmentId = null
                }
            )
        } else {
            AttachmentViewerDialog(
                attachment = att,
                file = reportFileProvider(att.fileName),
                onDismiss = { viewingAttachmentId = null },
                onSaveOcrText = { newText -> onUpdateAttachmentOcr(att, newText) },
                onReRunOcr = { onReRunOcr(att) },
                onDelete = {
                    onDeleteAttachment(att)
                    viewingAttachmentId = null
                }
            )
        }
    }
}

@Composable
private fun AttachmentViewerDialog(
    attachment: ReportAttachment,
    file: File,
    onDismiss: () -> Unit,
    onSaveOcrText: (String) -> Unit,
    onReRunOcr: () -> Unit,
    onDelete: () -> Unit
) {
    val c = LocalStyleBColors.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var editableOcr by remember(attachment.id, attachment.ocrText) {
        mutableStateOf(attachment.ocrText)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            color = c.canvas
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.cardSurface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = attachment.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onReRunOcr) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "重新识别OCR", tint = c.textSecondary)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = c.danger)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = c.textPrimary)
                    }
                }

                TabRow(
                    selectedTabIndex = tabIndex,
                    containerColor = c.cardSurface,
                    contentColor = c.primary,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[tabIndex]),
                            color = c.primary
                        )
                    }
                ) {
                    Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("扫描原图") })
                    Tab(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        text = { Text("识别全文 (${editableOcr.length}字)") }
                    )
                }

                if (tabIndex == 0) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color(0xFF0A0E12)),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = file,
                            contentDescription = attachment.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        OutlinedTextField(
                            value = editableOcr,
                            onValueChange = { editableOcr = it },
                            label = { Text("离线 OCR 识别结果（可手动微调校对）") },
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
                                .weight(1f)
                                .fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { onSaveOcrText(editableOcr) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.primary,
                                contentColor = c.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("保存校对后的文字", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisitOverviewTimelineRow(
    visit: MedicalVisit,
    member: FamilyMember?,
    attachments: List<ReportAttachment>,
    searchQuery: String,
    onClick: () -> Unit
) {
    val c = LocalStyleBColors.current
    val (badgeBg, badgeFg, dotColor) = categoryBadgeColors(visit.category, c)
    val ageAtVisit = formatAgeLabel(member?.birthDate, member?.birthYear, visit.visitDate)

    val ocrHitSnippet = remember(searchQuery, attachments) {
        if (searchQuery.isBlank()) null
        else {
            val q = searchQuery.lowercase()
            attachments.firstOrNull { it.ocrText.lowercase().contains(q) }?.let { att ->
                val idx = att.ocrText.lowercase().indexOf(q)
                val start = (idx - 14).coerceAtLeast(0)
                val end = (idx + searchQuery.length + 28).coerceAtMost(att.ocrText.length)
                "命中「${att.title}」：…${att.ocrText.substring(start, end).replace('\n', ' ')}…"
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier
                .width(18.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(2.dp, c.canvas, CircleShape)
            )
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .padding(top = 4.dp)
                    .background(c.cardBorder)
            )
        }

        Spacer(Modifier.width(6.dp))

        AppleCard(
            onClick = onClick,
            modifier = Modifier.weight(1f),
            cornerRadius = 20.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ApplePillBadge(
                        text = displayVisitCategory(visit.category, LocalIsChinese.current),
                        backgroundColor = badgeBg,
                        contentColor = badgeFg
                    )
                    Spacer(Modifier.width(8.dp))
                    val dateLabel = if (visit.category == VisitCategories.INPATIENT && visit.dischargeDate != null) {
                        "${formatDate(visit.visitDate)} ~ ${formatDate(visit.dischargeDate)}"
                    } else {
                        formatDate(visit.visitDate)
                    }
                    Text(
                        text = dateLabel + (ageAtVisit?.let { " · $it" } ?: ""),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textSecondary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (attachments.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AttachFile,
                                contentDescription = null,
                                tint = c.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${attachments.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = c.primary
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "查看详情",
                        tint = c.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = visit.hospital,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val subMeta = buildList {
                    if (visit.department.isNotBlank()) add(visit.department)
                    if (visit.doctorName.isNotBlank()) add(visit.doctorName)
                    if (visit.cost > 0.0) add("¥${String.format(Locale.CHINA, "%.0f", visit.cost)}")
                }.joinToString(" · ")
                if (subMeta.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subMeta,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val summaryPreview = visit.diagnosis.ifBlank { visit.summaryText }
                if (summaryPreview.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = summaryPreview.replace('\n', ' '),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (ocrHitSnippet != null) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = c.warningSoft,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ocrHitSnippet,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.warningText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VisitDetailView(
    visit: MedicalVisit,
    member: FamilyMember?,
    attachments: List<ReportAttachment>,
    reportFileProvider: (String) -> File,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onScanCamera: () -> Unit,
    onPickImage: () -> Unit,
    onPickPdf: () -> Unit,
    onMergeOcr: () -> Unit,
    onOpenAttachment: (ReportAttachment) -> Unit
) {
    val c = LocalStyleBColors.current
    val (badgeBg, badgeFg, _) = categoryBadgeColors(visit.category, c)
    val ageAtVisit = formatAgeLabel(member?.birthDate, member?.birthYear, visit.visitDate)
    val ocrAttachmentCount = attachments.count { it.ocrText.isNotBlank() }
    val dateLabel = if (visit.category == VisitCategories.INPATIENT && visit.dischargeDate != null) {
        "${formatDate(visit.visitDate)} ~ ${formatDate(visit.dischargeDate)}"
    } else {
        formatDate(visit.visitDate)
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
                        contentDescription = "返回病历列表",
                        tint = c.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ApplePillBadge(text = visit.category, backgroundColor = badgeBg, contentColor = badgeFg)
                    Text(
                        text = dateLabel + (ageAtVisit?.let { " · $it" } ?: ""),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = "编辑", tint = c.textSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = c.danger, modifier = Modifier.size(18.dp))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card 1: Full Clinical Info
            AppleCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = visit.hospital,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = c.textPrimary
                    )
                    val subInfo = buildList {
                        if (visit.department.isNotBlank()) add(visit.department)
                        if (visit.doctorName.isNotBlank()) add("医生：${visit.doctorName}")
                        if (visit.cost > 0.0) add("费用 ¥${String.format(Locale.CHINA, "%.2f", visit.cost)}")
                    }.joinToString(" · ")
                    if (subInfo.isNotEmpty()) {
                        Text(text = subInfo, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }

                    if (visit.diagnosis.isNotBlank()) {
                        HorizontalDivider(thickness = 1.dp, color = c.cardBorder)
                        val label = when (visit.category) {
                            VisitCategories.VACCINATION -> "疫苗与剂次"
                            VisitCategories.CHILD_HEALTH -> "儿保结论"
                            VisitCategories.ANNUAL_CHECKUP -> "体检结论"
                            else -> "诊断结论"
                        }
                        Text(text = label, style = MaterialTheme.typography.labelMedium, color = c.textTertiary)
                        Text(
                            text = visit.diagnosis,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                    }

                    if (visit.medications.isNotBlank()) {
                        HorizontalDivider(thickness = 1.dp, color = c.cardBorder)
                        val label = when (visit.category) {
                            VisitCategories.VACCINATION -> "批号 / 部位"
                            VisitCategories.CHILD_HEALTH -> "喂养 / 补剂"
                            else -> "用药方案"
                        }
                        Text(text = label, style = MaterialTheme.typography.labelMedium, color = c.textTertiary)
                        Text(text = visit.medications, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                    }

                    if (visit.summaryText.isNotBlank()) {
                        HorizontalDivider(thickness = 1.dp, color = c.cardBorder)
                        Text(text = "详细正文与摘要", style = MaterialTheme.typography.labelMedium, color = c.textTertiary)
                        Surface(
                            color = c.subtleSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = visit.summaryText,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textPrimary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (visit.notes.isNotBlank()) {
                        HorizontalDivider(thickness = 1.dp, color = c.cardBorder)
                        Text(text = "备注 / 医嘱", style = MaterialTheme.typography.labelMedium, color = c.textTertiary)
                        Text(text = visit.notes, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                }
            }

            // Card 2: Reports & Attachments
            AppleCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "报告与附件 (${attachments.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = c.textPrimary
                        )
                        if (ocrAttachmentCount > 0) {
                            TextButton(
                                onClick = onMergeOcr,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Rounded.DocumentScanner, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("合并 OCR 到正文", style = MaterialTheme.typography.labelMedium, color = c.primary)
                            }
                        }
                    }

                    if (attachments.isEmpty()) {
                        Text(
                            text = "暂无报告附件，点击下方按钮追加拍照、图片或 PDF",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textTertiary
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            attachments.forEach { att ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(86.dp)
                                        .clickable { onOpenAttachment(att) }
                                ) {
                                    Box {
                                        if (att.mimeType == "application/pdf") {
                                            Box(
                                                modifier = Modifier
                                                    .size(82.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(c.subtleSurface)
                                                    .border(1.dp, c.cardBorder, RoundedCornerShape(14.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Rounded.PictureAsPdf,
                                                    contentDescription = "PDF",
                                                    tint = c.danger,
                                                    modifier = Modifier.size(34.dp)
                                                )
                                            }
                                        } else {
                                            AsyncImage(
                                                model = reportFileProvider(att.fileName),
                                                contentDescription = att.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(82.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .border(1.dp, c.cardBorder, RoundedCornerShape(14.dp))
                                            )
                                        }
                                        if (att.ocrText.isNotBlank()) {
                                            Surface(
                                                color = c.primary.copy(alpha = 0.9f),
                                                shape = RoundedCornerShape(5.dp),
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(4.dp)
                                            ) {
                                                Text(
                                                    text = "OCR",
                                                    color = c.onPrimary,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = att.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactActionChip(Icons.Rounded.CameraAlt, "拍报告", onScanCamera, Modifier.weight(1f))
                        CompactActionChip(Icons.Rounded.PhotoLibrary, "选图", onPickImage, Modifier.weight(1f))
                        CompactActionChip(Icons.Rounded.Description, "PDF", onPickPdf, Modifier.weight(0.9f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalStyleBColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = c.subtleSurface,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = c.textPrimary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisitEditSheet(
    memberId: Long,
    defaultCategory: String,
    initial: MedicalVisit?,
    onDismiss: () -> Unit,
    onConfirm: (MedicalVisit) -> Unit
) {
    val c = LocalStyleBColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember { mutableStateOf(initial?.category ?: defaultCategory) }
    var dateText by remember { mutableStateOf(formatDate(initial?.visitDate ?: System.currentTimeMillis())) }
    var dischargeText by remember { mutableStateOf(initial?.dischargeDate?.let { formatDate(it) } ?: "") }
    var hospital by remember { mutableStateOf(initial?.hospital ?: "") }
    var department by remember { mutableStateOf(initial?.department ?: "") }
    var doctor by remember { mutableStateOf(initial?.doctorName ?: "") }
    var diagnosis by remember { mutableStateOf(initial?.diagnosis ?: "") }
    var medications by remember { mutableStateOf(initial?.medications ?: "") }
    var summaryText by remember { mutableStateOf(initial?.summaryText ?: "") }
    var costText by remember {
        mutableStateOf(if (initial != null && initial.cost > 0) initial.cost.toString() else "")
    }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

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
                text = if (initial == null) "新增医疗记录" else "编辑医疗记录",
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
                VisitCategories.ALL.forEach { cat ->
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
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text(if (category == VisitCategories.INPATIENT) "入院日期 (YYYY-MM-DD)" else "日期 (YYYY-MM-DD)") },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            if (category == VisitCategories.INPATIENT) {
                OutlinedTextField(
                    value = dischargeText,
                    onValueChange = { dischargeText = it },
                    label = { Text("出院日期 (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = hospital,
                onValueChange = { hospital = it },
                label = {
                    Text(
                        when (category) {
                            VisitCategories.VACCINATION -> "接种机构/社区医院 *"
                            VisitCategories.CHILD_HEALTH -> "儿保医院/妇幼保健院 *"
                            else -> "医院名称 *"
                        }
                    )
                },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("科室") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = doctor,
                    onValueChange = { doctor = it },
                    label = { Text("医生") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = diagnosis,
                onValueChange = { diagnosis = it },
                label = {
                    Text(
                        when (category) {
                            VisitCategories.VACCINATION -> "疫苗名称与剂次（如 13价肺炎第3剂）"
                            VisitCategories.CHILD_HEALTH -> "儿保评估结论"
                            VisitCategories.ANNUAL_CHECKUP -> "体检总结与异常项"
                            else -> "诊断结论"
                        }
                    )
                },
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = medications,
                onValueChange = { medications = it },
                label = {
                    Text(
                        when (category) {
                            VisitCategories.VACCINATION -> "批号/厂家/接种部位与反应"
                            VisitCategories.CHILD_HEALTH -> "喂养指导/补剂（维D、铁等）"
                            else -> "用药方案"
                        }
                    )
                },
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = summaryText,
                onValueChange = { summaryText = it },
                label = {
                    Text(
                        if (category == VisitCategories.INPATIENT)
                            "出院小结/住院正文（可先保存后拍照OCR自动合并）"
                        else
                            "详细正文（支持多页扫描OCR自动合并）"
                    )
                },
                minLines = 2,
                maxLines = 5,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = { Text("费用（元）") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("备注 / 医嘱") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1.2f)
                )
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
                ) { Text("取消", color = c.textSecondary) }
                Button(
                    enabled = hospital.isNotBlank(),
                    onClick = {
                        onConfirm(
                            (initial ?: MedicalVisit(memberId = memberId, hospital = hospital.trim())).copy(
                                category = category,
                                visitDate = parseDateOrNow(dateText),
                                dischargeDate = if (category == VisitCategories.INPATIENT) parseDateOrNull(dischargeText) else null,
                                hospital = hospital.trim(),
                                department = department.trim(),
                                doctorName = doctor.trim(),
                                diagnosis = diagnosis.trim(),
                                medications = medications.trim(),
                                summaryText = summaryText.trim(),
                                cost = costText.toDoubleOrNull() ?: 0.0,
                                notes = notes.trim()
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                ) { Text("保存记录", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiResultConfirmSheet(
    initial: AiParsedRecord,
    onDismiss: () -> Unit,
    onConfirm: (edited: AiParsedRecord, includeGrowth: Boolean, includeIndicators: Boolean) -> Unit
) {
    val c = LocalStyleBColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember { mutableStateOf(initial.category) }
    var visitDate by remember { mutableStateOf(initial.visitDate.ifBlank { formatDate(System.currentTimeMillis()) }) }
    var hospital by remember { mutableStateOf(initial.hospital) }
    var department by remember { mutableStateOf(initial.department) }
    var doctor by remember { mutableStateOf(initial.doctorName) }
    var diagnosis by remember { mutableStateOf(initial.diagnosis) }
    var medications by remember { mutableStateOf(initial.medications) }
    var summaryText by remember { mutableStateOf(initial.summaryText) }
    var attachmentTitle by remember { mutableStateOf(initial.attachmentTitle.ifBlank { "AI识别报告" }) }
    var includeGrowth by remember { mutableStateOf(initial.childGrowth != null) }
    val standardIndicators = remember(initial.indicators) { initial.indicators.filter { it.isStandard } }
    val customIndicators = remember(initial.indicators) { initial.indicators.filter { !it.isStandard } }
    var includeStandardIndicators by remember { mutableStateOf(standardIndicators.isNotEmpty()) }
    var approvedCustomNames by remember(initial.indicators) { mutableStateOf(setOf<String>()) }
    var splitMultiVisits by remember(initial.multiVisits) { mutableStateOf(initial.multiVisits.size >= 2) }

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
                text = "AI 识别结果确认",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = c.textPrimary
            )
            Text(
                text = "核对并微调后即可一键写入病历、儿保曲线与检验指标",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VisitCategories.ALL.forEach { cat ->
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
                value = visitDate,
                onValueChange = { visitDate = it },
                label = { Text("日期 (YYYY-MM-DD)") },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = hospital,
                onValueChange = { hospital = it },
                label = { Text("医院 / 机构") },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("科室") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = doctor,
                    onValueChange = { doctor = it },
                    label = { Text("医生") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = diagnosis,
                onValueChange = { diagnosis = it },
                label = { Text("诊断 / 结论") },
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = medications,
                onValueChange = { medications = it },
                label = { Text("用药 / 喂养指导") },
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = summaryText,
                onValueChange = { summaryText = it },
                label = { Text("详细正文摘要") },
                minLines = 3,
                maxLines = 6,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = attachmentTitle,
                onValueChange = { attachmentTitle = it },
                label = { Text("报告附件名称") },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            if (initial.multiVisits.size >= 2) {
                Surface(
                    color = c.primarySoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = splitMultiVisits, onCheckedChange = { splitMultiVisits = it })
                            Text(
                                text = "检测到 ${initial.multiVisits.size} 条独立记录，按各自日期拆分入库",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = c.primaryText
                            )
                        }
                        if (splitMultiVisits) {
                            initial.multiVisits.forEach { sub ->
                                val line = buildList {
                                    if (sub.visitDate.isNotBlank()) add(sub.visitDate)
                                    if (sub.diagnosis.isNotBlank()) add(sub.diagnosis)
                                    if (sub.medications.isNotBlank()) add(sub.medications)
                                }.joinToString(" · ")
                                Text(
                                    text = "• $line",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            val g = initial.childGrowth
            if (g != null && (g.heightCm != null || g.weightKg != null || g.headCircCm != null)) {
                Surface(
                    color = c.subtleSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Checkbox(checked = includeGrowth, onCheckedChange = { includeGrowth = it })
                        val gSummary = buildList {
                            g.heightCm?.let { add("身长${it}cm") }
                            g.weightKg?.let { add("体重${it}kg") }
                            g.headCircCm?.let { add("头围${it}cm") }
                        }.joinToString(" / ")
                        Text(
                            text = "同时写入儿保生长曲线（$gSummary）",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textPrimary
                        )
                    }
                }
            }

            if (standardIndicators.isNotEmpty()) {
                Surface(
                    color = c.subtleSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Checkbox(checked = includeStandardIndicators, onCheckedChange = { includeStandardIndicators = it })
                        val preview = standardIndicators.take(3).joinToString("、") { "${it.indicatorName}:${it.value}" }
                        Text(
                            text = "写入 ${standardIndicators.size} 项标准库指标（$preview…）",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textPrimary
                        )
                    }
                }
            }

            if (customIndicators.isNotEmpty()) {
                Surface(
                    color = c.warningSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "以下 ${customIndicators.size} 项不在固定标准指标库中（默认不入库，勾选才新增）：",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = c.warningText
                        )
                        customIndicators.forEach { ind ->
                            val checked = ind.indicatorName in approvedCustomNames
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        approvedCustomNames = if (checked) {
                                            approvedCustomNames - ind.indicatorName
                                        } else {
                                            approvedCustomNames + ind.indicatorName
                                        }
                                    }
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        approvedCustomNames = if (isChecked) {
                                            approvedCustomNames + ind.indicatorName
                                        } else {
                                            approvedCustomNames - ind.indicatorName
                                        }
                                    }
                                )
                                Text(
                                    text = "${ind.indicatorName}：${ind.value} ${ind.unit}".trim(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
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
                ) { Text("取消", color = c.textSecondary) }
                Button(
                    onClick = {
                        val finalIndicators = buildList {
                            if (includeStandardIndicators) addAll(standardIndicators)
                            addAll(customIndicators.filter { it.indicatorName in approvedCustomNames })
                        }
                        onConfirm(
                            initial.copy(
                                category = category,
                                visitDate = visitDate.trim(),
                                hospital = hospital.trim(),
                                department = department.trim(),
                                doctorName = doctor.trim(),
                                diagnosis = diagnosis.trim(),
                                medications = medications.trim(),
                                summaryText = summaryText.trim(),
                                attachmentTitle = attachmentTitle.trim(),
                                indicators = finalIndicators,
                                multiVisits = if (splitMultiVisits) initial.multiVisits else emptyList()
                            ),
                            includeGrowth,
                            finalIndicators.isNotEmpty()
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                ) { Text("一键全部入库", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
