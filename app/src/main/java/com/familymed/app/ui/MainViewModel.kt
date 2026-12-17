package com.familymed.app.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.familymed.app.FamilyMedApp
import com.familymed.app.ai.AiApiConfig
import com.familymed.app.ai.AiConfigStore
import com.familymed.app.ai.AiParsedRecord
import com.familymed.app.ai.AiVisionService
import com.familymed.app.data.ChildGrowthRecord
import com.familymed.app.data.DentalRecord
import com.familymed.app.data.FamilyMember
import com.familymed.app.data.HealthReminder
import com.familymed.app.data.LabIndicator
import com.familymed.app.data.MedicalVisit
import com.familymed.app.data.ReportAttachment
import com.familymed.app.data.StandardIndicators
import com.familymed.app.data.VisionRecord
import com.familymed.app.data.VisitCategories
import com.familymed.app.export.PdfExportMode
import com.familymed.app.export.PdfReportExporter
import com.familymed.app.ocr.OfflineOcrEngine
import com.familymed.app.ocr.PdfOcrHelper
import com.familymed.app.reminder.ReminderScheduler
import com.familymed.app.scanner.DocumentScannerEngine
import com.familymed.app.security.BackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class MemberStats(
    val visitCount: Int = 0,
    val growthCount: Int = 0,
    val indicatorCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FamilyMedApp
    private val repo = app.repository

    val openCvReady: Boolean get() = app.openCvReady

    val members: StateFlow<List<FamilyMember>> = repo.members.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val memberStats: StateFlow<Map<Long, MemberStats>> = combine(
        repo.allVisits,
        repo.allChildGrowth,
        repo.allIndicators
    ) { visits, growth, indicators ->
        val visitMap = visits.groupingBy { it.memberId }.eachCount()
        val growthMap = growth.groupingBy { it.memberId }.eachCount()
        val indMap = indicators.groupingBy { it.memberId }.eachCount()
        val ids = visitMap.keys + growthMap.keys + indMap.keys
        ids.associateWith { id ->
            MemberStats(
                visitCount = visitMap[id] ?: 0,
                growthCount = growthMap[id] ?: 0,
                indicatorCount = indMap[id] ?: 0
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _selectedMemberId = MutableStateFlow<Long?>(null)
    val selectedMemberId: StateFlow<Long?> = combine(members, _selectedMemberId) { list, chosen ->
        when {
            list.isEmpty() -> null
            chosen != null && list.any { it.id == chosen } -> chosen
            else -> list.first().id
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val visitsForSelected: StateFlow<List<MedicalVisit>> = selectedMemberId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.visitsByMember(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val attachmentsByVisit: StateFlow<Map<Long, List<ReportAttachment>>> = repo.allAttachments
        .combine(flowOf(Unit)) { list, _ -> list.groupBy { it.visitId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val indicatorsForSelected: StateFlow<List<LabIndicator>> = selectedMemberId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.indicatorsByMember(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val childGrowthForSelected: StateFlow<List<ChildGrowthRecord>> = selectedMemberId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.childGrowthByMember(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val remindersForSelected: StateFlow<List<HealthReminder>> = selectedMemberId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.remindersByMember(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visionForSelected: StateFlow<List<VisionRecord>> = selectedMemberId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.visionByMember(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dentalForSelected: StateFlow<List<DentalRecord>> = selectedMemberId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.dentalByMember(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _aiConfig = MutableStateFlow(AiConfigStore.load(app))
    val aiConfig: StateFlow<AiApiConfig> = _aiConfig.asStateFlow()

    private val _availableModels = MutableStateFlow<List<String>>(emptyList())
    val availableModels: StateFlow<List<String>> = _availableModels.asStateFlow()

    private val _isFetchingModels = MutableStateFlow(false)
    val isFetchingModels: StateFlow<Boolean> = _isFetchingModels.asStateFlow()

    private val _isAnalyzingImage = MutableStateFlow(false)
    val isAnalyzingImage: StateFlow<Boolean> = _isAnalyzingImage.asStateFlow()

    fun saveAiConfig(config: AiApiConfig) {
        AiConfigStore.save(app, config)
        _aiConfig.value = config
        _statusMessage.value = "AI API 配置已保存到本机"
    }

    fun fetchAiModels(baseUrl: String, apiKey: String) {
        viewModelScope.launch {
            _isFetchingModels.value = true
            val result = AiVisionService.fetchModels(baseUrl, apiKey)
            _isFetchingModels.value = false
            result.fold(
                onSuccess = { models ->
                    _availableModels.value = models
                    val updated = _aiConfig.value.copy(
                        baseUrl = baseUrl.trim(),
                        apiKey = apiKey.trim(),
                        model = _aiConfig.value.model.ifBlank { models.first() }
                    )
                    AiConfigStore.save(app, updated)
                    _aiConfig.value = updated
                    _statusMessage.value = "成功拉取 ${models.size} 个可用模型"
                },
                onFailure = { e ->
                    _statusMessage.value = e.message ?: "拉取模型列表失败"
                }
            )
        }
    }

    fun analyzeImageWithAi(
        bitmap: Bitmap,
        member: FamilyMember,
        onSuccess: (AiParsedRecord) -> Unit
    ) {
        val cfg = _aiConfig.value
        if (cfg.apiKey.isBlank() || cfg.model.isBlank()) {
            _statusMessage.value = "请先在主页「备份与设置」页填写 AI API Key 并选择模型"
            return
        }
        viewModelScope.launch {
            _isAnalyzingImage.value = true
            val hint = "${member.name}（${member.relation}，${member.gender}）"
            val result = AiVisionService.analyzeMedicalImage(cfg, bitmap, hint)
            _isAnalyzingImage.value = false
            result.fold(
                onSuccess = { parsed -> onSuccess(parsed) },
                onFailure = { e -> _statusMessage.value = e.message ?: "AI 识别失败" }
            )
        }
    }

    fun saveAiParsedBundle(
        memberId: Long,
        bitmap: Bitmap,
        parsed: AiParsedRecord,
        includeGrowth: Boolean,
        includeIndicators: Boolean
    ) {
        viewModelScope.launch {
            val visitDateMillis = parseDateOrNow(parsed.visitDate)
            val dischargeMillis = parsed.dischargeDate?.let { parseDateOrNull(it) }

            val primaryVisitId: Long
            val createdVisitCount: Int
            if (parsed.multiVisits.size >= 2) {
                val sortedSubs = parsed.multiVisits.sortedByDescending { parseDateOrNow(it.visitDate) }
                val defaultHospital = parsed.hospital.ifBlank {
                    if (parsed.category == VisitCategories.VACCINATION) "预防接种门诊" else "未注明医院"
                }
                var firstId = 0L
                sortedSubs.forEachIndexed { idx, sub ->
                    val subId = repo.addVisit(
                        MedicalVisit(
                            memberId = memberId,
                            category = sub.category,
                            visitDate = parseDateOrNow(sub.visitDate.ifBlank { parsed.visitDate }),
                            hospital = sub.hospital.ifBlank { defaultHospital },
                            department = parsed.department.trim(),
                            doctorName = parsed.doctorName.trim(),
                            diagnosis = sub.diagnosis.trim(),
                            medications = sub.medications.trim(),
                            summaryText = if (idx == 0) parsed.summaryText.trim() else "",
                            notes = sub.notes.trim()
                        )
                    )
                    if (idx == 0) firstId = subId
                }
                primaryVisitId = firstId
                createdVisitCount = sortedSubs.size
            } else {
                primaryVisitId = repo.addVisit(
                    MedicalVisit(
                        memberId = memberId,
                        category = parsed.category,
                        visitDate = visitDateMillis,
                        dischargeDate = dischargeMillis,
                        hospital = parsed.hospital.ifBlank {
                            if (parsed.category == VisitCategories.VACCINATION) "预防接种门诊" else "未注明医院"
                        },
                        department = parsed.department.trim(),
                        doctorName = parsed.doctorName.trim(),
                        diagnosis = parsed.diagnosis.trim(),
                        medications = parsed.medications.trim(),
                        summaryText = parsed.summaryText.trim(),
                        cost = parsed.cost,
                        notes = parsed.notes.trim()
                    )
                )
                createdVisitCount = 1
            }
            val visitId = primaryVisitId

            val fileName = "ai_scan_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val destFile = File(BackupManager.reportsDir(app), fileName)
            withContext(Dispatchers.IO) {
                DocumentScannerEngine.saveCompressedJpeg(bitmap, destFile, quality = 86)
            }
            repo.addAttachment(
                ReportAttachment(
                    visitId = visitId,
                    memberId = memberId,
                    title = parsed.attachmentTitle.ifBlank { "AI识别报告" },
                    fileName = fileName,
                    mimeType = "image/jpeg",
                    isPerspectiveCorrected = true,
                    ocrText = parsed.ocrText.ifBlank { parsed.summaryText },
                    pageOrder = 1
                )
            )

            var growthAdded = 0
            val g = parsed.childGrowth
            if (includeGrowth && g != null && (g.heightCm != null || g.weightKg != null || g.headCircCm != null || g.milestoneNotes.isNotBlank())) {
                repo.addChildGrowth(
                    ChildGrowthRecord(
                        memberId = memberId,
                        visitId = visitId,
                        recordedDate = if (g.recordedDate.isNotBlank()) parseDateOrNow(g.recordedDate) else visitDateMillis,
                        heightCm = g.heightCm,
                        weightKg = g.weightKg,
                        headCircCm = g.headCircCm,
                        milestoneNotes = g.milestoneNotes.trim(),
                        feedingNotes = g.feedingNotes.trim()
                    )
                )
                growthAdded = 1
            }

            var indCount = 0
            if (includeIndicators) {
                parsed.indicators.filter { it.indicatorName.isNotBlank() }.forEach { ind ->
                    repo.addIndicator(
                        LabIndicator(
                            memberId = memberId,
                            visitId = visitId,
                            indicatorName = ind.indicatorName.trim(),
                            value = ind.value,
                            unit = ind.unit.trim(),
                            refLow = ind.refLow,
                            refHigh = ind.refHigh,
                            recordedDate = if (ind.recordedDate.isNotBlank()) parseDateOrNow(ind.recordedDate) else visitDateMillis,
                            notes = ind.notes.trim()
                        )
                    )
                    indCount++
                }
            }

            val extra = buildList {
                if (growthAdded > 0) add("1条儿保生长")
                if (indCount > 0) add("${indCount}项检验指标")
            }.joinToString("、")
            val visitLabel = if (createdVisitCount > 1) "${createdVisitCount}条独立记录" else "病历"
            _statusMessage.value = if (extra.isNotEmpty()) {
                "AI 建档成功：已保存$visitLabel、原图及 $extra"
            } else {
                "AI 建档成功：已保存$visitLabel 及原图"
            }
        }
    }

    fun analyzePdfWithAi(
        pdfUri: Uri,
        member: FamilyMember,
        onSuccess: (AiParsedRecord) -> Unit
    ) {
        val cfg = _aiConfig.value
        if (cfg.apiKey.isBlank() || cfg.model.isBlank()) {
            _statusMessage.value = "请先在主页「备份与设置」页填写 AI API Key 并选择模型"
            return
        }
        viewModelScope.launch {
            _isAnalyzingImage.value = true
            _statusMessage.value = "正在本地逐页识别 PDF 报告文字..."
            val extractedRes = PdfOcrHelper.extractTextFromPdfUri(
                context = app,
                uri = pdfUri,
                keepFirstPageBitmap = true
            )
            val extracted = extractedRes.getOrElse { e ->
                _isAnalyzingImage.value = false
                _statusMessage.value = "PDF 读取失败：${e.message}"
                return@launch
            }

            val hint = "${member.name}（${member.relation}，${member.gender}）"
            val aiResult = if (extracted.fullText.length >= 30) {
                extracted.firstPageBitmap?.recycle()
                _statusMessage.value = "已提取 ${extracted.pageCount} 页文字，正在由 AI 整理病历与指标..."
                AiVisionService.analyzeMedicalText(
                    config = cfg,
                    extractedText = extracted.fullText,
                    fileNameHint = extracted.fileName,
                    memberHint = hint
                )
            } else if (extracted.firstPageBitmap != null) {
                val bmp = extracted.firstPageBitmap
                _statusMessage.value = "PDF 文本较少，正在用 AI 视觉模型识别首页..."
                try {
                    AiVisionService.analyzeMedicalImage(cfg, bmp, hint)
                } finally {
                    bmp.recycle()
                }
            } else {
                Result.failure(IllegalStateException("PDF 中未能提取到有效内容"))
            }

            _isAnalyzingImage.value = false
            aiResult.fold(
                onSuccess = { parsed -> onSuccess(parsed) },
                onFailure = { e -> _statusMessage.value = e.message ?: "PDF AI 识别失败" }
            )
        }
    }

    fun saveAiParsedPdfBundle(
        memberId: Long,
        pdfUri: Uri,
        parsed: AiParsedRecord,
        includeGrowth: Boolean,
        includeIndicators: Boolean
    ) {
        viewModelScope.launch {
            val visitDateMillis = parseDateOrNow(parsed.visitDate)
            val dischargeMillis = parsed.dischargeDate?.let { parseDateOrNull(it) }

            val primaryVisitId: Long
            val createdVisitCount: Int
            if (parsed.multiVisits.size >= 2) {
                val sortedSubs = parsed.multiVisits.sortedByDescending { parseDateOrNow(it.visitDate) }
                val defaultHospital = parsed.hospital.ifBlank {
                    if (parsed.category == VisitCategories.VACCINATION) "预防接种门诊" else "未注明医院"
                }
                var firstId = 0L
                sortedSubs.forEachIndexed { idx, sub ->
                    val subId = repo.addVisit(
                        MedicalVisit(
                            memberId = memberId,
                            category = sub.category,
                            visitDate = parseDateOrNow(sub.visitDate.ifBlank { parsed.visitDate }),
                            hospital = sub.hospital.ifBlank { defaultHospital },
                            department = parsed.department.trim(),
                            doctorName = parsed.doctorName.trim(),
                            diagnosis = sub.diagnosis.trim(),
                            medications = sub.medications.trim(),
                            summaryText = if (idx == 0) parsed.summaryText.trim() else "",
                            notes = sub.notes.trim()
                        )
                    )
                    if (idx == 0) firstId = subId
                }
                primaryVisitId = firstId
                createdVisitCount = sortedSubs.size
            } else {
                primaryVisitId = repo.addVisit(
                    MedicalVisit(
                        memberId = memberId,
                        category = parsed.category,
                        visitDate = visitDateMillis,
                        dischargeDate = dischargeMillis,
                        hospital = parsed.hospital.ifBlank {
                            if (parsed.category == VisitCategories.VACCINATION) "预防接种门诊" else "未注明医院"
                        },
                        department = parsed.department.trim(),
                        doctorName = parsed.doctorName.trim(),
                        diagnosis = parsed.diagnosis.trim(),
                        medications = parsed.medications.trim(),
                        summaryText = parsed.summaryText.trim(),
                        cost = parsed.cost,
                        notes = parsed.notes.trim()
                    )
                )
                createdVisitCount = 1
            }
            val visitId = primaryVisitId

            val fileName = "ai_pdf_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.pdf"
            val destFile = File(BackupManager.reportsDir(app), fileName)
            val copied = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openInputStream(pdfUri)?.use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                    } ?: error("无法读取 PDF")
                }.isSuccess
            }
            if (copied) {
                repo.addAttachment(
                    ReportAttachment(
                        visitId = visitId,
                        memberId = memberId,
                        title = parsed.attachmentTitle.ifBlank { PdfOcrHelper.resolveDisplayName(app, pdfUri).removeSuffix(".pdf") },
                        fileName = fileName,
                        mimeType = "application/pdf",
                        isPerspectiveCorrected = false,
                        ocrText = parsed.ocrText.ifBlank { parsed.summaryText },
                        pageOrder = 1
                    )
                )
            }

            var growthAdded = 0
            val g = parsed.childGrowth
            if (includeGrowth && g != null && (g.heightCm != null || g.weightKg != null || g.headCircCm != null || g.milestoneNotes.isNotBlank())) {
                repo.addChildGrowth(
                    ChildGrowthRecord(
                        memberId = memberId,
                        visitId = visitId,
                        recordedDate = if (g.recordedDate.isNotBlank()) parseDateOrNow(g.recordedDate) else visitDateMillis,
                        heightCm = g.heightCm,
                        weightKg = g.weightKg,
                        headCircCm = g.headCircCm,
                        milestoneNotes = g.milestoneNotes.trim(),
                        feedingNotes = g.feedingNotes.trim()
                    )
                )
                growthAdded = 1
            }

            var indCount = 0
            if (includeIndicators) {
                parsed.indicators.filter { it.indicatorName.isNotBlank() }.forEach { ind ->
                    repo.addIndicator(
                        LabIndicator(
                            memberId = memberId,
                            visitId = visitId,
                            indicatorName = ind.indicatorName.trim(),
                            value = ind.value,
                            unit = ind.unit.trim(),
                            refLow = ind.refLow,
                            refHigh = ind.refHigh,
                            recordedDate = if (ind.recordedDate.isNotBlank()) parseDateOrNow(ind.recordedDate) else visitDateMillis,
                            notes = ind.notes.trim()
                        )
                    )
                    indCount++
                }
            }

            val extra = buildList {
                if (growthAdded > 0) add("1条儿保生长")
                if (indCount > 0) add("${indCount}项检验指标")
            }.joinToString("、")
            val visitLabel = if (createdVisitCount > 1) "${createdVisitCount}条独立记录" else "病历"
            _statusMessage.value = if (extra.isNotEmpty()) {
                "PDF AI 建档成功：已保存原版 PDF、$visitLabel 及 $extra"
            } else {
                "PDF AI 建档成功：已保存原版 PDF 与 $visitLabel"
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun selectMember(memberId: Long) {
        _selectedMemberId.value = memberId
    }

    fun saveMember(member: FamilyMember) {
        viewModelScope.launch {
            if (member.id == 0L) {
                val newId = repo.addMember(member)
                _selectedMemberId.value = newId
                _statusMessage.value = "已添加成员：${member.name}"
            } else {
                repo.updateMember(member)
                _statusMessage.value = "已更新成员：${member.name}"
            }
        }
    }

    fun deleteMember(member: FamilyMember) {
        viewModelScope.launch {
            repo.deleteMember(member)
            _statusMessage.value = "已删除成员：${member.name}"
        }
    }

    fun saveVisit(visit: MedicalVisit) {
        viewModelScope.launch {
            if (visit.id == 0L) {
                repo.addVisit(visit)
                _statusMessage.value = "已记录：${visit.category} · ${visit.hospital}"
            } else {
                repo.updateVisit(visit)
                _statusMessage.value = "已更新病历记录"
            }
        }
    }

    fun deleteVisit(visit: MedicalVisit) {
        viewModelScope.launch {
            val attached = attachmentsByVisit.value[visit.id].orEmpty()
            val dir = BackupManager.reportsDir(app)
            withContext(Dispatchers.IO) {
                attached.forEach { File(dir, it.fileName).delete() }
            }
            repo.deleteVisit(visit)
            _statusMessage.value = "已删除病历记录"
        }
    }

    fun saveScannedReport(
        visitId: Long,
        memberId: Long,
        title: String,
        flatBitmap: Bitmap
    ) {
        viewModelScope.launch {
            val existingCount = attachmentsByVisit.value[visitId]?.size ?: 0
            val nextPage = existingCount + 1
            val fileName = "scan_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val destFile = File(BackupManager.reportsDir(app), fileName)

            withContext(Dispatchers.IO) {
                DocumentScannerEngine.saveCompressedJpeg(flatBitmap, destFile, quality = 86)
            }

            _statusMessage.value = "报告已保存，正在本地离线识别文字..."
            val ocrText = withContext(Dispatchers.Default) {
                OfflineOcrEngine.recognizeBitmap(flatBitmap).getOrDefault("")
            }

            repo.addAttachment(
                ReportAttachment(
                    visitId = visitId,
                    memberId = memberId,
                    title = title.ifBlank { "第${nextPage}页报告" },
                    fileName = fileName,
                    mimeType = "image/jpeg",
                    isPerspectiveCorrected = true,
                    ocrText = ocrText,
                    pageOrder = nextPage
                )
            )
            _statusMessage.value = if (ocrText.isNotBlank()) {
                "已保存并识别 ${ocrText.length} 字（支持全文搜索）"
            } else {
                "已保存正投影报告（未检测到印刷文字）"
            }
        }
    }

    fun updateAttachmentOcrText(attachment: ReportAttachment, newText: String) {
        viewModelScope.launch {
            repo.updateAttachment(attachment.copy(ocrText = newText.trim()))
            _statusMessage.value = "已更新识别文字"
        }
    }

    fun reRunOcrForAttachment(attachment: ReportAttachment) {
        viewModelScope.launch {
            if (attachment.mimeType != "image/jpeg") return@launch
            _statusMessage.value = "正在重新离线识别文字..."
            val text = withContext(Dispatchers.IO) {
                val file = reportFile(attachment.fileName)
                val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@withContext ""
                try {
                    OfflineOcrEngine.recognizeBitmap(bmp).getOrDefault("")
                } finally {
                    bmp.recycle()
                }
            }
            repo.updateAttachment(attachment.copy(ocrText = text))
            _statusMessage.value = if (text.isNotBlank()) {
                "重新识别完成（共 ${text.length} 字）"
            } else {
                "未识别到文字"
            }
        }
    }

    fun mergeAllOcrToVisitSummary(visit: MedicalVisit) {
        viewModelScope.launch {
            val list = attachmentsByVisit.value[visit.id]
                .orEmpty()
                .filter { it.ocrText.isNotBlank() }
                .sortedBy { it.pageOrder }

            if (list.isEmpty()) {
                _statusMessage.value = "当前记录下没有可合并的 OCR 识别文字"
                return@launch
            }

            val merged = list.mapIndexed { idx, att ->
                "【第${idx + 1}页 · ${att.title}】\n${att.ocrText}"
            }.joinToString("\n\n")

            repo.updateVisit(visit.copy(summaryText = merged))
            _statusMessage.value = "已将 ${list.size} 页识别文字合并到病历正文"
        }
    }

    fun savePdfAttachment(visitId: Long, memberId: Long, title: String, sourceUri: Uri) {
        viewModelScope.launch {
            val existingCount = attachmentsByVisit.value[visitId]?.size ?: 0
            val fileName = "pdf_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.pdf"
            val destFile = File(BackupManager.reportsDir(app), fileName)
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openInputStream(sourceUri)?.use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                    } ?: error("无法读取PDF")
                }.isSuccess
            }
            if (ok) {
                val resolvedTitle = PdfOcrHelper.resolveDisplayName(app, sourceUri).removeSuffix(".pdf").ifBlank {
                    title.ifBlank { "PDF检查报告" }
                }
                _statusMessage.value = "PDF 已保存，正在后台离线提取文字..."
                val ocrText = runCatching {
                    PdfOcrHelper.extractTextFromPdfFile(destFile, resolvedTitle, keepFirstPageBitmap = false).fullText
                }.getOrDefault("")
                repo.addAttachment(
                    ReportAttachment(
                        visitId = visitId,
                        memberId = memberId,
                        title = resolvedTitle,
                        fileName = fileName,
                        mimeType = "application/pdf",
                        isPerspectiveCorrected = false,
                        ocrText = ocrText,
                        pageOrder = existingCount + 1
                    )
                )
                _statusMessage.value = if (ocrText.isNotBlank()) {
                    "已添加 PDF 报告并识别 ${ocrText.length} 字（支持全文搜索）"
                } else {
                    "已添加 PDF 报告"
                }
            } else {
                _statusMessage.value = "PDF 导入失败"
            }
        }
    }

    fun deleteAttachment(attachment: ReportAttachment) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                File(BackupManager.reportsDir(app), attachment.fileName).delete()
            }
            repo.deleteAttachment(attachment)
            _statusMessage.value = "已删除报告附件"
        }
    }

    fun addIndicator(indicator: LabIndicator) {
        viewModelScope.launch {
            val match = StandardIndicators.match(indicator.indicatorName)
            val normalized = indicator.copy(
                indicatorName = match.canonicalName.ifBlank { indicator.indicatorName.trim() },
                unit = indicator.unit.ifBlank { match.definition?.defaultUnit.orEmpty() },
                refLow = indicator.refLow ?: match.definition?.defaultRefLow,
                refHigh = indicator.refHigh ?: match.definition?.defaultRefHigh
            )
            repo.addIndicator(normalized)
            _statusMessage.value = "已记录指标：${normalized.indicatorName}"
        }
    }

    fun normalizeAndMergeIndicators() {
        viewModelScope.launch {
            val currentList = indicatorsForSelected.value
            if (currentList.isEmpty()) return@launch

            // Map normalized key -> preferred display name (prefer standard canonical name, else first seen name with parens)
            val preferredNameByKey = HashMap<String, String>()
            currentList.forEach { item ->
                val match = StandardIndicators.match(item.indicatorName)
                val key = StandardIndicators.normalizeKey(match.canonicalName)
                if (match.isStandard) {
                    preferredNameByKey[key] = match.canonicalName
                } else if (!preferredNameByKey.containsKey(key)) {
                    preferredNameByKey[key] = item.indicatorName.trim()
                } else {
                    val existing = preferredNameByKey[key]!!
                    if (!existing.contains('(') && item.indicatorName.contains('(')) {
                        preferredNameByKey[key] = item.indicatorName.trim()
                    }
                }
            }

            var renamedCount = 0
            var removedDupCount = 0
            val seenEntries = HashSet<String>()

            currentList.sortedBy { it.id }.forEach { item ->
                val match = StandardIndicators.match(item.indicatorName)
                val key = StandardIndicators.normalizeKey(match.canonicalName)
                val targetName = preferredNameByKey[key] ?: match.canonicalName
                val dedupKey = "$key|${formatDate(item.recordedDate)}|${item.value}"

                if (!seenEntries.add(dedupKey)) {
                    repo.deleteIndicator(item)
                    removedDupCount++
                } else if (item.indicatorName != targetName) {
                    repo.updateIndicator(
                        item.copy(
                            indicatorName = targetName,
                            unit = item.unit.ifBlank { match.definition?.defaultUnit.orEmpty() },
                            refLow = item.refLow ?: match.definition?.defaultRefLow,
                            refHigh = item.refHigh ?: match.definition?.defaultRefHigh
                        )
                    )
                    renamedCount++
                }
            }

            _statusMessage.value = when {
                renamedCount > 0 && removedDupCount > 0 ->
                    "已规范合并 $renamedCount 条指标名称，并清理 $removedDupCount 条同日重复记录"
                renamedCount > 0 ->
                    "已规范合并 $renamedCount 条指标名称，曲线已自动合龙"
                removedDupCount > 0 ->
                    "已清理 $removedDupCount 条同日重复指标记录"
                else ->
                    "当前所有指标命名已规范，无需合并"
            }
        }
    }

    fun deleteIndicator(indicator: LabIndicator) {
        viewModelScope.launch {
            repo.deleteIndicator(indicator)
            _statusMessage.value = "已删除指标记录"
        }
    }

    fun addChildGrowth(record: ChildGrowthRecord) {
        viewModelScope.launch {
            repo.addChildGrowth(record)
            _statusMessage.value = "已保存儿童保健生长记录"
        }
    }

    fun deleteChildGrowth(record: ChildGrowthRecord) {
        viewModelScope.launch {
            repo.deleteChildGrowth(record)
            _statusMessage.value = "已删除生长记录"
        }
    }

    fun addReminder(reminder: HealthReminder, memberName: String) {
        viewModelScope.launch {
            val id = repo.addReminder(reminder)
            val saved = reminder.copy(id = id)
            ReminderScheduler.schedule(app, saved, memberName)
            _statusMessage.value = "已设置提醒：${reminder.title}"
        }
    }

    fun toggleReminderCompleted(reminder: HealthReminder, memberName: String) {
        viewModelScope.launch {
            val updated = reminder.copy(isCompleted = !reminder.isCompleted)
            repo.updateReminder(updated)
            if (updated.isCompleted) {
                ReminderScheduler.cancel(app, updated.id)
            } else {
                ReminderScheduler.schedule(app, updated, memberName)
            }
        }
    }

    fun deleteReminder(reminder: HealthReminder) {
        viewModelScope.launch {
            ReminderScheduler.cancel(app, reminder.id)
            repo.deleteReminder(reminder)
            _statusMessage.value = "已删除提醒"
        }
    }

    fun addVisionRecord(record: VisionRecord) {
        viewModelScope.launch {
            repo.addVisionRecord(record)
            _statusMessage.value = "已保存视力验光记录"
        }
    }

    fun deleteVisionRecord(record: VisionRecord) {
        viewModelScope.launch {
            repo.deleteVisionRecord(record)
            _statusMessage.value = "已删除视力记录"
        }
    }

    fun addDentalRecord(record: DentalRecord) {
        viewModelScope.launch {
            repo.addDentalRecord(record)
            _statusMessage.value = "已保存牙科记录"
        }
    }

    fun deleteDentalRecord(record: DentalRecord) {
        viewModelScope.launch {
            repo.deleteDentalRecord(record)
            _statusMessage.value = "已删除牙科记录"
        }
    }

    fun exportMemberPdf(member: FamilyMember, mode: PdfExportMode, targetUri: Uri) {
        viewModelScope.launch {
            _statusMessage.value = "正在生成 PDF 摘要报告..."
            val result = PdfReportExporter.exportMemberPdf(
                context = app,
                member = member,
                visits = visitsForSelected.value,
                indicators = indicatorsForSelected.value,
                mode = mode,
                targetUri = targetUri
            )
            _statusMessage.value = result.fold(
                onSuccess = { pages -> "PDF 导出成功（共 $pages 页）" },
                onFailure = { e -> "PDF 导出失败：${e.message}" }
            )
        }
    }

    fun exportEncryptedBackup(password: String, targetUri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.exportEncryptedBackup(app, repo, password, targetUri)
            _statusMessage.value = result.fold(
                onSuccess = { count -> "加密备份导出成功（含 $count 份报告附件）" },
                onFailure = { e -> "导出失败：${e.message}" }
            )
        }
    }

    fun importEncryptedBackup(password: String, sourceUri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.importEncryptedBackup(app, repo, password, sourceUri)
            _statusMessage.value = result.fold(
                onSuccess = { payload ->
                    "导入成功：${payload.members.size} 位成员，${payload.visits.size} 条病历，${payload.childGrowthRecords.size} 条儿保"
                },
                onFailure = { e -> "导入失败：${e.message}" }
            )
        }
    }

    fun reportFile(fileName: String): File = File(BackupManager.reportsDir(app), fileName)
}
