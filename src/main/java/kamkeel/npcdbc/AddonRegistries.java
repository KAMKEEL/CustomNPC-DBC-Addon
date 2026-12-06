package kamkeel.npcdbc;

import kamkeel.npcdbc.controllers.AuraController;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.controllers.OutlineController;
import kamkeel.npcdbc.data.aura.Aura;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.data.outline.Outline;
import kamkeel.npcdbc.data.registry.KeyedRegister;

public class AddonRegistries {
    public static final KeyedRegister<Aura> AURAS = auras(CustomNpcPlusDBC.ID, "DBC Addon");
    public static final KeyedRegister<Outline> OUTLINES = outlines(CustomNpcPlusDBC.ID, "DBC Addon");
    public static final KeyedRegister<Form> FORMS = forms(CustomNpcPlusDBC.ID, "DBC Addon");

    public static KeyedRegister<Aura> auras(String namespace, String displayName) {
        return new KeyedRegister<>("aura", namespace, displayName, AuraController.Instance, Aura::new);
    }

    public static KeyedRegister<Outline> outlines(String namespace, String displayName) {
        return new KeyedRegister<>("outline", namespace, displayName, OutlineController.Instance, Outline::new);
    }

    public static KeyedRegister<Form> forms(String namespace, String displayName) {
        return new KeyedRegister<>("form", namespace, displayName, FormController.Instance, Form::new);
    }
}
