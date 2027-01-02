package kamkeel.npcdbc.fixtures.editor;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.config.Configurator;
import com.crystalgui.widget.config.ConfiguratorGroup;
import com.crystalgui.widget.config.control.ColorControl;
import com.crystalgui.widget.config.control.MaskControl;
import com.crystalgui.widget.config.control.NumberControl;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.Dialog;
import com.crystalgui.widget.overlay.Dropdown;
import com.crystalgui.widget.text.UIText;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import kamkeel.npcdbc.fixtures.Watchdog;
import kamkeel.npcdbc.fixtures.editor.SampleData.Entry;
import kamkeel.npcdbc.fixtures.editor.SampleData.Kind;
import com.crystalgui.application.ApplicationRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.util.ScreenShotHelper;
import net.minecraftforge.client.ClientCommandHandler;
import org.joml.Vector3f;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.DoublePredicate;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Uses the trial screen with real input events at two GUI scales, takes screenshots and counts frames.
 */
public class EditorTest {
    private static final long STEP_MILLIS = 600;
    private static final int MEASURE_MILLIS = 5000;
    private static final int MAX_WAITS = 40;

    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<String> report;
    private final List<Runnable> steps = new ArrayList<>();
    private int index, waits, frames, errors, printed = -1;
    private long nextAt, framesSince;
    private float[] at;
    private volatile boolean done;

