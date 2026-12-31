package kamkeel.npcdbc.client;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import kamkeel.npcdbc.CommonProxy;
import kamkeel.npcdbc.client.render.OutlinePass;
import kamkeel.npcdbc.client.render.PlayerOverlays;
import kamkeel.npcdbc.client.render.PotaraItemRenderer;
import kamkeel.npcdbc.client.shader.PostProcessing;
import kamkeel.npcdbc.client.shader.ShaderHelper;
import kamkeel.npcdbc.items.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.world.World;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;

import java.lang.reflect.Field;
import java.time.Instant;

/** The client without CustomNPC+. */
public class DBCClientProxy extends CommonProxy {
    @Override
    public void preInit(FMLPreInitializationEvent ev) {
        super.preInit(ev);
        forceStencilEnable();
    }

    @Override
    public void init(FMLInitializationEvent ev) {
        super.init(ev);
        registerEvents();
        registerRenderers();
        MinecraftForgeClient.registerItemRenderer(ModItems.Potaras, new PotaraItemRenderer());
        ShaderHelper.loadShaders(false);
        ClientConstants.startTime = Instant.now();
    }

    @Override
    public void postInit(FMLPostInitializationEvent ev) {
        PostProcessing.init(Minecraft.getMinecraft().displayWidth, Minecraft.getMinecraft().displayHeight);
    }

    protected void registerEvents() {
        FMLCommonHandler.instance().bus().register(new DBCClientEvents());
        KeyHandler.registerKeys();
        MinecraftForge.EVENT_BUS.register(new OutlinePass());
        PlayerOverlays.watchResources();
    }

    protected void registerRenderers() {
    }

    @Override
    public EntityPlayer getPlayerEntity(MessageContext ctx) {
        return (ctx.side.isClient() ? Minecraft.getMinecraft().thePlayer : super.getPlayerEntity(ctx));
    }

    @Override
    public EntityPlayer getClientPlayer() {
        return Minecraft.getMinecraft().thePlayer;
    }

    @Override
    public World getClientWorld() {
        return Minecraft.getMinecraft().theWorld;
    }

    @Override
    public int getNewRenderId() {
        return RenderingRegistry.getNextAvailableRenderId();
    }

    @Override
    public void registerItem(Item item) {
    }

    @Override
    public boolean isRenderingGUI() {
        return ClientConstants.renderingGUI;
    }

    private void forceStencilEnable() {
        try {
            System.setProperty("forge.forceDisplayStencil", "true");
            Field field = ForgeHooksClient.class.getDeclaredField("stencilBits");
            field.setAccessible(true);
            field.setInt(ForgeHooksClient.class, 8);
        } catch (Exception e) {
            LOGGER.error("Failed setting stencil bits to 8: " + e.getMessage());
        }
    }
}
