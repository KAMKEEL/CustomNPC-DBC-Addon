package kamkeel.npcdbc;

import kamkeel.npcdbc.core.form.FormSizing;
import kamkeel.npcdbc.hook.DbcCalculation;
import kamkeel.npcdbc.util.DBCUtils;
import noppes.npcs.entity.EntityNPCInterface;
import net.minecraft.entity.player.EntityPlayer;
import cpw.mods.fml.common.FMLCommonHandler;
import kamkeel.npcdbc.api.AbstractDBCAPI;
import kamkeel.npcdbc.api.event.IDBCEvent;
import kamkeel.npcdbc.constants.DBCAnimations;
import kamkeel.npcdbc.constants.DBCScriptType;
import kamkeel.npcdbc.controllers.AuraController;
import kamkeel.npcdbc.controllers.BonusController;
import kamkeel.npcdbc.controllers.DBCEffectController;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.controllers.OutlineController;
import kamkeel.npcdbc.controllers.SkillController;
import kamkeel.npcdbc.data.CustomNpcProfiles;
import kamkeel.npcdbc.data.DBCProfileData;
import kamkeel.npcdbc.data.ability.DBCAbilities;
import kamkeel.npcdbc.data.ability.DBCAbilityExtender;
import kamkeel.npcdbc.data.ability.DBCConditions;
import kamkeel.npcdbc.data.attribute.DBCItemAttributes;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.energy.DBCEnergyExtender;
import kamkeel.npcdbc.data.form.FormKaiokenStackableData;
import kamkeel.npcdbc.data.npc.DBCStats;
import kamkeel.npcdbc.hook.Hooks;
import JinRyuu.JRMCore.server.config.dbc.JGConfigDBCFormMastery;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.hook.PowerPointForm;
import kamkeel.npcdbc.util.PlayerDataUtil;
import kamkeel.npcdbc.items.CustomNpcsItemUse;
import kamkeel.npcdbc.network.DBCAddonPermissions;
import kamkeel.npcdbc.network.LegacyPackets;
import kamkeel.npcdbc.scripted.ScriptPlayerEvents;
import kamkeel.npcdbc.util.DBCUtilsUltraInstinctNames;
import kamkeel.npcs.controllers.AbilityController;
import kamkeel.npcs.controllers.EnergyController;
import kamkeel.npcs.controllers.ProfileController;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraftforge.common.MinecraftForge;
import noppes.npcs.CustomItems;
import noppes.npcs.constants.ScriptContext;
import noppes.npcs.controllers.APIRegistry;
import noppes.npcs.controllers.ScriptHookController;
import noppes.npcs.scripted.NpcAPI;

/** Created by {@link CustomNpcPlusDBC} by name when CustomNPC+ is installed. */
public final class CustomNpcsMain implements CustomNpcsEntry {
    @Override
    public void setHooks() {
        Hooks.MAY_REQUEST.set(DBCAddonPermissions::mayRequest);
        Hooks.MAY_EDIT.set(DBCAddonPermissions::mayEdit);
        Hooks.PLAYER_DATA.set(DBCData::get);
        Hooks.FORM_SIZING.set(CustomNpcsMain::formSizing);
        Hooks.PROFILES.set(new CustomNpcProfiles());
        Hooks.PLAYER_EVENTS.set(new ScriptPlayerEvents());
        Hooks.PLAYER_EFFECTS.set(DBCEffectController::getInstance);
        Hooks.RECALCULATE_ATTRIBUTES.set(DBCItemAttributes::recalculate);
        Hooks.NPC_KNOCKOUT_TIME.set(DBCStats::knockoutTime);
        Hooks.OWN_COMBAT.set(true);
        Hooks.KAIOKEN_DRAIN.set(FormKaiokenStackableData::drain);
        Hooks.POWER_POINTS.set(CustomNpcsMain::powerPoints);
        // DBCUtils takes negation off its own damage
        Hooks.DBC_DAMAGE_NEGATION.set(player -> 0f);
        Hooks.TAIL_CUT.set(CustomNpcsMain::tailCutChance);
        Hooks.DESTROYER.set(CustomNpcsMain::destroyer);
        Hooks.TURN.set((entity, yaw) -> NpcAPI.Instance().getIEntity(entity).setRotation(yaw));
        Hooks.BEFORE_TELEPORT.set(player -> {
            if (player.ridingEntity instanceof EntityNPCInterface)
                player.mountEntity(null);
        });
        Hooks.FORM_BONUSES.set(CustomNpcsMain::formBonuses);
        Hooks.CALCULATION.set(new DbcCalculation() {
            @Override
            public boolean cost() {
                return DBCUtils.calculatingCost;
            }

            @Override
            public boolean kiDrain() {
                return DBCUtils.calculatingKiDrain;
            }
        });
        Hooks.ITEM_USE.set(new CustomNpcsItemUse());
        Hooks.ULTRA_INSTINCT_NAMES.set(new DBCUtilsUltraInstinctNames(Hooks.ULTRA_INSTINCT_NAMES.get()));
    }

    private static int formBonuses(EntityPlayer player, int attribute, int base, int value) {
        if (DBCUtils.noBonusEffects || DBCUtils.calculatingKiDrain || DBCUtils.calculatingCost)
            return Math.max(1, value);
        return DBCData.get(player).bonus.calculateTotals().applyAll(attribute, base, value);
    }

