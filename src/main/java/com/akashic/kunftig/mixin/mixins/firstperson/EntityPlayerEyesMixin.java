package com.akashic.kunftig.mixin.mixins.firstperson;

import net.minecraft.entity.player.EntityPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.akashic.kunftig.firstperson.EyeDrop;

/** Every player keeps how far sneaking lowered their eyes. */
@Mixin(EntityPlayer.class)
public abstract class EntityPlayerEyesMixin implements EyeDrop.Holder {

    @Unique
    private EyeDrop kunftig$eyes;

    @Override
    public EyeDrop kunftig$eyeDrop() {
        if (kunftig$eyes == null) {
            kunftig$eyes = new EyeDrop();
        }
        return kunftig$eyes;
    }
}
