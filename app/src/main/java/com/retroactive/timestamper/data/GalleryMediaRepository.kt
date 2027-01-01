package com.retroactive.timestamper.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat

data class GalleryPhoto(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val dateTakenMs: Long,
    val bucketName: String = "",
)

enum class GalleryAccess {
    FULL,
    PARTIAL,
    NONE,
}

class GalleryMediaRepository(private val context: Context) {
    fun access(): GalleryAccess {
        return when {
            Build.VERSION.SDK_INT >= 34 -> {
                val full = granted(Manifest.permission.READ_MEDIA_IMAGES)
                val partial = granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                when {
                    full -> GalleryAccess.FULL
                    partial -> GalleryAccess.PARTIAL
                    else -> GalleryAccess.NONE
                }
            }
            Build.VERSION.SDK_INT >= 33 -> {
                if (granted(Manifest.permission.READ_MEDIA_IMAGES)) GalleryAccess.FULL else GalleryAccess.NONE
            }
            else -> {
                if (granted(Manifest.permission.READ_EXTERNAL_STORAGE)) GalleryAccess.FULL else GalleryAccess.NONE
            }
        }
    }

    fun hasMediaLocationAccess(): Boolean {
        if (Build.VERSION.SDK_INT < 29) return true
        return granted(Manifest.permission.ACCESS_MEDIA_LOCATION)
    }

    fun loadPhotos(limit: Int = 500): List<GalleryPhoto> {
        if (access() == GalleryAccess.NONE) return emptyList()
        val photos = mutableListOf<GalleryPhoto>()
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
        )
        val sort = "${MediaStore.Images.Media.DATE_TAKEN} DESC, ${MediaStore.Images.Media.DATE_ADDED} DESC"
        context.contentResolver.query(collection, projection, null, null, sort)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val takenCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val bucketCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            while (cursor.moveToNext() && photos.size < limit) {
                val id = cursor.getLong(idCol)
                val taken = cursor.getLong(takenCol)
                val added = cursor.getLong(addedCol) * 1000L
                val bucket = if (bucketCol >= 0) cursor.getString(bucketCol).orEmpty() else ""
                photos += GalleryPhoto(
                    id = id,
                    uri = MediaUriResolver.mediaStoreImageUri(id),
                    displayName = cursor.getString(nameCol) ?: "photo_$id.jpg",
                    dateTakenMs = if (taken > 0) taken else added,
                    bucketName = bucket,
                )
            }
        }
        return photos
    }

    private fun granted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        fun requiredPermissions(): Array<String> {
            val permissions = mutableListOf<String>()
            when {
                Build.VERSION.SDK_INT >= 34 -> {
                    permissions += Manifest.permission.READ_MEDIA_IMAGES
                    permissions += Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                    permissions += Manifest.permission.ACCESS_MEDIA_LOCATION
                }
                Build.VERSION.SDK_INT >= 33 -> {
                    permissions += Manifest.permission.READ_MEDIA_IMAGES
                    permissions += Manifest.permission.ACCESS_MEDIA_LOCATION
                }
                Build.VERSION.SDK_INT >= 29 -> {
                    permissions += Manifest.permission.READ_EXTERNAL_STORAGE
                    permissions += Manifest.permission.ACCESS_MEDIA_LOCATION
                }
                else -> {
                    permissions += Manifest.permission.READ_EXTERNAL_STORAGE
                    permissions += Manifest.permission.WRITE_EXTERNAL_STORAGE
                }
            }
            return permissions.toTypedArray()
        }
    }
}
