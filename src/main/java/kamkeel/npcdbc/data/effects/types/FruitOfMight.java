package kamkeel.npcdbc.data.effects.types;

import kamkeel.npcdbc.config.ConfigDBCEffects;
import kamkeel.npcdbc.constants.Effects;
import kamkeel.npcdbc.controllers.BonusController;
import kamkeel.npcdbc.data.PlayerBonus;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.aura.DBCAuras;
import kamkeel.npcdbc.data.dbcdata.DBCData;
import kamkeel.npcdbc.data.effects.AddonEffect;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.entity.player.EntityPlayer;
import noppes.npcs.controllers.data.PlayerEffect;
import noppes.npcs.scripted.event.player.PlayerEvent;

public class FruitOfMight extends AddonEffect {
    public float kiToDrain;
    public PlayerBonus fruitOfMightBonus;

    public FruitOfMight() {
        name = "FruitOfMight";
        langName = "effect.fruitofmight";
        id = Effects.FRUIT_OF_MIGHT;
        iconX = 64;
        iconY = 0;
        length = ConfigDBCEffects.FOM_EffectLength;
        fruitOfMightBonus = new PlayerBonus(name, (byte) 0, (float) ConfigDBCEffects.FOM_Strength, (float) ConfigDBCEffects.FOM_Dex, (float) ConfigDBCEffects.FOM_Will);
        kiToDrain = (float) ConfigDBCEffects.FOM_KiDrain;
    }

    @Override
    public void onAdded(EntityPlayer player, PlayerEffect playerEffect) {
        BonusController.getInstance().applyBonus(player, fruitOfMightBonus);
        if (ConfigDBCEffects.FOM_Aura) {
            PlayerDBCInfo c = PlayerDataUtil.getDBCInfo(player);
            c.currentAura.set(DBCAuras.FRUIT_OF_MIGHT);
            c.updateClient();
        }
    }

    @Override
    public void onTick(EntityPlayer player, PlayerEffect playerEffect) {
        DBCData dbcData = DBCData.get(player);
        dbcData.stats.restoreKiPercent(kiToDrain);
        if (dbcData.Ki <= 0)
            playerEffect.kill();
    }

    @Override
    public void onRemoved(EntityPlayer player, PlayerEffect playerEffect, PlayerEvent.EffectEvent.ExpirationType type) {
        PlayerDBCInfo c = PlayerDataUtil.getDBCInfo(player);
        if (c.currentAura.is(DBCAuras.FRUIT_OF_MIGHT)) {
            c.currentAura.clear();
            c.updateClient();
        }
        BonusController.getInstance().removeBonus(player, fruitOfMightBonus);
    }
}
