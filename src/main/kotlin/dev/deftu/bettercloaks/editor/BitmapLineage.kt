package dev.deftu.bettercloaks.editor

import org.polyfrost.compose.render.PolyBitmap
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType

/**
 * The UI renderer keys textures on bitmap identity and keeps each one for 600 frames after its
 * last use, so a bitmap redrawn every frame would hold hundreds of GPU textures. Bitmaps that
 * share a lineage refill an idle texture instead. Its setter is internal to PolyCompose, so it is
 * looked up once; without it the editor still works, only with that texture churn.
 */
object BitmapLineage {
    private val setter: MethodHandle? = try {
        MethodHandles.publicLookup().findVirtual(
            PolyBitmap::class.java,
            "setLineage\$polycompose",
            MethodType.methodType(Void.TYPE, Any::class.java),
        )
    } catch (_: ReflectiveOperationException) {
        null
    }

    fun tag(bitmap: PolyBitmap, lineage: Any) {
        setter?.invoke(bitmap, lineage)
    }
}
