package com.callisto.keys.core.media

import com.callisto.keys.core.media.model.Sticker
import com.callisto.keys.core.media.repository.InMemoryStickerRepository
import com.callisto.keys.core.media.sticker.BuiltInStickerCatalog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StickerRepositoryAndValidationTest {

    @Test
    fun built_in_catalog_provides_three_bilingual_packs() {
        val packs = BuiltInStickerCatalog.builtInPacks
        assertEquals(3, packs.size)
        packs.forEach { pack ->
            assertTrue(pack.stickers.isNotEmpty())
            assertTrue(pack.stickers.all { it.mimeType == "image/png" && it.packId == pack.id })
        }
    }

    @Test
    fun sticker_repository_tracks_pack_toggles_favorites_recent_and_custom_imports() = runTest {
        val repo = InMemoryStickerRepository()
        val packsWithOneDisabled = repo.observePacks(setOf("callisto_lanka")).first()
        assertFalse(packsWithOneDisabled.first { it.id == "callisto_lanka" }.isEnabled)
        assertTrue(packsWithOneDisabled.first { it.id == "callisto_greetings" }.isEnabled)

        val target = packsWithOneDisabled.first().stickers.first()
        assertTrue(repo.toggleFavorite(target, 1_000L))
        assertEquals(listOf(target.id), repo.observeFavorites().first().map { it.id })

        repo.recordSelection(target, 2_000L)
        assertEquals(listOf(target.id), repo.observeRecent().first().map { it.id })

        val custom = Sticker(
            id = "custom_1",
            packId = BuiltInStickerCatalog.CUSTOM_PACK_ID,
            displayName = "Logo",
            localFilePath = "/data/user/0/com.callisto.keys/files/stickers/imported/custom_1.png",
        )
        repo.saveImportedSticker(custom)
        val packsWithCustom = repo.observePacks(emptySet()).first()
        val customPack = packsWithCustom.first { it.id == BuiltInStickerCatalog.CUSTOM_PACK_ID }
        assertEquals(listOf("custom_1"), customPack.stickers.map { it.id })

        repo.removeImportedSticker("custom_1")
        val afterDelete = repo.observePacks(emptySet()).first()
        assertTrue(afterDelete.first { it.id == BuiltInStickerCatalog.CUSTOM_PACK_ID }.stickers.isEmpty())

        repo.clearRecent()
        assertTrue(repo.observeRecent().first().isEmpty())
        assertEquals(listOf(target.id), repo.observeFavorites().first().map { it.id })
    }
}
