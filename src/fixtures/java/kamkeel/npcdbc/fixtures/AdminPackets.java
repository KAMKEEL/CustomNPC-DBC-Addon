package kamkeel.npcdbc.fixtures;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import kamkeel.npcdbc.constants.DBCSyncType;
import kamkeel.npcdbc.controllers.AuraController;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.controllers.OutlineController;
import kamkeel.npcdbc.data.aura.Aura;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.data.outline.Outline;
import kamkeel.npcdbc.network.AbstractPacket;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.packets.request.aura.DBCCloneAura;
import kamkeel.npcdbc.network.packets.request.aura.DBCRemoveAura;
import kamkeel.npcdbc.network.packets.request.aura.DBCSaveAura;
import kamkeel.npcdbc.network.packets.request.category.DBCCategoryMoveItem;
import kamkeel.npcdbc.network.packets.request.category.DBCCategoryRemove;
import kamkeel.npcdbc.network.packets.request.category.DBCCategorySave;
import kamkeel.npcdbc.network.packets.request.category.DBCRequestCategories;
import kamkeel.npcdbc.network.packets.request.category.DBCRequestCategoryItems;
import kamkeel.npcdbc.network.packets.request.form.DBCCloneForm;
import kamkeel.npcdbc.network.packets.request.form.DBCRemoveForm;
import kamkeel.npcdbc.network.packets.request.form.DBCSaveForm;
import kamkeel.npcdbc.network.packets.request.outline.DBCCloneOutline;
import kamkeel.npcdbc.network.packets.request.outline.DBCRemoveOutline;
import kamkeel.npcdbc.network.packets.request.outline.DBCSaveOutline;
import net.minecraft.nbt.NBTTagCompound;
import noppes.npcs.controllers.data.Category;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

/**
 * Every packet that edits the server's content. The client sends all of them twice, first without op, then with it.
 * Each one changes a different record, so the server can tell which of them had an effect.
 */
public class AdminPackets {
    private static final String NEW = "fx_new", ORIGINAL = "fx_default", CLONE = ORIGINAL + "_";
    // The base world has one category of each type.
    private static final int FILLED_CATEGORY = 1, EMPTY_CATEGORY = 2;

    private final List<Edit> edits = new ArrayList<>();
    private final AtomicInteger received = new AtomicInteger();

    private static class Edit {
        final AbstractPacket packet;
        final BooleanSupplier happened;

        Edit(AbstractPacket packet, BooleanSupplier happened) {
            this.packet = packet;
            this.happened = happened;
        }
    }

    /**
     * Client and server both create this before the first edit, so they agree on the ids.
     */
    public AdminPackets() {
        FormController forms = FormController.getInstance();
        int removedForm = forms.get("fx_a_target").getID();
        add(new DBCSaveForm(new Form(-1, NEW).writeToNBT(), ""), () -> forms.has(NEW));
        add(new DBCCloneForm(forms.get(ORIGINAL).getID()), () -> forms.has(CLONE));
        add(new DBCRemoveForm(removedForm), () -> !forms.has(removedForm));

        AuraController auras = AuraController.getInstance();
        int removedAura = auras.get("fx_secondary").getID();
        add(new DBCSaveAura(new Aura(-1, NEW).writeToNBT(), ""), () -> auras.has(NEW));
        add(new DBCCloneAura(auras.get(ORIGINAL).getID()), () -> auras.has(CLONE));
        add(new DBCRemoveAura(removedAura), () -> !auras.has(removedAura));

        OutlineController outlines = OutlineController.getInstance();
        int removedOutline = outlines.get("fx_full").getID(), movedOutline = outlines.get(ORIGINAL).getID();
        add(new DBCSaveOutline(new Outline(-1, NEW).writeToNBT(), ""), () -> outlines.has(NEW));
        add(new DBCCloneOutline(movedOutline), () -> outlines.has(CLONE));
        add(new DBCRemoveOutline(removedOutline), () -> !outlines.has(removedOutline));

        add(new DBCCategorySave(DBCSyncType.AURA, new Category(-1, NEW).writeNBT(new NBTTagCompound())), () -> auras.categoryManager.hasCategoryName(NEW));
        add(new DBCCategoryMoveItem(DBCSyncType.OUTLINE, movedOutline, FILLED_CATEGORY), () -> outlines.categoryManager.getItemCategory(movedOutline) == FILLED_CATEGORY);
        add(new DBCCategoryRemove(DBCSyncType.FORM, EMPTY_CATEGORY), () -> forms.getCategory(EMPTY_CATEGORY) == null);
    }

    private void add(AbstractPacket packet, BooleanSupplier happened) {
        edits.add(new Edit(packet, happened));
    }

    public void send() {
        edits.forEach(edit -> DBCPacketHandler.Instance.sendToServer(edit.packet));
    }

    void listen() {
        // Only a category without items can be removed.
        FormController.getInstance().createCategory("fx_empty");
        DBCPacketHandler.Instance.getEventChannel(edits.get(0).packet).register(this);
    }

    @SubscribeEvent
    public void received(FMLNetworkEvent.ServerCustomPacketEvent event) {
        received.incrementAndGet();
    }

    /**
     * Whether all of them arrived since the last call.
     */
    boolean allArrived() {
        return received.getAndSet(0) == edits.size();
    }

    /**
     * Packets on the same channel that are neither sent here nor known to only read.
     */
    List<String> missing() {
        List<String> names = new ArrayList<>();
        for (AbstractPacket packet : DBCPacketHandler.REQUEST_PACKETS.packets.values()) {
            boolean reads = packet instanceof DBCRequestCategories || packet instanceof DBCRequestCategoryItems;
            if (!reads && edits.stream().noneMatch(edit -> edit.packet.getClass() == packet.getClass()))
                names.add(packet.getClass().getSimpleName());
        }
        return names;
    }

    List<String> withEffect(boolean effect) {
        List<String> names = new ArrayList<>();
        for (Edit edit : edits)
            if (edit.happened.getAsBoolean() == effect)
                names.add(edit.packet.getClass().getSimpleName());
        return names;
    }
}
