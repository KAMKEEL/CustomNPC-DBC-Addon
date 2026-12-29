package kamkeel.npcdbc.data.dbcdata;

import JinRyuu.JRMCore.JRMCoreH;
import cpw.mods.fml.relauncher.Side;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.packets.player.DBCSetFlight;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

/**
 * A player's DBC values. With CustomNPC+ every instance is a {@code DBCData}, which adds forms, auras, outlines and custom skills.
 * This class must not read, write or remove their tags: a player who plays without CustomNPC+ for a while would lose them.
 */
public class DBCPlayerData {
    public final Side side;
    public EntityPlayer player;

    // Original DBC
    public int STR, DEX, CON, WIL, MND, SPI, TP, Body, Ki, Stamina, KOforXSeconds, Rage, Heat, Pain, AuraColor, ArcReserve, hasSSJ4;
    public byte Class, Race, Powertype, Accept, State, State2, Release, Alignment, Tail;
    public boolean Alive, isKO;
    public String Skills = "", RacialSkills = "", StatusEffects = "", Settings = "", FormMasteryRacial = "", FormMasteryNR = "", DNS = "", DNSHair = "", MajinAbsorptionData = "", Fusion = "";

    // NON VANILLA DBC
    public float baseFlightSpeed = 1.0f, dynamicFlightSpeed = 1.0f, sprintSpeed = 1.0f;
    public int flightSpeedRelease = 100;
    public boolean isFlying, flightEnabled = true, flightGravity = true;
    public boolean isFnPressed;

    protected DBCPlayerData() {
        this.side = Side.SERVER;
    }

    /** Doesn't load anything yet: a subclass sets its own fields only after this. */
    protected DBCPlayerData(EntityPlayer player) {
        this.player = player;
        this.side = player.worldObj.isRemote ? Side.CLIENT : Side.SERVER;
    }

    /** For {@link kamkeel.npcdbc.hook.Hooks#PLAYER_DATA}. Empty on a client, because the server has no packet for it without CustomNPC+. */
    public static DBCPlayerData withoutCustomNpcs(EntityPlayer player) {
        DBCPlayerData data = new DBCPlayerData(player);
        if (data.side == Side.SERVER)
            data.loadNBTData(false);
        return data;
    }

    protected String persistedTag() {
        return EntityPlayer.PERSISTED_NBT_TAG;
    }

    public NBTTagCompound getRawCompound() {
        return this.player.getEntityData().getCompoundTag(persistedTag());
    }

    public NBTTagCompound saveFromNBT(NBTTagCompound comp) {
        comp.setInteger("jrmcStrI", STR);
        comp.setInteger("jrmcDexI", DEX);
        comp.setInteger("jrmcCnsI", CON);
        comp.setInteger("jrmcWilI", WIL);
        comp.setInteger("jrmcIntI", MND);
        comp.setInteger("jrmcCncI", SPI);
        comp.setInteger("jrmcEnrgy", Ki);
        comp.setInteger("jrmcStamina", Stamina);
        comp.setInteger("jrmcBdy", Body);
        comp.setInteger("jrmcHar4va", KOforXSeconds);
        comp.setInteger("jrmcSaiRg", Rage);
        comp.setInteger("jrmcEf8slc", Heat);
        comp.setInteger("jrmcGyJ7dp", Pain);
        comp.setInteger("jrmcAuraColor", AuraColor);
        comp.setInteger("jrmcArcRsrv", ArcReserve);
        comp.setInteger("jrmcAfGFtStFT", hasSSJ4);
        comp.setInteger("jrmcTpint", TP);

        comp.setByte("jrmcState", State);
        comp.setByte("jrmcState2", State2);
        comp.setByte("jrmcRelease", Release);
        comp.setByte("jrmcPwrtyp", Powertype);
        comp.setByte("jrmcRace", Race);
        comp.setByte("jrmcClass", Class);
        comp.setByte("jrmcAccept", Accept);
        comp.setByte("jrmcAlign", Alignment);
        comp.setByte("jrmcTlmd", Tail);

        comp.setString("jrmcStatusEff", StatusEffects);
        comp.setString("jrmcSSltX", RacialSkills);
        comp.setString("jrmcSSlts", Skills);
        comp.setString("jrmcSettings", Settings);
        comp.setString("jrmcFormMasteryRacial_" + JRMCoreH.Races[Race], FormMasteryRacial);
        comp.setString("jrmcFormMasteryNonRacial", FormMasteryNR);
        comp.setString("jrmcDNS", DNS);
        comp.setString("jrmcDNSH", DNSHair);
        comp.setString("jrmcMajinAbsorptionData", MajinAbsorptionData);
        comp.setString("jrmcFuzion", Fusion);

        comp.setFloat("DBCBaseFlightSpeed", baseFlightSpeed);
        comp.setFloat("DBCDynamicFlightSpeed", dynamicFlightSpeed);
        comp.setFloat("DBCSprintSpeed", sprintSpeed);
        comp.setInteger("DBCFlightSpeedRelease", flightSpeedRelease);
        comp.setBoolean("DBCisFlying", isFlying);
        comp.setBoolean("DBCFlightEnabled", flightEnabled);
        comp.setBoolean("DBCFlightGravity", flightGravity);

        comp.setBoolean("DBCIsFnPressed", isFnPressed);
        return comp;
    }

