package dev.deftu.bettercloaks.editor.view

/** One vanilla `addBox` call: texture offset, origin and size in model pixels, inflation and mirror. */
@Suppress("LongParameterList") // mirrors CubeListBuilder.texOffs(...).addBox(...) one-to-one
class ModelCube(
    val u: Int,
    val v: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val width: Float,
    val height: Float,
    val depth: Float,
    val inflate: Float = 0f,
    val mirror: Boolean = false,
)
