package kamkeel.npcdbc.client.render;

import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.entity.ModelBipedBody;
import kamkeel.npcdbc.core.overlay.OverlayLayer;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;

/**
 * The parts of a player's model, drawn again with the bound texture. Age, gender and pregnancy are those of the
 * player DBC is drawing.
 */
public final class PlayerOverlayParts {
    private static final float SCALE = 0.0625F;

    private PlayerOverlayParts() {
    }

    public static boolean isFemale() {
        return ModelBipedBody.g > 1;
    }

    /** A part and, for one that covers several, all of them. */
    public static void draw(ModelBipedBody model, OverlayLayer.Part part) {
        switch (part) {
            case ALL:
                draw(model, OverlayLayer.Part.Face);
                draw(model, OverlayLayer.Part.Arms);
                draw(model, OverlayLayer.Part.Legs);
                draw(model, OverlayLayer.Part.Chest);
                break;
            case Arms:
                arm(model, true);
                arm(model, false);
                break;
            case RightArm:
                arm(model, true);
                break;
            case LeftArm:
                arm(model, false);
                break;
            case Legs:
                leg(model, true);
                leg(model, false);
                break;
            case RightLeg:
                leg(model, true);
                break;
            case LeftLeg:
                leg(model, false);
                break;
            case Chest:
                body(model);
                break;
            default:
                GL11.glPushMatrix();
                scaleHead();
                head(model);
                GL11.glPopMatrix();
        }
    }

    /** Puts what is drawn over the head just in front of it. */
    static void scaleHead() {
        float faceScale = 1.00205f;
        GL11.glScalef(faceScale, faceScale, faceScale);
        GL11.glTranslatef(0, 0.00001f, 0); //Must be this precise
    }

    static void head(ModelBipedBody model) {
        boolean female = isFemale();
        float age = ModelBipedBody.f;
        float scaleXZ = (0.5F + 0.5F / age) * (female ? 0.85F : 1.0F);

        float adjust;
        if (age >= 1.5F && age <= 2.0F) {
            adjust = (2.0F - age) / 2.5F;
        } else if (age < 1.5F && age >= 1.0F) {
            adjust = (age * 2.0F - 2.0F) * 0.2F;
        } else {
            adjust = 0.0F;
        }
        float translateY = (age - 1.0F) / age * (2.0F - adjust);

        GL11.glPushMatrix();
        GL11.glScalef(scaleXZ, 0.5F + 0.5F / age, scaleXZ);
        GL11.glTranslatef(0.0F, translateY, 0.0F);
        model.bipedHead.render(SCALE);
        GL11.glPopMatrix();
    }

    static void arm(ModelBipedBody model, boolean right) {
        boolean female = isFemale();
        float age = ModelBipedBody.f;
        float invAge = 1.0F / age;
        float scaleXZ = invAge * (female ? 0.7F : 1.0F);

        GL11.glPushMatrix();
        GL11.glScalef(scaleXZ, invAge, scaleXZ);
        GL11.glTranslatef(0.0F, (age - 1.0F) * 1.5F, 0.0F);

        if (female) {
            if (right)
                model.Brightarm.render(SCALE);
            else
                model.Bleftarm.render(SCALE);
        } else {
            if (right)
                model.bipedRightArm.render(SCALE);
            else
                model.bipedLeftArm.render(SCALE);
        }

        GL11.glPopMatrix();
    }

    static void leg(ModelBipedBody model, boolean right) {
        boolean female = isFemale();
        float age = ModelBipedBody.f;
        float invAge = 1.0F / age;
        float scaleX = invAge * (female ? 0.85F : 1.0F);
        float scaleZ = invAge * (female ? 0.775F : 1.0F);
        float translateX = female ? right ? -0.015F : 0.015F : 0;
        float translateY = female ? model.isSneak ? 0 : -0.015F : 0;

        GL11.glPushMatrix();
        GL11.glScalef(scaleX, invAge, scaleZ);
        GL11.glTranslatef(translateX, (age - 1.0F) * 1.5F, translateY);

        if (female) {
            if (right)
                model.rightleg.render(SCALE);
            else
                model.leftleg.render(SCALE);
        } else {
            if (right)
                model.bipedRightLeg.render(SCALE);
            else
                model.bipedLeftLeg.render(SCALE);
        }

        GL11.glPopMatrix();
    }

    static void body(ModelBipedBody model) {
        if (isFemale())
            femaleBody(model);
        else
            maleBody(model);
    }

    private static void maleBody(ModelBipedBody model) {
        float age = ModelBipedBody.f;
        float invAge = 1.0F / age;

        GL11.glPushMatrix();
        GL11.glScalef(invAge, invAge, invAge);
        GL11.glTranslatef(0.0F, (age - 1.0F) * 1.5F, 0.0F);
        model.bipedBody.render(SCALE);
        GL11.glPopMatrix();
    }

