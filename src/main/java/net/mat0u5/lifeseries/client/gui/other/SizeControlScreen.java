package net.mat0u5.lifeseries.client.gui.other;

//? if >= 26.1 {
import net.mat0u5.lifeseries.network.packets.simple.SimplePackets;
import net.mat0u5.matlib.client.gui.DefaultScreen;
import net.mat0u5.matlib.client.render.RenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
//? if <= 26.3 {
/*import net.minecraft.client.gui.screens.inventory.InventoryScreen;
*///?} else {
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
//?}

public class SizeControlScreen extends DefaultScreen {
    private static final String[] IDS = {"SMALL", "NORMAL", "LARGE"};
    private static final String[] LABELS = {"Small", "Normal", "Large"};
    private static final int[] PREVIEW_SIZES = {14, 25, 38};
    // Each preview gets its own box height, with all three standing on the same line
    private static final int[] PREVIEW_HEIGHTS = {32, 58, 90};

    public SizeControlScreen() {
        super(Component.literal("Choose Size"), 240, 160);
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < 3; i++) {
            String id = IDS[i];
            this.addRenderableWidget(
                    Button.builder(Component.literal(LABELS[i]), btn -> {
                                this.onClose();
                                SimplePackets.SIZE_CONTROL_SIZE.sendToServer(id);
                            })
                            .pos(startX + 10 + i * 75, startY + 130)
                            .size(70, 20)
                            .build()
            );
        }
    }

    @Override
    public void render(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        RenderUtils.text("Choose your size", centerX, startY + 10).anchorCenter().render(context, this.font);
        if (minecraft == null || minecraft.player == null) return;
        for (int i = 0; i < 3; i++) {
            int x = startX + 10 + i * 75;
            int top = startY + 122 - PREVIEW_HEIGHTS[i];
            //? if <= 26.3 {
            /*InventoryScreen.extractEntityInInventoryFollowsMouse(context, x, top, x + 70, startY + 122,
                    PREVIEW_SIZES[i], 0.0625F, mouseX, mouseY, minecraft.player);
            *///?} else {
            EntityPortraitWidget.extractEntityInInventoryFollowsMouse(
                    new GuiGraphicsExtractor(Minecraft.getInstance(), context.guiRenderState, mouseX, mouseY),
                    x, top, x + 70, startY + 122, PREVIEW_SIZES[i], 0.0625F, minecraft.player);
            //?}
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
//?}