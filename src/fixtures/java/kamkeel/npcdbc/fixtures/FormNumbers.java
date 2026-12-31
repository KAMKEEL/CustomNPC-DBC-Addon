package kamkeel.npcdbc.fixtures;

import JinRyuu.JRMCore.JRMCoreConfig;
import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.server.config.dbc.JGConfigDBCFormMastery;
import JinRyuu.JRMCore.server.config.dbc.JGConfigRaces;
import JinRyuu.JRMCore.server.config.dbc.JGConfigUltraInstinct;
import cpw.mods.fml.relauncher.ReflectionHelper;
import kamkeel.npcdbc.ServerEventHandler;
import kamkeel.npcdbc.config.ConfigDBCEffects;
import kamkeel.npcdbc.config.ConfigDBCGameplay;
import kamkeel.npcdbc.constants.DBCForm;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.controllers.TransformController;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.data.form.FormMastery;
import kamkeel.npcdbc.data.form.FormStack;
import kamkeel.npcdbc.data.form.FormStackable;
import kamkeel.npcdbc.hook.KaiokenDrain;
import kamkeel.npcdbc.util.DBCUtils;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.StringJoiner;
import java.util.function.BiConsumer;

/**
 * Records what the old form code computes for random forms and players, as tables of inputs and outputs that the unit
 * tests of the new form maths read. The same seed gives the same cases, so the tables of two runs can be compared.
 */
final class FormNumbers {
    private static final String[] SCALINGS = {"attribute", "kiDrain", "heat", "pain", "healthRequirement", "dodge",
        "damageNegation", "movementSpeed", "tailCutChance", "ppCost", "destroyerKiDamage"};
    private static final String[] GAINS = {"update", "attack", "damaged", "fireKi"};
    private static final float[] MULTIS = {0, 0.5f, 1, 1.1f, 1.5f, 2, 3.33f, 25};
    private static final float[] LEVELS = {0, 0.01f, 1, 33.3f, 50, 99.99f, 100, 500};

    private final EntityPlayerMP player;
    private final List<String> report;
    private final NBTTagCompound character;
    private final File out = new File("fixture-reports", "formnumbers");
    private Random random;
    private int ticks;

    FormNumbers(EntityPlayerMP player, List<String> report) {
        this.player = player;
        this.report = report;
        character = CombatSteps.character(1000);
    }

    void scaling() {
        random = new Random(1);
        Table table = new Table("scaling", "block flat perLevel minOrMax level result");
        for (String block : SCALINGS) {
            for (int i = 0; i < 150; i++) {
                Form form = fresh("fx_default");
                float flat = pick(MULTIS), perLevel = signed(0.001f, 0.01f, 0.5f), minOrMax = pick(MULTIS), level = pick(LEVELS);
                setScaling(form.mastery, block, flat, perLevel, minOrMax);
                table.row(block, flat, perLevel, minOrMax, level, form.mastery.calculateMulti(block, level));
            }
        }
        table.save();
    }

    void gains() {
        random = new Random(2);
        Table table = new Table("gains", "type gain multiDivPlus flat perMind max level mind fullGain maxLevel newLevel");
        PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
        for (String type : GAINS) {
            for (int i = 0; i < 150; i++) {
                Form form = fresh("fx_default");
                float gain = pick(0, 0.01f, 0.03f, 1, 7.5f), multiDivPlus = pick(0, 1, 100, 1000);
                float flat = pick(0, 0.5f, 1, 2), perMind = pick(0, 0.001f, 0.1f, -0.001f), max = pick(-1, 0, 0.5f, 1, 5);
                float level = pick(LEVELS), maxLevel = pick(1, 50, 100, 500);
                int mind = (int) pick(0, 1, 50, 1000, 100000);
                form.mastery.maxLevel = maxLevel;
                for (String[] part : new String[][]{{"gain", "" + gain}, {"multiDivPlus", "" + multiDivPlus}, {"flat", "" + flat}, {"perMind", "" + perMind}, {"max", "" + max}})
                    setGain(form.mastery, type, part[0], Float.parseFloat(part[1]));
                float full = form.mastery.calculateFullGain(type, level, mind);
                info.formLevels.put(form.id, level);
                info.addFormLevel(form.id, full);
                table.row(type, gain, multiDivPlus, flat, perMind, max, level, mind, full, maxLevel, info.formLevels.get(form.id));
            }
        }
        table.save();
    }

