package kamkeel.npcdbc.data.overlay;

import JinRyuu.JBRA.ModelBipedDBC;
import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.entity.ModelBipedBody;
import kamkeel.npcdbc.client.render.DrawnForm;
import kamkeel.npcdbc.data.form.DrawnForms;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.api.Color;
import kamkeel.npcdbc.api.client.overlay.IOverlay;
import kamkeel.npcdbc.api.client.overlay.IOverlayContext;
import kamkeel.npcdbc.client.ColorMode;
import kamkeel.npcdbc.client.model.ModelDBC;
import kamkeel.npcdbc.client.utils.SimplifiedDBCData;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.data.npc.DBCDisplay;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.entity.player.EntityPlayer;
import noppes.npcs.api.entity.ICustomNpc;
import noppes.npcs.api.entity.IEntityLivingBase;
import noppes.npcs.client.model.ModelMPM;
import noppes.npcs.entity.EntityCustomNpc;
import noppes.npcs.scripted.NpcAPI;

import java.util.List;
import java.util.Set;

import static kamkeel.npcdbc.api.client.overlay.IOverlay.ColorType.Custom;

public class OverlayContext implements IOverlayContext {
    public Overlay overlay;
    public OverlayChain chain;

    /*
        Overlay Types disabled, these do not render.
        For now, they are only disabled by forms.

        exceptFor is the form OverlayChain that's disabling
        the types, as we do not want any of it disabled.
     */
    public Set<Overlay.Type> disabledTypes;
    public OverlayChain exceptFor;

    @Override
    public boolean typeDisabled(IOverlay.Type type) {
        return chain != exceptFor && disabledTypes != null && disabledTypes.contains(type);
    }

    /*
     The texture of the current Overlay before it gets bound.
     Can call it in TextureFunction (ctx.texture) to see
     what it is before the function is applied.
     */
    public String texture;

    /*
    The color of the current Overlay after all ColorType logic is applied.
    Can call it in ColorFunction (ctx.color) to see
    what it is before the function is applied.
    */
    public Color color; // same for ColorFunction

    public boolean isNPC;
    public EntityCustomNpc npc;
    public DBCDisplay display; //for NPCs
    public ModelDBC modelNpc;

    public EntityPlayer player;
    public DBCData dbcData; //for players
    public ModelBipedBody model;

    public Form form;
    private DrawnForm drawn;
    private boolean drawnKnown;

    public static OverlayContext from(DBCDisplay display) {
        OverlayContext data = new OverlayContext();
        data.isNPC = true;
        data.npc = (EntityCustomNpc) display.npc;
        data.display = display;
        return data;
    }

    public static OverlayContext from(DBCData dbcData) {
        OverlayContext data = new OverlayContext();
        data.isNPC = false;
        data.player = dbcData.player;
        data.dbcData = dbcData;
        return data;
    }

    public void cacheOverlays(List<OverlayChain> overlays) {
        if (isNPC)
            display.cachedOverlays = overlays;
        else
            dbcData.cachedOverlays = overlays;
    }

    public ModelMPM mpm() {
        return modelNpc.parent;
    }

    public int gender() {
        if (isNPC)
            return display.isFemaleInternal() ? 2 : 1;
        return ModelBipedDBC.g;
    }

    public boolean female() {
        if (isNPC)
            return display.isFemaleInternal();
        return gender() > 1;
    }

    public float age() {
        return ModelBipedDBC.f;
    }

    public float inverseAge() {
        return 1.0F / age();
    }

    public int pregnant() {
        return ModelBipedDBC.p;
    }

    public String genderDir() {
        return female() ? "female" : "male";
    }

    public int race() {
        return isNPC ? display.race : dbcData.Race;
    }

    public String raceName() {
        if (race() >= 0 && race() <= 5) {
            return JRMCoreH.Races[race()];
        }
        return "";
    }

    public String raceDir() {
        return raceName().toLowerCase().replaceAll("-", "");
    }

    public int bodyType() {
        return isNPC ? display.bodyType : JRMCoreH.dnsBodyT(dbcData.DNS);
    }

