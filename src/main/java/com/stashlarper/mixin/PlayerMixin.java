package com.stashlarper.mixin;

import com.stashlarper.FakeBase;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public class PlayerMixin {
    @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
    private void drop(boolean all, CallbackInfoReturnable<Boolean> cir) {
        ClientPlayerEntity me = (ClientPlayerEntity) (Object) this;
        if (FakeBase.isFake(me.getMainHandStack())) cir.setReturnValue(false);
    }
}
