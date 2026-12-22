package dev.deftu.bettercloaks.optifine

import net.minecraft.client.Minecraft
//? if >=1.21 <1.21.11 {
/*import net.minecraft.client.User
*///?}
import java.util.UUID

/** The account the game is signed in with. Holds no token. */
class GameAccount private constructor(val uuid: UUID, val name: String, val online: Boolean) {
    override fun toString() = "GameAccount(online=$online)"

    companion object {
        private const val JWT_PARTS = 3

        /** Null when the session has no usable UUID. */
        fun current(): GameAccount? {
            val mc = Minecraft.getInstance()
            //? if >=1.21 {
            val user = mc.user
            val uuid = user.profileId
            val name = user.name
            val token = user.accessToken
            //?} else {
            /*val session = mc.session
            val uuid = session.profile.id ?: return null
            val name = session.username
            val token = session.accessToken
            *///?}

            //? if >=1.21.11 {
            val vanillaOnline = !mc.isOfflineDeveloperMode
            //?} else if >=1.21 {
            /*val vanillaOnline = user.type == User.Type.MSA
            *///?} else {
            /*val vanillaOnline = true
            *///?}

            return GameAccount(uuid, name, vanillaOnline && isMicrosoftToken(token))
        }

        // Signed-in launchers pass a Microsoft JWT. Fabric's dev launch passes "FabricMC" and offline
        // launchers pass placeholders; on 1.8.9 and 1.21.11+ no vanilla flag tells those apart.
        private fun isMicrosoftToken(token: String?): Boolean {
            val parts = token?.split('.') ?: return false
            return parts.size == JWT_PARTS && parts.none { it.isEmpty() }
        }
    }
}
