package com.example

import android.graphics.Bitmap
import com.example.ai.MediaPickerUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MediaCompressionAndPlayReadinessTest {

    @Test
    fun estimateDataUriBytes_accuratelyMeasuresBase64AndIgnoresUrls() {
        assertEquals(0, MediaPickerUtils.estimateDataUriBytes("https://example.com/photo.jpg"))
        assertEquals(0, MediaPickerUtils.estimateDataUriBytes(""))
        assertEquals(0, MediaPickerUtils.estimateDataUriBytes("data:image/webp;base64,"))
        // "YWJj" = "abc" (3 bytes); "YWI=" = "ab" (2 bytes); "YQ==" = "a" (1 byte)
        assertEquals(3, MediaPickerUtils.estimateDataUriBytes("data:image/webp;base64,YWJj"))
        assertEquals(2, MediaPickerUtils.estimateDataUriBytes("data:image/webp;base64,YWI="))
        assertEquals(1, MediaPickerUtils.estimateDataUriBytes("data:image/webp;base64,YQ=="))
    }

    @Test
    fun encodeBitmapToWebpDataUri_outputsCompactWebpWithinByteCap() {
        val bitmap = Bitmap.createBitmap(1200, 900, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(0xFF336699.toInt())
            val dataUri = MediaPickerUtils.encodeBitmapToWebpDataUri(
                source = bitmap,
                maxDim = 360,
                maxBytes = 26 * 1024
            )
            assertTrue(dataUri.startsWith("data:image/webp;base64,"))
            val rawBytes = MediaPickerUtils.estimateDataUriBytes(dataUri)
            assertTrue("Expected compact WebP > 0 bytes, got $rawBytes", rawBytes > 0)
            assertTrue("Expected <= 26 KB raw WebP, got $rawBytes", rawBytes <= 26 * 1024)
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    @Test
    fun manifest_hasNoProhibitedPlayPermissionsAndBlocksCleartext() {
        val manifestFile = File("src/main/AndroidManifest.xml").takeIf { it.exists() }
            ?: File("app/src/main/AndroidManifest.xml")
        assertTrue("AndroidManifest.xml not found", manifestFile.exists())
        val xml = manifestFile.readText()

        val prohibited = listOf(
            "READ_EXTERNAL_STORAGE",
            "WRITE_EXTERNAL_STORAGE",
            "READ_MEDIA_IMAGES",
            "READ_MEDIA_VIDEO",
            "ACCESS_BACKGROUND_LOCATION",
            "QUERY_ALL_PACKAGES",
            "REQUEST_INSTALL_PACKAGES",
            "SYSTEM_ALERT_WINDOW"
        )
        prohibited.forEach { perm ->
            assertFalse("Manifest must not declare prohibited permission $perm", xml.contains(perm))
        }
        assertTrue("Manifest should explicitly disable cleartext HTTP traffic", xml.contains("""android:usesCleartextTraffic="false""""))
    }
}
