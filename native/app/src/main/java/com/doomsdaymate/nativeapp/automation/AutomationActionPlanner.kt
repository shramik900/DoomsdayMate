package com.doomsdaymate.nativeapp.automation

/**
 * Converts requested work into an auditable plan. It never performs gestures.
 * Every item is evaluated independently so one unsafe task does not hide the
 * reason another task was skipped.
 */
object AutomationActionPlanner {
    data class Request(
        val id: String,
        val action: SafeActionGate.ActionType,
        val isFree: Boolean,
        val usesPremiumCurrency: Boolean = false,
        val squadIsBusy: Boolean = false
    )

    data class PlannedItem(
        val id: String,
        val action: SafeActionGate.ActionType,
        val allowed: Boolean,
        val reason: String
    )

    fun plan(
        requests: List<Request>,
        gameIsForeground: Boolean,
        verifiedScreen: VerifiedScreen?,
        foregroundPackage: String?,
        nowElapsedMs: Long
    ): List<PlannedItem> {
        return requests.map { request ->
            val decision = SafeActionGate.evaluateForPlanning(
                request.action,
                SafeActionGate.Context(
                    gameIsForeground = gameIsForeground,
                    homeScreenVerified = verifiedScreen != null,
                    isFreeAction = request.isFree,
                    usesPremiumCurrency = request.usesPremiumCurrency,
                    squadIsBusy = request.squadIsBusy,
                    verifiedScreen = verifiedScreen,
                    foregroundPackage = foregroundPackage,
                    nowElapsedMs = nowElapsedMs
                )
            )
            when (decision) {
                SafeActionGate.Decision.Allow -> PlannedItem(
                    request.id, request.action, true, "Разрешено политикой безопасности; требуется отдельное подтверждение исполнителя"
                )
                is SafeActionGate.Decision.Block -> PlannedItem(
                    request.id, request.action, false, decision.reason
                )
            }
        }
    }
}
