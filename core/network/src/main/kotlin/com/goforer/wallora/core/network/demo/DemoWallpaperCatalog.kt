package com.goforer.wallora.core.network.demo

import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.model.PhotoUrls
import com.goforer.wallora.core.model.PhotoUser

/** Offline illustrations distributed with this application. */
object DemoWallpaperCatalog {
    private val tags = listOf(
        "Minimal Wallpaper Mountain Sunset Minimal", "Aurora Sky Aurora",
        "Night City Nightscape", "Ocean Wave Ocean",
        "Nature Forest Forest", "Abstract Neon Abstract"
    )
    val allPhotos = List(24) { i ->
        val wide = i >= 18
        val full = "file:///android_asset/studio/atlas-$i.jpg"
        val small = "file:///android_asset/studio/small-$i.jpg"
        Photo(
            id = "wallora-studio-$i", width = if (wide) 3840 else 2160, height = if (wide) 2160 else 3840,
            colorHex = "#17304A", description = "${tags[i%6]} · Studio ${i+1} · Wallpaper",
            likes = 0, urls = PhotoUrls(full,full,full,small,small),
            user = PhotoUser("studio","studio","Wallora Studio",null), downloadLocation = ""
        )
    }
    fun search(query: String, portraitOnly: Boolean): List<Photo> {
        val words = query.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return allPhotos.filter { p -> (!portraitOnly || p.isPortraitWallpaperReady) &&
            words.all { p.description.orEmpty().contains(it, ignoreCase = true) } }
    }
    fun findById(photoId: String): Photo? = allPhotos.find { it.id == photoId }
}