    /** The multipliers of a custom form on an attribute, without bonuses, which stay in the old code. */
    void attributes() {
        random = new Random(3);
        Table table = new Table("attributes", "race attribute state2Level kaiokenOn mysticOn uiOn godOn majinOn legendOn"
            + " kaioken ui god mystic divine multiStr multiDex multiWil kaiokenStrength uiStrength godStrength mysticStrength uiState2Factor uiLevels"
            + " masteryOfState masteryOfKaioken kaiokenMulti majinStrength legendStrength divineStrength"
            + " useMajinConfig useLegendConfig useDivineConfig majinConfig legendConfig divineConfig"
            + " flat perLevel minOrMax level"
            + " arcosian powerPointNormal powerPointPerPoint reservePercentage"
            + " majinAbsorbs absorptionMulti absorbed maxAbsorbed absorptionMultipliesBonus base result");
        int[] attributes = {0, 1, 2, 3, 4, 5};
        int errors = 0;
        boolean noBonus = DBCUtils.noBonusEffects;
        DBCUtils.noBonusEffects = true;
        float divineConfig = ConfigDBCEffects.getDivineMulti();
        int majinConfig = JRMCoreConfig.mjn, legendConfig = JRMCoreConfig.lgnd, maxAbsorbed = JGConfigRaces.CONFIG_MAJIN_ABSORPTON_MAX_LEVEL;
        boolean multipliesBonus = JGConfigRaces.CONFIG_MAJIN_ABSORPTON_MULTIPLIES_BONUS_ATTRIBUTE_MULTIPLIERS;
        Map<String[], String[]> masterySettings = masterySettings();
        try {
            for (int i = 0; i < 6000; i++) {
                int race = random.nextInt(6), attribute = attributes[random.nextInt(attributes.length)];
                int stateTwo = flip(3) ? 1 + random.nextInt(6) : 0;
                boolean kaiokenOn = flip(3), mysticOn = flip(5), uiOn = flip(5), godOn = flip(5), majinOn = flip(4), legendOn = flip(4);
                boolean divine = flip(4), vanillaStackable = flip(3);
                int release = flip(2) ? 100 : 50, reserve = flip(2) ? random.nextInt(1000) : 0;
                String majinAbsorption = race == 5 && flip(2) ? random.nextInt(100) + ",0,0+0" : "";
                int state = vanillaStackable ? random.nextInt(3) : 0;

                // The server's settings, which the maths must take from outside
                setDivineMulti(pick(MULTIS));
                String perLevel = String.valueOf(pick(0, 0.001f, 0.01f)), most = String.valueOf(pick(1, 1.5f, 3));
                masterySettings.keySet().forEach(setting -> {
                    setting[0] = "1";
                    setting[1] = perLevel;
                    setting[2] = most;
                });
                JRMCoreConfig.mjn = (int) pick(0, 10, 55, 300);
                JRMCoreConfig.lgnd = (int) pick(0, 20, 75, 300);
                JGConfigRaces.CONFIG_MAJIN_ABSORPTON_MAX_LEVEL = (int) pick(1, 33, 50, 100);
                JGConfigRaces.CONFIG_MAJIN_ABSORPTON_MULTIPLIES_BONUS_ATTRIBUTE_MULTIPLIERS = flip(2);
                Form form = fresh("fx_default");
                form.stackable.vanillaStackable = vanillaStackable;
                NBTTagCompound nbt = (NBTTagCompound) character.copy();
                nbt.setByte("jrmcRace", (byte) race);
                nbt.setByte("jrmcState", (byte) state);
                nbt.setByte("jrmcState2", (byte) stateTwo);
                nbt.setString("jrmcStatusEff", status(kaiokenOn, uiOn, godOn, mysticOn, divine));
                float level = pick(LEVELS);
                masterStates(nbt);
                enter(nbt, form, level);
                int[] stats = {1000, 1001, 1002, 1003, 1004, 1005};

                // A form that changes nothing, with no extra state on, gives what the multipliers start from
                setNeutral(form);
                nbt.setString("jrmcStatusEff", " ");
                nbt.setByte("jrmcState2", (byte) 0);
                enter(nbt, form, level);
                int base = attribute(stats, attribute, state, 0, race, release, reserve, false, false, false, false, false, false, "");

                form = fresh("fx_default");
                form.stackable.vanillaStackable = vanillaStackable;
                randomForm(form);
                nbt.setString("jrmcStatusEff", status(kaiokenOn, uiOn, godOn, mysticOn, divine));
                nbt.setByte("jrmcState2", (byte) stateTwo);
                enter(nbt, form, level);
                DBCData data = DBCData.get(player);
                int result = attribute(stats, attribute, state, stateTwo, race, release, reserve, legendOn, majinOn, kaiokenOn, mysticOn, uiOn, godOn, majinAbsorption);

                String main = uiOn && stateTwo > 0 ? "UltraInstict" : godOn ? "GodOfDestruction" : mysticOn ? "Mystic" : null;
                double ofState = main == null ? 1 : JRMCoreH.getFormMasteryAttributeMulti(player, main, state, stateTwo, race, kaiokenOn, mysticOn, uiOn, godOn);
                boolean kaiokenUsed = kaiokenOn && stateTwo > 0;
                double ofKaioken = kaiokenUsed ? JRMCoreH.getFormMasteryAttributeMulti(player, "Kaioken", state, stateTwo, race, kaiokenOn, mysticOn, uiOn, godOn) : 1;
                float kaiokenMulti = kaiokenUsed ? form.stackable.kaiokenData.getCurrentFormMulti(stateTwo - 1) : 1;
                boolean arcosian = race == 4 && release >= 100 && reserve > 0;
                boolean absorbs = race == 5 && !majinAbsorption.isEmpty() && JGConfigRaces.CONFIG_MAJIN_ENABLED
                    && JGConfigRaces.CONFIG_MAJIN_ABSORPTION_ENABLED && form.mastery.absorptionEnabled;
                FormStackable stack = form.stackable;
                FormMastery mastery = form.mastery;
                table.row(race, attribute, data.State2, kaiokenOn, mysticOn, uiOn, godOn, majinOn, legendOn,
                    data.isForm(DBCForm.Kaioken), data.isForm(DBCForm.UltraInstinct), data.isForm(DBCForm.GodOfDestruction),
                    data.isForm(DBCForm.Mystic), data.isForm(DBCForm.Divine),
                    form.strengthMulti, form.dexMulti, form.willMulti, stack.getFormMulti(DBCForm.Kaioken), stack.uiStrength,
                    stack.godStrength, stack.mysticStrength, stack.uiState2Factor, JGConfigUltraInstinct.CONFIG_UI_LEVELS,
                    ofState, ofKaioken, kaiokenMulti, stack.majinStrength, stack.legendaryStrength, stack.divineStrength,
                    stack.useMajinConfig, stack.useLegendaryConfig, stack.useDivineConfig, JRMCoreConfig.mjn, JRMCoreConfig.lgnd,
                    ConfigDBCEffects.getDivineMulti(), mastery.attributeMultiFlat, mastery.attributeMultiPerLevel,
                    mastery.attributeMultiMinOrMax, data.addonFormLevel, arcosian, mastery.powerPointMultiNormal,
                    mastery.powerPointMultiBasedOnPoints, arcosian ? JRMCoreH.getArcosianReserveMaxPointPercentage(reserve) : 0f,
                    absorbs, mastery.absorptionMulti, absorbs ? JRMCoreH.getMajinAbsorptionValueS(majinAbsorption) : 0,
                    DBCUtils.getMaxAbsorptionLevel(), JGConfigRaces.CONFIG_MAJIN_ABSORPTON_MULTIPLIES_BONUS_ATTRIBUTE_MULTIPLIERS,
                    base, result);
                if (base <= 1)
                    errors++;
            }
        } finally {
            DBCUtils.noBonusEffects = noBonus;
            masterySettings.forEach((setting, original) -> System.arraycopy(original, 0, setting, 0, original.length));
            setDivineMulti(divineConfig);
            JRMCoreConfig.mjn = majinConfig;
            JRMCoreConfig.lgnd = legendConfig;
            JGConfigRaces.CONFIG_MAJIN_ABSORPTON_MAX_LEVEL = maxAbsorbed;
            JGConfigRaces.CONFIG_MAJIN_ABSORPTON_MULTIPLIES_BONUS_ATTRIBUTE_MULTIPLIERS = multipliesBonus;
        }
        table.save();
        if (errors > 3000)
            report.add("ERROR most base attributes are 1, the player isn't set up: " + errors);
    }

