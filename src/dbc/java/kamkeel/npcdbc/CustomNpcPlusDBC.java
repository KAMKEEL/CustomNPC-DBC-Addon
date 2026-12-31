package kamkeel.npcdbc;

import net.minecraftforge.common.MinecraftForge;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.form.FormUpkeepHandler;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerAboutToStartEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.network.NetworkCheckHandler;
import cpw.mods.fml.relauncher.Side;
import kamkeel.npcdbc.command.FormRecordCommand;
import kamkeel.npcdbc.command.SelectableRecordCommand;
import kamkeel.npcdbc.command.SkillCommand;
import kamkeel.npcdbc.config.ConfigDBCGeneral;
import kamkeel.npcdbc.config.LoadConfiguration;
import kamkeel.npcdbc.controllers.CapsuleController;
import kamkeel.npcdbc.core.aura.RecordAura;
import kamkeel.npcdbc.core.outline.RecordOutline;
import kamkeel.npcdbc.core.overlay.RecordOverlay;
import kamkeel.npcdbc.core.record.NumberTable;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.items.ModItems;
import kamkeel.npcdbc.network.DBCNetwork;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.storage.WorldStorage;
import net.minecraftforge.common.DimensionManager;

import java.io.File;
import java.util.Map;

@Mod(
    modid = CustomNpcPlusDBC.ID,
    name = CustomNpcPlusDBC.name,
    version = CustomNpcPlusDBC.version,
    dependencies = "after:customnpcs;required-after:jinryuujrmcore;required-after:jinryuudragonblockc;required-after:crystalgraphics@[0.0.2-dev.3ee6c33aa.2];required-after:crystalgui@[0.0.2-dev.3ee6c33aa.2];"
)
public class CustomNpcPlusDBC {

    public static final String name = "CustomNPC+ DBC Addon";
    public static final String ID = NPCDBC.ID;
    public static final String version = "1.2.1";

    public static CommonProxy proxy;
    static CustomNpcsEntry customNpcs = new CustomNpcsEntry() {
    };

    public CustomNpcPlusDBC() {
        instance = this;
        if (hasCustomNpcs())
            customNpcs = (CustomNpcsEntry) create("kamkeel.npcdbc.CustomNpcsMain");
        if (FMLCommonHandler.instance().getSide().isServer())
            proxy = new CommonProxy();
        else
            proxy = (CommonProxy) create(hasCustomNpcs() ? "kamkeel.npcdbc.client.ClientProxy" : "kamkeel.npcdbc.client.DBCClientProxy");
    }

    private static boolean hasCustomNpcs() {
        return Loader.isModLoaded("customnpcs");
    }

    /** By name: {@code main} can't be seen from here, and a server has no client classes. */
    private static Object create(String className) {
        try {
            return Class.forName(className).newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Can't start " + className, e);
        }
    }

    public static CustomNpcPlusDBC instance;
    public static String addonConfig;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent ev) {
        proxy.preInit(ev);
        addonConfig = ev.getModConfigurationDirectory() + File.separator + "CustomNpcPlus" + File.separator + "dbc" + File.separator;
        LoadConfiguration.init(addonConfig);
        ModItems.init(customNpcs.itemTab());
        FormUpkeepHandler forms = new FormUpkeepHandler();
        FMLCommonHandler.instance().bus().register(forms);
        MinecraftForge.EVENT_BUS.register(forms);
        if (hasCustomNpcs())
            Hooks.requireAll(ev.getSide().isClient());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
        CapsuleController.getInstance().load();
        customNpcs.init();
    }

    @Mod.EventHandler
    public void setAboutToStart(FMLServerAboutToStartEvent event) {
        CapsuleController.getInstance().load();
        customNpcs.loadContent();
    }

    @Mod.EventHandler
    public void setAboutToStart(FMLServerStartingEvent event) {
        customNpcs.registerProfile();
        WorldStorage.start(DimensionManager.getCurrentSaveRootDirectory(),
            NumberTable.Mode.of(ConfigDBCGeneral.CONTENT_NUMBERS), NPCDBC.LOG::error);
        event.registerServerCommand(new SkillCommand());
        event.registerServerCommand(new FormRecordCommand());
        event.registerServerCommand(new SelectableRecordCommand<>(RecordOutline.SHELF));
        event.registerServerCommand(new SelectableRecordCommand<>(RecordAura.SHELF));
        event.registerServerCommand(new SelectableRecordCommand<>(RecordOverlay.SHELF));
    }

    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        PlayerForms.flushAll();
        PlayerForms.clear();
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        WorldStorage.stop();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);

        DBCPacketHandler.Instance = new DBCPacketHandler();
        DBCNetwork.setSender(DBCPacketHandler.Instance);
        customNpcs.registerPackets();
        DBCPacketHandler.Instance.registerChannels();
    }

    @NetworkCheckHandler
    public boolean checkRemote(Map<String, String> mods, Side remote) {
        return accepts(mods, remote);
    }

    /**
     * Forge's default rule, except for a server that has DBC and not us: joining it would crash the client,
     * which reads DBC's config packet with the data we add to it.
     */
    static boolean accepts(Map<String, String> mods, Side remote) {
        String theirs = mods.get(ID);
        if (theirs != null)
            return version.equals(theirs);
        return remote == Side.SERVER && !mods.containsKey("jinryuudragonblockc");
    }

    public static Side side() {
        return FMLCommonHandler.instance().getEffectiveSide();
    }
}
