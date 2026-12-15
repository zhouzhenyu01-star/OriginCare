package com.familymed.app.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.familymed.app.data.FamilyMember
import com.familymed.app.data.LabIndicator
import com.familymed.app.data.MedicalVisit
import com.familymed.app.ui.formatAgeLabel
import com.familymed.app.ui.formatDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PdfExportMode {
    FULL_SUMMARY,
    INDICATORS_ONLY
}

/**
 * Generates clean, paginated A4 medical summary PDFs completely offline using Android's
 * built-in PdfDocument API (zero third-party library bloat).
 */
object PdfReportExporter {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 40f
    private const val CONTENT_W = PAGE_W - MARGIN * 2

    suspend fun exportMemberPdf(
        context: Context,
        member: FamilyMember,
        visits: List<MedicalVisit>,
        indicators: List<LabIndicator>,
        mode: PdfExportMode,
        targetUri: Uri
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val doc = PdfDocument()
            try {
                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F172A")
                    textSize = 18f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F766E")
                    textSize = 13f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#1E293B")
                    textSize = 10.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#334155")
                    textSize = 10f
                }
                val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#64748B")
                    textSize = 9f
                }
                val alertPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#DC2626")
                    textSize = 10f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val linePaint = Paint().apply {
                    color = Color.parseColor("#E2E8F0")
                    strokeWidth = 1f
                }
                val bandPaint = Paint().apply {
                    color = Color.parseColor("#F1F5F9")
                }

                var pageNum = 1
                var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                var canvas = page.canvas
                var y = MARGIN + 10f

                fun ensureSpace(needed: Float) {
                    if (y + needed > PAGE_H - MARGIN - 20f) {
                        // Page footer
                        canvas.drawText(
                            "第 $pageNum 页 · 初安 OriginCare（本机离线生成，仅供参考）",
                            MARGIN,
                            PAGE_H - 22f,
                            mutedPaint
                        )
                        doc.finishPage(page)
                        pageNum++
                        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                        canvas = page.canvas
                        y = MARGIN + 10f
                    }
                }

                fun drawWrapped(text: String, paint: Paint, indent: Float = 0f, lineHeight: Float = 15f) {
                    val maxW = CONTENT_W - indent
                    text.replace("\r", "").split("\n").forEach { para ->
                        if (para.isEmpty()) {
                            y += lineHeight * 0.5f
                            return@forEach
                        }
                        var idx = 0
                        while (idx < para.length) {
                            val count = paint.breakText(para, idx, para.length, true, maxW, null).coerceAtLeast(1)
                            ensureSpace(lineHeight)
                            canvas.drawText(para.substring(idx, idx + count), MARGIN + indent, y, paint)
                            y += lineHeight
                            idx += count
                        }
                    }
                }

                // Header Banner
                val reportTitle = if (mode == PdfExportMode.FULL_SUMMARY) {
                    "${member.name} · 个人健康与病历摘要"
                } else {
                    "${member.name} · 检验指标详细汇总"
                }
                canvas.drawText(reportTitle, MARGIN, y, titlePaint)
                y += 18f