    /** Heat, pain and ki drain over one tick of the form, and pain on leaving it. */
    void upkeep() {
        random = new Random(4);
        Table ticks = new Table("upkeep", "heatMax heat heatFlat heatPerLevel heatMinOrMax painTime painFlat painPerLevel painMinOrMax level"
            + " newHeat pain stillInForm");
        Table descents = new Table("descend", "heatMax heat painTime painFlat painPerLevel painMinOrMax painThreshold level pain");
        Table drains = new Table("kiDrain", "might kiDrain flat perLevel minOrMax level masteryEnabled ki maxKi newKi");
        ServerEventHandler handler = new ServerEventHandler();
        for (int i = 0; i < 400; i++) {
            Form form = fresh("fx_default");
            FormMastery m = form.mastery;
            m.kiDrain = 0;
            m.maxHeat = (int) pick(0, 1, 2, 30, 100);
            m.painTime = (int) pick(0, 1, 5, 60);
            m.painThreshold = (int) pick(0, 25, 75, 100);
            m.heatMultiFlat = pick(MULTIS);
            m.heatMultiPerLevel = signed(0.001f, 0.01f, 0.5f);
            m.heatMultiMinOrMax = pick(MULTIS);
            m.painMultiFlat = pick(MULTIS);
            m.painMultiPerLevel = signed(0.001f, 0.01f, 0.5f);
            m.painMultiMinOrMax = pick(MULTIS);
            float level = pick(LEVELS), heat = pick(0, 0.5f, 1, 20, 29.5f, 99, 100);
            boolean formless = flip(6);

            enter(heated(heat), formless ? null : form, level);
            tick(handler);
            DBCData data = DBCData.get(player);
            ticks.row(formless ? -1 : m.maxHeat, heat, m.heatMultiFlat, m.heatMultiPerLevel, m.heatMultiMinOrMax, m.painTime, m.painMultiFlat,
                m.painMultiPerLevel, m.painMultiMinOrMax, level, data.addonCurrentHeat, data.getRawCompound().getInteger("jrmcGyJ7dp"),
                PlayerDataUtil.getDBCInfo(player).currentForm == form.id);

            enter(heated(heat), form, level);
            TransformController.handleFormDescend(player, TransformController.FULL_DESCEND);
            descents.row(m.maxHeat, heat, m.painTime, m.painMultiFlat, m.painMultiPerLevel, m.painMultiMinOrMax, m.painThreshold,
                level, DBCData.get(player).getRawCompound().getInteger("jrmcGyJ7dp"));
        }
        boolean masteryEnabled = JGConfigDBCFormMastery.FM_Enabled, creative = player.capabilities.isCreativeMode;
        player.capabilities.isCreativeMode = false;
        for (int i = 0; i < 300; i++) {
            Form form = fresh("fx_default");
            FormMastery m = form.mastery;
            m.maxHeat = 0;
            m.kiDrain = pick(-2, 0.001f, 1, 2.5f, 100);
            m.kiDrainTimer = 20;
            m.kiDrainMultiFlat = pick(MULTIS);
            m.kiDrainMultiPerLevel = signed(0.001f, 0.01f, 0.5f);
            m.kiDrainMultiMinOrMax = pick(MULTIS);
            form.strengthMulti = form.dexMulti = form.willMulti = pick(MULTIS);
            float level = pick(LEVELS);
            JGConfigDBCFormMastery.FM_Enabled = flip(2);
            NBTTagCompound nbt = (NBTTagCompound) character.copy();
            nbt.setInteger("jrmcEnrgy", (int) pick(1, 500, 5000, 20000, 40000));
            enter(nbt, form, level);
            int might = DBCUtils.calculateKiDrainMight(DBCData.get(player), player);
            enter(nbt, form, level);
            int ki = DBCData.get(player).Ki;
            tick(handler);
            drains.row(might, m.kiDrain, m.kiDrainMultiFlat, m.kiDrainMultiPerLevel, m.kiDrainMultiMinOrMax, level,
                JGConfigDBCFormMastery.FM_Enabled, ki, DBCData.get(player).stats.getMaxKi(), DBCData.get(player).Ki);
        }
        JGConfigDBCFormMastery.FM_Enabled = masteryEnabled;
        player.capabilities.isCreativeMode = creative;
        ticks.save();
        descents.save();
        drains.save();
    }