    public EditorTest(List<String> report) {
        this.report = report;
        nextAt = System.currentTimeMillis() + 5000;
        steps.add(() -> {
            mc.gameSettings.limitFramerate = 260;
            Display.setVSyncEnabled(false);
            resize(1600, 900);
        });
        steps.add(this::showWorld);
        steps.add(this::showWorld);
        measureFrames("world before");
        open(2);
        steps.add(() -> screenshot("editor-1-scale2"));
        measureFrames("screen");
        reusesRows();

        steps.add(() -> click(page -> element(page, "tab-Display")));
        drag("God aura onto the aura slot", Kind.AURA, "God aura", page -> element(page, "slot-aura"), 0.5f);
        steps.add(() -> check("the aura slot holds the dragged aura",
            page -> "God aura".equals(name(page.inspector.entry, page, "aura"))));
        steps.add(() -> click(page -> element(page, "reset-aura")));
        steps.add(() -> check("reset inherits the aura again",
            page -> "Golden aura".equals(name(page.inspector.entry, page, "aura"))));

        steps.add(() -> click(page -> page.tabs.get(Kind.FORM)));
        steps.add(() -> click(page -> element(page, "tab-General")));
        drag("a form onto the child form slot", Kind.FORM, "Berserker", page -> element(page, "slot-childForm"), 0.5f);
        steps.add(() -> check("the child form slot holds it",
            page -> "Berserker".equals(name(page.inspector.entry, page, "childForm"))));
        steps.add(() -> check("dragging did not switch the inspector",
            page -> page.inspector.entry.name.equals("Super Saiyan 2")));

        drag("Berserker onto Super Saiyan God", Kind.FORM, "Berserker",
            page -> page.trees.get(Kind.FORM).rowOf("Super Saiyan God"), 0.5f);
        steps.add(() -> check("dropping on a record makes it the parent",
            page -> find(page, "Berserker").parent.name.equals("Super Saiyan God")));
        steps.add(() -> screenshot("editor-2-reparented"));
        drag("Super Saiyan God above Super Saiyan", Kind.FORM, "Super Saiyan God",
            page -> page.trees.get(Kind.FORM).rowOf("Super Saiyan"), 0.1f);
        steps.add(() -> check("dropping between records reorders",
            page -> page.data.top(Kind.FORM).children.get(0).name.equals("Super Saiyan God")));

        steps.add(() -> click(page -> page.trees.get(Kind.FORM).rowOf("Super Saiyan Blue")));
        steps.add(() -> check("a click opens the record", page -> page.inspector.entry.name.equals("Super Saiyan Blue")));
        steps.add(() -> click(page -> element(page, "tab-Display")));
        steps.add(() -> screenshot("editor-3-inherited"));
        steps.add(() -> click(page -> element(page, "reset-eyeColor")));
        steps.add(() -> check("reset drops the own value",
            page -> !page.inspector.entry.own.containsKey("eyeColor")));
        steps.add(() -> screenshot("editor-4-reset"));
        steps.add(() -> check("set, unset, list and slot controls share their edges",
            page -> sameEdges(page, "field-eyeColor", "field-auraColor", "field-eyeMode", "slot-aura")));
        steps.add(() -> click(page -> element(page, "clear-eyeColor")));
        steps.add(() -> check("a child can have no color where its parent has one",
            page -> Integer.valueOf(0).equals(page.inspector.entry.own.get("eyeColor"))
                && (Integer) page.inspector.entry.parent.value(page.data.field(Kind.FORM, "eyeColor")) != 0));
        shot("editor-4b-no-color");
        steps.add(() -> click(page -> element(page, "reset-eyeColor")));
        steps.add(() -> check("reset takes the parent's color back",
            page -> !page.inspector.entry.own.containsKey("eyeColor")));

        steps.add(() -> press(page -> page.preview.children().get(1), 0.5f, 0.5f, 0));
        steps.add(() -> move(-100, 0, true));
        steps.add(() -> move(-150, 0, true));
        steps.add(() -> pointer(0, false));
        steps.add(() -> check("dragging the preview turns the player", page -> page.preview.yaw > 60));
        steps.add(() -> screenshot("editor-5-turned"));
        steps.add(() -> wheel(page -> page.preview.children().get(1), -1));
        steps.add(() -> wheel(page -> page.preview.children().get(1), -1));
        steps.add(() -> wheel(page -> page.preview.children().get(1), -1));
        steps.add(() -> check("the wheel up zooms in", page -> page.preview.zoom > 1.2f));
        steps.add(() -> screenshot("editor-6-zoomed"));
        steps.add(() -> click(page -> element(page, "view-head")));
        steps.add(() -> screenshot("editor-7-head"));
        steps.add(() -> click(page -> element(page, "view-back")));
        steps.add(() -> screenshot("editor-8-back"));
        steps.add(() -> click(page -> element(page, "view-front")));
        steps.add(() -> click(page -> page.trees.get(Kind.FORM).rowOf("Berserker")));
        steps.add(() -> screenshot("editor-9-berserker"));

        record("Super Saiyan", Kind.FORM);
        shot("editor-p1-form");
        steps.add(() -> click(page -> element(page, "preview-toggle")));
        shot("editor-p2-form-aura");
        steps.add(() -> check("the form's aura was drawn", page -> DraftPreview.auras > 0));
        steps.add(() -> click(page -> element(page, "preview-toggle")));
        record("God aura", Kind.AURA);
        shot("editor-p3-aura-alone");
        steps.add(() -> click(page -> element(page, "preview-toggle")));
        shot("editor-p4-aura-character");
        steps.add(() -> click(page -> element(page, "preview-toggle")));
        record("Blue aura", Kind.AURA);
        shot("editor-p5-blue-aura");
        record("Golden lightning", Kind.AURA);
        shot("editor-p5b-lightning");
        record("White glow", Kind.OUTLINE);
        shot("editor-p6-outline-white");
        steps.add(() -> check("the outline was drawn", page -> DraftPreview.outlines > 0));
        record("Black edge", Kind.OUTLINE);
        shot("editor-p7-outline-black");
        record("Savior chest", Kind.OVERLAY);
        shot("editor-p8-overlay");
        record("Savior eyes", Kind.OVERLAY);
        steps.add(() -> click(page -> element(page, "view-head")));
        shot("editor-p8b-overlay-eyes");
        steps.add(() -> click(page -> element(page, "view-front")));
        record("Kamehameha", Kind.SKILL);
        shot("editor-p9-skill");
        record("Super Saiyan", Kind.FORM);
        shot("editor-p10-form-after");
        steps.add(() -> click(page -> element(page, "tab-Mastery")));
        steps.add(() -> click(page -> element(page, "group-Ki-Drain-Settings").children().get(0)));
        shot("editor-p11-mastery");
        steps.add(() -> click(page -> element(page, "group-Health-Requirement-Settings").children().get(0)));
        scrollTo("field-health.requirement");
        shot("editor-p11b-health");
        steps.add(() -> check("a slider with no room for a track is hidden",
            page -> inside(element(page, "field-health.requirement"), Slider.class).box() == null));
        scrubs("down", -60, value -> value > 0 && value < 100);
        scrubs("to the slider's low end", -3000, value -> value == 0);
        scrubs("to the slider's high end", 3000, value -> value == 100);
        steps.add(() -> click(page -> element(page, "tab-Stackable")));
        shot("editor-p12-stackable");
        steps.add(() -> click(page -> element(page, "tab-Advanced")));
        steps.add(() -> click(page -> element(page, "group-Melee").children().get(0)));
        shot("editor-p13-advanced");
        steps.add(() -> click(page -> element(page, "tab-Attributes")));
        steps.add(() -> click(page -> element(page, "group-Attributes").children().get(0)));
        shot("editor-p14-attributes");
        steps.add(() -> click(page -> element(page, "tab-Display")));
        scrollTo("field-furType");
        pick("field-furType", 3);
        shot("editor-p15-fur");
        steps.add(() -> check("one list sets the fur", page -> "Saviour From Heaven".equals(page.inspector.entry.value(
            page.data.field(Kind.FORM, "furType")))));
        scrollTo("reset-furType");
        steps.add(() -> click(page -> element(page, "reset-furType")));
        popupsAndName();
        previewChoices();
        ticking();
        costs();
        wholeNumbers();

        steps.add(() -> press(page -> divider(page), 0.5f, 0.5f, 0));
        steps.add(() -> move(60, 0, true));
        steps.add(() -> move(120, 0, true));
        steps.add(() -> pointer(0, false));
        steps.add(() -> report.add("      library width after dragging the divider: "
            + on(page -> page.split.first().box().width())));
        steps.add(() -> screenshot("editor-10-resized"));

        steps.add(() -> on(page -> {
            page.trees.get(Kind.AURA).delete(List.of(page.data.find(Kind.AURA, "Golden aura")));
            return true;
        }));
        steps.add(() -> click(page -> button(page, "Delete")));
        steps.add(() -> check("deleting an aura leaves no link to it",
            page -> name(find(page, "Super Saiyan"), page, "aura") == null));
        steps.add(() -> click(page -> element(page, "cancel")));
        steps.add(() -> check("cancel brings the sample data back", page -> find(page, "Berserker").parent.isTop()
            && "Golden aura".equals(name(find(page, "Super Saiyan"), page, "aura"))));
        steps.add(() -> screenshot("editor-10b-cancelled"));
        marksAndSearch();
        namesAndTags();
        raceList();
        createAndDelete();
        raceLooks();
        everyRace();

        record("God aura", Kind.AURA);
        steps.add(() -> click(page -> element(page, "close")));
        steps.add(this::showWorld);
        steps.add(() -> {
            mc.gameSettings.thirdPersonView = 2;
            mc.thePlayer.rotationPitch = 0;
        });
        steps.add(() -> screenshot("editor-11-world-after"));
        steps.add(() -> mc.gameSettings.thirdPersonView = 0);
        measureFrames("world after");
        open(3);
        steps.add(() -> screenshot("editor-12-scale3"));
        steps.add(() -> click(page -> element(page, "view-fps")));
        steps.add(() -> { });
        steps.add(() -> screenshot("editor-13-scale3-fps"));
        measureFrames("screen at scale 3");
        // The popups: a list and a color picker, each closed by a click beside it.
        record("God aura", Kind.AURA);
        scrollTo("field-type3D");
        steps.add(() -> click(page -> ((Configurator) element(page, "field-type3D")).control()));
        steps.add(() -> { });
        steps.add(() -> screenshot("editor-13b-list"));
        steps.add(() -> click(page -> page.status));
        record("White glow", Kind.OUTLINE);
        steps.add(() -> click(page -> ((Configurator) element(page, "field-innerColor")).control()));
        steps.add(() -> { });
        steps.add(() -> screenshot("editor-13c-color"));
        steps.add(() -> click(page -> page.status));
        steps.add(() -> click(page -> element(page, "close")));
        atSize(1280, 720);
        atSize(1024, 700);
        atSize(854, 480);
        atSize(640, 480);
        steps.add(() -> resize(1600, 900));
        // As a person gets it: by itself after joining, then by the command.
        steps.add(EditorHands::new);
        opened("the screen opens by itself for a person");
        steps.add(() -> click(page -> element(page, "close")));
        steps.add(() -> ClientCommandHandler.instance.executeCommand(mc.thePlayer, "/editor"));
        opened("/editor opens it again");
        steps.add(() -> screenshot("editor-14-command"));
        keptUntilTheWorldIsLeft();
        FMLCommonHandler.instance().bus().register(this);
    }

