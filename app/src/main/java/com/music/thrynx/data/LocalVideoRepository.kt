package com.music.thrynx.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class LocalVideo(
    val id: Long,
    val title: String,
    val durationMs: Long,
    val path: String,
    val contentUri: Uri,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val dateAdded: Long,
    val folderName: String,
    val mimeType: String,
) {
    val formattedDuration: String
        get() = LocalVideoRepository.formatDuration(durationMs)

    val formattedSize: String
        get() = LocalVideoRepository.formatFileSize(sizeBytes)

    val resolutionLabel: String
        get() = LocalVideoRepository.formatResolution(width, height)
}

object LocalVideoRepository {

    fun hasVideoPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_VIDEO,
            ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                "android.permission.READ_MEDIA_VISUAL_USER_SELECTED",
            ) == PackageManager.PERMISSION_GRANTED
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_VIDEO,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    suspend fun queryVideos(context: Context): List<LocalVideo> = withContext(Dispatchers.IO) {
        if (!hasVideoPermission(context)) return@withContext emptyList()

        val videos = ArrayList<LocalVideo>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.MIME_TYPE,
        )

        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        try {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
                val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val durationCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val dataCol = cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val rawTitle = if (titleCol != -1) cursor.getString(titleCol) else null
                    val displayName = if (nameCol != -1) cursor.getString(nameCol) else null
                    val title = rawTitle?.takeIf { it.isNotBlank() }
                        ?: displayName?.substringBeforeLast('.')
                        ?: "Video $id"

                    val duration = if (durationCol != -1) cursor.getLong(durationCol) else 0L
                    val path = if (dataCol != -1) cursor.getString(dataCol).orEmpty() else ""
                    val size = if (sizeCol != -1) cursor.getLong(sizeCol) else 0L
                    val width = if (widthCol != -1) cursor.getInt(widthCol) else 0
                    val height = if (heightCol != -1) cursor.getInt(heightCol) else 0
                    val dateAdded = if (dateCol != -1) cursor.getLong(dateCol) else 0L
                    val mime = if (mimeCol != -1) cursor.getString(mimeCol).orEmpty() else "video/*"

                    val folderName = try {
                        File(path).parentFile?.name ?: "Videos"
                    } catch (_: Exception) {
                        "Videos"
                    }

                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)

                    videos.add(
                        LocalVideo(
                            id = id,
                            title = title,
                            durationMs = duration,
                            path = path,
                            contentUri = uri,
                            sizeBytes = size,
                            width = width,
                            height = height,
                            dateAdded = dateAdded,
                            folderName = folderName,
                            mimeType = mime,
                        ),
                    )
                }
            }
        } catch (e: Exception) {
            DebugLog.e("LocalVideoRepo", "Failed to query videos", e)
        }

        // Also scan mounted storage / USB drives (especially critical for Android TV boxes)
        val knownPaths = videos.mapTo(HashSet()) { it.path }
        val videoExtensions = setOf("mp4", "mkv", "webm", "avi", "mov", "flv", "ts", "3gp", "m4v")

        fun scanDir(dir: File, maxDepth: Int) {
            if (maxDepth <= 0 || !dir.canRead() || dir.name.startsWith(".")) return
            dir.listFiles()?.forEach { file ->
                if (file.isDirectory) {
                    scanDir(file, maxDepth - 1)
                } else if (file.isFile && file.extension.lowercase(Locale.ROOT) in videoExtensions) {
                    if (knownPaths.add(file.absolutePath)) {
                        val uri = Uri.fromFile(file)
                        val title = file.nameWithoutExtension
                        val folderName = file.parentFile?.name ?: "Videos"
                        var durationMs = 0L
                        var width = 0
                        var height = 0
                        runCatching {
                            val retriever = android.media.MediaMetadataRetriever()
                            try {
                                retriever.setDataSource(context, uri)
                                durationMs = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                                width = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                                height = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                            } finally {
                                retriever.release()
                            }
                        }
                        videos.add(
                            LocalVideo(
                                id = file.absolutePath.hashCode().toLong(),
                                title = title,
                                durationMs = durationMs,
                                path = file.absolutePath,
                                contentUri = uri,
                                sizeBytes = file.length(),
                                width = width,
                                height = height,
                                dateAdded = file.lastModified() / 1000L,
                                folderName = folderName,
                                mimeType = "video/*",
                            ),
                        )
                    }
                }
            }
        }

        runCatching {
            File("/storage").takeIf { it.isDirectory }?.listFiles()?.forEach { volume ->
                if (volume.isDirectory && volume.canRead()) {
                    scanDir(volume, 4)
                }
            }
        }

        runCatching {
            context.getExternalFilesDirs(null)?.forEach { externalDir ->
                var root: File = externalDir ?: return@forEach
                while (root.parentFile != null &&
                    root.parentFile?.name != "storage" &&
                    root.parentFile?.name != "Android"
                ) {
                    root = root.parentFile ?: break
                }
                if (root.canRead()) scanDir(root, 4)
            }
        }

        videos
    }

    suspend fun queryFolders(context: Context): Map<String, List<LocalVideo>> = withContext(Dispatchers.IO) {
        val all = queryVideos(context)
        all.groupBy { it.folderName }
    }

    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "0:00"
        val totalSec = ms / 1000L
        val sec = totalSec % 60
        val min = (totalSec / 60) % 60
        val hr = totalSec / 3600
        return if (hr > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hr, min, sec)
        } else {
            String.format(Locale.US, "%d:%02d", min, sec)
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    fun formatResolution(width: Int, height: Int): String {
        val h = maxOf(width, height)
        val v = minOf(width, height)
        return when {
            v >= 2160 || h >= 3840 -> "4K"
            v >= 1440 || h >= 2560 -> "2K"
            v >= 1080 || h >= 1920 -> "1080p"
            v >= 720 || h >= 1280 -> "720p"
            v >= 480 -> "480p"
            v > 0 -> "${v}p"
            else -> ""
        }
    }

    private val thumbnailCache = object : LruCache<Long, Bitmap>(150) {}

    fun getCachedThumbnail(videoId: Long): Bitmap? {
        return thumbnailCache.get(videoId)
    }

    suspend fun loadThumbnail(context: Context, video: LocalVideo): Bitmap? = withContext(Dispatchers.IO) {
        thumbnailCache.get(video.id)?.let { return@withContext it }

        val bitmap = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    context.contentResolver.loadThumbnail(video.contentUri, Size(360, 240), null)
                }.getOrNull() ?: if (video.path.isNotBlank()) {
                    runCatching {
                        ThumbnailUtils.createVideoThumbnail(File(video.path), Size(360, 240), null)
                    }.getOrNull()
                } else null
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Video.Thumbnails.getThumbnail(
                    context.contentResolver,
                    video.id,
                    MediaStore.Video.Thumbnails.MINI_KIND,
                    null,
                ) ?: if (video.path.isNotBlank()) {
                    @Suppress("DEPRECATION")
                    ThumbnailUtils.createVideoThumbnail(video.path, MediaStore.Images.Thumbnails.MINI_KIND)
                } else null
            }
        } catch (_: Throwable) {
            null
        }

        if (bitmap != null) {
            thumbnailCache.put(video.id, bitmap)
        }
        bitmap
    }

    fun getResumePosition(context: Context, videoId: Long): Long {
        val prefs = context.getSharedPreferences("local_video_resume", Context.MODE_PRIVATE)
        return prefs.getLong("pos_$videoId", 0L)
    }

    fun saveResumePosition(context: Context, videoId: Long, positionMs: Long, durationMs: Long) {
        val prefs = context.getSharedPreferences("local_video_resume", Context.MODE_PRIVATE)
        if (durationMs > 0 && (positionMs >= durationMs - 5000L || positionMs < 3000L)) {
            prefs.edit().remove("pos_$videoId").apply()
        } else {
            prefs.edit().putLong("pos_$videoId", positionMs).apply()
        }
    }


    fun getLastPlayedVideoId(context: Context): Long {
        val prefs = context.getSharedPreferences("local_video_resume", Context.MODE_PRIVATE)
        return prefs.getLong("last_played_video_id", -1L)
    }

    fun setLastPlayedVideoId(context: Context, videoId: Long) {
        val prefs = context.getSharedPreferences("local_video_resume", Context.MODE_PRIVATE)
        prefs.edit().putLong("last_played_video_id", videoId).apply()
    }
}
