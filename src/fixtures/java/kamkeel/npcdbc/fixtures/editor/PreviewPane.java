package kamkeel.npcdbc.fixtures.editor;

import com.crystalgraphics.mc.entity.CgEntityRef;
import com.crystalgraphics.mc.render.entity.CgEntityPicture;
import com.crystalgraphics.mc.render.entity.CgEntityPose;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.config.ConfigDescriptor;
import com.crystalgui.core.property.Property;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.widget.config.Configurator;
import com.crystalgui.widget.config.ConfiguratorGroup;
import com.crystalgui.widget.config.ConfiguratorPanel;
import com.crystalgui.widget.config.control.ColorControl;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.display.FrameStatsOverlay;
import com.crystalgui.widget.game.EntityView;
import com.crystalgui.widget.text.UIText;
import kamkeel.npcdbc.config.ConfigDBCClient;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * What the open record looks like: the player in the draft, or a card for a kind that has no picture. Left drag turns,
 * right drag moves up and down, the wheel zooms.
 */
final class PreviewPane extends UIElement {
    private static final float MAX_ZOOM = 4, PLAYER_HEIGHT = 1.9f;

    private final EntityView view = new EntityView(CgEntityPicture.of(CgEntityRef.player()).hook(DraftPreview.HOOK));
    private final UIText title = new UIText("");
    private final UIText state = new UIText("");
    private final UIElement card = new UIElement();
    private final UIElement buttons = new UIElement();
    private final Button toggle = new Button("");
    private final Button renderer = new Button("");
    private final UIElement look = new UIElement();
    private final Popups popups;
    Runnable onToggle = () -> { };
    private boolean wide;
    float yaw = 20, tilt, zoom = 1, pan;
    private float fitted, size = 1;

    PreviewPane(Popups popups) {
        this.popups = popups;
        addClass("preview");
        addClass("panel");
        view.addClass("preview-view");
        view.setId("preview");
        view.events.getGroup(MouseEvent.Down.class).attachListener((element, event) -> {
            boolean move = event.getButtonId() == CgMouseCodes.RIGHT_BUTTON;
            float startYaw = yaw, startTilt = tilt, startPan = pan;
            Drag.start(view, event.getPosition().x(), event.getPosition().y(), (x, y, fromX, fromY, dx, dy) -> {
                if (move) {
                    pan = startPan + dy;
                } else {
                    yaw = startYaw - dx * 0.7f;
                    tilt = Math.max(-30, Math.min(30, startTilt + dy * 0.2f));
                }
                apply();
            });
            event.stopPropagation();
        }, false, true);
        view.events.getGroup(MouseEvent.Scroll.class).attachListener((element, event) -> {
            float before = zoom;
            zoom = Math.max(0.5f, Math.min(MAX_ZOOM, zoom * (event.getScroll() > 0 ? 0.87f : 1.15f)));
            pan *= zoom / before;
            event.stopPropagation();
            apply();
        }, false, true);

        card.addClass("preview-card");
        card.setId("card");
        card.setDisplayed(false);
        buttons.addClass("bar");
        toggle.setId("preview-toggle");
        toggle.onPressed.connect(() -> onToggle.run());
        buttons.append(toggle);
        // Which of the two renderers draws the aura, starting with the player's own setting.
        renderer.setId("preview-renderer");
        renderer.onPressed.connect(() -> {
            DraftPreview.dbcAura = !DraftPreview.dbcAura;
            showRenderer();
        });
        DraftPreview.dbcAura = !ConfigDBCClient.RevampAura;
        showRenderer();
        buttons.append(renderer);
        buttons.append(button("view-front", "Front", () -> look(0, 1, false)));
        buttons.append(button("view-back", "Back", () -> look(180, 1, false)));
        buttons.append(button("view-head", "Head", () -> look(20, 3, true)));
        buttons.append(button("view-fps", "FPS", () -> FrameStatsOverlay.toggleOn(document())));
        append(title, view, card, state, buttons, look);
        DraftPreview.base = DraftPreview.Base.OWN;
        showLook(true);
        // The picture's size follows the view's, which is known only after a layout.
        onConnected(() -> document().animation().every(this, dt -> {
            Box box = view.box();
            if (box != null && box.height() != fitted)
                apply();
            return true;
        }));
        apply();
    }

    void title(String text) {
        title.setText(text);
    }

    /** The button that shows or hides what goes along with the record; null hides it. */
    void toggle(String label) {
        toggle.setDisplayed(label != null);
        if (label != null)
            toggle.setText(label);
    }

    void hasAura(boolean aura) {
        renderer.setDisplayed(aura);
    }

