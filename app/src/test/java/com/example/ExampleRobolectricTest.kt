package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.subrat.odiasahityayuga.data.database.OdiaSahityaDatabase
import com.subrat.odiasahityayuga.data.entities.PersonalNoteEntity
import com.subrat.odiasahityayuga.data.importer.ContentImporter
import com.subrat.odiasahityayuga.data.repository.SahityaRepository
import com.subrat.odiasahityayuga.domain.models.InitStatus
import com.subrat.odiasahityayuga.utils.AcademicUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: OdiaSahityaDatabase
    private lateinit var repository: SahityaRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, OdiaSahityaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val importer = ContentImporter(context, db)
        repository = SahityaRepository(db, importer)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appName_isOdiaSahityaYuga() {
        assertEquals("ଓଡ଼ିଆ ସାହିତ୍ୟ ଯୁଗ", context.getString(R.string.app_name))
    }

    @Test
    fun offlineDatabaseInitialization_seedsAllVerifiedAcademicContent() = runBlocking {
        repository.ensureInitialized()
        assertEquals(
            "Expected InitStatus.Ready but got ${repository.initStatus.value}",
            InitStatus.Ready,
            repository.initStatus.value
        )

        val inventory = repository.getContentInventory()
        val totalWriters = inventory.verifiedWriters +
            inventory.partiallyDocumentedWriters +
            inventory.awaitingVerificationWriters

        assertEquals("Expected all 30 literary periods", 30, inventory.totalPeriods)
        assertTrue("Expected at least 27 individual writers, got $totalWriters", totalWriters >= 27)
        assertTrue("Expected at least 10 literary works, got ${inventory.totalWorks}", inventory.totalWorks >= 10)
        assertTrue("Expected at least 50 questions, got ${inventory.totalQuestions}", inventory.totalQuestions >= 50)
        assertTrue("Expected at least 30 dictionary words, got ${inventory.totalDictionaryWords}", inventory.totalDictionaryWords >= 30)

        val radhanath = repository.getWriterById("radhanath_ray")
        assertNotNull(radhanath)
        assertEquals("କବିବର ରାଧାନାଥ ରାୟଙ୍କ କୃତି ଓ କୃତିତ୍ୱ", radhanath!!.academicArticleTitle)
        val sections = AcademicUtils.parseArticleSections(radhanath.articleSectionsJson)
        val bioRows = AcademicUtils.parseBiographyTable(radhanath.biographyTableJson)
        val bibItems = AcademicUtils.parseBibliography(radhanath.bibliographyJson)
        val charItems = AcademicUtils.parseCharacteristics(radhanath.characteristicsJson)
        assertTrue("Radhanath flagship profile should have detailed sections, got ${sections.size}", sections.size >= 5)
        assertTrue("Radhanath biography table should be populated", bioRows.size >= 8)
        assertTrue("Radhanath bibliography should be populated", bibItems.size >= 5)
        assertTrue("Radhanath characteristics should be populated", charItems.size >= 4)
    }

    @Test
    fun globalSearchAndUserPersistence_workOffline() = runBlocking {
        repository.ensureInitialized()

        val searchEn = repository.globalSearch("Radhanath")
        assertTrue(searchEn.writers.any { it.id == "radhanath_ray" })

        val searchOdia = repository.globalSearch("ଚିଲିକା")
        assertTrue(searchOdia.works.any { it.id == "chilika" })

        repository.toggleBookmark("WRITER", "sarala_das", "ସାରଳା ଦାସ", "ସାରଳା ଯୁଗ", false)
        assertTrue(repository.isBookmarked("WRITER", "sarala_das").first())

        repository.saveNote(
            PersonalNoteEntity(
                linkedItemType = "WRITER",
                linkedItemId = "radhanath_ray",
                linkedItemTitle = "ରାଧାନାଥ ରାୟ",
                title = "UGC NET ନୋଟ୍",
                content = "ମହାଯାତ୍ରା — ପ୍ରଥମ ଅମିତ୍ରାକ୍ଷର ମହାକାବ୍ୟ",
                tags = "NET"
            )
        )
        assertEquals(1, repository.allNotes.first().size)

        val backupJson = repository.exportUserDataBackupJson()
        assertTrue(backupJson.contains("UGC NET ନୋଟ୍"))
    }
}
