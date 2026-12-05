package com.doomsdaymate.nativeapp.vision

import java.net.URI
import java.util.Locale

enum class VisualAssetSourceKind {
    OFFICIAL_GAME,
    COMMUNITY_GUIDE,
    THIRD_PARTY_BOT,
    USER_CAPTURE,
    IN_GAME_CAPTURE
}

enum class VisualAssetPermission {
    REDISTRIBUTION_ALLOWED,
    REFERENCE_ONLY,
    UNKNOWN,
    RESTRICTED
}

enum class VisualAssetReviewStatus {
    REVIEWED,
    UNREVIEWED,
    REJECTED
}

/** Semantic class of a visual object; UNKNOWN is documentation-only. */
enum class VisualObjectClass {
    UI_ICON,
    RESOURCE_ICON,
    BUILDING,
    CHARACTER,
    HERO_PORTRAIT,
    MAP_MARKER,
    BUTTON,
    EVENT_BADGE,
    SCREEN_PANEL,
    UNKNOWN
}

/**
 * Provenance record for a visual template.
 *
 * A record is metadata only: the referenced bitmap must be supplied separately.
 * Third-party bot screenshots can be researched, but must not enter the runtime
 * recognition catalog unless redistribution permission is explicit.
 */
data class VisualTemplateRecord(
    val templateId: String,
    val screenId: String,
    val objectLabel: String,
    val objectClass: VisualObjectClass = VisualObjectClass.UNKNOWN,
    val assetPath: String,
    val gameVersion: String,
    val locale: String?,
    val sourceKind: VisualAssetSourceKind,
    val sourceName: String,
    val sourceUrl: String,
    val sourceVersion: String?,
    val sha256: String,
    val permission: VisualAssetPermission,
    val reviewStatus: VisualAssetReviewStatus,
    val minimumConfidence: Float = 0.95f
)

data class VisualTemplateValidation(
    val templateId: String,
    val errors: List<String>,
    val eligibleForRecognition: Boolean
)

object VisualTemplateCatalog {
    private val idPattern = Regex("[a-z0-9][a-z0-9._-]{1,79}")
    private val sha256Pattern = Regex("[a-fA-F0-9]{64}")

    fun validate(record: VisualTemplateRecord): VisualTemplateValidation {
        val errors = mutableListOf<String>()

        if (!idPattern.matches(record.templateId)) errors += "invalid_template_id"
        if (!idPattern.matches(record.screenId)) errors += "invalid_screen_id"
        if (record.objectLabel.isBlank()) errors += "missing_object_label"
        if (record.objectClass == VisualObjectClass.UNKNOWN) errors += "unknown_visual_object_class"
        if (!isSafeAssetPath(record.assetPath)) errors += "invalid_asset_path"
        if (record.gameVersion.isBlank()) errors += "missing_game_version"
        if (record.sourceName.isBlank()) errors += "missing_source_name"
        if (!isHttpsUrl(record.sourceUrl)) errors += "source_url_must_be_https"
        if (record.sourceVersion.isNullOrBlank()) errors += "missing_source_version"
        if (!sha256Pattern.matches(record.sha256)) errors += "invalid_sha256"
        if (!record.minimumConfidence.isFinite() ||
            record.minimumConfidence !in 0.80f..1.0f
        ) {
            errors += "invalid_minimum_confidence"
        }
        if (record.locale != null && record.locale.isBlank()) errors += "invalid_locale"

        if (record.sourceKind == VisualAssetSourceKind.THIRD_PARTY_BOT &&
            record.permission != VisualAssetPermission.REDISTRIBUTION_ALLOWED
        ) {
            errors += "third_party_bot_asset_not_cleared_for_redistribution"
        }

        val eligible = errors.isEmpty() &&
            record.permission == VisualAssetPermission.REDISTRIBUTION_ALLOWED &&
            record.reviewStatus == VisualAssetReviewStatus.REVIEWED

        return VisualTemplateValidation(record.templateId, errors, eligible)
    }

    fun validateCatalog(records: List<VisualTemplateRecord>): List<VisualTemplateValidation> {
        val duplicateIds = records.groupingBy { it.templateId }.eachCount()
            .filterValues { it > 1 }.keys
        val duplicatePaths = records.groupingBy { it.assetPath }.eachCount()
            .filterValues { it > 1 }.keys

        return records.map { record ->
            val base = validate(record)
            val errors = base.errors.toMutableList()
            if (record.templateId in duplicateIds) errors += "duplicate_template_id"
            if (record.assetPath in duplicatePaths) errors += "duplicate_asset_path"
            base.copy(
                errors = errors,
                eligibleForRecognition = base.eligibleForRecognition && errors.isEmpty()
            )
        }
    }

    fun isEligibleForRecognition(record: VisualTemplateRecord): Boolean =
        validate(record).eligibleForRecognition

    private fun isSafeAssetPath(path: String): Boolean {
        if (!path.startsWith("visual-templates/")) return false
        if (path.startsWith("/") || '\\' in path) return false
        val segments = path.split('/')
        return segments.size >= 2 && segments.all {
            it.isNotBlank() && it != "." && it != ".." &&
                it.all { char -> char.isLetterOrDigit() || char in "._-" }
        }
    }

    private fun isHttpsUrl(value: String): Boolean {
        val uri = runCatching { URI(value) }.getOrNull() ?: return false
        return uri.scheme?.lowercase(Locale.ROOT) == "https" &&
            !uri.host.isNullOrBlank() && uri.userInfo == null
    }
}
