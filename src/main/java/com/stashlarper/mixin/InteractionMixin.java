package com.stashlarper.mixin;

import com.stashlarper.FakeBase;
import com.stashlarper.Freecam;
import com.stashlarper.LootScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stops anything fake from being sent to the server. */
@Mixin(ClientPlayerInteractionManager.class)
public class InteractionMixin {
    @Inject(method = "attackBlock", at = @At("HEAD"), cancellable = true)
    private void attack(BlockPos pos, Direction side, CallbackInfoReturnable<Boolean> cir) {
        if (Freecam.on) { cir.setReturnValue(false); return; }
        if (FakeBase.isFake(pos)) {
            if (MinecraftClient.getInstance().player.isCreative()) FakeBase.mine(pos);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "updateBlockBreakingProgress", at = @At("HEAD"), cancellable = true)
    private void progress(BlockPos pos, Direction side, CallbackInfoReturnable<Boolean> cir) {
        if (Freecam.on) { cir.setReturnValue(false); return; }
        if (FakeBase.isFake(pos)) {
            FakeBase.mine(pos);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true)
    private void attackEntity(PlayerEntity player, net.minecraft.entity.Entity target, CallbackInfo ci) {
        if (Freecam.on) ci.cancel();
    }

    @Inject(method = "interactEntity", at = @At("HEAD"), cancellable = true)
    private void useEntity(PlayerEntity player, net.minecraft.entity.Entity target, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
        if (Freecam.on) cir.setReturnValue(ActionResult.FAIL);
    }

    @Inject(method = "cancelBlockBreaking", at = @At("HEAD"))
    private void cancel(CallbackInfo ci) { FakeBase.stopMining(); }

    @Inject(method = "interactBlock", at = @At("HEAD"), cancellable = true)
    private void use(ClientPlayerEntity player, Hand hand, BlockHitResult hit, CallbackInfoReturnable<ActionResult> cir) {
        if (Freecam.on) { cir.setReturnValue(ActionResult.FAIL); return; }
        BlockPos pos = hit.getBlockPos();
        if (FakeBase.isFake(pos)) {
            if (hand == Hand.MAIN_HAND && !player.isSneaking() && FakeBase.toggle(pos)) {
                cir.setReturnValue(ActionResult.SUCCESS);
                return;
            }
            var chest = FakeBase.container(pos);
            if (chest != null && hand == Hand.MAIN_HAND)
                MinecraftClient.getInstance().setScreen(new LootScreen(chest));
            cir.setReturnValue(ActionResult.FAIL);
        } else if (FakeBase.isFake(player.getStackInHand(hand))) {
            cir.setReturnValue(ActionResult.FAIL);
        }
    }

    @Inject(method = "interactItem", at = @At("HEAD"), cancellable = true)
    private void useItem(PlayerEntity player, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
        if (Freecam.on || FakeBase.isFake(player.getStackInHand(hand))) cir.setReturnValue(ActionResult.FAIL);
    }

    @Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
    private void click(int syncId, int slot, int button, SlotActionType type, PlayerEntity player, CallbackInfo ci) {
        var handler = player.currentScreenHandler;
        boolean clicked = slot >= 0 && slot < handler.slots.size() && FakeBase.isFake(handler.getSlot(slot).getStack());
        boolean swapped = type == SlotActionType.SWAP && FakeBase.isFake(player.getInventory().getStack(button));
        if (clicked || swapped) ci.cancel();
    }

    @Inject(method = "clickCreativeStack", at = @At("HEAD"), cancellable = true)
    private void creative(ItemStack stack, int slot, CallbackInfo ci) {
        if (FakeBase.isFake(stack)) ci.cancel();
    }

    @Inject(method = "dropCreativeStack", at = @At("HEAD"), cancellable = true)
    private void creativeDrop(ItemStack stack, CallbackInfo ci) {
        if (FakeBase.isFake(stack)) ci.cancel();
    }
}
