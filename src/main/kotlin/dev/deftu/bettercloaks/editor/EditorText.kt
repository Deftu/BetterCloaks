package dev.deftu.bettercloaks.editor

import org.polyfrost.oneconfig.api.platform.v1.Platform

fun editorText(key: String, vararg args: Any?): String = Platform.i18n().translateString(key, *args)