    /** A list, two color pickers one after the other, and a menu name rubbed out. */
    private void popupsAndName() {
        steps.add(() -> click(page -> element(page, "tab-Display")));
        scrollTo("field-eyeMode");
        steps.add(() -> click(page -> inside(element(page, "field-eyeMode"), Dropdown.class)));
        shot("editor-q1-list");
        steps.add(() -> click(page -> page.status));
        record("White glow", Kind.OUTLINE);
        steps.add(() -> click(page -> inside(element(page, "field-outerColor"), ColorControl.class).swatch()));
        shot("editor-q2-picker");
        steps.add(() -> click(page -> inside(element(page, "field-innerColor"), ColorControl.class).swatch()));
        steps.add(() -> check("a second swatch leaves one picker open", page -> openPickers(page) == 1));
        shot("editor-q3-other-picker");
        steps.add(() -> click(page -> page.status));
        steps.add(() -> check("a click away closes the picker", page -> openPickers(page) == 0));

        record("God aura", Kind.AURA);
        steps.add(() -> click(page -> inside(element(page, "field-menuName"), TextField.class)));
        steps.add(() -> key(CgKeyCodes.KEY_END, 1));
        steps.add(() -> key(CgKeyCodes.KEY_BACK, 20));
        shot("editor-q4-name-emptied");
        steps.add(() -> click(page -> page.preview.children().get(0)));
        steps.add(() -> { });
        steps.add(() -> check("an empty menu name is not taken",
            page -> "God aura".equals(page.inspector.entry.value(page.data.field(Kind.AURA, "menuName")))));
        shot("editor-q5-name-back");
    }

    /** The star and tint of unsaved records, and the search box. */
    private void marksAndSearch() {
        record("God aura", Kind.AURA);
        steps.add(() -> click(page -> element(page, "save")));
        steps.add(() -> check("a saved record has no mark", page -> !page.data.unsaved(Kind.AURA)));
        scrollTo("field-hasLightning");
        steps.add(() -> click(page -> inside(element(page, "field-hasLightning"), Checkbox.class)));
        steps.add(() -> check("an edit marks the record", page -> page.data.unsaved(page.inspector.entry)
            && page.tabs.get(Kind.AURA).getText().equals("Auras *")));
        shot("editor-u1-unsaved");
        // A second unsaved record: one is selected and one is not, beside saved ones.
        record("Blue aura", Kind.AURA);
        scrollTo("field-hasLightning");
        steps.add(() -> click(page -> inside(element(page, "field-hasLightning"), Checkbox.class)));
        shot("editor-u1b-two-unsaved");
        record("Golden aura", Kind.AURA);
        shot("editor-u1c-saved-selected");
        record("God aura", Kind.AURA);
        steps.add(() -> click(page -> element(page, "save")));
        steps.add(() -> check("saving takes the mark away", page -> !page.data.unsaved(page.inspector.entry)
            && page.tabs.get(Kind.AURA).getText().equals("Auras")));
        search("saiyan");
        steps.add(() -> check("a tag is found",
            page -> page.data.matches(Kind.AURA, "saiyan") > 0 && page.found.getText().isEmpty()));
        shot("editor-u2-search-tag");
        search("kame");
        steps.add(() -> check("matches in other kinds are named",
            page -> page.found.getText().equals("None in Auras. 2 in Skills.")));
        shot("editor-u3-search-elsewhere");
        search("lightning");
        shot("editor-u4-search-parents");
        search("");
        steps.add(() -> on(page -> {
            var top = page.data.top(Kind.AURA);
            Collections.swap(top.children, 0, 1);
            return true;
        }));
        steps.add(() -> check("reordering siblings is unsaved", page -> page.data.unsaved(page.data.top(Kind.AURA))));
        steps.add(() -> click(page -> element(page, "cancel")));
        steps.add(() -> check("cancel puts the order back", page -> !page.data.unsaved(Kind.AURA)));
    }

    /** A typed menu name renames the row, and tags are added and removed. */
    private void namesAndTags() {
        record("Super Saiyan", Kind.FORM);
        steps.add(() -> click(page -> element(page, "tab-General")));
        steps.add(() -> click(page -> inside(element(page, "field-menuName"), TextField.class)));
        steps.add(() -> key(CgKeyCodes.KEY_END, 1));
        steps.add(() -> key(CgKeyCodes.KEY_BACK, 30));
        steps.add(() -> type("goldy"));
        steps.add(() -> click(page -> page.status));
        steps.add(() -> { });
        steps.add(() -> check("a typed menu name shows in the tree and the heading",
            page -> page.inspector.entry.label().equals("goldy")
                && search(page.trees.get(Kind.FORM).rowOf("Super Saiyan"), UIText.class) != null
                && says(page.trees.get(Kind.FORM).rowOf("Super Saiyan"), "goldy *")));
        shot("editor-v1-renamed");
        steps.add(() -> click(page -> element(page, "tags")));
        steps.add(() -> { });
        steps.add(() -> click(page -> element(page, "add-tag")));
        steps.add(() -> type("hero"));
        steps.add(() -> key(CgKeyCodes.KEY_RETURN, 1));
        steps.add(() -> { });
        steps.add(() -> check("a tag is added and found", page -> page.inspector.entry.tags.contains("hero")
            && page.data.matches(Kind.FORM, "hero") > 0));
        shot("editor-v2-tag");
        steps.add(() -> click(page -> element(page, "tag-hero")));
        steps.add(() -> check("a tag is removed", page -> !page.inspector.entry.tags.contains("hero")));
        steps.add(() -> click(page -> page.status));
        steps.add(() -> click(page -> element(page, "cancel")));
    }

    /** A form's races: a list to tick, and race looks only for those. */
    private void raceList() {
        record("Super Saiyan", Kind.FORM);
        steps.add(() -> click(page -> element(page, "tab-General")));
        steps.add(() -> click(page -> inside(element(page, "field-races"), MaskControl.class).toggle()));
        steps.add(() -> { });
        shot("editor-v2b-races");
        steps.add(() -> click(page -> inside(element(page, "field-races"), MaskControl.class).panel().children()
            .stream().filter(box -> box instanceof Checkbox check && check.getLabel().equals("Namekian"))
            .findFirst().orElseThrow()));
        steps.add(() -> check("a ticked race is the form's",
            page -> page.data.isFor(page.inspector.entry, Races.ALL.get(3))));
        steps.add(() -> click(page -> page.status));
        steps.add(() -> click(page -> element(page, "tab-Display")));
        steps.add(() -> { });
        scrollTo("add-override");
        steps.add(() -> click(page -> element(page, "add-override")));
        steps.add(() -> { });
        // With rows below it, so that the list opens inside the window.
        scrollTo("field-eyeColor-block1");
        steps.add(() -> click(page -> inside(element(page, "field-races-block1"), MaskControl.class).toggle()));
        steps.add(() -> { });
        steps.add(() -> check("overrides are offered for the form's races only", page ->
            inside(element(page, "field-races-block1"), MaskControl.class).panel().children().size() == 3));
        shot("editor-v2c-race-choice");
        steps.add(() -> click(page -> page.status));
        steps.add(() -> click(page -> element(page, "cancel")));
    }

