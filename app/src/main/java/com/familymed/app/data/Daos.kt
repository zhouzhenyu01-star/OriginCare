package com.familymed.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyMemberDao {
    @Query("SELECT * FROM family_members ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<FamilyMember>>

    @Query("SELECT * FROM family_members ORDER BY createdAt ASC")
    suspend fun getAllSnapshot(): List<FamilyMember>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(member: FamilyMember): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(members: List<FamilyMember>)

    @Update
    suspend fun update(member: FamilyMember)

    @Delete
    suspend fun delete(member: FamilyMember)

    @Query("DELETE FROM family_members")
    suspend fun deleteAll()
}

@Dao
interface MedicalVisitDao {
    @Query("SELECT * FROM medical_visits WHERE memberId = :memberId ORDER BY visitDate DESC, id DESC")
    fun observeByMember(memberId: Long): Flow<List<MedicalVisit>>

    @Query("SELECT * FROM medical_visits ORDER BY visitDate DESC, id DESC")
    fun observeAll(): Flow<List<MedicalVisit>>

    @Query("SELECT * FROM medical_visits ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<MedicalVisit>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(visit: MedicalVisit): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(visits: List<MedicalVisit>)

    @Update
    suspend fun update(visit: MedicalVisit)

    @Delete
    suspend fun delete(visit: MedicalVisit)

    @Query("DELETE FROM medical_visits")
    suspend fun deleteAll()
}

@Dao
interface ReportAttachmentDao {
    @Query("SELECT * FROM report_attachments WHERE visitId = :visitId ORDER BY pageOrder ASC, createdAt ASC")
    fun observeByVisit(visitId: Long): Flow<List<ReportAttachment>>

    @Query("SELECT * FROM report_attachments ORDER BY pageOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<ReportAttachment>>

    @Query("SELECT * FROM report_attachments ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<ReportAttachment>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(attachment: ReportAttachment): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(attachments: List<ReportAttachment>)

    @Update
    suspend fun update(attachment: ReportAttachment)

    @Delete
    suspend fun delete(attachment: ReportAttachment)

    @Query("DELETE FROM report_attachments")
    suspend fun deleteAll()
}

@Dao
interface LabIndicatorDao {
    @Query("SELECT * FROM lab_indicators WHERE memberId = :memberId ORDER BY recordedDate ASC, id ASC")
    fun observeByMember(memberId: Long): Flow<List<LabIndicator>>

    @Query("SELECT * FROM lab_indicators ORDER BY recordedDate ASC, id ASC")
    fun observeAll(): Flow<List<LabIndicator>>

    @Query("SELECT * FROM lab_indicators ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<LabIndicator>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(indicator: LabIndicator): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(indicators: List<LabIndicator>)

    @Update
    suspend fun update(indicator: LabIndicator)

    @Delete
    suspend fun delete(indicator: LabIndicator)

    @Query("DELETE FROM lab_indicators")
    suspend fun deleteAll()
}

@Dao
interface ChildGrowthDao {
    @Query("SELECT * FROM child_growth_records WHERE memberId = :memberId ORDER BY recordedDate ASC, id ASC")
    fun observeByMember(memberId: Long): Flow<List<ChildGrowthRecord>>

    @Query("SELECT * FROM child_growth_records ORDER BY recordedDate ASC, id ASC")
    fun observeAll(): Flow<List<ChildGrowthRecord>>

    @Query("SELECT * FROM child_growth_records ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<ChildGrowthRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: ChildGrowthRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<ChildGrowthRecord>)

    @Delete
    suspend fun delete(record: ChildGrowthRecord)

    @Query("DELETE FROM child_growth_records")
    suspend fun deleteAll()
}

@Dao
interface HealthReminderDao {
    @Query("SELECT * FROM health_reminders WHERE memberId = :memberId ORDER BY isCompleted ASC, remindAtMillis ASC")
    fun observeByMember(memberId: Long): Flow<List<HealthReminder>>

    @Query("SELECT * FROM health_reminders ORDER BY isCompleted ASC, remindAtMillis ASC")
    fun observeAll(): Flow<List<HealthReminder>>

    @Query("SELECT * FROM health_reminders ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<HealthReminder>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: HealthReminder): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reminders: List<HealthReminder>)

    @Update
    suspend fun update(reminder: HealthReminder)

    @Delete
    suspend fun delete(reminder: HealthReminder)

    @Query("DELETE FROM health_reminders")
    suspend fun deleteAll()
}

@Dao
interface VisionRecordDao {
    @Query("SELECT * FROM vision_records WHERE memberId = :memberId ORDER BY recordedDate ASC, id ASC")
    fun observeByMember(memberId: Long): Flow<List<VisionRecord>>

    @Query("SELECT * FROM vision_records ORDER BY recordedDate ASC, id ASC")
    fun observeAll(): Flow<List<VisionRecord>>

    @Query("SELECT * FROM vision_records ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<VisionRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: VisionRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<VisionRecord>)

    @Delete
    suspend fun delete(record: VisionRecord)

    @Query("DELETE FROM vision_records")
    suspend fun deleteAll()
}

@Dao
interface DentalRecordDao {
    @Query("SELECT * FROM dental_records WHERE memberId = :memberId ORDER BY recordedDate DESC, id DESC")
    fun observeByMember(memberId: Long): Flow<List<DentalRecord>>

    @Query("SELECT * FROM dental_records ORDER BY recordedDate DESC, id DESC")
    fun observeAll(): Flow<List<DentalRecord>>

    @Query("SELECT * FROM dental_records ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<DentalRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: DentalRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<DentalRecord>)

    @Delete
    suspend fun delete(record: DentalRecord)

    @Query("DELETE FROM dental_records")
    suspend fun deleteAll()
}
