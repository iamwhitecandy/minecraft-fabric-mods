package com.servercandy.dayzlogout.entity;

import com.servercandy.dayzlogout.DayZLogoutMod;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModEntities {
    public static final EntityType<CombatDummyEntity> COMBAT_DUMMY = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(DayZLogoutMod.MOD_ID, "combat_dummy"),
            EntityType.Builder.create(CombatDummyEntity::new, SpawnGroup.MISC)
                    .dimensions(0.6f, 1.8f)
                    .maxTrackingRange(10)
                    .trackingTickInterval(3)
                    .build("combat_dummy")
    );

    public static void register() {
    }
}
