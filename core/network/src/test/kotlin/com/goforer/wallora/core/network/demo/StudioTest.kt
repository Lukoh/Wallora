package com.goforer.wallora.core.network.demo

import org.junit.Assert.*
import org.junit.Test

class StudioTest {
    @Test fun countsAndShapes() {
        val photos = DemoWallpaperCatalog.allPhotos
        assertEquals(24, photos.distinctBy { it.id }.size)
        assertEquals(18, photos.count { it.isPortraitWallpaperReady })
        assertTrue(photos.all { it.urls.raw.startsWith("file:///android_asset/studio/") })
    }

    @Test fun noSubstitutionOnNoMatch() {
        assertTrue(DemoWallpaperCatalog.search("not-a-studio-theme", true).isEmpty())
        assertEquals(3, DemoWallpaperCatalog.search("Aurora Sky", true).size)
        assertEquals(4, DemoWallpaperCatalog.search("Night City", false).size)
    }
}
