package kamkeel.npcdbc.client;

import JinRyuu.JRMCore.JRMCoreH;

import java.util.function.IntUnaryOperator;

/** How a form colours the lines of DBC's status screen, for old and record forms. */
public final class StatusScreenText {
    private StatusScreenText() {
    }

    public static boolean isAttribute(String line) {
        return (line.contains("STR:") || line.contains("DEX:") || line.contains("WIL:")) && line.contains("§");
    }

    public static boolean isStatistic(String line) {
        return line.contains(JRMCoreH.trl("jrmc", "mleDB") + ":") || line.contains(JRMCoreH.trl("jrmc", "DefDB") + ":")
            || line.contains(JRMCoreH.trl("jrmc", "Passive") + ":")
            || line.contains(JRMCoreH.trl("jrmc", "EnPwDB") + ":") && line.contains("§");
    }

    /** The line with its first color other than dark gray replaced. */
    public static String recolor(String line, String color) {
        int first = 0;
        for (int i = 0; i < line.length(); i++) {
            if (line.charAt(i) == '§' && !line.substring(i, i + 2).equals("§8")) {
                first = i;
                break;
            }
        }
        return line.replace(line.substring(first, first + 2), color);
    }

    /**
     * The tooltip of STR, DEX or WIL in the form's color.
     *
     * @param modified the attribute as it is now, asked only where DBC's tooltip doesn't say
     */
    public static String attributeTooltip(String line, String tooltip, String color, IntUnaryOperator modified) {
        if (tooltip.contains(JRMCoreH.trl("jrmc", "Modified")))
            return recolor(tooltip, color);
        int attribute = line.contains("DEX:") ? 1 : !line.contains("STR:") && line.contains("WIL") ? 3 : 0;
        return JRMCoreH.cldgy + JRMCoreH.trl("jrmc", "Modified") + ": " + color + modified.applyAsInt(attribute)
            + "\n" + JRMCoreH.cldgy + JRMCoreH.trl("jrmc", "Original") + ": " + JRMCoreH.cldr + JRMCoreH.PlyrAttrbts()[attribute]
            + "\n" + JRMCoreH.cldgy + tooltip;
    }

    /** The CON line, with how many times STR is what it was. */
    public static String withMultiplier(String line, float multi, String color) {
        if (line.contains("x"))
            line = line.substring(0, line.indexOf("x") - 1);
        return line + (JRMCoreH.round(multi, 1) != 1.0 ? color + " x" + JRMCoreH.round(multi, 1) : "");
    }
}
