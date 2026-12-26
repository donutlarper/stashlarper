package com.stashlarper.mixin;

import com.stashlarper.Config;
import com.stashlarper.FakeBase;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tiny red dot on fake items. */
@Mixin(DrawContext.class)
public class DotMixin {
    @Inject(method = "drawStackOverlay(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/item/ItemStack;IILjava/lang/String;)V", at = @At("TAIL"))
    private void dot(TextRenderer font, ItemStack stack, int x, int y, String text, CallbackInfo ci) {
        if (!Config.c.redDot || !FakeBase.isFake(stack)) return;
        DrawContext c = (DrawContext) (Object) this;
        c.fill(x, y, x + 2, y + 2, 0xFFFF2020);
    }
}
