package com.akashic.kunftig.mixin.mixins.nametag;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Team;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.akashic.kunftig.client.nametag.NametagClient;

/** The name over a player's head: the server's nick where the name goes. */
@Mixin(EntityPlayer.class)
public abstract class EntityPlayerNickMixin {

    @Redirect(
        method = "func_145748_c_",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/scoreboard/ScorePlayerTeam;formatPlayerName(Lnet/minecraft/scoreboard/Team;Ljava/lang/String;)Ljava/lang/String;"))
    private String kunftig$nick(Team team, String name) {
        EntityPlayer self = (EntityPlayer) (Object) this;
        String shown = self.worldObj != null && self.worldObj.isRemote
            ? NametagClient.nickLine(self.getCommandSenderName(), team)
            : null;
        return shown != null ? shown : ScorePlayerTeam.formatPlayerName(team, name);
    }
}
