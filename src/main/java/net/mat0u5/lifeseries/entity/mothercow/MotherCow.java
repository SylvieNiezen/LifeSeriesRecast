package net.mat0u5.lifeseries.entity.mothercow;

import net.mat0u5.lifeseries.seasons.season.wildlife.WildLifeConfig;
import net.mat0u5.lifeseries.utils.other.IdentifierHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Unit;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.warden.SonicBoom;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MotherCow extends Warden {
    public static final Identifier ID = IdentifierHelper.lifeseries("mother_cow");
    private static final String ENRAGED = "lifeseries_enraged";
    private static final float HIT_CAP = 40.0F;
    private static final double AGGRO_RANGE = 48.0;
    private static final int CALM_TICKS = 600;
    private static final double GIVE_UP_RANGE = 24.0;
    private static final int MEMORY_TICKS = 120;
    private static final int STICK_TICKS = 100;

    private final ServerBossEvent bossBar = new ServerBossEvent(UUID.randomUUID(), Component.literal("Mother Cow"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    private final MotherCowAttacks attacks = new MotherCowAttacks(this);
    private int lastAttacked;
    private final List<Hit> hits = new ArrayList<>();
    private UUID chosen;
    private int chosenAt;

    private record Hit(UUID player, float amount, int tick) {
    }

    public MotherCow(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Warden.createAttributes()
                .add(Attributes.MAX_HEALTH, 500.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.FOLLOW_RANGE, AGGRO_RANGE)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.SCALE, 1.2);
    }

    boolean isEnraged() {
        return entityTags().contains(ENRAGED);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        EntitySpawnReason reason, SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(Math.min(1024, configuredHealth()));
        setHealth(getMaxHealth());
        setPersistenceRequired();
        setCustomName(Component.literal("Mother Cow"));
        return result;
    }

    private static int configuredHealth() {
        return Math.max(20, WildLifeConfig.get().COWBOSS_MAX_HEALTH.get());
    }

    private float toughness() {
        return Math.min(1.0F, getMaxHealth() / configuredHealth());
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        SonicBoom.setCooldown(this, 100);
        super.customServerAiStep(level);
        bossBar.setProgress(Math.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F));
        if (tickCount % 20 == 0) {
            if (tickCount - lastAttacked >= CALM_TICKS) {
                heal(Math.max(0, WildLifeConfig.get().COWBOSS_IDLE_HEALING.get()) * toughness());
            }
        }
        if (tickCount % 10 == 0) retarget(level);
        updateRage();
        attacks.tick(level);
    }

    private void retarget(ServerLevel level) {
        hits.removeIf(hit -> tickCount - hit.tick() > MEMORY_TICKS);
        getBrain().setMemoryWithExpiry(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE, 1200L);
        ServerPlayer current = null;
        ServerPlayer top = null;
        ServerPlayer nearest = null;
        float best = 0.0F;
        for (ServerPlayer player : level.players()) {
            if (!canTargetEntity(player)) continue;
            double distance = distanceToSqr(player);
            float dealt = damageBy(player);
            boolean close = distance < GIVE_UP_RANGE * GIVE_UP_RANGE;
            if (!close && (dealt <= 0.0F || distance >= AGGRO_RANGE * AGGRO_RANGE)) continue;
            if (player.getUUID().equals(chosen)) current = player;
            if (dealt > best) {
                best = dealt;
                top = player;
            }
            if (close && (nearest == null || distance < distanceToSqr(nearest))) nearest = player;
        }
        ServerPlayer next;
        if (current != null && tickCount - chosenAt < STICK_TICKS) next = current;
        else if (top != null) next = top;
        else if (current != null) next = current;
        else next = nearest;
        focus(level, next);
    }

    private float damageBy(ServerPlayer player) {
        float total = 0.0F;
        for (Hit hit : hits) {
            if (hit.player().equals(player.getUUID())) total += hit.amount();
        }
        return total;
    }

    private void focus(ServerLevel level, ServerPlayer next) {
        for (ServerPlayer player : level.players()) {
            if (player != next) clearAnger(player);
        }
        if (next == null) {
            chosen = null;
            getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            return;
        }
        if (!next.getUUID().equals(chosen)) {
            chosen = next.getUUID();
            chosenAt = tickCount;
        }
        increaseAngerAt(next, 150, false);
        if (getTarget() != next) setAttackTarget(next);
    }

    private void updateRage() {
        boolean hurt = getHealth() <= getMaxHealth() / 2.0F;
        if (hurt && !isEnraged()) {
            addTag(ENRAGED);
            playSound(cowSound("hurt"), 6.0F, 0.4F);
        } else if (!hurt && isEnraged()) {
            removeTag(ENRAGED);
        }
        bossBar.setColor(isEnraged() ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED);
    }

    @Override
    public boolean canTargetEntity(Entity entity) {
        return entity instanceof Player && super.canTargetEntity(entity);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.getEntity() == this) return false;
        if (source.getEntity() != null) lastAttacked = tickCount;
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (isEnraged() && source.is(DamageTypeTags.IS_PROJECTILE)
                    && !(source.getDirectEntity() instanceof CowHeadProjectile)) {
                return false;
            }
            damage = Math.min(damage, HIT_CAP) * toughness();
        }
        float before = getHealth();
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && source.getEntity() instanceof ServerPlayer player) {
            hits.add(new Hit(player.getUUID(), Math.max(0.0F, before - getHealth()), tickCount));
        }
        return hurt;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        if (deathTime < CowFinale.FUSE_TICKS) {
            CowFinale.charge(this, level, deathTime);
            return;
        }
        CowFinale.explode(this, level);
        level.broadcastEntityEvent(this, (byte) 60);
        remove(Entity.RemovalReason.KILLED);
    }

    @Override
    protected int getBaseExperienceReward(ServerLevel level) {
        return 500;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        attacks.dismissHerd();
        bossBar.setVisible(false);
    }

    @Override
    public void onRemoval(Entity.RemovalReason reason) {
        super.onRemoval(reason);
        if (!level().isClientSide()) attacks.dismissHerd();
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    static SoundEvent cowSound(String type) {
        return SoundEvent.createVariableRangeEvent(Identifier.parse("minecraft:entity.cow." + type));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return cowSound("ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return cowSound("hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return cowSound("death");
    }

    @Override
    public float getVoicePitch() {
        return 0.45F + getRandom().nextFloat() * 0.1F;
    }
}
