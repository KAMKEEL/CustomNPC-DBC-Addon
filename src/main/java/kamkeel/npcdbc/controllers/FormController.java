package kamkeel.npcdbc.controllers;

import kamkeel.npcdbc.api.form.IForm;
import kamkeel.npcdbc.api.form.IFormHandler;
import kamkeel.npcdbc.constants.DBCSyncType;
import kamkeel.npcdbc.data.form.Form;

public class FormController extends KeyedController<Form> implements IFormHandler {
    public static FormController Instance = new FormController();

    public FormController() {
        Instance = this;
    }

    public static FormController getInstance() {
        return Instance;
    }

    @Override
    protected Form newEntry() {
        return new Form();
    }

    @Override
    protected String folderName() {
        return "customforms";
    }

    @Override
    protected String mapListTag() {
        return "CustomForms";
    }

    @Override
    protected int syncType() {
        return DBCSyncType.FORM;
    }

    @Override
    protected boolean onLoaded(Form form) {
        if (!has(form.childID))
            form.childID = -1;
        if (!has(form.parentID))
            form.parentID = -1;
        return false;
    }

    @Override
    protected void onCloned(Form clone) {
        clone.parentID = -1;
        clone.childID = -1;
    }

    @Override
    public IForm saveForm(IForm form) {
        return save((Form) form);
    }

    @Override
    public IForm[] getForms() {
        return getCustom().toArray(new IForm[0]);
    }
}