    public int eyeType() {
        return isNPC ? display.eyeType : JRMCoreH.dnsEyes(dbcData.DNS);
    }

    public int nose() {
        return isNPC ? display.noseType : JRMCoreH.dnsFaceN(dbcData.DNS);
    }

    public int mouth() {
        return isNPC ? display.mouthType : JRMCoreH.dnsFaceM(dbcData.DNS);
    }

    /** The custom form the entity is drawn in, or null. */
    public DrawnForm drawn() {
        if (!drawnKnown) {
            drawnKnown = true;
            if (!isNPC)
                drawn = Hooks.DRAWN_FORM.get().apply(player);
            else if (form() != null)
                drawn = DrawnForms.of(form, null);
        }
        return drawn;
    }

    public boolean eyebrows() {
        if (drawn() != null)
            return drawn.looks().face().eyebrows();

        return isNPC ? display.hasEyebrows : true;
    }

    public int arcoState() {
        int index = 0;

        if (drawn() != null) {
            String type = drawn.looks().body().type().toLowerCase();
            String[] states = {"first", "second", "third", "final", "ultimate", "golden"};
            for (int state = 0; state < states.length; state++) {
                if (type.contains(states[state]))
                    return state;
            }
            return 0;
        }

        return isNPC ? display.arcoState : dbcForm();
    }

    public int furType() {
        if (drawn() != null)
            return drawn.looks().body().furType();

        return isNPC ? display.furType : 0;
    }

    public boolean hairType(String type) {
        if (drawn() != null)
            return drawn.looks().hair().type().equalsIgnoreCase(type);

        return isNPC ? display.hairType.equalsIgnoreCase(type) : false;
    }

    public int color(String type) {
        return isNPC ? display.getColor(type) : dbcData.getColor(type);
    }

    public Color color(IOverlay.ColorType type) {
        return color(type, overlay);
    }

    public Color color(IOverlay.ColorType type, IOverlay iOverlay) {
        Overlay overlay = (Overlay) iOverlay;
        int col = type == Custom ? overlay.color : color(type.name());
        return new Color(col, overlay.alpha);
    }

    public void glColor(Color color) {
        if (isNPC)
            ColorMode.applyModelColor(color.color, color.alpha, ModelDBC.isHurt);
        else
            color.glColor();
    }

    public boolean furGT() {
        return furType() == 1;
    }

    public boolean furDaima() {
        return furType() == 1;
    }

    public boolean furSavior() {
        return furType() == 2;
    }

    public String furDir() {
        return furDaima() ? "ssj4d" : "ssj4";
    }

    public boolean hasFur() {
        if (drawn() != null)
            return drawn.looks().body().fur();

        return isNPC ? display.hasFur : false;
    }

    public boolean pupils() {
        if (drawn() != null)
            return drawn.looks().face().pupils();

        return isNPC ? display.hasPupils : false;
    }

    public boolean berserk() {
        if (drawn() != null)
            return drawn.looks().face().berserk();

        return false;
    }

    public List<OverlayChain> getOverlayChains() {
        return isNPC ? display.getOverlayChains() : dbcData.getOverlayChains();
    }

    public Form form() {
        if (form == null)
            form = PlayerDataUtil.getForm(isNPC ? npc : player);

        return form;
    }

    public int dbcForm() {
        return isNPC ? -1 : dbcData.State;
    }

    public boolean isNPC() {
        return isNPC;
    }

    public IEntityLivingBase getEntity() {
        return isNPC ? getNPC() : getPlayer();
    }

    public ICustomNpc getNPC() {
        return (ICustomNpc) NpcAPI.Instance().getIEntity(npc);
    }

    /**
     * Custom NPC+ does not support IPlayer instances on the client.
     *
     * @return EntityLivingBase representing a player.
     */
    public IEntityLivingBase getPlayer() {
        return (IEntityLivingBase) NpcAPI.Instance().getIEntity(player);
    }

    public SimplifiedDBCData getDBCData() {
        return dbcData.simplifiedDBCData;
    }

    public IOverlay getOverlay() {
        return overlay;
    }
}
