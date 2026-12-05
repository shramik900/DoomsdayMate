package com.doomsdaymate.nativeapp.vision

/**
 * OCR-only button hints. These coordinates are informational and MUST NOT authorize a tap.
 * A candidate still requires screen proof and an explicit safe-action decision.
 */
data class DetectedTextRegion(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

data class ButtonCandidate(
    val label: String,
    val centerX: Int,
    val centerY: Int,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

object ButtonCandidateDetector {
    private val knownLabels = listOf(
        "Собрать", "Collect",
        "Claim", "Получить", "Забрать", "Gather",
        "Исследовать", "Research",
        "Улучшить", "Upgrade",
        "Строить", "Build",
        "Тренировать", "Train",
        "Лечить", "Heal",
        "Отправить", "Send",
        "Открыть", "Open",
        "Продолжить", "Continue",
        "Бесплатно", "Free",
        "Ускорить", "Speed Up",
        "Разведать", "Scout",
        "Атаковать", "Attack",
        "Помощь", "Help",
        "Принять", "Accept",
        "Подтвердить", "Confirm",
        "Завершить", "Complete",
        "Активировать", "Activate",
        "Войти", "Enter",
        "Отмена", "Cancel"
    )

    fun detect(regions: List<DetectedTextRegion>, screenWidth: Int, screenHeight: Int): List<ButtonCandidate> {
        if (screenWidth <= 0 || screenHeight <= 0) return emptyList()
        return regions.mapNotNull { region ->
            val boundsValid = region.left >= 0 && region.top >= 0 &&
                region.right > region.left && region.bottom > region.top &&
                region.right <= screenWidth && region.bottom <= screenHeight
            if (!boundsValid) return@mapNotNull null

            val normalized = normalize(region.text)
            val tokens = normalized.split(' ').filter { it.isNotBlank() }
            val matched = knownLabels.firstOrNull { target ->
                val targetTokens = normalize(target).split(' ')
                containsPhrase(tokens, targetTokens)
            } ?: return@mapNotNull null

            ButtonCandidate(
                label = matched,
                centerX = region.left + (region.right - region.left) / 2,
                centerY = region.top + (region.bottom - region.top) / 2,
                left = region.left,
                top = region.top,
                right = region.right,
                bottom = region.bottom
            )
        }.distinctBy { "${it.label}:${it.centerX}:${it.centerY}" }
    }

    private fun containsPhrase(tokens: List<String>, target: List<String>): Boolean {
        if (target.isEmpty() || tokens.size < target.size) return false
        return tokens.indices.any { start ->
            if (start + target.size > tokens.size) return@any false
            target.indices.all { offset ->
                val actual = tokens[start + offset]
                val expected = target[offset]
                actual == expected || isLikelyOcrTypo(actual, expected)
            }
        }
    }

    /**
     * Allows one character substitution/insertion/deletion only for long words.
     * Short labels stay exact to avoid turning ordinary UI text into button hints.
     */
    private fun isLikelyOcrTypo(actual: String, expected: String): Boolean {
        if (actual.length < 6 || expected.length < 6) return false
        if (kotlin.math.abs(actual.length - expected.length) > 1) return false
        return editDistanceAtMostOne(actual, expected)
    }

    private fun editDistanceAtMostOne(first: String, second: String): Boolean {
        var i = 0
        var j = 0
        var edits = 0
        while (i < first.length && j < second.length) {
            if (first[i] == second[j]) {
                i++
                j++
            } else {
                edits++
                if (edits > 1) return false
                when {
                    first.length > second.length -> i++
                    second.length > first.length -> j++
                    else -> { i++; j++ }
                }
            }
        }
        if (i < first.length || j < second.length) edits++
        return edits <= 1
    }

    private fun normalize(value: String): String =
        value.lowercase()
            .replace('ё', 'е')
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
}
