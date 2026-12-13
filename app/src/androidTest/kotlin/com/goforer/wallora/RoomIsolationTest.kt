package com.goforer.wallora

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.goforer.wallora.core.database.WalloraDatabase
import com.goforer.wallora.core.database.entity.BookmarkPhotoEntity
import com.goforer.wallora.core.database.entity.SearchHistoryEntity
import com.goforer.wallora.core.network.demo.DemoWallpaperCatalog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomIsolationTest {
    @Test fun ownerAndHistory() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, WalloraDatabase::class.java).build()
        try {
            val dao = db.bookmarkPhotoDao()
            val row = BookmarkPhotoEntity.fromExternalModel(DemoWallpaperCatalog.allPhotos.first())
            dao.upsertBookmark(row.copy(owner = "A"))
            assertTrue(dao.isBookmarked(row.id, "A"))
            assertFalse(dao.isBookmarked(row.id, "B"))
            dao.upsertBookmark(row.copy(owner = "B"))
            dao.clearAll("B")
            assertTrue(dao.isBookmarked(row.id, "A"))
            val search = db.searchHistoryDao()
            repeat(12) { search.upsertQuery(SearchHistoryEntity("q$it", it.toLong())) }
            search.trimToTen()
            val actual = search.observeRecentQueries().first()
            assertEquals((11 downTo 2).map { "q$it" }, actual)
        } finally { db.close() }
    }
}
