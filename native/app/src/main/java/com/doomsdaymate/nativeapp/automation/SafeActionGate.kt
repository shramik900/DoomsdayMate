package com.doomsdaymate.nativeapp.automation

/**
 * Final fail-closed policy for game interaction.
 * A screen OCR candidate is not proof: every action requires a fresh,
 * high-confidence screen verification bound to the current foreground package.
 */
object SafeActionGate {
    enum class ActionType {
        COLLECT_FREE_REWARD,
        START_RESOURCE_MARCH,
        START_ZOMBIE_HUNT,
        SPEND_RESOURCE,
        RECALL_SQUAD
    }

    data class Context(
        val gameIsForeground: Boolean,
        val homeScreenVerified: Boolean,
        val isFreeAction: Boolean,
        val usesPremiumCurrency: Boolean = false,
        val squadIsBusy: Boolean = false,
        val verifiedScreen: VerifiedScreen? = null,
        val foregroundPackage: String? = null,
        val nowElapsedMs: Long = 0L,
        /** True only after the user explicitly confirms this exact pending action. */
        val userConfirmed: Boolean = false
    )

    sealed class Decision {
        object Allow : Decision()
        data class Block(val reason: String) : Decision()
    }

    /**
     * Evaluates whether an action may be proposed in a plan. Planning never
     * dispatches gestures, so user confirmation is intentionally checked only
     * by [evaluate] at the final execution boundary.
     */
    fun evaluateForPlanning(action: ActionType, context: Context): Decision =
        evaluateInternal(action, context, requireUserConfirmation = false)

    /** Final execution check: explicit confirmation is mandatory. */
    fun evaluate(action: ActionType, context: Context): Decision =
        evaluateInternal(action, context, requireUserConfirmation = true)

    private fun evaluateInternal(
        action: ActionType,
        context: Context,
        requireUserConfirmation: Boolean
    ): Decision {
        if (!context.gameIsForeground) return Decision.Block("Игра не на переднем плане")
        if (!context.homeScreenVerified ||
            context.verifiedScreen?.isFreshFor(context.foregroundPackage, context.nowElapsedMs) != true
        ) {
            return Decision.Block("Экран игры не подтверждён или проверка устарела")
        }
        if (requireUserConfirmation && !context.userConfirmed) {
            return Decision.Block("Нужно явное подтверждение пользователя")
        }
        if (action == ActionType.RECALL_SQUAD) {
            return Decision.Block("Отзыв отряда запрещён")
        }
        val requiredScreen = when (action) {
            ActionType.COLLECT_FREE_REWARD -> "home"
            ActionType.START_RESOURCE_MARCH, ActionType.START_ZOMBIE_HUNT -> "world_map"
            ActionType.SPEND_RESOURCE, ActionType.RECALL_SQUAD -> null
        }
        if (requiredScreen == null || context.verifiedScreen?.screenId != requiredScreen) {
            return Decision.Block("Это действие запрещено на текущем экране")
        }
        if (action == ActionType.SPEND_RESOURCE || !context.isFreeAction ||
            context.usesPremiumCurrency
        ) {
            return Decision.Block("Действие может потратить ресурсы")
        }
        if ((action == ActionType.START_RESOURCE_MARCH ||
                action == ActionType.START_ZOMBIE_HUNT) && context.squadIsBusy
        ) {
            return Decision.Block("Отряд занят — действие пропущено")
        }
        return Decision.Allow
    }
}
