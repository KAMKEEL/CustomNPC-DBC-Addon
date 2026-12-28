package kamkeel.npcdbc.fixtures.crystal;

import com.crystalgraphics.net.object.CgNetCommand;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.Presentation;
import com.crystalgui.application.session.AppSession;
import com.crystalgui.application.state.StateKey;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * The trial screen's application: its state, what a client may ask, and the server's half.
 */
public final class FormKeysApp {
    static final String REFUSED = "npcdbc.fixture.refused";
    static final int MAX_LARGE = 200000;

    static final CgNetCommand<Void> SAVE = CgNetCommand.of("save");
    static final CgNetCommand<String> LARGE = CgNetCommand.of("large", CgCodecs.STRING).maxBytes(MAX_LARGE);
    static final CgNetCommand<Void> TRAVEL = CgNetCommand.of("travel");
    static final CgNetCommand<Void> KICK = CgNetCommand.of("kick");

    static final CgNetType<FormKeysModel> TYPE = CgNetType.define("npcdbc:fixture_form_keys", FormKeysModel.CODEC)
        .commands(SAVE, LARGE, TRAVEL, KICK).comparesOnTouch().build();
    static final StateKey<FormKeysModel> STATE = StateKey.of(TYPE);

    public static final ApplicationKind KIND = ApplicationKind.define("npcdbc:fixture_form_keys").title("Form keys")
        .state(STATE)
        .presents(Presentation.SCREEN)
        .screen(screen -> screen.gameScale().destroyOnClose())
        .content(app -> new FormKeysPage(app))
        .server(FormKeysApp::serve)
        .build();

    /**
     * Counted by the server.
     */
    public static final AtomicInteger OPEN_SESSIONS = new AtomicInteger();

    private FormKeysApp() {
    }

    private static void serve(ApplicationKind kind) {
        kind.onAsk(ask -> {
            if (ask.route().equals("refuse")) {
                ask.refuse(REFUSED);
                return;
            }
            AppSession session = ask.open().on(STATE, FormKeysModel.ofServer()).show();
            if (!session.isOpen())
                return;
            OPEN_SESSIONS.incrementAndGet();
            session.onClosed(reason -> OPEN_SESSIONS.decrementAndGet());
        });
        TYPE.afterEdit((model, peer) -> {
            model.limitName();
            TYPE.touch(model);
        });
        TYPE.onCommand(SAVE, (model, peer, nothing) -> {
            model.save();
            TYPE.touch(model);
        });
        TYPE.onCommand(LARGE, (model, peer, text) -> {
            model.answer = "large " + text.length() + "/" + text.hashCode();
            TYPE.touch(model);
        });
        TYPE.onCommand(TRAVEL, (model, peer, nothing) -> {
            // Without a cooldown the portal sends a creative player straight back, and Minecraft closes every screen inside one.
            EntityPlayerMP player = (EntityPlayerMP) peer.player();
            player.timeUntilPortal = player.getPortalCooldown();
            player.travelToDimension(-1);
            player.setPositionAndUpdate(player.posX + 4, player.posY + 1, player.posZ + 4);
        });
        TYPE.onCommand(KICK, (model, peer, nothing) -> ((EntityPlayerMP) peer.player()).playerNetServerHandler.kickPlayerFromServer("fixture kick"));
    }
}
