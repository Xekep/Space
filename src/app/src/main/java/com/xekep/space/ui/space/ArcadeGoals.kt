package com.xekep.space.ui.space

import com.xekep.space.R
import androidx.compose.ui.graphics.Color

enum class ArcadeGoal(val label: Int, val description: Int) {
    Intercept(R.string.goal_intercept,R.string.goal_intercept_help),
    Giant(R.string.goal_giant,R.string.goal_giant_help),
    Convoy(R.string.goal_convoy,R.string.goal_convoy_help),
    Twenty(R.string.goal_twenty,R.string.goal_twenty_help);
    fun earned(run: ArcadeSession): Boolean = when (this) {
        Intercept -> run.destroyed > 0
        Giant -> run.challenge?.let { it.rewarded && !it.failed } == true
        Convoy -> run.convoy?.status == ConvoyStatus.Delivered
        Twenty -> run.campaignCleared
    }
}

internal val ArcadeGoal.paint: Color get() = when (this) {
    ArcadeGoal.Intercept -> Color(0xFF4BF5D1)
    ArcadeGoal.Giant -> Color(0xFFFF6F8C)
    ArcadeGoal.Convoy -> Color(0xFFC5A0FF)
    ArcadeGoal.Twenty -> Color(0xFFFFD557)
}
