package kamkeel.npcdbc.data.dbcdata;

import JinRyuu.JRMCore.JRMCoreH;
import JinRyuu.JRMCore.JRMCoreHDBC;
import JinRyuu.JRMCore.server.config.dbc.JGConfigUltraInstinct;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import kamkeel.npcdbc.constants.DBCForm;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.data.PlayerBonus;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.network.DBCNetwork;
import kamkeel.npcdbc.network.packets.player.DBCSetFlight;
import net.minecraft.entity.Entity;
import kamkeel.npcdbc.form.PlayerForms;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static kamkeel.npcdbc.constants.DBCForm.ArcoGod;
import static kamkeel.npcdbc.constants.DBCForm.BlueEvo;
import static kamkeel.npcdbc.constants.DBCForm.Divine;
import static kamkeel.npcdbc.constants.DBCForm.FinalForm;
import static kamkeel.npcdbc.constants.DBCForm.FirstForm;
import static kamkeel.npcdbc.constants.DBCForm.GodOfDestruction;
import static kamkeel.npcdbc.constants.DBCForm.HumanBuffed;
import static kamkeel.npcdbc.constants.DBCForm.HumanFullRelease;
import static kamkeel.npcdbc.constants.DBCForm.HumanGod;
import static kamkeel.npcdbc.constants.DBCForm.Kaioken;
import static kamkeel.npcdbc.constants.DBCForm.MajinEvil;
import static kamkeel.npcdbc.constants.DBCForm.MajinFullPower;
import static kamkeel.npcdbc.constants.DBCForm.MajinGod;
import static kamkeel.npcdbc.constants.DBCForm.MajinPure;
import static kamkeel.npcdbc.constants.DBCForm.MasteredSuperSaiyan;
import static kamkeel.npcdbc.constants.DBCForm.Minimal;
import static kamkeel.npcdbc.constants.DBCForm.Mystic;
import static kamkeel.npcdbc.constants.DBCForm.NamekFullRelease;
import static kamkeel.npcdbc.constants.DBCForm.NamekGiant;
import static kamkeel.npcdbc.constants.DBCForm.NamekGod;
import static kamkeel.npcdbc.constants.DBCForm.SecondForm;
import static kamkeel.npcdbc.constants.DBCForm.SuperForm;
import static kamkeel.npcdbc.constants.DBCForm.SuperSaiyan;
import static kamkeel.npcdbc.constants.DBCForm.SuperSaiyan2;
import static kamkeel.npcdbc.constants.DBCForm.SuperSaiyan3;
import static kamkeel.npcdbc.constants.DBCForm.SuperSaiyan4;
import static kamkeel.npcdbc.constants.DBCForm.SuperSaiyanBlue;
import static kamkeel.npcdbc.constants.DBCForm.SuperSaiyanG2;
import static kamkeel.npcdbc.constants.DBCForm.SuperSaiyanG3;
import static kamkeel.npcdbc.constants.DBCForm.SuperSaiyanGod;
import static kamkeel.npcdbc.constants.DBCForm.ThirdForm;
import static kamkeel.npcdbc.constants.DBCForm.UltimateForm;
import static kamkeel.npcdbc.constants.DBCForm.UltraInstinct;

/**
 * A player's DBC values. With CustomNPC+ every instance is a {@code DBCData}, which adds forms, auras, outlines and custom skills.
 * This class must not read, write or remove their tags: a player who plays without CustomNPC+ for a while would lose them.
 */
public class DBCPlayerData {
    private static final String KEPT = "npcdbc:playerData";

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

    /**
     * Client-side bonus store. Needed for proper Battle Power calculations on the client.
     * <p>
     * Server-side stores them in BonusController
     */
    @SideOnly(Side.CLIENT)
    public Map<String, PlayerBonus> currentBonuses;

    public DBCDataStats stats = new DBCDataStats(this);
    public DBCDataBonus bonus = new DBCDataBonus(this);

    protected DBCPlayerData() {
        this.side = Side.SERVER;
    }

    /** Doesn't load anything yet: a subclass sets its own fields only after this. */
    protected DBCPlayerData(EntityPlayer player) {
        this.player = player;
        this.side = player.worldObj.isRemote ? Side.CLIENT : Side.SERVER;
    }

