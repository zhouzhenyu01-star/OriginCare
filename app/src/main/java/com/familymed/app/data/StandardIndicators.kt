package com.familymed.app.data

data class StandardIndicatorDef(
    val canonicalName: String,
    val category: String,
    val defaultUnit: String,
    val defaultRefLow: Double?,
    val defaultRefHigh: Double?,
    val aliases: List<String> = emptyList()
)

data class IndicatorMatchResult(
    val canonicalName: String,
    val isStandard: Boolean,
    val definition: StandardIndicatorDef? = null
)

object StandardIndicators {
    val ALL: List<StandardIndicatorDef> = listOf(
        // 体格与基础生命体征
        StandardIndicatorDef("身高", "体格", "cm", null, null, listOf("身长", "身长/身高", "height")),
        StandardIndicatorDef("体重", "体格", "kg", null, null, listOf("weight")),
        StandardIndicatorDef("体重指数(BMI)", "体格", "kg/m²", 18.5, 23.9, listOf("体重指数", "体重指数BMI", "BMI", "体质指数", "身体质量指数", "体质指数BMI")),
        StandardIndicatorDef("收缩压", "体格", "mmHg", 90.0, 139.0, listOf("高压", "SBP", "血压收缩压", "收缩压SBP")),
        StandardIndicatorDef("舒张压", "体格", "mmHg", 60.0, 89.0, listOf("低压", "DBP", "血压舒张压", "舒张压DBP")),
        StandardIndicatorDef("静息心率", "体格", "次/分", 60.0, 100.0, listOf("心率", "脉搏", "HR", "窦性心率")),
        StandardIndicatorDef("腰围", "体格", "cm", null, null, listOf("腹围")),

        // 血常规
        StandardIndicatorDef("白细胞(WBC)", "血常规", "10^9/L", 3.5, 9.5, listOf("白细胞", "白细胞计数", "白细胞总数", "WBC", "白细胞计数WBC")),
        StandardIndicatorDef("红细胞(RBC)", "血常规", "10^12/L", 4.3, 5.8, listOf("红细胞", "红细胞计数", "RBC", "红细胞计数RBC")),
        StandardIndicatorDef("血红蛋白(Hb)", "血常规", "g/L", 120.0, 160.0, listOf("血红蛋白", "血红蛋白浓度", "HB", "HGB", "血红蛋白HGB")),
        StandardIndicatorDef("血小板(PLT)", "血常规", "10^9/L", 125.0, 350.0, listOf("血小板", "血小板计数", "PLT", "血小板计数PLT")),
        StandardIndicatorDef("中性粒细胞百分比(NEUT%)", "血常规", "%", 40.0, 75.0, listOf("中性粒细胞百分比", "中性粒细胞比率", "中性粒细胞比值", "NEUT%", "NEU%")),
        StandardIndicatorDef("中性粒细胞绝对值(NEUT#)", "血常规", "10^9/L", 1.8, 6.3, listOf("中性粒细胞绝对值", "中性粒细胞计数", "NEUT#", "NEU#", "ANC")),
        StandardIndicatorDef("淋巴细胞百分比(LYM%)", "血常规", "%", 20.0, 50.0, listOf("淋巴细胞百分比", "淋巴细胞比率", "淋巴细胞比值", "LYM%", "LYMPH%")),
        StandardIndicatorDef("淋巴细胞绝对值(LYM#)", "血常规", "10^9/L", 1.1, 3.2, listOf("淋巴细胞绝对值", "淋巴细胞计数", "LYM#", "LYMPH#")),
        StandardIndicatorDef("单核细胞百分比(MONO%)", "血常规", "%", 3.0, 10.0, listOf("单核细胞百分比", "单核细胞比率", "MONO%", "MON%")),
        StandardIndicatorDef("单核细胞绝对值(MONO#)", "血常规", "10^9/L", 0.1, 0.6, listOf("单核细胞绝对值", "单核细胞计数", "MONO#", "MON#")),
        StandardIndicatorDef("嗜酸性粒细胞百分比(EOS%)", "血常规", "%", 0.4, 8.0, listOf("嗜酸性粒细胞百分比", "嗜酸性粒细胞比率", "EOS%")),
        StandardIndicatorDef("红细胞压积(HCT)", "血常规", "%", 40.0, 50.0, listOf("红细胞压积", "红细胞比容", "血细胞比容", "HCT")),
        StandardIndicatorDef("平均红细胞体积(MCV)", "血常规", "fL", 82.0, 100.0, listOf("平均红细胞体积", "MCV")),

        // 血糖与代谢
        StandardIndicatorDef("空腹血糖(GLU)", "血糖", "mmol/L", 3.9, 6.1, listOf("空腹血糖", "血糖", "葡萄糖", "空腹葡萄糖", "GLU", "FBG", "FPG", "血清葡萄糖")),
        StandardIndicatorDef("糖化血红蛋白(HbA1c)", "血糖", "%", 4.0, 6.0, listOf("糖化血红蛋白", "HbA1c", "GHb")),
        StandardIndicatorDef("餐后2小时血糖", "血糖", "mmol/L", 3.9, 7.8, listOf("餐后血糖", "餐后2h血糖", "2hPG", "PBG")),

        // 血脂
        StandardIndicatorDef("总胆固醇(TC)", "血脂", "mmol/L", 2.8, 5.2, listOf("总胆固醇", "胆固醇", "血清总胆固醇", "TC", "CHOL")),
        StandardIndicatorDef("甘油三酯(TG)", "血脂", "mmol/L", 0.4, 1.7, listOf("甘油三酯", "三酰甘油", "血清甘油三酯", "TG")),
        StandardIndicatorDef("高密度脂蛋白(HDL-C)", "血脂", "mmol/L", 1.04, 2.2, listOf("高密度脂蛋白", "高密度脂蛋白胆固醇", "HDL", "HDL-C", "HDLC")),
        StandardIndicatorDef("低密度脂蛋白(LDL-C)", "血脂", "mmol/L", 0.0, 3.37, listOf("低密度脂蛋白", "低密度脂蛋白胆固醇", "LDL", "LDL-C", "LDLC")),

        // 肝功能
        StandardIndicatorDef("谷丙转氨酶(ALT)", "肝功", "U/L", 0.0, 40.0, listOf("谷丙转氨酶", "丙氨酸氨基转移酶", "丙氨酸转氨酶", "ALT", "GPT")),
        StandardIndicatorDef("谷草转氨酶(AST)", "肝功", "U/L", 0.0, 40.0, listOf("谷草转氨酶", "天门冬氨酸氨基转移酶", "门冬氨酸氨基转移酶", "AST", "GOT")),
        StandardIndicatorDef("谷氨酰转肽酶(GGT)", "肝功", "U/L", 0.0, 50.0, listOf("谷氨酰转肽酶", "γ-谷氨酰转移酶", "谷氨酰转移酶", "GGT", "γ-GT")),
        StandardIndicatorDef("碱性磷酸酶(ALP)", "肝功", "U/L", 40.0, 150.0, listOf("碱性磷酸酶", "ALP", "AKP")),
        StandardIndicatorDef("总胆红素(TBIL)", "肝功", "μmol/L", 3.4, 20.5, listOf("总胆红素", "血清总胆红素", "TBIL", "TB")),
        StandardIndicatorDef("直接胆红素(DBIL)", "肝功", "μmol/L", 0.0, 6.8, listOf("直接胆红素", "结合胆红素", "DBIL", "DB")),
        StandardIndicatorDef("间接胆红素(IBIL)", "肝功", "μmol/L", 1.7, 13.7, listOf("间接胆红素", "非结合胆红素", "IBIL", "IB")),
        StandardIndicatorDef("总蛋白(TP)", "肝功", "g/L", 65.0, 85.0, listOf("总蛋白", "血清总蛋白", "TP")),
        StandardIndicatorDef("白蛋白(ALB)", "肝功", "g/L", 40.0, 55.0, listOf("白蛋白", "血清白蛋白", "ALB")),
        StandardIndicatorDef("球蛋白(GLB)", "肝功", "g/L", 20.0, 40.0, listOf("球蛋白", "GLB")),

        // 肾功能与尿酸
        StandardIndicatorDef("尿酸(UA)", "肾功", "μmol/L", 208.0, 428.0, listOf("尿酸", "血尿酸", "血清尿酸", "UA")),
        StandardIndicatorDef("肌酐(Cr)", "肾功", "μmol/L", 57.0, 111.0, listOf("肌酐", "血肌酐", "血清肌酐", "Cr", "CREA", "SCr")),
        StandardIndicatorDef("尿素氮(BUN)", "肾功", "mmol/L", 3.1, 8.0, listOf("尿素", "尿素氮", "血尿素", "血尿素氮", "BUN", "UREA")),
        StandardIndicatorDef("肾小球滤过率(eGFR)", "肾功", "mL/min", 90.0, null, listOf("肾小球滤过率", "估算肾小球滤过率", "eGFR", "GFR")),
        StandardIndicatorDef("胱抑素C(Cys-C)", "肾功", "mg/L", 0.51, 1.09, listOf("胱抑素C", "血清胱抑素C", "Cys-C", "CysC")),

        // 甲状腺功能
        StandardIndicatorDef("促甲状腺激素(TSH)", "甲功", "mIU/L", 0.27, 4.2, listOf("促甲状腺激素", "超敏促甲状腺激素", "TSH")),
        StandardIndicatorDef("游离三碘甲状腺原氨酸(FT3)", "甲功", "pmol/L", 3.1, 6.8, listOf("游离三碘甲状腺原氨酸", "游离T3", "FT3")),
        StandardIndicatorDef("游离甲状腺素(FT4)", "甲功", "pmol/L", 12.0, 22.0, listOf("游离甲状腺素", "游离T4", "FT4")),
        StandardIndicatorDef("总三碘甲状腺原氨酸(TT3)", "甲功", "nmol/L", 1.3, 3.1, listOf("总三碘甲状腺原氨酸", "总T3", "TT3", "T3")),
        StandardIndicatorDef("总甲状腺素(TT4)", "甲功", "nmol/L", 66.0, 181.0, listOf("总甲状腺素", "总T4", "TT4", "T4")),

        // 炎症、免疫与营养
        StandardIndicatorDef("超敏C反应蛋白(CRP)", "炎症营养", "mg/L", 0.0, 10.0, listOf("CRP", "C反应蛋白", "超敏C反应蛋白", "hs-CRP", "CRP超敏C反应蛋白", "全程C反应蛋白")),
        StandardIndicatorDef("血清铁蛋白", "炎症营养", "ng/mL", 15.0, 150.0, listOf("铁蛋白", "SF", "FER")),
        StandardIndicatorDef("维生素D(25-OH-D)", "炎症营养", "ng/mL", 30.0, 100.0, listOf("维生素D", "25羟维生素D", "25-羟基维生素D", "25-OH-D", "VitD")),
        StandardIndicatorDef("同型半胱氨酸(Hcy)", "炎症营养", "μmol/L", 0.0, 15.0, listOf("同型半胱氨酸", "血同型半胱氨酸", "Hcy", "HCY")),
        StandardIndicatorDef("血钙(Ca)", "炎症营养", "mmol/L", 2.11, 2.52, listOf("钙", "血清钙", "血钙", "Ca")),

        // 肿瘤标志物
        StandardIndicatorDef("甲胎蛋白(AFP)", "肿瘤标志物", "ng/mL", 0.0, 7.0, listOf("甲胎蛋白", "AFP")),
        StandardIndicatorDef("癌胚抗原(CEA)", "肿瘤标志物", "ng/mL", 0.0, 5.0, listOf("癌胚抗原", "CEA")),
        StandardIndicatorDef("糖类抗原125(CA125)", "肿瘤标志物", "U/mL", 0.0, 35.0, listOf("糖类抗原125", "CA125", "CA-125")),
        StandardIndicatorDef("糖类抗原19-9(CA19-9)", "肿瘤标志物", "U/mL", 0.0, 37.0, listOf("糖类抗原19-9", "糖类抗原199", "CA19-9", "CA199")),
        StandardIndicatorDef("总前列腺特异抗原(TPSA)", "肿瘤标志物", "ng/mL", 0.0, 4.0, listOf("总前列腺特异抗原", "前列腺特异抗原", "TPSA", "PSA")),

        // 尿常规
        StandardIndicatorDef("尿比重(SG)", "尿常规", "", 1.005, 1.030, listOf("尿比重", "SG")),
        StandardIndicatorDef("尿pH值", "尿常规", "", 4.5, 8.0, listOf("尿酸碱度", "尿PH", "pH", "PH值"))
    )

