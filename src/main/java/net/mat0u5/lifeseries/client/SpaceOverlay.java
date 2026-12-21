package net.mat0u5.lifeseries.client;

//? if >= 26.1 {
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class SpaceOverlay {

    // Heights where the effect starts and where it is at full strength.
    private static final double START_Y = 310.0;
    private static final double END_Y = 5000.0;

    // How dark the whole screen gets at END_Y, from 0 to 1.
    private static final double MAX_DARKNESS = 0.75;

    // Size of the clear area in the middle, as a fraction of the screen. 1.3 is off screen.
    private static final double START_CLEAR = 1.3;
    private static final double END_CLEAR = 0.2;

    // How soft the edge of the vignette is, as a fraction of the screen.
    private static final double SOFT_EDGE = 0.45;

    // More layers means a smoother edge, but more drawing every frame.
    private static final int LAYERS = 8;
    private static final int ROW_HEIGHT = 3;

    // Call this once per frame, before the rest of the HUD is drawn.
    public static void render(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || player.isSpectator()) return;
        if (player.getAttributes() == null) return;

        // Only while gravity is flipped.
        if (player.getAttributeValue(Attributes.GRAVITY) >= 0) return;

        double progress = (player.getY() - START_Y) / (END_Y - START_Y);
        if (progress <= 0.0) return;
        progress = Math.min(1.0, progress);

        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();

        // Darken the whole screen.
        int darkness = (int) Math.round(progress * MAX_DARKNESS * 255.0);
        if (darkness > 0) {
            graphics.fill(0, 0, width, height, darkness << 24);
        }

        // Closing in vignette.
        double clear = START_CLEAR + (END_CLEAR - START_CLEAR) * progress;
        drawVignette(graphics, width, height, clear);
    }

    private static void drawVignette(GuiGraphicsExtractor graphics, int width, int height, double clear) {
        // Each layer covers everything outside a slightly different oval, so the edge fades in steps.
        // This opacity per layer adds up to about 97% over all of them.
        double perLayer = 1.0 - Math.pow(0.03, 1.0 / LAYERS);
        int color = ((int) Math.round(perLayer * 255.0)) << 24;

        double centerX = width / 2.0;
        double centerY = height / 2.0;

        for (int layer = 0; layer < LAYERS; layer++) {
            double scale = clear + SOFT_EDGE * (layer / (double) LAYERS);
            double scaleSquared = scale * scale;

            for (int y = 0; y < height; y += ROW_HEIGHT) {
                int rowEnd = Math.min(height, y + ROW_HEIGHT);
                double dy = (y + ROW_HEIGHT / 2.0 - centerY) / centerY;

                if (dy * dy >= scaleSquared) {
                    // This row is completely outside the oval.
                    graphics.fill(0, y, width, rowEnd, color);
                    continue;
                }

                double halfWidth = Math.sqrt(scaleSquared - dy * dy) * centerX;
                int left = (int) Math.floor(centerX - halfWidth);
                int right = (int) Math.ceil(centerX + halfWidth);

                if (left > 0) graphics.fill(0, y, left, rowEnd, color);
                if (right < width) graphics.fill(right, y, width, rowEnd, color);
            }
        }
    }
}
//?}