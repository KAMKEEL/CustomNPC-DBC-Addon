package kamkeel.npcdbc.constants.enums;

public enum EnumDBCClasses {
    MARTIAL_ARTIST, SPIRITUALIST, WARRIOR;

    @Override
    public String toString() {
        return switch (this) {
            case MARTIAL_ARTIST -> "condition.class.martial_artist";
            case SPIRITUALIST -> "condition.class.spiritualist";
            case WARRIOR -> "condition.class.warrior";
            default -> name();
        };
    }

    public static EnumDBCClasses fromOrdinal(int ordinal) {
        EnumDBCClasses[] values = values();
        return (ordinal >= 0 && ordinal < values.length) ? values[ordinal] : MARTIAL_ARTIST;
    }
}
