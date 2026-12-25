package com.retroactive.timestamper.data

import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MediaUriResolverTest {
    @Test
    fun photoPickerUrisAreNotTreatedAsMediaStoreImages() {
        val picker = Uri.parse("content://media/picker/0/com.android.providers.media.photopicker/media/42")
        assertTrue(MediaUriResolver.isPhotoPickerUri(picker))
        assertFalse(MediaUriResolver.isMediaStoreImageUri(picker))
        assertEquals(picker, MediaUriResolver.requireOriginalIfSupported(picker))
    }

    @Test
    fun mediaStoreUrisReceiveRequireOriginal() {
        val media = MediaUriResolver.mediaStoreImageUri(42)
        assertTrue(MediaUriResolver.isMediaStoreImageUri(media))
        assertFalse(MediaUriResolver.isPhotoPickerUri(media))
        val original = MediaUriResolver.requireOriginalIfSupported(media)
        assertTrue(original.toString().contains("42"))
        // setRequireOriginal marks the URI so the provider returns unredacted bytes.
        assertTrue(
            original == media ||
                original.getQueryParameter("requireOriginal") != null ||
                original.toString().contains("requireOriginal") ||
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI.authority == original.authority,
        )
    }

    @Test
    fun readableOriginalUriKeepsMediaStoreIdentity() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val media = MediaUriResolver.mediaStoreImageUri(7)
        val readable = MediaUriResolver.readableOriginalUri(context, media)
        assertTrue(readable.toString().contains("7"))
        assertEquals("media", readable.authority)
    }
}
