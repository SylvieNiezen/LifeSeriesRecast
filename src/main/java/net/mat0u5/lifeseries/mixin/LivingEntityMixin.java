
package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.LifeSeries;
import net.mat0u5.lifeseries.entity.angrysnowman.AngrySnowman;
import net.mat0u5.lifeseries.entity.snail.Snail;
import net.mat0u5.lifeseries.entity.triviabot.TriviaBot;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.SuperpowersWildcard;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower.ChickenArmy;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower.SuperPunch;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower.WindCharge;
import net.mat0u5.matlib.utils.world.ItemStackUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static net.mat0u5.lifeseries.LifeSeries.blacklist;

//? if >= 1.21.2 {
import net.minecraft.world.entity.monster.creaking.Creaking;
import java.util.List;
//?}
//? if = 1.21.2 {
/*import java.util.function.DoubleSupplier;
import java.util.function.Predicate;
*///?}
//? if >= 1.21.9 {
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower.AstralProjection;
import net.mat0u5.lifeseries.utils.player.PlayerUtils;
import net.minecraft.world.entity.decoration.Mannequin;
//?}
//? if forge || neoforge {
/*import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
*///?}

//? if >= 26.4 {
import net.mat0u5.lifeseries.seasons.season.doublelife.DoubleLife;
import net.mat0u5.lifeseries.seasons.util.WatcherManager;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwap;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwapProfileRegistry;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwapShuffleManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.effect.MobEffects;
import static net.mat0u5.lifeseries.LifeSeries.currentSeason;
//?}

