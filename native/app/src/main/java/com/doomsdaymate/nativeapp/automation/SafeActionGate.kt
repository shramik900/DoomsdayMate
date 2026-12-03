package com.doomsdaymate.nativeapp.automation

/**
 * Final fail-closed policy for any future game interaction.
 * This policy does not perform gestures; callers must obtain fresh screen verification first.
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
        val squadIsBusy: Boolean = false
    )

    sealed class Decision {
        object Allow : Decision()
        data class Block(val reason: String) : Decision()
    }

    fun evaluate(action: ActionType, context: Context): Decision {
        if (!context.gameIsForeground) return Decision.Block("Игра не на переднем плане")
        if (!context.homeScreenVerified) return Decision.Block("Экран игры не подтверждён")
        if (action == ActionType.RECALL_SQUAD) {
            return Decision.Block("Отзыв отряда запрещён")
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