    private val normalizedLookup: Map<String, StandardIndicatorDef> by lazy {
        val map = LinkedHashMap<String, StandardIndicatorDef>()
        ALL.forEach { def ->
            map[normalizeKey(def.canonicalName)] = def
            // Also index the Chinese part before '(' and the English abbr inside '(' ')'
            val beforeParen = def.canonicalName.substringBefore('(').trim()
            if (beforeParen.isNotEmpty()) {
                map.putIfAbsent(normalizeKey(beforeParen), def)
            }
            val inParen = def.canonicalName.substringAfter('(', "").substringBefore(')', "").trim()
            if (inParen.length >= 2) {
                map.putIfAbsent(normalizeKey(inParen), def)
            }
            def.aliases.forEach { alias ->
                map[normalizeKey(alias)] = def
            }
        }
        map
    }

    /**
     * Strips spaces, Chinese/English parentheses, hyphens, underscores and lowercases
     * so "体重指数(BMI)", "体重指数BMI", "体重指数（bmi）" all map to the exact same key.
     */
    fun normalizeKey(raw: String): String {
        return raw.trim()
            .lowercase()
            .replace("（", "")
            .replace("）", "")
            .replace("(", "")
            .replace(")", "")
            .replace("[", "")
            .replace("]", "")
            .replace("【", "")
            .replace("】", "")
            .replace(" ", "")
            .replace("　", "")
            .replace("-", "")
            .replace("_", "")
            .replace("/", "")
            .replace("·", "")
    }

