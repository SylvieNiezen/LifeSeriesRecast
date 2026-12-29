
package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower;

//? if >= 26.1 {
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpower;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.utils.interfaces.IPlayer;
import net.mat0u5.lifeseries.utils.player.PlayerUtils;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;

//? if >= 1.21.2 {
import net.minecraft.world.item.equipment.Equippable;
import net.mat0u5.matlib.utils.world.ItemStackUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Unit;
import java.util.Optional;
import net.mat0u5.lifeseries.utils.other.IdentifierHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
//?}
//? if >=1.21.2 && <= 1.21.4
//import net.minecraft.world.item.component.Unbreakable;
//? if >= 1.21.5
import net.minecraft.world.item.component.TooltipDisplay;
//? if >= 1.21.6
import net.minecraft.core.registries.BuiltInRegistries;


public class CrowFlight extends Superpower {
    private static final double LAUNCH_SPEED = 2.05;
    private static final double DIVE_FORWARD = 0.9;
    private static final double DIVE_LIFT = 0.5;
    private static final double DIVE_GRAVITY = 0.1;
    private static final double MAX_DIVE_SPEED = 2.5;
    private static final int MAX_DIVE_TICKS = 60;
    private static final float BASE_DAMAGE = 2.0F;
    private static final float DAMAGE_PER_BLOCK = 0.6F;
    private static final float MAX_DAMAGE = 20.0F;

    private boolean diving = false;
    private int diveTicks = 0;
    private int stuckTicks = 0;
    private double diveStartY = 0;
    private Vec3 direction = Vec3.ZERO;
    private Vec3 lastPosition = Vec3.ZERO;
    private boolean fallProtected = false;
    private int protectedTicks = 0;
    private boolean clearedOldFlight = false;

    public CrowFlight(ServerPlayer player) {
        super(player);
    }

    @Override
    public Superpowers getSuperpower() {
        return Superpowers.CROW_FLIGHT;
    }

    @Override
    public int getCooldownMillis() {
        return 5000;
    }

    @Override
    public KeyPressResult onKeyPressed() {
        ServerPlayer player = getPlayer();
        if (player == null) return KeyPressResult.MISSING;
        if (Mimicry.DISABLE_OTHER_POWER.get() && System.currentTimeMillis() < stolenUntil) return KeyPressResult.STOLEN;
        if (diving) return KeyPressResult.ACTIVATED;

        // Shared cooldown for both launching and diving
        if (System.currentTimeMillis() < cooldown) {
            sendCooldownPacket();
            return KeyPressResult.COOLDOWN;
        }

        ServerLevel level = (ServerLevel) player.level();

        if (player.onGround()) {
            player.setDeltaMovement(0, LAUNCH_SPEED, 0);
            player.syncVelocity = true;
            protectFromFall();
            feathers(level, player.position(), 30, 0.6);
            sound(level, player, SoundEvents.ENDER_DRAGON_FLAP, 1.0F);

            triggerActivated();
            cooldown(getCooldownMillis());
            sendCooldownPacket();

            return KeyPressResult.ACTIVATED;
        }

        Vec3 look = player.getLookAngle();
        direction = new Vec3(look.x, 0, look.z).normalize();
        diving = true;
        active = true;
        diveTicks = 0;
        stuckTicks = 0;
        diveStartY = player.getY();
        lastPosition = player.position();
        player.stopFallFlying();
        protectFromFall();
        sound(level, player, SoundEvents.PHANTOM_SWOOP, 0.8F);
        triggerActivated();

        // Start the cooldown immediately when the dive begins
        cooldown(getCooldownMillis());
        sendCooldownPacket();

        return KeyPressResult.ACTIVATED;
    }

    @Override
    public void tick() {
        ServerPlayer player = getPlayer();
        if (player == null || player.isSpectator()) {
            diving = false;
            return;
        }

        if (!clearedOldFlight) {
            clearedOldFlight = true;
            if (!player.isCreative() && player.getAbilities().mayfly) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }

        if (((IPlayer) player).ls$isAlive()) giveHelmet();

        if (fallProtected) {
            player.fallDistance = 0.0F;
            if (!diving && ++protectedTicks > 10 && (player.onGround() || player.isInWater())) fallProtected = false;
        }

        if (!diving) return;
        if (!((IPlayer) player).ls$isAlive()) {
            endDive();
            return;
        }

        diveTicks++;
        if (player.isFallFlying()) player.stopFallFlying();
        ServerLevel level = (ServerLevel) player.level();

        double vertical = Math.max(-MAX_DIVE_SPEED, DIVE_LIFT - DIVE_GRAVITY * diveTicks);
        Vec3 velocity = direction.scale(DIVE_FORWARD).add(0, vertical, 0);
        player.setDeltaMovement(velocity);
        player.syncVelocity = true;
        feathers(level, player.position().add(0, 0.8, 0), 4, 0.3);

        for (LivingEntity target : level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().expandTowards(velocity).inflate(2.5)
        )) {
            if (target == player || !target.isAlive()) continue;

            if (target instanceof ServerPlayer targetPlayer) {
                if (targetPlayer.isSpectator() || !((IPlayer) targetPlayer).ls$isAlive()) continue;
            }

            hit(level, player, target);
            return;
        }

