package kamkeel.npcdbc.items;

import JinRyuu.JRMCore.JRMCoreH;
import kamkeel.npcdbc.constants.Capsule;
import kamkeel.npcdbc.constants.DBCRace;
import kamkeel.npcdbc.constants.Effects;
import kamkeel.npcdbc.constants.enums.EnumHealthCapsules;
import kamkeel.npcdbc.constants.enums.EnumKiCapsules;
import kamkeel.npcdbc.constants.enums.EnumMiscCapsules;
import kamkeel.npcdbc.constants.enums.EnumRegenCapsules;
import kamkeel.npcdbc.constants.enums.EnumStaminaCapsules;
import kamkeel.npcdbc.controllers.DBCEffectController;
import kamkeel.npcdbc.controllers.FusionHandler;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.hook.ItemUse;
import kamkeel.npcdbc.scripted.DBCEventHooks;
import kamkeel.npcdbc.scripted.DBCPlayerEvent;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;

import static JinRyuu.JRMCore.JRMCoreH.getInt;
import static JinRyuu.JRMCore.JRMCoreH.setInt;

public class CustomNpcsItemUse implements ItemUse {
    @Override
    public boolean mayUse(EntityPlayer player) {
        return true;
    }

    @Override
    public boolean capsule(EntityPlayer player, int type, int tier) {
        if (DBCEventHooks.onCapsuleUsedEvent(new DBCPlayerEvent.CapsuleUsedEvent(PlayerDataUtil.getIPlayer(player), type, tier)))
            return false;

        switch (type) {
            case Capsule.KI:
                DBCData.get(player).stats.restoreKiPercent(EnumKiCapsules.values()[tier].getStrength());
                return true;
            case Capsule.HP:
                DBCData.get(player).stats.restoreHealthPercent(EnumHealthCapsules.values()[tier].getStrength());
                return true;
            case Capsule.STAMINA:
                DBCData.get(player).stats.restoreStaminaPercent(EnumStaminaCapsules.values()[tier].getStrength());
                return true;
            case Capsule.REGEN:
                EnumRegenCapsules regen = EnumRegenCapsules.values()[tier];
                DBCEffectController.getInstance().applyEffect(player, regen.getStatusEffectId(), regen.getEffectTime(), (byte) regen.getStrength());
                return true;
            case Capsule.MISC:
                return miscCapsule(player, tier);
            default:
                throw new IllegalArgumentException("Unknown capsule type " + type);
        }
    }

    private static boolean miscCapsule(EntityPlayer player, int meta) {
        if (meta == EnumMiscCapsules.KO.getMeta()) {
            int currentKO = getInt(player, "jrmcHar4va");
            if (currentKO <= 0) {
                player.addChatComponentMessage(new ChatComponentText("§cYou are not ko'd"));
                return false;
            }
            JRMCoreH.setInt(0, player, "jrmcHar4va");
            player.addChatComponentMessage(new ChatComponentText("§aYou are no longer ko'd!"));
        } else if (meta == EnumMiscCapsules.Revive.getMeta()) {
            int playerTime = JRMCoreH.getInt(player, "jrmcReviveTmer");
            if (playerTime <= 0) {
                player.addChatComponentMessage(new ChatComponentText("§cYou are not dead"));
                return false;
            }

            JRMCoreH.setInt(0, player, "jrmcReviveTmer");
            player.addChatComponentMessage(new ChatComponentText("§eYou are now able to revive!"));
        } else if (meta == EnumMiscCapsules.Heat.getMeta()) {
            // Restore 100 Amount of Heat
            DBCData.get(player).stats.restoreUIHeat(100);
            player.addChatComponentMessage(new ChatComponentText("§7UI Heat Restored"));
        } else if (meta == EnumMiscCapsules.PowerPoint.getMeta()) {
            DBCData dbcData = DBCData.get(player);
            if (dbcData.Race != DBCRace.ARCOSIAN) {
                player.addChatComponentMessage(new ChatComponentText("§7Only Arcosians can use this capsule"));
                return false;
            } else {
                dbcData.stats.restoreArcPP(100);
                player.addChatComponentMessage(new ChatComponentText("§5Power Points Restored"));
            }
        } else if (meta == EnumMiscCapsules.Absorption.getMeta()) {
            DBCData dbcData = DBCData.get(player);
            if (dbcData.Race != DBCRace.MAJIN) {
                player.addChatComponentMessage(new ChatComponentText("§7Only Majins can use this capsule"));
                return false;
            } else {
                dbcData.stats.restoreAbsorption(100);
                player.addChatComponentMessage(new ChatComponentText("§5Absorption Restored"));
            }
        } else if (meta == EnumMiscCapsules.Strain.getMeta()) {
            if (getInt(player, "jrmcStrain") <= 0) {
                player.addChatComponentMessage(new ChatComponentText("§cYou are not strained"));
                return false;
            } else {
                setInt(0, player, "jrmcStrain");
                player.addChatComponentMessage(new ChatComponentText("§aYou are no longer strained!"));
            }
        } else if (meta == EnumMiscCapsules.NoFuse.getMeta()) {
            if (player.getEntityData().getCompoundTag("PlayerPersisted").getString("jrmcFuzion") == null || player.getEntityData().getCompoundTag("PlayerPersisted").getString("jrmcFuzion").matches(" ")) {
                player.addChatComponentMessage(new ChatComponentText("§cYou do not have no fuse"));
                return false;
            } else {
                setInt(0, player, "jrmcFuzion");
                player.addChatComponentMessage(new ChatComponentText("§aYou no longer have no fuse!"));
            }
        } else if (meta == EnumMiscCapsules.Exhausted.getMeta()) {
            if (!DBCEffectController.getInstance().hasEffect(player, Effects.EXHAUSTED)) {
                player.addChatComponentMessage(new ChatComponentText("§cYou are not exhausted"));
            } else {
                DBCEffectController.getInstance().removeEffect(player, Effects.EXHAUSTED);
                player.addChatComponentMessage(new ChatComponentText("§aYou are no longer exhausted!"));
            }
        }
        return true;
    }

    @Override
    public void fruitEaten(EntityPlayer player) {
        DBCEffectController.getInstance().applyEffect(player, Effects.FRUIT_OF_MIGHT);
    }

    @Override
    public void requestFusion(EntityPlayer player, EntityPlayer target, boolean rightSide, String hash, int tier) {
        FusionHandler.requestFusion(player, target, rightSide, hash, tier);
    }

    @Override
    public String effectName(int effect) {
        return DBCEffectController.getInstance().get(effect).getName();
    }
}
