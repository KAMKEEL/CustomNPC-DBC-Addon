package kamkeel.npcdbc.fixtures.crystal;

import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.core.key.KeyNames;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.data.form.Form;

import java.util.Map;
import java.util.TreeMap;

/**
 * Server side of the trial screen.
 */
public class FormKeysModel {
    final Map<ResourceKey, String> forms = new TreeMap<>();
    String name = "";
    String large = "";
    int color = 0xFFFFFFFF;
    int saves;

    FormKeysModel() {
        for (Form form : FormController.getInstance().customForms.values())
            forms.put(KeyNames.unique(KeyNames.from(form.name, "form_" + form.id), forms::containsKey), form.menuName);
    }

    String answer() {
        return saves == 0 ? "Nothing saved yet" : "Server saved " + ResourceKey.custom(KeyNames.from(name, "form")) + " " + String.format("%08X", color) + " (" + saves + ")" + (large.isEmpty() ? "" : " large " + large.length() + "/" + large.hashCode());
    }
}
