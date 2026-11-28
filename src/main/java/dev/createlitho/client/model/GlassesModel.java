package dev.createlitho.client.model;

import dev.createlitho.CreateLitho;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

/**
 * Head-worn glasses as real 3D geometry: a strap around the head and two lenses floating just in front of the face.
 * The lenses cover face rows 2.5-5.5 and columns 0.5-3.5 / 4.5-7.5, which contains the eyes of practically every skin
 * (default eyes sit on rows 3-4), so they never look misplaced.
 */
public class GlassesModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation GOGGLES = new ModelLayerLocation(CreateLitho.id("lab_goggles"), "main");
    public static final ModelLayerLocation HEARTS = new ModelLayerLocation(CreateLitho.id("heart_glasses"), "main");

    public GlassesModel(ModelPart root) {
        super(root);
    }

    private static MeshDefinition base(CubeListBuilder head) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", head, PartPose.ZERO);
        for (String n : new String[]{"hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"})
            root.addOrReplaceChild(n, CubeListBuilder.create(), PartPose.ZERO);
        return mesh;
    }

    /** Safety goggles: wide strap, two round-ish lenses in a rubber frame. 32x32 texture. */
    public static LayerDefinition createGoggles() {
        return LayerDefinition.create(base(CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -5, -4, 8, 2, 8, new CubeDeformation(0.45f))
                .texOffs(0, 12).addBox(-3.6f, -5.5f, -5.3f, 3, 3, 1, new CubeDeformation(0.15f))
                .texOffs(8, 12).addBox(0.6f, -5.5f, -5.3f, 3, 3, 1, new CubeDeformation(0.15f))
                .texOffs(16, 12).addBox(-0.6f, -4.6f, -4.9f, 1.2f, 1, 1, CubeDeformation.NONE)), 32, 32);
    }

    /** Heart shaped sunglasses: thin temples, two 4x4 heart lenses (alpha cut-out). 32x32 texture. */
    public static LayerDefinition createHearts() {
        return LayerDefinition.create(base(CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -4.6f, -4, 8, 1, 8, new CubeDeformation(0.4f))
                .texOffs(0, 12).addBox(-4.3f, -6.2f, -5.0f, 4, 4, 1, CubeDeformation.NONE)
                .texOffs(10, 12).addBox(0.3f, -6.2f, -5.0f, 4, 4, 1, CubeDeformation.NONE)), 32, 32);
    }
}
