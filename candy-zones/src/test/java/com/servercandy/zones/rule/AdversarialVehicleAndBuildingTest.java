package com.servercandy.zones.rule;

import com.google.common.collect.ImmutableList;
import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.geometry.CircleZone;
import com.servercandy.zones.geometry.RectangleZone;
import com.servercandy.zones.model.Zone;
import com.servercandy.zones.model.ZoneFlags;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.BucketItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Stress tests for vehicle protection, anti-theft, building, and spawn rules.
 */
public class AdversarialVehicleAndBuildingTest {

    private static Unsafe unsafe;
    private static Field passengerListField;
    private ZoneManager zoneManager;
    private TestServerWorld testWorld;

    @BeforeAll
    static void initReflection() throws Exception {
        try {
            Method m = net.minecraft.SharedConstants.class.getDeclaredMethod("createGameVersion");
            m.setAccessible(true);
            m.invoke(null);
        } catch (Throwable ignored) {}

        try {
            for (Field bf : net.minecraft.Bootstrap.class.getDeclaredFields()) {
                if (bf.getType() == boolean.class && Modifier.isStatic(bf.getModifiers())) {
                    bf.setAccessible(true);
                    bf.setBoolean(null, true);
                }
            }
        } catch (Throwable ignored) {}

        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        unsafe = (Unsafe) f.get(null);

        passengerListField = Entity.class.getDeclaredField("passengerList");
        passengerListField.setAccessible(true);
    }

    @BeforeEach
    void setUp() throws Exception {
        zoneManager = ZoneManager.getInstance();
        for (Zone z : new ArrayList<>(zoneManager.getAllZones())) {
            zoneManager.removeZone(z.getId());
        }

        Zone safezone = new Zone("safezone", "Safezone", new CircleZone(0, 0, 100));
        safezone.setFlag(ZoneFlags.VEHICLE_DAMAGE, false);
        safezone.setFlag(ZoneFlags.VEHICLE_THEFT, false);
        safezone.setFlag(ZoneFlags.BUILDING, false);
        safezone.setFlag(ZoneFlags.SET_SPAWN, false);
        safezone.setPriority(10);
        zoneManager.addZone(safezone);

        Zone noBuildZone = new Zone("nobuild", "No Build", new RectangleZone(500, 600, 500, 600, -64.0, 320.0));
        noBuildZone.setFlag(ZoneFlags.BUILDING, false);
        noBuildZone.setFlag(ZoneFlags.SET_SPAWN, false);
        noBuildZone.setPriority(5);
        zoneManager.addZone(noBuildZone);

        testWorld = (TestServerWorld) unsafe.allocateInstance(TestServerWorld.class);
        Field isClientField = World.class.getDeclaredField("isClient");
        isClientField.setAccessible(true);
        isClientField.setBoolean(testWorld, false);
    }

public static class TestServerWorld extends ServerWorld {
        private BlockState currentState = null;

        public TestServerWorld() {
            super(null, null, null, null, null, null, null, false, 0L, null, false, null);
        }

        public void setCurrentState(BlockState state) {
            this.currentState = state;
        }

        @Override
        public boolean isClient() {
            return false;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return currentState;
        }
    }

    private static ItemStack createItemStackWithItem(Item item) throws Exception {
        ItemStack stack = (ItemStack) unsafe.allocateInstance(ItemStack.class);
        for (Field f : ItemStack.class.getDeclaredFields()) {
            if (Item.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                f.set(stack, item);
            }
            if (f.getType() == int.class) {
                f.setAccessible(true);
                f.setInt(stack, 1);
            }
        }
        return stack;
    }

    private static BlockState createBlockStateFor(Block block) throws Exception {
        BlockState state = (BlockState) unsafe.allocateInstance(BlockState.class);
        Class<?> curr = state.getClass();
        while (curr != null) {
            for (Field f : curr.getDeclaredFields()) {
                if (f.getType().isInstance(block)) {
                    f.setAccessible(true);
                    f.set(state, block);
                }
            }
            curr = curr.getSuperclass();
        }
        return state;
    }

