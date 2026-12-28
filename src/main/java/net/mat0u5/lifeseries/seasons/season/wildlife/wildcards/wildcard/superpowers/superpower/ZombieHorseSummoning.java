package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower;

//? if >= 26.1 {
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpower;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.utils.interfaces.IPlayer;
import net.mat0u5.lifeseries.utils.player.PlayerUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.ZombieHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

public class ZombieHorseSummoning extends Superpower {

    private static final Component SUPER_HORSE_NAME = Component.literal("Super Horse");

    
    private static final int SUMMON_COOLDOWN_MILLIS = 60_000;      // 60 seconds
    private static final int DEATH_COOLDOWN_MILLIS  = 5 * 60_000;  // 5 minutes

    
    private static final double MAX_HEALTH     = 50.0;  // 25 hearts
    private static final double MOVEMENT_SPEED = 0.45;  // ~2x average normal horse (0.225)
    private static final double JUMP_STRENGTH  = 1.05;  // ~5-6 block jump height

    
    private static final int ANIMATION_TICKS = 20;

    private enum AnimState {
        NONE, SUMMONING, DESUMMONING
    }

    private UUID activeHorseUuid = null;
    private AnimState animState = AnimState.NONE;
    private int animTimer = 0;

    
    private boolean hasSavedHorse = false;
    private float savedHealth = (float) MAX_HEALTH;
    private Component savedCustomName = SUPER_HORSE_NAME;
    private ItemStack savedSaddle = ItemStack.EMPTY;
    private ItemStack savedBodyArmor = ItemStack.EMPTY;

    public ZombieHorseSummoning(ServerPlayer player) {
        super(player);
    }

    @Override
    public Superpowers getSuperpower() {
        return Superpowers.ZOMBIE_HORSE_SUMMONING;
    }

    @Override
    public int getCooldownMillis() {
        return SUMMON_COOLDOWN_MILLIS;
    }

    @Override
    public KeyPressResult onKeyPressed() {
        ServerPlayer player = getPlayer();
        if (player == null) return KeyPressResult.MISSING;

        if (Mimicry.DISABLE_OTHER_POWER.get() && System.currentTimeMillis() < stolenUntil) {
            return KeyPressResult.STOLEN;
        }

        ServerLevel level = (ServerLevel) player.level();

        
        if (activeHorseUuid != null) {
            Entity entity = level.getEntity(activeHorseUuid);
            if (entity instanceof ZombieHorse horse && horse.isAlive()) {
                if (animState == AnimState.NONE) {
                    startDesummonAnimation(level, horse);
                }
                return KeyPressResult.DEACTIVATED;
            } else {
                handleHorseDeath(player);
                return KeyPressResult.COOLDOWN;
            }
        }

        
        if (System.currentTimeMillis() < cooldown) {
            sendCooldownPacket();
            return KeyPressResult.COOLDOWN;
        }

        summonHorse(player, level);
        return KeyPressResult.ACTIVATED;
    }

    private void summonHorse(ServerPlayer player, ServerLevel level) {
        Optional<EntityType<?>> typeOpt = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse("minecraft:zombie_horse"));
        if (typeOpt.isEmpty()) return;

        Entity created = typeOpt.get().create(level, EntitySpawnReason.COMMAND);
        if (!(created instanceof ZombieHorse horse)) return;

        Vec3 look = player.getLookAngle();
        Vec3 spawnPos = player.position().add(look.x * 2.5, 0.0, look.z * 2.5);

        applySuperStats(horse);

        if (hasSavedHorse) {
            horse.setHealth(Math.min(savedHealth, (float) MAX_HEALTH));
            horse.setCustomName(savedCustomName != null ? savedCustomName : SUPER_HORSE_NAME);
            if (!savedSaddle.isEmpty()) {
                horse.setItemSlot(EquipmentSlot.SADDLE, savedSaddle.copy());
            } else {
                horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
            }
            if (!savedBodyArmor.isEmpty()) {
                horse.setItemSlot(EquipmentSlot.BODY, savedBodyArmor.copy());
            }
        } else {
            horse.setHealth((float) MAX_HEALTH);
            horse.setCustomName(SUPER_HORSE_NAME);
            horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        }

        horse.setCustomNameVisible(true);
        horse.setPos(spawnPos.x, player.getY(), spawnPos.z);
        horse.setYRot(player.getYRot());
        horse.setTamed(true);
        horse.setOwner(player);
        horse.clearFire();
        horse.fallDistance = 0.0F;
        applyHorseImmunities(horse, ANIMATION_TICKS + 40);

        
        lockForAnimation(horse, ANIMATION_TICKS);
        setScale(horse, 0.05);

        level.addFreshEntity(horse);

