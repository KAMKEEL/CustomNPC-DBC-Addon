package kamkeel.npcdbc.client.gui.hud;

import kamkeel.npcdbc.client.KeyHandler;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.player.PlayerRecords;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.form.PlayerForms;
import kamkeel.npcdbc.network.DBCNetwork;
import kamkeel.npcdbc.network.packets.player.FormRequest;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The Form Wheel for record forms: held open with its key, the slot under the mouse is selected on release. A click
 * on an empty slot, or a right click on any, puts a form into it; a click in the middle clears the selection. It
 * shows names only, until the old wheel is redone for both kinds of form.
 */
public class RecordFormWheel extends GuiScreen {
    private static final int FORMS_PER_PAGE = 8, EMPTY = -1, MORE = -2;

    private final Slot[] slots = new Slot[FormBook.WHEEL_SLOTS];
    private final List<RecordForm> owned = new ArrayList<>();
    private final RecordId[] wheel = new RecordId[FormBook.WHEEL_SLOTS];
    private RecordId chosen;
    private int hovered = -1, assigning = -1, page;

    public RecordFormWheel() {
        for (int i = 0; i < slots.length; i++)
            slots[i] = new Slot(i);
    }

    @Override
    public void initGui() {
        FormBook book = PlayerForms.book(mc.thePlayer);
        PlayerRecords records = PlayerForms.records(mc.thePlayer);
        owned.clear();
        for (RecordId id : records.owned().keySet())
            if (book.form(id) != null)
                owned.add(book.form(id));
        // A form that was taken away leaves its slot, or the server would refuse the next save
        for (int i = 0; i < wheel.length; i++) {
            RecordId id = FormBook.wheel(records, i);
            wheel[i] = owned.stream().anyMatch(form -> form.id().equals(id)) ? id : null;
        }
        chosen = records.selected(FormBook.SHELF.slot());
        listForms();
    }

    private void listForms() {
        buttonList.clear();
        if (assigning < 0)
            return;
        int x = width / 2 - 60, y = height / 2 - (FORMS_PER_PAGE + 2) * 11;
        buttonList.add(new GuiButton(EMPTY, x, y, 120, 20, I18n.format("npcdbc.wheelEmpty")));
        for (int i = page * FORMS_PER_PAGE; i < Math.min(owned.size(), (page + 1) * FORMS_PER_PAGE); i++)
            buttonList.add(new GuiButton(i, x, y += 22, 120, 20, owned.get(i).menuName()));
        if (owned.size() > FORMS_PER_PAGE)
            buttonList.add(new GuiButton(MORE, x, y + 22, 120, 20, I18n.format("npcdbc.wheelMore")));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == MORE) {
            page = (page + 1) % ((owned.size() + FORMS_PER_PAGE - 1) / FORMS_PER_PAGE);
        } else {
            wheel[assigning] = button.id == EMPTY ? null : owned.get(button.id).id();
            DBCNetwork.sendToServer(FormRequest.wheel(Arrays.asList(wheel)));
            assigning = -1;
        }
        listForms();
    }

    @Override
    public void updateScreen() {
        if (assigning < 0 && !keyHeld()) {
            if (hovered >= 0 && wheel[hovered] != null)
                select(wheel[hovered]);
            mc.displayGuiScreen(null);
        }
    }

    private static boolean keyHeld() {
        int code = KeyHandler.FormWheelKey.getKeyCode();
        return code < 0 ? Mouse.isButtonDown(code + 100) : code > 0 && Keyboard.isKeyDown(code);
    }

    private void select(RecordId id) {
        chosen = id;
        DBCNetwork.sendToServer(FormRequest.select(id));
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (assigning >= 0) {
            super.mouseClicked(mouseX, mouseY, button);
            return;
        }
        int slot = slotAt(mouseX, mouseY);
        if (slot < 0) {
            if (button == 0 && chosen != null)
                select(null);
        } else if (button == 1 || wheel[slot] == null) {
            assigning = slot;
            page = 0;
            listForms();
        } else if (button == 0) {
            select(wheel[slot]);
        }
    }

    private float scale() {
        return Math.min(width, height) / 340f;
    }

    /** The slot the mouse points to, or -1 near the middle. Slot 0 is at the top, the rest go anticlockwise. */
    private int slotAt(int mouseX, int mouseY) {
        float x = width / 2f - mouseX, y = height / 2f - mouseY;
        if (Math.sqrt(x * x + y * y) <= 45 * scale())
            return -1;
        int degree = Math.round((float) Math.toDegrees(Math.atan2(y, x)));
        return Math.floorMod((degree - 180) / -60 - 1, FormBook.WHEEL_SLOTS);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawGradientRect(0, 0, width, height, 0x66000000, 0xaa000000);
        if (assigning >= 0) {
            super.drawScreen(mouseX, mouseY, partialTicks);
            return;
        }
        hovered = slotAt(mouseX, mouseY);

        GL11.glPushMatrix();
        GL11.glTranslatef(width / 2f, height / 2f, 0);
        GL11.glScalef(scale(), scale(), 1);
        for (int i = 0; i < slots.length; i++) {
            slots[i].setHoveredState(i == hovered);
            double angle = Math.toRadians(60 * i);
            double out = i % 3 == 0 ? 80 : 95;
            double shift = i == 1 || i == 2 ? 10 : i == 4 || i == 5 ? -10 : 0;
            GL11.glPushMatrix();
            GL11.glTranslated(shift - out * Math.sin(angle), -out * Math.cos(angle), 0);
            float grow = 1 + 0.1f * slots[i].getSegmentScale();
            GL11.glScalef(grow, grow, 1);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            slots[i].draw(fontRendererObj);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glPopMatrix();
        }
        GL11.glPopMatrix();
        GL11.glColor4f(1, 1, 1, 1);
        if (chosen != null)
            drawCenteredString(fontRendererObj, I18n.format("npcdbc.wheelClear"), width / 2, height / 2 - 4, 0xffffff);
    }

    @Override
    public void handleKeyboardInput() {
        super.handleKeyboardInput();
        // The player keeps walking while the wheel is open
        KeyBinding.setKeyBindState(Keyboard.getEventKey(), Keyboard.getEventKeyState());
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private final class Slot extends WheelSegment {
        private Slot(int index) {
            super(index);
        }

        @Override
        protected void drawWheelItem(FontRenderer fontRenderer) {
            RecordForm form = wheel[index] == null ? null : PlayerForms.book(mc.thePlayer).form(wheel[index]);
            if (form == null)
                return;
            String name = form.menuName();
            fontRenderer.drawStringWithShadow(name, -fontRenderer.getStringWidth(name) / 2, -4,
                wheel[index].equals(chosen) ? 0x55ff55 : 0xffffff);
            GL11.glColor4f(1, 1, 1, 1);
        }
    }
}
