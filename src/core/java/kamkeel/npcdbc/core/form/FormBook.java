package kamkeel.npcdbc.core.form;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.Resolver;
import kamkeel.npcdbc.core.record.SelectableBook;
import kamkeel.npcdbc.core.record.Value;

import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Which form records a player has, has selected and is transformed into, with 1.2.1's rules for transforming. The
 * slot {@code form} is what the player would transform into next; {@link #ACTIVE} is what they are in now. Methods
 * that change anything change the {@link PlayerRecords} they are given, which the caller saves.
 */
public final class FormBook {
    public static final SelectableBook.Shelf<RecordForm> SHELF =
        new SelectableBook.Shelf<>(ContentKind.FORM, "form", RecordForm.TYPE);
    public static final String ACTIVE = "activeForm";
    /** The form a custom stack came from. A slot, because the stacked form needn't be one the player has. */
    public static final String STACKED_FROM = "stackedFrom";
    public static final int WHEEL_SLOTS = 6;
    private static final String WHEEL = PlayerRecords.PRIVATE + "formWheel";

    private static final int SAIYAN = 1, HALF_SAIYAN = 2, ALL_SAIYANS = 12;

    /** What 1.2.1 reads of a player to decide whether a form may be taken. {@code healthPercent} is current body. */
    public record Body(int race, int state, float healthPercent, int release, int ki, int pain, boolean spectator,
                       boolean kaioken, boolean ui, boolean mystic, boolean god, boolean tailless) {
    }

    /** Why a form can't be taken. */
    public enum Refusal {
        NOT_OWNED, ALREADY_ACTIVE, WRONG_RACE, SPECTATOR, NO_ENERGY, TOO_HEALTHY, IN_PAIN, STATE_DOES_NOT_STACK,
        WRONG_STATE, WRONG_PREVIOUS_FORM, NO_TAIL
    }

    /** Either a refusal, or the form taken, which a custom stack can make another than the one asked for. */
    public record Ascent(Refusal refusal, RecordForm form) {
    }

    /**
     * @param left          the form that was left
     * @param intoPrevious  the player has the form that the left one follows, whatever it is left for
     * @param requiredState the DBC state to set, or {@link RecordForm#NO_STATE} to leave it
     */
    public record Descended(FormTransitions.Descent descent, RecordForm left, RecordForm into, boolean intoPrevious,
                            int requiredState) {
    }

    private final Resolver resolver;

    public FormBook(Resolver resolver) {
        this.resolver = resolver;
    }

    /** Null if there is no such form, or it is disabled. */
    public RecordForm form(RecordId id) {
        return id == null ? null : SelectableBook.read(SHELF, resolver, id);
    }

    /** The form the player is in, or null. */
    public RecordForm active(PlayerRecords player) {
        return form(player.selected(ACTIVE));
    }

    /** The form chosen to transform into, or null. */
    public RecordForm selected(PlayerRecords player) {
        return form(player.selected(SHELF.slot()));
    }

    /**
     * What holding the ascend key works towards: the selected form, or once in it, or in a form that follows it, the
     * one after the form the player is in. Null if there is none.
     */
    public RecordForm target(PlayerRecords player) {
        RecordForm selected = selected(player);
        RecordForm current = active(player);
        if (selected == null || current == null || !leadsTo(selected, current))
            return selected;
        return form(current.links().next());
    }

    /** Whether {@code to} is {@code from} or follows it, and {@code from} has forms after it. */
    private boolean leadsTo(RecordForm from, RecordForm to) {
        Set<RecordId> seen = new HashSet<>();
        for (RecordForm form = from; form != null && form.links().next() != null && seen.add(form.id());
             form = form(form.links().next()))
            if (form.id().equals(to.id()) || form.links().next().equals(to.id()))
                return true;
        return false;
    }

    /** The DBC form chosen to transform into, or -1. It takes the place of a selected record, as in 1.2.1. */
    public static int selectedDbc(PlayerRecords player) {
        return player.dbcForm(SHELF.slot());
    }

    public static void selectDbc(PlayerRecords player, int form) {
        player.selectDbcForm(SHELF.slot(), form);
    }

    /** The record in a slot of the player's Form Wheel, or null. */
    public static RecordId wheel(PlayerRecords player, int slot) {
        return player.selected(WHEEL + slot);
    }

    /** Puts a record in a slot of the Form Wheel, whether or not the player has it. */
    public static void putWheel(PlayerRecords player, int slot, RecordId form) {
        if (slot >= 0 && slot < WHEEL_SLOTS)
            player.select(WHEEL + slot, form);
    }

    /** The DBC form in a slot of the player's Form Wheel, or -1. */
    public static int wheelDbc(PlayerRecords player, int slot) {
        return player.dbcForm(WHEEL + slot);
    }

    /** As {@link PlayerRecords#selectDbcForm}. */
    public static void setWheelDbc(PlayerRecords player, int slot, int form) {
        if (slot >= 0 && slot < WHEEL_SLOTS)
            player.selectDbcForm(WHEEL + slot, form);
    }

    /**
     * Fills the whole wheel with records; a null entry takes the record out of its slot and leaves a DBC form there,
     * which a client may not know of. False, changing nothing, if there are not {@link #WHEEL_SLOTS} entries or the
     * player lacks one of the records.
     */
    public static boolean setWheel(PlayerRecords player, List<RecordId> slots) {
        if (slots.size() != WHEEL_SLOTS)
            return false;
        for (RecordId id : slots)
            if (id != null && !player.owns(id))
                return false;
        for (int i = 0; i < WHEEL_SLOTS; i++)
            if (slots.get(i) != null || wheel(player, i) != null)
                player.select(WHEEL + i, slots.get(i));
        return true;
    }

    /** As 1.2.1's character reset: every slot of the wheel. */
    public static void clearWheel(PlayerRecords player) {
        for (int i = 0; i < WHEEL_SLOTS; i++)
            player.select(WHEEL + i, null);
    }

    /** Kept whether or not the player has the form. */
    public static float level(PlayerRecords player, RecordId form) {
        Value level = player.progress(form, RecordForm.LEVEL);
        return level != null && level.data() instanceof Number number ? number.floatValue() : 0;
    }

    public static void setLevel(PlayerRecords player, RecordForm form, float level) {
        if (!Float.isNaN(level))
            player.setProgress(form.id(), RecordForm.LEVEL,
                Value.constant(FormMasteryRules.clampLevel(level, form.mastery().maxLevel())));
    }

    /** The colour the player gave this part of a form, or empty. */
    public static OptionalInt color(PlayerRecords player, RecordId form, FormColor part) {
        Value color = player.progress(form, part.value);
        return color != null && color.data() instanceof Number number
            ? OptionalInt.of(number.intValue()) : OptionalInt.empty();
    }

    /** A negative colour, 1.2.1's -1 for none, removes the player's own. */
    public static void setColor(PlayerRecords player, RecordId form, FormColor part, int rgb) {
        player.setProgress(form, part.value, rgb < 0 ? null : Value.color(rgb));
    }

    /** Gives {@code to} the colours {@code from} has of this form. */
    public static void copyColors(PlayerRecords from, PlayerRecords to, RecordId form) {
        for (FormColor part : FormColor.values())
            color(from, form, part).ifPresent(rgb -> setColor(to, form, part, rgb));
    }

    public static void clearColors(PlayerRecords player, RecordId form) {
        for (FormColor part : FormColor.values())
            player.setProgress(form, part.value, null);
    }

    /**
     * Gives {@code form} and the form its mastery is linked to for this race the higher of their two levels, as 1.2.1
     * does, whether or not the player has the other one. Null if nothing changed, else the form that was raised.
     */
    public RecordForm link(PlayerRecords player, RecordForm form, int race) {
        RecordForm.MasteryLink link = masteryLink(form, race);
        RecordForm other = link == null ? null : form(link.form());
        if (other == null || !player.owns(form.id()))
            return null;
        float own = level(player, form.id()), linked = level(player, other.id());
        RecordForm lower = own < linked ? form : other;
        float before = level(player, lower.id());
        if (Math.max(own, linked) <= before)
            return null;
        setLevel(player, lower, Math.max(own, linked));
        return level(player, lower.id()) != before ? lower : null;
    }

    /** Null for a race DBC doesn't have. */
    public static RecordForm.MasteryLink masteryLink(RecordForm form, int race) {
        return race >= 0 && race < RecordForm.RACES ? form.mastery().links().get(race) : null;
    }

    /**
     * The form whose numbers count while {@code form} is active: its fusion form while fused, then its divine,
     * legendary or majin form under that status.
     */
    public RecordForm effective(RecordForm form, boolean fused, boolean divine, boolean legendary, boolean majin) {
        RecordForm fusion = fused ? form(form.links().fusion()) : null;
        if (fusion != null)
            form = fusion;
        RecordForm status = divine ? form(form.links().divine()) : null;
        if (status == null && legendary)
            status = form(form.links().legendary());
        if (status == null && majin)
            status = form(form.links().majin());
        return status != null ? status : form;
    }

    /**
     * Transforms, or says why not.
     *
     * @param counting       the form that counts now, see {@link #effective}; its custom stacks apply
     * @param partner        while fused, the other player's records, whose mastery is added; else null
     * @param instantAllowed the server's setting for transforming from anywhere with enough mastery
     */
    public Ascent ascend(PlayerRecords player, RecordForm selected, RecordForm counting, Body body,
                         PlayerRecords partner, boolean instantAllowed) {
        RecordId current = active(player) == null ? null : player.selected(ACTIVE);
        if (!player.owns(selected.id()))
            return refuse(Refusal.NOT_OWNED);
        if (selected.id().equals(current) || counting != null && selected.id().equals(counting.id()))
            return refuse(Refusal.ALREADY_ACTIVE);

        // As in 1.2.1: the form asked for has to be allowed, and of a custom stack's form only where it is from
        Refusal refusal = bodyRefusal(player, selected, body, partner);
        if (refusal == null)
            refusal = originRefusal(player, selected, body, partner, instantAllowed, current);
        RecordForm form = selected;
        if (refusal == null && counting != null && counting.links().customStackable()) {
            RecordForm stacked = form(FormTransitions.stacked(counting.links().stacks(), selected.id()));
            if (stacked != null) {
                form = stacked;
                refusal = originRefusal(player, form, body, partner, instantAllowed, current);
            }
        }
        if (refusal != null)
            return refuse(refusal);

        player.select(ACTIVE, form.id());
        player.select(STACKED_FROM, form != selected ? current : null);
        return new Ascent(null, form);
    }

    private static Ascent refuse(Refusal refusal) {
        return new Ascent(refusal, null);
    }

    private static float level(PlayerRecords player, PlayerRecords partner, RecordId form) {
        return level(player, form) + (partner == null ? 0 : level(partner, form));
    }

    private static Refusal bodyRefusal(PlayerRecords player, RecordForm form, Body body, PlayerRecords partner) {
        if (!eligible(form.race(), body.race()))
            return Refusal.WRONG_RACE;
        if (body.tailless() && form.appearance().needsTail())
            return Refusal.NO_TAIL;
        if (body.spectator())
            return Refusal.SPECTATOR;
        if (body.release() <= 0 || body.ki() <= 0)
            return Refusal.NO_ENERGY;
        if (body.healthPercent() > healthLimit(form, level(player, partner, form.id())))
            return Refusal.TOO_HEALTHY;
        if (FormUpkeep.hasHeat(form.mastery().maxHeat()) && body.pain() > 0)
            return Refusal.IN_PAIN;
        return doesNotStack(form.stacking(), body) ? Refusal.STATE_DOES_NOT_STACK : null;
    }

    /** The most health in percent with which the form can be taken; above 100 without a requirement. */
    public static float healthLimit(RecordForm form, float level) {
        RecordForm.Scaled health = form.mastery().healthRequirement();
        return health.value() >= 100 || health.value() <= 0 ? 150 : health.value() * health.scaling().at(level);
    }

    private static Refusal originRefusal(PlayerRecords player, RecordForm form, Body body, PlayerRecords partner,
                                         boolean instantAllowed, RecordId current) {
        boolean instant = instantAllowed && FormMasteryRules.canInstantTransform(level(player, partner, form.id()),
            form.mastery().instantUnlockLevel());
        int requiredState = requiredState(form, body.race());
        if (FormTransitions.mayAscend(instant, requiredState, body.state(), form.links().fromPreviousOnly(),
            form.links().previous(), current))
            return null;
        return requiredState != RecordForm.NO_STATE ? Refusal.WRONG_STATE : Refusal.WRONG_PREVIOUS_FORM;
    }

    private static int requiredState(RecordForm form, int race) {
        return race >= 0 && race < RecordForm.RACES ? form.links().requiredState().get(race) : RecordForm.NO_STATE;
    }

    /** Leaves every form without the rules of a descend. */
    public void drop(PlayerRecords player) {
        player.select(STACKED_FROM, null);
        player.select(ACTIVE, null);
    }

    public static boolean eligible(int formRace, int race) {
        if (formRace == ALL_SAIYANS)
            return race == SAIYAN || race == HALF_SAIYAN;
        return formRace == -1 || formRace == race;
    }

    /** Whether one of the DBC states the player has on can't be kept with the form. */
    private static boolean doesNotStack(RecordForm.Stacking stacking, Body body) {
        return body.kaioken() && !stacking.kaioken() || body.ui() && !stacking.ui() || body.mystic() && !stacking.mystic()
            || body.god() && !stacking.god();
    }

    /**
     * Leaves the active form. Null if the player is in none.
     *
     * @param full     leave every form
     * @param timedOut the form's timer ran out
     */
    public Descended descend(PlayerRecords player, int race, boolean full, boolean timedOut) {
        RecordForm form = active(player);
        if (form == null)
            return null;
        int requiredState = requiredState(form, race);
        RecordForm stackedFrom = form(player.selected(STACKED_FROM));
        RecordForm previous = form(form.links().previous());
        boolean intoPrevious = previous != null && player.owns(previous.id());

        FormTransitions.Descent descent = FormTransitions.descent(full, requiredState != RecordForm.NO_STATE,
            stackedFrom != null, intoPrevious, timedOut);
        RecordForm into = switch (descent) {
            case STACKED_FROM -> stackedFrom;
            case PREVIOUS -> previous;
            case TIMED_OUT -> form;
            default -> null;
        };
        player.select(STACKED_FROM, null);
        player.select(ACTIVE, into == null ? null : into.id());
        return new Descended(descent, form, into, intoPrevious,
            descent == FormTransitions.Descent.REQUIRED_STATE ? requiredState : RecordForm.NO_STATE);
    }
}
