package kamkeel.npcdbc.client.render;

import JinRyuu.JRMCore.entity.ModelBipedBody;
import kamkeel.npcdbc.api.client.overlay.IOverlay;
import kamkeel.npcdbc.api.client.overlay.IOverlay.RenderFunction;
import kamkeel.npcdbc.api.client.overlay.IOverlay.Type;
import kamkeel.npcdbc.data.overlay.OverlayContext;
import noppes.npcs.constants.EnumAnimation;
import org.lwjgl.opengl.GL11;

import java.util.EnumMap;
import java.util.Map;

public final class OverlayModelRenderer {

    private static final Map<Type, RenderFunction> MODEL_MAP = new EnumMap<>(Type.class);

    public static final float SCALE = 0.0625f;

    /* ─────────────────────────────
     * HEAD
     * ───────────────────────────── */
    private static void renderHead(OverlayContext ctx) {
        if (ctx.typeDisabled(IOverlay.Type.Face)) //If Face disabled, disable all other face elements too
            return;

        GL11.glPushMatrix();
        PlayerOverlayParts.scaleHead();

        if (ctx.isNPC) {
            if (ctx.female()) {
                GL11.glScalef(0.85F, 1, 0.85F);
            }
            ctx.mpm().renderHead(ctx.npc, SCALE);
        } else {
            PlayerOverlayParts.head(ctx.model);
        }
        GL11.glPopMatrix();
    }

    private static void renderEyes(OverlayContext ctx, boolean right) {
        if (ctx.berserk())
            return;

        renderHead(ctx);
    }

    /* ─────────────────────────────
     * ARMS
     * ───────────────────────────── */
    private static void renderArm(OverlayContext ctx, boolean right) {
        if (ctx.isNPC) {
            GL11.glPushMatrix();
            if (ctx.npc.currentAnimation == EnumAnimation.DANCING) {
                float dancing = (float) ctx.npc.ticksExisted / 4.0F;
                GL11.glTranslatef((float) Math.sin(dancing) * 0.025F, (float) Math.abs(Math.cos(dancing)) * 0.125F - 0.02F, 0.0F);
            }

            if (ctx.female()) {
                GL11.glScalef(0.7F, 1F, 0.7F);
                if (right) {
                    GL11.glTranslatef(0.0125f, 0.035f, 0);
                    GL11.glRotatef(7, 0, 0, 0.1f);
                } else {
                    GL11.glTranslatef(-0.0125f, 0.035f, 0);
                    GL11.glRotatef(-7, 0, 0, 0.1f);
                }
            }

            if (right)
                ctx.mpm().bipedRightArm.render(SCALE);
            else
                ctx.mpm().bipedLeftArm.render(SCALE);
            GL11.glPopMatrix();
        } else {
            PlayerOverlayParts.arm(ctx.model, right);
        }
    }

    /* ─────────────────────────────
     * LEGS
     * ───────────────────────────── */
    private static void renderLeg(OverlayContext ctx, boolean right) {
        if (ctx.isNPC) {
            if (right)
                ctx.mpm().bipedRightLeg.render(SCALE);
            else
                ctx.mpm().bipedLeftLeg.render(SCALE);
        } else {
            PlayerOverlayParts.leg(ctx.model, right);
        }
    }

    /* ─────────────────────────────
     * BODY
     * ───────────────────────────── */
    private static void renderBody(OverlayContext ctx) {
        if (ctx.isNPC) {
            if (ctx.female()) {
                // For female NPCs, render the DBCFemaleBody directly so overlays apply correctly
                renderNPCFemaleBody(ctx);
            } else {
                ctx.mpm().renderBody(ctx.npc, SCALE);
            }
        } else {
            PlayerOverlayParts.body(ctx.model);
        }
    }

