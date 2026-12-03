package com.minicast.app.eye

import com.minicast.app.bluetooth.FaceMood

enum class FaceButtonAction {
    HAPPY,
    SAD,
    ANGRY,
    SLEEPY,
    SURPRISED,
    LOVE,
    LOOK_LEFT,
    LOOK_RIGHT,
    BLINK
}

data class FaceButtonSpec(
    val action: FaceButtonAction,
    val label: String,
    val mood: FaceMood? = null
)

class ExpressionManager {
    val gridButtons: List<FaceButtonSpec> = listOf(
        FaceButtonSpec(FaceButtonAction.HAPPY, "HAPPY", FaceMood.HAPPY),
        FaceButtonSpec(FaceButtonAction.SAD, "SAD", FaceMood.SAD),
        FaceButtonSpec(FaceButtonAction.ANGRY, "ANGRY", FaceMood.ANGRY),
        FaceButtonSpec(FaceButtonAction.SLEEPY, "SLEEPY", FaceMood.SLEEPY),
        FaceButtonSpec(FaceButtonAction.SURPRISED, "SURPRISED", FaceMood.SURPRISED),
        FaceButtonSpec(FaceButtonAction.LOVE, "LOVE", FaceMood.LOVE),
        FaceButtonSpec(FaceButtonAction.LOOK_LEFT, "LOOK LEFT"),
        FaceButtonSpec(FaceButtonAction.LOOK_RIGHT, "LOOK RIGHT"),
        FaceButtonSpec(FaceButtonAction.BLINK, "BLINK")
    )
}