    public void loadFromNBT(NBTTagCompound c) {
        STR = c.getInteger("jrmcStrI");
        DEX = c.getInteger("jrmcDexI");
        CON = c.getInteger("jrmcCnsI");
        WIL = c.getInteger("jrmcWilI");
        MND = c.getInteger("jrmcIntI");
        SPI = c.getInteger("jrmcCncI");
        Ki = c.getInteger("jrmcEnrgy");
        Stamina = c.getInteger("jrmcStamina");
        Body = c.getInteger("jrmcBdy");
        KOforXSeconds = c.getInteger("jrmcHar4va");
        Rage = c.getInteger("jrmcSaiRg");
        Heat = c.getInteger("jrmcEf8slc");
        Pain = c.getInteger("jrmcGyJ7dp");
        isKO = c.getInteger("jrmcHar4va") > 0;
        hasSSJ4 = c.getInteger("jrmcAfGFtStFT");
        AuraColor = c.getInteger("jrmcAuraColor");
        ArcReserve = c.getInteger("jrmcArcRsrv");
        TP = c.getInteger("jrmcTpint");

        State = c.getByte("jrmcState");
        State2 = c.getByte("jrmcState2");
        Release = c.getByte("jrmcRelease");
        Powertype = c.getByte("jrmcPwrtyp");
        Race = c.getByte("jrmcRace");
        Class = c.getByte("jrmcClass");
        Accept = c.getByte("jrmcAccept");
        Alignment = c.getByte("jrmcAlign");
        Tail = c.getByte("jrmcTlmd");

        StatusEffects = c.getString("jrmcStatusEff");
        RacialSkills = c.getString("jrmcSSltX");
        Skills = c.getString("jrmcSSlts");
        Settings = c.getString("jrmcSettings");
        FormMasteryRacial = c.getString("jrmcFormMasteryRacial_" + JRMCoreH.Races[Race]);
        FormMasteryNR = c.getString("jrmcFormMasteryNonRacial");
        DNS = c.getString("jrmcDNS");
        DNSHair = c.getString("jrmcDNSH");
        MajinAbsorptionData = c.getString("jrmcMajinAbsorptionData");
        Fusion = c.getString("jrmcFuzion");

        isFlying = c.getBoolean("DBCisFlying");

        if (!c.hasKey("DBCBaseFlightSpeed"))
            c.setFloat("DBCBaseFlightSpeed", baseFlightSpeed);
        baseFlightSpeed = c.getFloat("DBCBaseFlightSpeed");

        if (!c.hasKey("DBCDynamicFlightSpeed"))
            c.setFloat("DBCDynamicFlightSpeed", dynamicFlightSpeed);
        dynamicFlightSpeed = c.getFloat("DBCDynamicFlightSpeed");

        if (!c.hasKey("DBCSprintSpeed"))
            c.setFloat("DBCSprintSpeed", sprintSpeed);
        sprintSpeed = c.getFloat("DBCSprintSpeed");

        if (!c.hasKey("DBCFlightSpeedRelease"))
            c.setInteger("DBCFlightSpeedRelease", flightSpeedRelease);
        flightSpeedRelease = c.getInteger("DBCFlightSpeedRelease");

        if (!c.hasKey("DBCFlightEnabled"))
            c.setBoolean("DBCFlightEnabled", flightEnabled);
        flightEnabled = c.getBoolean("DBCFlightEnabled");

        if (!c.hasKey("DBCFlightGravity"))
            c.setBoolean("DBCFlightGravity", flightGravity);
        flightGravity = c.getBoolean("DBCFlightGravity");

        if (!c.hasKey("DBCIsFnPressed"))
            c.setBoolean("DBCIsFnPressed", isFnPressed);
        isFnPressed = c.getBoolean("DBCIsFnPressed");
    }

    public void saveNBTData(boolean syncTracking) {
        this.player.getEntityData().setTag(persistedTag(), saveFromNBT(getRawCompound()));
        if (syncTracking)
            syncTracking();
    }

