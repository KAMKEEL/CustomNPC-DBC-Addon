package kamkeel.npcdbc.controllers;

import kamkeel.npcdbc.api.aura.IAura;
import kamkeel.npcdbc.api.aura.IAuraHandler;
import kamkeel.npcdbc.constants.DBCSyncType;
import kamkeel.npcdbc.data.aura.Aura;

public class AuraController extends KeyedController<Aura> implements IAuraHandler {
    public static AuraController Instance = new AuraController();

    public AuraController() {
        Instance = this;
    }

    public static AuraController getInstance() {
        return Instance;
    }

    @Override
    protected Aura newEntry() {
        return new Aura();
    }

    @Override
    protected String folderName() {
        return "customauras";
    }

    @Override
    protected String mapListTag() {
        return "CustomAuras";
    }

    @Override
    protected int syncType() {
        return DBCSyncType.AURA;
    }

    @Override
    protected boolean onLoaded(Aura aura) {
        if (aura.legacySecondaryAuraID == -1)
            return false;
        aura.secondaryAura.setID(aura.legacySecondaryAuraID);
        aura.legacySecondaryAuraID = -1;
        return true;
    }

    @Override
    public IAura saveAura(IAura aura) {
        return save((Aura) aura);
    }

    @Override
    public IAura[] getAuras() {
        return getCustom().toArray(new IAura[0]);
    }
}
