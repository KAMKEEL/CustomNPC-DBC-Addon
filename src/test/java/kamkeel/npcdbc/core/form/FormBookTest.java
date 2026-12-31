package kamkeel.npcdbc.core.form;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.player.PlayerCodec;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.EntryChange;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.core.record.Value;
import org.junit.Test;

import java.util.Arrays;
import java.util.OptionalInt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertNull;

public class FormBookTest {
    private final RecordStore records = new RecordStore();
    private final FormBook book = new FormBook(new InheritingResolver(records));
    private final PlayerRecords player = new PlayerRecords();

    private RecordId record(String name, Fields.Builder fields) {
        ContentRecord record = new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom(name), null,
            fields.build());
        records.put(record);
        return record.id();
    }

    private RecordForm give(String name, Fields.Builder fields) {
        RecordId id = record(name, fields);
        player.add(id);
        return book.form(id);
    }

    private static Fields.Builder form() {
        return Fields.builder();
    }

    private static FormBook.Body body(int race, int state, float health, int ki, int pain, boolean kaioken) {
        return new FormBook.Body(race, state, health, 50, ki, pain, false, kaioken, false, false, false, false);
    }

    private static final FormBook.Body READY = body(1, 0, 100, 100, 0, false);

    private FormBook.Refusal refusal(RecordForm form, FormBook.Body body) {
        return book.ascend(player, form, book.active(player), body, null, true).refusal();
    }

    @Test
    public void a121RequirementRefusesWithItsReason() {
        RecordForm form = give("strict", form()
            .set("race", Value.constant(12))
            .set("healthRequirement", Value.constant(50))
            .set("maxHeat", Value.constant(30))
            .set("kaiokenStackable", Value.constant(false))
            .set("requiredForm.1", Value.constant(3))
            .set("instantTransformationUnlockLevel", Value.constant(10)));
        RecordForm notGiven = book.form(record("other", form()));

        assertEquals(FormBook.Refusal.NOT_OWNED, refusal(notGiven, READY));
        assertEquals(FormBook.Refusal.WRONG_RACE, refusal(form, body(3, 3, 10, 100, 0, false)));
        assertEquals(FormBook.Refusal.NO_ENERGY, refusal(form, body(1, 3, 10, 0, 0, false)));
        assertEquals(FormBook.Refusal.TOO_HEALTHY, refusal(form, body(1, 3, 60, 100, 0, false)));
        assertEquals(FormBook.Refusal.IN_PAIN, refusal(form, body(1, 3, 10, 100, 5, false)));
        assertEquals(FormBook.Refusal.STATE_DOES_NOT_STACK, refusal(form, body(1, 3, 10, 100, 0, true)));
        assertEquals(FormBook.Refusal.WRONG_STATE, refusal(form, body(1, 2, 10, 100, 0, false)));
        assertNull(book.active(player));

        assertNull(refusal(form, body(2, 2, 10, 100, 0, false)));
        assertEquals(form.id(), book.active(player).id());
        assertEquals(FormBook.Refusal.ALREADY_ACTIVE, refusal(form, body(2, 2, 10, 100, 0, false)));
    }

    @Test
    public void aFollowingFormNeedsThePreviousOneUntilMastered() {
        RecordForm first = give("first", form());
        RecordForm second = give("second", form()
            .set("previous", Value.reference(first.id()))
            .set("instantTransformationUnlockLevel", Value.constant(10)));

        assertEquals(FormBook.Refusal.WRONG_PREVIOUS_FORM, refusal(second, READY));
        assertNull(refusal(first, READY));
        assertNull(refusal(second, READY));
        assertEquals(first.id(), book.descend(player, 1, false, false).into().id());
        assertNull(book.descend(player, 1, false, false).into());
        assertNull(book.descend(player, 1, false, false));

        FormBook.setLevel(player, second, 10);
        assertNull(refusal(second, READY));
        assertNull(book.descend(player, 1, true, false).into());
        assertNull(book.active(player));
    }

    @Test
    public void asIn121AFormWithoutAnUnlockLevelIgnoresWhatItFollows() {
        RecordForm first = give("first", form());
        RecordForm second = give("second", form().set("previous", Value.reference(first.id())));

        assertEquals(FormBook.Refusal.WRONG_PREVIOUS_FORM,
            book.ascend(player, second, null, READY, null, false).refusal());
        assertNull(refusal(second, READY));
    }

    @Test
    public void aFormWithTailHairNeedsTheTail() {
        RecordForm ape = give("ape", form().set("hairType", Value.constant("oozaru")));
        RecordForm other = give("other", form());
        FormBook.Body tailless = new FormBook.Body(1, 0, 100, 50, 100, 0, false, false, false, false, false, true);

        assertEquals(FormBook.Refusal.NO_TAIL, refusal(ape, tailless));
        assertNull(refusal(other, tailless));
    }

    @Test
    public void linkedFormsTakeTheHigherLevel() {
        RecordForm low = give("low", form());
        RecordForm linked = give("linked", form().set("masteryLink.1", Value.reference(low.id())));
        FormBook.setLevel(player, low, 3);
        FormBook.setLevel(player, linked, 8);

        assertNull(book.link(player, linked, 2));
        assertNull(book.link(player, low, 1));
        assertEquals(low.id(), book.link(player, linked, 1).id());
        assertEquals(8, FormBook.level(player, low.id()), 0);
        assertNull(book.link(player, linked, 1));

        FormBook.setLevel(player, low, 20);
        assertEquals(linked.id(), book.link(player, linked, 1).id());
        assertEquals(20, FormBook.level(player, linked.id()), 0);
    }

    @Test
    public void aGivenFormAlreadyHasTheLevelLinkedToIt() {
        RecordId later = record("later", form());
        RecordForm low = give("low", form().set("masteryLink.1", Value.reference(later)));
        RecordForm high = give("high", form().set("masteryLink.1", Value.reference(later)));
        FormBook.setLevel(player, high, 30);

        assertEquals(later, book.link(player, high, 1).id());
        assertFalse(player.owns(later));
        assertEquals(low.id(), book.link(player, low, 1).id());
        player.add(later);
        assertEquals(30, FormBook.level(player, later), 0);
        assertEquals(30, FormBook.level(player, low.id()), 0);
    }

    @Test
    public void masteryAndOwnColoursStayWhenTheFormIsTaken() {
        RecordForm form = give("base", form());
        FormBook.setLevel(player, form, 12);
        FormBook.setColor(player, form.id(), FormColor.HAIR, 0x00ff00);
        FormBook.setColor(player, form.id(), FormColor.EYE, 0);
        FormBook.setColor(player, form.id(), FormColor.FUR, -1);

        player.remove(form.id());

        assertFalse(player.owns(form.id()));
        assertEquals(12, FormBook.level(player, form.id()), 0);
        assertEquals(OptionalInt.of(0x00ff00), FormBook.color(player, form.id(), FormColor.HAIR));
        assertEquals(OptionalInt.of(0), FormBook.color(player, form.id(), FormColor.EYE));
        assertEquals(OptionalInt.empty(), FormBook.color(player, form.id(), FormColor.FUR));
        FormBook.setColor(player, form.id(), FormColor.HAIR, -1);
        FormBook.clearColors(player, form.id());
        assertEquals(OptionalInt.empty(), FormBook.color(player, form.id(), FormColor.EYE));
        assertEquals(12, FormBook.level(player, form.id()), 0);
    }

    @Test
    public void negationGrowsWithMasteryAndComesOffTheDamage() {
        RecordForm form = book.form(record("guard", form().set("damageNegation", Value.constant(20))
            .set("damageNegationMulti.perLevel", Value.constant(0.01f))));

        assertEquals(20, form.mastery().damageNegation().at(0), 0.001f);
        assertEquals(30, form.mastery().damageNegation().at(50), 0.001f);
        assertEquals(70, FormUpkeep.negated(100, 30), 0.001f);
    }

    @Test
    public void speedTakesTheStatisticOnTopOfMovementSpeed() {
        RecordForm form = book.form(record("quick", form().set("movementSpeed", Value.constant(2))
            .set("stat.Speed.enabled", Value.constant(true)).set("stat.Speed.multiplier", Value.constant(3))
            .set("stat.Speed.bonus", Value.constant(50))));

        assertEquals(6.5f, form.speed("Speed", 0), 0.001f);
        assertEquals(2, form.speed("FlySpeed", 0), 0.001f);
    }

    @Test
    public void aLinkGivesTheLevelButNoForm() {
        RecordId unowned = record("unowned", form());
        RecordForm linked = give("linked", form().set("masteryLink.1", Value.reference(unowned)));
        FormBook.setLevel(player, linked, 8);

        assertEquals(unowned, book.link(player, linked, 1).id());
        assertFalse(player.owns(unowned));
        assertEquals(8, FormBook.level(player, unowned), 0);
    }

    @Test
    public void asIn121FormsLinkedToAnUnownedFormShareTheirLevel() {
        RecordId unowned = record("unowned", form());
        RecordForm first = give("first", form().set("masteryLink.1", Value.reference(unowned)));
        RecordForm second = give("second", form().set("masteryLink.1", Value.reference(unowned)));
        FormBook.setLevel(player, first, 8);

        // While the first is used, its level is saved under the form the player lacks
        assertNull(book.link(player, second, 1));
        assertEquals(unowned, book.link(player, first, 1).id());
        assertNull(book.link(player, second, 2));
        assertEquals(second.id(), book.link(player, second, 1).id());
        assertEquals(8, FormBook.level(player, second.id()), 0);
        assertNull(book.link(player, first, 1));
        assertFalse(player.owns(unowned));

        RecordId capped = record("capped", form().set("maxLevel", Value.constant(5)));
        RecordForm high = give("high", form().set("masteryLink.1", Value.reference(capped)));
        RecordForm low = give("low", form().set("masteryLink.1", Value.reference(capped)));
        FormBook.setLevel(player, high, 8);
        book.link(player, high, 1);
        book.link(player, low, 1);
        assertEquals(5, FormBook.level(player, low.id()), 0);
    }

    @Test
    public void aCustomStackIsLeftForTheFormItCameFrom() {
        RecordForm added = give("added", form());
        RecordForm result = give("result", form());
        RecordForm base = give("base", form()
            .set("customStackable", Value.constant(true))
            .change("stacks", EntryChange.add("one", form()
                .set("from", Value.reference(added.id()))
                .set("to", Value.reference(result.id())).build())));

        assertNull(refusal(base, READY));
        assertEquals(result.id(), book.ascend(player, added, base, READY, null, true).form().id());
        // What is saved is enough to come back
        PlayerRecords saved = PlayerCodec.read(PlayerCodec.write(player));
        assertEquals(base.id(), book.descend(saved, 1, false, false).into().id());
    }

    @Test
    public void asIn121AStackChecksTheFormAskedForAndIsNotGiven() {
        RecordForm hurt = give("hurt", form().set("healthRequirement", Value.constant(50)));
        RecordId result = record("unowned", form().set("race", Value.constant(3)));
        RecordForm base = give("base", form()
            .set("customStackable", Value.constant(true))
            .change("stacks", EntryChange.add("one", form()
                .set("from", Value.reference(hurt.id()))
                .set("to", Value.reference(result)).build())));
        assertNull(refusal(base, READY));

        assertEquals(FormBook.Refusal.TOO_HEALTHY, book.ascend(player, hurt, base, READY, null, true).refusal());
        assertEquals("the stacked form's race is not checked", result,
            book.ascend(player, hurt, base, body(1, 0, 10, 100, 0, false), null, true).form().id());
        assertEquals(false, player.owns(result));
        assertEquals(base.id(), book.descend(player, 1, false, false).into().id());
    }

    @Test
    public void whileFusedThePartnersMasteryCounts() {
        RecordForm form = give("stated", form()
            .set("requiredForm.1", Value.constant(3))
            .set("instantTransformationUnlockLevel", Value.constant(10)));
        FormBook.setLevel(player, form, 6);
        PlayerRecords partner = new PlayerRecords();
        partner.add(form.id());
        FormBook.setLevel(partner, form, 5);

        assertEquals(FormBook.Refusal.WRONG_STATE, refusal(form, READY));
        assertNull(book.ascend(player, form, null, READY, partner, true).refusal());
        assertEquals("what counts can't be taken again", FormBook.Refusal.ALREADY_ACTIVE,
            book.ascend(player, form, form, READY, partner, true).refusal());
    }

    @Test
    public void aRequiredStateEndsTheFormAndATimeoutKeepsItWithoutAnother() {
        RecordForm stated = give("stated", form().set("requiredForm.1", Value.constant(4)));
        RecordForm plain = give("plain", form());

        assertNull(refusal(stated, body(1, 4, 100, 100, 0, false)));
        FormBook.Descended descended = book.descend(player, 1, false, false);
        assertNull(descended.into());
        assertEquals(4, descended.requiredState());

        assertNull(refusal(plain, READY));
        assertEquals(plain.id(), book.descend(player, 1, false, true).into().id());
    }

    @Test
    public void theCountingFormFollowsFusionAndStatuses() {
        RecordForm fused = give("fused", form());
        RecordForm divine = give("divine", form());
        RecordForm form = give("base", form()
            .set("fusion", Value.reference(fused.id()))
            .set("divine", Value.reference(divine.id())));

        assertEquals(form.id(), book.effective(form, false, false, true, true).id());
        assertEquals(fused.id(), book.effective(form, true, false, false, false).id());
        assertEquals(divine.id(), book.effective(form, false, true, false, false).id());
        assertEquals("fusion comes first, and its own links count", fused.id(),
            book.effective(form, true, true, false, false).id());
    }

    @Test
    public void masteryStaysWithinTheForm() {
        RecordForm form = give("base", form().set("maxLevel", Value.constant(20)));

        assertEquals(0, FormBook.level(player, form.id()), 0);
        FormBook.setLevel(player, form, 25);
        assertEquals(20, FormBook.level(player, form.id()), 0);
    }

    @Test
    public void theHeldKeyWorksTowardsTheNextFormOfTheSelectedLine() {
        RecordId second = record("second", form());
        RecordId third = record("third", form());
        RecordId first = record("first", form().set("next", Value.reference(second)));
        records.put(new ContentRecord(second, ContentKind.FORM, ResourceKey.custom("second"), null,
            form().set("next", Value.reference(third)).build()));
        RecordForm other = give("other", form());
        player.add(first);

        assertNull("nothing selected", book.target(player));
        player.select(FormBook.SHELF.slot(), first);
        assertEquals(first, book.target(player).id());
        player.select(FormBook.ACTIVE, first);
        assertEquals(second, book.target(player).id());
        player.select(FormBook.ACTIVE, second);
        assertEquals(third, book.target(player).id());
        player.select(FormBook.ACTIVE, third);
        assertNull("the line ends", book.target(player));
        player.select(FormBook.ACTIVE, other.id());
        assertEquals("from a form of another line", first, book.target(player).id());
    }

    @Test
    public void theWheelHoldsOnlyWhatThePlayerHas() {
        RecordForm form = give("mine", form());
        RecordId foreign = record("foreign", form());

        assertFalse(FormBook.setWheel(player, Arrays.asList(form.id(), null)));
        assertFalse(FormBook.setWheel(player, Arrays.asList(form.id(), foreign, null, null, null, null)));
        assertNull(FormBook.wheel(player, 0));
        assertTrue(FormBook.setWheel(player, Arrays.asList(null, form.id(), null, null, null, form.id())));
        assertEquals(form.id(), FormBook.wheel(player, 5));
        player.remove(form.id());
        assertNull("taken away", FormBook.wheel(player, 1));
    }

    @Test
    public void theWheelAndTheSelectionHoldDbcFormsToo() {
        RecordForm form = give("mine", form());
        FormBook.setWheelDbc(player, 0, 0);
        FormBook.setWheelDbc(player, 1, 5);
        assertTrue(FormBook.setWheel(player, Arrays.asList(null, null, form.id(), null, null, null)));

        assertEquals(0, FormBook.wheelDbc(player, 0));
        assertEquals(5, FormBook.wheelDbc(player, 1));
        assertTrue(FormBook.setWheel(player, Arrays.asList(form.id(), null, null, null, null, null)));
        assertEquals(form.id(), FormBook.wheel(player, 0));
        assertEquals(-1, FormBook.wheelDbc(player, 0));
        assertNull(FormBook.wheel(player, 2));
        FormBook.setWheelDbc(player, 0, 3);
        assertNull(FormBook.wheel(player, 0));

        player.select(FormBook.SHELF.slot(), form.id());
        FormBook.selectDbc(player, 4);
        assertNull(book.selected(player));
        assertEquals(4, FormBook.selectedDbc(player.copy()));
        player.select(FormBook.SHELF.slot(), form.id());
        assertEquals(-1, FormBook.selectedDbc(player));
        FormBook.selectDbc(player, -1);
        assertEquals(form.id(), player.selected(FormBook.SHELF.slot()));

        FormBook.clearWheel(player);
        assertEquals(-1, FormBook.wheelDbc(player, 1));
    }
}
