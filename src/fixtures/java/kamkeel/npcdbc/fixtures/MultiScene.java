package kamkeel.npcdbc.fixtures;

/** What the server and both clients of the two-player run agree on. */
final class MultiScene {
    /** The player who is looked at, and the one who looks. Both are also the user names the clients start with. */
    static final String SUBJECT = "FixturePlayer", VIEWER = "FixtureTwo";
    static final String FORM = "fixture_multi";
    /** The subject's own hair color, in place of the form's. */
    static final int HAIR = 0x00ffff, FORM_HAIR = 0xff8000;
    /** What the server's files are changed to before they are read again. */
    static final int EDITED_HAIR = 0x00eeff;
    static final String EDITED_NAME = "Reloaded";
    static final int OUTLINE = 0xff00ff, OVERLAY = 0xffff00, AURA = 0xff0000;

    /**
     * What the viewer counts in a screenshot: the colors above as they come out on screen, each a name, a hue in
     * degrees and how far from it still counts. Measured, as lighting and the sky behind shift them.
     */
    static final String[] COLORS = {"hair", "outline", "overlay", "aura"};
    static final int[] HUES = {200, 300, 52, 348};
    static final int[] WIDTHS = {15, 12, 10, 14};
    static final float SATURATION = 0.6f;

    private MultiScene() {
    }
}
