package net.mat0u5.lifeseries.entity.mothercow;

import net.mat0u5.lifeseries.utils.other.IdentifierHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

public class CowHeadProjectile extends AbstractHurtingProjectile {
    public static final Identifier ID = IdentifierHelper.lifeseries("cow_head");

    public CowHeadProjectile(EntityType<? extends CowHeadProjectile> type, Level level) {
        super(type, level);
        this.accelerationPower = 0.04;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount > 120) discard();
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (getOwner() instanceof MotherCow
                && (entity instanceof MotherCow || entity.entityTags().contains(MotherCowAttacks.HERD_TAG))) {
            return false;
        }
        return super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!(level() instanceof ServerLevel level)) return;
        Entity target = result.getEntity();
        LivingEntity owner = getOwner() instanceof LivingEntity living ? living : null;
        DamageSource source = level.damageSources().mobProjectile(this, owner);
        if (target instanceof MotherCow boss) {
            if (owner instanceof Player) boss.hurtServer(level, source, 30.0F);
        } else if (target instanceof LivingEntity living && living.hurtServer(level, source, 4.0F)) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
            List<Holder<MobEffect>> extras = List.of(MobEffects.SLOWNESS, MobEffects.WEAKNESS, MobEffects.NAUSEA,
                    MobEffects.HUNGER);
            living.addEffect(new MobEffectInstance(extras.get(random.nextInt(extras.size())), 120, 0));
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ITEM_SLIME, getX(), getY(), getZ(), 20, 0.3, 0.3, 0.3, 0.1);
            playSound(MotherCow.cowSound("hurt"), 1.0F, 1.5F);
            discard();
        }
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!(source.getDirectEntity() instanceof Player player)) return false;
        deflect(ProjectileDeflection.AIM_DEFLECT, player, EntityReference.of(player), true, 1.0);
        return true;
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.SNEEZE;
    }
}
