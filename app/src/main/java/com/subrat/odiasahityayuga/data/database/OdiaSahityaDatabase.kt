package com.subrat.odiasahityayuga.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.subrat.odiasahityayuga.data.dao.*
import com.subrat.odiasahityayuga.data.entities.*

@Database(
    entities = [
        LiteraryPeriodEntity::class,
        WriterEntity::class,
        LiteraryWorkEntity::class,
        OriginalTextSectionEntity::class,
        DictionaryWordEntity::class,
        GrammarChapterEntity::class,
        LiteraryTheoryEntity::class,
        LiteraryAwardEntity::class,
        AwardRecipientEntity::class,
        SyllabusEntity::class,
        QuestionEntity::class,
        ExaminationResultEntity::class,
        BookmarkEntity::class,
        HighlightEntity::class,
        PersonalNoteEntity::class,
        ReadingHistoryEntity::class,
        StudyGoalEntity::class,
        ReferenceSourceEntity::class,
        ContentVersionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class OdiaSahityaDatabase : RoomDatabase() {

    abstract fun literaryPeriodDao(): LiteraryPeriodDao
    abstract fun writerDao(): WriterDao
    abstract fun literaryWorkDao(): LiteraryWorkDao
    abstract fun originalTextDao(): OriginalTextDao
    abstract fun dictionaryDao(): DictionaryDao
    abstract fun grammarDao(): GrammarDao
    abstract fun theoryDao(): TheoryDao
    abstract fun awardDao(): AwardDao
    abstract fun syllabusDao(): SyllabusDao
    abstract fun questionDao(): QuestionDao
    abstract fun userStudyDao(): UserStudyDao

    companion object {
        const val DB_NAME = "odia_sahitya_yuga.db"

        /**
         * Preserves all user-created tables (notes, bookmarks, highlights, history, results, goals)
         * across future schema upgrades.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE content_versions ADD COLUMN notes TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        @Volatile
        private var INSTANCE: OdiaSahityaDatabase? = null

        fun getInstance(context: Context): OdiaSahityaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OdiaSahityaDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
