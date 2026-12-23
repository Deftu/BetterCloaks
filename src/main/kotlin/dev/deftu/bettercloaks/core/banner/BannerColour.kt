package dev.deftu.bettercloaks.core.banner

/**
 * Colours in OptiFine banner codes. `a`–`p` are the vanilla dyes in legacy damage order with their
 * texture colours; the rest only exist on OptiFine capes.
 */
@Suppress("MagicNumber") // colour table
enum class BannerColour(val code: Char, val argb: Int, val optifineOnly: Boolean = true) {
    BLACK('a', 0xFF1D1D21.toInt(), false),
    RED('b', 0xFFB02E26.toInt(), false),
    GREEN('c', 0xFF5E7C16.toInt(), false),
    BROWN('d', 0xFF835432.toInt(), false),
    BLUE('e', 0xFF3C44AA.toInt(), false),
    PURPLE('f', 0xFF8932B8.toInt(), false),
    CYAN('g', 0xFF169C9C.toInt(), false),
    LIGHT_GRAY('h', 0xFF9D9D97.toInt(), false),
    GRAY('i', 0xFF474F52.toInt(), false),
    PINK('j', 0xFFF38BAA.toInt(), false),
    LIME('k', 0xFF80C71F.toInt(), false),
    YELLOW('l', 0xFFFED83D.toInt(), false),
    LIGHT_BLUE('m', 0xFF3AB3DA.toInt(), false),
    MAGENTA('n', 0xFFC74EBD.toInt(), false),
    ORANGE('o', 0xFFF9801D.toInt(), false),
    WHITE('p', 0xFFF9FFFE.toInt(), false),
    JET('q', 0xFF383838.toInt()),
    METALLIC_SUNBURST('r', 0xFFA8781C.toInt()),
    INDIA_GREEN('s', 0xFF208219.toInt()),
    VEGAS_GOLD('t', 0xFFAB9B35.toInt()),
    STAR_COMMAND_BLUE('u', 0xFF2E77AB.toInt()),
    FANDANGO('v', 0xFFAB2C87.toInt()),
    MEDIUM_SEA_GREEN('w', 0xFF44AD79.toInt()),
    PALE_GRAY('x', 0xFFCFCFCF.toInt()),
    SONIC_SILVER('y', 0xFF787878.toInt()),
    STRAWBERRY_BLONDE('z', 0xFFFF936B.toInt()),
    STRONG_LIME_GREEN('A', 0xFF32C739.toInt()),
    GAMBOGE('B', 0xFFD99A2E.toInt()),
    ROYAL_BLUE('C', 0xFF5571FA.toInt()),
    BLUE_VIOLET('D', 0xFF884AD9.toInt()),
    MEDIUM_AQUAMARINE('E', 0xFF3BD9A7.toInt()),
    LIGHT_GOLDENROD_YELLOW('F', 0xFFF0F0CC.toInt()),
    PRUNE('G', 0xFF5C1C1C.toInt()),
    RED_OCHER('H', 0xFF882D2D.toInt()),
    BUD_GREEN('I', 0xFF74AB68.toInt()),
    BRIGHT_GAMBOGE('J', 0xFFE29F00.toInt()),
    SHADOW_BLUE('K', 0xFF688DAB.toInt()),
    PEARLY_PURPLE('L', 0xFFAB689E.toInt()),
    POLISHED_PINE('M', 0xFF68AB95.toInt()),
    MIDDLE_BLUE_PURPLE('N', 0xFF7B68AA.toInt()),
    BRIGHT_LILAC('O', 0xFFFF9CEB.toInt()),
    MELON('P', 0xFFFFAF9C.toInt()),
    MINT_GREEN('Q', 0xFFAEFF9C.toInt()),
    DEEP_CHAMPAGNE('R', 0xFFFFD99C.toInt()),
    BABY_BLUE_EYES('S', 0xFF9CD2FF.toInt()),
    MAXIMUM_BLUE_PURPLE('T', 0xFFB89CFF.toInt()),
    AQUAMARINE('U', 0xFF9CFFDE.toInt()),
    CANARY('V', 0xFFFFF89C.toInt());

    val langKey = "bettercloaks.banner.colour.${name.lowercase()}"

    companion object {
        val VANILLA = entries.filter { !it.optifineOnly }
        val OPTIFINE_ONLY = entries.filter { it.optifineOnly }
        private val byCode = arrayOfNulls<BannerColour>(128).also { table -> entries.forEach { table[it.code.code] = it } }

        fun byCode(code: Char): BannerColour? = byCode.getOrNull(code.code)
    }
}
