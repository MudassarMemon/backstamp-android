package com.retroactive.timestamper.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore

/**
 * Photo Picker URIs (`content://media/picker/...`) are redacted and reject
 * [MediaStore.setRequireOriginal]. Real MediaStore image URIs can expose GPS EXIF
 * when ACCESS_MEDIA_LOCATION is granted.
 */
object MediaUriResolver {
    fun isPhotoPickerUri(uri: Uri): Boolean {
        val value = uri.toString()
        return uri.authority == MediaStore.AUTHORITY && value.contains("/picker/")
    }

    fun isMediaStoreImageUri(uri: Uri): Boolean {
        if (uri.authority != MediaStore.AUTHORITY) return false
        if (isPhotoPickerUri(uri)) return false
        val path = uri.path.orEmpty()
        return path.contains("/images/media/") || path.endsWith("/images/media")
    }

    fun mediaStoreImageUri(id: Long): Uri {
        return ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
    }

    fun resolveToMediaStoreUri(context: Context, uri: Uri): Uri {
        if (isMediaStoreImageUri(uri)) return uri
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                val converted = MediaStore.getMediaUri(context, uri)
                if (converted != null) return converted
            } catch (_: Exception) {
                // Fall through to the original URI.
            }
        }
        return uri
    }

    fun requireOriginalIfSupported(uri: Uri): Uri {
        if (Build.VERSION.SDK_INT < 29) return uri
        if (!isMediaStoreImageUri(uri)) return uri
        return try {
            MediaStore.setRequireOriginal(uri)
        } catch (_: Exception) {
            uri
        }
    }

    fun readableOriginalUri(context: Context, uri: Uri): Uri {
        val mediaUri = resolveToMediaStoreUri(context, uri)
        return requireOriginalIfSupported(mediaUri)
    }
}
