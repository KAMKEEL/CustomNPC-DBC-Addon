package kamkeel.npcdbc.client.render;

import JinRyuu.JBRA.RenderPlayerJBRA;
import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.client.config.jrmc.JGConfigClientSettings;
import JinRyuu.JRMCore.i.ExtendedPlayer;
import kamkeel.npcdbc.api.Color;
import kamkeel.npcdbc.client.ClientConstants;
import kamkeel.npcdbc.client.shader.ShaderHelper;
import kamkeel.npcdbc.client.shader.ShaderResources;
import kamkeel.npcdbc.constants.DBCForm;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.core.outline.OutlineLook;
import kamkeel.npcdbc.hook.Hooks;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;

import static kamkeel.npcdbc.client.shader.ShaderHelper.releaseShader;
import static kamkeel.npcdbc.client.shader.ShaderHelper.uniform1f;
import static kamkeel.npcdbc.client.shader.ShaderHelper.uniformTexture;
import static kamkeel.npcdbc.client.shader.ShaderHelper.useShader;
import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_LIGHTING;
import static org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.glBlendFunc;
import static org.lwjgl.opengl.GL11.glDepthMask;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glPopMatrix;
import static org.lwjgl.opengl.GL11.glPushMatrix;
import static org.lwjgl.opengl.GL11.glScalef;
import static org.lwjgl.opengl.GL11.glTranslatef;

/** A DBC player's outline: its model once more, scaled up, where the stencil buffer doesn't hold the player. */
public final class PlayerOutlineRenderer {
    private PlayerOutlineRenderer() {
    }

    public static void useOutlineShader(OutlineLook outline) {
        useShader(ShaderHelper.outline, () -> {
            uniformTexture("noiseTexture", 2, ShaderResources.PERLIN_NOISE);
            new Color(outline.innerColor(), 1).uniform("innerColor");
            new Color(outline.outerColor(), 1).uniform("outerColor");
            uniform1f("noiseSize", outline.noiseSize());
            uniform1f("range", outline.colorSmoothness());
            uniform1f("threshold", outline.colorInterpolation());
            uniform1f("noiseSpeed", outline.speed());
            uniform1f("throbSpeed", outline.pulsingSpeed());
        });
    }

    /** False if DBC hasn't told this client about the player yet. */
    public static boolean render(RenderPlayerJBRA render, OutlineLook outline, EntityPlayer player, boolean isArm) {
        ClientDBCLook data = ClientDBCLook.of(player);
        if (data == null)
            return false;
        DrawnForm form = Hooks.DRAWN_FORM.get().apply(player);
        ClientConstants.renderingOutline = true;

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDisable(GL_LIGHTING);
        glDisable(GL_TEXTURE_2D);
        glDepthMask(true);
        glPushMatrix();

        useOutlineShader(outline);
        float scale = 1.025f, yScale = 1.025f, outlineSize = isArm ? 1f : outline.size();
        ItemStack chestPlate = player.getEquipmentInSlot(3);
        if (chestPlate != null) {
            scale = yScale = 1.035f;
        }

        glPushMatrix();
        float size = scale * yScale * outlineSize;
        glScalef(size, 1.025f * yScale, size);

        glPushMatrix();
        glTranslatef(0, -0.020f, 0);
        if (isArm) {
            glTranslatef(0.018f, 0, 0);
            renderDBCArm(player, render);
        } else
            render.modelMain.renderBody(0.0625F);
        glPopMatrix();

        if (!isArm && !DBCForm.isMonke(data.race(), data.state())) {
            float hairSize = 1.015f;
            glScalef(hairSize, hairSize, hairSize);
            glTranslatef(0, 0.025f, 0);
            renderHair(player, render, data, form);
        }
        glPopMatrix();

        if (!isArm) {
            Stencil.disableStencilWriting((player.getEntityId() + Stencil.TAIL_STENCIL_ID) % 256, false);
            glPushMatrix();
            glScalef(1.02f * 1.01f * outlineSize, 1, 1.02f * 1.02f * outlineSize);
            renderTailAndEars(render, data, form);
            glPopMatrix();
            Stencil.disableStencilWriting(player.getEntityId() % 256, false);
        }

        releaseShader();
        glPopMatrix();
        GL11.glEnable(GL_LIGHTING);
        GL11.glDisable(GL_BLEND);
        GL11.glEnable(GL_TEXTURE_2D);
        ClientConstants.renderingOutline = false;
        return true;
    }