    private void createAndDelete() {
        steps.add(() -> click(page -> page.tabs.get(Kind.FORM)));
        rightClick(page -> page.trees.get(Kind.FORM).rowOf("Super Saiyan God"));
        shot("editor-v3-menu");
        steps.add(() -> click(page -> button(page, "New form under Super Saiyan God")));
        steps.add(() -> { });
        refused("nothing is typed", "Type a name.");
        steps.add(() -> type("Super Saiyan"));
        refused("the name is taken", "Another form has this name.");
        steps.add(() -> type(" Rose"));
        steps.add(() -> check("the key follows the name", page -> keyBox(page).getText().equals("super_saiyan_rose")
            && element(page, "new-create").isEnabled()));
        shot("editor-v3b-new");
        steps.add(() -> click(page -> element(page, "new-key")));
        steps.add(() -> type("/x"));
        refused("a key has a slash", "Not a usable key: use a to z, 0 to 9, _ - and dots, not at the end.");
        steps.add(() -> key(CgKeyCodes.KEY_BACK, 2));
        steps.add(() -> type("2"));
        steps.add(() -> click(page -> element(page, "new-name")));
        steps.add(() -> type(" Three"));
        steps.add(() -> check("a typed key stays as typed",
            page -> keyBox(page).getText().equals("super_saiyan_rose2")));
        steps.add(() -> key(CgKeyCodes.KEY_ESCAPE, 1));
        for (int i = 0; i < 4; i++)
            steps.add(() -> { });
        steps.add(() -> check("Escape makes nothing and leaves the editor open", page ->
            page.document().getElementById("new-name") == null && find(page, "Super Saiyan Rose Three") == null));
        rightClick(page -> page.trees.get(Kind.FORM).rowOf("Super Saiyan God"));
        steps.add(() -> click(page -> button(page, "New form under Super Saiyan God")));
        steps.add(() -> { });
        steps.add(() -> type("Dropped"));
        steps.add(() -> click(page -> element(page, "new-cancel")));
        for (int i = 0; i < 4; i++)
            steps.add(() -> { });
        steps.add(() -> check("Cancel makes nothing", page -> find(page, "Dropped") == null));
        rightClick(page -> page.trees.get(Kind.FORM).rowOf("Super Saiyan God"));
        steps.add(() -> click(page -> button(page, "New form under Super Saiyan God")));
        steps.add(() -> { });
        steps.add(() -> type("New form"));
        steps.add(() -> key(CgKeyCodes.KEY_RETURN, 1));
        for (int i = 0; i < 4; i++)
            steps.add(() -> { });
        steps.add(() -> check("Enter makes a child and opens it", page -> page.inspector.entry.name.equals("New form")
            && page.inspector.entry.parent.name.equals("Super Saiyan God")
            && page.inspector.entry.key.equals("custom/new_form")));
        rightClick(page -> page.trees.get(Kind.FORM).rowOf("New form"));
        steps.add(() -> click(page -> button(page, "Delete New form...")));
        shot("editor-v4-confirm");
        steps.add(() -> check("deleting asks first", page -> find(page, "New form") != null));
        steps.add(() -> click(page -> button(page, "Delete")));
        steps.add(() -> { });
        steps.add(() -> check("the record is deleted", page -> find(page, "New form") == null));
        rightClick(page -> page.trees.get(Kind.FORM).rowOf("Super Saiyan God"));
        steps.add(() -> click(page -> button(page, "New form under Super Saiyan God")));
        steps.add(() -> { });
        steps.add(() -> type("New form"));
        steps.add(() -> click(page -> element(page, "new-create")));
        for (int i = 0; i < 4; i++)
            steps.add(() -> { });
        // Crystal reads the real keyboard again every frame, so Shift is held and the delete made in one step.
        steps.add(() -> on(page -> {
            shift(page, true);
            page.trees.get(Kind.FORM).delete(List.of(find(page, "New form")));
            shift(page, false);
            return null;
        }));
        steps.add(() -> { });
        steps.add(() -> check("Shift deletes without asking", page -> find(page, "New form") == null));
        steps.add(() -> click(page -> element(page, "cancel")));
    }

    private void refused(String when, String why) {
        steps.add(() -> check("no record can be made when " + when, page -> !element(page, "new-create").isEnabled()
            && ((UIText) element(page, "new-reason")).getText().equals(why)));
    }

    private static TextField keyBox(EditorPage page) {
        return (TextField) element(page, "new-key");
    }

    /** Each race in the preview, long enough to be drawn. A texture it lacks shows in the log. */
    private void everyRace() {
        record("Super Saiyan", Kind.FORM);
        for (Races.Race race : Races.ALL) {
            steps.add(() -> DraftPreview.base = DraftPreview.base.race(race));
            for (int i = 0; i < 4; i++)
                steps.add(() -> { });
            steps.add(() -> screenshot("editor-race-" + race.label()));
        }
        steps.add(() -> DraftPreview.base = DraftPreview.Base.OWN);
    }