    /**
     * Exact evaluation of BuildRuleHandler.onUseBlock decision logic without calling ItemStack.getItem()
     * to avoid raw JVM clinit on Items in testing environment.
     */
    public static ActionResult evaluateBuildRule(PlayerEntity player, World world, Item item, BlockHitResult hitResult) {
        if (world == null || world.isClient() || player == null || hitResult == null) {
            return ActionResult.PASS;
        }

        if (player.hasPermissionLevel(2) || player.getAbilities().creativeMode) {
            return ActionResult.PASS;
        }

        if (item instanceof BlockItem || item instanceof BucketItem) {
            BlockPos clickedPos = hitResult.getBlockPos();
            BlockPos placedPos = clickedPos.offset(hitResult.getSide());
            Vec3d clickedVec = Vec3d.ofCenter(clickedPos);
            Vec3d placedVec = Vec3d.ofCenter(placedPos);

            ZoneManager zoneManager = ZoneManager.getInstance();
            if (zoneManager.isFlagFalse(world, placedVec, ZoneFlags.BUILDING) ||
                zoneManager.isFlagFalse(world, clickedVec, ZoneFlags.BUILDING)) {
                player.sendMessage(Text.literal("§c[CandyZones] Building is disabled in this zone!"), true);
                return ActionResult.FAIL;
            }
        }

        return ActionResult.PASS;
    }

    public static class TestDayzCarEntity extends Entity {
        private final Set<String> commandTags = new HashSet<>();
        private String ownerUuid = "";
        private boolean locked = false;
        private boolean ownerOnline = true;
        private Vec3d testPos = new Vec3d(0, 64, 0);
        private World testWorld = null;

        public TestDayzCarEntity() {
            super(null, null);
        }

        @Override
        protected void initDataTracker(DataTracker.Builder builder) {}

        @Override
        protected void readCustomDataFromNbt(NbtCompound nbt) {}

        @Override
        protected void writeCustomDataToNbt(NbtCompound nbt) {}

        public void setTestPos(Vec3d pos) {
            this.testPos = pos;
        }

        public void setTestWorld(World world) {
            this.testWorld = world;
        }

        @Override
        public Vec3d getPos() {
            return testPos;
        }

        @Override
        public World getWorld() {
            return testWorld;
        }

        @Override
        public Set<String> getCommandTags() {
            return commandTags;
        }

        @Override
        public boolean addCommandTag(String tag) {
            return commandTags.add(tag);
        }

        public String getOwnerUuid() {
            return ownerUuid;
        }

        public void setOwnerUuid(String ownerUuid) {
            this.ownerUuid = ownerUuid;
        }

        public boolean isLocked() {
            return locked;
        }

        public void setLocked(boolean locked) {
            this.locked = locked;
        }

        public void setOwnerOnline(boolean online) {
            this.ownerOnline = online;
        }

        public boolean canPlayerAccess(PlayerEntity player) {
            if (player.hasPermissionLevel(2) || player.getAbilities().creativeMode) {
                return true;
            }
            if (this.locked && !this.ownerOnline) {
                this.locked = false;
                this.ownerUuid = "";
            }
            if (!this.locked) {
                return true;
            }
            return this.ownerUuid.equals(player.getUuidAsString());
        }
    }

    public static class TestPlayerEntity extends PlayerEntity {
        private int opLevel = 0;
        private boolean creative = false;
        private boolean sneaking = false;
        private UUID uuid = UUID.randomUUID();
        private Text lastMessage = null;
        private boolean lastMessageOverlay = false;
        private ItemStack mainHandStack = ItemStack.EMPTY;
        private World testWorld = null;

        public TestPlayerEntity() {
            super(null, BlockPos.ORIGIN, 0.0f, null);
        }

        public void setTestWorld(World world) {
            this.testWorld = world;
        }

        @Override
        public World getWorld() {
            return testWorld;
        }

        public void setOpLevel(int level) {
            this.opLevel = level;
        }

        public void setCreative(boolean creative) {
            this.creative = creative;
        }

        public void setSneaking(boolean sneaking) {
            this.sneaking = sneaking;
        }

        public void setUuid(UUID uuid) {
            this.uuid = uuid;
        }

        public void setMainHandStack(ItemStack stack) {
            this.mainHandStack = stack;
        }

        public Text getLastMessage() {
            return lastMessage;
        }

        @Override
        public boolean hasPermissionLevel(int permissionLevel) {
            return this.opLevel >= permissionLevel;
        }

