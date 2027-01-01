package kamkeel.npcdbc;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import kamkeel.npcdbc.combat.Dodge;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.network.DBCNetwork;
import kamkeel.npcdbc.network.PlayerSync;
import kamkeel.npcdbc.network.RecordSync;
import kamkeel.npcdbc.network.packets.get.CapsuleInfo;
import kamkeel.npcdbc.network.packets.player.LoginInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import java.util.Random;

/** The server events that don't need CustomNPC+. With it, {@code ServerEventHandler} is registered instead. */
public class DBCServerEvents {
    @SubscribeEvent
    public void loginEvent(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player == null || event.player.worldObj == null || event.player.worldObj.isRemote || event.player instanceof FakePlayer)
            return;
        // Records first: what follows may refer to them.
        RecordSync.join((EntityPlayerMP) event.player);
        PlayerSync.join((EntityPlayerMP) event.player);
        login((EntityPlayerMP) event.player);
        PlayerForms.linkLoadedMastery(event.player);
    }

    @SubscribeEvent
    public void dodgeEvent(LivingAttackEvent event) {
        if (event.entity.worldObj.isRemote)
            return;
        float chance = dodgeChance(event.entity);
        if (chance > 0 && chance >= new Random().nextInt(100) && Dodge.dodge(event.entity, event.source.getEntity()))
            event.setCanceled(true);
    }

    /** In percent. */
    protected float dodgeChance(Entity entity) {
        return entity instanceof EntityPlayer ? PlayerForms.dodgeChance((EntityPlayer) entity) : 0;
    }

    protected void login(EntityPlayerMP player) {
        Hooks.PLAYER_DATA.get().apply(player).loadNBTData(true);
        DBCNetwork.sendToPlayer(new CapsuleInfo(CapsuleInfo.InfoType.COOLDOWN), player);
        DBCNetwork.sendToPlayer(new CapsuleInfo(CapsuleInfo.InfoType.STRENGTH), player);
        DBCNetwork.sendToPlayer(new CapsuleInfo(CapsuleInfo.InfoType.EFFECT_TIME), player);
        DBCNetwork.sendToPlayer(new LoginInfo(), player);
    }
}
