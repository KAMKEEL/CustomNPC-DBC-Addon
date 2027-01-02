package kamkeel.npcdbc.fixtures.editor;

import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.Dialog;
import com.crystalgui.widget.text.UIText;
import kamkeel.npcdbc.core.key.KeyNames;

import java.util.function.BiConsumer;

/** Asks for a new record's name and key. The key follows the name until it is typed in, and is fixed after. */
final class NewRecordDialog {
    private final Dialog dialog;
    private final SampleData.Entry parent, top;
    private final TextField name = new TextField(), key = new TextField();
    private final UIText reason = new UIText("");
    private final Button create = new Button("Create");
    private final BiConsumer<String, String> created;
    private boolean following = true, filling;

    static void open(UIElement from, SampleData.Entry parent, BiConsumer<String, String> created) {
        UIDocument window = from.document();
        if (window != null)
            new NewRecordDialog(parent, created).show(window);
    }

    private NewRecordDialog(SampleData.Entry parent, BiConsumer<String, String> created) {
        this.parent = parent;
        this.created = created;
        SampleData.Entry at = parent;
        while (!at.isTop())
            at = at.parent;
        top = at;
        dialog = new Dialog("New " + parent.kind.noun + (parent.isTop() ? "" : " under " + parent.label()));
        dialog.addClass("new-record");

        name.setId("new-name");
        name.setMaxLength(40);
        key.setId("new-key");
        key.setMaxLength(100);
        // Published as typed: otherwise a field takes the first Escape to undo its text, and the pop-up stays.
        name.setUpdateMode(TextField.UpdateMode.IMMEDIATE);
        key.setUpdateMode(TextField.UpdateMode.IMMEDIATE);
        UIText prefix = new UIText("custom/");
        UIElement keyLine = new UIElement();
        keyLine.addClass("new-key-line");
        keyLine.append(prefix, key);
        UIText fixed = new UIText("The key cannot be changed later.");
        fixed.addClass("prompt-detail");
        reason.addClass("new-reason");
        reason.setId("new-reason");
        create.setId("new-create");
        Button cancel = new Button("Cancel");
        cancel.setId("new-cancel");
        UIElement actions = new UIElement();
        actions.addClass("dialog-actions");
        actions.append(create, cancel);
        dialog.getContent().append(caption("Name"), name, caption("Key"), keyLine, fixed, reason, actions);

        name.onTextChanged.connect(text -> {
            if (following) {
                filling = true;
                String plain = SampleData.labelled(parent.kind, text);
                key.setText(plain.isEmpty() ? "" : KeyNames.from(plain, parent.kind.noun));
                filling = false;
            }
            check();
        });
        key.onTextChanged.connect(text -> {
            if (!filling)
                following = false;
            check();
        });
        name.onSubmit.connect(text -> accept());
        key.onSubmit.connect(text -> accept());
        create.onPressed.connect(this::accept);
        cancel.onPressed.connect(dialog::close);
        check();
    }

    private static UIText caption(String text) {
        UIText caption = new UIText(text);
        caption.addClass("prompt-caption");
        return caption;
    }

    private void show(UIDocument window) {
        window.addOverlay(dialog, null);
        dialog.removeWhenClosed();
        dialog.showModal();
        window.focus().requestFocus(name);
    }

    private String refusal() {
        return SampleData.refusal(top, name.getText(), key.getText());
    }

    private void check() {
        String why = refusal();
        reason.setText(why == null ? "" : why);
        create.setEnabled(why == null);
    }

    private void accept() {
        if (!dialog.isOpen() || refusal() != null)
            return;
        dialog.close();
        created.accept(name.getText().trim(), key.getText());
    }
}
