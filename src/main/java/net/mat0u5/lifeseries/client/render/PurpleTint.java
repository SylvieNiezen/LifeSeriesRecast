package net.mat0u5.lifeseries.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class PurpleTint {
    private static final int COLOR = 0x8A2BE2;
    private static final float MAX_ALPHA = 0.25F;
    private static final float FADE_IN_MILLIS = 2000.0F;
    private static final float FADE_OUT_MILLIS = 1000.0F;

    private static long lastPacket = 0;
    private static long lastFrame = 0;
    private static float strength = 0.0F;

    // The server sends a packet every tick while the player should be tinted
    public static void keepAlive() {
        lastPacket = System.currentTimeMillis();
    }

    public static void render(GuiGraphicsExtractor context) {
        long now = System.currentTimeMillis();
        float elapsed = Math.min(now - lastFrame, 100L);
        lastFrame = now;

        boolean tinted = now - lastPacket < 250;
        strength += tinted ? elapsed / FADE_IN_MILLIS : -elapsed / FADE_OUT_MILLIS;
        strength = Math.max(0.0F, Math.min(1.0F, strength));
        if (strength <= 0.0F) return;

        Minecraft client = Minecraft.getInstance();
        int alpha = (int) (strength * MAX_ALPHA * 255.0F);
        context.fill(0, 0, client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight(), (alpha << 24) | COLOR);
    }
}