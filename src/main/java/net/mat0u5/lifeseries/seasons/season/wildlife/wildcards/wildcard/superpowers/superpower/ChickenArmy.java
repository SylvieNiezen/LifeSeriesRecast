
package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower;

//? if >= 26.1 {
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpower;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.utils.interfaces.IPlayer;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ChickenArmy extends Superpower {

    private static final int COOLDOWN_MILLIS = 60_000;
    private static final int EGGS_PER_PRESS = 4;

    private static final double CHICKEN_MOVE_SPEED = 0.36;
    private static final float PECK_DAMAGE = 1.0F;

    private static final double FOLLOW_DISTANCE_SQR = 16.0;
    private static final double SWARM_RANGE = 2.0;
    private static final double RECRUIT_RADIUS = 64.0;

    private static final long TARGET_DURATION_MILLIS = 15_000L;

    private final Set<UUID> armyUuids = new HashSet<>();
    private final Set<UUID> handledEggs = new HashSet<>();

    private UUID targetEntityUuid;
    private long targetExpireTime;

    private static final Map<UUID, ChickenArmy> ACTIVE_INSTANCES = new HashMap<>();

    public ChickenArmy(ServerPlayer player) {
        super(player);
        ACTIVE_INSTANCES.put(player.getUUID(), this);
    }

    @Override
    public Superpowers getSuperpower() {
        return Superpowers.CHICKEN_ARMY;
    }

    @Override
    public int getCooldownMillis() {
        return COOLDOWN_MILLIS;
    }

    @Override
    public KeyPressResult onKeyPressed() {
        ServerPlayer player = getPlayer();

        if (player == null) {
            return KeyPressResult.MISSING;
        }

        if (Mimicry.DISABLE_OTHER_POWER.get() && System.currentTimeMillis() < stolenUntil) {
            return KeyPressResult.STOLEN;
        }

        if (System.currentTimeMillis() < cooldown) {
            sendCooldownPacket();
            return KeyPressResult.COOLDOWN;
        }

        ItemStack eggs = new ItemStack(Items.EGG, EGGS_PER_PRESS);

        if (!player.getInventory().add(eggs)) {
            player.drop(eggs, false, Prediction.PREDICTED);
        }

        ServerLevel level = (ServerLevel) player.level();

        level.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.CHICKEN_EGG,
                SoundSource.PLAYERS,
                1.0F,
                1.1F
        );

        active = true;
        cooldown(COOLDOWN_MILLIS);
        sendCooldownPacket();
        triggerActivated();

        return KeyPressResult.ACTIVATED;
    }

    /**
     * Called when the owner successfully attacks a living entity.
     */
    public static void onEntityAttacked(ServerPlayer attacker, Entity victim) {
        if (attacker == null || !(victim instanceof LivingEntity) || victim == attacker) {
            return;
        }

        ChickenArmy power = ACTIVE_INSTANCES.get(attacker.getUUID());

        if (power != null) {
            power.setTarget(victim.getUUID(), System.currentTimeMillis());
        }
    }

    /**
     * Called when a living entity successfully attacks the owner.
     */
    public static void onPlayerAttackedByEntity(ServerPlayer victim, Entity attacker) {
        if (victim == null || !(attacker instanceof LivingEntity) || attacker == victim) {
            return;
        }

        ChickenArmy power = ACTIVE_INSTANCES.get(victim.getUUID());

        if (power != null) {
            power.setTarget(attacker.getUUID(), System.currentTimeMillis());
        }
    }

    /**
     * Preserves player-versus-player targeting in both directions.
     */
    public static void onPlayerAttacked(ServerPlayer attacker, ServerPlayer victim) {
        if (attacker == null || victim == null || attacker == victim) {
            return;
        }

        long now = System.currentTimeMillis();

        ChickenArmy attackerPower = ACTIVE_INSTANCES.get(attacker.getUUID());

        if (attackerPower != null) {
            attackerPower.setTarget(victim.getUUID(), now);
        }

        ChickenArmy victimPower = ACTIVE_INSTANCES.get(victim.getUUID());

        if (victimPower != null) {
            victimPower.setTarget(attacker.getUUID(), now);
        }
    }

    private void setTarget(UUID targetUuid, long now) {
        targetEntityUuid = targetUuid;
        targetExpireTime = now + TARGET_DURATION_MILLIS;
    }

    @Override
    public void tick() {
        ServerPlayer owner = getPlayer();

        if (owner == null) {
            return;
        }

        if (!((IPlayer) owner).ls$isAlive()) {
            ACTIVE_INSTANCES.remove(owner.getUUID(), this);
            targetEntityUuid = null;
            return;
        }

        ACTIVE_INSTANCES.putIfAbsent(owner.getUUID(), this);

        ServerLevel level = (ServerLevel) owner.level();

        long now = System.currentTimeMillis();
        long gameTime = level.getGameTime();

        // Expire the current combat target.
        if (targetEntityUuid != null && now >= targetExpireTime) {
            targetEntityUuid = null;
        }

        // Detect the owner's thrown eggs.
        handleAllThrownEggs(level, owner);

        // Recruit nearby chickens.
        if (gameTime % 10L == 0L) {
            AABB recruitBox = owner.getBoundingBox().inflate(RECRUIT_RADIUS);

            for (Chicken chicken : level.getEntitiesOfClass(
                    Chicken.class,
                    recruitBox,
                    Entity::isAlive
            )) {
                if (armyUuids.add(chicken.getUUID())) {
                    buffChickenSpeed(chicken);
                }
            }
        }

        // Find the current combat target.
        LivingEntity target = null;

        if (targetEntityUuid != null) {
            Entity candidate = level.getEntity(targetEntityUuid);

            if (candidate instanceof LivingEntity living
                    && living.isAlive()
                    && living.level() == level
                    && living != owner) {

                if (!(living instanceof ServerPlayer player)
                        || ((IPlayer) player).ls$isAlive()) {
                    target = living;
                } else {
                    targetEntityUuid = null;
                }
            } else {
                targetEntityUuid = null;
            }
        }

        // Occasionally tighten the formation so chickens gather behind the owner.
        boolean formUp = (gameTime % 60L) < 20L;

        int index = 0;

        Iterator<UUID> iterator = armyUuids.iterator();

        while (iterator.hasNext()) {
            UUID uuid = iterator.next();

            Entity entity = level.getEntity(uuid);

            if (!(entity instanceof Chicken chicken) || !chicken.isAlive()) {
                iterator.remove();
                continue;
            }

            buffChickenSpeed(chicken);

            if (target != null) {
                // Chase and attack the target.
                chicken.getNavigation().moveTo(target, 1.35);
                chicken.getLookControl().setLookAt(target);

                if (chicken.distanceToSqr(target) <= SWARM_RANGE * SWARM_RANGE) {
                    target.hurtServer(
                            level,
                            level.damageSources().mobAttack(chicken),
                            PECK_DAMAGE
                    );

                    

                    
                    continue;
                }
            } else {
                // Follow the owner in a loose formation.
                Vec3 goalPos = getFormationPos(owner, index, formUp);

                double distanceSqr = chicken.distanceToSqr(
                        goalPos.x,
                        goalPos.y,
                        goalPos.z
                );

                if (distanceSqr > FOLLOW_DISTANCE_SQR || formUp) {
                    chicken.getNavigation().moveTo(
                            goalPos.x,
                            goalPos.y,
                            goalPos.z,
                            1.2
                    );
                } else {
                    chicken.getNavigation().stop();
                }

                chicken.getLookControl().setLookAt(owner);
            }

            // Subtle particles while chickens are moving.
            if (chicken.getDeltaMovement().horizontalDistanceSqr() > 0.008
                    && gameTime % 4L == 0L) {

                level.sendParticles(
                        ParticleTypes.CLOUD,
                        chicken.getX(),
                        chicken.getY() + 0.05,
                        chicken.getZ(),
                        1,
                        0.1,
                        0.02,
                        0.1,
                        0.01
                );
            }

            index++;
        }
    }

    /**
     * Converts the owner's thrown eggs into army chickens when they collide.
     */
    private void handleAllThrownEggs(ServerLevel level, ServerPlayer owner) {
        AABB eggBox = owner.getBoundingBox().inflate(RECRUIT_RADIUS);

        for (ThrownEgg egg : level.getEntitiesOfClass(ThrownEgg.class, eggBox)) {
            if (!egg.isAlive() || handledEggs.contains(egg.getUUID())) {
                continue;
            }

            if (egg.getOwner() != owner) {
                continue;
            }

            if (egg.verticalCollision || egg.horizontalCollision || egg.onGround()) {
                handledEggs.add(egg.getUUID());
                spawnArmyChicken(level, egg.position());
            }
        }

        if (handledEggs.size() > 512) {
            handledEggs.clear();
        }
    }

    /**
     * Creates a new adult chicken and adds it to the army.
     */
    private void spawnArmyChicken(ServerLevel level, Vec3 pos) {
        Chicken chicken = EntityTypes.CHICKEN.create(
                level,
                EntitySpawnReason.TRIGGERED
        );

        if (chicken == null) {
            return;
        }

        chicken.setPos(pos.x, pos.y, pos.z);
        chicken.setAge(0);

        buffChickenSpeed(chicken);

        level.addFreshEntity(chicken);

        armyUuids.add(chicken.getUUID());
    }

    /**
     * Sets the chicken's movement speed.
     */
    private void buffChickenSpeed(Chicken chicken) {
        AttributeInstance speed = chicken.getAttribute(Attributes.MOVEMENT_SPEED);

        if (speed != null && speed.getBaseValue() != CHICKEN_MOVE_SPEED) {
            speed.setBaseValue(CHICKEN_MOVE_SPEED);
        }
    }

    /**
     * Calculates a position behind the owner for the chicken formation.
     */
    private Vec3 getFormationPos(ServerPlayer owner, int index, boolean tight) {
        Vec3 look = owner.getLookAngle();

        Vec3 back = new Vec3(-look.x, 0.0, -look.z);

        if (back.lengthSqr() < 0.001) {
            back = new Vec3(0.0, 0.0, -1.0);
        } else {
            back = back.normalize();
        }

        Vec3 right = new Vec3(-back.z, 0.0, back.x);

        int row = (index / 4) + 1;
        int column = index % 4;

        double spacing = tight ? 0.9 : 1.45;

        double sideOffset = (column - 1.5) * spacing;
        double backOffset = 1.8 + (row * spacing);

        return owner.position()
                .add(back.scale(backOffset))
                .add(right.scale(sideOffset));
    }

    /**
     * Creates a small feather explosion when a chicken lands an attack.
     */
    private void spawnFeatherExplosion(ServerLevel level, Vec3 pos) {
        ItemParticleOption feather = new ItemParticleOption(
                ParticleTypes.ITEM,
                Items.FEATHER
        );

        level.sendParticles(
                feather,
                pos.x,
                pos.y + 0.35,
                pos.z,
                18,
                0.25,
                0.25,
                0.25,
                0.12
        );

        level.sendParticles(
                ParticleTypes.CLOUD,
                pos.x,
                pos.y + 0.3,
                pos.z,
                6,
                0.2,
                0.15,
                0.2,
                0.04
        );
    }

    @Override
    public void deactivate() {
        ServerPlayer player = getPlayer();

        if (player != null) {
            ACTIVE_INSTANCES.remove(player.getUUID(), this);
        }

        armyUuids.clear();
        handledEggs.clear();

        targetEntityUuid = null;
        targetExpireTime = 0L;

        super.deactivate();
    }
}
//?}
