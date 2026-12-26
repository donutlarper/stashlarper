package com.stashlarper.mixin;

import com.stashlarper.Freecam;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Vec2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class InputMixin extends Input {
    @Inject(method = "tick", at = @At("TAIL"))
    private void still(CallbackInfo ci) {
        if (!Freecam.on) return;
        playerInput = PlayerInput.DEFAULT;
        movementVector = Vec2f.ZERO;
    }
}