    /** For {@link kamkeel.npcdbc.hook.Hooks#PLAYER_DATA}. Always the same object for a player entity, on the server loaded again on each call. Empty on a client, because the server has no packet for it without CustomNPC+. */
    public static DBCPlayerData withoutCustomNpcs(EntityPlayer player) {
        IExtendedEntityProperties kept = player.getExtendedProperties(KEPT);
        if (kept == null)
            player.registerExtendedProperties(KEPT, kept = new Kept(new DBCPlayerData(player)));
        DBCPlayerData data = ((Kept) kept).data;
        // A player who leaves the End is a new entity with the old one's properties
        data.player = player;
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

    public boolean isForm(int dbcForm) {
        switch (dbcForm) {
            case DBCForm.Base:
                return State == 0 && !isForm(DBCForm.Kaioken) && !isForm(DBCForm.UltraInstinct) && !isForm(DBCForm.GodOfDestruction) && !isForm(DBCForm.Mystic);
            case DBCForm.Kaioken:
                return State2 > 0 && JRMCoreH.StusEfcts(5, StatusEffects);
            case DBCForm.UltraInstinct:
                return State2 > 0 && JRMCoreH.StusEfcts(19, StatusEffects) && !JRMCoreH.StusEfcts(5, StatusEffects);
            case DBCForm.MasteredUltraInstinct:
                return isForm(DBCForm.UltraInstinct) && JGConfigUltraInstinct.CONFIG_UI_LEVELS >= State2 ? JGConfigUltraInstinct.CONFIG_UI_HAIR_WHITE[State2 - 1] : false;
            case DBCForm.GodOfDestruction:
                return JRMCoreH.StusEfcts(20, StatusEffects);
            case DBCForm.Mystic:
                return JRMCoreH.StusEfcts(13, StatusEffects);
            //the following doesn't count as "forms" but they can be checked from this method as well
            case DBCForm.Legendary:
                return JRMCoreH.StusEfcts(14, StatusEffects);
            case DBCForm.Divine:
                return JRMCoreH.StusEfcts(17, StatusEffects);
            case DBCForm.Majin:
                return JRMCoreH.StusEfcts(12, StatusEffects);
            default:
                return false;
        }
    }

    public boolean hasForm(int dbcForm) {
        if (dbcForm == DBCForm.Kaioken)
            return JRMCoreH.SklLvl(8) > 0;
        if (dbcForm == DBCForm.UltraInstinct)
            if (dbcForm == DBCForm.MasteredUltraInstinct)
                return JRMCoreH.SklLvl(16) > 0;
        if (dbcForm == DBCForm.GodOfDestruction)
            return JRMCoreH.SklLvl(18) > 0;
        if (dbcForm == DBCForm.Mystic)
            return JRMCoreH.SklLvl(10) > 0;

        int racialSkill = JRMCoreH.SklLvlX(Powertype, RacialSkills) - 1;
        int godSkill = JRMCoreH.SklLvl(9);
        switch (Race) {
            case 0:
                switch (dbcForm) {
                    case HumanFullRelease:
                        return racialSkill >= 1;
                    case HumanBuffed:
                        return racialSkill >= 2;
                    case HumanGod:
                        return racialSkill >= 2 && godSkill >= 1;
                }
                return false;

            case 1:
            case 2:
                switch (dbcForm) {
                    case SuperSaiyan:
                        return racialSkill >= 1 && racialSkill < 4;
                    case SuperSaiyanG2:
                        return racialSkill >= 2;
                    case SuperSaiyanG3:
                        return racialSkill >= 3;
                    case MasteredSuperSaiyan:
                        return racialSkill >= 4;
                    case SuperSaiyan2:
                        return racialSkill >= 5;
                    case SuperSaiyan3:
                        return racialSkill >= 6;
                    case SuperSaiyan4:
                        return racialSkill >= 7 && hasSSJ4 > 0 && hasTail();

                    case SuperSaiyanGod:
                        return racialSkill >= 5 && godSkill >= 1;
                    case SuperSaiyanBlue:
                        return racialSkill >= 5 && godSkill >= 2;
                    case BlueEvo:
                        return racialSkill >= 5 && godSkill >= 3;
                    default:
                        return false;
                }
            case 3:
                switch (dbcForm) {
                    case NamekFullRelease:
                        return racialSkill >= 1;
                    case NamekGiant:
                        return racialSkill >= 2;
                    case NamekGod:
                        return racialSkill >= 2 && godSkill >= 1;
                }
                return false;

            case 4:
                switch (dbcForm) {
                    case Minimal:
                    case FirstForm:
                    case SecondForm:
                    case ThirdForm:
                    case FinalForm:
                        return true;
                    case SuperForm:
                        return racialSkill >= 3;
                    case UltimateForm:
                        return racialSkill >= 6;
                    case ArcoGod:
                        return racialSkill >= 6 && godSkill >= 1;
                }
                return false;

            case 5:
                switch (dbcForm) {
                    case MajinEvil:
                        return racialSkill >= 2;
                    case MajinFullPower:
                        return racialSkill >= 3;
                    case MajinPure:
                        return racialSkill >= 5;
                    case MajinGod:
                        return racialSkill >= 5 && godSkill >= 1;
                }
                return false;

            default:
                return false;
        }
    }

    public boolean isDBCFormUnlocked(int formID) {
        return getUnlockedDBCFormsMap().containsKey(formID);
    }

    public HashMap<Integer, String> getUnlockedDBCFormsMap() {
        HashMap<Integer, String> dbcForms = new LinkedHashMap<>();
        int race = Race;
        int racialSkill = JRMCoreH.SklLvlX(1, RacialSkills) - 1;
        int godSkill = JRMCoreH.SklLvl(9);

        if (race == DBCRace.HUMAN) {
            if (racialSkill >= 1)
                dbcForms.put(HumanBuffed, "§3Buffed");
            if (racialSkill >= 2)
                dbcForms.put(HumanFullRelease, "§4Full Release");

            if (racialSkill >= 2 && godSkill >= 1)
                dbcForms.put(HumanGod, "§cGod");
        } else if (race == DBCRace.SAIYAN || race == DBCRace.HALFSAIYAN) {
            if (racialSkill >= 1 && racialSkill < 4)
                dbcForms.put(SuperSaiyan, "§eSuper Saiyan");
            if (racialSkill >= 4)
                dbcForms.put(MasteredSuperSaiyan, "§eSuper Saiyan (FP)");
            if (racialSkill >= 2)
                dbcForms.put(SuperSaiyanG2, "§eSuper Saiyan G2");
            if (racialSkill >= 3)
                dbcForms.put(SuperSaiyanG3, "§eSuper Saiyan G3");
            if (racialSkill >= 5)
                dbcForms.put(SuperSaiyan2, "§eSuper Saiyan 2");
            if (racialSkill >= 6)
                dbcForms.put(SuperSaiyan3, "§eSuper Saiyan 3");
            if (racialSkill >= 7 && hasSSJ4 > 0 && hasTail())
                dbcForms.put(SuperSaiyan4, "§4Super Saiyan 4");
            if (racialSkill >= 5 && godSkill >= 1)
                dbcForms.put(SuperSaiyanGod, "§cSuper Saiyan God");
            if (racialSkill >= 5 && godSkill >= 2)
                dbcForms.put(SuperSaiyanBlue, !isForm(Divine) ? "§bSuper Saiyan Blue" : "§5Super Saiyan Rosé");
            if (racialSkill >= 5 && godSkill >= 3)
                dbcForms.put(BlueEvo, !isForm(Divine) ? "§1Super Saiyan Blue Evo" : "§dSuper Saiyan Rosé Evo");
        } else if (race == DBCRace.NAMEKIAN) {
            if (racialSkill >= 1)
                dbcForms.put(NamekGiant, "§2Giant");
            if (racialSkill >= 2)
                dbcForms.put(NamekFullRelease, "§aFull Release");
            if (racialSkill >= 2 && godSkill >= 1)
                dbcForms.put(NamekGod, "§cGod");
        } else if (race == DBCRace.ARCOSIAN) {
            dbcForms.put(FirstForm, "§5First Form");
            dbcForms.put(SecondForm, "§5Second Form");
            dbcForms.put(ThirdForm, "§5Third Form");
            dbcForms.put(FinalForm, "§5Final Form");
            if (racialSkill >= 3)
                dbcForms.put(SuperForm, "§5Super Form");
            if (racialSkill >= 6)
                dbcForms.put(UltimateForm, "§6Ultimate Form");
            if (racialSkill >= 6 && godSkill >= 1)
                dbcForms.put(ArcoGod, "§cGod");
        } else if (race == DBCRace.MAJIN) {
            if (racialSkill >= 2)
                dbcForms.put(MajinEvil, "§8Evil");
            if (racialSkill >= 3)
                dbcForms.put(MajinFullPower, "§5Full Power");
            if (racialSkill >= 5)
                dbcForms.put(MajinPure, "§dPure");
            if (racialSkill >= 5 && godSkill >= 1)
                dbcForms.put(MajinGod, "§cGod");
        }
        if (JRMCoreH.SklLvl(10) > 0)
            dbcForms.put(Mystic, "Mystic");

        int kaiokenSkill = JRMCoreH.SklLvl(8);
        for (int i = 0; i < 6; i++) {
            if (kaiokenSkill >= i + 1)
                dbcForms.put(Kaioken + i, "§cKaioken " + JRMCoreH.TransKaiNms[i + 1]);
        }

        int uiSkill = JRMCoreH.SklLvl(16);
        for (int i = 0; i < JGConfigUltraInstinct.CONFIG_UI_LEVELS; i++) {
            if (uiSkill >= i + 1 && !JGConfigUltraInstinct.CONFIG_UI_SKIP[i])
                dbcForms.put(UltraInstinct + i, "§7" + Hooks.ULTRA_INSTINCT_NAMES.get().used()[i]);
        }

        if (JRMCoreH.SklLvl(18) > 0)
            dbcForms.put(GodOfDestruction, "§dGod of Destruction");

        return dbcForms;
    }

    public String setForm(int dbcForm, boolean on) {

        switch (dbcForm) {
            case DBCForm.Kaioken:
                StatusEffects = setSE(5, on);
                State2 = (byte) (on ? 1 : 0);
                getRawCompound().setByte("jrmcState2", State2);
                break;
            case DBCForm.UltraInstinct:
                StatusEffects = setSE(19, on);
                State2 = (byte) (on ? 1 : 0);
                getRawCompound().setByte("jrmcState2", State2);
                break;
            case DBCForm.GodOfDestruction:
                StatusEffects = setSE(20, on);
                break;
            case DBCForm.Mystic:
                StatusEffects = setSE(13, on);
                break;
            case DBCForm.Legendary:
                StatusEffects = setSE(14, on);
                break;
            case DBCForm.Divine:
                StatusEffects = setSE(17, on);
                break;
            case DBCForm.Majin:
                StatusEffects = setSE(12, on);
                break;
        }
        return StatusEffects;
    }

    public boolean formSettingOn(int dbcForm) {
        switch (dbcForm) {
            case SuperSaiyanG2:
                return settingIsValue(1, -1);
            case SuperSaiyan2:
                return settingIsValue(1, 0);
            case SuperSaiyanGod:
                return settingIsValue(1, 1);
            case SuperSaiyanBlue:
                return settingIsValue(1, 2);
            case SuperSaiyan4:
                return settingIsValue(1, 3);
            case DBCForm.Kaioken:
                return settingOn(0);
            case DBCForm.UltraInstinct:
                return settingOn(11);
            case DBCForm.GodOfDestruction:
                return settingOn(16);
            case DBCForm.Mystic:
                return settingOn(6);
            default:
                return false;
        }
    }

    public boolean isInKaioken() {
        return isForm(DBCForm.Kaioken);
    }

    public int getDBCColor() {
        return JRMCoreHDBC.getPlayerColor2(2, JRMCoreH.Algnmnt_rc(Alignment), 1, Race, State, isForm(DBCForm.Divine), isForm(DBCForm.Legendary), isForm(DBCForm.UltraInstinct), isForm(DBCForm.GodOfDestruction));
    }

    public boolean isFusionSpectator() {
        return stats.isFusionSpectator();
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

    /** A Saiyan's tail as DBC saves it: any other value is a tail that is gone. */
    public static boolean isGrown(byte tail) {
        return tail == -1 || tail == 0 || tail == 1;
    }

    public boolean hasTail() {
        if (DBCRace.isSaiyan(Race))
            return isGrown(Tail);
        else if (Race == DBCRace.ARCOSIAN)
            return true;

        return false;
    }

    public void setFlight(boolean flightOn) {
        DBCNetwork.sendToPlayer(new DBCSetFlight(flightOn), (EntityPlayerMP) player);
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
        return -PlayerForms.mindSpent(player);
    }

    /** Bonuses come from effects, scripts and items, which need CustomNPC+. */
    Map<String, PlayerBonus> serverBonuses() {
        return new HashMap<>();
    }

    /** Ties the object to its player entity. It saves nothing itself. */
    private static final class Kept implements IExtendedEntityProperties {
        private final DBCPlayerData data;

        private Kept(DBCPlayerData data) {
            this.data = data;
        }

        @Override
        public void saveNBTData(NBTTagCompound compound) {
        }

        @Override
        public void loadNBTData(NBTTagCompound compound) {
        }

        @Override
        public void init(Entity entity, World world) {
        }
    }
}
