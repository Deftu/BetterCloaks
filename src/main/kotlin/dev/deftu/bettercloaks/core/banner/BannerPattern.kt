package dev.deftu.bettercloaks.core.banner

/**
 * Patterns in OptiFine banner codes. [FIELD] fills the whole banner; [EMPTY] draws nothing. [texture] names
 * the vanilla mask under `textures/entity/banner/`, null where vanilla has none.
 */
enum class BannerPattern(val code: Char, val texture: String? = null, val optifineOnly: Boolean = false) {
    FIELD('a', "base"),
    BASE_DEXTER_CANTON('b', "square_bottom_left"),
    BORDURE('c', "border"),
    BASE_SINISTER_CANTON('d', "square_bottom_right"),
    FIELD_MASONED('e', "bricks"),
    BASE('f', "stripe_bottom"),
    CHEVRON('g', "triangle_bottom"),
    BASE_INDENTED('h', "triangles_bottom"),
    BORDURE_INDENTED('i', "curly_border"),
    SALTIRE('j', "cross"),
    CREEPER_CHARGE('k', "creeper"),
    PALE('l', "stripe_center"),
    BEND_SINISTER('m', "stripe_downleft"),
    BEND('n', "stripe_downright"),
    FLOWER_CHARGE('o', "flower"),
    GRADIENT('p', "gradient"),
    PER_FESS('q', "half_horizontal"),
    PER_BEND_SINISTER('r', "diagonal_left"),
    PALE_DEXTER('s', "stripe_left"),
    ROUNDEL('t', "circle"),
    EMPTY('u'),
    LOZENGE('v', "rhombus"),
    FESS('w', "stripe_middle"),
    PER_BEND_SINISTER_INVERTED('x', "diagonal_up_right"),
    PALE_SINISTER('y', "stripe_right"),
    CROSS('z', "straight_cross"),
    SKULL_CHARGE('A', "skull"),
    PALY('B', "small_stripes"),
    CHIEF_DEXTER_CANTON('C', "square_top_left"),
    CHIEF_SINISTER_CANTON('D', "square_top_right"),
    CHIEF('E', "stripe_top"),
    INVERTED_CHEVRON('F', "triangle_top"),
    CHIEF_INDENTED('G', "triangles_top"),
    PER_PALE('H', "half_vertical"),
    PER_BEND_INVERTED('I', "diagonal_up_left"),
    PER_BEND('J', "diagonal_right"),
    BASE_GRADIENT('K', "gradient_up"),
    PER_FESS_INVERTED('L', "half_horizontal_bottom"),
    PER_PALE_INVERTED('M', "half_vertical_right"),
    GLOBE('N', "globe"),
    SNOUT('O', "piglin"),
    FLOW('P', "flow"),
    GUSTER('Q', "guster"),
    OPTIFINE('4', optifineOnly = true),
    OPTIFINE_SHADOW('5', optifineOnly = true),
    PER_CHIEF_CHEVRON_INVERTED('6', optifineOnly = true),
    PER_BASE_CHEVRON_INVERTED('7', optifineOnly = true),
    NETHER_STAR('8', optifineOnly = true),
    HEART('9', optifineOnly = true);

    val langKey = "bettercloaks.banner.pattern.${name.lowercase()}"

    companion object {
        // The livzmc generator writes Guster as V, which OptiFine's renderer draws as nothing. Reading it as an
        // empty layer keeps those capes loadable and looking the same.
        private const val LEGACY_GUSTER = 'V'

        private val byCode = arrayOfNulls<BannerPattern>(128).also { table ->
            entries.forEach { table[it.code.code] = it }
            table[LEGACY_GUSTER.code] = EMPTY
        }

        fun byCode(code: Char): BannerPattern? = byCode.getOrNull(code.code)
    }
}
