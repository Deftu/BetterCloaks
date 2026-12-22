package dev.deftu.bettercloaks.editor.view

/** Which part of the model a preview surface belongs to, which picks its texture and whether painting reaches it. */
object PreviewPart {
    /** The inner skin layer, on the 64 × 64 skin. */
    const val BODY: Byte = 0

    /** The outer skin layer (hat, jacket, sleeves, pants), which may be see-through. */
    const val OVERLAY: Byte = 1

    /** The cloth, on one cape frame. */
    const val CAPE: Byte = 2

    /** The elytra wings, on one cape frame. */
    const val ELYTRA: Byte = 3
}
