package kamkeel.npcdbc.fixtures.crystal;

import com.crystalgui.net.window.Networked;
import com.crystalgui.net.window.ServerScope;
import com.crystalgui.net.window.UiType;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.ColorSelector;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;

public final class FormKeysPanel extends UIElement implements Networked<FormKeysModel> {
    public static final UiType<FormKeysPanel, FormKeysModel> TYPE = UiType.of("npcdbc:fixture_form_keys", FormKeysPanel::new);

    public TextField formName;
    public TextField unlimited;
    public ColorSelector color;
    public Button save = new Button("Save on server");
    public UIText answer = new UIText("");

    @Override
    public void build(FormKeysModel model) {
        addClass("form-keys");
        layout(style -> style.paddingAll(8).gapAll(4));
        model.forms.forEach((key, name) -> append(new UIText(name + "  " + key)));
        formName.setMaxLength(64);
        append(formName, color, save, answer, unlimited);
    }

    @Override
    public void serve(FormKeysModel model, ServerScope io) {
        io.on(formName, TextField.TEXT_CHANGED, (context, text) -> model.name = text);
        io.on(unlimited, TextField.COMMITTED, (context, text) -> model.large = text);
        io.on(color, ColorSelector.CHANGED, (context, value) -> model.color = value);
        io.on(save, Button.ACTIVATE, context -> model.saves++);
        io.project(answer, model::answer, UIText::setText);
    }

    @Override
    public String title(FormKeysModel model) {
        return "Form keys";
    }
}