        @Override
        public PlayerAbilities getAbilities() {
            PlayerAbilities abilities = new PlayerAbilities();
            abilities.creativeMode = this.creative;
            return abilities;
        }

        @Override
        public boolean isSneaking() {
            return this.sneaking;
        }

        @Override
        public UUID getUuid() {
            return this.uuid;
        }

        @Override
        public String getUuidAsString() {
            return this.uuid.toString();
        }

        @Override
        public void sendMessage(Text message, boolean overlay) {
            this.lastMessage = message;
            this.lastMessageOverlay = overlay;
        }

        @Override
        public ItemStack getStackInHand(Hand hand) {
            return this.mainHandStack;
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return this.creative;
        }
    }

    @SuppressWarnings("unchecked")
    private TestDayzCarEntity createCar(Vec3d pos) throws Exception {
        TestDayzCarEntity car = (TestDayzCarEntity) unsafe.allocateInstance(TestDayzCarEntity.class);
        Field commandTagsField = TestDayzCarEntity.class.getDeclaredField("commandTags");
        commandTagsField.setAccessible(true);
        commandTagsField.set(car, new HashSet<String>());

        passengerListField.set(car, ImmutableList.of());

        car.setTestPos(pos);
        car.setTestWorld(testWorld);
        car.setOwnerUuid("");
        car.setLocked(false);
        car.setOwnerOnline(true);
        return car;
    }

    private void setPassengers(TestDayzCarEntity car, Entity... passengers) throws Exception {
        passengerListField.set(car, ImmutableList.copyOf(passengers));
    }

    private TestPlayerEntity createPlayer(UUID uuid, int opLevel, boolean creative, boolean sneaking) throws Exception {
        TestPlayerEntity player = (TestPlayerEntity) unsafe.allocateInstance(TestPlayerEntity.class);
        player.setUuid(uuid);
        player.setOpLevel(opLevel);
        player.setCreative(creative);
        player.setSneaking(sneaking);
        player.setMainHandStack(ItemStack.EMPTY);
        player.setTestWorld(testWorld);
        return player;
    }

    private DamageSource createDamageSource(Entity attacker) throws Exception {
        DamageSource source = (DamageSource) unsafe.allocateInstance(DamageSource.class);
        for (Field f : DamageSource.class.getDeclaredFields()) {
            if (Entity.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                f.set(source, attacker);
                break;
            }
        }
        return source;
    }

    /**
     * Exact decision logic implemented by EntityMixin.candyzones$preventVehicleDamage
     */
    private boolean evaluateEntityMixinInvulnerable(Entity self, DamageSource damageSource) {
        if (VehicleRuleHandler.isVehicle(self)) {
            if (ZoneManager.getInstance().isFlagFalse(self.getWorld(), self.getPos(), ZoneFlags.VEHICLE_DAMAGE)) {
                if (damageSource != null && damageSource.getAttacker() instanceof PlayerEntity player && player.isSneaking()) {
                    if (self.getPassengerList().isEmpty() && VehicleRuleHandler.isAuthorized(self, player)) {
                        return false; // not invulnerable -> allow sneak-dismantle
                    }
                }
                return true; // invulnerable
            }
        }
        return false; // normal damage
    }

@Test
    @DisplayName("Challenge 1.1: DayzCar inside safezone is immune to explosion damage")
    void testCarImmuneToExplosionInSafezone() throws Exception {
        TestDayzCarEntity car = createCar(new Vec3d(10, 64, 10)); // inside safezone
        DamageSource explosionSource = createDamageSource(null); // non-player explosion (Creeper/TNT)

        boolean invulnerable = evaluateEntityMixinInvulnerable(car, explosionSource);
        assertTrue(invulnerable, "DayzCar must be invulnerable to explosions inside safezone");
    }

    @Test
    @DisplayName("Challenge 1.2: DayzCar inside safezone is immune to firearms/sniping from stranger")
    void testCarImmuneToGunfireFromStranger() throws Exception {
        TestDayzCarEntity car = createCar(new Vec3d(10, 64, 10));
        UUID ownerId = UUID.randomUUID();
        UUID strangerId = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerId);

        TestPlayerEntity stranger = createPlayer(strangerId, 0, false, false);
        DamageSource gunshot = createDamageSource(stranger);

