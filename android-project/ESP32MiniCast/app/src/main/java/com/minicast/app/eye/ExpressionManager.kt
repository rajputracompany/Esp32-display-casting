package com.minicast.app.eye

import com.minicast.app.bluetooth.EyeExpression

data class ExpressionPreset(
    val expression: EyeExpression,
    val title: String
)

class ExpressionManager {
    val allExpressions: List<ExpressionPreset> = listOf(
        ExpressionPreset(EyeExpression.NEUTRAL, "NEUTRAL"),
        ExpressionPreset(EyeExpression.HAPPY, "HAPPY"),
        ExpressionPreset(EyeExpression.EXCITED, "EXCITED"),
        ExpressionPreset(EyeExpression.CURIOUS, "CURIOUS"),
        ExpressionPreset(EyeExpression.SLEEPY, "SLEEPY"),
        ExpressionPreset(EyeExpression.SURPRISED, "SURPRISED"),
        ExpressionPreset(EyeExpression.SAD, "SAD"),
        ExpressionPreset(EyeExpression.ANGRY, "ANGRY")
    )
}