    private static Float tailCutChance(EntityPlayer player) {
        DBCData data = DBCData.get(player);
        Form form = data.getForm();
        if (form == null)
            return PlayerForms.tailCutChance(player);
        if (!form.display.hairType.equals("ssj4") && !form.display.hairType.equals("oozaru"))
            return null;
        return form.mastery.tailCutChance * form.mastery.calculateMulti("tailcutchance", data.addonFormLevel);
    }

    private static Float destroyer(EntityPlayer player) {
        DBCData data = DBCData.get(player);
        Form form = data.getForm();
        if (form == null)
            return PlayerForms.destroyer(player);
        return form.mastery.destroyerEnabled ? form.mastery.calculateMulti("destroyerKiDamage", data.addonFormLevel) : null;
    }

    private static PowerPointForm powerPoints(EntityPlayer player) {
        Form form = DBCData.get(player).getForm();
        if (form == null)
            return PlayerForms.powerPoints(player);
        float multi = JGConfigDBCFormMastery.FM_Enabled
            ? form.mastery.calculateMulti("ppcost", PlayerDataUtil.getDBCInfo(player).getCurrentLevel()) : 1;
        return new PowerPointForm(form.mastery.powerPointEnabled, form.mastery.powerPointCost, form.mastery.powerPointGrowth,
            form.stackable.vanillaStackable, multi);
    }

    @Override
    public void registerEvents() {
        ServerEventHandler handler = new ServerEventHandler();
        FMLCommonHandler.instance().bus().register(handler);
        MinecraftForge.EVENT_BUS.register(handler);
        NpcAPI.EVENT_BUS.register(handler);
    }

    @Override
    public CreativeTabs itemTab() {
        return CustomItems.tabMisc;
    }

    @Override
    public void registerScriptApi() {
        NpcAPI.Instance().addGlobalObject("DBCAPI", AbstractDBCAPI.Instance());
    }

    @Override
    public void init() {
        BonusController.getInstance().load();
        DBCEffectController.getInstance().load();

        new DBCItemAttributes();

        // Register ability extender for DBC damage routing and lifecycle hooks
        AbilityController.Instance.registerExtender(new DBCAbilityExtender());

        // Register energy handler for DBC damage routing on script-created energy entities
        EnergyController.Instance.registerExtender(new DBCEnergyExtender());

        // Register DBC flight checker so abilities don't pull flying players down
        AbilityController.Instance.registerFlightChecker(player -> {
            DBCData data = DBCData.get(player);
            return data != null && data.isFlying;
        });

        // Prevent fusion spectators from activating any ability
        AbilityController.Instance.registerActivationChecker(player -> !DBCData.get(player).isFusionSpectator());

        // Register DBC player hooks so handler-based GUIs include them
        if (ScriptHookController.Instance != null) {
            ScriptContext.PLAYER.addNamespace("IDBCEvent");

            ScriptHookController.Instance.registerHook(ScriptContext.PLAYER, DBCScriptType.FORMCHANGE.function, IDBCEvent.FormChangeEvent.class);
            ScriptHookController.Instance.registerHook(ScriptContext.PLAYER, DBCScriptType.DAMAGED.function, IDBCEvent.DamagedEvent.class);
            ScriptHookController.Instance.registerHook(ScriptContext.PLAYER, DBCScriptType.CAPSULEUSED.function, IDBCEvent.CapsuleUsedEvent.class);
            ScriptHookController.Instance.registerHook(ScriptContext.PLAYER, DBCScriptType.SENZUUSED.function, IDBCEvent.SenzuUsedEvent.class);
            ScriptHookController.Instance.registerHook(ScriptContext.PLAYER, DBCScriptType.REVIVED.function, IDBCEvent.DBCReviveEvent.class);
            ScriptHookController.Instance.registerHook(ScriptContext.PLAYER, DBCScriptType.KNOCKOUT.function, IDBCEvent.DBCKnockout.class);
            ScriptHookController.Instance.registerHook(ScriptContext.PLAYER, DBCScriptType.SKILL_EVENT.function, IDBCEvent.SkillEvent.class);
        }

        DBCConditions.register();
        DBCAnimations.register();
        DBCAbilities.register();

        APIRegistry.Instance.register("DBC Addon API", "https://kamkeel.github.io/CustomNPC-DBC-Addon/");
    }

    @Override
    public void registerPackets() {
        LegacyPackets.register();
    }

    @Override
    public void loadContent() {
        FormController.getInstance().load();
        AuraController.getInstance().load();
        BonusController.getInstance().load();
        OutlineController.getInstance().load();
        SkillController.Instance.load();
    }

    @Override
    public void registerProfile() {
        ProfileController.registerProfileType(new DBCProfileData());
    }

    private static FormSizing formSizing(EntityPlayer player) {
        if (ContentSystem.usesRecords())
            return PlayerForms.sizing(player);
        Form form = DBCData.get(player).getForm();
        return form == null ? null : new FormSizing(form.display.formSize, form.display.formWidth,
            form.display.keepOriginalSize, form.stackable.vanillaStackable);
    }
}