    void kaioken() {
        random = new Random(5);
        Table multis = new Table("kaiokenMulti", "useGlobal state2 own global scalar result");
        Table drains = new Table("kaiokenDrain", "drain multipliesDrain dbcDrain result");
        float[][] costs = new float[JRMCoreConfig.KaiokenFormHealthCost.length][];
        for (int i = 0; i < costs.length; i++)
            costs[i] = JRMCoreConfig.KaiokenFormHealthCost[i].clone();
        for (int i = 0; i < 300; i++) {
            Form form = fresh("fx_default");
            boolean global = flip(2);
            int state = random.nextInt(8) - 1;
            float own = pick(MULTIS), scalar = pick(MULTIS);
            form.stackable.kaiokenData.isUsingGlobalAttributeMultis = global;
            form.stackable.kaiokenData.attributeMultiScalar = scalar;
            boolean inRange = state >= 0 && state < 6;
            if (inRange)
                form.stackable.kaiokenData.kaiokenMultis[state] = own;
            multis.row(global, state, own, inRange ? JRMCoreH.TransKaiDmg[state + 1] : 1f, scalar,
                form.stackable.kaiokenData.getCurrentFormMulti(state));

            float drain = pick(MULTIS);
            boolean multiplies = flip(2);
            form.stackable.kaiokenData.kaiokenDrainMulti = drain;
            form.stackable.kaiokenData.kaiokenMultipliesCurrentFormDrain = multiplies;
            enter((NBTTagCompound) character.copy(), form, 0);
            int race = random.nextInt(6), kaiokenState = random.nextInt(4);
            JRMCoreConfig.KaiokenFormHealthCost[race][kaiokenState] = pick(MULTIS);
            drains.row(drain, multiplies, KaiokenDrain.DBC.of(player, race, kaiokenState),
                kamkeel.npcdbc.data.form.FormKaiokenStackableData.drain(player, race, kaiokenState));
        }
        for (int i = 0; i < costs.length; i++)
            System.arraycopy(costs[i], 0, JRMCoreConfig.KaiokenFormHealthCost[i], 0, costs[i].length);
        multis.save();
        drains.save();
    }

