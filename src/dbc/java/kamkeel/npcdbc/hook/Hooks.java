package kamkeel.npcdbc.hook;

import java.util.function.BiConsumer;
import net.minecraft.entity.Entity;
import kamkeel.npcdbc.combat.InstantTransmission;
import kamkeel.npcdbc.client.gui.dbc.RecordStatSheetForm;
import kamkeel.npcdbc.client.gui.dbc.StatSheetForms;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.data.dbcdata.DBCPlayerData;
import kamkeel.npcdbc.core.form.FormSizing;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.client.render.DrawnForm;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Every hook, with what happens without CustomNPC+. A permission hook must refuse then. */
public final class Hooks {
    private static final List<Hook<?>> ALL = new ArrayList<>();

    public static final Hook<ServerValues> SERVER_VALUES = add("SERVER_VALUES", true, new ServerValues.Stored());

    public static final Hook<ModelAnimator> MODEL_ANIMATOR = add("MODEL_ANIMATOR", true, ModelAnimator.NONE);
    /** Whether something else than the held item is drawn in first person. */
    public static final Hook<Predicate<EntityPlayer>> HIDES_HELD_ITEM = add("HIDES_HELD_ITEM", true, player -> false);

    /** Whether a player may use the REQUEST channel at all. */
    public static final Hook<Predicate<EntityPlayer>> MAY_REQUEST = add("MAY_REQUEST", false, player -> false);

    /** Whether a player may create, change or delete this kind of content. */
    public static final Hook<BiPredicate<EntityPlayer, ContentKind>> MAY_EDIT = add("MAY_EDIT", false, (player, kind) -> false);

    /** Who manages profile slots; DBC only keeps their data. */
    public static final Hook<ProfileControl> PROFILES = add("PROFILES", false, ProfileControl.NONE);

    /** With CustomNPC+ always the player's one {@code DBCData}. */
    public static final Hook<Function<EntityPlayer, DBCPlayerData>> PLAYER_DATA = add("PLAYER_DATA", false, DBCPlayerData::withoutCustomNpcs);

    /** How the custom form a player is in sizes them, on both sides; null if they are in none. */
    public static final Hook<Function<EntityPlayer, FormSizing>> FORM_SIZING = add("FORM_SIZING", false, PlayerForms::sizing);

    public static final Hook<PlayerEvents> PLAYER_EVENTS = add("PLAYER_EVENTS", false, PlayerEvents.NONE);

    /** Asked every time, because other code may replace {@code DBCEffectController.Instance}. */
    public static final Hook<Supplier<PlayerEffects>> PLAYER_EFFECTS = add("PLAYER_EFFECTS", false, () -> PlayerEffects.NONE);

    /** Attributes of a player's items. They depend on the form, so call this when it changed. */
    public static final Hook<Consumer<EntityPlayer>> RECALCULATE_ATTRIBUTES = add("RECALCULATE_ATTRIBUTES", false, player -> {
    });

    /** What else raises an attribute of a player in a record form, with its value without a form. */
    public static final Hook<FormBonuses> FORM_BONUSES = add("FORM_BONUSES", false,
        (player, attribute, base, value) -> Math.max(1, value));

    public static final Hook<DbcCalculation> CALCULATION = add("CALCULATION", false, DbcCalculation.PLAIN);

    /** Seconds a player stays knocked out by an NPC, if the NPC sets its own time. */
    public static final Hook<Function<DamageSource, OptionalInt>> NPC_KNOCKOUT_TIME = add("NPC_KNOCKOUT_TIME", false, source -> OptionalInt.empty());

    /** Whether the server charges ki and lowers the defence of a charging player instead of DBC. */
    public static final Hook<Boolean> OWN_COMBAT = add("OWN_COMBAT", false, false);

    /** What the form a player is in does to power points, or null; record forms until CustomNPC+ adds the old ones. */
    public static final Hook<Function<EntityPlayer, PowerPointForm>> POWER_POINTS = add("POWER_POINTS", false, PlayerForms::powerPoints);

    /** The negation in percent to take off the damage DBC works out itself. CustomNPC+ works out its own. */
    public static final Hook<Function<EntityPlayer, Float>> DBC_DAMAGE_NEGATION = add("DBC_DAMAGE_NEGATION", false, PlayerForms::damageNegation);

    /** The chance in percent to lose the tail when hit on it, or null where DBC decides. */
    public static final Hook<Function<EntityPlayer, Float>> TAIL_CUT = add("TAIL_CUT", false, PlayerForms::tailCutChance);

    /** What a form that destroys multiplies its ki attacks by, or null if it isn't one. */
    public static final Hook<Function<EntityPlayer, Float>> DESTROYER = add("DESTROYER", false, PlayerForms::destroyer);

    /** What a player leaves before a dodge moves them. */
    public static final Hook<Consumer<EntityPlayer>> BEFORE_TELEPORT = add("BEFORE_TELEPORT", false, player -> {
    });

    /** Turns an entity that dodged; CustomNPC+ turns its NPCs' heads too. */
    public static final Hook<BiConsumer<Entity, Float>> TURN = add("TURN", false, InstantTransmission::turn);

    public static final Hook<KaiokenDrain> KAIOKEN_DRAIN = add("KAIOKEN_DRAIN", false, KaiokenDrain.DBC);

    public static final Hook<ItemUse> ITEM_USE = add("ITEM_USE", false, ItemUse.REFUSED);

    public static final Hook<UltraInstinctNames> ULTRA_INSTINCT_NAMES = add("ULTRA_INSTINCT_NAMES", false, new UltraInstinctNames.Stored());

    /** The custom form to draw a player in, or null. */
    public static final Hook<Function<EntityPlayer, DrawnForm>> DRAWN_FORM = add("DRAWN_FORM", true, DrawnForm::selected);

    /** The forms the stat sheet shows; record forms until CustomNPC+ adds the old ones. */
    public static final Hook<Function<EntityPlayer, StatSheetForms>> STAT_SHEET_FORMS = add("STAT_SHEET_FORMS", true, RecordStatSheetForm::of);

    private Hooks() {
    }

    private static <T> Hook<T> add(String name, boolean clientOnly, T fallback) {
        Hook<T> hook = new Hook<>(name, clientOnly, fallback);
        ALL.add(hook);
        return hook;
    }

    /** With CustomNPC+ a missing hook is a bug that would only show as something quietly not working. */
    public static void requireAll(boolean client) {
        String missing = ALL.stream().filter(hook -> !hook.isSet() && (client || !hook.clientOnly)).map(hook -> hook.name).collect(Collectors.joining(", "));
        if (!missing.isEmpty())
            throw new IllegalStateException("Hooks not set: " + missing);
    }
}
