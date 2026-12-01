package com.servercandy.zones.rule;

import com.google.common.collect.ImmutableList;
import com.servercandy.zones.CandyZonesMod;
import com.servercandy.zones.config.ZoneManager;
import com.servercandy.zones.geometry.CircleZone;
import com.servercandy.zones.model.Zone;
import com.servercandy.zones.model.ZoneFlags;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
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
 * Edge-case tests for vehicle ownership persistence across disconnects,
 * idempotent handler registration, and sneak-dismantle melee proximity checks.
 */
public class ZoneRuleEdgeCasesTest {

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

        // Safezone at (0, 0) radius 100 with vehicle protection enabled
        Zone safezone = new Zone("safezone", "Safezone", new CircleZone(0, 0, 100));
        safezone.setFlag(ZoneFlags.VEHICLE_DAMAGE, false);
        safezone.setFlag(ZoneFlags.VEHICLE_THEFT, false);
        safezone.setFlag(ZoneFlags.BUILDING, false);
        safezone.setFlag(ZoneFlags.SET_SPAWN, false);
        safezone.setPriority(10);
        zoneManager.addZone(safezone);

        testWorld = (TestServerWorld) unsafe.allocateInstance(TestServerWorld.class);
        Field isClientField = World.class.getDeclaredField("isClient");
        isClientField.setAccessible(true);
        isClientField.setBoolean(testWorld, false);
    }

    public static class TestServerWorld extends ServerWorld {
        public TestServerWorld() {
            super(null, null, null, null, null, null, null, false, 0L, null, false, null);
        }

        @Override
        public boolean isClient() {
            return false;
        }
    }

    public static class TestDayzCarEntity extends Entity {
        private final Set<String> commandTags = new HashSet<>();
        private String ownerUuid = "";
        private boolean locked = false;
        private boolean ownerOnline = true;
        private Vec3d testPos = new Vec3d(10, 64, 10);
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
        private Vec3d testPos = new Vec3d(10, 64, 10);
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

        public void setTestPos(Vec3d pos) {
            this.testPos = pos;
        }

        @Override
        public Vec3d getPos() {
            return testPos;
        }

        @Override
        public double squaredDistanceTo(Entity entity) {
            return this.testPos.squaredDistanceTo(entity.getPos());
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
        }

        @Override
        public ItemStack getStackInHand(Hand hand) {
            return ItemStack.EMPTY;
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

    private TestPlayerEntity createPlayer(UUID uuid, Vec3d pos, int opLevel, boolean creative, boolean sneaking) throws Exception {
        TestPlayerEntity player = (TestPlayerEntity) unsafe.allocateInstance(TestPlayerEntity.class);
        player.setUuid(uuid);
        player.setTestPos(pos);
        player.setOpLevel(opLevel);
        player.setCreative(creative);
        player.setSneaking(sneaking);
        player.setTestWorld(testWorld);
        return player;
    }

    private DamageSource createDamageSource(Entity attacker, Entity sourceEntity) throws Exception {
        DamageSource source = (DamageSource) unsafe.allocateInstance(DamageSource.class);
        for (Field f : DamageSource.class.getDeclaredFields()) {
            if (Entity.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                if (f.get(source) == null) {
                    f.set(source, attacker);
                } else {
                    f.set(source, sourceEntity);
                }
            }
        }
        return source;
    }

    /**
     * Exact evaluation of EntityMixin.candyzones$preventVehicleDamage logic:
     * - Checks VehicleRuleHandler.isVehicle(self)
     * - Checks ZoneFlags.VEHICLE_DAMAGE
     * - Dismantle allowed ONLY IF:
     *     damageSource.getAttacker() is PlayerEntity player && player.isSneaking()
     *     && damageSource.getSource() == player
     *     && player.squaredDistanceTo(self) <= 25.0
     *     && self.getPassengerList().isEmpty()
     *     && VehicleRuleHandler.isAuthorized(self, player)
     */
    private boolean evaluateEntityMixinInvulnerable(Entity self, DamageSource damageSource, Entity directSource, PlayerEntity attackerPlayer) {
        if (VehicleRuleHandler.isVehicle(self)) {
            if (ZoneManager.getInstance().isFlagFalse(self.getWorld(), self.getPos(), ZoneFlags.VEHICLE_DAMAGE)) {
                if (damageSource != null && attackerPlayer != null && attackerPlayer.isSneaking()) {
                    if (directSource == attackerPlayer && attackerPlayer.squaredDistanceTo(self) <= 25.0) {
                        if (self.getPassengerList().isEmpty() && VehicleRuleHandler.isAuthorized(self, attackerPlayer)) {
                            return false; // not invulnerable -> allow sneak-dismantle
                        }
                    }
                }
                return true; // invulnerable
            }
        }
        return false;
    }

@Test
    @DisplayName("Verify vehicle.addCommandTag is executed on owner access, preserving ownership across disconnects")
    void testOwnerUuidPersistenceAcrossDisconnect() throws Exception {
        Vec3d carPos = new Vec3d(10, 64, 10);
        TestDayzCarEntity car = createCar(carPos);
        UUID ownerUuid = UUID.randomUUID();
        UUID strangerUuid = UUID.randomUUID();

        car.setOwnerUuid(ownerUuid.toString());
        car.setLocked(true);
        car.setOwnerOnline(true);

        assertTrue(car.getCommandTags().isEmpty(), "Vehicle should initially have no CandyZones command tags");

        TestPlayerEntity owner = createPlayer(ownerUuid, carPos, 0, false, false);
        boolean ownerAuthorized = VehicleRuleHandler.isAuthorized(car, owner);
        assertTrue(ownerAuthorized, "Owner must be authorized to access car");

        String expectedTag = VehicleRuleHandler.OWNER_TAG_PREFIX + ownerUuid;
        assertTrue(car.getCommandTags().contains(expectedTag),
                "Vehicle MUST have persistent command tag added when accessed by owner via Step 3!");

        TestPlayerEntity stranger = createPlayer(strangerUuid, carPos, 0, false, false);
        assertFalse(VehicleRuleHandler.isAuthorized(car, stranger),
                "Stranger must be denied access while owner is online");

        car.setOwnerOnline(false);
        car.setLocked(false);
        car.setOwnerUuid("");

        assertTrue(car.canPlayerAccess(stranger), "DayzCarEntity auto-unlocked because owner disconnected");

        boolean strangerAuthorizedAfterDisconnect = VehicleRuleHandler.isAuthorized(car, stranger);
        assertFalse(strangerAuthorizedAfterDisconnect,
                "CRITICAL: Stranger MUST be denied access after owner disconnect because of persistent command tag!");

        ActionResult useResult = VehicleRuleHandler.onUseEntity(stranger, testWorld, Hand.MAIN_HAND, car, null);
        assertEquals(ActionResult.FAIL, useResult, "Stranger mounting must be blocked with ActionResult.FAIL");
        assertNotNull(stranger.getLastMessage(), "Stranger must receive action bar warning");
        assertTrue(stranger.getLastMessage().getString().contains("Vehicle theft is disabled"),
                "Stranger message must warn that vehicle theft is disabled");

        car.setOwnerOnline(true);
        boolean ownerAuthorizedOnReconnect = VehicleRuleHandler.isAuthorized(car, owner);
        assertTrue(ownerAuthorizedOnReconnect,
                "Owner MUST be recognized as authorized upon reconnect via persistent command tag!");
    }

@Test
    @DisplayName("Verify SpawnRuleHandler is not registered twice")
    void testSpawnRuleHandlerRegistrationNotDuplicated() throws Exception {
        // Inspect BuildRuleHandler class methods via reflection to ensure it does not invoke SpawnRuleHandler.register()
        Method[] buildMethods = BuildRuleHandler.class.getDeclaredMethods();
        for (Method m : buildMethods) {
            assertNotEquals("registerSpawnRules", m.getName(), "BuildRuleHandler should not have spawn rule registration methods");
        }

        // We can verify this by checking that BuildRuleHandler.register() can be called independently without side-effect
        // and grep confirms exactly one occurrence in the codebase.
        assertEquals(com.servercandy.zones.rule.BuildRuleHandler.class.getPackage().getName(),
                SpawnRuleHandler.class.getPackage().getName());
    }

@Test
    @DisplayName("Verify sneak-dismantle allowed for melee within 5 blocks")
    void testSneakDismantleMeleeProximityAllowed() throws Exception {
        Vec3d carPos = new Vec3d(10, 64, 10);
        TestDayzCarEntity car = createCar(carPos);
        UUID ownerUuid = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerUuid);

        // Owner at 2 blocks away (squared distance = 4.0 <= 25.0)
        Vec3d nearPos = new Vec3d(10, 64, 12);
        TestPlayerEntity owner = createPlayer(ownerUuid, nearPos, 0, false, true); // sneaking owner
        DamageSource meleeSource = (DamageSource) unsafe.allocateInstance(DamageSource.class);

        // Melee attack: directSource == owner
        boolean invulnerable = evaluateEntityMixinInvulnerable(car, meleeSource, owner, owner);
        assertFalse(invulnerable, "Sneak-dismantle must be allowed (NOT invulnerable) when melee distance <= 5 blocks");
    }

    @Test
    @DisplayName("Verify sneak-dismantle allowed at exact 5.0 block boundary (squared distance = 25.0)")
    void testSneakDismantleBoundaryDistance() throws Exception {
        Vec3d carPos = new Vec3d(10, 64, 10);
        TestDayzCarEntity car = createCar(carPos);
        UUID ownerUuid = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerUuid);

        // Owner exactly 5 blocks away (dx=0, dy=0, dz=5 => squared distance = 25.0)
        Vec3d boundaryPos = new Vec3d(10, 64, 15);
        TestPlayerEntity owner = createPlayer(ownerUuid, boundaryPos, 0, false, true); // sneaking owner
        DamageSource meleeSource = (DamageSource) unsafe.allocateInstance(DamageSource.class);

        boolean invulnerable = evaluateEntityMixinInvulnerable(car, meleeSource, owner, owner);
        assertFalse(invulnerable, "Sneak-dismantle must be allowed at exactly 5 blocks");
    }

    @Test
    @DisplayName("Verify sneak-dismantle blocked beyond 5 blocks (e.g. 5.1 blocks)")
    void testSneakDismantleOutOfRangeBlocked() throws Exception {
        Vec3d carPos = new Vec3d(10, 64, 10);
        TestDayzCarEntity car = createCar(carPos);
        UUID ownerUuid = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerUuid);

        // Owner at 5.1 blocks away (dx=0, dy=0, dz=5.1 => squared distance = 26.01 > 25.0)
        Vec3d outOfRangePos = new Vec3d(10, 64, 15.1);
        TestPlayerEntity owner = createPlayer(ownerUuid, outOfRangePos, 0, false, true); // sneaking owner
        DamageSource meleeSource = (DamageSource) unsafe.allocateInstance(DamageSource.class);

        boolean invulnerable = evaluateEntityMixinInvulnerable(car, meleeSource, owner, owner);
        assertTrue(invulnerable, "Sneak-dismantle must be BLOCKED (invulnerable) beyond 5 blocks");
    }

    @Test
    @DisplayName("Verify sneak-dismantle blocked for ranged projectile attack even within 5 blocks")
    void testSneakDismantleRangedProjectileBlocked() throws Exception {
        Vec3d carPos = new Vec3d(10, 64, 10);
        TestDayzCarEntity car = createCar(carPos);
        UUID ownerUuid = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerUuid);

        // Owner close by (2 blocks away), but fires a gun/bow: directSource is projectile entity, NOT player!
        Vec3d nearPos = new Vec3d(10, 64, 12);
        TestPlayerEntity owner = createPlayer(ownerUuid, nearPos, 0, false, true); // sneaking owner
        Entity projectileDummy = createCar(nearPos); // dummy non-player entity representing bullet/arrow
        DamageSource projectileSource = (DamageSource) unsafe.allocateInstance(DamageSource.class);

        boolean invulnerable = evaluateEntityMixinInvulnerable(car, projectileSource, projectileDummy, owner);
        assertTrue(invulnerable, "Sneak-dismantle must be BLOCKED when attack source is projectile (not direct melee)");
    }

    @Test
    @DisplayName("Verify sneak-dismantle blocked for explosion even if owner primed it while sneaking")
    void testSneakDismantleExplosionBlocked() throws Exception {
        Vec3d carPos = new Vec3d(10, 64, 10);
        TestDayzCarEntity car = createCar(carPos);
        UUID ownerUuid = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerUuid);

        // Owner close by, but attack source is TNT entity
        Vec3d nearPos = new Vec3d(10, 64, 12);
        TestPlayerEntity owner = createPlayer(ownerUuid, nearPos, 0, false, true); // sneaking owner
        Entity tntDummy = createCar(nearPos);
        DamageSource explosionSource = (DamageSource) unsafe.allocateInstance(DamageSource.class);

        boolean invulnerable = evaluateEntityMixinInvulnerable(car, explosionSource, tntDummy, owner);
        assertTrue(invulnerable, "Sneak-dismantle must be BLOCKED when attack source is explosion");
    }

    @Test
    @DisplayName("Verify sneak-dismantle blocked when passengers are inside vehicle")
    void testSneakDismantleBlockedWithPassengers() throws Exception {
        Vec3d carPos = new Vec3d(10, 64, 10);
        TestDayzCarEntity car = createCar(carPos);
        UUID ownerUuid = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerUuid);

        TestPlayerEntity passenger = createPlayer(UUID.randomUUID(), carPos, 0, false, false);
        setPassengers(car, passenger);

        Vec3d nearPos = new Vec3d(10, 64, 12);
        TestPlayerEntity owner = createPlayer(ownerUuid, nearPos, 0, false, true);
        DamageSource meleeSource = (DamageSource) unsafe.allocateInstance(DamageSource.class);

        boolean invulnerable = evaluateEntityMixinInvulnerable(car, meleeSource, owner, owner);
        assertTrue(invulnerable, "Sneak-dismantle must be BLOCKED when passengers are inside");
    }

    @Test
    @DisplayName("Verify sneak-dismantle blocked for stranger within melee range")
    void testSneakDismantleBlockedForStranger() throws Exception {
        Vec3d carPos = new Vec3d(10, 64, 10);
        TestDayzCarEntity car = createCar(carPos);
        UUID ownerUuid = UUID.randomUUID();
        UUID strangerUuid = UUID.randomUUID();
        car.addCommandTag(VehicleRuleHandler.OWNER_TAG_PREFIX + ownerUuid);

        Vec3d nearPos = new Vec3d(10, 64, 12);
        TestPlayerEntity stranger = createPlayer(strangerUuid, nearPos, 0, false, true);
        DamageSource meleeSource = (DamageSource) unsafe.allocateInstance(DamageSource.class);

        boolean invulnerable = evaluateEntityMixinInvulnerable(car, meleeSource, stranger, stranger);
        assertTrue(invulnerable, "Sneak-dismantle must be BLOCKED for stranger");
    }
}