    private void raceLooks() {
        record("Super Saiyan", Kind.FORM);
        steps.add(() -> click(page -> element(page, "tab-Display")));
        scrollTo("add-override");
        steps.add(() -> click(page -> element(page, "add-override")));
        steps.add(() -> { });
        // With rows below it, so that the list opens inside the window.
        scrollTo("field-eyeColor-block1");
        steps.add(() -> click(page -> inside(element(page, "field-races-block1"), MaskControl.class).toggle()));
        steps.add(() -> { });
        tick("field-races-block1", "Saiyan");
        tick("field-races-block1", "Half-Saiyan");
        steps.add(() -> { });
        steps.add(() -> check("the list names its races", page -> "Saiyan, Half-Saiyan".equals(
            inside(element(page, "field-races-block1"), MaskControl.class).toggle().getText())
            && says(element(page, "override-block1"), "Saiyan, Half-Saiyan")));
        shot("editor-v5a-override-races");
        steps.add(() -> click(page -> page.status));
        steps.add(() -> { });
        steps.add(() -> check("an override for two races switches the preview", page -> DraftPreview.base.race() != null
            && DraftPreview.base.race().label().equals("Saiyan")
            && page.inspector.entry.override("dbc:saiyan") == page.inspector.entry.override("dbc:half_saiyan")));
        scrollTo("field-size-block1");
        shot("editor-v5-override");
        scrollTo("clear-hairColor-block1");
        steps.add(() -> click(page -> element(page, "clear-hairColor-block1")));
        steps.add(() -> check("a race removes a general value without changing it", page -> {
            var entry = page.inspector.entry;
            var hair = page.data.field(Kind.FORM, "hairColor");
            var found = entry.find(hair, "dbc:saiyan");
            return found.removed() && (Integer) found.value() == 0 && (Integer) entry.value(hair) != 0;
        }));
        shot("editor-v6-race-removed");
        steps.add(() -> click(page -> element(page, "reset-hairColor-block1")));
        steps.add(() -> check("reset takes the general value back",
            page -> !page.inspector.entry.find(page.data.field(Kind.FORM, "hairColor"), "dbc:saiyan").removed()));
        scrollTo("clear-aura-block1");
        steps.add(() -> click(page -> element(page, "clear-aura-block1")));
        steps.add(() -> check("a slot can be removed too",
            page -> page.inspector.entry.find(page.data.field(Kind.FORM, "aura"), "dbc:saiyan").removed()));
        shot("editor-v7-race-aura-removed");
        scrollTo("race-remove-block1");
        steps.add(() -> click(page -> element(page, "race-remove-block1")));
        steps.add(() -> { });
        steps.add(() -> check("removing the override gives the general look back",
            page -> page.inspector.entry.overrides.isEmpty()));
        steps.add(() -> on(page -> {
            page.preview.race(Races.ALL.get(1));
            DraftPreview.base = DraftPreview.base.color(0, 0xFFFF40FF);
            page.preview.race(Races.ALL.get(1));
            return null;
        }));
        steps.add(() -> {
            if (on(page -> inside(element(page, "look"), ConfiguratorGroup.class).isCollapsed()))
                click(page -> element(page, "look").children().get(0));
        });
        steps.add(() -> { });
        shot("editor-v8-preview-colors");
        scrollTo("look-clear");
        steps.add(() -> click(page -> element(page, "look-clear")));
        steps.add(() -> check("clearing keeps the race", page -> DraftPreview.base.color(0) == 0
            && DraftPreview.base.race() == Races.ALL.get(1)));
        shot("editor-v9-default-colors");
        steps.add(() -> on(page -> {
            page.preview.race(null);
            return null;
        }));
    }

    private void tick(String field, String race) {
        steps.add(() -> click(page -> {
            var boxes = inside(element(page, field), MaskControl.class).panel().children();
            return boxes.stream().filter(box -> box instanceof Checkbox check && check.getLabel().equals(race))
                .findFirst().orElseThrow(() -> new IllegalStateException("No " + race + " among " + boxes.stream()
                    .map(box -> box instanceof Checkbox check ? check.getLabel() : box.toString()).toList()));
        }));
    }

    private void scrubs(String what, int across, DoublePredicate reaches) {
        steps.add(() -> press(page -> ((Configurator) element(page, "field-health.requirement")).label(), 0.5f, 0.5f,
            0));
        steps.add(() -> move(across, 0, true));
        steps.add(() -> move(0, 0, true));
        steps.add(() -> pointer(0, false));
        steps.add(() -> { });
        steps.add(() -> check("dragging the label goes " + what, page -> reaches.test((Double) page.inspector.entry
            .value(page.data.field(Kind.FORM, "health.requirement")))));
    }

    /** Item {@code index} of the list in the field. */
    private void pick(String field, int index) {
        steps.add(() -> click(page -> inside(element(page, field), Dropdown.class)));
        steps.add(() -> { });
        steps.add(() -> click(page -> inside(element(page, field), Dropdown.class).getMenu().getItems().get(index)));
        steps.add(() -> { });
    }

    private void scrollTo(String id) {
        steps.add(() -> on(page -> {
            element(page, id).box().scrollIntoView();
            return null;
        }));
        steps.add(() -> { });
    }

    private void rightClick(Function<EditorPage, UIElement> which) {
        steps.add(() -> {
            press(which, 0.5f, 0.5f, 1);
            pointer(1, false);
        });
        steps.add(() -> { });
    }

    /** A button or menu row anywhere in the window by what it says. */
    private static Button button(EditorPage page, String text) {
        UIElement root = page;
        while (root.parentElement() != null)
            root = root.parentElement();
        Button found = button(root, text);
        if (found == null)
            throw new IllegalStateException("No button " + text);
        return found;
    }

    private static Button button(UIElement element, String text) {
        if (element instanceof Button button && text.equals(button.getText()))
            return button;
        for (UIElement child : element.children()) {
            Button found = button(child, text);
            if (found != null)
                return found;
        }
        return null;
    }

    private static boolean says(UIElement element, String text) {
        if (element instanceof UIText shown && text.equals(shown.getText()))
            return true;
        return element.children().stream().anyMatch(child -> says(child, text));
    }

    private void search(String text) {
        steps.add(() -> on(page -> page.search.setText(text)));
        steps.add(() -> { });
    }

