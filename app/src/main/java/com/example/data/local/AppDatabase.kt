package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        BibleReadingEntity::class,
        StudySessionEntity::class,
        JwArticleCacheEntity::class,
        BibleCalendarNoteEntity::class,
        ThemeMaterialProgressEntity::class,
        ThemeMaterialNoteEntity::class,
        ServiceReportDraftEntity::class,
        ServiceLogLocalEntity::class,
        ServiceMonthlyReportLocalEntity::class,
        CustomStudyThemeEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bibleReadingDao(): BibleReadingDao
    abstract fun studySessionDao(): StudySessionDao
    abstract fun bibleCalendarNoteDao(): BibleCalendarNoteDao
    abstract fun themeMaterialProgressDao(): ThemeMaterialProgressDao
    abstract fun themeMaterialNoteDao(): ThemeMaterialNoteDao
    abstract fun serviceReportLocalDao(): ServiceReportLocalDao
    abstract fun customStudyThemeDao(): CustomStudyThemeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bible_calendar_notes` (
                        `noteKey` TEXT NOT NULL,
                        `targetType` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `chapterLabel` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`noteKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bible_calendar_notes_dateIso` ON `bible_calendar_notes` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bible_calendar_notes_targetType` ON `bible_calendar_notes` (`targetType`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `theme_material_progress` (
                        `materialKey` TEXT NOT NULL,
                        `themeId` TEXT NOT NULL,
                        `materialIndex` INTEGER NOT NULL,
                        `materialLabel` TEXT NOT NULL,
                        `isRead` INTEGER NOT NULL,
                        `readAt` INTEGER NOT NULL,
                        PRIMARY KEY(`materialKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_theme_material_progress_themeId` ON `theme_material_progress` (`themeId`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `theme_material_notes` (
                        `materialKey` TEXT NOT NULL,
                        `themeId` TEXT NOT NULL,
                        `themeTitle` TEXT NOT NULL,
                        `materialIndex` INTEGER NOT NULL,
                        `materialLabel` TEXT NOT NULL,
                        `noteContent` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`materialKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_theme_material_notes_themeId` ON `theme_material_notes` (`themeId`)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `service_report_drafts` (
                        `uid` TEXT NOT NULL,
                        `selectedYear` INTEGER NOT NULL,
                        `selectedMonthZero` INTEGER NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `activityTypeName` TEXT NOT NULL,
                        `hours` INTEGER NOT NULL,
                        `minutes` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `isComposerOpen` INTEGER NOT NULL,
                        `hasUserEdits` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`uid`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `service_logs_local` (
                        `id` TEXT NOT NULL,
                        `uid` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `monthKey` TEXT NOT NULL,
                        `yearKey` TEXT NOT NULL,
                        `activityType` TEXT NOT NULL,
                        `minutes` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `syncState` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_service_logs_local_uid` ON `service_logs_local` (`uid`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_service_logs_local_monthKey` ON `service_logs_local` (`monthKey`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `service_monthly_reports_local` (
                        `reportKey` TEXT NOT NULL,
                        `uid` TEXT NOT NULL,
                        `monthKey` TEXT NOT NULL,
                        `bibleStudiesCount` INTEGER NOT NULL,
                        `syncState` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`reportKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_service_monthly_reports_local_uid` ON `service_monthly_reports_local` (`uid`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_service_monthly_reports_local_monthKey` ON `service_monthly_reports_local` (`monthKey`)")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_study_themes` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `themeCategoryName` TEXT NOT NULL,
                        `sectionLabel` TEXT NOT NULL,
                        `groupLabel` TEXT NOT NULL,
                        `materials` TEXT NOT NULL,
                        `referencesText` TEXT NOT NULL,
                        `studyPlan` TEXT NOT NULL,
                        `targetAudience` TEXT NOT NULL,
                        `sourceUrl` TEXT NOT NULL,
                        `extraLinksRaw` TEXT NOT NULL,
                        `estimatedDurationMinutes` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_custom_study_themes_themeCategoryName` ON `custom_study_themes` (`themeCategoryName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_custom_study_themes_targetAudience` ON `custom_study_themes` (`targetAudience`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_custom_study_themes_createdAt` ON `custom_study_themes` (`createdAt`)")
            }
        }

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bible_reading_database"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            scope.launch(Dispatchers.IO) {
                                val database = INSTANCE
                                if (database != null) {
                                    UserSituationPreferences.ensureLaunchAnchorInitialized(context.applicationContext)
                                    database.bibleReadingDao().insertAll(BibleReadingSeedData.initialReadings)
                                    val studyDao = database.studySessionDao()
                                    studyDao.insertAllIgnore(
                                        StudyProgramSeedData.generateSessionsForRange(StudyProgramSeedData.PROFILE_FAMILY)
                                    )
                                    studyDao.insertAllIgnore(
                                        StudyProgramSeedData.generateSessionsForRange(StudyProgramSeedData.PROFILE_PERSONAL)
                                    )
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
