package com.callisto.keys.keyboard.theme.repository

import com.callisto.keys.core.common.AppResult

/**
 * Copies & downsamples user-picked local background images from Android Photo Picker URIs
 * into private app storage without requiring broad storage permissions.
 */
interface BackgroundImageImporter {
    suspend fun importFromUri(uriString: String): AppResult<String>
    suspend fun deleteImportedImage(path: String?): AppResult<Unit>
}
