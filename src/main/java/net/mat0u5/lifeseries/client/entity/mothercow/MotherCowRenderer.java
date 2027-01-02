package net.mat0u5.lifeseries.client.entity.mothercow;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.warden.WardenModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.WardenRenderer;
import net.minecraft.client.renderer.entity.layers.EnergySwirlLayer;
import net.minecraft.client.renderer.entity.state.WardenRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.monster.warden.Warden;

public class MotherCowRenderer extends WardenRenderer {
    private static final Identifier SHOCK = Identifier.withDefaultNamespace("textures/entity/creeper/creeper_armor.png");

    private static final class Shock extends EnergySwirlLayer<WardenRenderState, WardenModel> {
        private final WardenModel model;

        private Shock(RenderLayerParent<WardenRenderState, WardenModel> renderer, WardenModel model) {
            super(renderer);
            this.model = model;
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, WardenRenderState state,
                           float yRot, float xRot) {
            poseStack.pushPose();
            poseStack.scale(1.06F, 1.04F, 1.06F);
            super.submit(poseStack, collector, light, state, yRot, xRot);
            poseStack.popPose();
        }

        @Override
        protected boolean isPowered(WardenRenderState state) {
            return state instanceof MotherCowRenderState cow && cow.dying;
        }

        @Override
        protected float xOffset(float time) {
            return time * 0.01F;
        }

        @Override
        protected Identifier getTextureLocation() {
            return SHOCK;
        }

        @Override
        protected WardenModel model() {
            return model;
        }
    }

    public MotherCowRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new Shock(this, new WardenModel(context.bakeLayer(ModelLayers.WARDEN))));
    }

    @Override
    public WardenRenderState createRenderState() {
        return new MotherCowRenderState();
    }

    @Override
    public void extractRenderState(Warden entity, WardenRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        if (!(state instanceof MotherCowRenderState cow)) return;
        cow.dying = entity.deathTime > 0;
        if (!cow.dying) return;
        state.deathTime = 0.0F;
        state.hasRedOverlay = false;
        state.isFullyFrozen = true;
    }
}
