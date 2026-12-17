package com.familymed.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import com.familymed.app.data.StandardIndicators
import com.familymed.app.data.VisitCategories
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

data class AiApiConfig(
    val baseUrl: String = "https://api.siliconflow.cn/v1",
    val apiKey: String = "",
    val model: String = ""
)

data class AiParsedRecord(
    val category: String = VisitCategories.OUTPATIENT,
    val visitDate: String = "",
    val dischargeDate: String? = null,
    val hospital: String = "",
    val department: String = "",
    val doctorName: String = "",
    val diagnosis: String = "",
    val medications: String = "",
    val summaryText: String = "",
    val cost: Double = 0.0,
    val notes: String = "",
    val attachmentTitle: String = "检查报告",
    val ocrText: String = "",
    val childGrowth: AiParsedGrowth? = null,
    val indicators: List<AiParsedIndicator> = emptyList(),
    val multiVisits: List<AiParsedSubVisit> = emptyList()
)

data class AiParsedSubVisit(
    val visitDate: String = "",
    val category: String = VisitCategories.VACCINATION,
    val hospital: String = "",
    val diagnosis: String = "",
    val medications: String = "",
    val notes: String = ""
)

data class AiParsedGrowth(
    val recordedDate: String = "",
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val headCircCm: Double? = null,
    val milestoneNotes: String = "",
    val feedingNotes: String = ""
)

data class AiParsedIndicator(
    val indicatorName: String = "",
    val value: Double = 0.0,
    val unit: String = "",
    val refLow: Double? = null,
    val refHigh: Double? = null,
    val recordedDate: String = "",
    val notes: String = "",
    val isStandard: Boolean = true
)

object AiConfigStore {
    private const val PREFS = "family_med_ai_prefs"
    private const val KEY_BASE_URL = "base_url"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"

    fun load(context: Context): AiApiConfig {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return AiApiConfig(
            baseUrl = sp.getString(KEY_BASE_URL, "https://api.siliconflow.cn/v1").orEmpty(),
            apiKey = sp.getString(KEY_API_KEY, "").orEmpty(),
            model = sp.getString(KEY_MODEL, "").orEmpty()
        )
    }

    fun save(context: Context, config: AiApiConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BASE_URL, config.baseUrl.trim())
            .putString(KEY_API_KEY, config.apiKey.trim())
            .putString(KEY_MODEL, config.model.trim())
            .apply()
    }
}

