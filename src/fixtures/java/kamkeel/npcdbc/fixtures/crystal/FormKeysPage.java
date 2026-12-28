package kamkeel.npcdbc.fixtures.crystal;

import com.crystalgui.application.AppContext;
import com.crystalgui.application.state.Replica;
import com.crystalgui.core.property.Property;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.ColorSelector;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;
import com.crystalgraphics.net.object.CgNetCommand;

/**
 * Built by the client only, on the application's own thread.
 */
final class FormKeysPage extends UIElement {
    private static final StyleSheet STYLE = StyleSheet.parse(
        ".form-keys { width: 400px; max-height: 100%; overflow: auto; padding: 8px; gap: 4px; background-color: #202028F0; border-radius: 4px; }"
            + ".form-keys > * { flex-shrink: 0; }");

    private final Replica<FormKeysModel> model;

    FormKeysPage(AppContext app) {
        model = app.state(FormKeysApp.STATE);
        addClass("form-keys");
        whileConnected(() -> {
            StyleEngine styles = document().styles();
            styles.addStylesheet(STYLE);
            return () -> styles.removeStylesheet(STYLE);
        });

        UIText forms = new UIText("");
        forms.bind(UIText.TEXT, model.value(keys -> String.join("\n", keys.forms)));
        forms.setId("forms");
        TextField formName = new TextField();
        formName.setMaxLength(FormKeysModel.MAX_NAME);
        formName.bindBidirectional(TextField.TEXT, model.edited(keys -> keys.name, (keys, name) -> keys.name = name));
        formName.setId("formName");
        ColorSelector color = new ColorSelector();
        Property<Integer> picked = model.edited(keys -> keys.color, (keys, value) -> keys.color = value);
        color.bind(ColorSelector.COLOR, picked);
        // bindBidirectional misses what the player picks, a bug in Crystal's ColorSelector.
        color.onColorChanged.connect(picked::set);
        color.setId("color");
        UIText answer = new UIText("");
        answer.bind(UIText.TEXT, model.value(keys -> keys.answer));
        answer.setId("answer");
        TextField unlimited = new TextField();
        unlimited.setId("unlimited");
        unlimited.onSubmit.connect(text -> model.send(FormKeysApp.LARGE, text));
        // Clicked by the trial, so the long parts come last.
        append(formName, button("save", "Save on server", FormKeysApp.SAVE), button("travel", "Travel to the Nether", FormKeysApp.TRAVEL),
            button("kick", "Kick me", FormKeysApp.KICK), answer, unlimited, color, forms);
    }

    private Button button(String id, String label, CgNetCommand<Void> command) {
        Button button = new Button(label);
        button.setId(id);
        button.onPressed.connect(() -> model.send(command, null));
        return button;
    }
}
