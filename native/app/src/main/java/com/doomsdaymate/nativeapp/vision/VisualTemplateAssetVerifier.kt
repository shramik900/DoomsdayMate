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
 * This verifies provenance metadata, file format, size, dimensions and SHA-256 integrity.
 * It does not identify the pictured object and never grants permission to tap.
 */
object VisualTemplateAssetVerifier {
    const val MAX_ASSET_BYTES: Int = 8 * 1024 * 1024
    const val MAX_IMAGE_DIMENSION: Int = 4096
    const val MAX_IMAGE_PIXELS: Long = 16_777_216L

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
            } else {
                if (!hasMatchingExtension(record.assetPath, format)) {
                    errors += "template_asset_extension_mismatch"
                }
                val dimensions = readDimensions(bytes, format)
                if (dimensions == null) {
                    errors += "invalid_template_image_dimensions"
                } else {
                    val (width, height) = dimensions
                    if (width !in 1..MAX_IMAGE_DIMENSION ||
                        height !in 1..MAX_IMAGE_DIMENSION ||
                        width.toLong() * height.toLong() > MAX_IMAGE_PIXELS
                    ) {
                        errors += "template_asset_dimensions_out_of_range"
                    }
                }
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

    private fun readDimensions(bytes: ByteArray, format: String): Pair<Int, Int>? =
        when (format) {
            "png" -> readPngDimensions(bytes)
            "jpeg" -> readJpegDimensions(bytes)
            "webp" -> readWebpDimensions(bytes)
            else -> null
        }

    private fun readPngDimensions(bytes: ByteArray): Pair<Int, Int>? {
        if (bytes.size < 24 || bytes.copyOfRange(12, 16).decodeToString() != "IHDR") return null
        return readBigEndianInt(bytes, 16)?.let { width ->
            readBigEndianInt(bytes, 20)?.let { height -> width to height }
        }
    }

    private fun readJpegDimensions(bytes: ByteArray): Pair<Int, Int>? {
        var offset = 2
        while (offset + 3 < bytes.size) {
            while (offset < bytes.size && unsigned(bytes[offset]) != 0xFF) offset++
            while (offset < bytes.size && unsigned(bytes[offset]) == 0xFF) offset++
            if (offset >= bytes.size) return null
            val marker = unsigned(bytes[offset++])
            if (marker == 0xD9 || marker == 0xDA) return null
            if (marker in 0xD0..0xD7 || marker == 0x01) continue
            if (offset + 1 >= bytes.size) return null
            val segmentLength = (unsigned(bytes[offset]) shl 8) or unsigned(bytes[offset + 1])
            if (segmentLength < 2 || offset + segmentLength > bytes.size) return null
            if (marker in setOf(0xC0, 0xC1, 0xC2, 0xC3, 0xC5, 0xC6, 0xC7, 0xC9, 0xCA, 0xCB, 0xCD, 0xCE, 0xCF)) {
                if (segmentLength < 7) return null
                val height = (unsigned(bytes[offset + 3]) shl 8) or unsigned(bytes[offset + 4])
                val width = (unsigned(bytes[offset + 5]) shl 8) or unsigned(bytes[offset + 6])
                return width to height
            }
            offset += segmentLength
        }
        return null
    }

    private fun readWebpDimensions(bytes: ByteArray): Pair<Int, Int>? {
        if (bytes.size < 30) return null
        val chunk = bytes.copyOfRange(12, 16).decodeToString()
        return when (chunk) {
            "VP8X" -> {
                val width = 1 + unsigned(bytes[24]) + (unsigned(bytes[25]) shl 8) + (unsigned(bytes[26]) shl 16)
                val height = 1 + unsigned(bytes[27]) + (unsigned(bytes[28]) shl 8) + (unsigned(bytes[29]) shl 16)
                width to height
            }
            "VP8L" -> {
                if (unsigned(bytes[20]) != 0x2F) return null
                val b1 = unsigned(bytes[21]); val b2 = unsigned(bytes[22])
                val b3 = unsigned(bytes[23]); val b4 = unsigned(bytes[24])
                val width = 1 + b1 + ((b2 and 0x3F) shl 8)
                val height = 1 + ((b2 shr 6) and 0x03) + (b3 shl 2) + ((b4 and 0x0F) shl 10)
                width to height
            }
            "VP8 " -> {
                if (bytes.size < 30 || unsigned(bytes[23]) != 0x9D ||
                    unsigned(bytes[24]) != 0x01 || unsigned(bytes[25]) != 0x2A
                ) return null
                val width = (unsigned(bytes[26]) or (unsigned(bytes[27]) shl 8)) and 0x3FFF
                val height = (unsigned(bytes[28]) or (unsigned(bytes[29]) shl 8)) and 0x3FFF
                width to height
            }
            else -> null
        }
    }

    private fun readBigEndianInt(bytes: ByteArray, offset: Int): Int? {
        if (offset < 0 || offset + 3 >= bytes.size) return null
        return (unsigned(bytes[offset]) shl 24) or
            (unsigned(bytes[offset + 1]) shl 16) or
            (unsigned(bytes[offset + 2]) shl 8) or
            unsigned(bytes[offset + 3])
    }

    private fun unsigned(value: Byte): Int = value.toInt() and 0xFF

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
