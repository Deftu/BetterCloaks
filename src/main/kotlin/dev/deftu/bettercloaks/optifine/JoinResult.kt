package dev.deftu.bettercloaks.optifine

enum class JoinResult {
    JOINED,

    /** Mojang rejected the game's session, e.g. an expired token. Restarting the launcher fixes it. */
    LOGIN_FAILED,

    /** Mojang's session server could not be reached. */
    SERVICE_UNAVAILABLE,

    /** The login worked, but the browser didn't open. */
    NO_BROWSER,

    /** An offline or development session, or a name OptiFine can't take. Nothing was sent. */
    NOT_ONLINE,
}