    private static void renderTailAndEars(RenderPlayerJBRA render, ClientDBCLook data, DrawnForm form) {
        int race = data.race();
        if (race == DBCRace.NAMEKIAN) {
            render.modelMain.renderHairs(0.0625F, "N");
        } else if (DBCRace.isSaiyan(race)) {
            int ts = data.tailState();
            render.modelMain.renderHairs(0.0625F, ts != 0 && ts != -1 ? (ts == 1 ? "SJT2" : "") : "SJT1");
        } else if (race == DBCRace.ARCOSIAN) {
            int state = form == null ? data.state() : switch (form.looks().body().type()) {
                case "firstform" -> 0;
                case "secondform" -> 2;
                case "thirdform" -> 3;
                case "finalform" -> 4;
                case "ultimatecooler" -> 5;
                case "golden" -> 6;
                default -> data.state();
            };
            render.modelMain.renderHairs(0.0625F, (data.tailState() == 4 ? "n" : "") + "FR" + JRMCoreH.TransFrHrn[state]);
        }
    }

    private static void renderHair(EntityPlayer player, RenderPlayerJBRA renderer, ClientDBCLook data, DrawnForm form) {
        int race = data.race();
        if (race > 2 && race < 5)
            return;

        int st = data.state(), rg = data.rage(), pl = data.index();
        String dnsH = data.hairCode();
        int hairPreset = JRMCoreH.dnsHairB(data.dns());
        boolean renderHair = ClientDBCLook.shouldRenderHair(player, pl);
        boolean customHair = hairPreset == 12 && dnsH.length() > 3;
        String hairType = form == null ? "" : form.looks().hair().type();

        boolean skipHairRendering = hairPreset == 10;
        if (form != null && (form.looks().hair().code().length() > 5 || hairType.equals("ssj4")))
            skipHairRendering = false;

        AbstractClientPlayer client = (AbstractClientPlayer) player;
        if (race == DBCRace.HUMAN || race == DBCRace.SAIYAN || race == DBCRace.HALFSAIYAN) {
            if (skipHairRendering) {//bald LMAO
                renderer.modelMain.renderHeadwear(0.0625F);
                return;
            }
            if (!renderHair)
                return;

            if (customHair) {
                if (st == 6 || hairType.equals("ssj3") || hairType.equals("raditz"))
                    renderer.modelMain.renderHairs(0.0625F, "" + JRMCoreH.HairsT[6] + JRMCoreH.Hairs[0]);
                else if (st == 14)
                    renderer.modelMain.renderHairsV2(0.0625F, DBCHairCodes.SSJ4, 0.0F, 0, 0, pl, race, renderer, client);
                else
                    renderer.modelMain.renderHairsV2(0.0625F, dnsH, 0.0F, st, rg, pl, race, renderer, client);
            } else if (st == 14 || hairType.equals("ssj4"))
                renderer.modelMain.renderHairsV2(0.0625F, DBCHairCodes.SSJ4, 0.0F, 0, 0, pl, race, renderer, client);
            else
                renderer.modelMain.renderHairs(0.0625F, "" + JRMCoreH.HairsT[st] + JRMCoreH.Hairs[hairPreset]);
        } else if (race == DBCRace.MAJIN) {
            if (!renderHair)
                return;

            if (customHair)
                renderer.modelMain.renderHairsV2(0.0625F, dnsH, 0.0F, st, rg, pl, race, renderer, client);
            else if (hairPreset == 10)
                renderer.modelMain.renderHairsV2(0.0625F, DBCHairCodes.MAJIN, 0.0F, 0, 0, pl, race, renderer, client);
            else if (hairPreset == 11)
                renderer.modelMain.renderHairsV2(0.0625F, DBCHairCodes.MAJIN_SECOND, 0.0F, 0, 0, pl, race, renderer, client);
        }
    }

    private static void renderDBCArm(EntityPlayer player, RenderPlayerJBRA renderer) {
        boolean instantTransmission = ExtendedPlayer.get(player).getBlocking() == 2;
        int[] an = new int[]{1, 0, 2, 0, 0, 3, 0, 1, 1};
        int id = ExtendedPlayer.get(player).getBlocking() != 0 ? (instantTransmission ? 6 : 0) : (ExtendedPlayer.get(player).getAnimKiShoot() != 0 ? an[ExtendedPlayer.get(player).getAnimKiShoot() - 1] + 2 : -1);
        renderer.modelMain.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, player);

