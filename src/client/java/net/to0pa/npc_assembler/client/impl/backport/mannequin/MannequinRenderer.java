//? if <1.21.9 {
package net.to0pa.npc_assembler.client.impl.backport.mannequin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.phys.Vec3;
import net.to0pa.npc_assembler.impl.backport.mannequin.Mannequin;

public class MannequinRenderer extends LivingEntityRenderer<Mannequin, MannequinRenderer.MannequinModel> {
    private final MannequinModel wideModel;
    private final MannequinModel slimModel;
    private final RenderLayer<Mannequin, MannequinModel> wideArmorLayer;
    private final RenderLayer<Mannequin, MannequinModel> slimArmorLayer;

    public MannequinRenderer(EntityRendererProvider.Context context) {
        super(context, new MannequinModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.wideModel = this.getModel();
        // Vanilla 1.21.9+ renders mannequins with a separate AvatarRenderer per skin model, picked by PlayerModelType in
        // EntityRenderDispatcher. Below that the dispatcher maps one renderer per entity type, so the wide/slim models are
        // swapped per entity in render() instead.
        this.slimModel = new MannequinModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.wideArmorLayer = new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager());
        this.slimArmorLayer = new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM_OUTER_ARMOR)),
                context.getModelManager());
        this.addLayer(this.wideArmorLayer);
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public void render(Mannequin entity, float f, float f1, PoseStack posestack, MultiBufferSource multibuffersource, int i) {
        boolean slim = entity instanceof ClientMannequin client && client.isSlim();
        this.model = slim ? this.slimModel : this.wideModel;
        RenderLayer<Mannequin, MannequinModel> armorLayer = slim ? this.slimArmorLayer : this.wideArmorLayer;
        if (this.layers.get(0) != armorLayer) {
            this.layers.set(0, armorLayer);
        }
        // the crouch torso tilt: HumanoidModel reads this flag, and only PlayerRenderer sets it for players on these versions
        // -> vanilla mannequins get it from AvatarRenderer's render state
        this.model.crouching = entity.isCrouching();
        super.render(entity, f, f1, posestack, multibuffersource, i);
    }

    // The fall-flying pitch and swimming tilt live in PlayerRenderer.setupRotations (AvatarRenderer on 1.21.9+) on these
    // versions. LivingEntityRenderer only handles sleeping, so a swimming or fall-flying mannequin would render upright
    // without this. isVisuallySwimming() is true for both the SWIMMING and FALL_FLYING poses, so both lie flat, like
    // vanilla.
    //? if >=1.21 {
    @Override
    protected void setupRotations(Mannequin entity, PoseStack posestack, float bob, float yBodyRot, float partialTick, float scale) {
        this.applyPoseRotations(entity, posestack, partialTick, () -> super.setupRotations(entity, posestack, bob, yBodyRot, partialTick, scale));
    }
    //?} else {
    /*@Override
    protected void setupRotations(Mannequin entity, PoseStack posestack, float bob, float yBodyRot, float partialTick) {
        this.applyPoseRotations(entity, posestack, partialTick, () -> super.setupRotations(entity, posestack, bob, yBodyRot, partialTick));
    }
    *///?}

    private void applyPoseRotations(Mannequin entity, PoseStack posestack, float partialTick, Runnable superCall) {
        float swimAmount = entity.getSwimAmount(partialTick);
        float xRot = entity.getViewXRot(partialTick);
        if (entity.isFallFlying()) {
            superCall.run();
            float fallFlyingTicks = entity.getFallFlyingTicks() + partialTick;
            float fallFlyingScale = Mth.clamp(fallFlyingTicks * fallFlyingTicks / 100.0F, 0.0F, 1.0F);
            if (!entity.isAutoSpinAttack()) {
                posestack.mulPose(Axis.XP.rotationDegrees(fallFlyingScale * (-90.0F - xRot)));
            }
            Vec3 viewVector = entity.getViewVector(partialTick);
            Vec3 deltaMovement = entity.getDeltaMovement();
            double d0 = deltaMovement.horizontalDistanceSqr();
            double d1 = viewVector.horizontalDistanceSqr();
            if (d0 > 0.0 && d1 > 0.0) {
                double d2 = (deltaMovement.x * viewVector.x + deltaMovement.z * viewVector.z) / Math.sqrt(d0 * d1);
                double d3 = deltaMovement.x * viewVector.z - deltaMovement.z * viewVector.x;
                posestack.mulPose(Axis.YP.rotation((float) (Math.signum(d3) * Math.acos(d2))));
            }
        } else if (swimAmount > 0.0F) {
            superCall.run();
            float target = entity.isInWater() ? -90.0F - xRot : -90.0F;
            posestack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(swimAmount, 0.0F, target)));
            if (entity.isVisuallySwimming()) {
                posestack.translate(0.0F, -1.0F, 0.3F);
            }
        } else {
            superCall.run();
        }
    }

    // Vanilla's AvatarRenderer/PlayerRenderer scale the model by 0.9375, so a mannequin is player-height (1.875 blocks)
    // instead of the raw 2-block model height.
    @Override
    protected void scale(Mannequin entity, PoseStack posestack, float f) {
        posestack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    public Vec3 getRenderOffset(Mannequin entity, float f) {
        return entity.isCrouching() ? new Vec3(0.0, -0.125, 0.0) : super.getRenderOffset(entity, f);
    }

    @Override
    protected boolean shouldShowName(Mannequin entity) {
        // LivingEntityRenderer's version shows a tag for every entity in range and ignores CustomNameVisible, which would
        // permanently display the untranslated "entity.npc_assembler.mannequin" key. Only show a tag when the mannequin
        // actually has a custom name (base EntityRenderer rule).
        return entity.shouldShowName() && entity.hasCustomName()
                || entity.hasCustomName() && entity == this.entityRenderDispatcher.crosshairPickEntity;
    }

    @Override
    public ResourceLocation getTextureLocation(Mannequin entity) {
        //? if >=1.21 {
        return entity instanceof ClientMannequin client ? client.getSkin().texture() : DefaultPlayerSkin.getDefaultTexture();
        //?} else {
        /*return entity instanceof ClientMannequin client ? client.getSkinTexture() : DefaultPlayerSkin.getDefaultSkin();
         *///?}
    }

    // Applies the synced hidden-layers byte to the model parts every frame
    public static final class MannequinModel extends PlayerModel<Mannequin> {
        public MannequinModel(ModelPart part, boolean slim) {
            super(part, slim);
        }

        @Override
        public void setupAnim(Mannequin entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            this.hat.visible = entity.isModelPartShown(PlayerModelPart.HAT);
            this.jacket.visible = entity.isModelPartShown(PlayerModelPart.JACKET);
            this.leftSleeve.visible = entity.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
            this.rightSleeve.visible = entity.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
            this.leftPants.visible = entity.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG);
            this.rightPants.visible = entity.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG);
        }
    }
}
//?}
