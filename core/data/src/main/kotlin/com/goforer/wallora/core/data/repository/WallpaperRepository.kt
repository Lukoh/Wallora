package com.goforer.wallora.core.data.repository

import android.app.DownloadManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.goforer.wallora.core.model.WallpaperRules
import com.goforer.wallora.core.data.worker.DownloadReceiptWorker
import com.goforer.wallora.core.network.demo.DemoWallpaperCatalog
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.util.UUID
import java.io.InputStream
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.getSystemService
import com.goforer.wallora.core.common.AppDispatchers
import com.goforer.wallora.core.common.Dispatcher
import com.goforer.wallora.core.datastore.WalloraPreferencesDataSource
import com.goforer.wallora.core.model.AuthSession
import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.model.WallpaperActionType
import com.goforer.wallora.core.model.WallpaperQuality
import com.goforer.wallora.core.model.WallpaperTarget
import com.goforer.wallora.core.network.api.UnsplashApiService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

class AuthenticationRequiredException(
    message: String = "Please sign in to download photos and set phone wallpapers.",
) : IllegalStateException(message)

interface WallpaperRepository {
    suspend fun enqueueWallpaperDownload(
        photo: Photo,
        quality: WallpaperQuality,
        screenWidthPx: Int,
        screenHeightPx: Int,
    ): Result<Long>

    suspend fun saveWallpaperToMediaStore(
        photo: Photo,
        quality: WallpaperQuality,
        screenWidthPx: Int,
        screenHeightPx: Int,
    ): Result<Uri>

    suspend fun applyPhoneWallpaper(
        photo: Photo,
        target: WallpaperTarget,
        screenWidthPx: Int,
        screenHeightPx: Int,
        actionType: WallpaperActionType = WallpaperActionType.MANUAL_APPLY,
        expectedIdentity: String? = null,
    ): Result<Unit>
}

