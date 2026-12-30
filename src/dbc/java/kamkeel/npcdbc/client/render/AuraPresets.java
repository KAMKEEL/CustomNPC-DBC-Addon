package kamkeel.npcdbc.client.render;

import JinRyuu.DragonBC.common.Npcs.EntityAura2;
import kamkeel.npcdbc.CustomNpcPlusDBC;

/** What the names of aura types and sounds mean, for DBC's own aura. */
public final class AuraPresets {
    public static final String DEFAULT_SOUND = "jinryuudragonbc:DBC.aura";

    private AuraPresets() {
    }

    /** The color a 3D type has on its own, -1 if it takes the player's. */
    public static int color(String type) {
        return switch (type) {
            case "ssgod" -> 16761125;
            case "ssb" -> 2805230;
            case "shinka" -> 32767;
            case "ssrose" -> 7536661;
            case "ssroseevo" -> 14030412;
            case "ui" -> 15790320;
            case "godofdestruction" -> 12464847;
            case "ultimate" -> 16430355;
            default -> -1;
        };
    }

    /** Textures, layers and 2D look. {@code type} and {@code type2D} are the lower case names of the aura types. */
    public static void apply(EntityAura2 aura, String type, String type2D) {
        boolean has2D = !type2D.equals("none");
        switch (type) {
            case "ssgod" -> {
                aura.setAlp(0.2F);
                aura.setTex("aurai");
                aura.setTexL2("aurai2");
                aura.setColL2(16747301);
                if (has2D)
                    aura.setBol6(0);
            }
            case "ssb", "shinka" -> {
                aura.setSpd(40);
                aura.setAlp(0.5F);
                aura.setTex("aurag");
                aura.setColL3(type.equals("ssb") ? 15727354 : 12310271);
                aura.setTexL3("auragb");
                if (has2D)
                    aura.setBol6(type.equals("ssb") ? 1 : 2);
            }
            case "ssrose", "ssroseevo" -> {
                aura.setSpd(30);
                aura.setAlp(0.2F);
                aura.setTex("aurai");
                aura.setTexL2("aurai2");
                aura.setColL2(type.equals("ssrose") ? 7872713 : 8592109);
                if (has2D)
                    aura.setBol6(type.equals("ssrose") ? 3 : 5);
            }
            case "ui" -> {
                aura.setSpd(100);
                aura.setAlp(0.15F);
                aura.setTex("auras");
                aura.setCol(15790320);
                aura.setColL3(4746495);
                aura.setTexL3("auragb");
                if (has2D) {
                    aura.setBol4(true);
                    aura.setBol4a(true);
                }
            }
            case "godofdestruction" -> {
                aura.setSpd(100);
                aura.setAlp(0.2F);
                aura.setTex("aurag");
                aura.setTexL3("auragb");
                aura.setColL3(12464847);
                if (has2D)
                    aura.setBol6(6);
            }
            case "ultimate" -> {
                aura.setAlp(0.5F);
                aura.setTex("aurau");
                aura.setTexL2("aurau2");
                aura.setColL2(16776724);
                if (has2D)
                    aura.setBol6(4);
            }
            default -> {
            }
        }
        switch (type2D) {
            case "none" -> aura.setBol6(-10);
            case "ssgod" -> aura.setBol6(0);
            case "ssb" -> aura.setBol6(1);
            case "shinka" -> aura.setBol6(2);
            case "ssrose" -> aura.setBol6(3);
            case "ssroseevo" -> aura.setBol6(5);
            case "ui" -> aura.setBol4(true);
            case "mui" -> {
                aura.setBol4(true);
                aura.setBol4a(true);
            }
            case "godofdestruction" -> aura.setBol6(6);
            case "ultimate" -> aura.setBol6(4);
            // Our own, drawn as particles by main
            case "godofdestructiontoppo", "jiren", "kettle" -> aura.setBol6(-2);
            default -> {
            }
        }
    }

    /** The sound an aura with the setting {@code sound} and the 3D type {@code type} plays. Empty for none. */
    public static String sound(String sound, String type) {
        if (!sound.equalsIgnoreCase("default"))
            return sound;
        return switch (type) {
            case "" -> "";
            case "ssgod", "ultimate" -> "jinryuudragonbc:1610.aurag";
            case "ui" -> "jinryuudragonbc:DBC5.aura_ui";
            case "godofdestruction" -> "jinryuudragonbc:DBC5.aura_destroyer";
            case "ssb", "ssrose" -> "jinryuudragonbc:1610.aurab";
            case "shinka", "ssroseevo" -> CustomNpcPlusDBC.ID + ":aura.ssbeaura";
            default -> DEFAULT_SOUND;
        };
    }

    /** The sound of the Kaioken layer, null for none. */
    public static String kaiokenSound(String sound, boolean overrides) {
        if (sound.equalsIgnoreCase("nosound"))
            return null;
        if (sound.isEmpty() && !overrides)
            return "jinryuudragonbc:1610.aurabk";
        if (overrides)
            return DEFAULT_SOUND;
        return sound.length() > 3 ? sound : null;
    }
}
