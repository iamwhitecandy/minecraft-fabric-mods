package com.servercandy.cleanui.mixin;

import net.minecraft.class_3283;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Mixin(class_3283.class)
public class ResourcePackManagerMixin {
    @ModifyVariable(method = "method_14447", at = @At("HEAD"), argsOnly = true)
    private Collection<String> ensureLastDaysActive(Collection<String> enabledNames) {
        if (enabledNames == null) return enabledNames;
        boolean hasLastDays = false;
        for (String name : enabledNames) {
            if (name != null && name.contains("LAST_DAYS")) {
                hasLastDays = true;
                break;
            }
        }
        if (!hasLastDays) {
            List<String> list = new ArrayList<>(enabledNames);
            list.add("file/updated_LAST_DAYS_1_21_X.zip");
            return list;
        }
        return enabledNames;
    }
}
