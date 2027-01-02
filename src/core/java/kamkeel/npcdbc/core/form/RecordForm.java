package kamkeel.npcdbc.core.form;

import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.Field;
import kamkeel.npcdbc.core.record.Filing;
import kamkeel.npcdbc.core.record.Identified;
import kamkeel.npcdbc.core.record.InheritingResolver;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordType;
import kamkeel.npcdbc.core.record.RecordValues;
import kamkeel.npcdbc.core.record.Resolved;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * A form record, with the values of a new form in 1.2.1. Per race lists have DBC's
 * six races in order. A record's parent is inheritance; the form before this one is {@code previous}.
 */
public record RecordForm(RecordId id, ResourceKey key, String name, String menuName, Filing filing, FormRaces races, int timer, Links links,
                         Multipliers multipliers, Mastery mastery, Stacking stacking, Kaioken kaioken,
                         Map<String, Stat> stats, Map<String, Float> attributes, Map<String, Map<Integer, Float>> magic,
                         MagicData magicData, FormAppearance appearance, Map<String, FormAppearance> raceLooks) implements Identified {
    public static final int RACES = 6;
    /** A required state that isn't set. 1.2.1 holds any byte, also negative ones, which no state matches. */
    public static final int NO_STATE = Integer.MIN_VALUE;
    /** The value of a player's entry for a form that holds their mastery level. */
    public static final String LEVEL = "mastery";

    /** {@code requiredState} is {@link #NO_STATE} for a race without one. */
    public record Links(RecordId previous, RecordId next, boolean fromPreviousOnly, RecordId fusion, RecordId legendary,
                        RecordId divine, RecordId majin, int mindRequirement, List<Integer> requiredState,
                        boolean customStackable, List<Stack> stacks) {
    }

    /** With this form active, selecting {@code from} gives {@code to}. */
    public record Stack(RecordId from, RecordId to) {
    }

    public record Multipliers(float strength, float dexterity, float willpower) {
    }

    public record Scaling(float flat, float perLevel, float minOrMax) {
        public float at(float level) {
            return FormMasteryRules.scale(flat, perLevel, minOrMax, level);
        }
    }

    public record Gain(float gain, float multiDivPlus, float flat, float perMind, float max) {
        public float at(float level, int mind) {
            return FormMasteryRules.levelledGain(gain, multiDivPlus, level)
                * FormMasteryRules.mindMulti(mind, flat, perMind, max);
        }
    }

    /** A value and how mastery scales it. */
    public record Scaled(float value, Scaling scaling) {
        public float at(float level) {
            return value * scaling.at(level);
        }

    }

    /** {@code form} takes a form's mastery, {@code dbcForm} one of DBC's; neither is set as null and -1. */
    public record MasteryLink(RecordId form, int dbcForm) {
    }

    public record Mastery(float maxLevel, float instantUnlockLevel, Scaling attribute, Gain update, Gain attack,
                          Gain damaged, Gain fireKi, Scaled kiDrain, int kiDrainTimer, int maxHeat, Scaling heat,
                          int painTime, int painThreshold, Scaling pain, Scaled healthRequirement, Scaled dodge,
                          Scaled damageNegation, Scaled movementSpeed, Scaled tailCutChance, PowerPoints powerPoints,
                          Absorption absorption, Destroyer destroyer, List<MasteryLink> links) {
    }

    public record PowerPoints(boolean enabled, int cost, int growth, float multi, float multiPerPoint, Scaling costScaling) {
    }

    public record Absorption(boolean enabled, float multi) {
    }

    public record Destroyer(boolean enabled, Scaled kiDamage) {
    }

    /** Which of DBC's states stay on with the form, and what each multiplies. */
    public record Stacking(boolean vanilla, boolean kaioken, boolean ui, boolean god, boolean mystic, float uiStrength,
                           float godStrength, float mysticStrength, float legendaryStrength, float divineStrength,
                           float majinStrength, float uiState2Factor, boolean useLegendaryConfig, boolean useDivineConfig,
                           boolean useMajinConfig) {
    }

    /** An attribute multiplier that isn't set is NaN: a new form in 1.2.1 has DBC's own, see {@link #multis(float[])}. */
    public record Kaioken(float drain, boolean multipliesFormDrain, List<Float> balance, List<Float> strainedBalance,
                          boolean useDbcMultis, float scalar, List<Float> multis) {
        /** The form's multipliers for {@link FormStats#kaiokenMulti}, given DBC's {@code TransKaiDmg}. */
        public float[] multis(float[] dbc) {
            float[] own = new float[multis.size()];
            for (int level = 0; level < own.length; level++)
                own[level] = Float.isNaN(multis.get(level)) ? dbc[level + 1] : multis.get(level);
            return own;
        }
    }

    /**
     * What the form multiplies a speed by. {@code statistic} is Speed or FlySpeed, whose multiplier and bonus in
     * percent come on top of the mastery's movement speed.
     */
    public float speed(String statistic, float level) {
        float speed = mastery.movementSpeed().at(level);
        Stat stat = stats.get(statistic);
        return stat == null || !stat.enabled() ? speed : speed * stat.multiplier() + stat.bonus() * 0.01f;
    }

    /**
     * 1.2.1's {@code formMagicData}, which nothing reads yet: by CustomNPC+'s magic ID, and whether it replaces the
     * player's own magic.
     */
    public record MagicData(boolean overridesPlayer, Map<Integer, MagicShare> magics) {
    }

    public record MagicShare(float damage, float split) {
    }

    /** An enabled bonus and multiplier for one of DBC's statistics. */
    public record Stat(boolean enabled, int bonus, float multiplier) {
    }

    /** The statistics 1.2.1 can change, under its names. */
    public static final List<String> STATS = Collections.unmodifiableList(Arrays.asList("Melee", "Defense", "Body",
        "Stamina", "EnergyPower", "EnergyPool", "Speed", "RegenRateBody", "RegenRateStamina", "RegenRateEnergy", "FlySpeed"));

    private static final List<Field<?>> FIELDS = new ArrayList<>();

    static final Field<String> NAME = own(Field.text("name"));
    static final Field<String> MENU_NAME = own(Field.text("menuName", "§aNEW"));
    /** 1.2.1's one race, which counts while neither of the next two is set. See {@link FormRaces}. */
    static final Field<Integer> RACE = integer(InheritingResolver.RACE, -1);
    static final Field<Boolean> ANY_RACE = flag("anyRace", true);
    /** Race names separated by commas. */
    static final Field<String> RACE_NAMES = own(Field.text("races", ""));
    /** What some races look different in: entries with {@link #RACE_NAMES} and any fields of {@link FormAppearance}. */
    static final Field<List<String>> RACE_LOOKS = own(Field.list("raceLooks", entry -> entry.get(RACE_NAMES)));
    static final Field<Integer> TIMER = integer("timer", -1);

    static final Field<RecordId> PREVIOUS = own(Field.reference("previous"));
    static final Field<RecordId> NEXT = own(Field.reference("next"));
    static final Field<Boolean> FROM_PREVIOUS_ONLY = flag("fromParentOnly", true);
    static final Field<RecordId> FUSION = own(Field.reference("fusion"));
    static final Field<RecordId> LEGENDARY = own(Field.reference("legendary"));
    static final Field<RecordId> DIVINE = own(Field.reference("divine"));
    static final Field<RecordId> MAJIN = own(Field.reference("majin"));
    static final Field<Integer> MIND = integer("mindRequirement", 0);
    static final List<Field<Integer>> REQUIRED_STATE = perRace(race -> Field.integer("requiredForm." + race, NO_STATE, Integer.MIN_VALUE, Integer.MAX_VALUE));
    static final Field<Boolean> CUSTOM_STACKABLE = flag("customStackable", false);
    static final Field<List<Stack>> STACKS;

    static final Field<RecordId> STACK_FROM = Field.reference("from"), STACK_TO = Field.reference("to");

    static {
        STACKS = own(Field.list("stacks", entry -> new Stack(entry.get(STACK_FROM), entry.get(STACK_TO))));
    }

    static final Field<Float> STRENGTH = decimal("strMulti", 1);
    static final Field<Float> DEXTERITY = decimal("dexMulti", 1);
    static final Field<Float> WILLPOWER = decimal("willMulti", 1);

    static final Field<Float> MAX_LEVEL = decimal("maxLevel", 100);
    static final Field<Float> INSTANT_UNLOCK = decimal("instantTransformationUnlockLevel", -1);
    static final ScalingFields ATTRIBUTE = scaling("attributeMulti", 1, 0.01f, 1.5f);
    static final GainFields UPDATE = gain("updateGain", 0.01f);
    static final GainFields ATTACK = gain("attackGain", 0.03f);
    static final GainFields DAMAGED = gain("damagedGain", 0.03f);
    static final GainFields FIRE_KI = gain("fireKiGain", 0.03f);
    static final ScaledFields KI_DRAIN = scaled("kiDrain", 1, 1, -0.01f, 0.1f);
    static final Field<Integer> KI_DRAIN_TIMER = integer("kiDrainTimer", 100);
    static final Field<Integer> MAX_HEAT = integer("maxHeat", 0);
    static final ScalingFields HEAT = scaling("heatMulti", 1, -0.01f, 0);
    static final Field<Integer> PAIN_TIME = integer("painTime", 0);
    static final Field<Integer> PAIN_THRESHOLD = integer("painThreshold", 25);
    static final ScalingFields PAIN = scaling("painMulti", 1, -0.01f, 0);
    static final ScaledFields HEALTH_REQUIREMENT = scaled("healthRequirement", 100, 1, 0.01f, 5);
    static final ScaledFields DODGE = scaled("dodgeChance", 0, 1, 0.01f, 2);
    static final ScaledFields DAMAGE_NEGATION = scaled("damageNegation", 0, 1, 0.01f, 2);
    static final ScaledFields MOVEMENT_SPEED = scaled("movementSpeed", 1, 1, 0.01f, 1.5f);
    static final ScaledFields TAIL_CUT = scaled("tailCutChance", 100, 1, -0.01f, 0);
    static final Field<Boolean> POWER_POINTS = flag("powerPointEnabled", false);
    static final Field<Integer> POWER_POINT_COST = integer("powerPointCost", 100);
    static final Field<Integer> POWER_POINT_GROWTH = integer("powerPointGrowth", 0);
    static final Field<Float> POWER_POINT_MULTI = decimal("powerPointMultiNormal", 1);
    static final Field<Float> POWER_POINT_PER_POINT = decimal("powerPointMultiBasedOnPoints", -1);
    static final ScalingFields POWER_POINT_SCALING = scaling("powerPointCostMulti", 1, -0.01f, 0);
    static final Field<Boolean> ABSORPTION = flag("absorptionEnabled", false);
    static final Field<Float> ABSORPTION_MULTI = decimal("absorptionMulti", 1);
    static final Field<Boolean> DESTROYER = flag("destroyerEnabled", false);
    static final ScaledFields DESTROYER_DAMAGE = scaled("destroyerKiDamage", 0.8f, 1, 0.01f, 1.5f);
    static final List<Field<RecordId>> MASTERY_LINKS = perRace(race -> Field.reference("masteryLink." + race));
    static final List<Field<Integer>> DBC_MASTERY_LINKS = perRace(race -> Field.integer("dbcMasteryLink." + race, -1, Integer.MIN_VALUE, Integer.MAX_VALUE));

    static final Field<Boolean> VANILLA_STACKABLE = flag("vanillaStackable", false);
    static final Field<Boolean> KAIOKEN_STACKABLE = flag("kaiokenStackable", true);
    static final Field<Boolean> UI_STACKABLE = flag("uiStackable", true);
    static final Field<Boolean> GOD_STACKABLE = flag("godStackable", true);
    static final Field<Boolean> MYSTIC_STACKABLE = flag("mysticStackable", true);
    static final Field<Float> UI_STRENGTH = decimal("uiStrength", 1);
    static final Field<Float> GOD_STRENGTH = decimal("godStrength", 1);
    static final Field<Float> MYSTIC_STRENGTH = decimal("mysticStrength", 1);
    static final Field<Float> LEGENDARY_STRENGTH = decimal("legendaryStrength", 1);
    static final Field<Float> DIVINE_STRENGTH = decimal("divineStrength", 1);
    static final Field<Float> MAJIN_STRENGTH = decimal("majinStrength", 1);
    static final Field<Float> UI_STATE2_FACTOR = decimal("uiState2Factor", 1);
    static final Field<Boolean> USE_LEGENDARY_CONFIG = flag("useLegendaryConfig", false);
    static final Field<Boolean> USE_DIVINE_CONFIG = flag("useDivineConfig", false);
    static final Field<Boolean> USE_MAJIN_CONFIG = flag("useMajinConfig", false);

    static final Field<Float> KAIOKEN_DRAIN = decimal("kaiokenDrainMulti", 1);
    static final Field<Boolean> KAIOKEN_MULTIPLIES_DRAIN = flag("kaiokenMultipliesCurrentFormDrain", false);
    static final List<Field<Float>> KAIOKEN_BALANCE = perKaioken("kaiokenBalance", 1);
    static final List<Field<Float>> KAIOKEN_STRAINED_BALANCE = perKaioken("kaiokenStrainedBalance", 1);
    static final Field<Boolean> KAIOKEN_USE_DBC = flag("kaiokenUsingGlobal", false);
    static final Field<Float> KAIOKEN_SCALAR = decimal("kaiokenAttributeScalar", 1);
    static final List<Field<Float>> KAIOKEN_MULTIS = perKaioken("kaiokenMultis", Float.NaN);

    static final Map<String, StatFields> STAT_FIELDS = new LinkedHashMap<>();

    static {
        for (String stat : STATS)
            STAT_FIELDS.put(stat, new StatFields(flag("stat." + stat + ".enabled", false),
                integer("stat." + stat + ".bonus", 0), decimal("stat." + stat + ".multiplier", 1)));
    }

    static final Field<Float> ATTRIBUTE_VALUE = Field.decimal("value", 0, -Float.MAX_VALUE, Float.MAX_VALUE);
    static final Field<List<Map.Entry<String, Float>>> ATTRIBUTES = own(Field.list("attributes",
        entry -> new AbstractMap.SimpleImmutableEntry<>(entry.id(), entry.get(ATTRIBUTE_VALUE))));

    /** CustomNPC+'s magic attributes: its key for the attribute, such as {@code magic_damage}, and the magic's ID. */
    private record Magic(String attribute, int magic, float value) {
    }

    static final Field<String> MAGIC_ATTRIBUTE = Field.text("attribute");
    static final Field<Integer> MAGIC_ID = Field.integer("magic", -1, 0, Integer.MAX_VALUE);
    static final Field<Float> MAGIC_VALUE = Field.decimal("value", 0, -Float.MAX_VALUE, Float.MAX_VALUE);
    static final Field<List<Magic>> MAGIC = own(Field.list("magic",
        entry -> new Magic(entry.get(MAGIC_ATTRIBUTE), entry.get(MAGIC_ID), entry.get(MAGIC_VALUE))));

    static final Field<Boolean> MAGIC_OVERRIDE = flag("magicDataOverride", true);

    private record MagicDataEntry(int magic, MagicShare share) {
    }

    static final Field<Integer> DATA_ID = Field.integer("magic", -1, 0, Integer.MAX_VALUE);
    static final Field<Float> DATA_DAMAGE = Field.decimal("damage", 0, -Float.MAX_VALUE, Float.MAX_VALUE);
    static final Field<Float> DATA_SPLIT = Field.decimal("split", 0, -Float.MAX_VALUE, Float.MAX_VALUE);
    static final Field<List<MagicDataEntry>> MAGIC_DATA = own(Field.list("magicData",
        entry -> new MagicDataEntry(entry.get(DATA_ID), new MagicShare(entry.get(DATA_DAMAGE), entry.get(DATA_SPLIT)))));

    static {
        FIELDS.addAll(Filing.FIELDS);
        FIELDS.addAll(FormAppearance.fields());
    }

    public static final RecordType<RecordForm> TYPE = RecordType.of(RecordForm::new, FIELDS.toArray(new Field<?>[0]));

    /** How the form looks on a player of DBC's race {@code race}. */
    public FormAppearance appearance(int race) {
        return raceLooks.getOrDefault(FormRaces.name(race), appearance);
    }

    private RecordForm(RecordValues values) {
        this(values.id(), values.key(), Objects.toString(values.get(NAME), values.key().toString()), values.get(MENU_NAME),
            Filing.read(values), races(values), values.get(TIMER), links(values),
            new Multipliers(values.get(STRENGTH), values.get(DEXTERITY), values.get(WILLPOWER)), mastery(values),
            stacking(values), kaioken(values), stats(values), attributes(values), magic(values),
            magicData(values), FormAppearance.read(values), raceLooks(values));
    }

    private static FormRaces races(RecordValues values) {
        FormRaces legacy = FormRaces.legacy(values.get(RACE));
        Set<String> names = values.isSet(RACE_NAMES) ? FormAppearance.names(values.get(RACE_NAMES)) : legacy.names();
        boolean any = values.isSet(ANY_RACE) ? values.get(ANY_RACE) : !values.isSet(RACE_NAMES) && legacy.any();
        return new FormRaces(any, names);
    }

    /** By race name. A race in several entries, such as a parent's and a child's, gets all of them, later over earlier. */
    private static Map<String, FormAppearance> raceLooks(RecordValues values) {
        List<String> listed = values.get(RACE_LOOKS);
        Map<String, List<Resolved.Entry>> byRace = new LinkedHashMap<>();
        List<Resolved.Entry> entries = values.entries(RACE_LOOKS.name());
        for (int i = 0; i < entries.size(); i++) {
            for (String race : FormAppearance.names(listed.get(i)))
                byRace.computeIfAbsent(race, name -> new ArrayList<>()).add(entries.get(i));
        }
        Map<String, FormAppearance> looks = new LinkedHashMap<>();
        byRace.forEach((race, own) -> looks.put(race, FormAppearance.read(values.over(own))));
        return Collections.unmodifiableMap(looks);
    }

    private static Links links(RecordValues values) {
        return new Links(values.get(PREVIOUS), values.get(NEXT), values.get(FROM_PREVIOUS_ONLY), values.get(FUSION),
            values.get(LEGENDARY), values.get(DIVINE), values.get(MAJIN), values.get(MIND), all(values, REQUIRED_STATE),
            values.get(CUSTOM_STACKABLE), values.get(STACKS));
    }

    private static Mastery mastery(RecordValues values) {
        List<MasteryLink> links = new ArrayList<>();
        for (int race = 0; race < RACES; race++)
            links.add(new MasteryLink(values.get(MASTERY_LINKS.get(race)), values.get(DBC_MASTERY_LINKS.get(race))));
        return new Mastery(values.get(MAX_LEVEL), values.get(INSTANT_UNLOCK), ATTRIBUTE.read(values), UPDATE.read(values),
            ATTACK.read(values), DAMAGED.read(values), FIRE_KI.read(values), KI_DRAIN.read(values),
            values.get(KI_DRAIN_TIMER), values.get(MAX_HEAT), HEAT.read(values), values.get(PAIN_TIME),
            values.get(PAIN_THRESHOLD), PAIN.read(values), HEALTH_REQUIREMENT.read(values), DODGE.read(values),
            DAMAGE_NEGATION.read(values), MOVEMENT_SPEED.read(values), TAIL_CUT.read(values),
            new PowerPoints(values.get(POWER_POINTS), values.get(POWER_POINT_COST), values.get(POWER_POINT_GROWTH),
                values.get(POWER_POINT_MULTI), values.get(POWER_POINT_PER_POINT), POWER_POINT_SCALING.read(values)),
            new Absorption(values.get(ABSORPTION), values.get(ABSORPTION_MULTI)),
            new Destroyer(values.get(DESTROYER), DESTROYER_DAMAGE.read(values)), Collections.unmodifiableList(links));
    }

    private static Stacking stacking(RecordValues values) {
        return new Stacking(values.get(VANILLA_STACKABLE), values.get(KAIOKEN_STACKABLE), values.get(UI_STACKABLE),
            values.get(GOD_STACKABLE), values.get(MYSTIC_STACKABLE), values.get(UI_STRENGTH), values.get(GOD_STRENGTH),
            values.get(MYSTIC_STRENGTH), values.get(LEGENDARY_STRENGTH), values.get(DIVINE_STRENGTH),
            values.get(MAJIN_STRENGTH), values.get(UI_STATE2_FACTOR), values.get(USE_LEGENDARY_CONFIG),
            values.get(USE_DIVINE_CONFIG), values.get(USE_MAJIN_CONFIG));
    }

    private static Kaioken kaioken(RecordValues values) {
        return new Kaioken(values.get(KAIOKEN_DRAIN), values.get(KAIOKEN_MULTIPLIES_DRAIN), all(values, KAIOKEN_BALANCE),
            all(values, KAIOKEN_STRAINED_BALANCE), values.get(KAIOKEN_USE_DBC), values.get(KAIOKEN_SCALAR),
            all(values, KAIOKEN_MULTIS));
    }

    private static Map<String, Stat> stats(RecordValues values) {
        Map<String, Stat> stats = new LinkedHashMap<>();
        STAT_FIELDS.forEach((name, fields) -> stats.put(name,
            new Stat(values.get(fields.enabled()), values.get(fields.bonus()), values.get(fields.multiplier()))));
        return Collections.unmodifiableMap(stats);
    }

    private static Map<String, Float> attributes(RecordValues values) {
        Map<String, Float> attributes = new LinkedHashMap<>();
        for (var attribute : values.get(ATTRIBUTES))
            attributes.put(attribute.getKey(), attribute.getValue());
        return Collections.unmodifiableMap(attributes);
    }

    private static Map<String, Map<Integer, Float>> magic(RecordValues values) {
        Map<String, Map<Integer, Float>> magic = new LinkedHashMap<>();
        for (Magic each : values.get(MAGIC)) {
            if (each.attribute() != null && each.magic() >= 0)
                magic.computeIfAbsent(each.attribute(), attribute -> new LinkedHashMap<>()).put(each.magic(), each.value());
        }
        magic.replaceAll((attribute, byMagic) -> Collections.unmodifiableMap(byMagic));
        return Collections.unmodifiableMap(magic);
    }

    private static MagicData magicData(RecordValues values) {
        Map<Integer, MagicShare> magics = new LinkedHashMap<>();
        for (MagicDataEntry entry : values.get(MAGIC_DATA)) {
            if (entry.magic() >= 0)
                magics.put(entry.magic(), entry.share());
        }
        return new MagicData(values.get(MAGIC_OVERRIDE), Collections.unmodifiableMap(magics));
    }

    record ScalingFields(Field<Float> flat, Field<Float> perLevel, Field<Float> minOrMax) {
        Scaling read(RecordValues values) {
            return new Scaling(values.get(flat), values.get(perLevel), values.get(minOrMax));
        }
    }

    record ScaledFields(Field<Float> value, ScalingFields scaling) {
        Scaled read(RecordValues values) {
            return new Scaled(values.get(value), scaling.read(values));
        }
    }

    record GainFields(Field<Float> gain, Field<Float> multiDivPlus, Field<Float> flat, Field<Float> perMind,
                              Field<Float> max) {
        Gain read(RecordValues values) {
            return new Gain(values.get(gain), values.get(multiDivPlus), values.get(flat), values.get(perMind), values.get(max));
        }
    }

    record StatFields(Field<Boolean> enabled, Field<Integer> bonus, Field<Float> multiplier) {
    }

    private static <T> Field<T> own(Field<T> field) {
        FIELDS.add(field);
        return field;
    }

    private static Field<Float> decimal(String name, float fallback) {
        return own(Field.decimal(name, fallback, -Float.MAX_VALUE, Float.MAX_VALUE));
    }

    private static Field<Integer> integer(String name, int fallback) {
        return own(Field.integer(name, fallback, Integer.MIN_VALUE, Integer.MAX_VALUE));
    }

    private static Field<Boolean> flag(String name, boolean fallback) {
        return own(Field.flag(name, fallback));
    }

    private static ScalingFields scaling(String name, float flat, float perLevel, float minOrMax) {
        return new ScalingFields(decimal(name + ".flat", flat), decimal(name + ".perLevel", perLevel),
            decimal(name + ".minOrMax", minOrMax));
    }

    private static ScaledFields scaled(String name, float value, float flat, float perLevel, float minOrMax) {
        return new ScaledFields(decimal(name, value), scaling(name + "Multi", flat, perLevel, minOrMax));
    }

    private static GainFields gain(String name, float gain) {
        return new GainFields(decimal(name + ".gain", gain), decimal(name + ".multiDivPlus", 100), decimal(name + ".flat", 1),
            decimal(name + ".perMind", 0.001f), decimal(name + ".max", 5));
    }

    private static <T> List<Field<T>> perRace(Function<Integer, Field<T>> field) {
        List<Field<T>> fields = new ArrayList<>();
        for (int race = 0; race < RACES; race++)
            fields.add(own(field.apply(race)));
        return fields;
    }

    /** One for each of DBC's six Kaioken levels, counted from 0. */
    private static List<Field<Float>> perKaioken(String name, float fallback) {
        List<Field<Float>> fields = new ArrayList<>();
        for (int level = 0; level < 6; level++)
            fields.add(decimal(name + "." + level, fallback));
        return fields;
    }

    private static <T> List<T> all(RecordValues values, List<Field<T>> fields) {
        List<T> all = new ArrayList<>();
        for (Field<T> field : fields)
            all.add(values.get(field));
        return Collections.unmodifiableList(all);
    }
}
