package kamkeel.npcdbc.hook;

/** What the form a player is in does to Arcosian power points. {@code costMulti} is what mastery makes of the cost. */
public record PowerPointForm(boolean enabled, int cost, int growth, boolean vanillaStackable, float costMulti) {
}
