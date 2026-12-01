package com.servercandy.pointblankcompat.mixin;

import com.mojang.datafixers.util.Pair;
import com.vicmatskiv.pointblank.registry.DataComponentRegistry;
import com.vicmatskiv.pointblank.util.MiscUtil;
import net.minecraft.class_1799; // ItemStack
import net.minecraft.class_2487; // NbtCompound
import net.minecraft.class_9331; // ComponentType
import net.minecraft.class_9335; // DataComponentMap
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MiscUtil.class, remap = false)
public abstract class MiscUtilCrashFixMixin {

    @Inject(method = "getTagAndTimestamp", at = @At("HEAD"), cancellable = true, remap = false)
    private static void onGetTagAndTimestamp(class_1799 stack, CallbackInfoReturnable<Pair<class_2487, Long>> cir) {
        if (stack == null || stack.method_7960()) {
            cir.setReturnValue(null);
            return;
        }
        Object compMap = stack.method_57353();
        if (!(compMap instanceof class_9335)) {
            cir.setReturnValue(null);
            return;
        }
        class_9335 map = (class_9335) compMap;
        class_9331 customTagType = (class_9331) DataComponentRegistry.CUSTOM_TAG_COMPONENT.get();
        class_9331 timestampType = (class_9331) DataComponentRegistry.TIMESTAMP_COMPONENT.get();

        class_2487 tag = (class_2487) map.method_57829(customTagType);
        Long ts = (Long) map.method_57829(timestampType);
        cir.setReturnValue(Pair.of(tag, ts != null ? ts : 0L));
    }
}