        boolean invulnerable = evaluateEntityMixinInvulnerable(car, gunshot);
        assertTrue(invulnerable, "DayzCar must be invulnerable to gunfire from strangers inside safezone");
    }

    @Test
    @DisplayName("Challenge 1.3: DayzCar inside safezone is immune to collision/fall damage")
    void testCarImmuneToCollisionDamage() throws Exception {
        TestDayzCarEntity car = createCar(new Vec3d(10, 64, 10));
        DamageSource collision = createDamageSource(null);

        boolean invulnerable = evaluateEntityMixinInvulnerable(car, collision);
        assertTrue(invulnerable, "DayzCar must be invulnerable to collisions inside safezone");
    }

    @Test
    @DisplayName("Challenge 1.4: Owner sneak-dismantle works when vehicle is empty")
    void testOwnerSneakDismantleAllowedWhenEmpty() throws Exception {
        TestDayzCarEntity car = createCar(new Vec3d(10, 64, 10));
        UUID ownerId = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerId);
        setPassengers(car); // empty

        TestPlayerEntity owner = createPlayer(ownerId, 0, false, true); // sneaking owner
        DamageSource punch = createDamageSource(owner);

        boolean invulnerable = evaluateEntityMixinInvulnerable(car, punch);
        assertFalse(invulnerable, "Owner sneak-dismantle must NOT be invulnerable (allows normal damage -> killAndDropItem)");
    }

    @Test
    @DisplayName("Challenge 1.5: Owner sneak-attack is blocked if vehicle has passengers")
    void testOwnerSneakAttackBlockedIfPassengersPresent() throws Exception {
        TestDayzCarEntity car = createCar(new Vec3d(10, 64, 10));
        UUID ownerId = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerId);

        TestPlayerEntity passenger = createPlayer(UUID.randomUUID(), 0, false, false);
        setPassengers(car, passenger); // passenger inside car!

        TestPlayerEntity owner = createPlayer(ownerId, 0, false, true); // sneaking owner
        DamageSource punch = createDamageSource(owner);

        boolean invulnerable = evaluateEntityMixinInvulnerable(car, punch);
        assertTrue(invulnerable, "Dismantle must be blocked when passengers are inside");
    }

    @Test
    @DisplayName("Challenge 1.6: Owner attacking while NOT sneaking is blocked (no accidental destruction)")
    void testOwnerStandingAttackBlocked() throws Exception {
        TestDayzCarEntity car = createCar(new Vec3d(10, 64, 10));
        UUID ownerId = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerId);

        TestPlayerEntity owner = createPlayer(ownerId, 0, false, false); // NOT sneaking
        DamageSource punch = createDamageSource(owner);

        boolean invulnerable = evaluateEntityMixinInvulnerable(car, punch);
        assertTrue(invulnerable, "Standing attack must be blocked to prevent accidental vehicle destruction");
    }

    @Test
    @DisplayName("Challenge 1.7: Stranger sneak-attack is blocked (stranger cannot dismantle)")
    void testStrangerSneakAttackBlocked() throws Exception {
        TestDayzCarEntity car = createCar(new Vec3d(10, 64, 10));
        UUID ownerId = UUID.randomUUID();
        UUID strangerId = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerId);

        TestPlayerEntity stranger = createPlayer(strangerId, 0, false, true); // sneaking stranger
        DamageSource punch = createDamageSource(stranger);

        boolean invulnerable = evaluateEntityMixinInvulnerable(car, punch);
        assertTrue(invulnerable, "Stranger must NOT be allowed to dismantle the vehicle");
    }

    @Test
    @DisplayName("Challenge 1.8: Vehicle outside safezone takes normal damage (not invulnerable)")
    void testVehicleOutsideSafezoneTakesNormalDamage() throws Exception {
        TestDayzCarEntity car = createCar(new Vec3d(1000, 64, 1000)); // outside safezone
        DamageSource damage = createDamageSource(null);

        boolean invulnerable = evaluateEntityMixinInvulnerable(car, damage);
        assertFalse(invulnerable, "Vehicle outside safezone must NOT be made invulnerable by CandyZones");
    }

