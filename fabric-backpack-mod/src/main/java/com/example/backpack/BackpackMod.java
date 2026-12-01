package com.example.backpack;

import com.example.backpack.item.ModItems;
import net.fabricmc.api.ModInitializer;

public class BackpackMod implements ModInitializer {

    public static final String MOD_ID = "backpack";

    @Override
    public void onInitialize() {
        ModItems.register();
    }
}
