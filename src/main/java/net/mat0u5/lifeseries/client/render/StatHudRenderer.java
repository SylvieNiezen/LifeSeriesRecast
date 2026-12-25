package net.mat0u5.lifeseries.client.render;

//? if >= 26.1 {
import com.mojang.blaze3d.vertex.PoseStack;
import net.mat0u5.lifeseries.client.StatHudClientData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class StatHudRenderer {
    private static final int LIGHT = 0xF000F0;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GOLD = 0xFFFFD83D;
    private static final Identifier HOTBAR = sprite("hotbar");
    private static final Identifier SELECTION = sprite("hotbar_selection");
    private static final Identifier HEART_EMPTY = sprite("heart/container");
    private static final Identifier HEART_FULL = sprite("heart/full");
    private static final Identifier HEART_HALF = sprite("heart/half");
    private static final Identifier FOOD_EMPTY = sprite("food_empty");
    private static final Identifier FOOD_FULL = sprite("food_full");
    private static final Identifier FOOD_HALF = sprite("food_half");

    private StatHudRenderer() {}

    private static Identifier sprite(String name) {
        return Identifier.withDefaultNamespace("textures/gui/sprites/hud/" + name + ".png");
    }

    public static void render(Player target, EntityRenderState state, PoseStack poseStack,
                              SubmitNodeCollector collector, CameraRenderState camera) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || target == minecraft.player || state.isInvisible) return;
        StatHudClientData.Snapshot snapshot = StatHudClientData.get(target.getUUID());
        if (snapshot == null) return;

        poseStack.pushPose();
        poseStack.translate(0.0D, state.boundingBoxHeight + 0.9D, 0.0D);
        poseStack.rotate(camera.orientation);
        poseStack.scale(0.01F, -0.01F, 0.01F);

        // Units are GUI pixels, laid out like the vanilla HUD
        float top = -12.0F;
        quad(collector, poseStack, HOTBAR, -91.0F, top, 182, 22, 0.0F, WHITE);
        quad(collector, poseStack, SELECTION, -92.0F + snapshot.selectedSlot() * 20.0F, top - 1.0F, 24, 23, 0.1F, WHITE);

        for (int slot = 0; slot < 9 && slot < snapshot.hotbar().size(); slot++) {
            ItemStack stack = snapshot.hotbar().get(slot);
            if (stack.isEmpty()) continue;
            float x = -80.0F + slot * 20.0F;

            ItemStackRenderState itemState = new ItemStackRenderState();
            minecraft.getItemModelResolver().updateForTopItem(
                    itemState, stack, ItemDisplayContext.GUI, minecraft.level, null, target.getId() * 31 + slot);
            poseStack.pushPose();
            poseStack.translate(x, top + 11.0F, 0.6F);
            poseStack.scale(16.0F, -16.0F, 0.5F);
            itemState.submit(poseStack, collector, LIGHT, OverlayTexture.NO_OVERLAY, EntityRenderState.NO_OUTLINE);
            poseStack.popPose();

            if (stack.isBarVisible()) {
                rect(collector, poseStack, x - 6.0F, top + 16.0F, 13, 2, 1.1F, 0xFF000000);
                rect(collector, poseStack, x - 6.0F, top + 16.0F, stack.getBarWidth(), 1, 1.2F, 0xFF000000 | stack.getBarColor());
            }
            if (stack.getCount() > 1) {
                String count = String.valueOf(stack.getCount());
                text(collector, poseStack, x + 9.0F - minecraft.font.width(count), top + 12.0F, 1.3F, count);
            }
        }

        // Hearts on the left, extra rows stack upwards
        int hearts = (int) Math.ceil(snapshot.maxHealth() / 2.0F);
        int health = (int) Math.ceil(snapshot.health());
        for (int i = 0; i < hearts; i++) {
            float x = -91.0F + (i % 10) * 8.0F;
            float y = top - 11.0F - (i / 10) * 10.0F;
            quad(collector, poseStack, HEART_EMPTY, x, y, 9, 9, 0.0F, WHITE);
            if (health > i * 2) {
                quad(collector, poseStack, health == i * 2 + 1 ? HEART_HALF : HEART_FULL, x, y, 9, 9, 0.1F, WHITE);
            }
        }

        // Hunger on the right, filled from the right, saturation in gold
        int food = snapshot.foodLevel();
        int saturation = (int) Math.ceil(snapshot.saturation());
        for (int i = 0; i < 10; i++) {
            float x = 82.0F - i * 8.0F;
            float y = top - 11.0F;
            quad(collector, poseStack, FOOD_EMPTY, x, y, 9, 9, 0.0F, WHITE);
            if (food > i * 2) {
                quad(collector, poseStack, food == i * 2 + 1 ? FOOD_HALF : FOOD_FULL, x, y, 9, 9, 0.1F, WHITE);
            }
            if (saturation > i * 2) {
                quad(collector, poseStack, saturation == i * 2 + 1 ? FOOD_HALF : FOOD_FULL, x, y, 9, 9, 0.2F, GOLD);
            }
        }

        long cooldown = snapshot.getRemainingCooldown();
        String label = cooldown > 0L
                ? String.format(java.util.Locale.ROOT, "Power: %.1fs", cooldown / 1000.0F)
                : "Power: Ready";
        text(collector, poseStack, -minecraft.font.width(label) / 2.0F, top + 24.0F, 0.0F, label);
        poseStack.popPose();
    }

    private static void quad(SubmitNodeCollector collector, PoseStack poseStack, Identifier texture,
                             float x, float y, int width, int height, float z, int color) {
        collector.submitCustomGeometry(poseStack, RenderTypes.text(texture), (pose, buffer) -> {
            buffer.addVertex(pose, x, y + height, z).setColor(color).setUv(0.0F, 1.0F).setLight(LIGHT);
            buffer.addVertex(pose, x + width, y + height, z).setColor(color).setUv(1.0F, 1.0F).setLight(LIGHT);
            buffer.addVertex(pose, x + width, y, z).setColor(color).setUv(1.0F, 0.0F).setLight(LIGHT);
            buffer.addVertex(pose, x, y, z).setColor(color).setUv(0.0F, 0.0F).setLight(LIGHT);
        });
    }

    private static void rect(SubmitNodeCollector collector, PoseStack poseStack,
                             float x, float y, int width, int height, float z, int color) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, z);
        collector.submitTextBackground(poseStack, x, y, x + width, y + height, color, Font.DisplayMode.NORMAL, LIGHT);
        poseStack.popPose();
    }

    private static void text(SubmitNodeCollector collector, PoseStack poseStack, float x, float y, float z, String text) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, z);
        collector.submitText(poseStack, x, y, Component.literal(text).getVisualOrderText(), true,
                Font.DisplayMode.NORMAL, LIGHT, WHITE, 0, EntityRenderState.NO_OUTLINE);
        poseStack.popPose();
    }
}
//?}