    fun match(rawName: String): IndicatorMatchResult {
        val cleaned = rawName.trim()
        if (cleaned.isEmpty()) return IndicatorMatchResult("", isStandard = false)

        // 1. Direct normalized key match (handles exact name, alias, missing/extra parens)
        val key = normalizeKey(cleaned)
        normalizedLookup[key]?.let {
            return IndicatorMatchResult(it.canonicalName, isStandard = true, definition = it)
        }

        // 2. Match Chinese prefix before parentheses or English code inside parentheses
        val prefix = cleaned.substringBefore('(').substringBefore('（').trim()
        if (prefix.isNotEmpty()) {
            normalizedLookup[normalizeKey(prefix)]?.let {
                return IndicatorMatchResult(it.canonicalName, isStandard = true, definition = it)
            }
        }
        val paren = cleaned.substringAfter('(', "").substringBefore(')', "").ifBlank {
            cleaned.substringAfter('（', "").substringBefore('）', "")
        }.trim()
        if (paren.length >= 2) {
            normalizedLookup[normalizeKey(paren)]?.let {
                return IndicatorMatchResult(it.canonicalName, isStandard = true, definition = it)
            }
        }

        return IndicatorMatchResult(cleaned, isStandard = false, definition = null)
    }

    /**
     * Compact list of canonical names injected into AI prompts so the model fills
     * the fixed table instead of inventing arbitrary names.
     */
    fun promptCanonicalList(): String = ALL.joinToString("、") { it.canonicalName }
}
