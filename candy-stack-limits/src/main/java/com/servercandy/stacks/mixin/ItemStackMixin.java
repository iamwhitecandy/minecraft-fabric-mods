package com.servercandy.stacks.mixin;

import com.servercandy.stacks.StackLimitManager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Shadow
    public abstract Item getItem();

    @Inject(method = "getMaxCount", at = @At("RETURN"), cancellable = true)
    private void candyStacks$overrideStackMaxCount(CallbackInfoReturnable<Integer> cir) {
        int custom = StackLimitManager.getMaxStack(this.getItem());
        if (custom > 0) {
            cir.setReturnValue(custom);
        }
    }
}
