package dev.deftu.bettercloaks.core.banner

enum class BannerVAlign(val code: Char) {
    SCALE('s'),
    TOP('t'),
    MIDDLE('m'),
    BOTTOM('b');

    val langKey = "bettercloaks.banner.valign.${name.lowercase()}"

    companion object {
        private val byCode = arrayOfNulls<BannerVAlign>(128).also { table -> entries.forEach { table[it.code.code] = it } }

        fun byCode(code: Char): BannerVAlign? = byCode.getOrNull(code.code)
    }
}
