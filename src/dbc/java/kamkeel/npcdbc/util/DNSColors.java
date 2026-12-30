package kamkeel.npcdbc.util;

import JinRyuu.JRMCore.JRMCoreH;

import java.util.Locale;

/** A player's own colors, as written in their DNS. */
public final class DNSColors {
    private static final int OOZARU_BROWN = 0x632700;
    private static final int SSJ4_RED = 0xDA152C;

    private DNSColors() {
    }

    /** -1 for a name that is no color of the DNS. */
    public static int of(String type, String dns, int skinType) {
        switch (type.toLowerCase(Locale.ROOT)) {
            case "hair":
                return JRMCoreH.dnsHairC(dns);
            case "eye":
                return JRMCoreH.dnsEyeC1(dns);
            case "bodycm":
                return JRMCoreH.dnsBodyCM(dns);
            case "bodyc1":
                return JRMCoreH.dnsBodyC1(dns);
            case "bodyc2":
                return JRMCoreH.dnsBodyC2(dns);
            case "bodyc3":
                return JRMCoreH.dnsBodyC3(dns);
            case "fur":
                // Anything but oozaru brown means a half saiyan's own hair and fur color.
                int fur = skinType == 1 ? JRMCoreH.dnsBodyC1(dns) : JRMCoreH.dnsBodyC1_0(dns);
                return fur != OOZARU_BROWN ? fur : SSJ4_RED;
        }
        return -1;
    }
}