    public void loadNBTData(boolean syncALL) {
        loadFromNBT(getRawCompound());
        if (syncALL)
            syncTracking();
    }

    /** Does nothing here: only a client with CustomNPC+ uses these values. */
    public void syncTracking() {
    }

    /**
     * Sync a mirrored Java field from the raw NBT compound after a packet update.
     * Called by DBCSetValPacket.receiveData to keep Java fields in sync with NBT.
     */
    public void syncFieldFromNBT(String tag) {
        NBTTagCompound c = getRawCompound();
        switch (tag) {
            case "DBCisFlying":
                isFlying = c.getBoolean("DBCisFlying");
                break;
            case "DBCIsFnPressed":
                isFnPressed = c.getBoolean("DBCIsFnPressed");
                break;
            case "DBCFlightEnabled":
                flightEnabled = c.getBoolean("DBCFlightEnabled");
                break;
            case "DBCFlightGravity":
                flightGravity = c.getBoolean("DBCFlightGravity");
                break;
        }
    }

    // Get all Necessary Charging Information
    public void loadCharging() {
        NBTTagCompound dbc = getRawCompound();
        Skills = dbc.getString("jrmcSSlts");
        Release = dbc.getByte("jrmcRelease");
        isFnPressed = dbc.getBoolean("DBCIsFnPressed");
    }

    public boolean containsSE(int id) {
        return JRMCoreH.StusEfcts(id, StatusEffects);
    }

    public String setSE(int id, boolean bo) {
        return JRMCoreH.StusEfcts(id, StatusEffects, getRawCompound(), bo);
    }

    public boolean settingOn(int id) {
        return JRMCoreH.PlyrSettingsB(getRawCompound(), id);
    }

    public boolean settingIsValue(int id, int value) {
        return JRMCoreH.PlyrSettingsI(getRawCompound(), id, value);
    }

    public void setSetting(int id, int value) {
        JRMCoreH.PlyrSettingsSet(getRawCompound(), id, value);
    }

    public boolean isChargingKi() {
        return containsSE(4);
    }

    public boolean hasTail() {
        if (DBCRace.isSaiyan(Race))
            return Tail == -1 || Tail == 0 || Tail == 1;
        else if (Race == DBCRace.ARCOSIAN)
            return true;

        return false;
    }

    public void setFlight(boolean flightOn) {
        DBCPacketHandler.Instance.sendToPlayer(new DBCSetFlight(flightOn), (EntityPlayerMP) player);
    }

    public byte getRace() {
        return Race;
    }

    public byte getRelease() {
        return Release;
    }

    public byte getState() {
        return State;
    }

    public byte getState2() {
        return State2;
    }

    public int getAuraColor() {
        return AuraColor > 0 ? AuraColor : JRMCoreH.Algnmnt_rc(Alignment);
    }

    public int getPlayerLevel() {
        return JRMCoreH.getPlayerLevel(STR + DEX + CON + WIL + MND + SPI);
    }

    public int getUsedMind() {
        int[][] rSklsMR = (int[][]) null;
        int[][] cSklsMR = (int[][]) null;
        String[] cSkls;
        String[] skls;
        int[][] sklsMR;


        if (JRMCoreH.isPowerTypeChakra(this.Powertype)) {
            cSkls = JRMCoreH.ncCSkls;
            cSklsMR = JRMCoreH.NCRacialSkillMindCost;
            skls = JRMCoreH.NCSkillIDs;
            sklsMR = JRMCoreH.NCSkillMindCost;
        } else {
            rSklsMR = JRMCoreH.DBCRacialSkillMindCost;
            cSkls = JRMCoreH.vlblCSkls;
            skls = JRMCoreH.DBCSkillsIDs;
            sklsMR = JRMCoreH.DBCSkillMindCost;
        }

        int mindSpentOnSkills = JRMCoreH.skillSlot_SpentMindRequirement(this.Skills.split(","), skls, sklsMR);
        int mindSpentOnRacialForms = JRMCoreH.skillSlot_SpentMindRequirement_X(this.RacialSkills, this.Race, rSklsMR);
        int raceStuff = JRMCoreH.skillSlot_SpentMindRequirement(this.getRawCompound().getString("jrmcSSltY"), cSkls, cSklsMR);
        int addonTakenAwayMind = calculateMindBonuses();

        return mindSpentOnSkills + mindSpentOnRacialForms + raceStuff - addonTakenAwayMind;
    }

    public int getAvailableMind() {
        return this.MND - this.getUsedMind();
    }

    /** What forms and custom skills take from the player's mind, as a negative number. */
    public int calculateMindBonuses() {
        return 0;
    }
}