    private static void renderNPCFemaleBody(OverlayContext ctx) {
        // Render the female body model with the same scaling as DBCFemaleBody uses
        GL11.glPushMatrix();

        // Body (0.7F scale)
        GL11.glPushMatrix();
        GL11.glScalef(0.7F, 1.0F, 0.7F);
        ctx.modelNpc.DBCFemaleBody.body.render(SCALE);
        GL11.glPopMatrix();

        // Waist (0.65F scale)
        GL11.glPushMatrix();
        GL11.glScalef(0.65F, 1.0F, 0.65F);
        GL11.glTranslatef(0.0F, 0.0F, -0.04F);
        ctx.modelNpc.DBCFemaleBody.waist.render(SCALE);
        GL11.glPopMatrix();

        // Hip (0.75F scale)
        GL11.glPushMatrix();
        GL11.glScalef(0.75F, 1.0F, 0.75F);
        GL11.glTranslatef(0.0F, 0.0F, -0.02F);
        ctx.modelNpc.DBCFemaleBody.hip.render(SCALE);
        GL11.glPopMatrix();

        // Bottom (0.85F scale)
        GL11.glPushMatrix();
        GL11.glScalef(0.85F, 1.0F, 0.85F);
        ctx.modelNpc.DBCFemaleBody.bottom.render(SCALE);
        GL11.glPopMatrix();

        // Breast areas (0.675F x 1.0F x 0.8F)
        GL11.glPushMatrix();
        GL11.glScalef(0.675F, 1.0F, 0.8F);
        GL11.glTranslatef(0.0F, 0.0F, 0.015F);
        ctx.modelNpc.DBCFemaleBody.Bbreast.render(SCALE);
        GL11.glPopMatrix();

        GL11.glPushMatrix();
        GL11.glScalef(0.674F, 1.0F, 0.799F);
        GL11.glTranslatef(0.0F, 0.001F, 0.015F);
        ctx.modelNpc.DBCFemaleBody.Bbreast2.render(SCALE);
        GL11.glPopMatrix();

        GL11.glPopMatrix();
    }

    /* ─────────────────────────────
     * Registry
     * ───────────────────────────── */
    static {
        /* ───────── Overlay Type -> Render Functions ───────── */
        MODEL_MAP.put(IOverlay.Type.Eyebrows, ctx -> renderHead(ctx));
        MODEL_MAP.put(IOverlay.Type.EyeWhite, ctx -> renderHead(ctx));
        MODEL_MAP.put(IOverlay.Type.RightEye, ctx -> renderEyes(ctx, true));
        MODEL_MAP.put(IOverlay.Type.LeftEye, ctx -> renderEyes(ctx, false));
        MODEL_MAP.put(IOverlay.Type.Nose, ctx -> renderHead(ctx));
        MODEL_MAP.put(IOverlay.Type.Mouth, ctx -> renderHead(ctx));
        MODEL_MAP.put(IOverlay.Type.Face, ctx -> renderHead(ctx));

        MODEL_MAP.put(IOverlay.Type.RightArm, ctx -> renderArm(ctx, true));
        MODEL_MAP.put(IOverlay.Type.LeftArm, ctx -> renderArm(ctx, false));
        MODEL_MAP.put(IOverlay.Type.Arms, ctx -> {
            render(IOverlay.Type.RightArm, ctx);
            render(IOverlay.Type.LeftArm, ctx);

        });

        MODEL_MAP.put(IOverlay.Type.RightLeg, ctx -> renderLeg(ctx, true));
        MODEL_MAP.put(IOverlay.Type.LeftLeg, ctx -> renderLeg(ctx, false));
        MODEL_MAP.put(IOverlay.Type.Legs, ctx -> {
            render(IOverlay.Type.RightLeg, ctx);
            render(IOverlay.Type.LeftLeg, ctx);
        });

        MODEL_MAP.put(IOverlay.Type.Chest, ctx1 -> renderBody(ctx1));

        MODEL_MAP.put(IOverlay.Type.ALL, ctx -> {
            render(IOverlay.Type.Face, ctx);
            render(IOverlay.Type.Arms, ctx);
            render(IOverlay.Type.Legs, ctx);
            render(IOverlay.Type.Chest, ctx);
        });
    }

    public static void render(Type type, OverlayContext ctx) {
        if (ctx.typeDisabled(type))
            return;

        if (ctx.overlay.renderer != null) {
            ctx.overlay.render(ctx); //Custom Renderer
            return;
        }

        RenderFunction fn = MODEL_MAP.get(type);
        if (fn != null)
            fn.render(ctx);
    }
}