    /** Which form an ascend or a descend ends in, and what else changes on the way. */
    void transitions() {
        random = new Random(6);
        String columns = "current target knownTarget instantConfig race state god mystic ui kaioken customStack stackFrom stackTo heat";
        for (int i = 0; i < 3; i++) {
            for (String each : "unlock level required fromParentOnly parent heatMax timer vanillaStackable godStackable mysticStackable uiStackable kaiokenStackable".split(" "))
                columns += " " + each + i;
        }
        Table ascends = new Table("ascend", columns + " endForm lastBeforeStack newHeat endState endGod endMystic endUi endKaioken"
            + " endTimer0 endTimer1 endTimer2");
        Table descends = new Table("descendTo", "full parent parentUnlocked requiredState race state vanillaStackable stackedFrom timer"
            + " endForm lastBeforeStack endState");
        boolean instant = ConfigDBCGameplay.InstantTransform;
        String[] names = {"fx_default", "fx_a_target", "fx_z_target"};
        PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
        for (int i = 0; i < 2000; i++) {
            Form[] forms = {fresh(names[0]), fresh(names[1]), fresh(names[2])};
            int current = flip(3) ? -1 : random.nextInt(3), target = random.nextInt(3);
            boolean known = !flip(8);
            ConfigDBCGameplay.InstantTransform = !flip(3);
            int race = random.nextInt(6), state = random.nextInt(7);
            float[] levels = new float[3];
            int[] required = new int[3], parents = new int[3];
            for (int each = 0; each < 3; each++) {
                Form form = forms[each];
                form.mastery.instantTransformationUnlockLevel = pick(-1, 0, 50, 100);
                levels[each] = pick(LEVELS);
                required[each] = flip(3) ? (flip(2) ? state : random.nextInt(7)) : -1;
                if (required[each] >= 0)
                    form.requiredForm.put(race, (byte) required[each]);
                form.fromParentOnly = !flip(3);
                parents[each] = flip(2) ? random.nextInt(3) : -1;
                form.parentID = parents[each] < 0 ? -1 : forms[parents[each]].id;
                form.mastery.maxHeat = flip(2) ? (int) pick(1, 30, 100) : 0;
                form.timer = flip(3) ? 200 : -1;
                form.stackable.vanillaStackable = flip(2);
                form.stackable.godStackable = flip(2);
                form.stackable.mysticStackable = flip(2);
                form.stackable.uiStackable = flip(2);
                form.stackable.kaiokenStackable = flip(2);
                info.removeForm(form);
            }
            int stackFrom = -1, stackTo = -1;
            boolean stacks = current >= 0 && flip(2);
            if (stacks) {
                stackFrom = flip(3) ? random.nextInt(3) : target;
                stackTo = random.nextInt(3);
                forms[current].customStackable.customStackable = true;
                // Read from tags: setForm refuses pairs that saved data can hold
                NBTTagCompound pair = new NBTTagCompound();
                pair.setInteger("fromFormID", forms[stackFrom].id);
                pair.setInteger("toFormID", forms[stackTo].id);
                FormStack stack = new FormStack(forms[current]);
                stack.readFromNBT(pair);
                forms[current].customStackable.formStacks.put(0, stack);
            }
            if (known)
                info.addForm(forms[target]);
            float heat = pick(0, 10, 29.5f, 200);
            NBTTagCompound nbt = heated(heat);
            nbt.setByte("jrmcRace", (byte) race);
            nbt.setByte("jrmcState", (byte) state);
            nbt.setByte("jrmcState2", (byte) (flip(2) ? 1 : 0));
            nbt.setString("jrmcStatusEff", status(flip(4), flip(4), flip(4), flip(4), false));
            info.formLevels.clear();
            for (int each = 0; each < 3; each++)
                info.formLevels.put(forms[each].id, levels[each]);
            info.formTimers.clear();
            enter(nbt, current < 0 ? null : forms[current], -1);
            info.lastFormBeforeStack = -1;
            DBCData data = DBCData.get(player);
            List<Object> row = new ArrayList<>(List.of(current, target, known, ConfigDBCGameplay.InstantTransform, race, data.State,
                data.isForm(DBCForm.GodOfDestruction), data.isForm(DBCForm.Mystic), data.isForm(DBCForm.UltraInstinct),
                data.isForm(DBCForm.Kaioken), stacks, stackFrom, stackTo, heat));
            for (int each = 0; each < 3; each++) {
                Form form = forms[each];
                FormStackable stack = form.stackable;
                row.addAll(List.of(form.mastery.instantTransformationUnlockLevel, levels[each], required[each], form.fromParentOnly,
                    parents[each], form.mastery.maxHeat, form.timer, stack.vanillaStackable, stack.godStackable, stack.mysticStackable,
                    stack.uiStackable, stack.kaiokenStackable));
            }
            TransformController.handleFormAscend(player, forms[target].id);
            data = DBCData.get(player);
            row.addAll(List.of(index(forms, info.currentForm), index(forms, info.lastFormBeforeStack), data.addonCurrentHeat, data.State,
                data.isForm(DBCForm.GodOfDestruction), data.isForm(DBCForm.Mystic), data.isForm(DBCForm.UltraInstinct),
                data.isForm(DBCForm.Kaioken)));
            for (Form form : forms)
                row.add(info.hasTimer(form.id) ? info.getTimer(form.id) : -1);
            ascends.row(row.toArray());
        }
        for (int i = 0; i < 1000; i++) {
            Form[] forms = {fresh(names[0]), fresh(names[1]), fresh(names[2])};
            Form form = forms[0];
            boolean full = flip(4), parentUnlocked = flip(2), vanillaStackable = flip(2);
            int parent = flip(2) ? 1 : -1;
            form.parentID = parent < 0 ? -1 : forms[parent].id;
            form.stackable.vanillaStackable = vanillaStackable;
            int race = random.nextInt(6), state = (int) pick(0, 1, 4, 7, 8);
            int required = flip(3) ? random.nextInt(3) : -1;
            if (required >= 0)
                form.requiredForm.put(race, (byte) required);
            int stackedFrom = flip(3) ? 2 : -1;
            int timer = flip(3) ? 0 : 100;
            for (Form each : forms)
                info.removeForm(each);
            info.addForm(form);
            if (parentUnlocked)
                info.addForm(forms[1]);
            NBTTagCompound nbt = (NBTTagCompound) character.copy();
            nbt.setByte("jrmcRace", (byte) race);
            nbt.setByte("jrmcState", (byte) state);
            enter(nbt, form, 0);
            int entered = DBCData.get(player).State;
            info.lastFormBeforeStack = stackedFrom < 0 ? -1 : forms[stackedFrom].id;
            info.addTimer(form.id, timer);
            TransformController.handleFormDescend(player, full ? TransformController.FULL_DESCEND : -1);
            descends.row(full, parent, parentUnlocked, required, race, entered, vanillaStackable, stackedFrom, timer,
                index(forms, info.currentForm), index(forms, info.lastFormBeforeStack), DBCData.get(player).State);
        }
        ConfigDBCGameplay.InstantTransform = instant;
        for (String name : names)
            fresh(name);
        ascends.save();
        descends.save();
    }

