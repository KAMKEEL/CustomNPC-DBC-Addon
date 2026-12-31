package kamkeel.npcdbc.constants.enums;

import kamkeel.npcdbc.client.render.AuraPresets;
import kamkeel.npcdbc.constants.DBCForm;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.data.IAuraData;

import java.util.ArrayList;
import java.util.List;

public enum EnumAuraTypes3D {
    None(""),
    Base("default"),
    SaiyanGod("ssgod"),
    SaiyanBlue("ssb"),
    SaiyanBlueEvo("shinka"),
    SaiyanRose("ssrose"),
    SaiyanRoseEvo("ssroseevo"),
    UltimateArco("ultimate"),
    UI("ui"),
    GoD("godofdestruction");

    private final String name;

    private EnumAuraTypes3D(String name) {
        this.name = name;
    }

    public static EnumAuraTypes3D getEnumFromName(String name) {
        for (EnumAuraTypes3D auraType : EnumAuraTypes3D.values()) {
            if (auraType.getName().equalsIgnoreCase(name)) {
                return auraType;
            }
        }
        return null;
    }

    public static List<String> getAllNames() {
        List<String> names = new ArrayList<>();
        for (EnumAuraTypes3D auraType : EnumAuraTypes3D.values()) {
            names.add(auraType.getName());
        }
        return names;
    }

    public static EnumAuraTypes3D getType(IAuraData data) {
        int race = data.getRace();
        int state = data.getState();
        boolean divine = data.isForm(DBCForm.Divine);
        boolean ui = data.isForm(DBCForm.UltraInstinct);
        boolean god = data.isForm(DBCForm.GodOfDestruction);

        if (ui)
            return UI;
        else if (god)
            return GoD;
        else if (DBCForm.isGod(race, state))
            return SaiyanGod;

        if (race == DBCRace.SAIYAN || race == DBCRace.HALFSAIYAN) {
            if (state == DBCForm.SuperSaiyanBlue)
                if (divine)
                    return SaiyanRose;
                else
                    return SaiyanBlue;
            else if (state == DBCForm.BlueEvo)
                if (divine)
                    return SaiyanRoseEvo;
                else
                    return SaiyanBlueEvo;

        }
        return Base;
    }

    public static int getManualAuraColor(EnumAuraTypes3D playerAuraTypes, boolean revampedAura) {
        if (playerAuraTypes == null)
            return -1;
        if (revampedAura) {
            if (playerAuraTypes == SaiyanGod)
                return 0xe62727;
            if (playerAuraTypes == SaiyanBlue)
                return 0x48b6fa;
            if (playerAuraTypes == SaiyanBlueEvo)
                return 0x0c02cc;
        }
        return AuraPresets.color(playerAuraTypes.name);
    }


    public static boolean isBlue(EnumAuraTypes3D type) {
        if (type == SaiyanBlue || type == SaiyanBlueEvo || type == SaiyanRose || type == SaiyanRoseEvo)
            return true;
        return false;
    }


    public String getName() {
        return this.name;
    }

}
