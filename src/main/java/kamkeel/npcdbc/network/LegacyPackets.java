package kamkeel.npcdbc.network;

import kamkeel.npcdbc.network.packets.get.CapsuleInfo;
import kamkeel.npcdbc.network.packets.get.DBCInfoSyncPacket;
import kamkeel.npcdbc.network.packets.get.aura.DBCGetAura;
import kamkeel.npcdbc.network.packets.get.form.DBCGetForm;
import kamkeel.npcdbc.network.packets.get.outline.DBCGetOutline;
import kamkeel.npcdbc.network.packets.player.DBCLockOn;
import kamkeel.npcdbc.network.packets.player.DBCSetAllowFlight;
import kamkeel.npcdbc.network.packets.player.DBCSetValPacket;
import kamkeel.npcdbc.network.packets.player.KiAttackColorSyncPacket;
import kamkeel.npcdbc.network.packets.player.LoginInfo;
import kamkeel.npcdbc.network.packets.player.NPCUpdateForcedColors;
import kamkeel.npcdbc.network.packets.player.PingFormColorPacket;
import kamkeel.npcdbc.network.packets.player.PingPacket;
import kamkeel.npcdbc.network.packets.player.PlaySound;
import kamkeel.npcdbc.network.packets.player.SaveFormCustomization;
import kamkeel.npcdbc.network.packets.player.SendChat;
import kamkeel.npcdbc.network.packets.player.StopSound;
import kamkeel.npcdbc.network.packets.player.TransformPacket;
import kamkeel.npcdbc.network.packets.player.TurboPacket;
import kamkeel.npcdbc.network.packets.player.ability.DBCToggleAbilityAction;
import kamkeel.npcdbc.network.packets.player.aura.DBCRequestAura;
import kamkeel.npcdbc.network.packets.player.aura.DBCSelectAura;
import kamkeel.npcdbc.network.packets.player.aura.DBCSetAura;
import kamkeel.npcdbc.network.packets.player.form.DBCRequestForm;
import kamkeel.npcdbc.network.packets.player.form.DBCRequestFormWheel;
import kamkeel.npcdbc.network.packets.player.form.DBCSaveFormWheel;
import kamkeel.npcdbc.network.packets.player.form.DBCSelectForm;
import kamkeel.npcdbc.network.packets.player.outline.DBCRequestOutline;
import kamkeel.npcdbc.network.packets.player.skill.CustomSkillPacket;
import kamkeel.npcdbc.network.packets.request.aura.DBCCloneAura;
import kamkeel.npcdbc.network.packets.request.aura.DBCRemoveAura;
import kamkeel.npcdbc.network.packets.request.aura.DBCSaveAura;
import kamkeel.npcdbc.network.packets.request.category.DBCCategoryMoveItem;
import kamkeel.npcdbc.network.packets.request.category.DBCCategoryRemove;
import kamkeel.npcdbc.network.packets.request.category.DBCCategorySave;
import kamkeel.npcdbc.network.packets.request.category.DBCRequestCategories;
import kamkeel.npcdbc.network.packets.request.category.DBCRequestCategoryItems;
import kamkeel.npcdbc.network.packets.request.form.DBCCloneForm;
import kamkeel.npcdbc.network.packets.request.form.DBCRemoveForm;
import kamkeel.npcdbc.network.packets.request.form.DBCSaveForm;
import kamkeel.npcdbc.network.packets.request.outline.DBCCloneOutline;
import kamkeel.npcdbc.network.packets.request.outline.DBCRemoveOutline;
import kamkeel.npcdbc.network.packets.request.outline.DBCSaveOutline;

import static kamkeel.npcdbc.network.DBCPacketHandler.GET_PACKETS;
import static kamkeel.npcdbc.network.DBCPacketHandler.PLAYER_PACKETS;
import static kamkeel.npcdbc.network.DBCPacketHandler.REQUEST_PACKETS;

/**
 * Packets that still need CustomNPC+. A packet that moves to dbc is registered by {@link DBCPacketHandler} instead.
 */
public final class LegacyPackets {
    private LegacyPackets() {
    }

    public static void register() {
        REQUEST_PACKETS.registerPacket(new DBCRemoveAura());
        REQUEST_PACKETS.registerPacket(new DBCSaveAura());
        REQUEST_PACKETS.registerPacket(new DBCCategoryMoveItem());
        REQUEST_PACKETS.registerPacket(new DBCCategoryRemove());
        REQUEST_PACKETS.registerPacket(new DBCCategorySave());
        REQUEST_PACKETS.registerPacket(new DBCRequestCategories());
        REQUEST_PACKETS.registerPacket(new DBCRequestCategoryItems());
        REQUEST_PACKETS.registerPacket(new DBCRemoveForm());
        REQUEST_PACKETS.registerPacket(new DBCSaveForm());
        REQUEST_PACKETS.registerPacket(new DBCRemoveOutline());
        REQUEST_PACKETS.registerPacket(new DBCSaveOutline());
        REQUEST_PACKETS.registerPacket(new DBCCloneAura());
        REQUEST_PACKETS.registerPacket(new DBCCloneForm());
        REQUEST_PACKETS.registerPacket(new DBCCloneOutline());

        GET_PACKETS.registerPacket(new DBCGetAura());
        GET_PACKETS.registerPacket(new DBCGetForm());
        GET_PACKETS.registerPacket(new DBCGetOutline());
        GET_PACKETS.registerClientOnly(new CapsuleInfo());
        GET_PACKETS.registerClientOnly(new DBCInfoSyncPacket());

        PLAYER_PACKETS.registerPacket(new DBCRequestFormWheel());
        PLAYER_PACKETS.registerPacket(new DBCRequestAura());
        PLAYER_PACKETS.registerPacket(new DBCSelectAura());
        PLAYER_PACKETS.registerPacket(new DBCRequestForm());
        PLAYER_PACKETS.registerPacket(new DBCSetAura());
        PLAYER_PACKETS.registerPacket(new DBCSelectForm());
        PLAYER_PACKETS.registerPacket(new DBCSaveFormWheel());
        PLAYER_PACKETS.registerPacket(new DBCRequestOutline());
        PLAYER_PACKETS.registerClientOnly(new TurboPacket());
        PLAYER_PACKETS.registerPacket(new TransformPacket());
        PLAYER_PACKETS.registerPacket(new StopSound());
        PLAYER_PACKETS.registerClientOnly(new SendChat());
        PLAYER_PACKETS.registerPacket(new SaveFormCustomization());
        PLAYER_PACKETS.registerPacket(new PlaySound());
        PLAYER_PACKETS.registerClientOnly(new PingPacket());
        PLAYER_PACKETS.registerClientOnly(new PingFormColorPacket());
        PLAYER_PACKETS.registerClientOnly(new NPCUpdateForcedColors());
        PLAYER_PACKETS.registerClientOnly(new LoginInfo());
        PLAYER_PACKETS.registerClientOnly(new DBCLockOn.Update());
        PLAYER_PACKETS.registerPacket(new DBCLockOn.Sync());
        PLAYER_PACKETS.registerPacket(new DBCSetValPacket());
        PLAYER_PACKETS.registerPacket(new CustomSkillPacket());
        PLAYER_PACKETS.registerPacket(new DBCToggleAbilityAction());
        PLAYER_PACKETS.registerClientOnly(new KiAttackColorSyncPacket());
        PLAYER_PACKETS.registerClientOnly(new DBCSetAllowFlight());
    }
}
