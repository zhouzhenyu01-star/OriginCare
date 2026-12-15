package com.familymed.app.ui.theme

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.familymed.app.data.VisitCategories
import java.util.Locale

enum class AppLanguageMode(val code: String) {
    SYSTEM("system"),
    ZH("zh"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguageMode =
            entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

object LanguagePreferenceStore {
    private const val PREFS = "family_med_theme_prefs"
    private const val KEY_LANG = "app_language_mode"

    fun load(context: Context): AppLanguageMode =
        AppLanguageMode.fromCode(
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LANG, "system")
        )

    fun save(context: Context, mode: AppLanguageMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, mode.code)
            .apply()
    }

    fun resolveIsChinese(mode: AppLanguageMode): Boolean = when (mode) {
        AppLanguageMode.ZH -> true
        AppLanguageMode.EN -> false
        AppLanguageMode.SYSTEM -> Locale.getDefault().language.startsWith("zh")
    }
}

val LocalIsChinese = staticCompositionLocalOf { true }

@Composable
fun tr(zh: String, en: String): String = if (LocalIsChinese.current) zh else en

fun trSync(isZh: Boolean, zh: String, en: String): String = if (isZh) zh else en

fun displayVisitCategory(raw: String, isZh: Boolean): String {
    if (isZh) return raw
    return when (raw) {
        "全部" -> "All"
        VisitCategories.OUTPATIENT -> "Outpatient"
        VisitCategories.INPATIENT -> "Inpatient"
        VisitCategories.ANNUAL_CHECKUP -> "Checkup"
        VisitCategories.CHILD_HEALTH -> "Pediatric"
        VisitCategories.VACCINATION -> "Vaccine"
        else -> raw
    }
}

fun displayIndicatorCategory(raw: String, isZh: Boolean): String {
    if (isZh) return raw
    return when (raw) {
        "全部" -> "All"
        "体格" -> "Vitals"
        "血常规" -> "CBC"
        "血糖" -> "Glucose"
        "血脂" -> "Lipids"
        "肝功" -> "Liver"
        "肾功" -> "Kidney"
        "甲功" -> "Thyroid"
        "炎症营养" -> "Inflammation"
        "肿瘤标志物" -> "Markers"
        "尿常规" -> "Urinalysis"
        "其他" -> "Other"
        else -> raw
    }
}

fun displayIndicatorName(raw: String, isZh: Boolean): String {
    if (isZh) return raw
    val map = mapOf(
        "身高" to "Height",
        "体重" to "Weight",
        "体重指数(BMI)" to "BMI",
        "收缩压" to "Systolic BP",
        "舒张压" to "Diastolic BP",
        "静息心率" to "Resting HR",
        "腰围" to "Waist",
        "白细胞(WBC)" to "White Blood Cells (WBC)",
        "红细胞(RBC)" to "Red Blood Cells (RBC)",
        "血红蛋白(Hb)" to "Hemoglobin (Hb)",
        "血小板(PLT)" to "Platelets (PLT)",
        "中性粒细胞百分比(NEUT%)" to "Neutrophils % (NEUT%)",
        "中性粒细胞绝对值(NEUT#)" to "Neutrophils # (NEUT#)",
        "淋巴细胞百分比(LYM%)" to "Lymphocytes % (LYM%)",
        "淋巴细胞绝对值(LYM#)" to "Lymphocytes # (LYM#)",
        "单核细胞百分比(MONO%)" to "Monocytes % (MONO%)",
        "单核细胞绝对值(MONO#)" to "Monocytes # (MONO#)",
        "嗜酸性粒细胞百分比(EOS%)" to "Eosinophils % (EOS%)",
        "红细胞压积(HCT)" to "Hematocrit (HCT)",
        "平均红细胞体积(MCV)" to "MCV",
        "空腹血糖(GLU)" to "Fasting Glucose (GLU)",
        "糖化血红蛋白(HbA1c)" to "HbA1c",
        "餐后2小时血糖" to "2h Postprandial Glucose",
        "总胆固醇(TC)" to "Total Cholesterol (TC)",
        "甘油三酯(TG)" to "Triglycerides (TG)",
        "高密度脂蛋白(HDL-C)" to "HDL Cholesterol (HDL-C)",
        "低密度脂蛋白(LDL-C)" to "LDL Cholesterol (LDL-C)",
        "谷丙转氨酶(ALT)" to "ALT (SGPT)",
        "谷草转氨酶(AST)" to "AST (SGOT)",
        "谷氨酰转肽酶(GGT)" to "GGT",
        "碱性磷酸酶(ALP)" to "Alkaline Phosphatase (ALP)",
        "总胆红素(TBIL)" to "Total Bilirubin (TBIL)",
        "直接胆红素(DBIL)" to "Direct Bilirubin (DBIL)",
        "间接胆红素(IBIL)" to "Indirect Bilirubin (IBIL)",
        "总蛋白(TP)" to "Total Protein (TP)",
        "白蛋白(ALB)" to "Albumin (ALB)",
        "球蛋白(GLB)" to "Globulin (GLB)",
        "尿酸(UA)" to "Uric Acid (UA)",
        "肌酐(Cr)" to "Creatinine (Cr)",
        "尿素氮(BUN)" to "Blood Urea Nitrogen (BUN)",
        "肾小球滤过率(eGFR)" to "eGFR",
        "胱抑素C(Cys-C)" to "Cystatin C (Cys-C)",
        "促甲状腺激素(TSH)" to "TSH",
        "游离三碘甲状腺原氨酸(FT3)" to "Free T3 (FT3)",
        "游离甲状腺素(FT4)" to "Free T4 (FT4)",
        "总三碘甲状腺原氨酸(TT3)" to "Total T3 (TT3)",
        "总甲状腺素(TT4)" to "Total T4 (TT4)",
        "超敏C反应蛋白(CRP)" to "hs-CRP",
        "血清铁蛋白" to "Serum Ferritin",
        "维生素D(25-OH-D)" to "Vitamin D (25-OH-D)",
        "同型半胱氨酸(Hcy)" to "Homocysteine (Hcy)",
        "血钙(Ca)" to "Serum Calcium (Ca)",
        "甲胎蛋白(AFP)" to "AFP",
        "癌胚抗原(CEA)" to "CEA",
        "糖类抗原125(CA125)" to "CA125",
        "糖类抗原19-9(CA19-9)" to "CA19-9",
        "总前列腺特异抗原(TPSA)" to "Total PSA (TPSA)",
        "尿比重(SG)" to "Urine Specific Gravity (SG)",
        "尿pH值" to "Urine pH"
    )
    return map[raw] ?: raw
}

fun displayReminderCategory(raw: String, isZh: Boolean): String {
    if (isZh) return raw
    return when (raw) {
        "复诊" -> "Follow-up"
        "体检" -> "Checkup"
        "疫苗" -> "Vaccine"
        "洗牙/看牙" -> "Dental"
        "复查视力" -> "Vision"
        else -> raw
    }
}

fun displayDentalCategory(raw: String, isZh: Boolean): String {
    if (isZh) return raw
    return when (raw) {
        "洗牙" -> "Cleaning"
        "涂氟" -> "Fluoride"
        "补牙" -> "Filling"
        "正畸" -> "Orthodontics"
        "拔牙" -> "Extraction"
        "常规检查" -> "Checkup"
        else -> raw
    }
}
