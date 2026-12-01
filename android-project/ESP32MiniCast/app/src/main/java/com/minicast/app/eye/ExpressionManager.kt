package com.minicast.app.eye

import androidx.compose.ui.graphics.Color
import com.minicast.app.bluetooth.EyeExpression
import com.minicast.app.ui.theme.ElectricCyan
import com.minicast.app.ui.theme.StatusAmber

data class ExpressionMeta(
    val expression: EyeExpression,
    val title: String,
    val subtitle: String,
    val accentColor: Color
)

class ExpressionManager {
    val allExpressions: List<ExpressionMeta> = listOf(
        ExpressionMeta(EyeExpression.NEUTRAL, "Neutral", "Calm natural blink and gaze", ElectricCyan),
        ExpressionMeta(EyeExpression.HAPPY, "Happy", "Warm curved lower squint", ElectricCyan),
        ExpressionMeta(EyeExpression.EXCITED, "Excited", "Wide bright alert pupil", ElectricCyan),
        ExpressionMeta(EyeExpression.CURIOUS, "Curious", "Tilted attentive side glance", StatusAmber),
        ExpressionMeta(EyeExpression.SLEEPY, "Sleepy", "Heavy half-closed eyelids", ElectricCyan),
        ExpressionMeta(EyeExpression.SURPRISED, "Surprised", "Tall wide sclera, pinpoint pupil", ElectricCyan),
        ExpressionMeta(EyeExpression.SAD, "Sad", "Drooping outer brow corners", ElectricCyan),
        ExpressionMeta(EyeExpression.ANGRY, "Angry", "Sharply angled furrowed brow", ElectricCyan)
    )

    companion object {
        fun colorFor(expr: EyeExpression): Color = when (expr) {
            EyeExpression.CURIOUS -> StatusAmber
            EyeExpression.NEUTRAL -> ElectricCyan
            else -> ElectricCyan
        }
    }
}