                val age = formatAgeLabel(member.birthDate, member.birthYear)
                val exportDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date())
                val meta = buildList {
                    add("关系：${member.relation}")
                    if (member.gender != "未知") add("性别：${member.gender}")
                    age?.let { add("年龄：$it") }
                    if (member.bloodType != "未知") add("血型：${member.bloodType}")
                    add("导出时间：$exportDate")
                }.joinToString("  |  ")
                drawWrapped(meta, mutedPaint, lineHeight = 14f)

                if (member.allergies.isNotBlank()) {
                    drawWrapped("过敏史：${member.allergies}", alertPaint, lineHeight = 15f)
                }
                if (member.chronicConditions.isNotBlank()) {
                    drawWrapped("基础情况：${member.chronicConditions.replace('\n', ' ')}", bodyPaint, lineHeight = 15f)
                }
                y += 6f
                canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
                y += 18f

                // Section 1: Indicators Summary
                if (indicators.isNotEmpty()) {
                    ensureSpace(32f)
                    canvas.drawText(
                        if (mode == PdfExportMode.FULL_SUMMARY) "一、最新检验指标汇总" else "检验指标历史明细",
                        MARGIN,
                        y,
                        sectionPaint
                    )
                    y += 16f

                    val grouped = indicators.groupBy { it.indicatorName }
                    if (mode == PdfExportMode.FULL_SUMMARY) {
                        // Compact table: Indicator | Latest Value | Reference | Date
                        ensureSpace(20f)
                        canvas.drawRect(MARGIN, y - 12f, PAGE_W - MARGIN, y + 6f, bandPaint)
                        canvas.drawText("指标名称", MARGIN + 4f, y, boldPaint)
                        canvas.drawText("最新数值", MARGIN + 195f, y, boldPaint)
                        canvas.drawText("参考范围", MARGIN + 315f, y, boldPaint)
                        canvas.drawText("检查日期", MARGIN + 435f, y, boldPaint)
                        y += 18f

                        grouped.forEach { (name, list) ->
                            val latest = list.maxByOrNull { it.recordedDate } ?: return@forEach
                            val isHigh = latest.refHigh != null && latest.value > latest.refHigh
                            val isLow = latest.refLow != null && latest.value < latest.refLow
                            val valStr = buildString {
                                append(latest.value)
                                if (latest.unit.isNotBlank()) append(" ").append(latest.unit)
                                if (isHigh) append(" ↑")
                                if (isLow) append(" ↓")
                            }
                            val refStr = if (latest.refLow != null || latest.refHigh != null) {
                                "${latest.refLow ?: "-"} ~ ${latest.refHigh ?: "-"}"
                            } else "-"

                            ensureSpace(17f)
                            canvas.drawText(name.take(18), MARGIN + 4f, y, bodyPaint)
                            canvas.drawText(valStr.take(18), MARGIN + 195f, y, if (isHigh || isLow) alertPaint else bodyPaint)
                            canvas.drawText(refStr.take(18), MARGIN + 315f, y, mutedPaint)
                            canvas.drawText(formatDate(latest.recordedDate), MARGIN + 435f, y, mutedPaint)
                            y += 16f
                        }
                    } else {
                        grouped.forEach { (name, list) ->
                            ensureSpace(28f)
                            canvas.drawText("$name（共 ${list.size} 次）", MARGIN, y, boldPaint)
                            y += 15f
                            list.sortedByDescending { it.recordedDate }.forEach { item ->
                                val isHigh = item.refHigh != null && item.value > item.refHigh
                                val isLow = item.refLow != null && item.value < item.refLow
                                val flag = when {
                                    isHigh -> " [偏高 ↑]"
                                    isLow -> " [偏低 ↓]"
                                    else -> ""
                                }
                                val refStr = if (item.refLow != null || item.refHigh != null) {
                                    "（参考 ${item.refLow ?: "-"} ~ ${item.refHigh ?: "-"}）"
                                } else ""
                                val line = "• ${formatDate(item.recordedDate)}：${item.value} ${item.unit}$flag $refStr ${item.notes}".trim()
                                drawWrapped(line, if (isHigh || isLow) alertPaint else bodyPaint, indent = 8f, lineHeight = 14f)
                            }
                            y += 6f
                        }
                    }
                    y += 12f
                }

                // Section 2: Medical Visits (for FULL_SUMMARY)
                if (mode == PdfExportMode.FULL_SUMMARY) {
                    ensureSpace(32f)
                    canvas.drawText("二、就诊与体检记录（共 ${visits.size} 条）", MARGIN, y, sectionPaint)
                    y += 18f

                    if (visits.isEmpty()) {
                        drawWrapped("暂无就诊病历记录。", mutedPaint)
                    } else {
                        visits.sortedByDescending { it.visitDate }.forEachIndexed { idx, v ->
                            ensureSpace(44f)
                            val dateStr = formatDate(v.visitDate)
                            val header = "${idx + 1}. [$dateStr · ${v.category}] ${v.hospital}" +
                                if (v.department.isNotBlank()) " · ${v.department}" else ""
                            drawWrapped(header, boldPaint, lineHeight = 15f)
                            if (v.diagnosis.isNotBlank()) {
                                drawWrapped("结论/诊断：${v.diagnosis}", bodyPaint, indent = 12f, lineHeight = 14f)
                            }
                            if (v.medications.isNotBlank()) {
                                drawWrapped("用药/建议：${v.medications}", bodyPaint, indent = 12f, lineHeight = 14f)
                            }
                            if (v.summaryText.isNotBlank()) {
                                drawWrapped("正文摘要：${v.summaryText.take(400)}", mutedPaint, indent = 12f, lineHeight = 13.5f)
                            }
                            y += 6f
                            canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
                            y += 12f
                        }
                    }
                }

                // Final Page Footer
                canvas.drawText(
                    "第 $pageNum 页 · 初安 OriginCare（本机离线生成，仅供参考）",
                    MARGIN,
                    PAGE_H - 22f,
                    mutedPaint
                )
                doc.finishPage(page)

                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    doc.writeTo(out)
                    out.flush()
                } ?: error("无法写入 PDF 文件")

                pageNum
            } finally {
                doc.close()
            }
        }
    }
}