        if (id == -1 || !JGConfigClientSettings.CLIENT_DA4)
            renderer.modelMain.RA.render(0.0625F);
        else {
            if (id == 0) {
                if (JGConfigClientSettings.CLIENT_DA18) {
                    GL11.glPushMatrix();
                    GL11.glTranslatef(-0.2F, -0.4F, -0.8F);
                    GL11.glRotatef(50.0F, 1.0F, 0.0F, 1.0F);
                    GL11.glRotatef(90.0F, 0.0F, 1.0F, 0.0F);
                    GL11.glRotatef(20.0F, 0.0F, 0.0F, 1.0F);
                    renderer.modelMain.LA.render(0.0625F);
                    GL11.glPopMatrix();
                }
            } else if (id == 3) {
                GL11.glPushMatrix();
                GL11.glTranslatef(0.1F, -0.2F, -0.5F);
                GL11.glTranslatef(-0.25F, 0.0F, -0.045F);
                GL11.glRotatef(10.0F, -1.0F, 0.0F, 0.0F);
                GL11.glRotatef(20.0F, 0.0F, 0.0F, -1.0F);
                GL11.glRotatef(115.0F, 0.0F, 1.0F, 0.0F);
                renderer.modelMain.LA.render(0.0625F);
                GL11.glPopMatrix();
            } else if (id == 5) {
                GL11.glPushMatrix();
                GL11.glTranslatef(-0.2F, -0.4F, -0.8F);
                GL11.glTranslatef(-0.4F, 0.1F, -0.1F);

                GL11.glRotatef(42.0F, -1.0F, 0.0F, 0.0F);
                GL11.glRotatef(10.0F, 0.0F, 0.0F, 1.0F);
                GL11.glRotatef(115.0F, 0.0F, 1.0F, 0.0F);
                GL11.glTranslatef(-0.631F, 0.02125F, 0.235F);
                renderer.modelMain.LA.render(0.0625F);
                GL11.glPopMatrix();
            }

            if (id != 0 && id != 6) {
                if (id != 2 && id != 3) {
                    if (id == 4 || id == 5) {
                        GL11.glPushMatrix();
                        GL11.glTranslatef(-0.2F, 0.4F, -0.105F);
                        GL11.glRotatef(10.0F, -1.0F, 0.0F, 0.0F);
                        GL11.glRotatef(20.0F, 0.0F, 0.0F, -1.0F);
                        GL11.glRotatef(40.0F, 0.0F, 0.0F, 1.0F);
                        renderer.modelMain.RA.render(0.0625F);
                        GL11.glPopMatrix();
                    }
                } else {
                    GL11.glPushMatrix();
                    GL11.glTranslatef(-0.2F, 0.0F, -0.1F);
                    GL11.glRotatef(10.0F, -1.0F, 0.0F, 0.0F);
                    GL11.glRotatef(20.0F, 0.0F, 0.0F, -1.0F);
                    renderer.modelMain.RA.render(0.0625F);
                    GL11.glPopMatrix();
                }
            } else {
                label53:
                {
                    if (id == 0) {
                        if (!JGConfigClientSettings.CLIENT_DA18) {
                            break label53;
                        }
                    } else if (!JGConfigClientSettings.instantTransmissionFirstPerson) {
                        break label53;
                    }

                    GL11.glPushMatrix();
                    GL11.glTranslatef(-0.48F, -0.14F, -0.13515F);
                    GL11.glRotatef(40.0F, 0.0F, 0.0F, -1.0F);
                    GL11.glRotatef(80.0F, -1.0F, 0.0F, 0.0F);
                    GL11.glRotatef((float) (id == 0 ? -20 : 30), 0.0F, 0.0F, 1.0F);
                }

                renderer.modelMain.RA.render(0.0625F);
                if (id == 0) {
                    if (!JGConfigClientSettings.CLIENT_DA18) {
                        return;
                    }
                } else if (!JGConfigClientSettings.instantTransmissionFirstPerson) {
                    return;
                }

                GL11.glPopMatrix();
            }
        }
    }
}
