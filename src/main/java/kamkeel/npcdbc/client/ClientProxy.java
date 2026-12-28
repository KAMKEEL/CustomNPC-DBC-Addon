package kamkeel.npcdbc.client;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import kamkeel.npcdbc.client.render.AuraRenderer;
import kamkeel.npcdbc.client.render.PotaraItemRenderer;
import kamkeel.npcdbc.client.render.RenderEventHandler;
import kamkeel.npcdbc.data.ability.DBCAbilityFieldProvider;
import kamkeel.npcdbc.entity.EntityAura;
import kamkeel.npcdbc.items.ModItems;
import kamkeel.npcs.controllers.AbilityController;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;
import noppes.npcs.CustomNpcs;
import noppes.npcs.entity.EntityCustomNpc;

import java.util.Collection;

public class ClientProxy extends DBCClientProxy {
    public static int lastRendererGUIPlayerID = -1;
    public static EntityCustomNpc currentlyDrawnNPC = null;

    public static void eventsInit() {
        FMLCommonHandler.instance().bus().register(new ClientEventHandler());
        MinecraftForge.EVENT_BUS.register(new ClientEventHandler());

        FMLCommonHandler.instance().bus().register(new RenderEventHandler());
        MinecraftForge.EVENT_BUS.register(new RenderEventHandler());
    }

    @Override
    public void preInit(FMLPreInitializationEvent ev) {
        super.preInit(ev);
        ClientHooks.set();
        CustomNpcs.addClassesToClientClassFilter(filter -> {
            filter.addRegexes("kamkeel\\.npcdbc\\.api\\..*");
        });
    }

    @Override
    protected void registerEvents() {
        eventsInit();
    }

    @Override
    protected void registerRenderers() {
        // Register DBC ability field providers for GUI tab injection
        AbilityController.Instance.registerFieldProvider(new DBCAbilityFieldProvider());
        RenderingRegistry.registerEntityRenderingHandler(EntityAura.class, new AuraRenderer());
        MinecraftForgeClient.registerItemRenderer(ModItems.Potaras, new PotaraItemRenderer());
    }

    @Override
    public void postInit(FMLPostInitializationEvent ev) {
        super.postInit(ev);
        //  ModernModels.loadModels();

        Collection renderManager = RenderManager.instance.entityRenderMap.values();
        for (Object o : renderManager) {
            if (o instanceof RendererLivingEntity) {
                ModelBase mainModel = ((RendererLivingEntity) o).mainModel;
                CNPCAnimationHelper.setOriginalValues(mainModel);
            }
        }
    }

    public static float getTimeSinceStart() {
        return ClientConstants.getTimeSinceStart();
    }

    public static boolean isRenderingWorld() {
        return ClientConstants.renderingWorld;
    }
}
