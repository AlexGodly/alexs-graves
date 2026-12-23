package com.alexgodly.graves.client;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/**
 * Any humanoid body (player, skeleton, zombie...) posed like a corpse. The pose is applied when the model is drawn,
 * so many corpses can share one model.
 */
public class PosedModel extends Model<PosedModel.Pose> {
    /** What to draw: the pose, missing parts (1 head, 2 right arm, 4 left arm, 8 legs, 16 body) and a big baby head. */
    public record Pose(int pose, int hide, boolean baby, boolean overlay) {}

    private final ModelPart head, body, rightArm, leftArm, rightLeg, leftLeg;
    private final ModelPart hat, jacket, rightSleeve, leftSleeve, rightPants, leftPants;

    public PosedModel(ModelPart root) {
        super(root, RenderTypes::entityTranslucent);
        head = root.getChild("head");
        body = root.getChild("body");
        rightArm = root.getChild("right_arm");
        leftArm = root.getChild("left_arm");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        hat = child(head, "hat");
        jacket = child(body, "jacket");
        rightSleeve = child(rightArm, "right_sleeve");
        leftSleeve = child(leftArm, "left_sleeve");
        rightPants = child(rightLeg, "right_pants");
        leftPants = child(leftLeg, "left_pants");
    }

    private static ModelPart child(ModelPart p, String name) {
        return p.hasChild(name) ? p.getChild(name) : null;
    }

    @Override
    public void setupAnim(Pose p) {
        resetPose();
        switch (p.pose()) {
            case -1 -> {
            }
            case 0, 1 -> {
                rightArm.zRot = 0.08f;
                leftArm.zRot = -0.08f;
            }
            case 2 -> {
                rightLeg.xRot = leftLeg.xRot = -1.4137f;
                rightLeg.yRot = 0.3142f;
                leftLeg.yRot = -0.3142f;
                head.xRot = 0.6f;
                head.zRot = 0.15f;
                rightArm.xRot = -0.25f;
                leftArm.xRot = -0.1f;
                rightArm.zRot = 0.1f;
                leftArm.zRot = -0.1f;
            }
            case 3 -> {
                rightArm.xRot = leftArm.xRot = (float) Math.PI;
                rightArm.zRot = -0.12f;
                leftArm.zRot = 0.12f;
                head.xRot = 0.55f;
                rightLeg.xRot = 0.05f;
                leftLeg.xRot = -0.05f;
            }
            case 5 -> {
                rightArm.zRot = 2.36f;
                leftArm.zRot = -2.36f;
                head.xRot = 0.55f;
                head.zRot = 0.12f;
                rightLeg.zRot = 0.08f;
                leftLeg.zRot = -0.08f;
            }
            case 6 -> {
                rightLeg.xRot = leftLeg.xRot = -1.4137f;
                rightLeg.yRot = 0.2f;
                leftLeg.yRot = -0.2f;
                head.xRot = 0.95f;
                head.zRot = -0.25f;
                rightArm.xRot = 0.05f;
                leftArm.xRot = 0.05f;
                rightArm.zRot = 0.04f;
                leftArm.zRot = -0.04f;
            }
            case 7 -> {
                // standing, head hanging, arms limp at the sides
                head.xRot = 0.45f;
                head.zRot = 0.12f;
                rightArm.zRot = 0.06f;
                leftArm.zRot = -0.06f;
                rightArm.xRot = 0.05f;
                leftLeg.xRot = 0.04f;
            }
            default -> {
                head.zRot = 0.4f;
                head.xRot = 0.2f;
                rightArm.zRot = 0.05f;
                leftArm.zRot = -0.05f;
                rightLeg.xRot = 0.08f;
            }
        }
        if (p.baby()) head.xScale = head.yScale = head.zScale = 1.45f;
        head.visible = (p.hide() & 1) == 0;
        rightArm.visible = (p.hide() & 2) == 0;
        leftArm.visible = (p.hide() & 4) == 0;
        rightLeg.visible = leftLeg.visible = (p.hide() & 8) == 0;
        body.visible = (p.hide() & 16) == 0;
    }

    /** The whole-body placement for each pose (the part angles are in setupAnim). */
    public static void place(com.mojang.blaze3d.vertex.PoseStack ps, int pose) {
        switch (pose) {
            case 0, 1 -> {
                boolean up = pose == 0;
                ps.translate(0, 0.25, up ? 0.5 : -0.5);
                ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(up ? 90f : -90f));
                ps.scale(-1f, -1f, 1f);
            }
            case 2 -> {
                ps.translate(0, 0, 0.2);
                ps.scale(-0.95f, -0.95f, 0.95f);
                ps.translate(0, -1.501 + 0.62, 0);
            }
            case 3 -> {
                ps.scale(-0.85f, -0.85f, 0.85f);
                ps.translate(0, -1.501 - 0.06, 0);
            }
            case 5 -> {
                ps.translate(0, 0, 0.3);
                ps.scale(-0.9f, -0.9f, 0.9f);
                ps.translate(0, -1.501, 0);
            }
            case 6 -> {
                ps.translate(0, 0, 0.2);
                ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(12f));
                ps.scale(-0.95f, -0.95f, 0.95f);
                ps.translate(0, -1.501 + 0.62, 0);
            }
            case 7 -> {
                ps.scale(-0.9375f, -0.9375f, 0.9375f);
                ps.translate(0, -1.501, 0);
            }
            default -> {
                ps.scale(-0.9f, -0.9f, 0.9f);
                ps.translate(0, -1.501 - 0.06, 0);
            }
        }
    }
}
