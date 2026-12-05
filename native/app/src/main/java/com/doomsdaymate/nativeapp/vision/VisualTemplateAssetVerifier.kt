package com.doomsdaymate.nativeapp.vision

import java.security.MessageDigest
import java.util.Locale

data class VisualTemplateAssetVerification(
    val templateId: String,
    val errors: List<String>,
    val eligibleForRecognition: Boolean
)

/**
 * Checks the bytes behind a template record before an image is decoded or matched.
 *
 * This verifies provenance metadata, file format, size and SHA-256 integrity.
 * It does not identify the pictured object and never grants permission to tap it.
 */
object VisualTemplateAssetVerifier {
    const val MAX_ASSET_BYTES: Int = 8 * 1024 * 1024

    fun verify(record: VisualTemplateRecord, bytes: ByteArray): VisualTemplateAssetVerification =
        verifyRecord(record, bytes, VisualTemplateCatalog.validate(record).errors)

    fun verifyCatalog(
        records: List<VisualTemplateRecord>,
        assetsByPath: Map<String, ByteArray>
    ): List<VisualTemplateAssetVerification> {
        val metadata = VisualTemplateCatalog.validateCatalog(records)
        return records.mapIndexed { index, record ->
            val bytes = assetsByPath[record.assetPath]
            val extraErrors = metadata[index].errors
            if (bytes == null) {
                VisualTemplateAssetVerification(
                    templateId = record.templateId,
                    errors = (extraErrors + "template_asset_missing").distinct(),
                    eligibleForRecognition = false
                )
            } else {
                verifyRecord(record, bytes, extraErrors)
            }
        }
    }

    private fun verifyRecord(
        record: VisualTemplateRecord,
        bytes: ByteArray,
        metadataErrors: List<String>
    ): VisualTemplateAssetVerification {
        val errors = metadataErrors.toMutableList()
        if (bytes.isEmpty()) {
            errors += "template_asset_empty"
        } else {
            if (bytes.size > MAX_ASSET_BYTES) errors += "template_asset_too_large"
            val format = detectFormat(bytes)
            if (format == null) {
                errors += "unsupported_template_image_format"
            } else if (!hasMatchingExtension(record.assetPath, format)) {
                errors += "template_asset_extension_mismatch"
            }
            if (!record.sha256.matches(Regex("[a-fA-F0-9]{64}")) ||
                sha256(bytes) != record.sha256.lowercase(Locale.ROOT)
            ) {
                errors += "template_asset_sha256_mismatch"
            }
        }
        val uniqueErrors = errors.distinct()
        return VisualTemplateAssetVerification(
            templateId = record.templateId,
            errors = uniqueErrors,
            eligibleForRecognition = uniqueErrors.isEmpty() &&
                VisualTemplateCatalog.isEligibleForRecognition(record)
        )
    }

    private fun detectFormat(bytes: ByteArray): String? {
        if (bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() &&
            bytes[4] == 0x0D.toByte() && bytes[5] == 0x0A.toByte() &&
            bytes[6] == 0x1A.toByte() && bytes[7] == 0x0A.toByte()
        ) return "png"
        if (bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()
        ) return "jpeg"
        if (bytes.size >= 12 &&
            bytes.copyOfRange(0, 4).decodeToString() == "RIFF" &&
            bytes.copyOfRange(8, 12).decodeToString() == "WEBP"
        ) return "webp"
        return null
    }

    private fun hasMatchingExtension(path: String, format: String): Boolean {
        val extension = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (format) {
            "jpeg" -> extension == "jpg" || extension == "jpeg"
            else -> extension == format
        }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
            (it.toInt() and 0xff).toString(16).padStart(2, '0')
        }
}
