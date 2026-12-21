package dev.deftu.bettercloaks.config

import dev.deftu.bettercloaks.core.physics.CapeStyle

class CapeSettings(
    val enabled: Boolean,
    val style: CapeStyle,
    val windStrength: Float,
    val fullDetailDistance: Float,
    val motionDistance: Float,
    val sources: IntArray,
)
