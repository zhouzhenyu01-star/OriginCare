package com.familymed.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object VisitCategories {
    const val OUTPATIENT = "门诊"
    const val INPATIENT = "住院"
    const val ANNUAL_CHECKUP = "年度体检"
    const val CHILD_HEALTH = "儿童保健"
    const val VACCINATION = "预防接种"

    val ALL = listOf(OUTPATIENT, INPATIENT, ANNUAL_CHECKUP, CHILD_HEALTH, VACCINATION)
}

@Entity(tableName = "family_members")
data class FamilyMember(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val relation: String = "本人",
    val gender: String = "未知",
    val birthYear: Int? = null,
    val birthDate: Long? = null,
    val bloodType: String = "未知",
    val allergies: String = "",
    val chronicConditions: String = "",
    val enableChildGrowth: Boolean = true,
    val enableVision: Boolean = false,
    val enableDental: Boolean = false,
    val avatarKey: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "medical_visits",
    foreignKeys = [
        ForeignKey(
            entity = FamilyMember::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("memberId"), Index("visitDate"), Index("category")]
)
data class MedicalVisit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val category: String = VisitCategories.OUTPATIENT,
    val visitDate: Long = System.currentTimeMillis(),
    val dischargeDate: Long? = null,
    val hospital: String,
    val department: String = "",
    val doctorName: String = "",
    val diagnosis: String = "",
    val medications: String = "",
    val summaryText: String = "",
    val cost: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "report_attachments",
    foreignKeys = [
        ForeignKey(
            entity = MedicalVisit::class,
            parentColumns = ["id"],
            childColumns = ["visitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("visitId"), Index("memberId")]
)
data class ReportAttachment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val visitId: Long,
    val memberId: Long,
    val title: String,
    val fileName: String,
    val mimeType: String = "image/jpeg",
    val isPerspectiveCorrected: Boolean = false,
    val ocrText: String = "",
    val pageOrder: Int = 1,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "lab_indicators",
    foreignKeys = [
        ForeignKey(
            entity = FamilyMember::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("memberId"), Index("indicatorName"), Index("recordedDate")]
)
data class LabIndicator(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val visitId: Long? = null,
    val indicatorName: String,
    val value: Double,
    val unit: String = "",
    val refLow: Double? = null,
    val refHigh: Double? = null,
    val recordedDate: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(
    tableName = "child_growth_records",
    foreignKeys = [
        ForeignKey(
            entity = FamilyMember::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("memberId"), Index("recordedDate")]
)
data class ChildGrowthRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val visitId: Long? = null,
    val recordedDate: Long = System.currentTimeMillis(),
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val headCircCm: Double? = null,
    val milestoneNotes: String = "",
    val feedingNotes: String = ""
)

object ReminderCategories {
    const val FOLLOW_UP = "复诊"
    const val CHECKUP = "体检"
    const val VACCINE = "疫苗"
    const val DENTAL = "洗牙/看牙"
    const val VISION = "复查视力"
    val ALL = listOf(FOLLOW_UP, CHECKUP, VACCINE, DENTAL, VISION)
}

@Entity(
    tableName = "health_reminders",
    foreignKeys = [
        ForeignKey(
            entity = FamilyMember::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("memberId"), Index("remindAtMillis")]
)
data class HealthReminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val title: String,
    val category: String = ReminderCategories.FOLLOW_UP,
    val remindAtMillis: Long,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "vision_records",
    foreignKeys = [
        ForeignKey(
            entity = FamilyMember::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("memberId"), Index("recordedDate")]
)
data class VisionRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val recordedDate: Long = System.currentTimeMillis(),
    val leftSphere: Double? = null,      // 左眼球镜/近视度数，如 -2.25
    val rightSphere: Double? = null,     // 右眼球镜/近视度数
    val leftCylinder: Double? = null,    // 左眼散光
    val rightCylinder: Double? = null,   // 右眼散光
    val leftAxialLength: Double? = null, // 左眼眼轴 (mm)
    val rightAxialLength: Double? = null,// 右眼眼轴 (mm)
    val pupillaryDistance: Double? = null,// 瞳距 (mm)
    val notes: String = ""
)

object DentalCategories {
    val ALL = listOf("洗牙", "涂氟", "补牙", "正畸", "拔牙", "常规检查")
}

@Entity(
    tableName = "dental_records",
    foreignKeys = [
        ForeignKey(
            entity = FamilyMember::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("memberId"), Index("recordedDate")]
)
data class DentalRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val recordedDate: Long = System.currentTimeMillis(),
    val category: String = "常规检查",
    val toothPosition: String = "",
    val clinic: String = "",
    val notes: String = ""
)