object AiVisionService {
    private val gson = Gson()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        return trimmed
    }

    /**
     * Calls OpenAI-compatible GET {baseUrl}/models and returns sorted model IDs.
     */
    suspend fun fetchModels(baseUrl: String, apiKey: String): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = normalizeBaseUrl(baseUrl)
                require(base.startsWith("http://") || base.startsWith("https://")) {
                    "API 地址必须以 http:// 或 https:// 开头"
                }
                require(apiKey.isNotBlank()) { "请先填写 API Key" }

                val url = if (base.endsWith("/models")) base else "$base/models"
                val request = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer ${apiKey.trim()}")
                    .header("Accept", "application/json")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        error("拉取失败 (HTTP ${resp.code}): ${bodyStr.take(180)}")
                    }
                    val root = JsonParser.parseString(bodyStr).asJsonObject
                    val dataArr = root.getAsJsonArray("data")
                        ?: error("返回格式不含 data 数组")
                    val ids = dataArr.mapNotNull { el ->
                        if (el.isJsonObject) el.asJsonObject.get("id")?.asString else null
                    }.distinct().sorted()
                    if (ids.isEmpty()) error("模型列表为空")
                    ids
                }
            }
        }

    /**
     * Sends a medical document image to the configured vision model and extracts
     * structured Visit + optional ChildGrowth + optional LabIndicators JSON.
     */
    suspend fun analyzeMedicalImage(
        config: AiApiConfig,
        bitmap: Bitmap,
        memberHint: String
    ): Result<AiParsedRecord> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBaseUrl(config.baseUrl)
            require(base.startsWith("http://") || base.startsWith("https://")) {
                "请先在「备份与设置」页配置有效的 AI API 地址"
            }
            require(config.apiKey.isNotBlank()) { "请先配置 API Key" }
            require(config.model.isNotBlank()) { "请先选择或填写支持识图的模型名称" }

            val base64Jpeg = encodeBitmapToBase64(bitmap)
            val endpoint = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"

            val systemPrompt = """
                你是专业的中文家庭医疗病历结构化录入助手。请仔细阅读用户上传的医院病历、检查报告、化验单、处方签、出院记录、儿保单或疫苗记录图片，提取精准信息，并**只输出一个合法的 JSON 对象**（不要输出任何 markdown 代码块标记或多余解释）。
                JSON 字段规范如下：
                {
                  "category": "必须是以下5个之一：门诊 / 住院 / 年度体检 / 儿童保健 / 预防接种",
                  "visitDate": "就诊/检查/入院日期，格式 YYYY-MM-DD，若图片无年份请合理推断或留空",
                  "dischargeDate": "仅住院时填写出院日期 YYYY-MM-DD，否则 null",
                  "hospital": "医院名称（如 广州市妇女儿童医疗中心）",
                  "department": "科室名称",
                  "doctorName": "医生姓名",
                  "diagnosis": "主要诊断/评估结论/疫苗名称剂次",
                  "medications": "处方用药及用法用量（无则空字符串）",
                  "summaryText": "完整清晰的病情摘要、检查所见与医嘱（保留关键数值与结论）",
                  "cost": 0.0,
                  "notes": "其他备注或下次复诊时间",
                  "attachmentTitle": "简短报告标题，如 血常规报告 / 颅脑彩超 / 出院记录第1页 / 1岁儿保单",
                  "ocrText": "图片中的主要文字内容，便于全文检索",
                  "childGrowth": {
                    "recordedDate": "YYYY-MM-DD",
                    "heightCm": 76.0,
                    "weightKg": 10.55,
                    "headCircCm": 47.0,
                    "milestoneNotes": "前囟、出牙、大运动/语言等评估",
                    "feedingNotes": "喂养与补剂指导"
                  },
                  "indicators": [
                    {
                      "indicatorName": "如 白细胞(WBC) / 血红蛋白(Hb) / 血小板(PLT) / CRP / 空腹血糖 等",
                      "value": 7.88,
                      "unit": "10^9/L",
                      "refLow": 5.5,
                      "refHigh": 13.6,
                      "recordedDate": "YYYY-MM-DD",
                      "notes": ""
                    }
                  ],
                  "multiVisits": [
                    {
                      "visitDate": "YYYY-MM-DD",
                      "category": "预防接种",
                      "hospital": "接种机构（图中无则留空）",
                      "diagnosis": "疫苗名称与剂次，如 脊灰灭活疫苗(Sabin株) 第1剂",
                      "medications": "接种部位或方式，如 右上臂 / 口服",
                      "notes": ""
                    }
                  ]
                }
                注意：
                1. 如果图片不是儿保单（没有身高/体重/头围生长数据），childGrowth 请设为 null。
                2. 如果图片是包含多条不同日期记录的汇总清单（例如《接种记录》清单里有 5 针不同日期的疫苗），请务必把每一条记录分别拆开填入 multiVisits 数组中（每条写清各自的 visitDate、diagnosis 和 medications）；普通单次就诊/单张报告则将 multiVisits 设为 []。
                3. indicators 必须优先按【固定标准指标表】填空，严禁自造同义词或省略括号！标准指标名清单如下：
                   ${StandardIndicators.promptCanonicalList()}
                   例如报告写"体重指数BMI"必须填"体重指数(BMI)"，写"血尿酸"必须填"尿酸(UA)"，写"丙氨酸氨基转移酶"必须填"谷丙转氨酶(ALT)"。仅当报告中存在不在上述清单内的重要异常指标时，才允许保留报告原名。最多提取15项核心指标。
                3. 所有数字字段（cost, heightCm, weightKg, headCircCm, value, refLow, refHigh）必须是纯数字或 null，不能带单位字符串。
            """.trimIndent()

            val payload = JsonObject().apply {
                addProperty("model", config.model.trim())
                addProperty("temperature", 0.1)
                val messages = com.google.gson.JsonArray()

                messages.add(JsonObject().apply {
                    addProperty("role", "system")
                    addProperty("content", systemPrompt)
                })

                val userContent = com.google.gson.JsonArray().apply {
                    add(JsonObject().apply {
                        addProperty("type", "text")
                        addProperty("text", "当前家庭成员：$memberHint。请识别这张医疗报告图片并返回严格 JSON。")
                    })
                    add(JsonObject().apply {
                        addProperty("type", "image_url")
                        add("image_url", JsonObject().apply {
                            addProperty("url", "data:image/jpeg;base64,$base64Jpeg")
                        })
                    })
                }
                messages.add(JsonObject().apply {
                    addProperty("role", "user")
                    add("content", userContent)
                })
                add("messages", messages)
            }

            val reqBody = gson.toJson(payload).toRequestBody(jsonMediaType)
            val request = Request.Builder()
                .url(endpoint)
                .header("Authorization", "Bearer ${config.apiKey.trim()}")
                .header("Content-Type", "application/json")
                .post(reqBody)
                .build()

            httpClient.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("AI 识别请求失败 (HTTP ${resp.code}): ${bodyStr.take(220)}")
                }
                val root = JsonParser.parseString(bodyStr).asJsonObject
                val content = root.getAsJsonArray("choices")
                    ?.firstOrNull()?.asJsonObject
                    ?.getAsJsonObject("message")
                    ?.get("content")?.asString
                    ?: error("模型未返回有效文本内容")

                val cleanJson = extractJsonObject(content)
                parseAiRecordSafely(
                    rawJson = cleanJson,
                    defaultCategory = VisitCategories.OUTPATIENT,
                    extraContextText = ""
                )
            }
        }
    }

    /**
     * Sends OCR-extracted text from a multi-page PDF medical report (such as an annual physical
     * exam report) to the configured OpenAI-compatible model and extracts structured JSON.
     */
    suspend fun analyzeMedicalText(
        config: AiApiConfig,
        extractedText: String,
        fileNameHint: String,
        memberHint: String
    ): Result<AiParsedRecord> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBaseUrl(config.baseUrl)
            require(base.startsWith("http://") || base.startsWith("https://")) {
                "请先在「备份与设置」页配置有效的 AI API 地址"
            }
            require(config.apiKey.isNotBlank()) { "请先配置 API Key" }
            require(config.model.isNotBlank()) { "请先选择或填写模型名称" }

            val endpoint = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
            val clippedText = extractedText.take(18000)

            val systemPrompt = """
                你是专业的中文家庭医疗病历与年度体检报告结构化录入助手。请仔细阅读用户提供的 PDF 医疗报告 OCR 全文，提取精准结构化信息，并**只输出一个合法的 JSON 对象**（不要输出任何 markdown 代码块标记或多余解释）。
                JSON 字段规范如下：
                {
                  "category": "必须是以下5个之一：门诊 / 住院 / 年度体检 / 儿童保健 / 预防接种",
                  "visitDate": "体检/就诊/检查日期，格式 YYYY-MM-DD",
                  "dischargeDate": "仅住院时填写出院日期 YYYY-MM-DD，否则 null",
                  "hospital": "医院或体检中心名称",
                  "department": "科室名称（年度体检可填 体检中心）",
                  "doctorName": "总检医生或主诊医生姓名",
                  "diagnosis": "主要诊断或体检总检核心结论/异常发现（简明扼要）",
                  "medications": "处方用药或健康干预/复查建议",
                  "summaryText": "完整清晰的体检总检摘要、阳性体征与重点异常项汇总",
                  "cost": 0.0,
                  "notes": "其他备注或复查周期",
                  "attachmentTitle": "简短报告标题，如 2026年度体检报告",
                  "ocrText": "",
                  "childGrowth": null,
                  "indicators": [
                    {
                      "indicatorName": "如 尿酸 / 空腹血糖 / 总胆固醇 / 甘油三酯 / 血红蛋白(Hb) / 白细胞(WBC) / 谷丙转氨酶(ALT) / TSH 等",
                      "value": 425.0,
                      "unit": "μmol/L",
                      "refLow": 208.0,
                      "refHigh": 428.0,
                      "recordedDate": "YYYY-MM-DD",
                      "notes": ""
                    }
                  ],
                  "multiVisits": [
                    {
                      "visitDate": "YYYY-MM-DD",
                      "category": "预防接种",
                      "hospital": "接种机构（无则留空）",
                      "diagnosis": "疫苗名称与剂次",
                      "medications": "接种部位或方式",
                      "notes": ""
                    }
                  ]
                }
                注意：
                1. 如果是包含多条不同日期记录的清单 PDF（如多页《接种记录》清单），请将每一条独立记录拆开填入 multiVisits 数组；普通单次体检/住院 PDF 将 multiVisits 设为 []。
                2. indicators 必须严格优先按【固定标准指标表】填空，严禁自造同义词或省略括号！标准指标名清单如下：
                   ${StandardIndicators.promptCanonicalList()}
                   例如报告写"体重指数BMI"必须填"体重指数(BMI)"，写"血尿酸"必须填"尿酸(UA)"，写"血清葡萄糖"必须填"空腹血糖(GLU)"。仅当报告中存在上述清单完全不包含的重要异常项时，才允许使用报告原名。重点提取异常项和核心常规指标（最多 20 项）。
                2. 如果不是儿保单（没有婴幼儿身长/体重/头围），childGrowth 设为 null。
                3. 所有数字字段（cost, value, refLow, refHigh）必须是纯数字或 null，不能带单位字符串。
                4. ocrText 字段请留空字符串（App 会自动保存本地完整 OCR 原文，节省输出长度）。
            """.trimIndent()

            val payload = JsonObject().apply {
                addProperty("model", config.model.trim())
                addProperty("temperature", 0.1)
                val messages = com.google.gson.JsonArray()

                messages.add(JsonObject().apply {
                    addProperty("role", "system")
                    addProperty("content", systemPrompt)
                })
                messages.add(JsonObject().apply {
                    addProperty("role", "user")
                    addProperty(
                        "content",
                        "当前家庭成员：$memberHint\n原始文件名：$fileNameHint\n\n以下是从 PDF 报告中离线提取的文字内容：\n$clippedText"
                    )
                })
                add("messages", messages)
            }

            val reqBody = gson.toJson(payload).toRequestBody(jsonMediaType)
            val request = Request.Builder()
                .url(endpoint)
                .header("Authorization", "Bearer ${config.apiKey.trim()}")
                .header("Content-Type", "application/json")
                .post(reqBody)
                .build()

            httpClient.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("AI 识别请求失败 (HTTP ${resp.code}): ${bodyStr.take(220)}")
                }
                val root = JsonParser.parseString(bodyStr).asJsonObject
                val content = root.getAsJsonArray("choices")
                    ?.firstOrNull()?.asJsonObject
                    ?.getAsJsonObject("message")
                    ?.get("content")?.asString
                    ?: error("模型未返回有效文本内容")

                val cleanJson = extractJsonObject(content)
                val parsed = parseAiRecordSafely(
                    rawJson = cleanJson,
                    defaultCategory = VisitCategories.ANNUAL_CHECKUP,
                    extraContextText = "$fileNameHint\n$extractedText"
                )
                parsed.copy(
                    ocrText = extractedText,
                    attachmentTitle = parsed.attachmentTitle.ifBlank { fileNameHint.removeSuffix(".pdf") }
                )
            }
        }
    }

    /**
     * Resolves visit category using synonym matching on the LLM's category field plus
     * strong-signal keyword fallback on the document text so vaccination lists, discharge
     * summaries, checkups, and pediatric records are never misclassified as generic outpatient.
     */
    private fun resolveCategory(
        rawCat: String,
        title: String,
        diagnosis: String,
        summary: String,
        ocrText: String,
        extraContextText: String,
        defaultCategory: String
    ): String {
        val catLower = rawCat.trim().lowercase()
        val mappedFromCat: String? = when {
            rawCat in VisitCategories.ALL -> rawCat
            catLower.contains("接种") || catLower.contains("疫苗") || catLower.contains("免疫") || catLower.contains("vaccin") ->
                VisitCategories.VACCINATION
            catLower.contains("儿保") || catLower.contains("儿童保健") || catLower.contains("生长发育") || catLower.contains("pediatric") ->
                VisitCategories.CHILD_HEALTH
            catLower.contains("住院") || catLower.contains("出院") || catLower.contains("nicu") || catLower.contains("inpatient") ->
                VisitCategories.INPATIENT
            catLower.contains("体检") || catLower.contains("checkup") ->
                VisitCategories.ANNUAL_CHECKUP
            catLower.contains("门诊") || catLower.contains("急诊") || catLower.contains("outpatient") ->
                VisitCategories.OUTPATIENT
            else -> null
        }

        val combined = "$title\n$diagnosis\n$summary\n$ocrText\n$extraContextText".lowercase()
        val hasStrongVaccineSignal =
            combined.contains("接种记录") || combined.contains("预防接种") ||
                combined.contains("灭活疫苗") || combined.contains("减毒活疫苗") ||
                combined.contains("乙肝疫苗") || combined.contains("卡介苗") ||
                combined.contains("轮状病毒疫苗") || combined.contains("百白破") ||
                combined.contains("麻腮风") || combined.contains("肺炎疫苗") ||
                (combined.contains("疫苗") && (combined.contains("右上臂") || combined.contains("左上臂") || combined.contains("口服") || combined.contains("剂")))

        if (hasStrongVaccineSignal) return VisitCategories.VACCINATION

        if (mappedFromCat != null && mappedFromCat != VisitCategories.OUTPATIENT) {
            return mappedFromCat
        }

        // Secondary strong-signal correction when model defaulted to Outpatient or returned unknown
        return when {
            combined.contains("出院小结") || combined.contains("出院记录") || combined.contains("出院诊断") || combined.contains("入院日期") ->
                VisitCategories.INPATIENT
            combined.contains("儿童保健") || combined.contains("常规儿保") || combined.contains("儿保门诊") ->
                VisitCategories.CHILD_HEALTH
            combined.contains("年度体检") || combined.contains("体检报告") || combined.contains("总检结论") ->
                VisitCategories.ANNUAL_CHECKUP
            else -> mappedFromCat ?: defaultCategory
        }
    }

    /**
     * Null-safe JSON parser for AiParsedRecord so LLM outputs containing JSON null,
     * missing keys, or stringified numbers can never crash Kotlin non-null fields.
     */
    private fun parseAiRecordSafely(
        rawJson: String,
        defaultCategory: String,
        extraContextText: String = ""
    ): AiParsedRecord {
        val obj = JsonParser.parseString(rawJson).asJsonObject

        fun JsonObject.str(key: String, fallback: String = ""): String {
            val el = get(key) ?: return fallback
            if (el.isJsonNull) return fallback
            return runCatching { el.asString }.getOrDefault(fallback).trim()
        }

        fun JsonObject.strOrNull(key: String): String? {
            val v = str(key)
            return v.ifBlank { null }
        }

        fun JsonObject.dblOrNull(key: String): Double? {
            val el = get(key) ?: return null
            if (el.isJsonNull) return null
            return runCatching { el.asDouble }.getOrNull()
                ?: runCatching { el.asString.trim().toDoubleOrNull() }.getOrNull()
        }

        val rawCat = obj.str("category", defaultCategory)
        val diagnosis = obj.str("diagnosis")
        val summaryText = obj.str("summaryText")
        val attachmentTitle = obj.str("attachmentTitle", "检查报告").ifBlank { "检查报告" }
        val ocrText = obj.str("ocrText")
        val validCat = resolveCategory(
            rawCat = rawCat,
            title = attachmentTitle,
            diagnosis = diagnosis,
            summary = summaryText,
            ocrText = ocrText,
            extraContextText = extraContextText,
            defaultCategory = defaultCategory
        )

        val growthEl = obj.get("childGrowth")
        val childGrowth = if (growthEl != null && growthEl.isJsonObject) {
            val g = growthEl.asJsonObject
            AiParsedGrowth(
                recordedDate = g.str("recordedDate"),
                heightCm = g.dblOrNull("heightCm"),
                weightKg = g.dblOrNull("weightKg"),
                headCircCm = g.dblOrNull("headCircCm"),
                milestoneNotes = g.str("milestoneNotes"),
                feedingNotes = g.str("feedingNotes")
            )
        } else null

        val indEl = obj.get("indicators")
        val seenIndicatorKeys = HashSet<String>()
        val indicators = if (indEl != null && indEl.isJsonArray) {
            indEl.asJsonArray.mapNotNull { item ->
                if (!item.isJsonObject) return@mapNotNull null
                val iObj = item.asJsonObject
                val rawName = iObj.str("indicatorName")
                val iVal = iObj.dblOrNull("value")
                if (rawName.isBlank() || iVal == null) return@mapNotNull null

                val match = StandardIndicators.match(rawName)
                val recDate = iObj.str("recordedDate")
                val dedupKey = "${StandardIndicators.normalizeKey(match.canonicalName)}|$recDate"
                if (!seenIndicatorKeys.add(dedupKey)) return@mapNotNull null

                AiParsedIndicator(
                    indicatorName = match.canonicalName,
                    value = iVal,
                    unit = iObj.str("unit").ifBlank { match.definition?.defaultUnit.orEmpty() },
                    refLow = iObj.dblOrNull("refLow") ?: match.definition?.defaultRefLow,
                    refHigh = iObj.dblOrNull("refHigh") ?: match.definition?.defaultRefHigh,
                    recordedDate = recDate,
                    notes = iObj.str("notes"),
                    isStandard = match.isStandard
                )
            }
        } else emptyList()

        val multiEl = obj.get("multiVisits")
        val multiVisits = if (multiEl != null && multiEl.isJsonArray) {
            multiEl.asJsonArray.mapNotNull { item ->
                if (!item.isJsonObject) return@mapNotNull null
                val mObj = item.asJsonObject
                val mDiag = mObj.str("diagnosis")
                val mDate = mObj.str("visitDate")
                if (mDiag.isBlank() && mDate.isBlank()) return@mapNotNull null
                val mRawCat = mObj.str("category", validCat)
                val mCat = resolveCategory(
                    rawCat = mRawCat,
                    title = attachmentTitle,
                    diagnosis = mDiag,
                    summary = mObj.str("notes"),
                    ocrText = "",
                    extraContextText = extraContextText,
                    defaultCategory = validCat
                )
                AiParsedSubVisit(
                    visitDate = mDate,
                    category = mCat,
                    hospital = mObj.str("hospital").ifBlank { obj.str("hospital") },
                    diagnosis = mDiag,
                    medications = mObj.str("medications"),
                    notes = mObj.str("notes")
                )
            }
        } else emptyList()

        return AiParsedRecord(
            category = validCat,
            visitDate = obj.str("visitDate"),
            dischargeDate = obj.strOrNull("dischargeDate"),
            hospital = obj.str("hospital"),
            department = obj.str("department"),
            doctorName = obj.str("doctorName"),
            diagnosis = diagnosis,
            medications = obj.str("medications"),
            summaryText = summaryText,
            cost = obj.dblOrNull("cost") ?: 0.0,
            notes = obj.str("notes"),
            attachmentTitle = attachmentTitle,
            ocrText = ocrText,
            childGrowth = childGrowth,
            indicators = indicators,
            multiVisits = multiVisits
        )
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1)
        }
        return trimmed
    }

    private fun encodeBitmapToBase64(source: Bitmap): String {
        val maxSide = 1600
        val maxDim = maxOf(source.width, source.height)
        val scaled = if (maxDim > maxSide) {
            val ratio = maxSide.toFloat() / maxDim
            Bitmap.createScaledBitmap(
                source,
                (source.width * ratio).toInt().coerceAtLeast(1),
                (source.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else source

        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
        if (scaled !== source) scaled.recycle()
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }
}
