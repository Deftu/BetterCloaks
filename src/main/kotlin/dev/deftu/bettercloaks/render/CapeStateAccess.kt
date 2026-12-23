package dev.deftu.bettercloaks.render

//? if >=1.21.11 {
// The real bodies come from a mixin; these only exist so the injected interface compiles.
@Suppress("FunctionNaming") // the names must match the mixin's prefixed members
interface CapeStateAccess {
    fun `bettercloaks$getCape`(): CapeSubmission? = throw UnsupportedOperationException()

    fun `bettercloaks$setCape`(cape: CapeSubmission?): Unit = throw UnsupportedOperationException()

    fun `bettercloaks$getWings`(): PlayerWings? = throw UnsupportedOperationException()

    fun `bettercloaks$setWings`(wings: PlayerWings?): Unit = throw UnsupportedOperationException()
}
//?}
