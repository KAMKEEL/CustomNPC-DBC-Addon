package kamkeel.npcdbc.fixtures.crystal;

import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgObjectCodec;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.core.key.KeyNames;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.data.form.Form;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * What the server sends to the trial screen. The client makes an empty one and fills it.
 */
public class FormKeysModel {
    static final int MAX_NAME = 64;
    public static final CgObjectCodec<FormKeysModel> CODEC = CgCodecs.fieldsOf(FormKeysModel.class).readOnly("forms").readOnly("answer").build();

    public List<String> forms = new ArrayList<>();
    public String name = "";
    public int color = 0xFFFFFFFF;
    public String answer = "Nothing saved yet";
    private transient int saves;

    static FormKeysModel ofServer() {
        Map<ResourceKey, String> names = new TreeMap<>();
        for (Form form : FormController.getInstance().customForms.values())
            names.put(KeyNames.unique(KeyNames.from(form.name, "form_" + form.id), names::containsKey), form.menuName);
        FormKeysModel model = new FormKeysModel();
        names.forEach((key, name) -> model.forms.add(name + "  " + key));
        return model;
    }

    void limitName() {
        if (name.length() > MAX_NAME)
            name = name.substring(0, MAX_NAME);
    }

    void save() {
        answer = "Server saved " + ResourceKey.custom(KeyNames.from(name, "form")) + " " + String.format("%08X", color) + " (" + ++saves + ")";
    }
}