    private void previewChoices() {
        record("God aura", Kind.AURA);
        steps.add(() -> click(page -> element(page, "preview-toggle")));
        steps.add(() -> DraftPreview.dbcAura = false);
        shot("editor-q6-revamp");
        steps.add(() -> click(page -> element(page, "preview-renderer")));
        steps.add(() -> DraftPreview.auras = 0);
        shot("editor-q7-dbc");
        steps.add(() -> check("DBC's renderer drew the aura", page -> DraftPreview.dbcAura && DraftPreview.auras > 0));
        record("Super Saiyan", Kind.FORM);
        steps.add(() -> click(page -> element(page, "preview-toggle")));
        shot("editor-q8-dbc-form");
        // A form drawn larger than its player: the aura stays on its feet.
        steps.add(() -> on(page -> find(page, "Berserker").own.put("aura", page.data.find(Kind.AURA, "Golden aura"))));
        record("Berserker", Kind.FORM);
        shot("editor-q8b-dbc-tall");
        record("Super Saiyan", Kind.FORM);
        steps.add(() -> click(page -> element(page, "preview-renderer")));
        shot("editor-q9-revamp-form");
        steps.add(() -> click(page -> element(page, "preview-toggle")));
        record("White glow", Kind.OUTLINE);
        shot("editor-q10-outline-bloom");
        steps.add(() -> check("the outline has bloom", page -> DraftPreview.blooms > 0));
        record("Super Saiyan", Kind.FORM);
        steps.add(() -> click(page -> element(page, "look").children().get(0)));
        shot("editor-q11-look");
        for (int race : new int[]{4, 5, 6, 2}) {
            steps.add(() -> click(page -> inside(element(page, "field-look-race"), Dropdown.class)));
            steps.add(() -> { });
            steps.add(() -> click(page -> inside(element(page, "field-look-race"), Dropdown.class).getMenu()
                .getItems().get(race)));
            shot("editor-q12-race-" + race);
            steps.add(() -> DraftPreview.dbcAura = true);
            steps.add(() -> click(page -> element(page, "preview-toggle")));
            shot("editor-q12b-race-" + race + "-aura");
            steps.add(() -> click(page -> element(page, "preview-toggle")));
            steps.add(() -> DraftPreview.dbcAura = false);
        }
        record("Black edge", Kind.OUTLINE);
        steps.add(() -> DraftPreview.base = DraftPreview.base.color(0, 0xFFFF40FF).color(2, 0xFF60C060));
        shot("editor-q13-own-colors");
        scrollTo("look-reset");
        steps.add(() -> click(page -> element(page, "look-reset")));
        shot("editor-q14-own-again");
    }

    /** The aura some ticks apart, in both renderers. */
    private void ticking() {
        record("God aura", Kind.AURA);
        for (String renderer : new String[]{"dbc", "revamp"}) {
            steps.add(() -> DraftPreview.dbcAura = renderer.equals("dbc"));
            for (int frame = 1; frame <= 3; frame++) {
                steps.add(() -> { });
                steps.add(() -> { });
                shot("editor-r1-tick-" + renderer + "-" + frame);
            }
        }
        steps.add(() -> DraftPreview.dbcAura = true);
    }

    /** A whole number field takes no fraction, typed or dragged. */
    private void wholeNumbers() {
        record("God aura", Kind.AURA);
        scrollTo("field-alpha");
        steps.add(() -> click(page -> inside(element(page, "field-alpha"), TextField.class)));
        steps.add(() -> key(CgKeyCodes.KEY_END, 1));
        steps.add(() -> key(CgKeyCodes.KEY_BACK, 12));
        steps.add(() -> type("12.5"));
        steps.add(() -> click(page -> page.status));
        steps.add(() -> { });
        // 13 rather than 125, so the point did arrive.
        steps.add(() -> check("a typed fraction is rounded", page -> whole(page, "alpha")
            && (Double) page.inspector.entry.value(page.data.field(Kind.AURA, "alpha")) == 13));
        scrollTo("field-speed");
        steps.add(() -> press(page -> ((Configurator) element(page, "field-speed")).label(), 0.5f, 0.5f, 0));
        steps.add(() -> move(37, 0, true));
        steps.add(() -> move(0, 0, true));
        steps.add(() -> pointer(0, false));
        steps.add(() -> { });
        steps.add(() -> check("dragging the label stops on whole numbers", page -> whole(page, "speed")));
        shot("editor-r4-whole");
    }

    private static boolean whole(EditorPage page, String field) {
        double value = (Double) page.inspector.entry.value(page.data.field(Kind.AURA, field));
        System.out.println("[editortest] " + field + " = " + value);
        return value == Math.rint(value);
    }

    private static boolean sameEdges(EditorPage page, String... ids) {
        float[] first = null;
        boolean same = true;
        for (String id : ids) {
            UIElement element = element(page, id);
            if (element instanceof Configurator row) {
                ColorControl color = search(row.control(), ColorControl.class);
                element = color != null ? color.swatch() : search(row.control(), Dropdown.class);
            }
            Box box = element.box();
            float[] edges = {box.localToWorld().transformPosition(new Vector3f(0, 0, 0)).x,
                box.localToWorld().transformPosition(new Vector3f(box.width(), 0, 0)).x};
            System.out.println("[editortest] " + id + " " + edges[0] + " to " + edges[1]);
            if (first == null)
                first = edges;
            same &= Math.abs(edges[0] - first[0]) < 3 && Math.abs(edges[1] - first[1]) < 3;
        }
        return same;
    }

    private void costs() {
        record("Super Kamehameha", Kind.SKILL);
        shot("editor-r2-costs");
        steps.add(() -> check("levels take the parent's cost and the one below", page -> {
            var entry = page.inspector.entry;
            return entry.cost("tpCost", 1).value() == 100 && entry.cost("tpCost", 2).value() == 900
                && entry.cost("tpCost", 3).value() == 500 && entry.cost("tpCost", 5).value() == 500;
        }));
        steps.add(() -> check("a row for each level up to the max", page -> element(page, "cost-tpCost.5") != null
            && search(element(page, "costs"), NumberControl.class) != null && rows(element(page, "costs")) == 6));
        steps.add(() -> click(page -> inside(element(page, "cost-tpCost.4"), TextField.class)));
        steps.add(() -> key(CgKeyCodes.KEY_END, 1));
        steps.add(() -> key(CgKeyCodes.KEY_BACK, 12));
        steps.add(() -> type("750"));
        steps.add(() -> click(page -> page.status));
        steps.add(() -> { });
        steps.add(() -> check("a typed cost is the level's own and the ones above follow", page -> {
            var entry = page.inspector.entry;
            return entry.cost("tpCost", 4).value() == 750 && entry.cost("tpCost", 5).value() == 750;
        }));
        shot("editor-r3-costs-typed");
        steps.add(() -> click(page -> element(page, "reset-tpCost.4")));
        steps.add(() -> check("reset inherits the level's cost again",
            page -> page.inspector.entry.cost("tpCost", 4).value() == 500));
    }

    private static void shift(EditorPage page, boolean pressed) {
        page.document().input().consumeKeyboardEvent(
            new CgSystemInput.Keyboard.Event('\0', CgKeyCodes.KEY_LSHIFT, pressed, false, System.currentTimeMillis()));
    }

