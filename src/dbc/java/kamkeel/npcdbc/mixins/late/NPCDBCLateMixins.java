package kamkeel.npcdbc.mixins.late;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@LateMixin
public class NPCDBCLateMixins implements ILateMixinLoader {

    public static final MixinEnvironment.Side side = MixinEnvironment.getCurrentEnvironment().getSide();

    private List<String> mixins;
    private boolean customNpcs;

    @Override
    public String getMixinConfig() {
        return "mixins.npcdbc.late.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        mixins = new ArrayList<>();
        customNpcs = loadedMods.contains("customnpcs");
        if (side == MixinEnvironment.Side.CLIENT) {
            withCustomNpcs("npc.client.MixinDBCClient");
            withCustomNpcs("npc.client.MixinModelMPM");
            withCustomNpcs("npc.client.MixinGuiCreationScreen");
            withCustomNpcs("npc.client.MixinModelTail");
            withCustomNpcs("npc.client.MixinRenderNPCInterface");
            withCustomNpcs("npc.client.MixinGuiModeLegs");
            withCustomNpcs("npc.client.MixinGuiGlobalMainMenu");
            withCustomNpcs("npc.client.MixinGuiCNPCInventory");
            withCustomNpcs("npc.client.MixinInventoryTabCustomNpc");
            withCustomNpcs("npc.client.MixinRenderCustomNpc");
            withCustomNpcs("npc.client.MixinGuiSoundSelection");
            withCustomNpcs("npc.client.MixinSubGuiNPCResistanceProperties");
            withCustomNpcs("npc.client.MixinModelLegs");
            withCustomNpcs("npc.client.MixinModelScaleRenderer");
            mixins.add("dbc.client.ClientMixinEntityEnergyAtt");
            withCustomNpcs("dbc.client.MixinJRMCoreCliTicH");

            withCustomNpcs("dbc.MixinDBCKiTech");
            withCustomNpcs("dbc.MixinJRMCoreCliTickH");
            withCustomNpcs("dbc.MixinJRMCoreGuiBars");
            withCustomNpcs("dbc.MixinJRMCoreGuiScreen");
            withCustomNpcs("dbc.MixinModelBipedDBC");
            mixins.add("dbc.MixinModelBipedBody");
            withCustomNpcs("dbc.MixinRenderAura2");
            mixins.add("dbc.MixinRenderCusPar");
            withCustomNpcs("dbc.MixinRenderPlayerJBRA");

            withCustomNpcs("dbc.client.MixinJRMCoreHJBRA");
            withCustomNpcs("dbc.client.MixinGiTurtleBase");
            mixins.add("dbc.client.MixinModelBipedBody");
            withoutCustomNpcs("dbc.client.MixinRenderPlayerJBRAOutline");
            withoutCustomNpcs("dbc.client.MixinModelBipedDBCOutline");
            withoutCustomNpcs("dbc.client.MixinRenderPlayerJBRAOverlay");
            mixins.add("dbc.client.MixinModelBipedDBCFaceParts");
            mixins.add("dbc.client.MixinFormKeys");
            mixins.add("dbc.client.MixinFormRelease");
            mixins.add("dbc.client.MixinStatSheetScreen");
            mixins.add("dbc.client.MixinRenderPlayerJBRAForm");
            mixins.add("dbc.client.MixinModelBipedDBCForm");
            mixins.add("dbc.client.MixinRenderPlayerJBRASizePlayer");
            mixins.add("dbc.client.MixinDBCClientTickPlayer");
            mixins.add("dbc.client.MixinDBCKiTechFormAura");
            mixins.add("dbc.client.MixinFormHeat");
            mixins.add("dbc.client.MixinFormHeatBar");
            mixins.add("dbc.client.MixinFormDetails");
            withoutCustomNpcs("dbc.client.MixinDBCKiTechAura");
            withoutCustomNpcs("dbc.client.MixinFormSpeed");
            withoutCustomNpcs("dbc.client.MixinEntityAura2Style");
            withoutCustomNpcs("dbc.client.MixinRenderAura2Style");

            mixins.add("dbc.recolor.MixinJRMCoreGuiButtons");
            mixins.add("dbc.recolor.MixinJRMCoreGuiScreenColor");
            mixins.add("dbc.client.MixinDBCTalkGui");
            mixins.add("dbc.client.MixinJRMCoreHMind");
            mixins.add("dbc.MixinJRMCoreGui");
            withCustomNpcs("dbc.MixinEntityAura2");
            mixins.add("dbc.MixinEntityAuraRing");
        }
        withCustomNpcs("npc.MixinDBCStats");
        withCustomNpcs("npc.MixinPlayerData");
        withCustomNpcs("npc.MixinProfileController");
        withCustomNpcs("npc.MixinScriptPlayer");
        withCustomNpcs("npc.MixinScriptPlayerEventHandler");
        withCustomNpcs("npc.MixinCommandKamkeel");

        mixins.add("dbc.MixinJRMCExtendedPlayer");

        withCustomNpcs("dbc.MixinDBCPacketHandler");
        mixins.add("dbc.MixinDBCPacketHandlerEvents");
        mixins.add("dbc.MixinFormRecords");
        mixins.add("dbc.MixinFormAscend");
        mixins.add("dbc.MixinDBCTickPlayer");
        mixins.add("dbc.MixinDBCServerTickPlayer");
        withCustomNpcs("dbc.MixinEntityCusPar");
        withCustomNpcs("dbc.MixinEntityEnergyAtt");
        mixins.add("dbc.MixinEntityEnergyAttNaN");
        mixins.add("dbc.MixinEntityEnergyAttLifecycle");
        withCustomNpcs("dbc.MixinEntityEnergyAttBarrier");
        mixins.add("dbc.IEntityEnergyAttAccessor");
        mixins.add("dbc.MixinJGPlayerMP");
        mixins.add("dbc.MixinJRMCoreComTickH");
        mixins.add("dbc.MixinFormSize");
        mixins.add("dbc.MixinArcoPowerPoints");
        mixins.add("dbc.MixinFormDamage");
        mixins.add("dbc.MixinJRMCoreComTickHErrors");
        withCustomNpcs("dbc.MixinJRMCoreEH");
        withCustomNpcs("dbc.MixinJRMCoreH");
        mixins.add("dbc.MixinJRMCoreHFixes");
        mixins.add("dbc.MixinJRMCoreHConfigToClient");
        withCustomNpcs("dbc.MixinJRMCoreHDBC");
        mixins.add("dbc.MixinJGConfigUltraInstinct");
        mixins.add("dbc.MixinJRMCorePacHanC");
        mixins.add("dbc.MixinJRMCorePacHanS");
        withCustomNpcs("dbc.MixinJRMCorePacHanSToggle");

        mixins.add("dbc.MixinItemSenzu");

        withCustomNpcs("npc.MixinDBCAddon");
        withCustomNpcs("npc.MixinDBCDisplay");
        withCustomNpcs("npc.MixinEntityNPCInterface");
        withCustomNpcs("npc.MixinResistances");

        // Prevent crashes from recursive biome decoration in DBC worlds
        mixins.add("dbc.MixinBiomeDecoratorDBC");

        withCustomNpcs("EDE.MixinEDEFix");

        return mixins;
    }

    /** For a mixin in {@code main}. */
    private void withCustomNpcs(String mixin) {
        if (customNpcs)
            mixins.add(mixin);
    }

    /** For what a mixin in {@code main} does with CustomNPC+. */
    private void withoutCustomNpcs(String mixin) {
        if (!customNpcs)
            mixins.add(mixin);
    }
}