    private void showRenderer() {
        renderer.setText(DraftPreview.dbcAura ? "Renderer: DBC" : "Renderer: Revamp");
    }

    /** The character the preview draws on: what shows wherever a record leaves the look alone. No record has it. */
    private void showLook(boolean collapsed) {
        look.removeAll();
        ConfiguratorPanel panel = new ConfiguratorPanel();
        panel.addClass("look");
        ConfiguratorGroup group = new ConfiguratorGroup("Your character (preview only)", collapsed);
        group.setId("look");
        panel.append(group);
        Configurator race = panel.propTo(group.content(),
            ConfigDescriptor.select("look-race", "Race", DraftPreview.RACES),
            Property.derived(() -> DraftPreview.RACES.get(DraftPreview.base.race() + 1), value -> {
                DraftPreview.base = DraftPreview.base.race(DraftPreview.RACES.indexOf(value) - 1);
            }));
        race.setId("field-look-race");
        popups.dress(race);
        color(panel, group, "hair", "Hair", () -> DraftPreview.base.hair(),
            value -> DraftPreview.base = DraftPreview.base.color(0, value));
        color(panel, group, "eye", "Eye", () -> DraftPreview.base.eye(),
            value -> DraftPreview.base = DraftPreview.base.color(1, value));
        color(panel, group, "body", "Body", () -> DraftPreview.base.body(),
            value -> DraftPreview.base = DraftPreview.base.color(2, value));
        color(panel, group, "c1", "Body C1", () -> DraftPreview.base.bodyC1(),
            value -> DraftPreview.base = DraftPreview.base.color(3, value));
        color(panel, group, "c2", "Body C2", () -> DraftPreview.base.bodyC2(),
            value -> DraftPreview.base = DraftPreview.base.color(4, value));
        color(panel, group, "c3", "Body C3", () -> DraftPreview.base.bodyC3(),
            value -> DraftPreview.base = DraftPreview.base.color(5, value));
        group.content().append(button("look-reset", "Back to my own", () -> {
            DraftPreview.base = DraftPreview.Base.OWN;
            showLook(false);
        }));
        look.append(panel);
    }

    private void color(ConfiguratorPanel panel, ConfiguratorGroup group, String id, String label,
                       Supplier<Integer> get, Consumer<Integer> set) {
        Configurator row = panel.propTo(group.content(), ConfigDescriptor.color("look-" + id, label),
            Property.derived(get, value -> set.accept(Popups.opaque(value))));
        row.setId("field-look-" + id);
        if (row.control() instanceof ColorControl color)
            color.zeroLabel("my own");
        popups.dress(row);
    }

    /** An aura reaches far past the player, so the picture steps back for one. */
    void wide(boolean wide) {
        this.wide = wide;
        apply();
    }

    /** Text in place of the picture; null brings the picture back. */
    void card(List<String> lines) {
        card.removeAll();
        if (lines != null)
            for (String line : lines)
                card.append(new UIText(line));
        card.setDisplayed(lines != null);
        view.setDisplayed(lines == null);
        state.setDisplayed(lines == null);
        buttons.setDisplayed(lines == null);
        look.setDisplayed(lines == null);
    }

    /** A bigger form grows from its feet, so the picture moves down by half of the growth. */
    void size(float size) {
        this.size = size;
        apply();
    }

    private void look(float turn, float scale, boolean head) {
        yaw = turn;
        tilt = 0;
        zoom = scale;
        Box box = view.box();
        float units = box == null ? 0 : fit(box) * zoom;
        // From the middle of the player to the middle of the head.
        pan = head ? units * size * (PLAYER_HEIGHT / 2 - 0.35f) : 0;
        apply();
    }

    private float fit(Box box) {
        // The view's own fit is the bare player's; DBC's hair and wider forms need room.
        return box.height() * (wide ? 0.27f : 0.6f) / PLAYER_HEIGHT;
    }

    private void apply() {
        view.pose().set(new CgEntityPose(yaw, yaw, 0, tilt, Float.NaN, Float.NaN));
        Box box = view.box();
        fitted = box == null ? 0 : box.height();
        view.entityPicture().scale(box == null ? 0 : fit(box) * zoom);
        DraftPreview.panY = pan + (wide && box != null ? box.height() * 0.17f : 0) + (box == null ? 0 : fit(box) * zoom * (size - 1) * PLAYER_HEIGHT / 2);
        state.setText("Turned " + Math.round(((yaw % 360) + 360) % 360) + "°   zoom " + Math.round(zoom * 100)
            + "%   drag: turn, right drag: move, wheel: zoom");
    }

    private Button button(String id, String label, Runnable action) {
        Button button = new Button(label);
        button.setId(id);
        button.onPressed.connect(action::run);
        return button;
    }
}