@Singleton
class WallpaperRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiService: UnsplashApiService,
    @Named("hasUnsplashApiKey") private val hasApiKey: Boolean,
    private val okHttpClient: OkHttpClient,
    private val preferencesDataSource: WalloraPreferencesDataSource,
    private val historyRepository: WallpaperHistoryRepository,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : WallpaperRepository {

    private suspend fun requireAuthenticatedSession(): AuthSession {
        val session = preferencesDataSource.authSession.first()
        if (!session.isAuthenticated) {
            throw AuthenticationRequiredException()
        }
        return session
    }

    private fun isLocal(photo: Photo) = DemoWallpaperCatalog.findById(photo.id)?.urls?.raw == photo.urls.raw

    private suspend fun validate(session: AuthSession) {
        coroutineContext.ensureActive()
        if (requireAuthenticatedSession().workIdentity != session.workIdentity) throw AuthenticationRequiredException()
    }

    private suspend fun url(photo: Photo, quality: WallpaperQuality, w: Int, h: Int): String {
        WallpaperRules.fit(w, h)
        if (isLocal(photo)) return photo.urls.raw
        require(hasApiKey) { "This content provider is disabled." }
        val base = photo.urls.raw.toHttpUrl()
        require(base.isHttps && base.host in setOf("images.unsplash.com", "plus.unsplash.com"))
        val track = photo.downloadLocation.toHttpUrl()
        require(track.isHttps && track.host == "api.unsplash.com")
        apiService.trackPhotoDownload(track.toString())
        return base.newBuilder().apply {
            listOf("w", "h", "crop", "fit", "auto", "dpr", "fm", "q").forEach { removeAllQueryParameters(it) }
            if (quality == WallpaperQuality.DEVICE_PORTRAIT_FIT) {
                addQueryParameter("w", w.toString())
                addQueryParameter("h", h.toString())
                addQueryParameter("fit", "crop")
                addQueryParameter("crop", "entropy")
            }
            addQueryParameter("fm", "jpg")
            addQueryParameter("q", "95")
        }.build().toString()
    }

    private fun <T> read(photo: Photo, url: String, action: (InputStream) -> T): T {
        if (isLocal(photo)) return context.assets.open(url.removePrefix("file:///android_asset/")).use(action)
        return okHttpClient.newCall(Request.Builder().url(url).build()).execute().use { response ->
            val body = response.body ?: throw IOException("No photo data available.")
            if (!response.isSuccessful || body.contentType()?.type != "image") throw IOException("Failed to receive photo.")
            body.byteStream().use(action)
        }
    }

    private fun fitted(photo: Photo, url: String, w: Int, h: Int): Bitmap {
        val options = BitmapFactory.Options().apply {
            if (isLocal(photo)) inSampleSize = WallpaperRules.sample(photo.width, photo.height, w, h)
        }
        val src = read(photo, url) {
            BitmapFactory.decodeStream(it, null, options) ?: throw IOException("Unable to open image.")
        }
        if (src.width == w && src.height == h) return src
        try {
            val scale = maxOf(w.toFloat() / src.width, h.toFloat() / src.height)
            val x = (w - src.width * scale) / 2
            val y = (h - src.height * scale) / 2
            return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                Canvas(it).drawBitmap(src, null, RectF(x, y, w - x, h - y), Paint(Paint.FILTER_BITMAP_FLAG))
            }
        } finally { src.recycle() }
    }

    private suspend fun <T> perform(block: suspend (AuthSession) -> T): Result<T> = withContext(ioDispatcher) {
        try { Result.success(block(requireAuthenticatedSession())) }
        catch (e: kotlin.coroutines.cancellation.CancellationException) { throw e }
        catch (e: Exception) { Result.failure(e) }
    }

    override suspend fun enqueueWallpaperDownload(
        photo: Photo, quality: WallpaperQuality, screenWidthPx: Int, screenHeightPx: Int,
    ): Result<Long> = perform { session ->
        val link = url(photo, quality, screenWidthPx, screenHeightPx)
        validate(session)
        if (isLocal(photo)) {
            save(session, photo, quality, link, screenWidthPx, screenHeightPx)
            return@perform 0L
        }
        val manager = context.getSystemService<DownloadManager>() ?: error("System download manager unavailable.")
        val request = DownloadManager.Request(Uri.parse(link))
            .setTitle("Wallora · ${photo.user.name}")
            .setDescription("Pictures/Wallora")
            .setMimeType("image/jpeg")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_PICTURES, "Wallora/${fileName(photo)}")
        val id = manager.enqueue(request)
        DownloadReceiptWorker.schedule(context, id, photo, session, quality)
        id
    }

    private fun fileName(photo: Photo) =
        "Wallora_${photo.id.filter { it.isLetterOrDigit() || it == '-' }}_${UUID.randomUUID()}.jpg"

    override suspend fun saveWallpaperToMediaStore(
        photo: Photo, quality: WallpaperQuality, screenWidthPx: Int, screenHeightPx: Int,
    ): Result<Uri> = perform { session ->
        save(session, photo, quality, url(photo, quality, screenWidthPx, screenHeightPx), screenWidthPx, screenHeightPx)
    }

    private suspend fun save(session: AuthSession, photo: Photo, quality: WallpaperQuality, link: String, w: Int, h: Int): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName(photo))
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Wallora")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("Please check storage space.")
        try {
            requireNotNull(resolver.openOutputStream(uri)).use { out ->
                if (isLocal(photo) && quality == WallpaperQuality.DEVICE_PORTRAIT_FIT) {
                    val bmp = fitted(photo, link, w, h)
                    try { check(bmp.compress(Bitmap.CompressFormat.JPEG, 95, out)) }
                    finally { bmp.recycle() }
                } else check(read(photo, link) { it.copyTo(out) } > 0)
            }
            validate(session)
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            check(resolver.update(uri, values, null, null) == 1)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        historyRepository.recordEvent(photo, WallpaperActionType.DOWNLOAD, "${quality.title} · Saved to Pictures/Wallora",
            "@${session.loginId}", session.accountId)
        return uri
    }

    override suspend fun applyPhoneWallpaper(
        photo: Photo, target: WallpaperTarget, screenWidthPx: Int, screenHeightPx: Int,
        actionType: WallpaperActionType, expectedIdentity: String?,
    ): Result<Unit> = perform { session ->
        if (actionType == WallpaperActionType.AUTO_WALLPAPER) require(session.workIdentity == expectedIdentity)
        val manager = WallpaperManager.getInstance(context)
        check(manager.isWallpaperSupported && manager.isSetWallpaperAllowed) { "Changing wallpaper is not supported on this device." }
        val flags = when (target) {
            WallpaperTarget.HOME_SCREEN -> WallpaperManager.FLAG_SYSTEM
            WallpaperTarget.LOCK_SCREEN -> WallpaperManager.FLAG_LOCK
            WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
        }
        val link = url(photo, WallpaperQuality.DEVICE_PORTRAIT_FIT, screenWidthPx, screenHeightPx)
        val bitmap = fitted(photo, link, screenWidthPx, screenHeightPx)
        try {
            validate(session)
            check(manager.setBitmap(bitmap, null, true, flags) > 0) { "System failed to approve wallpaper change." }
        } finally { bitmap.recycle() }
        historyRepository.recordEvent(photo, actionType, "Applied to ${target.label}", "@${session.loginId}", session.accountId)
    }
}
