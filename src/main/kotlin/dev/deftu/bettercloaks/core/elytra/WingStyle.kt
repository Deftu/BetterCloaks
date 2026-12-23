package dev.deftu.bettercloaks.core.elytra

class WingStyle(
    val look: WingLook,
    val feel: WingFeel,
    val fitted: Boolean,
    /** In model pixels. The vanilla look ignores it. */
    val thickness: Float,
) {
    /** False when vanilla should pose and draw the wings, apart from the closer fit. */
    val active = look != WingLook.VANILLA || !feel.still

    companion object {
        val VANILLA = WingStyle(WingLook.VANILLA, WingFeelPreset.VANILLA.feel, fitted = false, thickness = 1f)
    }
}
