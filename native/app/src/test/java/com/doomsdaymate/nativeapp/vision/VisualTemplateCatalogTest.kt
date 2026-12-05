package com.doomsdaymate.nativeapp.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualTemplateCatalogTest {
    private fun record(
        permission: VisualAssetPermission = VisualAssetPermission.REDISTRIBUTION_ALLOWED,
        reviewStatus: VisualAssetReviewStatus = VisualAssetReviewStatus.REVIEWED,
        sourceKind: VisualAssetSourceKind = VisualAssetSourceKind.THIRD_PARTY_BOT
    ) = VisualTemplateRecord(
        templateId = "home.header.v1",
        screenId = "home",
        objectLabel = "Верхняя панель главного экрана",
        objectClass = VisualObjectClass.SCREEN_PANEL,
        assetPath = "visual-templates/home/header.png",
        gameVersion = "1.36.0",
        locale = "ru",
        sourceKind = sourceKind,
        sourceName = "Community guide",
        sourceUrl = "https://example.org/guide",
        sourceVersion = "2026-12",
        sha256 = "a".repeat(64),
        permission = permission,
        reviewStatus = reviewStatus
    )

    @Test
    fun approvedReviewedTemplateIsEligible() {
        assertTrue(VisualTemplateCatalog.isEligibleForRecognition(record()))
    }

    @Test
    fun thirdPartyBotAssetWithoutRedistributionPermissionIsRejected() {
        val result = VisualTemplateCatalog.validate(
            record(permission = VisualAssetPermission.REFERENCE_ONLY)
        )
        assertFalse(result.eligibleForRecognition)
        assertTrue(
            result.errors.contains(
                "third_party_bot_asset_not_cleared_for_redistribution"
            )
        )
    }

    @Test
    fun unreviewedTemplateCannotEnterRecognitionCatalog() {
        assertFalse(
            VisualTemplateCatalog.isEligibleForRecognition(
                record(reviewStatus = VisualAssetReviewStatus.UNREVIEWED)
            )
        )
    }

    @Test
    fun rejectsInsecureOrInvalidSourceUrls() {
        val result = VisualTemplateCatalog.validate(
            record().copy(sourceUrl = "http://example.org/image.png")
        )
        assertTrue(result.errors.contains("source_url_must_be_https"))
    }

    @Test
    fun rejectsPathTraversalAndInvalidHashes() {
        val result = VisualTemplateCatalog.validate(
            record().copy(
                assetPath = "visual-templates/../outside.png",
                sha256 = "not-a-hash"
            )
        )
        assertTrue(result.errors.contains("invalid_asset_path"))
        assertTrue(result.errors.contains("invalid_sha256"))
    }

    @Test
    fun rejectsWindowsBackslashPathSeparators() {
        val result = VisualTemplateCatalog.validate(
            record().copy(assetPath = "visual-templates\\\\..\\\\outside.png")
        )
        assertTrue(result.errors.contains("invalid_asset_path"))
        assertFalse(result.eligibleForRecognition)
    }

    @Test
    fun rejectsDuplicateIdsAndAssetPathsAcrossCatalog() {
        val first = record()
        val second = record().copy(objectLabel = "Другой объект")
        val results = VisualTemplateCatalog.validateCatalog(listOf(first, second))

        assertEquals(2, results.size)
        assertTrue(results.all { it.errors.contains("duplicate_template_id") })
        assertTrue(results.all { it.errors.contains("duplicate_asset_path") })
        assertFalse(results.any { it.eligibleForRecognition })
    }

    @Test
    fun referenceOnlyOfficialAssetCanBeDocumentedButNotPackaged() {
        val result = VisualTemplateCatalog.validate(
            record(
                sourceKind = VisualAssetSourceKind.OFFICIAL_GAME,
                permission = VisualAssetPermission.REFERENCE_ONLY
            )
        )
        assertTrue(result.errors.isEmpty())
        assertFalse(result.eligibleForRecognition)
    }
    @Test
    fun unknownVisualClassCannotEnterRecognitionCatalog() {
        val result = VisualTemplateCatalog.validate(
            record().copy(objectClass = VisualObjectClass.UNKNOWN)
        )
        assertFalse(result.eligibleForRecognition)
        assertTrue(result.errors.contains("unknown_visual_object_class"))
    }

    @Test
    fun visualClassesCoverDistinctGameImageTypes() {
        val classes = listOf(
            VisualObjectClass.UI_ICON,
            VisualObjectClass.RESOURCE_ICON,
            VisualObjectClass.BUILDING,
            VisualObjectClass.CHARACTER,
            VisualObjectClass.HERO_PORTRAIT,
            VisualObjectClass.MAP_MARKER,
            VisualObjectClass.BUTTON,
            VisualObjectClass.EVENT_BADGE,
            VisualObjectClass.SCREEN_PANEL
        )
        assertEquals(classes.size, classes.distinct().size)
        assertFalse(classes.contains(VisualObjectClass.UNKNOWN))
    }

}
