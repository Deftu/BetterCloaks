package dev.deftu.bettercloaks.optifine.screen

import org.polyfrost.oneconfig.api.platform.v1.Platform

internal fun tr(key: String, vararg args: Any?): String = Platform.i18n().translateString(key, *args)
