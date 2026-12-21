
package net.mat0u5.lifeseries.client.mixin;

import dev.kikugie.fletching_table.annotation.MixinEnvironment;
import net.mat0u5.lifeseries.LifeSeries;
import net.mat0u5.lifeseries.client.GravityView;
import net.mat0u5.lifeseries.seasons.season.wildlife.morph.MorphComponent;
import net.mat0u5.lifeseries.seasons.season.wildlife.morph.MorphManager;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

//? if >= 1.21.6
import net.minecraft.world.entity.ai.attributes.Attributes;

//? if >= 26.1 {
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

@Mixin(Camera.class)
@MixinEnvironment(value = "client", type = MixinEnvironment.Env.CLIENT)
public class CameraMixin {
    @Shadow
    private Entity entity;

    //? if >= 26.1 {
    @Shadow
    @Final
    private Quaternionf rotation;

    @Unique
    private boolean gravitySwap$initialised = false;

    @Unique
    private boolean gravitySwap$wasFlipped = false;

    @Unique
    private long gravitySwap$animationStart = 0L;

    @Unique
    private float gravitySwap$startAngle = 0.0F;

    @Unique
    private float gravitySwap$targetAngle = 0.0F;

    @Unique
    private static final long gravitySwap$ANIMATION_DURATION = 1_000_000_000L;
    //?}

    //? if <= 1.20.5 {
    /*@ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(D)D"), index = 0)
    private double modifyEntityScale(double originalDistance) {
    *///?} else if <= 1.21.11 {
    /*@ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"), index = 0)
    private float modifyEntityScale(float originalDistance) {
    *///?} else {
    @ModifyArg(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"), index = 0)
    private float modifyEntityScale(float originalDistance) {
    //?}
        if (!(entity instanceof Player player) || LifeSeries.modFullyDisabled()) return originalDistance;

        MorphComponent morphComponent = MorphManager.getOrCreateComponent(player);
        if (morphComponent.isMorphed()) {
            LivingEntity dummy = morphComponent.getDummy();
            if (dummy != null) {
                //~ if > 1.20.3 '.height' -> '.height()' {
                float playerHeight = player.getDimensions(Pose.STANDING).height();
                float morphedHeight = dummy.getDimensions(Pose.STANDING).height();
                //~}
                float heightScale = morphedHeight / playerHeight;
                float cameraDistance = 4.0F;
                //? if >= 1.21.6 {
                cameraDistance = (float) player.getAttributeValue(Attributes.CAMERA_DISTANCE);
                //?}
                return heightScale * cameraDistance;
            }
        }
        return originalDistance;
    }

    //? if >= 26.1 {
    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void flipCamera(CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();

        // Only animate the local player's first-person camera.
        if (entity != minecraft.player ||
                !minecraft.options.getCameraType().isFirstPerson()) {
            return;
        }

        boolean flipped = GravityView.isViewFlipped(entity);

        // Initialise without animating when the camera is first created.
        if (!gravitySwap$initialised) {
            gravitySwap$initialised = true;
            gravitySwap$wasFlipped = flipped;
            gravitySwap$startAngle = flipped ? (float) Math.PI : 0.0F;
            gravitySwap$targetAngle = gravitySwap$startAngle;
        }

        // Detect a change in gravity direction.
        if (flipped != gravitySwap$wasFlipped) {
            gravitySwap$wasFlipped = flipped;

            gravitySwap$startAngle = gravitySwap$currentAngle();
            gravitySwap$targetAngle = flipped ? (float) Math.PI : 0.0F;
            gravitySwap$animationStart = System.nanoTime();
        }

        long elapsed = System.nanoTime() - gravitySwap$animationStart;

        float progress = Math.min(1.0F,
                elapsed / (float) gravitySwap$ANIMATION_DURATION);

        // Smoothstep easing.
        float eased = progress * progress * (3.0F - 2.0F * progress);

        float angle = gravitySwap$startAngle
                + (gravitySwap$targetAngle - gravitySwap$startAngle) * eased;

        // Small screen shake which fades throughout the animation.
        float shakeStrength = (1.0F - progress) * 0.035F;
        float shakeX = (float) Math.sin(progress * Math.PI * 18.0) * shakeStrength;
        float shakeY = (float) Math.cos(progress * Math.PI * 14.0) * shakeStrength;

        rotation.rotateZ(angle);
        rotation.rotateX(shakeX);
        rotation.rotateY(shakeY);
    }

    @Unique
    private float gravitySwap$currentAngle() {
        long elapsed = System.nanoTime() - gravitySwap$animationStart;

        float progress = Math.min(1.0F,
                elapsed / (float) gravitySwap$ANIMATION_DURATION);

        float eased = progress * progress * (3.0F - 2.0F * progress);

        return gravitySwap$startAngle
                + (gravitySwap$targetAngle - gravitySwap$startAngle) * eased;
    }
    //?}
}
