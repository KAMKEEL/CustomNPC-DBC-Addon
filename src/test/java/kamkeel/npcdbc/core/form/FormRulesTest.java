package kamkeel.npcdbc.core.form;

import kamkeel.npcdbc.core.record.RecordId;
import org.junit.Test;

import static org.junit.Assert.assertFalse;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The tables are what 1.2.1's code computed in the game, see {@code src/fixtures/AGENT.md}. */
public class FormRulesTest {
    private static final class Row {
        private final Map<String, String> values;
        final String name;

        Row(String name, Map<String, String> values) {
            this.name = name;
            this.values = values;
        }

        String text(String column) {
            String value = values.get(column);
            if (value == null)
                throw new AssertionError(name + ": no column " + column);
            return value;
        }

        int i(String column) {
            return Integer.parseInt(text(column));
        }

        float f(String column) {
            return Float.parseFloat(text(column));
        }

        boolean b(String column) {
            return Boolean.parseBoolean(text(column));
        }
    }

    private static List<Row> table(String table) throws IOException {
        try (InputStream in = FormRulesTest.class.getResourceAsStream("/formnumbers/" + table + ".tsv");
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String[] columns = reader.readLine().split("\t");
            List<Row> rows = new ArrayList<>();
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                String[] cells = line.split("\t", -1);
                assertEquals(table, columns.length, cells.length);
                Map<String, String> values = new HashMap<>();
                for (int i = 0; i < columns.length; i++)
                    values.put(columns[i], cells[i]);
                rows.add(new Row(table + " line " + (rows.size() + 2), values));
            }
            assertTrue(table, rows.size() > 100);
            return rows;
        }
    }

    @Test
    public void rageChargesByMasteryAsIn121() {
        assertEquals(1, FormMasteryRules.rageStep(0, 100, -1), 0);
        assertEquals(1, FormMasteryRules.rageStep(4.9f, 100, -1), 0);
        assertEquals(0.75f, FormMasteryRules.rageStep(5, 100, -1), 1e-6);
        assertEquals(15, FormMasteryRules.rageStep(100, 100, -1), 0);
        assertEquals("from the unlock level", 15, FormMasteryRules.rageStep(10, 100, 10), 0);
        assertEquals(1, FormMasteryRules.rageStep(0, 100, 10), 0);
    }

    @Test
    public void scaling() throws IOException {
        for (Row row : table("scaling"))
            assertEquals(row.name, row.f("result"),
                FormMasteryRules.scale(row.f("flat"), row.f("perLevel"), row.f("minOrMax"), row.f("level")), 0);
    }

    @Test
    public void gains() throws IOException {
        for (Row row : table("gains")) {
            RecordForm.Gain gain = new RecordForm.Gain(row.f("gain"), row.f("multiDivPlus"), row.f("flat"), row.f("perMind"),
                row.f("max"));
            float full = gain.at(row.f("level"), row.i("mind"));
            assertEquals(row.name, row.f("fullGain"), full, 0);
            assertEquals(row.name, row.f("newLevel"),
                FormMasteryRules.clampLevel(row.f("level") + full, row.f("maxLevel")), 0);
        }
    }

    @Test
    public void attributes() throws IOException {
        for (Row row : table("attributes")) {
            int race = row.i("race"), stateTwo = row.i("state2Level"), value = row.i("base");
            if (race == 4 && row.b("arcosian"))
                value = FormStats.powerPoints(value, row.f("powerPointNormal"), row.f("powerPointPerPoint"),
                    row.f("reservePercentage"));
            float absorption = 1;
            if (race == 5 && row.b("majinAbsorbs"))
                absorption = FormStats.absorption(row.f("absorptionMulti"), row.i("absorbed"), row.i("maxAbsorbed"));

            float strength = row.b("kaioken") ? row.f("kaiokenStrength") : row.b("ui") ? row.f("uiStrength")
                : row.b("god") ? row.f("godStrength") : row.b("mystic") ? row.f("mysticStrength") : 1;
            float stateMulti = FormStats.stateMulti(strength, row.b("uiOn") ? stateTwo : 0, row.f("uiState2Factor"),
                row.i("uiLevels"), Double.parseDouble(row.text("masteryOfState")));
            if (race == 5 && absorption >= 0) {
                if (row.b("absorptionMultipliesBonus"))
                    stateMulti *= absorption;
                else
                    value = (int) (value * absorption);
            }

            boolean kaioken = row.b("kaiokenOn") && stateTwo > 0;
            float statusMulti = FormStats.statusMulti(kaioken ? row.f("kaiokenMulti") : 1,
                kaioken ? Double.parseDouble(row.text("masteryOfKaioken")) : 1,
                !row.b("majinOn") ? 0 : FormStats.statusBonus(row.b("useMajinConfig"), row.i("majinConfig") * 0.01F,
                    row.f("majinStrength")),
                !row.b("legendOn") ? 0 : FormStats.statusBonus(row.b("useLegendConfig"), row.i("legendConfig") * 0.01F,
                    row.f("legendStrength")),
                !row.b("divine") ? 0 : FormStats.statusBonus(row.b("useDivineConfig"), row.f("divineConfig") - 1,
                    row.f("divineStrength")));

            float mastery = FormMasteryRules.scale(row.f("flat"), row.f("perLevel"), row.f("minOrMax"), row.f("level"));
            float[] multis = {row.f("multiStr"), row.f("multiDex"), row.f("multiWil")};
            value = FormStats.attribute(row.i("attribute"), value, stateMulti, mastery, multis, statusMulti);
            assertEquals(row.name, row.i("result"), Math.max(value, 1));
        }
    }

    @Test
    public void kaioken() throws IOException {
        for (Row row : table("kaiokenMulti")) {
            int level = row.i("state2");
            float[] dbc = new float[7], own = new float[6];
            if (level >= 0 && level < own.length) {
                dbc[level + 1] = row.f("global");
                own[level] = row.f("own");
            }
            assertEquals(row.name, row.f("result"),
                FormStats.kaiokenMulti(level, row.b("useGlobal"), dbc, own, row.f("scalar")), 0);
        }
        for (Row row : table("kaiokenDrain"))
            assertEquals(row.name, row.f("result"),
                FormStats.kaiokenDrain(row.b("multipliesDrain"), row.f("drain"), row.f("dbcDrain")), 0);
    }

    @Test
    public void kiDrain() throws IOException {
        for (Row row : table("kiDrain")) {
            float mastery = !row.b("masteryEnabled") ? 1
                : FormMasteryRules.scale(row.f("flat"), row.f("perLevel"), row.f("minOrMax"), row.f("level"));
            int change = FormUpkeep.kiChange(Double.parseDouble(row.text("might")), row.f("kiDrain"), mastery);
            assertEquals(row.name, row.i("newKi"), Math.max(0, Math.min(row.i("ki") + change, row.i("maxKi"))));
        }
    }

    @Test
    public void heatWhileHeld() throws IOException {
        for (Row row : table("upkeep")) {
            int maxHeat = row.i("heatMax"), pain = 0;
            float heat = row.f("heat"), level = row.f("level");
            // -1 is a player without a form
            boolean stays = maxHeat >= 0;
            if (FormUpkeep.hasHeat(maxHeat)) {
                heat = FormUpkeep.heated(heat,
                    FormMasteryRules.scale(row.f("heatFlat"), row.f("heatPerLevel"), row.f("heatMinOrMax"), level), maxHeat);
                if (heat >= maxHeat) {
                    pain = FormUpkeep.overheatPain(row.i("painTime"),
                        FormMasteryRules.scale(row.f("painFlat"), row.f("painPerLevel"), row.f("painMinOrMax"), level));
                    heat = 0;
                    stays = false;
                }
            } else if (heat > 0) {
                heat = FormUpkeep.cooled(heat);
            }
            assertEquals(row.name, row.f("newHeat"), heat, 0);
            assertEquals(row.name, row.i("pain"), pain);
            assertEquals(row.name, row.b("stillInForm"), stays);
        }
    }

    @Test
    public void painOnDescend() throws IOException {
        for (Row row : table("descend")) {
            int maxHeat = row.i("heatMax"), pain = 0;
            float heat = row.f("heat");
            if (FormUpkeep.hasHeat(maxHeat) && heat > 0) {
                float ratio = heat / maxHeat;
                if (FormUpkeep.hurtsOnDescend(ratio, row.i("painThreshold")))
                    pain = FormUpkeep.descendPain(row.i("painTime"), FormMasteryRules.scale(row.f("painFlat"),
                        row.f("painPerLevel"), row.f("painMinOrMax"), row.f("level")), ratio);
            }
            assertEquals(row.name, row.i("pain"), pain);
        }
    }

    @Test
    public void ascend() throws IOException {
        RecordId[] ids = {RecordId.random(), RecordId.random(), RecordId.random()};
        for (Row row : table("ascend")) {
            int current = row.i("current"), target = row.i("target"), state = row.i("state"), end = current, last = -1;
            float heat = row.f("heat");

            int form = target;
            boolean stacked = false;
            if (row.b("customStack") && current >= 0) {
                RecordForm.Stack stack = new RecordForm.Stack(ids[row.i("stackFrom")], ids[row.i("stackTo")]);
                RecordId to = FormTransitions.stacked(Collections.singletonList(stack), ids[target]);
                stacked = to != null;
                if (stacked)
                    form = to.equals(ids[0]) ? 0 : to.equals(ids[1]) ? 1 : 2;
            }
            boolean instant = row.b("instantConfig")
                && FormMasteryRules.canInstantTransform(row.f("level" + form), row.f("unlock" + form));
            int previous = row.i("parent" + form);
            int required = row.i("required" + form);
            if (row.b("knownTarget") && current != target && FormTransitions.mayAscend(instant,
                required < 0 ? RecordForm.NO_STATE : required, state, row.b("fromParentOnly" + form),
                previous < 0 ? null : previous, current < 0 ? null : current)) {
                int maxHeat = row.i("heatMax" + form);
                if (FormUpkeep.hasHeat(maxHeat) && heat > 0)
                    heat = FormTransitions.carriedHeat(heat, current < 0 ? 0 : row.i("heatMax" + current), maxHeat);
                last = stacked ? current : -1;
                end = form;
            }

            // The other columns, DBC's states and the timers, stay the old code's work
            assertEquals(row.name, end, row.i("endForm"));
            assertEquals(row.name, last, row.i("lastBeforeStack"));
            assertEquals(row.name, heat, row.f("newHeat"), 0);
        }
    }

    @Test
    public void descendTo() throws IOException {
        for (Row row : table("descendTo")) {
            int race = row.i("race"), state = row.i("state"), previous = row.i("parent");
            int required = row.i("requiredState"), stackedFrom = row.i("stackedFrom");
            boolean intoPrevious = previous >= 0 && row.b("parentUnlocked");
            int afterDescend = FormTransitions.stateAfterDescend(race == 1 || race == 2, state, intoPrevious,
                row.b("vanillaStackable"));
            int end = -1;
            switch (FormTransitions.descent(row.b("full"), required >= 0, stackedFrom != -1, intoPrevious,
                row.i("timer") == 0)) {
                case STACKED_FROM:
                    end = stackedFrom;
                    break;
                case PREVIOUS:
                    end = previous;
                    break;
                case TIMED_OUT:
                    end = 0;
                    break;
                case REQUIRED_STATE:
                    afterDescend = required;
                    break;
                default:
            }
            assertEquals(row.name, end, row.i("endForm"));
            assertEquals(row.name, -1, row.i("lastBeforeStack"));
            // A change of DBC's state is only kept when no custom form is left
            assertEquals(row.name, end == -1 ? afterDescend : state, row.i("endState"));
        }
    }

    @Test
    public void dbcStateAfterAscending() {
        assertEquals(0, FormTransitions.stateAfterAscend(false, 3, false));
        assertEquals(3, FormTransitions.stateAfterAscend(false, 3, true));
        assertEquals(4, FormTransitions.stateAfterAscend(true, 6, false));
        assertEquals(4, FormTransitions.stateAfterAscend(true, 4, false));
        assertEquals(0, FormTransitions.stateAfterAscend(true, 2, false));
    }

    @Test
    public void asIn121AFormTakesOverPowerPoints() {
        assertFalse(FormUpkeep.replacesPowerPoints(false, 5, true));
        assertTrue(FormUpkeep.replacesPowerPoints(true, 5, true));
        assertFalse(FormUpkeep.replacesPowerPoints(true, 0, true));
        assertTrue(FormUpkeep.replacesPowerPoints(false, 0, false));
        assertEquals(85, FormUpkeep.powerPointsSpent(100, 10, 1.5f, 500));
        assertEquals(0, FormUpkeep.powerPointsSpent(5, 10, 1, 500));
        assertEquals(50, FormUpkeep.powerPointsSpent(100, 10, 1, 50));
    }
}
