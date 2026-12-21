package dev.deftu.bettercloaks.source

//? if >=1.21.11 {
import net.minecraft.core.ClientAsset
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.player.PlayerSkin
//?} else if >=1.21 {
/*import net.minecraft.client.resources.PlayerSkin
import net.minecraft.resources.ResourceLocation
*///?}

object CapeSkins {
    //? if >=1.21.11 {
    val DEFAULT_ELYTRA: TextureId = Identifier.withDefaultNamespace("textures/entity/equipment/wings/elytra.png")
    private val DEFAULT_ELYTRA_ASSET = ClientAsset.ResourceTexture(DEFAULT_ELYTRA, DEFAULT_ELYTRA)
    //?} else if >=1.21 {
    /*val DEFAULT_ELYTRA: TextureId = ResourceLocation.withDefaultNamespace("textures/entity/elytra.png")
    *///?}

    fun hasCape(skin: CapeSkin): Boolean =
        //? if >=1.21.11 {
        skin.cape() != null
        //?} else if >=1.21 {
        /*skin.capeTexture() != null
        *///?} else {
        /*skin != null
        *///?}

    /**
     * A null [cape] hides it. With [elytra] the elytra uses the new cape too; without it the cape has
     * nothing drawn there, so the elytra keeps the skin's own texture or vanilla's.
     */
    @Suppress("UnusedParameter") // 1.8.9 has no elytra
    fun withCape(skin: CapeSkin, cape: TextureId?, elytra: Boolean): CapeSkin =
        //? if >=1.21.11 {
        PlayerSkin(skin.body(), cape?.let { ClientAsset.ResourceTexture(it, it) }, elytra(skin, cape, elytra), skin.model(), skin.secure())
        //?} else if >=1.21 {
        /*PlayerSkin(skin.texture(), skin.textureUrl(), cape, elytra(skin, cape, elytra), skin.model(), skin.secure())
        *///?} else {
        /*cape
        *///?}

    //? if >=1.21.11 {
    private fun elytra(skin: CapeSkin, cape: TextureId?, own: Boolean): ClientAsset.Texture? = when {
        cape == null -> skin.elytra()
        own -> null
        else -> skin.elytra() ?: DEFAULT_ELYTRA_ASSET
    }
    //?} else if >=1.21 {
    /*private fun elytra(skin: CapeSkin, cape: TextureId?, own: Boolean): TextureId? = when {
        cape == null -> skin.elytraTexture()
        own -> null
        else -> skin.elytraTexture() ?: DEFAULT_ELYTRA
    }
    *///?}
}