        this.activeHorseUuid = horse.getUUID();
        this.active = true;
        this.animState = AnimState.SUMMONING;
        this.animTimer = 0;

        
        cooldown(SUMMON_COOLDOWN_MILLIS);
        sendCooldownPacket();
        triggerActivated();

        
        spawnBatSignalBeacon(level, horse.position(), true);
        level.playSound(null, horse.getX(), horse.getY(), horse.getZ(),
                SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.65F, 1.35F);
        level.playSound(null, horse.getX(), horse.getY(), horse.getZ(),
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.35F, 1.6F);
    }

    private void startDesummonAnimation(ServerLevel level, ZombieHorse horse) {
        horse.ejectPassengers();
        lockForAnimation(horse, ANIMATION_TICKS);

        this.animState = AnimState.DESUMMONING;
        this.animTimer = 0;

        
        this.cooldown = 0L;
        sendCooldownPacket();

        spawnBatSignalBeacon(level, horse.position(), false);
        level.playSound(null, horse.getX(), horse.getY(), horse.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.85F, 0.6F);
    }

    @Override
    public void tick() {
        ServerPlayer player = getPlayer();
        if (player == null || activeHorseUuid == null) return;

        if (!((IPlayer) player).ls$isAlive()) {
            desummonImmediate(player);
            return;
        }

        ServerLevel level = (ServerLevel) player.level();
        Entity entity = level.getEntity(activeHorseUuid);

        if (!(entity instanceof ZombieHorse horse) || !horse.isAlive()) {
            handleHorseDeath(player);
            return;
        }

        
        horse.clearFire();
        horse.fallDistance = 0.0F;
        if (!horse.hasCustomName()) {
            horse.setCustomName(SUPER_HORSE_NAME);
        }
        horse.setCustomNameVisible(true);
        if (level.getGameTime() % 20L == 0L) {
            applyHorseImmunities(horse, 80);
        }

        if (animState == AnimState.SUMMONING) {
            animTimer++;
            float progress = (float) animTimer / ANIMATION_TICKS; // 0.0 -> 1.0

            
            setScale(horse, Math.max(0.05, progress));
            horse.setYRot(horse.getYRot() + (38.0F * (1.25F - progress)));
            spawnBatSignalFrame(level, horse.position(), progress, true);

            if (animTimer >= ANIMATION_TICKS) {
                setScale(horse, 1.0);
                unlockAfterAnimation(horse);
                animState = AnimState.NONE;

                spawnMaterialiseShockwave(level, horse.position(), true);
                level.playSound(null, horse.getX(), horse.getY(), horse.getZ(),
                        SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.35F, 1.5F);
            }
        } else if (animState == AnimState.DESUMMONING) {
            animTimer++;
            float progress = 1.0F - ((float) animTimer / ANIMATION_TICKS); // 1.0 -> 0.0

            
            setScale(horse, Math.max(0.05, progress));
            horse.setYRot(horse.getYRot() - (38.0F * (1.25F - progress)));
            spawnBatSignalFrame(level, horse.position(), progress, false);

            if (animTimer >= ANIMATION_TICKS) {
                saveHorseState(horse);
                spawnMaterialiseShockwave(level, horse.position(), false);
                horse.discard();

                this.activeHorseUuid = null;
                this.active = false;
                this.animState = AnimState.NONE;
            }
        }
    }

    private void applyHorseImmunities(ZombieHorse horse, int durationTicks) {
        horse.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, durationTicks, 0, false, false, false));
        horse.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, durationTicks, 0, false, false, false));
    }

    private void lockForAnimation(ZombieHorse horse, int durationTicks) {
        horse.setNoAi(true);
        horse.addEffect(new MobEffectInstance(MobEffects.DARKNESS, durationTicks, 0, false, false, false));
        horse.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, durationTicks, 255, false, false, false));
    }

    private void unlockAfterAnimation(ZombieHorse horse) {
        horse.setNoAi(false);
        horse.removeEffect(MobEffects.RESISTANCE);
    }

    private void saveHorseState(ZombieHorse horse) {
        this.hasSavedHorse = true;
        this.savedHealth = horse.getHealth();
        this.savedCustomName = horse.hasCustomName() ? horse.getCustomName() : SUPER_HORSE_NAME;
        this.savedSaddle = horse.getItemBySlot(EquipmentSlot.SADDLE).copy();
        this.savedBodyArmor = horse.getItemBySlot(EquipmentSlot.BODY).copy();
    }

    private void desummonImmediate(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        Entity entity = level.getEntity(activeHorseUuid);
        if (entity instanceof ZombieHorse horse && horse.isAlive()) {
            saveHorseState(horse);
            horse.discard();
        }
        this.activeHorseUuid = null;
        this.active = false;
        this.animState = AnimState.NONE;
    }

    private void handleHorseDeath(ServerPlayer player) {
        this.activeHorseUuid = null;
        this.active = false;
        this.animState = AnimState.NONE;

        
        this.hasSavedHorse = false;
        this.savedHealth = (float) MAX_HEALTH;
        this.savedCustomName = SUPER_HORSE_NAME;
        this.savedSaddle = ItemStack.EMPTY;
        this.savedBodyArmor = ItemStack.EMPTY;

        
        cooldown(DEATH_COOLDOWN_MILLIS);
        sendCooldownPacket();
        PlayerUtils.displayMessageToPlayer(player,
                Component.literal("§4Your Super Horse was killed! 5m until resummoning."), 60);
    }

    private void applySuperStats(ZombieHorse horse) {
        AttributeInstance maxHealth = horse.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) maxHealth.setBaseValue(MAX_HEALTH);

        AttributeInstance speed = horse.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(MOVEMENT_SPEED);

        AttributeInstance jump = horse.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null) jump.setBaseValue(JUMP_STRENGTH);
    }

    private void setScale(ZombieHorse horse, double scale) {
        AttributeInstance scaleAttr = horse.getAttribute(Attributes.SCALE);
        if (scaleAttr != null) scaleAttr.setBaseValue(scale);
    }

    private void spawnBatSignalBeacon(ServerLevel level, Vec3 pos, boolean summoning) {
        
        int points = 24;
        double radius = 2.6;
        for (int i = 0; i < points; i++) {
            double angle = (2.0 * Math.PI * i) / points;
            double x = pos.x + Math.cos(angle) * radius;
            double z = pos.z + Math.sin(angle) * radius;
            level.sendParticles(ParticleTypes.SMOKE, x, pos.y + 0.1, z, 1, 0, 0.04, 0, 0.01);
            if (summoning) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, pos.y + 0.15, z, 1, 0, 0.08, 0, 0.01);
            }
        }
        
        for (double y = 0.0; y <= 6.5; y += 0.45) {
            level.sendParticles(ParticleTypes.SQUID_INK, pos.x, pos.y + y, pos.z, 3, 0.35, 0.05, 0.35, 0.01);
        }
    }

    private void spawnBatSignalFrame(ServerLevel level, Vec3 pos, float progress, boolean summoning) {
        double radius = summoning ? (2.4 * (1.15 - progress) + 0.4) : (0.5 + 2.1 * (1.0 - progress));
        int arms = 8;

        for (int i = 0; i < arms; i++) {
            double angle = (animTimer * (summoning ? 0.55 : -0.55)) + (i * (2.0 * Math.PI / arms));
            double x = pos.x + Math.cos(angle) * radius;
            double z = pos.z + Math.sin(angle) * radius;
            double y = pos.y + 0.3 + (progress * 1.6);

            
            level.sendParticles(ParticleTypes.SQUID_INK, x, y, z, 2, 0.08, 0.12, 0.08, 0.01);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y * 0.9 + pos.y * 0.1, z, 1, 0.05, 0.05, 0.05, 0.01);

            
            if (i % 2 == 0) {
                level.sendParticles(ParticleTypes.PORTAL, x, y + 0.25, z, 2, 0.0, 0.0, 0.0, 0.15);
            }
        }

        
        double beamHeight = summoning ? (5.5 * (1.0 - progress)) : (5.5 * progress);
        for (double h = 0.0; h <= beamHeight; h += 0.7) {
            level.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y + h, pos.z, 2, 0.25, 0.05, 0.25, 0.01);
        }
    }

    private void spawnMaterialiseShockwave(ServerLevel level, Vec3 pos, boolean summoned) {
        int ringPoints = 32;
        double radius = summoned ? 3.2 : 1.8;
        for (int i = 0; i < ringPoints; i++) {
            double angle = (2.0 * Math.PI * i) / ringPoints;
            double vx = Math.cos(angle) * 0.28;
            double vz = Math.sin(angle) * 0.28;
            double x = pos.x + Math.cos(angle) * (summoned ? 0.6 : radius);
            double z = pos.z + Math.sin(angle) * (summoned ? 0.6 : radius);
            level.sendParticles(ParticleTypes.SQUID_INK, x, pos.y + 0.4, z, 0, vx, 0.05, vz, 1.0);
        }
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y + 1.0, pos.z, 35, 0.9, 0.8, 0.9, 0.08);
        level.sendParticles(ParticleTypes.ASH, pos.x, pos.y + 1.2, pos.z, 45, 1.4, 1.1, 1.4, 0.05);
    }

    @Override
    public void deactivate() {
        ServerPlayer player = getPlayer();
        if (player != null && activeHorseUuid != null) {
            desummonImmediate(player);
        }
        super.deactivate();
    }
}
//?}