    private static void femaleBody(ModelBipedBody model) {
        float a = ModelBipedBody.f;
        int p = ModelBipedBody.p;

        float invA = 1.0F / a;
        boolean female = isFemale();

        /* ───────── Breast offsets / physics ───────── */
        String[] s = JRMCoreH.data(model.Entity.getCommandSenderName(), 1, "0;0;0;0;0;0;0;0;0").split(";");

        int b = JRMCoreH.dnsBreast(s[1]);
        float scale = b * 0.03F;

        float br = 0.4235988F + scale;
        float bs = 0.8F + scale;
        float bsY = 0.85F + scale * 0.5F;
        float bt = 0.1F * scale;

        boolean bounce = model.Entity.onGround || model.Entity.isInWater();
        float speed = model.Entity.isSprinting() ? 1.5F : model.Entity.isSneaking() ? 0.5F : 1.0F;

        float bbY = bounce ? MathHelper.sin(model.rot1 * 0.6662F * speed * 1.5F + (float) Math.PI) * model.rot2 * 0.03F * b * 0.1119F : 0.0F;

        /* ───────── Breast rotations ───────── */
        model.breast.rotateAngleX = -br;
        model.breast.rotateAngleY = model.breast.rotateAngleZ = 0;

        model.breast2.rotateAngleX = br;
        model.breast2.rotateAngleY = 3.141593F;
        model.breast2.rotateAngleZ = 0;

        if (bounce) {
            float wave = MathHelper.cos(model.rot1 * 0.6662F * speed + (float) Math.PI) * model.rot2 * 0.05F * b * 0.1119F;

            model.breast.rotateAngleX += -wave;
            model.breast.rotateAngleY += wave * 0.4F;

            model.breast2.rotateAngleX += wave;
            model.breast2.rotateAngleY += wave * 0.4F;
        }

        /* ───────── Breast Up ───────── */
        GL11.glPushMatrix();
        GL11.glScalef(invA * (female ? 0.675F : 1.0F), invA, invA * (female ? 0.8F : 1.0F));
        GL11.glTranslatef(0.0F, (a - 1.0F) * 1.5F + bbY, 0.015F + bt);
        GL11.glScalef(1.0F, bsY, bs);
        model.Bbreast.render(SCALE);
        GL11.glPopMatrix();

        /* ───────── Breast Down ───────── */
        GL11.glPushMatrix();
        GL11.glScalef(invA * (female ? 0.675F : 1.0F) - 0.001F, invA, invA * (female ? 0.8F : 1.0F) - 0.001F);
        GL11.glTranslatef(0.0F, (a - 1.0F) * 1.5F + 0.001F + bbY, 0.015F + bt);
        GL11.glScalef(1.0F, bsY, bs);
        model.Bbreast2.render(SCALE);
        GL11.glPopMatrix();

        /* ───────── Core body ───────── */
        GL11.glPushMatrix();
        GL11.glScalef(invA * (female ? 0.7F : 1.0F), invA, invA * (female ? 0.7F : 1.0F));
        GL11.glTranslatef(0.0F, (a - 1.0F) * 1.5F, 0.0F);
        model.body.render(SCALE);
        GL11.glPopMatrix();

        /* ───────── Waist ───────── */
        GL11.glPushMatrix();
        GL11.glScalef(invA * (female ? 0.65F : 1.0F), invA, invA * (female ? 0.65F : 1.0F) * (1.0F + 0.001F * p));
        GL11.glTranslatef(0.0F, (a - 1.0F) * 1.5F, model.isSneak ? 0.0F : -0.04F - 1.0E-4F * p);
        model.waist.render(SCALE);
        GL11.glPopMatrix();

        /* ───────── Hip ───────── */
        GL11.glPushMatrix();
        GL11.glScalef(invA * (female ? 0.75F : 1.0F), invA, invA * (female ? 0.75F : 1.0F) * (1.0F + 0.005F * p));
        GL11.glTranslatef(0.0F, (a - 1.0F) * 1.5F, model.isSneak ? 0.0F : -0.02F - 5.0E-4F * p);
        model.hip.render(SCALE);
        GL11.glPopMatrix();

        /* ───────── Bottom ───────── */
        GL11.glPushMatrix();
        GL11.glScalef(invA * (female ? 0.85F : 1.0F), invA, invA * (female ? 0.85F : 1.0F) * (1.0F + 0.005F * p));
        GL11.glTranslatef(0.0F, (a - 1.0F) * 1.5F, -5.0E-4F * p);
        model.bottom.render(SCALE);
        GL11.glPopMatrix();
    }
}
