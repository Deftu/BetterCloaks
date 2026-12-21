package dev.deftu.bettercloaks.core.source

import java.io.IOException

class CapeThrottledException(status: Int) : IOException("HTTP $status")