    /** Typed characters, which the screen's public key method doesn't carry. */
    private static void type(String text) {
        try {
            var input = CgUiScreen.class.getDeclaredMethod("input");
            input.setAccessible(true);
            Object keyboard = input.invoke(null);
            var send = keyboard.getClass().getDeclaredMethod("hostKey", CgSystemInput.Keyboard.Event.class);
            send.setAccessible(true);
            for (char c : text.toCharArray())
                for (boolean pressed : new boolean[]{true, false})
                    // Only the character is read for letters; the code just has to be no command's.
                    send.invoke(keyboard, new CgSystemInput.Keyboard.Event(c, c == '0' ? CgKeyCodes.KEY_0
                        : Character.isDigit(c) ? c - '1' + CgKeyCodes.KEY_1 : CgKeyCodes.KEY_A, pressed, false,
                        System.currentTimeMillis()));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int rows(UIElement costs) {
        return costs.children().size();
    }

    private static <T> T inside(UIElement element, Class<T> type) {
        T found = search(element, type);
        if (found == null)
            throw new IllegalStateException("No " + type.getSimpleName() + " there");
        return found;
    }

    private static <T> T search(UIElement element, Class<T> type) {
        if (type.isInstance(element))
            return type.cast(element);
        for (UIElement child : element.children()) {
            T found = search(child, type);
            if (found != null)
                return found;
        }
        return null;
    }

    private static int openPickers(UIElement element) {
        int open = element instanceof Dialog dialog && dialog.isOpen() ? 1 : 0;
        for (UIElement child : element.children())
            open += openPickers(child);
        return open;
    }

    private void key(int key, int times) {
        for (int i = 0; i < times; i++) {
            CgUiScreen.hostKey(key, true);
            CgUiScreen.hostKey(key, false);
        }
    }

    public boolean isDone() {
        return done;
    }

    @SubscribeEvent
    public void renderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || done)
            return;
        frames++;
        if (System.currentTimeMillis() < nextAt)
            return;
        nextAt = System.currentTimeMillis() + STEP_MILLIS;
        String name = "editor step " + index;
        if (printed != index) {
            printed = index;
            errors = Watchdog.stepStarted(name);
        }
        try {
            steps.get(index).run();
        } catch (Throwable t) {
            report.add("ERROR " + name + ": " + t);
            t.printStackTrace();
        }
        if (++index != printed)
            Watchdog.stepDone(name, errors);
        if (index == steps.size()) {
            FMLCommonHandler.instance().bus().unregister(this);
            done = true;
        }
    }

    /** The screen in one window size, popups and dragging included. */
    private void atSize(int width, int height) {
        String name = width + "x" + height;
        steps.add(this::showWorld);
        steps.add(() -> resize(width, height));
        open(2);
        record("Super Saiyan 2", Kind.FORM);
        steps.add(() -> check(name + ": the three panes fit the window",
            page -> rightEdge(element(page, "close")) <= width && rightEdge(page.inspector) <= width));
        steps.add(() -> check(name + ": a small window is scaled down", page -> page.box().width() >= width * 1.3f));
        shot("editor-s-" + name + "-1-general");
        steps.add(() -> click(page -> element(page, "tab-Display")));
        // In a small window the slot starts below the fold.
        steps.add(() -> on(page -> {
            element(page, "slot-aura").box().scrollIntoView();
            return null;
        }));
        steps.add(() -> { });
        drag("God aura onto the slot " + name, Kind.AURA, "God aura", page -> element(page, "slot-aura"), 0.5f);
        steps.add(() -> { });
        steps.add(() -> check(name + ": a record can be dragged onto a slot",
            page -> "God aura".equals(name(page.inspector.entry, page, "aura"))));
        scrollTo("field-size");
        steps.add(() -> press(page -> ((Configurator) element(page, "field-size")).label(), 0.5f, 0.5f, 0));
        steps.add(() -> move(40, 0, true));
        steps.add(() -> move(0, 0, true));
        steps.add(() -> pointer(0, false));
        steps.add(() -> { });
        steps.add(() -> check(name + ": dragging a label still changes its number", page -> (Double) page.inspector.entry
            .value(page.data.field(Kind.FORM, "size")) > 1));
        shot("editor-s-" + name + "-2-display");
        record("White glow", Kind.OUTLINE);
        steps.add(() -> click(page -> inside(element(page, "field-innerColor"), ColorControl.class).swatch()));
        shot("editor-s-" + name + "-3-picker");
        steps.add(() -> check(name + ": the picker opens", page -> openPickers(page) == 1));
        steps.add(() -> click(page -> page.status));
        record("God aura", Kind.AURA);
        scrollTo("field-type3D");
        steps.add(() -> click(page -> inside(element(page, "field-type3D"), Dropdown.class)));
        shot("editor-s-" + name + "-4-list");
        steps.add(() -> click(page -> page.status));
        record("Super Kamehameha", Kind.SKILL);
        shot("editor-s-" + name + "-5-costs");
        steps.add(() -> click(page -> element(page, "close")));
    }

    private static float rightEdge(UIElement element) {
        Box box = element.box();
        return box.localToWorld().transformPosition(new Vector3f(box.width(), 0, 0)).x;
    }

    private void open(int guiScale) {
        steps.add(() -> {
            mc.gameSettings.guiScale = guiScale;
            EditorTrial.open();
        });
        steps.add(() -> {
            if (CgUiScreen.presentedFrames() == 0 && ++waits < MAX_WAITS) {
                index--;
                return;
            }
            waits = 0;
            report.add("      editor open at GUI scale " + guiScale);
        });
        steps.add(() -> { });
    }

    /** The next record of a kind is shown in the rows of the one before. */
    private void reusesRows() {
        var kept = new ArrayList<Object>();
        record("Super Saiyan", Kind.FORM);
        steps.add(() -> check("a tab is built when first shown",
            page -> page.document().getElementById("field-health.requirement") == null));
        steps.add(() -> on(page -> kept.add(element(page, "field-menuName"))));
        // Typed and not submitted: opening another record must not carry it there.
        steps.add(() -> click(page -> inside(element(page, "field-menuName"), TextField.class)));
        steps.add(() -> type("1"));
        record("Super Saiyan 2", Kind.FORM);
        steps.add(() -> check("the next record has the same row, and not what was typed for the one before", page ->
            element(page, "field-menuName") == kept.get(0) && !menuName(page, page.inspector.entry).contains("1")
                && menuName(page, page.inspector.entry.parent).contains("1")
                && menuName(page, page.inspector.entry)
                    .equals(inside(element(page, "field-menuName"), TextField.class).getText())));
        steps.add(() -> click(page -> element(page, "cancel")));
        steps.add(() -> { });
    }

    private static String menuName(EditorPage page, SampleData.Entry entry) {
        return (String) entry.value(page.data.field(Kind.FORM, "menuName"));
    }

