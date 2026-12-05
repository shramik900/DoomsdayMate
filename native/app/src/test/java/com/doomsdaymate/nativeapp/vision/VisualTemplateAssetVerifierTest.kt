package com.doomsdaymate.nativeapp.vision

import java.security.MessageDigest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualTemplateAssetVerifierTest {
    private fun pngBytes(): ByteArray = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x00
    )

    private fun hash(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
            (it.toInt() and 0xff).toString(16).padStart(2, '0')
        }

    private fun record(bytes: ByteArray = pngBytes()) = VisualTemplateRecord(
        templateId = "home.resource.food",
        screenId = "home",
        objectLabel = "Иконка еды",
        objectClass = VisualObjectClass.RESOURCE_ICON,
        assetPath = "visual-templates/home/food.png",
        gameVersion = "1.63.0",
        locale = "ru",
        sourceKind = VisualAssetSourceKind.USER_CAPTURE,
        sourceName = "User supplied capture",
        sourceUrl = "https://example.org/user-capture",
        sourceVersion = "2026-12",
        sha256 = hash(bytes),
        permission = VisualAssetPermission.REDISTRIBUTION_ALLOWED,
        reviewStatus = VisualAssetReviewStatus.REVIEWED
    )

    @Test
    fun verifiedReviewedImageIsEligible() {
        val bytes = pngBytes()
        val result = VisualTemplateAssetVerifier.verify(record(bytes), bytes)
        assertTrue(result.errors.toString(), result.errors.isEmpty())
        assertTrue(result.eligibleForRecognition)
    }

    @Test
    fun rejectsChangedBytesBySha256() {
        val original = pngBytes()
        val changed = original.copyOf().also { it[it.lastIndex] = 1 }
        val result = VisualTemplateAssetVerifier.verify(record(original), changed)
        assertTrue(result.errors.contains("template_asset_sha256_mismatch"))
        assertFalse(result.eligibleForRecognition)
    }

    @Test
    fun rejectsUnsupportedImageBytes() {
        val bytes = "not an image".encodeToByteArray()
        val result = VisualTemplateAssetVerifier.verify(record(bytes), bytes)
        assertTrue(result.errors.contains("unsupported_template_image_format"))
        assertFalse(result.eligibleForRecognition)
    }

    @Test
    fun rejectsMismatchedFileExtension() {
        val bytes = pngBytes()
        val result = VisualTemplateAssetVerifier.verify(
            record(bytes).copy(assetPath = "visual-templates/home/food.jpg"),
            bytes
        )
        assertTrue(result.errors.contains("template_asset_extension_mismatch"))
        assertFalse(result.eligibleForRecognition)
    }

    @Test
    fun rejectsOversizedImage() {
        val bytes = ByteArray(VisualTemplateAssetVerifier.MAX_ASSET_BYTES + 1)
        val result = VisualTemplateAssetVerifier.verify(record(bytes), bytes)
        assertTrue(result.errors.contains("template_asset_too_large"))
        assertFalse(result.eligibleForRecognition)
    }

    @Test
    fun catalogRequiresEveryReferencedAsset() {
        val bytes = pngBytes()
        val item = record(bytes)
        val result = VisualTemplateAssetVerifier.verifyCatalog(listOf(item), emptyMap()).single()
        assertTrue(result.errors.contains("template_asset_missing"))
        assertFalse(result.eligibleForRecognition)
    }

    @Test
    fun duplicateCatalogRecordsRemainIneligible() {
        val bytes = pngBytes()
        val item = record(bytes)
        val result = VisualTemplateAssetVerifier.verifyCatalog(
            listOf(item, item.copy(objectLabel = "Другая подпись")),
            mapOf(item.assetPath to bytes)
        )
        assertTrue(result.all { it.errors.contains("duplicate_template_id") })
        assertTrue(result.all { !it.eligibleForRecognition })
    }

    @Test
    fun unreviewedImageIsNotEligibleEvenWhenHashMatches() {
        val bytes = pngBytes()
        val result = VisualTemplateAssetVerifier.verify(
            record(bytes).copy(reviewStatus = VisualAssetReviewStatus.UNREVIEWED),
            bytes
        )
        assertFalse(result.eligibleForRecognition)
    }
}