        stuckTicks = player.position().distanceToSqr(lastPosition) < 0.01 ? stuckTicks + 1 : 0;
        lastPosition = player.position();
        boolean landed = diveTicks > 5 && (player.onGround() || player.isInWater());
        if (landed || stuckTicks >= 4 || diveTicks >= MAX_DIVE_TICKS) endDive();
    }

    private void hit(ServerLevel level, ServerPlayer player, LivingEntity target) {
        double descended = Math.max(0, diveStartY - target.getY());
        float damage = Math.min(MAX_DAMAGE, BASE_DAMAGE + DAMAGE_PER_BLOCK * (float) descended);

        DamageSource damageSource = new DamageSource(
                level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.MAGIC),
                player,
                player
        ) {
            @Override
            public Component getLocalizedDeathMessage(LivingEntity victim) {
                return Component.translatable(
                        "death.attack.scratch_attacked",
                        victim.getDisplayName(),
                        player.getDisplayName()
                );
            }
        };

        target.hurtServer(level, damageSource, damage);

        Vec3 point = target.position().add(0, 1.0, 0);
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, point.x, point.y, point.z, 60, 0.5, 0.6, 0.5, 0.6);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, point.x, point.y, point.z, 6, 0.8, 0.4, 0.8, 0.0);
        feathers(level, point, 80, 0.8);
        sound(level, target, SoundEvents.TRIDENT_HIT, 0.8F);

        player.setDeltaMovement(0, 0.6, 0);
        player.syncVelocity = true;
        endDive();
    }

    private void protectFromFall() {
        fallProtected = true;
        protectedTicks = 0;
    }

    private void endDive() {
        protectedTicks = 0;
        diving = false;
        active = false;
    }

    private void feathers(ServerLevel level, Vec3 pos, int count, double spread) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COAL_BLOCK.defaultBlockState()),
                pos.x, pos.y, pos.z, count, spread, spread, spread, 0.05);
    }

    // Accepts both players and mobs
    private void sound(ServerLevel level, LivingEntity entity, net.minecraft.sounds.SoundEvent sound, float pitch) {
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
    }

    @Override
    public void deactivate() {
        diving = false;
        fallProtected = false;
        ServerPlayer player = getPlayer();
        if (player != null && ItemStackUtils.hasCustomComponentEntry(PlayerUtils.getEquipmentSlot(player, 3), "FlightSuperpower")) {
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        }
        super.deactivate();
    }

    private void giveHelmet() {
        //? if >= 1.21.2 {
        ServerPlayer player = getPlayer();
        if (player != null) {
            if (ItemStackUtils.hasCustomComponentEntry(PlayerUtils.getEquipmentSlot(player, 3), "FlightSuperpower")) return;

            ItemStack helmet = new ItemStack(Items.IRON_NUGGET);
            helmet.enchant(ItemStackUtils.getEnchantmentEntry(Enchantments.BINDING_CURSE), 1);
            helmet.enchant(ItemStackUtils.getEnchantmentEntry(Enchantments.VANISHING_CURSE), 1);
            ItemEnchantments enchantmentsComponent = helmet.get(DataComponents.ENCHANTMENTS);

            //? if <= 1.21.4 {
            /*if (enchantmentsComponent != null) {
                helmet.set(DataComponents.ENCHANTMENTS, enchantmentsComponent.withTooltip(false));
            }
            helmet.set(DataComponents.UNBREAKABLE, new Unbreakable(false));
            helmet.set(DataComponents.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
            *///?} else {
            helmet.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
            helmet.set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT
                    .withHidden(DataComponents.ENCHANTMENTS, true)
                    .withHidden(DataComponents.UNBREAKABLE, true)
            );
            //?}

            helmet.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
            helmet.set(DataComponents.ITEM_NAME, Component.nullToEmpty("Winged Helmet"));
            helmet.set(DataComponents.ITEM_MODEL, IdentifierHelper.lifeseries("winged_helmet"));
            helmet.set(DataComponents.GLIDER, Unit.INSTANCE);

            //? if <= 1.21.4 {
            /*helmet.set(DataComponents.EQUIPPABLE, new Equippable(EquipmentSlot.HEAD, SoundEvents.ARMOR_EQUIP_GENERIC, Optional.empty(), Optional.empty(), Optional.empty(), false, false, false));
            *///?} else if <= 1.21.5 {
            /*helmet.set(DataComponents.EQUIPPABLE, new Equippable(EquipmentSlot.HEAD, SoundEvents.ARMOR_EQUIP_GENERIC, Optional.empty(), Optional.empty(), Optional.empty(), false, false, false, false));
            *///?} else if <= 26.3{
            /*helmet.set(DataComponents.EQUIPPABLE, new Equippable(EquipmentSlot.HEAD, SoundEvents.ARMOR_EQUIP_GENERIC, Optional.empty(), Optional.empty(), Optional.empty(), false, false, false, false, false, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.SHEARS_SNIP)));
            *///?} else {
            helmet.set(DataComponents.EQUIPPABLE, new Equippable(EquipmentSlot.HEAD, Optional.of(SoundEvents.ARMOR_EQUIP_GENERIC), Optional.empty(), Optional.empty(), Optional.empty(), false, false, false, false, false, Optional.of(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.SHEARS_SNIP.value()))));
            //?}

            ItemStackUtils.setCustomComponentBoolean(helmet, "IgnoreBlacklist", true);
            ItemStackUtils.setCustomComponentBoolean(helmet, "FromSuperpower", true);
            ItemStackUtils.setCustomComponentBoolean(helmet, "FlightSuperpower", true);

            ItemStackUtils.spawnItemForPlayer(((IPlayer) player).ls$getServerLevel(), player.position(), PlayerUtils.getEquipmentSlot(player, 3).copy(), player);
            player.setItemSlot(EquipmentSlot.HEAD, helmet);
        }
        //?}
    }
}
//?}
