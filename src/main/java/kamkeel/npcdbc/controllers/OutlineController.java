package kamkeel.npcdbc.controllers;

import kamkeel.npcdbc.api.outline.IOutline;
import kamkeel.npcdbc.api.outline.IOutlineHandler;
import kamkeel.npcdbc.constants.DBCSyncType;
import kamkeel.npcdbc.data.aura.Aura;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.data.outline.Outline;
import kamkeel.npcdbc.data.registry.KeyedRef;

public class OutlineController extends KeyedController<Outline> implements IOutlineHandler {
    public static OutlineController Instance = new OutlineController();

    public OutlineController() {
        Instance = this;
    }

    public static OutlineController getInstance() {
        return Instance;
    }

    @Override
    protected Outline newEntry() {
        return new Outline();
    }

    @Override
    protected String folderName() {
        return "customoutlines";
    }

    @Override
    protected String mapListTag() {
        return "CustomOutlines";
    }

    @Override
    protected int syncType() {
        return DBCSyncType.OUTLINE;
    }

    @Override
    public IOutline createOutline(String name) {
        return create(name);
    }

    @Override
    public IOutline saveOutline(IOutline outline) {
        return save((Outline) outline);
    }

    @Override
    public void deleteOutlineFile(String name) {
        deleteFile(name);
    }

    @Override
    public IOutline[] getOutlines() {
        return getCustom().toArray(new IOutline[0]);
    }

    @Override
    public IOutline getOutlineFromName(String outlineName) {
        return get(outlineName);
    }

    /**
     * Priority: toggled aura, form, the form's aura if always on, the selected aura if always on, the forced outline.
     */
    public Outline resolve(Aura toggledAura, Form form, Aura selectedAura, KeyedRef<Outline> forced) {
        Outline outline = toggledAura != null ? toggledAura.display.outline.get() : null;
        if (outline == null && form != null) {
            outline = form.display.outline.get();
            if (outline == null)
                outline = alwaysOnOutline(form.display.getAura());
        }
        if (outline == null)
            outline = alwaysOnOutline(selectedAura);
        return outline != null ? outline : forced.get();
    }

    private Outline alwaysOnOutline(Aura aura) {
        return aura != null && aura.display.outlineAlwaysOn ? aura.display.outline.get() : null;
    }
}
