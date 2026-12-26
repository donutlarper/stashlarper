package com.stashlarper.mixin;

import com.stashlarper.Freecam;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private boolean thirdPerson;
    @Shadow protected abstract void setPos(double x, double y, double z);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void freecam(CallbackInfo ci) {
        if (!Freecam.on) return;
        Freecam.fly();
        thirdPerson = true; // draws your body
        setRotation(Freecam.yaw, Freecam.pitch);
        setPos(Freecam.pos.x, Freecam.pos.y, Freecam.pos.z);
    }
}
