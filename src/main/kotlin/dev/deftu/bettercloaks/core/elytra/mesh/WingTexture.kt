package dev.deftu.bettercloaks.core.elytra.mesh

// Vanilla's box layout for a wing. Columns are counted from the wing's inner edge: up on the outside, down everywhere else.
internal object WingTexture {
    const val COLUMNS = 10
    const val ROWS = 20
    const val FIRST_V = 2f
    const val LAST_V = FIRST_V + ROWS

    const val OUTSIDE_U = 36f
    const val INSIDE_U = 34f
    const val OUTER_EDGE_U = 22f
    const val TOP_U = 34f
    const val BOTTOM_U = 44f

    // Vanilla stretches the texels over its grown 12 × 22 pixel box.
    const val TEXEL_WIDTH = 1.2f
    const val TEXEL_HEIGHT = 1.1f
}