@Mixin(value = LivingEntity.class, priority = 1)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class LivingEntityMixin {

    /**
     * In {@link PlayerMixin} for <= 26.3
     */
    //? if >= 26.4 {
    @Inject(method = "canHealNaturally", at = @At("HEAD"), cancellable = true)
    private void canFoodHeal(CallbackInfoReturnable<Boolean> cir) {
        if (LifeSeries.isClientOrDisabled()) return;
        if (currentSeason instanceof DoubleLife doubleLife && (Object) this instanceof ServerPlayer serverPlayer) {
            if (WatcherManager.isWatcher(serverPlayer)) return;
            doubleLife.canFoodHeal(serverPlayer, cir);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void attributeSwapWaterBreathing(CallbackInfo ci) {
        if (LifeSeries.isClientOrDisabled() || !AttributeSwap.isEnabled()) return;
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!(entity instanceof ServerPlayer player)) return;

        ItemStack headItem = player.getItemBySlot(EquipmentSlot.HEAD);
        if (headItem.isEmpty()) return;

        Identifier itemId = BuiltInRegistries.ITEM.getKey(headItem.getItem());
        AttributeSwapProfileRegistry.ItemProfile assignedProfile =
                AttributeSwapShuffleManager.getAssignedProfile(itemId);
        if (assignedProfile == null || !assignedProfile.turtleHelmetWaterBreathing()) return;

        boolean inBubbleColumn = player.level().getBlockState(player.blockPosition()).is(Blocks.BUBBLE_COLUMN);
        if (!player.isUnderWater() || inBubbleColumn) {
            MobEffectInstance currentWaterBreathing = player.getEffect(MobEffects.WATER_BREATHING);
            if (currentWaterBreathing == null || currentWaterBreathing.getDuration() < 200) {
                player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 200, 0, true, false, false));
            }
        }
    }
    //?}

    //? if <= 1.21 {
    /*@Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    public void hurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
     *///?} else {
    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    public void hurtServer(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    //?}
        if (LifeSeries.isClientOrDisabled()) return;

        LivingEntity entity = (LivingEntity) (Object) this;
        //? if >= 1.21.2 {
        if (entity instanceof Creaking creaking) {
            creaking.hurtTime = 20;
        }
        //?}

        //? if >= 1.21 {
        ItemStack weapon = source.getWeaponItem();
        if (amount <= WindCharge.MAX_MACE_DAMAGE.get()) return;
        if (weapon == null) return;
        if (weapon.isEmpty()) return;
        if (!weapon.is(Items.MACE)) return;
        if (!ItemStackUtils.hasCustomComponentEntry(weapon, "WindChargeSuperpower")) return;
        //? if <= 1.21 {
        /*cir.setReturnValue(entity.hurt(source, WindCharge.MAX_MACE_DAMAGE.get()));
        *///?} else
        cir.setReturnValue(entity.hurtServer(level, source, WindCharge.MAX_MACE_DAMAGE.get()));
        //?}
    }

    //? if = 1.21.2 {
    /*@Inject(method = "isLookingAtMe", at = @At("HEAD"), cancellable = true)
    public void isEntityLookingAtMe(LivingEntity entity, double d, boolean bl, boolean visualShape
            , Predicate<LivingEntity> predicate, DoubleSupplier[] entityYChecks, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity me = (LivingEntity) (Object) this;
        if (me instanceof Creaking creaking) {
            if (creaking.isAlliedTo(entity)) cir.setReturnValue(false);
        }
    }
    *///?}

    @ModifyVariable(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    public MobEffectInstance clampStatusEffect(MobEffectInstance value) {
        if (LifeSeries.isClientOrDisabled()) return value;

        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof ServerPlayer) {
            if (blacklist.getClampedEffects().contains(value.getEffect()) && value instanceof MobEffectInstanceAccessor accessor) {
                accessor.ls$setAmplifier(0);
            }
        }

        return value;
    }

    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    public void addStatusEffect(MobEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
        if (LifeSeries.isClientOrDisabled()) return;
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof ServerPlayer) {
            if (!effect.isAmbient() && !effect.showIcon() && !effect.isVisible()) return;
            if (blacklist.getBannedEffects().contains(effect.getEffect())) {
                cir.setReturnValue(false);
                //? if <= 1.21 {
                /*entity.onEffectRemoved(effect);
                *///?} else {
                entity.onEffectsRemoved(List.of(effect));
                //?}
            }
        }
    }

    /*
        Superpowers
     */

    @Unique
    private DamageSource ls$lastDamageSource;

    //? if <= 1.21 {
    /*@Inject(method = "hurt", at = @At("HEAD"))
    private void captureDamageSource(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        this.ls$lastDamageSource = source;
    }
    *///?} else {
    @Inject(method = "hurtServer", at = @At("HEAD"))
    private void captureDamageSource(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        this.ls$lastDamageSource = source;
    }
    //?}

    //? if <= 1.21 {
    /*@ModifyArg(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"), index = 0)
    *///?} else if <= 26.1 {
    /*@ModifyArg(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"), index = 0)
    *///?} else {
    @ModifyArg(method = "dealDefaultKnockback", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDDLnet/minecraft/world/damagesource/DamageSource;F)V"), index = 0)
    //?}
    private double modifyKnockback(double strength) {
        if (LifeSeries.isClientOrDisabled()) return strength;
        if (ls$lastDamageSource == null) return strength;

        DamageSource source = ls$lastDamageSource;

        if (source.getEntity() instanceof AngrySnowman) {
            return 3;
        }

        if (source.getEntity() instanceof ServerPlayer attacker &&
                source.type() == attacker.damageSources().playerAttack(attacker).type() &&
                SuperpowersWildcard.hasActivatedPower(attacker, Superpowers.SUPER_PUNCH)) {
            return SuperPunch.KNOCKBACK_STRENGTH.get();
        }
        return strength;
    }

    //? if >= 26.1 {
    // Arsonist: melee hits with any held item act like Fire Aspect I
    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void arsonistFireAspect(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (LifeSeries.isClientOrDisabled() || !cir.getReturnValueZ()) return;
        if (source.getEntity() instanceof ServerPlayer attacker && source.getDirectEntity() == attacker &&
                !attacker.getMainHandItem().isEmpty() &&
                SuperpowersWildcard.hasActivePower(attacker, Superpowers.ARSONIST)) {
            ((LivingEntity) (Object) this).igniteForSeconds(4);
        }
    }

    // Chicken Army: retaliate against entities attacked by the owner,
    // and against entities that successfully damage the owner.
    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void chickenArmyCombat(ServerLevel level, DamageSource source, float amount,
                                   CallbackInfoReturnable<Boolean> cir) {
        if (LifeSeries.isClientOrDisabled() || !cir.getReturnValueZ()) {
            return;
        }

        LivingEntity victim = (LivingEntity) (Object) this;
        Entity attacker = source.getEntity();

        if (attacker == null || attacker == victim) {
            return;
        }

        // The owner successfully damaged a living entity.
        if (attacker instanceof ServerPlayer attackingPlayer) {
            ChickenArmy.onEntityAttacked(attackingPlayer, victim);
        }

        // A living entity successfully damaged the owner.
          if (victim instanceof ServerPlayer victimPlayer) {
            ChickenArmy.onPlayerAttackedByEntity(victimPlayer, attacker);
        }
    }
    //?}

    @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"))
    private void stopFakeTotem(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (LifeSeries.modDisabled()) return;
        LivingEntity entity = (LivingEntity) (Object) this;
        if (ItemStackUtils.hasCustomComponentEntry(entity.getMainHandItem(), "FakeTotem")) {
            entity.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        if (ItemStackUtils.hasCustomComponentEntry(entity.getOffhandItem(), "FakeTotem")) {
            entity.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        }
    }

    //? if >= 1.21.9 {
    @Inject(method = "tick", at = @At("HEAD"))
    public void tickMannequin(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof Mannequin mannequin && mannequin instanceof MannequinAccessor mannequinAccessor && mannequin.tickCount < 0) {
            if (entity.tickCount % 20 == 0) {
                boolean triggered = false;
                ServerPlayer player = PlayerUtils.getPlayer(mannequinAccessor.ls$getMannequinProfile().partialProfile().id());
                if (player != null) {
                    if (SuperpowersWildcard.hasActivatedPower(player, Superpowers.ASTRAL_PROJECTION)) {
                        if (SuperpowersWildcard.getSuperpowerInstance(player) instanceof AstralProjection projection) {
                            projection.clone = mannequin;
                            triggered = true;
                        }
                    }
                }
                if (!triggered) {
                    entity.discard();
                }
            }
        }
    }

    @Inject(method = "hurtServer", at = @At("HEAD"))
    public void damageMannequin(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof Mannequin mannequin && mannequin instanceof MannequinAccessor mannequinAccessor && mannequin.tickCount < 0) {
            ServerPlayer player = PlayerUtils.getPlayer(mannequinAccessor.ls$getMannequinProfile().partialProfile().id());
            if (player != null) {
                if (SuperpowersWildcard.hasActivatedPower(player, Superpowers.ASTRAL_PROJECTION)) {
                    if (SuperpowersWildcard.getSuperpowerInstance(player) instanceof AstralProjection projection) {
                        projection.onDamageClone(level, source, amount);
                    }
                }
            }
        }
    }
    //?}

    //? if forge || neoforge {
    /*//? if <= 1.21 {
    /^@Redirect(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getFriction(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)F"))
    ^///?} else {
    @Redirect(method = "travelInAir", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getFriction(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)F"))
    //?}
    private float noSpecialFriction(BlockState instance, LevelReader levelReader, BlockPos blockPos, Entity thisEntity) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof Snail || entity instanceof TriviaBot) {
            return 0.6F;
        }
        return instance.getFriction(levelReader, blockPos, thisEntity);
    }
    *///?} else {
    //? if <= 1.21 {
    /*@Redirect(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getFriction()F"))
    *///?} else {
    @Redirect(method = "travelInAir", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getFriction()F"))
    //?}
    private float noSpecialFriction(Block instance) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity instanceof Snail || entity instanceof TriviaBot) {
            return 0.6F;
        }
        return instance.getFriction();
    }
    //?}

    //? if >= 26.1 {
    @Inject(method = "jumpFromGround", at = @At("TAIL"))
    private void jumpAwayFromCeiling(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.getAttributes() == null) return;
        if (entity.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY) >= 0) return;

        // Upside down, a jump goes down.
        net.minecraft.world.phys.Vec3 velocity = entity.getDeltaMovement();
        entity.setDeltaMovement(velocity.x, -Math.abs(velocity.y), velocity.z);
    }
    //?}
}
