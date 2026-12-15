package com.familymed.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FamilyMember::class,
        MedicalVisit::class,
        ReportAttachment::class,
        LabIndicator::class,
        ChildGrowthRecord::class,
        HealthReminder::class,
        VisionRecord::class,
        DentalRecord::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun memberDao(): FamilyMemberDao
    abstract fun visitDao(): MedicalVisitDao
    abstract fun attachmentDao(): ReportAttachmentDao
    abstract fun indicatorDao(): LabIndicatorDao
    abstract fun childGrowthDao(): ChildGrowthDao
    abstract fun reminderDao(): HealthReminderDao
    abstract fun visionDao(): VisionRecordDao
    abstract fun dentalDao(): DentalRecordDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE family_members ADD COLUMN birthDate INTEGER")
                db.execSQL("ALTER TABLE medical_visits ADD COLUMN category TEXT NOT NULL DEFAULT '门诊'")
                db.execSQL("ALTER TABLE medical_visits ADD COLUMN dischargeDate INTEGER")
                db.execSQL("ALTER TABLE medical_visits ADD COLUMN summaryText TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_medical_visits_category ON medical_visits(category)")
                db.execSQL("ALTER TABLE report_attachments ADD COLUMN pageOrder INTEGER NOT NULL DEFAULT 1")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS child_growth_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        memberId INTEGER NOT NULL,
                        visitId INTEGER,
                        recordedDate INTEGER NOT NULL,
                        heightCm REAL,
                        weightKg REAL,
                        headCircCm REAL,
                        milestoneNotes TEXT NOT NULL DEFAULT '',
                        feedingNotes TEXT NOT NULL DEFAULT '',
                        FOREIGN KEY(memberId) REFERENCES family_members(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_child_growth_records_memberId ON child_growth_records(memberId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_child_growth_records_recordedDate ON child_growth_records(recordedDate)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE family_members ADD COLUMN enableChildGrowth INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE family_members ADD COLUMN enableVision INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE family_members ADD COLUMN enableDental INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS health_reminders (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        memberId INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL DEFAULT '复诊',
                        remindAtMillis INTEGER NOT NULL,
                        notes TEXT NOT NULL DEFAULT '',
                        isCompleted INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(memberId) REFERENCES family_members(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_health_reminders_memberId ON health_reminders(memberId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_health_reminders_remindAtMillis ON health_reminders(remindAtMillis)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS vision_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        memberId INTEGER NOT NULL,
                        recordedDate INTEGER NOT NULL,
                        leftSphere REAL,
                        rightSphere REAL,
                        leftCylinder REAL,
                        rightCylinder REAL,
                        leftAxialLength REAL,
                        rightAxialLength REAL,
                        pupillaryDistance REAL,
                        notes TEXT NOT NULL DEFAULT '',
                        FOREIGN KEY(memberId) REFERENCES family_members(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_vision_records_memberId ON vision_records(memberId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_vision_records_recordedDate ON vision_records(recordedDate)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS dental_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        memberId INTEGER NOT NULL,
                        recordedDate INTEGER NOT NULL,
                        category TEXT NOT NULL DEFAULT '常规检查',
                        toothPosition TEXT NOT NULL DEFAULT '',
                        clinic TEXT NOT NULL DEFAULT '',
                        notes TEXT NOT NULL DEFAULT '',
                        FOREIGN KEY(memberId) REFERENCES family_members(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_dental_records_memberId ON dental_records(memberId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_dental_records_recordedDate ON dental_records(recordedDate)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE family_members ADD COLUMN avatarKey TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "family_med.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