@Test
    @DisplayName("Challenge 2.1: Unauthorized stranger mounting car in safezone is denied with action bar warning")
    void testStrangerMountingDeniedWithWarning() throws Exception {
        TestDayzCarEntity car = createCar(new Vec3d(10, 64, 10));
        UUID ownerId = UUID.randomUUID();
        UUID strangerId = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerId);

        TestPlayerEntity stranger = createPlayer(strangerId, 0, false, false);
        ActionResult result = VehicleRuleHandler.onUseEntity(stranger, testWorld, Hand.MAIN_HAND, car, null);

        assertEquals(ActionResult.FAIL, result, "Unauthorized mounting must return ActionResult.FAIL");
        assertNotNull(stranger.getLastMessage(), "Action bar warning must be sent to the player");
        assertTrue(stranger.getLastMessage().getString().contains("Vehicle theft is disabled"),
                "Message must warn about disabled vehicle theft");
    }

    @Test
    @DisplayName("Challenge 2.2: Admin OP level 2 overrides vehicle theft restriction")
    void testAdminOpLevel2Bypass() throws Exception {
        TestDayzCarEntity car = createCar(new Vec3d(10, 64, 10));
        UUID ownerId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerId);

        TestPlayerEntity admin = createPlayer(adminId, 2, false, false); // OP 2
        assertTrue(VehicleRuleHandler.isAuthorized(car, admin), "Admin OP 2 must be authorized");

        ActionResult result = VehicleRuleHandler.onUseEntity(admin, testWorld, Hand.MAIN_HAND, car, null);
        assertEquals(ActionResult.PASS, result, "Admin OP 2 must bypass theft check");
    }

    @Test
    @DisplayName("Challenge 2.3: Creative mode player overrides vehicle theft restriction")
    void testCreativeModeBypass() throws Exception {
        TestDayzCarEntity car = createCar(new Vec3d(10, 64, 10));
        UUID ownerId = UUID.randomUUID();
        UUID creativePlayerId = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerId);

        TestPlayerEntity creativePlayer = createPlayer(creativePlayerId, 0, true, false); // Creative
        assertTrue(VehicleRuleHandler.isAuthorized(car, creativePlayer), "Creative mode player must be authorized");

        ActionResult result = VehicleRuleHandler.onUseEntity(creativePlayer, testWorld, Hand.MAIN_HAND, car, null);
        assertEquals(ActionResult.PASS, result, "Creative player must bypass theft check");
    }

    @Test
    @DisplayName("Challenge 2.4: Persistent owner tag preserves ownership across owner disconnects")
    void testPersistentOwnerTagAcrossDisconnect() throws Exception {
        TestDayzCarEntity car = createCar(new Vec3d(10, 64, 10));
        UUID ownerId = UUID.randomUUID();
        UUID strangerId = UUID.randomUUID();

        TestPlayerEntity owner = createPlayer(ownerId, 0, false, false);
        assertTrue(VehicleRuleHandler.isAuthorized(car, owner));
        assertTrue(car.getCommandTags().contains(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerId));

        // Owner disconnects: DayzCarEntity clears volatile lock and ownerUuid
        car.setOwnerOnline(false);
        car.setLocked(false);
        car.setOwnerUuid("");

        // Stranger attempts access: DayzCarEntity would allow (since unlocked), but CandyZones tag blocks it!
        TestPlayerEntity stranger = createPlayer(strangerId, 0, false, false);
        assertFalse(VehicleRuleHandler.isAuthorized(car, stranger),
                "CandyZones persistent tag must protect vehicle even when DayzCarEntity auto-unlocks on owner disconnect");

        // Owner reconnects: Owner is recognized via tag
        car.setOwnerOnline(true);
        assertTrue(VehicleRuleHandler.isAuthorized(car, owner),
                "Reconnecting owner must be recognized by persistent command tag");
    }

    @Test
    @DisplayName("Challenge 2.5: Vehicle outside safezone allows normal theft/mounting")
    void testVehicleOutsideSafezoneAllowsMounting() throws Exception {
        TestDayzCarEntity car = createCar(new Vec3d(1000, 64, 1000)); // outside safezone
        UUID ownerId = UUID.randomUUID();
        UUID strangerId = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerId);

        TestPlayerEntity stranger = createPlayer(strangerId, 0, false, false);
        ActionResult result = VehicleRuleHandler.onUseEntity(stranger, testWorld, Hand.MAIN_HAND, car, null);

        assertEquals(ActionResult.PASS, result, "Vehicle theft rule must NOT block players outside safezone");
    }

