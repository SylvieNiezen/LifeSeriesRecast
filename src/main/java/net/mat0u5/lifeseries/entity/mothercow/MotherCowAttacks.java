package net.mat0u5.lifeseries.entity.mothercow;

import net.mat0u5.lifeseries.registries.MobRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class MotherCowAttacks {
    public static final String HERD_TAG = "lifeseries_herd";
    private static final int HERD_LIMIT = 4;
    private static final int HERD_TICKS = 600;

    private enum Move {
        NONE, CHARGE, STOMP, HERD, BOOM, RAIN
    }

    private static final class Calf {
        private final Mob cow;
        private int ticks = HERD_TICKS;
        private int cooldown;

        private Calf(Mob cow) {
            this.cow = cow;
        }
    }

    private final MotherCow boss;
    private final List<Calf> herd = new ArrayList<>();
    private final Set<UUID> struck = new HashSet<>();
    private final List<Vec3> marks = new ArrayList<>();
    private Move move = Move.NONE;
    private Move previous = Move.NONE;
    private Vec3 direction = Vec3.ZERO;
    private int ticks;
    private int nextMove = 80;
    private int nextVolley = 60;
    private int shots;

    MotherCowAttacks(MotherCow boss) {
        this.boss = boss;
    }

    void tick(ServerLevel level) {
        tickHerd(level);
        if (boss.isDeadOrDying() || boss.hasPose(net.minecraft.world.entity.Pose.EMERGING)
                || boss.hasPose(net.minecraft.world.entity.Pose.DIGGING)
                || boss.hasPose(net.minecraft.world.entity.Pose.ROARING)) {
            return;
        }
        if (move != Move.NONE) {
            run(level);
            ticks++;
            return;
        }
        LivingEntity target = boss.getTarget();
        if (target == null || !target.isAlive()) return;
        volley(level, target);
        if (--nextMove <= 0) start(target);
    }

    private void volley(ServerLevel level, LivingEntity target) {
        if (shots <= 0) {
            if (--nextVolley > 0) return;
            if (boss.distanceToSqr(target) > 40.0 * 40.0 || !boss.hasLineOfSight(target)) {
                nextVolley = 10;
                return;
            }
            shots = boss.isEnraged() ? 3 : 1;
            nextVolley = boss.isEnraged() ? 50 : 65;
        }
        if (boss.tickCount % 6 != 0) return;
        shots--;
        Vec3 from = mouth();
        Vec3 aim = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0).subtract(from).normalize();
        shoot(level, from, aim.scale(0.9));
        sound(MotherCow.cowSound("ambient"), 4.0F, 0.9F);
    }

    private void shoot(ServerLevel level, Vec3 from, Vec3 velocity) {
        CowHeadProjectile head = new CowHeadProjectile(MobRegistry.COW_HEAD, level);
        head.setOwner(boss);
        head.setPos(from.x, from.y, from.z);
        head.setDeltaMovement(velocity);
        level.addFreshEntity(head);
    }

    private Vec3 mouth() {
        Vec3 forward = Vec3.directionFromRotation(0.0F, boss.yBodyRot);
        return boss.position().add(forward.scale(1.1)).add(0.0, boss.getBbHeight() * 0.7, 0.0);
    }

    private void start(LivingEntity target) {
        List<Move> choices = new ArrayList<>(List.of(Move.CHARGE, Move.BOOM, Move.HERD));
        if (boss.distanceToSqr(target) < 10.0 * 10.0) choices.add(Move.STOMP);
        if (boss.isEnraged()) choices.add(Move.RAIN);
        choices.remove(previous);
        if (herd.size() >= HERD_LIMIT) choices.remove(Move.HERD);
        if (choices.isEmpty()) return;
        move = choices.get(boss.getRandom().nextInt(choices.size()));
        previous = move;
        ticks = 0;
        struck.clear();
        marks.clear();
        nextMove = (boss.isEnraged() ? 80 : 130) + boss.getRandom().nextInt(50);
    }

    private void run(ServerLevel level) {
        switch (move) {
            case CHARGE -> charge(level);
            case STOMP -> stomp(level);
            case HERD -> callHerd(level);
            case BOOM -> boom(level);
            case RAIN -> rain(level);
            case NONE -> {
            }
        }
    }

    private void hold() {
        boss.getNavigation().stop();
        boss.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        boss.getMoveControl().setWait();
    }

    private void look(Vec3 pos) {
        Vec3 offset = pos.subtract(boss.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-offset.x, offset.z));
        boss.setYRot(yaw);
        boss.setYBodyRot(yaw);
        boss.setYHeadRot(yaw);
    }

    private void charge(ServerLevel level) {
        hold();
        LivingEntity target = boss.getTarget();
        if (ticks == 0) sound(MotherCow.cowSound("hurt"), 5.0F, 0.6F);
        if (ticks < 25) {
            if (target != null) look(target.position());
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, boss.getX(), boss.getY() + boss.getBbHeight(),
                    boss.getZ(), 1, 0.5, 0.2, 0.5, 0.0);
            level.sendParticles(ParticleTypes.CLOUD, boss.getX(), boss.getY() + 0.1, boss.getZ(),
                    3, 0.6, 0.0, 0.6, 0.02);
            return;
        }
        if (ticks == 25) {
            direction = Vec3.directionFromRotation(0.0F, boss.yBodyRot);
            sound(SoundEvents.WARDEN_AGITATED, 4.0F, 1.0F);
        }
        boss.setDeltaMovement(direction.x * 0.8, boss.getDeltaMovement().y, direction.z * 0.8);
        boss.needsSync = true;
        for (ServerPlayer player : level.players()) {
            if (boss.canTargetEntity(player) && boss.getBoundingBox().inflate(0.6).intersects(player.getBoundingBox())
                    && struck.add(player.getUUID())) {
                player.hurtServer(level, level.damageSources().mobAttack(boss), 9.0F);
                push(player, direction.x * 1.6, 0.6, direction.z * 1.6);
            }
        }
        if (ticks >= 42 || (ticks > 27 && boss.horizontalCollision)) move = Move.NONE;
    }

    private void stomp(ServerLevel level) {
        hold();
        if (ticks == 0) {
            sound(SoundEvents.WARDEN_AGITATED, 5.0F, 0.6F);
            sound(MotherCow.cowSound("ambient"), 5.0F, 0.5F);
        }
        if (ticks == 10) {
            boss.setDeltaMovement(0.0, 0.7, 0.0);
            boss.needsSync = true;
        }
        if (ticks < 30) return;
        if (ticks == 30) sound(SoundEvents.WARDEN_ATTACK_IMPACT, 6.0F, 0.5F);
        double radius = 1.0 + (ticks - 30) * 0.65;
        BlockState floor = level.getBlockState(BlockPos.containing(boss.getX(), boss.getY() - 0.2, boss.getZ()));
        int points = (int) (radius * 7.0);
        for (int i = 0; i < points; i++) {
            double angle = i * Math.PI * 2.0 / points;
            double x = boss.getX() + Math.cos(angle) * radius;
            double z = boss.getZ() + Math.sin(angle) * radius;
            if (floor.getRenderShape() != RenderShape.INVISIBLE) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), x, boss.getY() + 0.1, z,
                        3, 0.1, 0.1, 0.1, 0.1);
            }
            if (i % 3 == 0) level.sendParticles(ParticleTypes.CLOUD, x, boss.getY() + 0.2, z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        for (ServerPlayer player : level.players()) {
            double x = player.getX() - boss.getX();
            double z = player.getZ() - boss.getZ();
            if (boss.canTargetEntity(player) && player.onGround() && Math.abs(player.getY() - boss.getY()) < 2.0
                    && Math.abs(Math.sqrt(x * x + z * z) - radius) < 0.8 && struck.add(player.getUUID())) {
                player.hurtServer(level, level.damageSources().mobAttack(boss), 8.0F);
                push(player, 0.0, 0.9, 0.0);
            }
        }
        if (radius >= 13.0) move = Move.NONE;
    }

    private void callHerd(ServerLevel level) {
        hold();
        if (ticks == 0) sound(MotherCow.cowSound("ambient"), 8.0F, 0.7F);
        if (ticks < 20) {
            level.sendParticles(ParticleTypes.NOTE, boss.getX(), boss.getY() + boss.getBbHeight() + 0.3, boss.getZ(),
                    1, 0.8, 0.3, 0.8, 1.0);
            return;
        }
        int size = 2 + boss.getRandom().nextInt(3);
        for (int i = 0; i < size && herd.size() < HERD_LIMIT; i++) {
            double angle = i * Math.PI * 2.0 / size + boss.getRandom().nextDouble();
            BlockPos pos = BlockPos.containing(boss.getX() + Math.cos(angle) * 3.0, boss.getY() + 0.5,
                    boss.getZ() + Math.sin(angle) * 3.0);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) pos = boss.blockPosition();
            Mob cow = EntityTypes.COW.spawn(level, pos, EntitySpawnReason.TRIGGERED);
            if (cow == null) continue;
            cow.addTag(HERD_TAG);
            herd.add(new Calf(cow));
            level.sendParticles(ParticleTypes.LARGE_SMOKE, cow.getX(), cow.getY() + 0.7, cow.getZ(),
                    15, 0.4, 0.4, 0.4, 0.02);
        }
        move = Move.NONE;
    }

    private void tickHerd(ServerLevel level) {
        Iterator<Calf> calves = herd.iterator();
        while (calves.hasNext()) {
            Calf calf = calves.next();
            Mob cow = calf.cow;
            if (!cow.isAlive() || cow.isRemoved()) {
                calves.remove();
                continue;
            }
            if (--calf.ticks <= 0 || cow.level() != level) {
                poof(cow);
                calves.remove();
                continue;
            }
            if (calf.cooldown > 0) calf.cooldown--;
            ServerPlayer target = null;
            for (ServerPlayer player : level.players()) {
                if (boss.canTargetEntity(player) && cow.distanceToSqr(player) < 32.0 * 32.0
                        && (target == null || cow.distanceToSqr(player) < cow.distanceToSqr(target))) {
                    target = player;
                }
            }
            if (target == null) continue;
            cow.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (cow.tickCount % 5 == 0 || cow.getNavigation().isDone()) cow.getNavigation().moveTo(target, 1.4);
            if (calf.cooldown <= 0 && cow.getBoundingBox().inflate(0.4).intersects(target.getBoundingBox())) {
                calf.cooldown = 30;
                if (target.hurtServer(level, level.damageSources().mobAttack(cow), 4.0F)) {
                    target.knockback(0.8, cow.getX() - target.getX(), cow.getZ() - target.getZ(),
                            level.damageSources().mobAttack(cow), 4.0F);
                    target.syncVelocity = true;
                }
            }
        }
    }

    void dismissHerd() {
        for (Calf calf : herd) {
            if (calf.cow.isAlive()) poof(calf.cow);
        }
        herd.clear();
    }

    private static void poof(Mob cow) {
        if (cow.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.POOF, cow.getX(), cow.getY() + 0.7, cow.getZ(), 15, 0.4, 0.4, 0.4, 0.02);
        }
        cow.discard();
    }

    private void boom(ServerLevel level) {
        hold();
        LivingEntity target = boss.getTarget();
        if (target != null) look(target.position());
        if (ticks == 0) {
            level.broadcastEntityEvent(boss, (byte) 62);
            sound(SoundEvents.WARDEN_SONIC_CHARGE, 4.0F, 1.0F);
        }
        if (ticks == 34 && target != null && boss.distanceToSqr(target) < 24.0 * 24.0) {
            Vec3 from = boss.position().add(0.0, boss.getBbHeight() * 0.55, 0.0);
            Vec3 offset = target.getEyePosition().subtract(from);
            Vec3 step = offset.normalize();
            for (int i = 1; i < (int) offset.length() + 4; i++) {
                Vec3 point = from.add(step.scale(i));
                level.sendParticles(ParticleTypes.SONIC_BOOM, point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
            sound(SoundEvents.WARDEN_SONIC_BOOM, 3.0F, 1.0F);
            if (target.hurtServer(level, level.damageSources().sonicBoom(boss), 6.0F)) {
                push(target, step.x * 1.8, 0.4, step.z * 1.8);
            }
        }
        if (ticks >= 50) move = Move.NONE;
    }

    private void rain(ServerLevel level) {
        if (ticks == 0) {
            sound(MotherCow.cowSound("death"), 8.0F, 0.6F);
            for (ServerPlayer player : level.players()) {
                if (boss.canTargetEntity(player) && boss.distanceToSqr(player) < 40.0 * 40.0) {
                    marks.add(player.position());
                }
            }
        }
        for (Vec3 mark : marks) {
            for (int i = 0; i < 6; i++) {
                double angle = (i + ticks * 0.2) * Math.PI / 3.0;
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mark.x + Math.cos(angle) * 2.0, mark.y + 0.2,
                        mark.z + Math.sin(angle) * 2.0, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
        if (ticks >= 30 && ticks % 6 == 0) {
            for (Vec3 mark : marks) {
                Vec3 from = mark.add((boss.getRandom().nextDouble() - 0.5) * 3.0, height(level, mark),
                        (boss.getRandom().nextDouble() - 0.5) * 3.0);
                shoot(level, from, new Vec3(0.0, -0.6, 0.0));
            }
        }
        if (ticks >= 48) move = Move.NONE;
    }

    private static double height(ServerLevel level, Vec3 mark) {
        int height = 2;
        while (height < 14) {
            BlockPos pos = BlockPos.containing(mark.x, mark.y + height + 1, mark.z);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) break;
            height++;
        }
        return height;
    }

    private static void push(LivingEntity target, double x, double y, double z) {
        target.push(x, y, z);
        target.syncVelocity = true;
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        boss.playSound(sound, volume, pitch);
    }
}
