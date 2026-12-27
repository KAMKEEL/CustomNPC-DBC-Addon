package kamkeel.npcdbc.fixtures.crystal;

import com.crystalgui.net.window.Networked;
import com.crystalgui.net.window.ServerScope;
import com.crystalgui.net.window.ServerWindows;
import com.crystalgui.net.window.UiType;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.ColorSelector;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

public final class FormKeysPanel extends UIElement implements Networked<FormKeysModel> {
    public static final UiType<FormKeysPanel, FormKeysModel> TYPE = UiType.of("npcdbc:fixture_form_keys", FormKeysPanel::new);

    public TextField formName;
    public TextField unlimited;
    public ColorSelector color;
    public Button travel = new Button("Travel to the Nether");
    public Button kick = new Button("Kick me");
    public Button save = new Button("Save on server");
    public UIText answer = new UIText("");

    public static void register() {
        ServerWindows.openable(TYPE, (viewer, args) -> new FormKeysModel());
    }

    /**
     * The trial has only one player.
     */
    private static EntityPlayerMP player() {
        return (EntityPlayerMP) MinecraftServer.getServer().getConfigurationManager().playerEntityList.get(0);
    }

    @Override
    public void build(FormKeysModel model) {
        addClass("form-keys");
        layout(style -> style.paddingAll(8).gapAll(4));
        model.forms.forEach((key, name) -> append(new UIText(name + "  " + key)));
        formName.setMaxLength(64);
        append(formName, color, save, answer, unlimited, travel, kick);
    }

    @Override
    public void serve(FormKeysModel model, ServerScope io) {
        io.on(formName, TextField.TEXT_CHANGED, (context, text) -> model.name = text);
        io.on(unlimited, TextField.COMMITTED, (context, text) -> model.large = text);
        io.on(color, ColorSelector.CHANGED, (context, value) -> model.color = value);
        io.on(save, Button.ACTIVATE, context -> model.saves++);
        io.on(travel, Button.ACTIVATE, context -> {
            // Without a cooldown the portal sends a creative player straight back, and Minecraft closes every screen inside one.
            EntityPlayerMP player = player();
            player.timeUntilPortal = player.getPortalCooldown();
            player.travelToDimension(-1);
            player.setPositionAndUpdate(player.posX + 4, player.posY + 1, player.posZ + 4);
        });
        io.on(kick, Button.ACTIVATE, context -> player().playerNetServerHandler.kickPlayerFromServer("fixture kick"));
        io.project(answer, model::answer, UIText::setText);
    }

    @Override
    public String title(FormKeysModel model) {
        return "Form keys";
    }
}
