package dev.deftu.bettercloaks.core.physics

enum class ClothLod {
    FULL,
    REDUCED,
    FROZEN;

    companion object {
        fun of(distanceSq: Double, fullDistance: Float, motionDistance: Float): ClothLod = when {
            distanceSq <= fullDistance.toDouble() * fullDistance -> FULL
            distanceSq <= motionDistance.toDouble() * motionDistance -> REDUCED
            else -> FROZEN
        }

        fun reducedCols(cols: Int) = maxOf(2, (cols + 1) / 2)

        fun reducedRows(rows: Int) = maxOf(MIN_REDUCED_ROWS, (rows + 1) / 2)

        private const val MIN_REDUCED_ROWS = 4
    }
}
