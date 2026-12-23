@file:OptIn(ExperimentalOneConfigUiApi::class)

package dev.deftu.bettercloaks.integration

import dev.deftu.bettercloaks.api.BetterCloaksApi
import dev.deftu.bettercloaks.api.CapeAnswer
import dev.deftu.bettercloaks.config.BetterCloaksConfig
import dev.deftu.bettercloaks.source.SourcedCapes
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigDestination
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages
import java.util.UUID
//? if >=1.21 {
import dev.deftu.bettercloaks.api.CapeGlow
import dev.deftu.bettercloaks.render.CapeGlows
//?}
//? if >=1.21.11 {
import dev.deftu.bettercloaks.render.ModernCapeRenderer
import dev.deftu.bettercloaks.render.ModernWings
import net.minecraft.client.renderer.entity.state.AvatarRenderState
//?}

internal object CloaksApi : BetterCloaksApi {
    override fun capeFor(uuid: UUID, name: String, hasMojangCape: Boolean): CapeAnswer = SourcedCapes.answer(uuid, name, hasMojangCape)

    override fun openSettings() = OneConfigUI.open(OneConfigDestination.ModConfig(OneConfigPages.modConfig(BetterCloaksConfig.id)))

    //? if >=1.21 {
    override fun registerGlow(glow: CapeGlow) = CapeGlows.register(glow)
    //?}

    //? if >=1.21.11 {
    override fun dress(state: AvatarRenderState, uuid: UUID) {
        ModernCapeRenderer.dress(state, uuid)
        ModernWings.dress(state, uuid)
    }
    //?}
}