    /** The form with the settings of a new one. */
    private Form fresh(String name) {
        Form form = (Form) FormController.getInstance().get(name);
        Form blank = new Form();
        form.mastery = new FormMastery(form);
        form.stackable = new FormStackable(form);
        form.customStackable = new kamkeel.npcdbc.data.form.FormCustomStackable(form);
        form.strengthMulti = blank.strengthMulti;
        form.dexMulti = blank.dexMulti;
        form.willMulti = blank.willMulti;
        form.requiredForm.clear();
        form.parentID = form.childID = -1;
        form.fromParentOnly = blank.fromParentOnly;
        form.timer = -1;
        return form;
    }

    private static void setNeutral(Form form) {
        form.strengthMulti = form.dexMulti = form.willMulti = 1;
        form.mastery.attributeMultiFlat = 1;
        form.mastery.attributeMultiPerLevel = 0;
        form.mastery.attributeMultiMinOrMax = 1;
    }

    private void randomForm(Form form) {
        form.strengthMulti = pick(MULTIS);
        form.dexMulti = pick(MULTIS);
        form.willMulti = pick(MULTIS);
        FormMastery m = form.mastery;
        m.attributeMultiFlat = pick(MULTIS);
        m.attributeMultiPerLevel = signed(0.001f, 0.01f, 0.5f);
        m.attributeMultiMinOrMax = pick(MULTIS);
        m.powerPointMultiNormal = pick(MULTIS);
        m.powerPointMultiBasedOnPoints = pick(-1, 0, 0.5f, 2);
        m.absorptionEnabled = flip(2);
        m.absorptionMulti = pick(MULTIS);
        FormStackable s = form.stackable;
        s.uiStrength = pick(MULTIS);
        s.godStrength = pick(MULTIS);
        s.mysticStrength = pick(MULTIS);
        s.uiState2Factor = pick(MULTIS);
        s.majinStrength = pick(MULTIS);
        s.legendaryStrength = pick(MULTIS);
        s.divineStrength = pick(MULTIS);
        s.useMajinConfig = flip(2);
        s.useLegendaryConfig = flip(2);
        s.useDivineConfig = flip(2);
        s.kaiokenData.isUsingGlobalAttributeMultis = flip(2);
        s.kaiokenData.attributeMultiScalar = pick(MULTIS);
        for (int i = 0; i < 6; i++)
            s.kaiokenData.kaiokenMultis[i] = pick(MULTIS);
    }

