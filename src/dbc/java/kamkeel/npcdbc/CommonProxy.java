package kamkeel.npcdbc;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.world.World;
import org.apache.logging.log4j.Logger;

public class CommonProxy {
    public static final Logger LOGGER = NPCDBC.LOG;
    public static EntityPlayer CurrentAuraPlayer = null;

    private static EntityPlayer CurrentJRMCTickPlayer = null;
    @SideOnly(Side.CLIENT)
    private static EntityPlayer CurrentJRMCTickPlayerClient;

    public static EntityPlayer getCurrentJRMCTickPlayer() {
        if (FMLCommonHandler.instance().getEffectiveSide().isClient()) {
            return CurrentJRMCTickPlayerClient;
        } else {
            return CurrentJRMCTickPlayer;
        }
    }

    public static void setCurrentJRMCTickPlayer(EntityPlayer player) {
        if (FMLCommonHandler.instance().getEffectiveSide().isClient()) {
            CurrentJRMCTickPlayerClient = player;
        } else {
            CurrentJRMCTickPlayer = player;
        }
    }

    public static void eventsInit() {
        CustomNpcPlusDBC.customNpcs.registerEvents();
    }

    public void preInit(FMLPreInitializationEvent ev) {
        CustomNpcPlusDBC.customNpcs.setHooks();
        eventsInit();
    }

    public void init(FMLInitializationEvent ev) {
        CustomNpcPlusDBC.customNpcs.registerScriptApi();
    }

    public void postInit(FMLPostInitializationEvent ev) {
    }

    public EntityPlayer getPlayerEntity(MessageContext ctx) {
        return ctx.getServerHandler().playerEntity;
    }

    public EntityPlayer getClientPlayer() {
        return null;
    }

    public World getClientWorld() {
        return null;
    }

    public void registerItem(Item item) {
    }

    public int getNewRenderId() {
        return -1;
    }

    public boolean isRenderingGUI() {
        return false;
    }
}
