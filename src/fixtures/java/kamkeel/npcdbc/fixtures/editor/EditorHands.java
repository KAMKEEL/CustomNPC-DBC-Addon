package kamkeel.npcdbc.fixtures.editor;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.client.ClientCommandHandler;

/**
 * For a person: opens the trial once the world is up, and again on {@code /editor}.
 */
public class EditorHands {
    private int ticks = 60;

    public EditorHands() {
        ClientCommandHandler.instance.registerCommand(new CommandBase() {
            @Override
            public String getCommandName() {
                return "editor";
            }

            @Override
            public String getCommandUsage(ICommandSender sender) {
                return "/editor";
            }

            @Override
            public int getRequiredPermissionLevel() {
                return 0;
            }

            @Override
            public void processCommand(ICommandSender sender, String[] args) {
                // The chat closes after its command, and would take the screen with it.
                ticks = 2;
            }
        });
        FMLCommonHandler.instance().bus().register(this);
    }

    @SubscribeEvent
    public void clientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.END || ticks == 0 || mc.thePlayer == null || --ticks > 0)
            return;
        // DBC's own menu may be up shortly after joining.
        mc.displayGuiScreen(null);
        mc.thePlayer.addChatMessage(new ChatComponentText("Editor trial: /editor opens it again."));
        EditorTrial.open();
    }
}
