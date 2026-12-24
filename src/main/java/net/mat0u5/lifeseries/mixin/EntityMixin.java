package net.mat0u5.lifeseries.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.LifeSeries;
import net.mat0u5.lifeseries.entity.snail.Snail;
import net.mat0u5.lifeseries.seasons.season.wildlife.WildLife;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.snails.Snails;
import net.mat0u5.lifeseries.utils.interfaces.IEntity;
import net.mat0u5.lifeseries.utils.interfaces.IMorph;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
//? if <= 26.1 {
/*import net.minecraft.world.entity.EntityType;
*/
//?} else {
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.illager.Evoker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

import static net.mat0u5.lifeseries.LifeSeries.currentSeason;

//? if <= 1.20.5
//import org.spongepowered.asm.mixin.Shadow;
//? if >= 1.21.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;

//?}
//?}
//? if >= 26.1 {
import org.spongepowered.asm.mixin.gen.Accessor;
//?}

@Mixin(value = Entity.class, priority = 2)
@MixinEnvironment(type = MixinEnvironment.Env.MAIN)
public abstract class EntityMixin implements IMorph, IEntity {
    //? if >= 26.1 {
    @Accessor("fluidInteraction")
    abstract EntityFluidInteraction ls$entityFluidInteraction();
    @Override
    public EntityFluidInteraction ls$getEntityFluidInteraction() {
        return ls$entityFluidInteraction();
    }
    //?}
    //? if <= 1.20.5 {
    /*@Shadow
    public abstract BlockPos getBlockPosBelowThatAffectsMyMovement();
    public BlockPos ls$getBlockPosBelowThatAffectsMyMovement() {
        return getBlockPosBelowThatAffectsMyMovement();
    }
    *///?} else {
    public BlockPos ls$getBlockPosBelowThatAffectsMyMovement() {
        Entity entity = (Entity) (Object) this;
        return entity.getBlockPosBelowThatAffectsMyMovement();
    }
    //?}



    @Unique
    private boolean ls$fromMorph = false;

    @Unique
    @Override
    public void setFromMorph(boolean fromMorph) {
        this.ls$fromMorph = fromMorph;
    }

    @Unique
    @Override
    public boolean isFromMorph() {
        return ls$fromMorph;
    }

    @Inject(method = "getAirSupply", at = @At("RETURN"), cancellable = true)
    public void getAir(CallbackInfoReturnable<Integer> cir) {
        if (LifeSeries.isClientOrDisabled()) return;
        if (currentSeason instanceof WildLife) {
            if (!Snail.SHOULD_DROWN_PLAYER.get()) return;
            if (Snails.snails.isEmpty()) return;
            Entity entity = (Entity) (Object) this;
            if (entity instanceof Player player && !player.hasEffect(MobEffects.WATER_BREATHING)) {
                if (!Snails.snails.containsKey(player.getUUID())) return;
                List<Snail> snails = Snails.snails.get(player.getUUID());
                if (snails == null) return;
                int initialAir = cir.getReturnValue();
                int snailAir = initialAir;
                for (Snail snail : snails) {
                    if (snail == null) continue;
                    snailAir = Math.min(snailAir, snail.getAirSupply());
                }
                if (snailAir < initialAir) {
                    cir.setReturnValue(snailAir);
                }
            }
        }
    }

    //? if <= 1.21 {
    /*@Inject(method = "spawnAtLocation(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"), cancellable = true)
    public void dropStack(ItemStack stack, float yOffset, CallbackInfoReturnable<ItemEntity> cir) {
    *///?} else {
    @Inject(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"), cancellable = true)
    public void dropStack(ServerLevel level, ItemStack stack, float yOffset, CallbackInfoReturnable<ItemEntity> cir) {
    //?}
        if (LifeSeries.isClientOrDisabled()) return;
        if (currentSeason instanceof WildLife) {
            Entity entity = (Entity) (Object) this;
            if (entity instanceof Evoker && stack.is(Items.TOTEM_OF_UNDYING)) {
                cir.setReturnValue(null);
            }
        }
    }


    //? if >= 1.21.2 {
    //? if <= 1.21.6 {
    /*@WrapOperation(
            method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;canSerialize()Z")
    )
    *///?} else {
    @WrapOperation(
            method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;canSerialize()Z")
    )
    //?}
    private boolean allowRidingPlayers(EntityType instance, Operation<Boolean> original) {
        if(instance == EntityTypes.PLAYER) {
            return true;
        } else {
            return original.call(instance);
        }
    }
    //?}

    //? if <= 1.21 {
    /*@Inject(method = "isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    *///?} else {
    @Inject(method = "considersEntityAsAlly", at = @At("HEAD"), cancellable = true)
    //?}
    private void nonAllyPets(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof TamableAnimal animal) {
            //~ if > 1.21.4 '.getOwner()' -> '.getRootOwner()' {
            LivingEntity owner = animal.getRootOwner();
            //~}
            Entity thisEntity = (Entity) (Object) this;
            if (owner != thisEntity) {
                cir.setReturnValue(false);
            }
        }
    }

    //? if >= 26.1 {
    @Inject(
            method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
            at = @At("TAIL")
    )
    private void standOnCeiling(MoverType type, net.minecraft.world.phys.Vec3 movement, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        Entity entity = (Entity) (Object) this;
        if (!(entity instanceof LivingEntity living)) return;
        if (living.getAttributes() == null) return;
        if (living.onGround() || !living.verticalCollision) return;
        if (living.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY) >= 0) return;

        // Pushed into ceiling, counts as standing.
        living.setOnGround(true);
    }

    @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "getEyeHeight()F", at = @At("RETURN"))
    private float flipEyeHeight(float original) {
        Entity entity = (Entity) (Object) this;
        if (!(entity instanceof LivingEntity living)) return original;
        if (living.getAttributes() == null) return original;
        if (living.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY) >= 0) return original;

        // Eyes follow the flipped head.
        return living.getBbHeight() + 0.1f - original;
    }

    // The mouse moves the view the other way round when it's upside down.
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "turn(DD)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private double flipMouseYaw(double yRot) {
        return ls$viewFlipped() ? -yRot : yRot;
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "turn(DD)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private double flipMousePitch(double xRot) {
        return ls$viewFlipped() ? -xRot : xRot;
    }

    @Unique
    private boolean ls$viewFlipped() {
        Entity entity = (Entity) (Object) this;
        return entity.level().isClientSide() && net.mat0u5.lifeseries.client.GravityView.isViewFlipped(entity);
    }
        // While gravity is flipped, water doesn't count, so it can't weaken the pull.
    @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "isInWater", at = @At("RETURN"))
    private boolean ignoreWater(boolean original) {
        if (!original) return false;
        Entity entity = (Entity) (Object) this;
        if (!(entity instanceof LivingEntity living)) return true;
        if (living.getAttributes() == null) return true;
        return living.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY) >= 0;
    }
    //?}
}