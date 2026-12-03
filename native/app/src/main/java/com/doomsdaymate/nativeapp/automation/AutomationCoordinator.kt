package com.doomsdaymate.nativeapp.automation

/**
 * Deterministic, fail-closed orchestration state machine.
 * OCR is treated as a hint only and can never issue VerifiedScreen proof.
 */
object AutomationCoordinator {
    enum class State {
        IDLE,
        WAITING_FOR_GAME,
        NEED_SCREEN_PERMISSION,
        ANALYZING,
        HOME_CANDIDATE,
        PAUSED_UNKNOWN,
        VERIFIED_SCREEN
    }

    data class Input(
        val gamePackage: String?,
        val foregroundPackage: String?,
        val screenPermissionGranted: Boolean,
        val captureRunning: Boolean,
        val ocrCandidate: Boolean,
        val verifiedScreen: VerifiedScreen? = null,
        val nowElapsedMs: Long = 0L
    )

    data class Snapshot(
        val state: State,
        val message: String,
        val mayPlanActions: Boolean
    )

    fun update(input: Input): Snapshot {
        val game = input.gamePackage?.takeIf { it.isNotBlank() }
            ?: return Snapshot(State.IDLE, "Игра не выбрана", false)

        if (input.foregroundPackage != game) {
            return Snapshot(State.WAITING_FOR_GAME, "Ожидание запуска игры", false)
        }
        if (!input.screenPermissionGranted) {
            return Snapshot(State.NEED_SCREEN_PERMISSION, "Нужно разрешение на захват экрана", false)
        }
        if (!input.captureRunning) {
            return Snapshot(State.ANALYZING, "Ожидание запуска анализа экрана", false)
        }

        val proof = input.verifiedScreen
        if (proof != null && proof.isFreshFor(game, input.nowElapsedMs)) {
            return Snapshot(State.VERIFIED_SCREEN, "Экран подтверждён; можно проверять безопасные действия", true)
        }
        if (input.ocrCandidate) {
            return Snapshot(State.HOME_CANDIDATE, "Похоже на главный экран; OCR не подтверждает его для нажатий", false)
        }
        return Snapshot(State.PAUSED_UNKNOWN, "Экран не распознан; автоматические действия остановлены", false)
    }
}