    private static String status(boolean kaioken, boolean ui, boolean god, boolean mystic, boolean divine) {
        StringBuilder status = new StringBuilder(" ");
        boolean[] on = {kaioken, ui, god, mystic, divine};
        int[] ids = {DBCForm.Kaioken, DBCForm.UltraInstinct, DBCForm.GodOfDestruction, DBCForm.Mystic, DBCForm.Divine};
        String[] letters = {JRMCoreH.StusEfcts[5], JRMCoreH.StusEfcts[19], JRMCoreH.StusEfcts[20], JRMCoreH.StusEfcts[13], JRMCoreH.StusEfcts[17]};
        for (int i = 0; i < ids.length; i++) {
            if (on[i])
                status.append(letters[i]);
        }
        return status.toString();
    }

    private NBTTagCompound heated(float heat) {
        NBTTagCompound nbt = (NBTTagCompound) character.copy();
        nbt.setFloat("addonCurrentHeat", heat);
        nbt.setInteger("jrmcGyJ7dp", 0);
        return nbt;
    }

    /** Puts the player in this state and form. A negative level leaves the levels as they are. */
    private void enter(NBTTagCompound nbt, Form form, float level) {
        player.getEntityData().setTag("PlayerPersisted", nbt.copy());
        PlayerDBCInfo info = PlayerDataUtil.getDBCInfo(player);
        info.currentForm = form == null ? -1 : form.id;
        if (form != null && level >= 0)
            info.formLevels.put(form.id, level);
        DBCData data = DBCData.get(player);
        data.loadNBTData(false);
        data.saveNBTData(false);
    }

    /** A tick on which everything that runs every second is due. Never the same twice, which the handler would skip. */
    private void tick(ServerEventHandler handler) {
        int before = player.ticksExisted;
        player.ticksExisted = 20 * ++ticks;
        try {
            handler.handleFormProcesses(player);
        } finally {
            player.ticksExisted = before;
        }
    }

