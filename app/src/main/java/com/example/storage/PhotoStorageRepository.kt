package com.example.storage

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class SavedPhoto(
    val uri: Uri,
    val displayName: String,
    val dateAddedSeconds: Long,
)

class PhotoStorageRepository(private val context: Context) {

    private val folderName = "RosyGlow"

    suspend fun saveBitmap(bitmap: Bitmap): SavedPhoto? = withContext(Dispatchers.IO) {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val fileName = "RosyGlow_$timestamp.jpg"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$folderName")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext null

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)) {
                        throw IllegalStateException("Bitmap JPEG compression failed")
                    }
                } ?: throw IllegalStateException("Failed to open MediaStore output stream")

                val publishValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, publishValues, null, null)

                SavedPhoto(
                    uri = uri,
                    displayName = fileName,
                    dateAddedSeconds = System.currentTimeMillis() / 1000L,
                )
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                null
            }
        } else {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                ?: context.filesDir
            val targetDir = File(baseDir, folderName).apply { mkdirs() }
            val outFile = File(targetDir, fileName)
            try {
                FileOutputStream(outFile).use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)) {
                        return@withContext null
                    }
                }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile,
                )
                SavedPhoto(
                    uri = uri,
                    displayName = fileName,
                    dateAddedSeconds = outFile.lastModified() / 1000L,
                )
            } catch (_: Exception) {
                if (outFile.exists()) outFile.delete()
                null
            }
        }
    }

    suspend fun loadSavedPhotos(): List<SavedPhoto> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val photos = mutableListOf<SavedPhoto>()
            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_ADDED,
            )
            val selection = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
            val selectionArgs = arrayOf("%$folderName%")
            val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

            try {
                context.contentResolver.query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    sortOrder,
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val name = cursor.getString(nameCol) ?: "RosyGlow.jpg"
                        val dateAdded = cursor.getLong(dateCol)
                        val contentUri = ContentUris.withAppendedId(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            id,
                        )
                        photos.add(SavedPhoto(contentUri, name, dateAdded))
                    }
                }
            } catch (_: Exception) {
                // Ignore query errors on restricted devices
            }
            photos
        } else {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                ?: context.filesDir
            val targetDir = File(baseDir, folderName)
            if (!targetDir.exists()) return@withContext emptyList()
            targetDir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".jpg", ignoreCase = true) }
                ?.sortedByDescending { it.lastModified() }
                ?.map { file ->
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                    SavedPhoto(uri, file.name, file.lastModified() / 1000L)
                }
                ?: emptyList()
        }
    }

    suspend fun deletePhoto(photo: SavedPhoto): Boolean = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.delete(photo.uri, null, null) > 0
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: context.filesDir
                val targetFile = File(File(baseDir, folderName), photo.displayName)
                !targetFile.exists() || targetFile.delete()
            }
        } catch (_: Exception) {
            false
        }
    }
}
