package com.callisto.keys.core.media

import com.callisto.keys.core.media.gif.GifUrlValidator
import com.callisto.keys.core.media.insertion.RichContentSupportChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RichContentSupportAndInsertTest {

    @Test
    fun mime_checker_matches_exact_wildcard_and_universal_patterns() {
        assertTrue(RichContentSupportChecker.supportsMimeType(setOf("image/gif", "image/png"), "image/gif"))
        assertTrue(RichContentSupportChecker.supportsMimeType(setOf("image/*"), "image/png"))
        assertTrue(RichContentSupportChecker.supportsMimeType(setOf("*/*"), "image/webp"))
        assertFalse(RichContentSupportChecker.supportsMimeType(setOf("image/png"), "image/gif"))
        assertFalse(RichContentSupportChecker.supportsMimeType(emptySet(), "image/png"))
        assertFalse(RichContentSupportChecker.supportsMimeType(setOf("image/gif"), "invalid"))
    }

    @Test
    fun selectBestStickerMimeType_prefers_webp_for_whatsapp_and_matches_supported_types() {
        assertEquals(
            "image/webp",
            RichContentSupportChecker.selectBestStickerMimeType(
                supportedMimeTypes = setOf("image/png", "image/webp", "image/gif"),
                targetPackageName = "com.whatsapp",
            ),
        )
        assertEquals(
            "image/webp",
            RichContentSupportChecker.selectBestStickerMimeType(
                supportedMimeTypes = setOf("image/*"),
                targetPackageName = "com.whatsapp.w4b",
            ),
        )
        assertEquals(
            "image/png",
            RichContentSupportChecker.selectBestStickerMimeType(
                supportedMimeTypes = setOf("image/png", "image/webp"),
                targetPackageName = "org.telegram.messenger",
            ),
        )
        assertEquals(
            "image/webp",
            RichContentSupportChecker.selectBestStickerMimeType(
                supportedMimeTypes = setOf("image/webp"),
                targetPackageName = "com.example.chat",
            ),
        )
        assertEquals(
            "image/jpeg",
            RichContentSupportChecker.selectBestStickerMimeType(
                supportedMimeTypes = setOf("image/jpeg"),
                targetPackageName = "com.example.chat",
            ),
        )
        assertEquals(
            "image/png",
            RichContentSupportChecker.selectBestStickerMimeType(
                supportedMimeTypes = emptySet(),
                targetPackageName = "com.example.notes",
            ),
        )
    }

    @Test
    fun gif_url_validator_rejects_non_https_private_ips_and_traversal() {
        assertTrue(GifUrlValidator.isSafeHttpsUrl("https://tenor.googleapis.com/v2/search?q=hi"))
        assertFalse(GifUrlValidator.isSafeHttpsUrl("http://tenor.googleapis.com/v2/search"))
        assertFalse(GifUrlValidator.isSafeHttpsUrl("https://localhost/gif"))
        assertFalse(GifUrlValidator.isSafeHttpsUrl("https://127.0.0.1/gif"))
        assertFalse(GifUrlValidator.isSafeHttpsUrl("https://192.168.1.10/gif"))
        assertFalse(GifUrlValidator.isSafeHttpsUrl("https://172.16.0.5/gif"))
        assertFalse(GifUrlValidator.isSafeHttpsUrl("https://cdn.example.com/../secret"))
        assertFalse(GifUrlValidator.isSafeHttpsUrl("https://cdn.example.com/bad url"))
    }
}