    private int attribute(int[] stats, int attribute, int state, int state2, int race, int release, int reserve, boolean legend,
                          boolean majin, boolean kaioken, boolean mystic, boolean ui, boolean god, String absorption) {
        DBCData data = DBCData.get(player);
        return JRMCoreH.getPlayerAttribute(player, stats, attribute, state, state2, race, data.RacialSkills, release, reserve,
            legend, majin, kaioken, mystic, ui, god, 1, data.Skills.split(","), false, absorption);
    }

    private static int index(Form[] forms, int id) {
        for (int i = 0; i < forms.length; i++) {
            if (forms[i].id == id)
                return i;
        }
        return id == -1 ? -1 : -2;
    }

    /** DBC's attribute multiplier by mastery of every state, as flat, per level and most, each with a copy of it. */
    private static Map<String[], String[]> masterySettings() {
        Map<String[], String[]> settings = new IdentityHashMap<>();
        Object[][] all = ReflectionHelper.getPrivateValue(JGConfigDBCFormMastery.class, null, "FormMasteries");
        for (Object[] race : all) {
            for (Object mastery : race) {
                if (mastery == null || ((JinRyuu.JRMCore.server.config.dbc.FormMastery) mastery).data.size() <= JGConfigDBCFormMastery.DATA_ID_DAMAGE_MULTI)
                    continue;
                String[] setting = (String[]) ((JinRyuu.JRMCore.server.config.dbc.FormMastery) mastery).data.get(JGConfigDBCFormMastery.DATA_ID_DAMAGE_MULTI);
                settings.put(setting, setting.clone());
            }
        }
        return settings;
    }

    /** Random mastery of the states. DBC finds a state by its place among the race's states and then those of all. */
    private void masterStates(NBTTagCompound nbt) {
        int race = nbt.getByte("jrmcRace");
        nbt.setString("jrmcFormMasteryRacial_" + JRMCoreH.Races[race], mastery(JRMCoreH.trans[race]));
        nbt.setString("jrmcFormMasteryNonRacial", mastery(JRMCoreH.transNonRacial));
    }

    private String mastery(String[] states) {
        StringJoiner mastery = new StringJoiner(";");
        for (String state : states)
            mastery.add(state + "," + (int) pick(0, 13, 50, 100));
        return mastery.toString();
    }

    private static void setDivineMulti(float value) {
        ReflectionHelper.setPrivateValue(ConfigDBCEffects.class, null, value, "divineMulti");
    }

    private static void setScaling(FormMastery mastery, String block, float flat, float perLevel, float minOrMax) {
        BiConsumer<String, Float> set = (part, value) -> {
            try {
                String name = switch (block) {
                    case "ppCost" -> part.equals("MultiFlat") ? "powerPointCostMultiFlat" : part.equals("MultiPerLevel") ? "powerPointCostPerLevel" : "powerPointCostMinOrMax";
                    default -> block + part;
                };
                FormMastery.class.getField(name).setFloat(mastery, value);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        };
        set.accept("MultiFlat", flat);
        set.accept("MultiPerLevel", perLevel);
        set.accept("MultiMinOrMax", minOrMax);
    }

    private static void setGain(FormMastery mastery, String type, String part, float value) {
        String name = type + switch (part) {
            case "gain" -> "Gain";
            case "multiDivPlus" -> "MultiDivPlus";
            case "flat" -> "MindBonusFlat";
            case "perMind" -> "MindBonusPerMind";
            default -> "MindBonusMax";
        };
        try {
            FormMastery.class.getField(name).setFloat(mastery, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private boolean flip(int oneIn) {
        return random.nextInt(oneIn) == 0;
    }

    private float pick(float... values) {
        return values[random.nextInt(values.length)];
    }

    private float signed(float... values) {
        return flip(8) ? 0 : pick(values) * (flip(2) ? -1 : 1);
    }

    private final class Table {
        private final String name;
        private final List<String> lines = new ArrayList<>();

        Table(String name, String columns) {
            this.name = name;
            lines.add(String.join("\t", columns.split(" ")));
        }

        void row(Object... values) {
            if (values.length != lines.get(0).split("\t").length)
                throw new IllegalStateException(name + " has " + lines.get(0).split("\t").length + " columns, not " + values.length);
            StringBuilder line = new StringBuilder();
            for (Object value : values)
                line.append(line.length() == 0 ? "" : "\t").append(value);
            lines.add(line.toString());
        }

        void save() {
            try {
                out.mkdirs();
                Files.write(new File(out, name + ".tsv").toPath(), lines, StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            report.add("      " + name + ": " + (lines.size() - 1) + " cases");
        }
    }
}
