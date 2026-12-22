package dev.deftu.bettercloaks.optifine

import com.mojang.authlib.exceptions.AuthenticationException
import com.mojang.authlib.exceptions.AuthenticationUnavailableException
import net.minecraft.client.Minecraft

object SessionJoin {
    /**
     * Tells Mojang's session server this account is joining [serverId], as vanilla does when it logs
     * in to a server. Blocks on the network, so call it from a worker thread.
     */
    fun join(serverId: String): JoinResult {
        if (GameAccount.current()?.online != true) return JoinResult.NOT_ONLINE
        val mc = Minecraft.getInstance()
        return try {
            //? if >=1.21.11 {
            mc.services().sessionService().joinServer(mc.user.profileId, mc.user.accessToken, serverId)
            //?} else if >=1.21 {
            /*mc.minecraftSessionService.joinServer(mc.user.profileId, mc.user.accessToken, serverId)
            *///?} else {
            /*mc.sessionService.joinServer(mc.session.profile, mc.session.accessToken, serverId)
            *///?}
            JoinResult.JOINED
        } catch (_: AuthenticationUnavailableException) {
            JoinResult.SERVICE_UNAVAILABLE
        } catch (_: AuthenticationException) {
            JoinResult.LOGIN_FAILED
        }
    }
}
