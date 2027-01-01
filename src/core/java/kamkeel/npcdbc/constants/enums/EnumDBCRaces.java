package kamkeel.npcdbc.constants.enums;

public enum EnumDBCRaces {
    HUMAN, SAIYAN, HALFSAIYAN, NAMEKIAN, ARCOSIAN, MAJIN;

    @Override
    public String toString() {
        return switch (this) {
            case HUMAN -> "display.human";
            case SAIYAN -> "display.saiyan";
            case HALFSAIYAN -> "display.halfsaiyan";
            case NAMEKIAN -> "display.namekian";
            case ARCOSIAN -> "display.arcosian";
            case MAJIN -> "display.majin";
            default -> name();
        };
    }

    public static EnumDBCRaces fromOrdinal(int ordinal) {
        EnumDBCRaces[] values = values();
        return (ordinal >= 0 && ordinal < values.length) ? values[ordinal] : HUMAN;
    }
}