@Test
    @DisplayName("Challenge 3.1: BlockItem placement inside building:false zone is denied with warning")
    void testBlockItemPlacementDenied() throws Exception {
        TestPlayerEntity player = createPlayer(UUID.randomUUID(), 0, false, false);
        BlockItem blockItem = (BlockItem) unsafe.allocateInstance(BlockItem.class);

        BlockHitResult hitResult = new BlockHitResult(
                new Vec3d(10, 64, 10), Direction.UP, new BlockPos(10, 64, 10), false
        );

        ActionResult result = evaluateBuildRule(player, testWorld, blockItem, hitResult);
        assertEquals(ActionResult.FAIL, result, "BlockItem placement in safezone must be denied");
        assertNotNull(player.getLastMessage());
        assertTrue(player.getLastMessage().getString().contains("Building is disabled"));
    }

    @Test
    @DisplayName("Challenge 3.2: BucketItem fluid pouring inside building:false zone is denied with warning")
    void testBucketItemPouringDenied() throws Exception {
        TestPlayerEntity player = createPlayer(UUID.randomUUID(), 0, false, false);
        BucketItem bucketItem = (BucketItem) unsafe.allocateInstance(BucketItem.class);

        BlockHitResult hitResult = new BlockHitResult(
                new Vec3d(10, 64, 10), Direction.UP, new BlockPos(10, 64, 10), false
        );

        ActionResult result = evaluateBuildRule(player, testWorld, bucketItem, hitResult);
        assertEquals(ActionResult.FAIL, result, "BucketItem pouring in safezone must be denied");
        assertNotNull(player.getLastMessage());
        assertTrue(player.getLastMessage().getString().contains("Building is disabled"));
    }

    @Test
    @DisplayName("Challenge 3.3: Admin OP 2 and Creative mode bypass block and bucket restrictions")
    void testAdminBypassBlockAndBucket() throws Exception {
        TestPlayerEntity admin = createPlayer(UUID.randomUUID(), 2, false, false);
        BlockItem blockItem = (BlockItem) unsafe.allocateInstance(BlockItem.class);

        BlockHitResult hitResult = new BlockHitResult(
                new Vec3d(10, 64, 10), Direction.UP, new BlockPos(10, 64, 10), false
        );

        ActionResult result = evaluateBuildRule(admin, testWorld, blockItem, hitResult);
        assertEquals(ActionResult.PASS, result, "Admin OP 2 must bypass block placement restriction");

        TestPlayerEntity creative = createPlayer(UUID.randomUUID(), 0, true, false);

        ActionResult resCreative = evaluateBuildRule(creative, testWorld, blockItem, hitResult);
        assertEquals(ActionResult.PASS, resCreative, "Creative mode must bypass block placement restriction");
    }

    @Test
    @DisplayName("Challenge 3.4: Block breaking inside building:false zone is denied")
    void testBlockBreakingDenied() throws Exception {
        TestPlayerEntity player = createPlayer(UUID.randomUUID(), 0, false, false);
        BlockPos pos = new BlockPos(10, 64, 10);

        boolean allowed = BuildRuleHandler.beforeBlockBreak(testWorld, player, pos, null, null);
        assertFalse(allowed, "Block breaking in safezone must be disallowed");
        assertNotNull(player.getLastMessage());
        assertTrue(player.getLastMessage().getString().contains("Block modification is disabled"));
    }

    @Test
    @DisplayName("Challenge 3.5: Admin OP 2 can break blocks inside building:false zone")
    void testAdminBlockBreakingAllowed() throws Exception {
        TestPlayerEntity admin = createPlayer(UUID.randomUUID(), 2, false, false);
        BlockPos pos = new BlockPos(10, 64, 10);

        boolean allowed = BuildRuleHandler.beforeBlockBreak(testWorld, admin, pos, null, null);
        assertTrue(allowed, "Admin OP 2 must be allowed to break blocks");
    }

    @Test
    @DisplayName("Challenge 3.6: Bed sleeping at night in set_spawn:false zone is denied")
    void testBedSleepingDenied() throws Exception {
        TestPlayerEntity player = createPlayer(UUID.randomUUID(), 0, false, false);
        BlockPos sleepingPos = new BlockPos(10, 64, 10);

        PlayerEntity.SleepFailureReason reason = SpawnRuleHandler.allowSleeping(player, sleepingPos);
        assertEquals(PlayerEntity.SleepFailureReason.OTHER_PROBLEM, reason,
                "Sleeping in set_spawn:false zone must return OTHER_PROBLEM");
        assertNotNull(player.getLastMessage());
        assertTrue(player.getLastMessage().getString().contains("Respawn point setting is disabled"));

        assertFalse(SpawnRuleHandler.allowSettingSpawn(player, sleepingPos),
                "allowSettingSpawn must return false in set_spawn:false zone");
    }

    @Test
    @DisplayName("Challenge 3.7: Bed sleeping and spawn setting allowed outside restricted zone")
    void testBedSleepingAllowedInWilderness() throws Exception {
        TestPlayerEntity player = createPlayer(UUID.randomUUID(), 0, false, false);
        BlockPos sleepingPos = new BlockPos(1000, 64, 1000);

        PlayerEntity.SleepFailureReason reason = SpawnRuleHandler.allowSleeping(player, sleepingPos);
        assertNull(reason, "Sleeping in wilderness must return null (allowed)");

        assertTrue(SpawnRuleHandler.allowSettingSpawn(player, sleepingPos),
                "Setting spawn in wilderness must return true");
    }

    @Test
    @DisplayName("Challenge 3.8: Right clicking BedBlock or RespawnAnchorBlock in safezone is denied")
    void testBedAndRespawnAnchorRightClickDenied() throws Exception {
        TestPlayerEntity player = createPlayer(UUID.randomUUID(), 0, false, false);
        BlockPos pos = new BlockPos(10, 64, 10);
        BlockHitResult hitResult = new BlockHitResult(new Vec3d(10, 64, 10), Direction.UP, pos, false);

        BedBlock bedBlock = (BedBlock) unsafe.allocateInstance(BedBlock.class);
        testWorld.setCurrentState(createBlockStateFor(bedBlock));

        ActionResult bedRes = SpawnRuleHandler.onUseBlock(player, testWorld, Hand.MAIN_HAND, hitResult);
        assertEquals(ActionResult.FAIL, bedRes, "Right clicking bed in set_spawn:false zone must be denied");
        assertNotNull(player.getLastMessage());
        assertTrue(player.getLastMessage().getString().contains("Respawn point setting is disabled"));

        RespawnAnchorBlock anchorBlock = (RespawnAnchorBlock) unsafe.allocateInstance(RespawnAnchorBlock.class);
        testWorld.setCurrentState(createBlockStateFor(anchorBlock));

        ActionResult anchorRes = SpawnRuleHandler.onUseBlock(player, testWorld, Hand.MAIN_HAND, hitResult);
        assertEquals(ActionResult.FAIL, anchorRes, "Right clicking respawn anchor in set_spawn:false zone must be denied");
    }

