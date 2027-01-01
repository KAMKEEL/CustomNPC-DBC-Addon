package kamkeel.npcdbc.fixtures.editor;

import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.widget.config.control.ColorControl;
import com.crystalgui.widget.overlay.Dialog;
import com.crystalgui.widget.overlay.Dropdown;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** What Crystal's lists and color pickers need to sit in this screen. */
final class Popups {
    /**
     * A list's rows are inside the dropdown's shadow tree, where no sheet of the page reaches, and Crystal's own sheet
     * gives them 14px. So this one is added for each dropdown's tree.
     */
    private static final StyleSheet LIST = StyleSheet.parse("""
        menuitem { min-height: 32px; }
        menuitem::part(label) { font-family: "Minecraft"; font-size: 20px; text-offset: 0 2px; }
        """);

    private final Set<ColorControl> colors = Collections.newSetFromMap(new WeakHashMap<>());

    /** A picker is a dialog, which a press elsewhere leaves open, so the page closes it. */
    Popups(UIElement page) {
        page.events.getGroup(MouseEvent.Down.class).attachListener((element, event) -> {
            for (ColorControl color : colors)
                if (!holds(color, (UIElement) event.getTarget()))
                    for (UIElement child : color.swatch().children())
                        if (child instanceof Dialog dialog && dialog.isOpen())
                            dialog.close();
        }, true, false);
    }

    /** Takes every list and color field at or under {@code element}. */
    void dress(UIElement element) {
        if (element instanceof ColorControl color)
            colors.add(color);
        if (element instanceof Dropdown list)
            dress(list);
        element.children().forEach(this::dress);
    }

    private void dress(Dropdown list) {
        list.whileConnected(() -> {
            StyleEngine styles = list.document().styles();
            var rows = list.shadowRoot();
            styles.addStylesheet(LIST, rows);
            return () -> styles.removeStylesheet(LIST, rows);
        });
        // As wide as its field.
        list.attachListener(() -> {
            if (list.box() != null)
                StyleGroup.inlinePipeline(list.getMenu().getStyle().getLayoutGroup(),
                    layout -> layout.minWidth(list.box().width()));
        });
    }

    private static boolean holds(UIElement holder, UIElement element) {
        for (UIElement at = element; at != null; at = at.parentElement())
            if (at == holder)
                return true;
        return false;
    }
}