    /** Closing hides the editor; leaving the world ends it, here with a box still focused. */
    private void keptUntilTheWorldIsLeft() {
        var kept = new ArrayList<Object>();
        record("God aura", Kind.AURA);
        steps.add(() -> on(kept::add));
        steps.add(() -> click(page -> element(page, "close")));
        for (int i = 0; i < 3; i++)
            steps.add(() -> { });
        steps.add(() -> ClientCommandHandler.instance.executeCommand(mc.thePlayer, "/editor"));
        for (int i = 0; i < 5; i++)
            steps.add(() -> { });
        steps.add(() -> check("the editor comes back as it was left",
            page -> page == kept.get(0) && page.inspector.entry.name.equals("God aura")));
        steps.add(() -> click(page -> element(page, "search")));
        steps.add(EditorTrial::hide);
        for (int i = 0; i < 3; i++)
            steps.add(() -> { });
        steps.add(() -> report.add((running() == 1 ? "OK    " : "ERROR ") + "a hidden editor is still running"));
        steps.add(() -> {
            mc.theWorld.sendQuittingDisconnectingPacket();
            mc.loadWorld(null);
            mc.displayGuiScreen(new GuiMainMenu());
        });
        for (int i = 0; i < 5; i++)
            steps.add(() -> { });
        steps.add(() -> report.add((running() == 0 ? "OK    " : "ERROR ") + "leaving the world ends the editor"));
    }

    private static int running() {
        return ApplicationRuntime.client().applications().running(EditorTrial.KIND).size();
    }

    private void opened(String what) {
        for (int i = 0; i < 5; i++)
            steps.add(() -> { });
        // Closed before, so it comes back as it was left.
        steps.add(() -> check(what, page -> page.inspector.entry != null));
    }

    private void drag(String what, Kind kind, String source, Function<EditorPage, UIElement> target, float down) {
        steps.add(() -> click(page -> page.tabs.get(kind)));
        steps.add(() -> press(page -> page.trees.get(kind).rowOf(source), 0.3f, 0.5f, 0));
        steps.add(() -> move(0, 12, true));
        steps.add(() -> glide(target, down));
        steps.add(() -> move(2, 0, true));
        steps.add(() -> screenshot("editor-drag-" + what.replace(' ', '-')));
        steps.add(() -> pointer(0, false));
    }

    /** Opens a record through the library, as a person would; children need their parent unfolded. */
    private void record(String name, Kind kind) {
        steps.add(() -> click(page -> page.tabs.get(kind)));
        steps.add(() -> click(page -> page.trees.get(kind).rowOf(name)));
        steps.add(() -> check(name + " is open", page -> page.inspector.entry.name.equals(name)));
    }

    /** After a moment for the picture to be drawn again. */
    private void shot(String name) {
        steps.add(() -> { });
        steps.add(() -> screenshot(name));
    }

    private static UIElement element(EditorPage page, String id) {
        UIElement found = page.document().getElementById(id);
        if (found == null)
            throw new IllegalStateException("No element " + id);
        return found;
    }

    /** The bar between the library and the preview, which is the split's second child. */
    private static UIElement divider(EditorPage page) {
        return page.split.children().get(1);
    }

    private static Entry find(EditorPage page, String name) {
        return page.data.find(Kind.FORM, name);
    }

    private static String name(Entry entry, EditorPage page, String field) {
        Entry held = (Entry) entry.value(page.data.field(entry.kind, field));
        return held == null ? null : held.name;
    }

    private <T> T on(Function<EditorPage, T> work) {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<RuntimeException> failure = new AtomicReference<>();
        boolean shown = CgUiScreen.runOnScreen(document -> {
            try {
                result.set(work.apply((EditorPage) document.getElementById("editor")));
            } catch (RuntimeException e) {
                failure.set(e);
            }
        });
        if (!shown)
            throw new IllegalStateException("No Crystal screen, but " + mc.currentScreen);
        if (failure.get() != null)
            throw failure.get();
        return result.get();
    }

    private void check(String what, Predicate<EditorPage> passed) {
        report.add((on(passed::test) ? "OK    " : "ERROR ") + what);
    }

    private float[] place(Function<EditorPage, UIElement> which, float across, float down) {
        return on(page -> {
            UIElement element = which.apply(page);
            Box box = element.box();
            Vector3f point = box.localToWorld().transformPosition(new Vector3f(box.width() * across, box.height() * down, 0));
            return new float[]{point.x, point.y};
        });
    }

    private void press(Function<EditorPage, UIElement> which, float across, float down, int button) {
        at = place(which, across, down);
        pointer(-1, false);
        pointer(button, true);
    }

    private void click(Function<EditorPage, UIElement> which) {
        press(which, 0.5f, 0.5f, 0);
        pointer(0, false);
    }

    private void move(float x, float y, boolean held) {
        at = new float[]{at[0] + x, at[1] + y};
        pointer(-1, held);
    }

    private void glide(Function<EditorPage, UIElement> target, float down) {
        at = place(target, 0.5f, down);
        pointer(-1, true);
    }

    private void pointer(int button, boolean pressed) {
        UIDocument document = on(page -> page.document());
        CgUiScreen.hostPointer(document, at[0], at[1], button, pressed);
    }

    /** One notch, -1 for the wheel rolled up. The screen fills the window, so its pixels are the window's. */
    private void wheel(Function<EditorPage, UIElement> which, int delta) {
        at = place(which, 0.5f, 0.5f);
        pointer(-1, false);
        CgUiScreen.mouse().consumeMouseEvent(new CgSystemInput.Mouse.Event(Math.round(at[0]), Math.round(at[1]), 0, 0,
            -1, false, delta, System.currentTimeMillis()));
    }

    private void measureFrames(String what) {
        steps.add(() -> {
            frames = 0;
            framesSince = System.nanoTime();
            nextAt = System.currentTimeMillis() + MEASURE_MILLIS;
        });
        steps.add(() -> report.add("      frames per second, " + what + ": "
            + Math.round(frames * 1e10 / (System.nanoTime() - framesSince)) / 10.0));
    }

    private void resize(int width, int height) {
        try {
            Display.setDisplayMode(new DisplayMode(width, height));
            Method resize = ReflectionHelper.findMethod(Minecraft.class, mc, new String[]{"resize", "func_71370_a"},
                int.class, int.class);
            resize.invoke(mc, width, height);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void showWorld() {
        mc.displayGuiScreen(null);
        mc.inGameHasFocus = true;
    }

    private void screenshot(String name) {
        ScreenShotHelper.saveScreenshot(new File(mc.mcDataDir, "fixture-reports"), name + ".png", mc.displayWidth,
            mc.displayHeight, mc.getFramebuffer());
    }
}
