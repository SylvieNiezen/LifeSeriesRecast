package net.mat0u5.lifeseries.client;

import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive.MobAnimation;
import net.mat0u5.matlib.client.utils.interfaces.IEntityRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class MobAnimationClient {
    private record Playing(MobAnimation animation, long start, long length, double amount) {
    }

    private static final Map<Integer, Playing> PLAYING = new HashMap<>();
    private static final Map<Integer, Wound> WOUNDED = new HashMap<>();

    private record Wound(long until, boolean right) {
    }

    private MobAnimationClient() {
    }

    public static void receive(List<String> data) {
        if (data.size() < 4) {
            PLAYING.clear();
            WOUNDED.clear();
            return;
        }
        try {
            int id = Integer.parseInt(data.get(0));
            long length = Long.parseLong(data.get(2)) * 50L;
            if (data.get(1).equals(MobAnimation.WOUND.name())) {
                boolean right = data.size() > 3 && Double.parseDouble(data.get(3)) > 0.5;
                WOUNDED.put(id, new Wound(System.currentTimeMillis() + length, right));
                return;
            }
            if (length <= 0) {
                PLAYING.remove(id);
                return;
            }
            MobAnimation animation = MobAnimation.valueOf(data.get(1));
            long now = System.currentTimeMillis();
            long start = now;
            Playing old = PLAYING.get(id);
            if (animation == MobAnimation.CRY && old != null && old.animation == animation
                    && now - old.start < old.length) {
                start = old.start;
                length += now - start;
            }
            PLAYING.put(id, new Playing(animation, start, length, Double.parseDouble(data.get(3))));
        } catch (IllegalArgumentException ignored) {
        }
    }

    public static boolean isHuge(int entityId) {
        Playing playing = PLAYING.get(entityId);
        return playing != null && playing.animation == MobAnimation.HUGE
                && System.currentTimeMillis() - playing.start < playing.length;
    }

    public static Boolean woundedSide(int entityId) {
        Wound wound = WOUNDED.get(entityId);
        return wound != null && System.currentTimeMillis() < wound.until ? wound.right : null;
    }

    public static void apply(Model<?> model, Object renderState) {
        if (PLAYING.isEmpty() || !(renderState instanceof IEntityRenderState state)) return;
        Entity entity = state.ml$getEntity();
        if (entity == null) return;
        Playing playing = PLAYING.get(entity.getId());
        if (playing == null) return;
        long elapsed = System.currentTimeMillis() - playing.start;
        if (elapsed >= playing.length) {
            PLAYING.remove(entity.getId());
            return;
        }

        ModelPart root = model.root();
        Function<String, ModelPart> parts = root.createPartLookup();
        float progress = (float) elapsed / playing.length;
        float ease = Math.min(1.0F, elapsed / 200.0F);
        float arc = (float) Math.sin(Math.PI * progress);

        switch (playing.animation) {
            case HEAD_DOWN -> {
                ModelPart head = parts.apply("head");
                if (head == null) return;
                head.xRot += 0.9F * ease;
                head.y += 3.0F * ease;
            }
            case TURTLE_TUCK -> {
                ModelPart head = parts.apply("head");
                if (head != null) head.z += 4.0F * ease;
            }
            case TURTLE_REACH -> {
                ModelPart head = parts.apply("head");
                if (head == null) return;
                ModelPart neck = parts.apply("egg_belly");
                if (neck == null) {
                    head.zScale = 1.0F + 2.0F * arc;
                    return;
                }
                float reach = 24.0F * arc;
                head.z -= reach;
                neck.visible = true;
                neck.xRot = 0.0F;
                neck.xScale = 4.0F / 9.0F;
                neck.yScale = 3.0F / 18.0F;
                neck.zScale = reach + 1.0F;
                neck.x = 0.0F;
                neck.y = 18.5F;
                neck.z = -7.0F - reach / 2.0F + 13.5F * neck.zScale;
            }
            case ROLL -> {
                float angle = elapsed / 50.0F * 0.7F;
                float centre = 19.0F;
                root.xRot += angle;
                root.y += centre * (1.0F - (float) Math.cos(angle));
                root.z -= centre * (float) Math.sin(angle);
            }
            case PUFF_NOSE -> {
                ModelPart nose = parts.apply("nose");
                if (nose == null) return;
                float puff = 1.0F + 0.7F * Math.min(1.0F, progress * 1.5F);
                nose.xScale = puff;
                nose.yScale = puff * 1.5F;
                nose.zScale = puff;
            }
            case ARMS_UP -> {
                for (String name : new String[]{"right_arm", "left_arm"}) {
                    ModelPart arm = parts.apply(name);
                    if (arm != null) arm.xRot = -1.7F * ease;
                }
            }
            case TONGUE -> {
                ModelPart tongue = parts.apply("tongue");
                if (tongue == null) return;
                tongue.zScale = 1.0F + Math.max(0.0F, (float) playing.amount * 16.0F / 7.0F - 1.0F) * arc;
                tongue.xScale = 1.0F;
            }
            case KICK_READY -> {
                faceAway(root, parts, entity, renderState, (int) playing.amount, Math.min(1.0F, elapsed / 300.0F));
                ModelPart head = parts.apply("head_parts");
                if (head != null) head.xRot += 0.6F * ease;
            }
            case KICK -> {
                faceAway(root, parts, entity, renderState, (int) playing.amount, 1.0F);
                for (String name : new String[]{"right_hind_leg", "left_hind_leg"}) {
                    ModelPart leg = parts.apply(name);
                    if (leg != null) leg.xRot = 1.4F * arc;
                }
            }
            case CRY -> {
                root.y += 10.0F * ease;
                for (String name : new String[]{"right_leg", "left_leg"}) {
                    ModelPart leg = parts.apply(name);
                    if (leg != null) leg.xRot = -1.5F * ease;
                }
                float sob = (float) Math.sin(elapsed / 90.0) * 0.08F;
                for (String name : new String[]{"right_arm", "left_arm"}) {
                    ModelPart arm = parts.apply(name);
                    if (arm != null) arm.xRot = -2.1F * ease + sob;
                }
                ModelPart head = parts.apply("head");
                if (head != null) head.xRot = 0.5F * ease + sob;
            }
            case FLAP -> {
                float flap = 0.8F + (float) Math.sin(elapsed / 40.0) * 0.8F;
                ModelPart right = parts.apply("right_wing");
                if (right != null) right.zRot = flap;
                ModelPart left = parts.apply("left_wing");
                if (left != null) left.zRot = -flap;
            }
            case INFLATE -> {
                float grow = 1.0F + 0.25F * progress;
                root.xScale *= grow;
                root.yScale *= grow;
                root.zScale *= grow;
            }
            case HUGE, WOUND -> {
            }
            case ON_HEAD -> perch(root, entity, renderState, (int) playing.amount);
            case SQUASH -> {
                float flat = 0.4F * ease;
                root.yScale *= 1.0F - flat;
                root.xScale *= 1.0F + flat * 0.7F;
                root.zScale *= 1.0F + flat * 0.7F;
                root.y += 24.0F * flat;
            }
        }
    }

    private static void perch(ModelPart root, Entity entity, Object renderState, int targetId) {
        Entity target = entity.level().getEntity(targetId);
        if (target == null || !(renderState instanceof LivingEntityRenderState living)) return;
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 offset = target.getPosition(partial).add(0.0, target.getBbHeight(), 0.0)
                .subtract(living.x, living.y, living.z)
                .yRot((living.bodyRot - 180.0F) * Mth.DEG_TO_RAD);
        float pixels = 16.0F / living.scale;
        root.x -= (float) offset.x * pixels;
        root.y -= (float) offset.y * pixels;
        root.z += (float) offset.z * pixels;
    }

    private static void faceAway(ModelPart root, Function<String, ModelPart> parts, Entity entity, Object renderState,
                                 int targetId, float amount) {
        Entity target = entity.level().getEntity(targetId);
        if (target == null || !(renderState instanceof LivingEntityRenderState living)) return;
        float away = (float) Math.toDegrees(Math.atan2(target.getX() - entity.getX(), entity.getZ() - target.getZ()));
        root.yRot += Mth.wrapDegrees(away - living.bodyRot) * Mth.DEG_TO_RAD * amount;
        ModelPart head = parts.apply("head_parts");
        if (head != null) head.yRot *= 1.0F - amount;
    }
}
