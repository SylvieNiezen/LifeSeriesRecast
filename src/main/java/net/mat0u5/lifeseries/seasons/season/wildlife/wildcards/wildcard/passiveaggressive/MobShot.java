package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class MobShot extends Snowball {
    private final BiConsumer<MobShot, ServerPlayer> onPlayer;
    private final Consumer<MobShot> onImpact;

    public MobShot(ServerLevel level, Mob owner, ItemStack item, BiConsumer<MobShot, ServerPlayer> onPlayer,
                   Consumer<MobShot> onImpact) {
        super(level, owner, item);
        this.onPlayer = onPlayer;
        this.onImpact = onImpact;
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        if (hitResult.getEntity() instanceof ServerPlayer player) onPlayer.accept(this, player);
    }

    @Override
    protected void onHit(HitResult hitResult) {
        if (!level().isClientSide() && onImpact != null) onImpact.accept(this);
        super.onHit(hitResult);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount > 100) discard();
    }
}
