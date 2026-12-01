package com.servercandy.medicine;

import com.servercandy.medicine.access.BleedingEntity;
import com.servercandy.medicine.config.CandyMedicineConfig;
import com.servercandy.medicine.effect.BleedingStatusEffect;
import com.servercandy.medicine.effect.FractureStatusEffect;
import com.servercandy.medicine.item.BandageItem;
import com.servercandy.medicine.item.MorphineItem;
import com.servercandy.medicine.item.RagItem;
import com.servercandy.medicine.item.SplintItem;
import com.servercandy.medicine.crafting.SurvivalCraftRegistry;
import com.servercandy.medicine.crafting.SurvivalRecipe;
import com.servercandy.medicine.network.CraftActionPayload;
import com.servercandy.medicine.network.CraftSplintPayload;
import com.servercandy.medicine.network.TearClothingPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Hand;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CandyMedicineMod implements ModInitializer {
    public static final String MOD_ID = "candy_medicine";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final Random RANDOM = new Random();

    static {
        CandyMedicineConfig.load();
    }

    // Sets to prevent duplicate notifications when cured with medical items
    private static final Set<UUID> FRACTURE_CURED_BY_ITEM = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public static void markFractureCuredByItem(UUID uuid) {
        FRACTURE_CURED_BY_ITEM.add(uuid);
    }

    public static boolean consumeFractureCuredByItem(UUID uuid) {
        return FRACTURE_CURED_BY_ITEM.remove(uuid);
    }

    public static final RegistryKey<DamageType> BLEEDING_DAMAGE_TYPE =
            RegistryKey.of(RegistryKeys.DAMAGE_TYPE, Identifier.of(MOD_ID, "bleeding"));

    public static final RegistryEntry.Reference<StatusEffect> BLEEDING = Registry.registerReference(
            Registries.STATUS_EFFECT,
            Identifier.of(MOD_ID, "bleeding"),
            new BleedingStatusEffect()
    );

    public static final RegistryEntry.Reference<StatusEffect> FRACTURE = Registry.registerReference(
            Registries.STATUS_EFFECT,
            Identifier.of(MOD_ID, "fracture"),
            new FractureStatusEffect()
    );

    public static final Item RAG = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "rag"),
            new RagItem(new Item.Settings().maxCount(16))
    );

    public static final Item SPLINT = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "splint"),
            new SplintItem(new Item.Settings().maxCount(8))
    );

    public static final Item BANDAGE = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "bandage"),
            new BandageItem(new Item.Settings().maxCount(16))
    );

    public static final Item MORPHINE = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "morphine"),
            new MorphineItem(new Item.Settings().maxCount(16))
    );

    public static final RegistryKey<ItemGroup> CANDY_MEDICINE_GROUP_KEY =
            RegistryKey.of(Registries.ITEM_GROUP.getKey(), Identifier.of(MOD_ID, "medicine_group"));

    public static final ItemGroup CANDY_MEDICINE_GROUP = FabricItemGroup.builder()
            .icon(() -> new ItemStack(BANDAGE))
            .displayName(Text.translatable("itemGroup.candy_medicine.medicine_group"))
            .entries((context, entries) -> {
                entries.add(RAG);
                entries.add(SPLINT);
                entries.add(BANDAGE);
                entries.add(MORPHINE);
            })
            .build();

    @Override
    public void onInitialize() {
        LOGGER.info("Candy Medicine mod initialized by ServerCandy!");

        Registry.register(Registries.ITEM_GROUP, CANDY_MEDICINE_GROUP_KEY, CANDY_MEDICINE_GROUP);

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            entries.add(RAG);
            entries.add(SPLINT);
            entries.add(BANDAGE);
            entries.add(MORPHINE);
        });

        SurvivalCraftRegistry.init();
        PayloadTypeRegistry.playC2S().register(CraftActionPayload.ID, CraftActionPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(TearClothingPayload.ID, TearClothingPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(CraftSplintPayload.ID, CraftSplintPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(CraftActionPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                SurvivalRecipe recipe = SurvivalCraftRegistry.getRecipe(payload.recipeId());
                if (recipe != null) {
                    if (recipe.executeCraft(player)) {
                        player.getWorld().playSound(
                                null,
                                player.getX(), player.getY(), player.getZ(),
                                SoundEvents.ITEM_ARMOR_EQUIP_LEATHER,
                                SoundCategory.PLAYERS,
                                1.0f,
                                1.0f
                        );
                        player.sendMessage(
                                Text.literal("§aВы создали: §f" + recipe.getTitle()),
                                true
                        );
                    } else {
                        player.sendMessage(
                                Text.literal("§cНедостаточно ресурсов для создания!"),
                                true
                        );
                    }
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(TearClothingPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                Hand hand = payload.handSlot() == 0 ? Hand.MAIN_HAND : Hand.OFF_HAND;
                ItemStack stack = player.getStackInHand(hand);
                if (stack.isOf(Items.LEATHER_CHESTPLATE) ||
                    stack.isOf(Items.LEATHER_LEGGINGS) ||
                    stack.isOf(Items.LEATHER_HELMET) ||
                    stack.isOf(Items.LEATHER_BOOTS)) {

                    int ragsCount = 2;
                    Item item = stack.getItem();
                    if (item == Items.LEATHER_CHESTPLATE) ragsCount = 4;
                    else if (item == Items.LEATHER_LEGGINGS) ragsCount = 3;
                    else if (item == Items.LEATHER_HELMET) ragsCount = 2;
                    else if (item == Items.LEATHER_BOOTS) ragsCount = 2;

                    if (!player.isCreative()) {
                        stack.decrement(1);
                    }
                    ItemStack rags = new ItemStack(CandyMedicineMod.RAG, ragsCount);
                    if (!player.getInventory().insertStack(rags)) {
                        player.dropItem(rags, false);
                    }
                    player.getWorld().playSound(
                            null,
                            player.getX(), player.getY(), player.getZ(),
                            SoundEvents.ITEM_ARMOR_EQUIP_LEATHER,
                            SoundCategory.PLAYERS,
                            1.0f,
                            1.0f
                    );
                    player.sendMessage(
                            Text.literal("§aОдежда разорвана на тряпки (+" + ragsCount + ")!"),
                            true
                    );
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(CraftSplintPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                ItemStack main = player.getMainHandStack();
                ItemStack off = player.getOffHandStack();
                boolean canCraft = (main.isOf(CandyMedicineMod.RAG) && off.isOf(CandyMedicineMod.BANDAGE)) ||
                                   (main.isOf(CandyMedicineMod.BANDAGE) && off.isOf(CandyMedicineMod.RAG));
                if (canCraft) {
                    if (!player.isCreative()) {
                        main.decrement(1);
                        off.decrement(1);
                    }
                    ItemStack splint = new ItemStack(CandyMedicineMod.SPLINT, 1);
                    if (!player.getInventory().insertStack(splint)) {
                        player.dropItem(splint, false);
                    }
                    player.getWorld().playSound(
                            null,
                            player.getX(), player.getY(), player.getZ(),
                            SoundEvents.ITEM_ARMOR_EQUIP_LEATHER,
                            SoundCategory.PLAYERS,
                            1.0f,
                            1.1f
                    );
                    player.sendMessage(
                            Text.literal("§aМедицинская шина изготовлена!"),
                            true
                    );
                }
            });
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("candymedicine")
                    .requires(source -> source.hasPermissionLevel(2))
                    .then(CommandManager.literal("reload")
                            .executes(ctx -> {
                                CandyMedicineConfig.load();
                                ctx.getSource().sendFeedback(
                                        () -> Text.literal("§a[Candy Medicine] Конфигурация успешно перезагружена!"),
                                        true
                                );
                                return 1;
                            })
                    )
            );
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
            if (blocked || damageTaken <= 0.0f) {
                return;
            }
            if (!(entity instanceof ServerPlayerEntity player)) {
                return;
            }
            if (player.isCreative() || player.isSpectator()) {
                return;
            }

            if (source.isOf(DamageTypes.FALL)) {
                handleFallFracture(player, damageTaken);
            }

            handleBleedingChance(player, source, damageTaken);
        });
    }

    private void handleFallFracture(ServerPlayerEntity player, float damageTaken) {
        CandyMedicineConfig config = CandyMedicineConfig.get();
        float base = config.fractureBaseChance;
        float threshold = Math.max(0.1f, config.fractureGuaranteedThreshold);
        float chance = Math.min(1.0f, base + (damageTaken / threshold) * (1.0f - base));

        if (RANDOM.nextFloat() < chance) {
            player.addStatusEffect(new StatusEffectInstance(
                    FRACTURE,
                    config.fractureDurationTicks,
                    0,
                    false,
                    true,
                    true
            ));

            player.getWorld().playSound(
                    null,
                    player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_SKELETON_HURT,
                    SoundCategory.PLAYERS,
                    1.2f,
                    0.6f
            );

            player.sendMessage(
                    Text.translatable("message.candy_medicine.fracture_acquired").formatted(Formatting.RED, Formatting.BOLD),
                    true
            );
        }
    }

    private void handleBleedingChance(ServerPlayerEntity player, DamageSource source, float damageTaken) {
        if (source.isOf(BLEEDING_DAMAGE_TYPE)) {
            return;
        }

        CandyMedicineConfig config = CandyMedicineConfig.get();
        float chance = Math.min(
                config.bleedingMaxChance,
                config.bleedingBaseChance + (damageTaken * config.bleedingChancePerDamage)
        );

        if (RANDOM.nextFloat() < chance) {
            int minDur = Math.min(config.bleedingDurationMinTicks, config.bleedingDurationMaxTicks);
            int maxDur = Math.max(config.bleedingDurationMinTicks, config.bleedingDurationMaxTicks);
            int duration = minDur + (maxDur > minDur ? RANDOM.nextInt(maxDur - minDur + 1) : 0);

            if (player instanceof BleedingEntity bleedingEntity) {
                if (bleedingEntity.candyMedicine$getBleedingWoundCount() < config.bleedingMaxWounds) {
                    int previousCount = bleedingEntity.candyMedicine$getBleedingWoundCount();
                    bleedingEntity.candyMedicine$addBleedingWound(duration);
                    int newCount = bleedingEntity.candyMedicine$getBleedingWoundCount();

                    if (previousCount > 0) {
                        player.sendMessage(
                                Text.translatable("message.candy_medicine.bleeding_worsened", newCount).formatted(Formatting.DARK_RED, Formatting.BOLD),
                                true
                        );
                    } else {
                        player.sendMessage(
                                Text.translatable("message.candy_medicine.bleeding_acquired").formatted(Formatting.DARK_RED, Formatting.BOLD),
                                true
                        );
                    }
                }
            } else {
                player.addStatusEffect(new StatusEffectInstance(BLEEDING, duration, 0, false, true, true));
                player.sendMessage(
                        Text.translatable("message.candy_medicine.bleeding_acquired").formatted(Formatting.DARK_RED, Formatting.BOLD),
                        true
                );
            }
        }
    }
}
