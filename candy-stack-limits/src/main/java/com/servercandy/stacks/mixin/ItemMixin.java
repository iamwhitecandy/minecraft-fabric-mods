package com.servercandy.stacks.mixin;

import com.servercandy.stacks.StackLimitManager;
import net.minecraft.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class ItemMixin {

    @Inject(method = "getMaxCount", at = @At("RETURN"), cancellable = true)
    private void candyStacks$overrideItemMaxCount(CallbackInfoReturnable<Integer> cir) {
        Item self = (Item) (Object) this;
        int custom = StackLimitManager.getMaxStack(self);
        if (custom > 0) {
            cir.setReturnValue(custom);
        }
    }
}
