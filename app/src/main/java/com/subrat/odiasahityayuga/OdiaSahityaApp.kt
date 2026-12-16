package com.subrat.odiasahityayuga

import android.app.Application
import com.subrat.odiasahityayuga.data.database.OdiaSahityaDatabase
import com.subrat.odiasahityayuga.data.importer.ContentImporter
import com.subrat.odiasahityayuga.data.local.ReaderPreferences
import com.subrat.odiasahityayuga.data.repository.SahityaRepository

class OdiaSahityaApp : Application() {

    val database: OdiaSahityaDatabase by lazy { OdiaSahityaDatabase.getInstance(this) }
    val readerPreferences: ReaderPreferences by lazy { ReaderPreferences(this) }
    val contentImporter: ContentImporter by lazy { ContentImporter(this, database) }
    val repository: SahityaRepository by lazy { SahityaRepository(database, contentImporter) }
}
