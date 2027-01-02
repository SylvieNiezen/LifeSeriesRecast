package net.mat0u5.lifeseries.client.entity.mothercow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mat0u5.lifeseries.entity.mothercow.CowHeadProjectile;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class CowHeadRenderer extends EntityRenderer<CowHeadProjectile, CowHeadRenderState> {
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/cow/cow_temperate.png");
    private final ModelPart head;

    public CowHeadRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.head = context.bakeLayer(ModelLayers.COW).getChild("head");
    }

    @Override
    public void submit(CowHeadRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                       CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.3F, 0.0F);
        poseStack.scale(-1.25F, -1.25F, 1.25F);
        poseStack.rotateDegrees(Axis.YP, state.yRot);
        poseStack.rotateDegrees(Axis.XP, state.xRot);
        poseStack.translate(0.0F, -4.0F / 16.0F, 11.0F / 16.0F);
        collector.submitModelPart(head, poseStack, RenderTypes.entityCutout(TEXTURE), state.lightCoords,
                OverlayTexture.NO_OVERLAY, null);
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    @Override
    public CowHeadRenderState createRenderState() {
        return new CowHeadRenderState();
    }

    @Override
    public void extractRenderState(CowHeadProjectile entity, CowHeadRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yRot = entity.getYRot(partialTicks);
        state.xRot = entity.getXRot(partialTicks);
    }
}
