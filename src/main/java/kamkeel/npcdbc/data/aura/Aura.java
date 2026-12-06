package kamkeel.npcdbc.data.aura;

import kamkeel.npcdbc.api.aura.IAura;
import kamkeel.npcdbc.api.aura.IAuraDisplay;
import kamkeel.npcdbc.controllers.AuraController;
import kamkeel.npcdbc.data.PlayerDBCInfo;
import kamkeel.npcdbc.data.registry.KeyedData;
import kamkeel.npcdbc.data.registry.KeyedRef;
import kamkeel.npcdbc.util.PlayerDataUtil;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import noppes.npcs.api.entity.IPlayer;
import noppes.npcs.scripted.NpcAPI;


public class Aura extends KeyedData implements IAura {
    public final KeyedRef<Aura> secondaryAura = new KeyedRef<>(AuraController.Instance);
    /**
     * Secondary aura saved by ID in an old file, resolved by {@link AuraController} once every aura is loaded.
     */
    public int legacySecondaryAuraID = -1;
    public AuraDisplay display = new AuraDisplay(this);

    public Aura() {
    }

    public Aura(int id, String name) {
        this.id = id;
        this.name = name;
    }

    @Override
    public NBTTagCompound writeToNBT() {
        NBTTagCompound compound = new NBTTagCompound();
        writeBaseNBT(compound);
        secondaryAura.writeToNBT(compound, "secondaryAuraKey");
        display.writeToNBT(compound);

        return compound;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        readBaseNBT(compound);
        secondaryAura.readFromNBT(compound, "secondaryAuraKey", "secondaryAuraID");
        legacySecondaryAuraID = !compound.hasKey("secondaryAuraKey") && compound.hasKey("secondaryAuraID") ? compound.getInteger("secondaryAuraID") : -1;
        display.readFromNBT(compound);
    }


    @Override
    public void assignToPlayer(IPlayer player) {

        PlayerDBCInfo formData = PlayerDataUtil.getDBCInfo((EntityPlayer) player.getMCEntity());
        formData.addAura(this);
        formData.updateClient();


    }

    public void assignToPlayer(String playerName) {
        assignToPlayer(NpcAPI.Instance().getPlayer(playerName));
    }


    @Override
    public void removeFromPlayer(IPlayer player) {
        PlayerDBCInfo formData = PlayerDataUtil.getDBCInfo((EntityPlayer) player.getMCEntity());
        formData.removeAura(this);
        if (formData.selectedAura.is(this))
            formData.selectedAura.clear();

        formData.updateClient();
    }

    public void removeFromPlayer(String playerName) {
        removeFromPlayer(NpcAPI.Instance().getPlayer(playerName));
    }

    @Override
    public IAuraDisplay getDisplay() {
        return this.display;
    }


    @Deprecated
    @Override
    public int getSecondaryAuraID() {
        Aura secondary = secondaryAura.get();
        return secondary != null ? secondary.id : -1;
    }

    @Override
    public Aura getSecondaryAura() {
        return secondaryAura.get();
    }

    @Deprecated
    @Override
    public void setSecondaryAura(int id) {
        setSecondaryAura(AuraController.Instance.get(id));
    }

    @Override
    public void setSecondaryAura(IAura aura) {
        setSecondaryAuraKey(aura != null ? aura.getKey() : null);
    }

    @Override
    public String getSecondaryAuraKey() {
        return secondaryAura.getKey();
    }

    @Override
    public void setSecondaryAuraKey(String key) {
        Aura secondary = AuraController.Instance.getFromKey(key);
        if (secondary != null && !secondary.secondaryAura.is(this))
            secondaryAura.set(secondary);
        else
            secondaryAura.clear();
    }

    public boolean hasSecondaryAura() {
        return secondaryAura.exists();
    }

    @Override
    public IAura clone() {
        Aura aura = new Aura();
        aura.readFromNBT(writeToNBT());
        aura.id = AuraController.Instance.getUnusedId();
        aura.key = null;
        return aura;
    }

    @Override
    public IAura save() {
        return AuraController.Instance.saveAura(this);
    }


}
