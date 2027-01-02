package net.mat0u5.lifeseries.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mat0u5.lifeseries.client.MobAnimationClient;
import net.mat0u5.lifeseries.utils.other.IdentifierHelper;
import net.mat0u5.matlib.client.utils.interfaces.IEntityRenderState;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

public class WoundLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final PlayerModel armoredRight;
    private final PlayerModel armoredLeft;

    private static final class OneLeg extends PlayerModel {
        private final boolean right;

        private OneLeg(ModelPart root, boolean slim, boolean right) {
            super(root, slim);
            this.right = right;
        }

        @Override
        public void setupAnim(AvatarRenderState state) {
            super.setupAnim(state);
            (right ? leftLeg : rightLeg).visible = false;
        }
    }

    public WoundLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer, EntityModelSet models, boolean slim) {
        super(renderer);
        this.armoredRight = oneLeg(models, slim, true);
        this.armoredLeft = oneLeg(models, slim, false);
    }

    private static PlayerModel oneLeg(EntityModelSet models, boolean slim, boolean right) {
        return new OneLeg(models.bakeLayer(
                (slim ? ModelLayers.PLAYER_SLIM_ARMOR : ModelLayers.PLAYER_ARMOR).feet()), slim, right);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, AvatarRenderState state,
                       float yRot, float xRot) {
        if (state.isInvisible || !(state instanceof IEntityRenderState holder)) return;
        Entity entity = holder.ml$getEntity();
        if (entity == null) return;
        Boolean right = MobAnimationClient.woundedSide(entity.getId());
        if (right == null) return;
        boolean covered = !state.legsEquipment.isEmpty() || !state.feetEquipment.isEmpty();
        Identifier texture = IdentifierHelper.lifeseries(
                covered ? "textures/entity/wound_armor.png"
                        : right ? "textures/entity/wound.png" : "textures/entity/wound_left.png");
        PlayerModel armored = right ? armoredRight : armoredLeft;
        collector.order(1).submitModel(covered ? armored : getParentModel(), state, poseStack,
                RenderTypes.entityTranslucent(texture), lightCoords,
                LivingEntityRenderer.getOverlayCoords(state, 0.0F), -1, null, state.outlineColor);
    }
}
