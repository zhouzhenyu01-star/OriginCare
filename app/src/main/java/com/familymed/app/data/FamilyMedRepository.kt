package com.familymed.app.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class FamilyMedRepository(private val db: AppDatabase) {
    val members: Flow<List<FamilyMember>> = db.memberDao().observeAll()
    val allVisits: Flow<List<MedicalVisit>> = db.visitDao().observeAll()
    val allAttachments: Flow<List<ReportAttachment>> = db.attachmentDao().observeAll()
    val allIndicators: Flow<List<LabIndicator>> = db.indicatorDao().observeAll()
    val allChildGrowth: Flow<List<ChildGrowthRecord>> = db.childGrowthDao().observeAll()
    val allReminders: Flow<List<HealthReminder>> = db.reminderDao().observeAll()

    fun visitsByMember(memberId: Long): Flow<List<MedicalVisit>> =
        db.visitDao().observeByMember(memberId)

    fun attachmentsByVisit(visitId: Long): Flow<List<ReportAttachment>> =
        db.attachmentDao().observeByVisit(visitId)

    fun indicatorsByMember(memberId: Long): Flow<List<LabIndicator>> =
        db.indicatorDao().observeByMember(memberId)

    fun childGrowthByMember(memberId: Long): Flow<List<ChildGrowthRecord>> =
        db.childGrowthDao().observeByMember(memberId)

    fun remindersByMember(memberId: Long): Flow<List<HealthReminder>> =
        db.reminderDao().observeByMember(memberId)

    fun visionByMember(memberId: Long): Flow<List<VisionRecord>> =
        db.visionDao().observeByMember(memberId)

    fun dentalByMember(memberId: Long): Flow<List<DentalRecord>> =
        db.dentalDao().observeByMember(memberId)

    suspend fun addMember(member: FamilyMember): Long = db.memberDao().insert(member)
    suspend fun updateMember(member: FamilyMember) = db.memberDao().update(member)
    suspend fun deleteMember(member: FamilyMember) = db.memberDao().delete(member)

    suspend fun addVisit(visit: MedicalVisit): Long = db.visitDao().insert(visit)
    suspend fun updateVisit(visit: MedicalVisit) = db.visitDao().update(visit)
    suspend fun deleteVisit(visit: MedicalVisit) = db.visitDao().delete(visit)

    suspend fun addAttachment(attachment: ReportAttachment): Long = db.attachmentDao().insert(attachment)
    suspend fun updateAttachment(attachment: ReportAttachment) = db.attachmentDao().update(attachment)
    suspend fun deleteAttachment(attachment: ReportAttachment) = db.attachmentDao().delete(attachment)

    suspend fun addIndicator(indicator: LabIndicator): Long = db.indicatorDao().insert(indicator)
    suspend fun updateIndicator(indicator: LabIndicator) = db.indicatorDao().update(indicator)
    suspend fun deleteIndicator(indicator: LabIndicator) = db.indicatorDao().delete(indicator)

    suspend fun addChildGrowth(record: ChildGrowthRecord): Long = db.childGrowthDao().insert(record)
    suspend fun deleteChildGrowth(record: ChildGrowthRecord) = db.childGrowthDao().delete(record)

    suspend fun addReminder(reminder: HealthReminder): Long = db.reminderDao().insert(reminder)
    suspend fun updateReminder(reminder: HealthReminder) = db.reminderDao().update(reminder)
    suspend fun deleteReminder(reminder: HealthReminder) = db.reminderDao().delete(reminder)

    suspend fun addVisionRecord(record: VisionRecord): Long = db.visionDao().insert(record)
    suspend fun deleteVisionRecord(record: VisionRecord) = db.visionDao().delete(record)

    suspend fun addDentalRecord(record: DentalRecord): Long = db.dentalDao().insert(record)
    suspend fun deleteDentalRecord(record: DentalRecord) = db.dentalDao().delete(record)

    suspend fun exportSnapshot(): BackupPayload {
        return BackupPayload(
            version = 3,
            exportedAt = System.currentTimeMillis(),
            members = db.memberDao().getAllSnapshot(),
            visits = db.visitDao().getAllSnapshot(),
            attachments = db.attachmentDao().getAllSnapshot(),
            indicators = db.indicatorDao().getAllSnapshot(),
            childGrowthRecords = db.childGrowthDao().getAllSnapshot(),
            reminders = db.reminderDao().getAllSnapshot(),
            visionRecords = db.visionDao().getAllSnapshot(),
            dentalRecords = db.dentalDao().getAllSnapshot()
        )
    }

    suspend fun replaceAllFromSnapshot(payload: BackupPayload) {
        db.withTransaction {
            db.dentalDao().deleteAll()
            db.visionDao().deleteAll()
            db.reminderDao().deleteAll()
            db.childGrowthDao().deleteAll()
            db.indicatorDao().deleteAll()
            db.attachmentDao().deleteAll()
            db.visitDao().deleteAll()
            db.memberDao().deleteAll()

            val growthMemberIds = payload.childGrowthRecords.map { it.memberId }.toSet()
            val normalizedMembers = payload.members.map { m ->
                @Suppress("USELESS_ELVIS")
                val safeAvatar = m.avatarKey ?: ""
                if (payload.version < 3) {
                    m.copy(
                        enableChildGrowth = m.id in growthMemberIds,
                        avatarKey = safeAvatar
                    )
                } else {
                    m.copy(avatarKey = safeAvatar)
                }
            }

            db.memberDao().insertAll(normalizedMembers)
            db.visitDao().insertAll(payload.visits)
            db.attachmentDao().insertAll(payload.attachments)
            db.indicatorDao().insertAll(payload.indicators)
            db.childGrowthDao().insertAll(payload.childGrowthRecords)
            payload.reminders?.let { if (it.isNotEmpty()) db.reminderDao().insertAll(it) }
            payload.visionRecords?.let { if (it.isNotEmpty()) db.visionDao().insertAll(it) }
            payload.dentalRecords?.let { if (it.isNotEmpty()) db.dentalDao().insertAll(it) }
        }
    }
}

data class BackupPayload(
    val version: Int = 3,
    val exportedAt: Long = System.currentTimeMillis(),
    val members: List<FamilyMember> = emptyList(),
    val visits: List<MedicalVisit> = emptyList(),
    val attachments: List<ReportAttachment> = emptyList(),
    val indicators: List<LabIndicator> = emptyList(),
    val childGrowthRecords: List<ChildGrowthRecord> = emptyList(),
    val reminders: List<HealthReminder>? = null,
    val visionRecords: List<VisionRecord>? = null,
    val dentalRecords: List<DentalRecord>? = null
)
