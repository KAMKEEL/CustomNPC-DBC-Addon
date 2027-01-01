package kamkeel.npcdbc.fixtures.editor;

import com.crystalgraphics.mc.entity.CgEntityRef;
import com.crystalgraphics.mc.render.entity.CgEntityPicture;
import com.crystalgraphics.mc.render.entity.CgEntityPose;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.display.FrameStatsOverlay;
import com.crystalgui.widget.game.EntityView;
import com.crystalgui.widget.text.UIText;

/**
 * The player in the draft: left drag turns, right drag moves up and down, the wheel zooms.
 */
final class PreviewPane extends UIElement {
    private static final float MAX_ZOOM = 4, PLAYER_HEIGHT = 1.9f;

    private final EntityView view = new EntityView(CgEntityPicture.of(CgEntityRef.player()).hook(DraftPreview.HOOK));
    private final UIText title = new UIText("");
    private final UIText state = new UIText("");
    float yaw = 20, tilt, zoom = 1, pan;
    private float fitted, size = 1;

    PreviewPane() {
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

        UIElement buttons = new UIElement();
        buttons.addClass("bar");
        buttons.append(button("view-front", "Front", () -> look(0, 1, false)));
        buttons.append(button("view-back", "Back", () -> look(180, 1, false)));
        buttons.append(button("view-head", "Head", () -> look(20, 3, true)));
        buttons.append(button("view-fps", "FPS", () -> FrameStatsOverlay.toggleOn(document())));
        append(title, view, state, buttons);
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

    private static float fit(Box box) {
        // The view's own fit is the bare player's; DBC's hair and wider forms need room.
        return box.height() * 0.6f / PLAYER_HEIGHT;
    }

    private void apply() {
        view.pose().set(new CgEntityPose(yaw, yaw, 0, tilt, Float.NaN, Float.NaN));
        Box box = view.box();
        fitted = box == null ? 0 : box.height();
        view.entityPicture().scale(box == null ? 0 : fit(box) * zoom);
        DraftPreview.panY = pan + (box == null ? 0 : fit(box) * zoom * (size - 1) * PLAYER_HEIGHT / 2);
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
