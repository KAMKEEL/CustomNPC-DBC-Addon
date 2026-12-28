package kamkeel.npcdbc.fixtures.crystal;

import com.crystalgui.CrystalGuiPlugin;

/**
 * Found through META-INF/services on the client and on a dedicated server.
 */
public class FixturePlugin implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(FormKeysApp.KIND);
    }
}