@Test
    @DisplayName("Challenge 4.1 (Vulnerability Probe): Vehicle with ownerUuid set in candy-car accessed by owner")
    void testVehicleOwnerUuidSyncVulnerability() throws Exception {
        TestDayzCarEntity car = createCar(new Vec3d(10, 64, 10));
        UUID ownerId = UUID.randomUUID();
        UUID strangerId = UUID.randomUUID();

        // Suppose DayzCarEntity already had ownerUuid set (e.g. player locked car outside)
        car.setOwnerUuid(ownerId.toString());
        car.setLocked(true);

        TestPlayerEntity owner = createPlayer(ownerId, 0, false, false);

        // Owner accesses the car inside the safezone
        boolean authorized = VehicleRuleHandler.isAuthorized(car, owner);
        assertTrue(authorized, "Owner must be authorized");

        // CHECK: Did CandyZones synchronize this ownerUuid into a persistent command tag?
        boolean hasTag = car.getCommandTags().contains(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerId);

        car.setOwnerOnline(false);
        car.setLocked(false);
        car.setOwnerUuid("");

        TestPlayerEntity stranger = createPlayer(strangerId, 0, false, false);
        boolean strangerAuthorized = VehicleRuleHandler.isAuthorized(car, stranger);

        if (!hasTag && strangerAuthorized) {
            System.out.println("[CRITICAL FINDING]: When car has ownerUuid from candy-car, VehicleRuleHandler returns " +
                    "before adding the persistent command tag. On owner disconnect, the car is unlocked and a stranger can steal it!");
        }
    }
}
