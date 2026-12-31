package kamkeel.npcdbc.form;

import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;

/** What a form's ki drain is a share of: how much DBC's own form adds to strength, dexterity and willpower. */
public final class KiDrain {
    private static boolean measuring;

    private KiDrain() {
    }

    /** True inside {@link #might}, which is of the form alone. */
    public static boolean measuring() {
        return measuring;
    }

    /** {@code attributes} are the player's from {@code PlyrAttrbts}. */
    public static int might(DBCPlayerData data, int[] attributes) {
        measuring = true;
        int strength = buff(data, attributes, 0);
        int dexterity = buff(data, attributes, 1);
        int willpower = buff(data, attributes, 3);
        measuring = false;
        float might = strength * 0.4F + dexterity * 0.25F + willpower * 0.35F;
        return Math.abs((int) might);
    }

    private static int buff(DBCPlayerData data, int[] attributes, int attribute) {
        return JRMCoreH.getPlayerAttribute(data.player, attributes, attribute, data.State, 0, data.Race, data.RacialSkills,
            data.Release, data.ArcReserve, false, false, false, false, false, false, 1, null, false, "") - attributes[attribute];
    }
}
