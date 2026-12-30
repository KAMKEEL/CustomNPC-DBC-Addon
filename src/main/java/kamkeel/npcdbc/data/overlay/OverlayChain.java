package kamkeel.npcdbc.data.overlay;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import kamkeel.npcdbc.api.client.overlay.IOverlay;
import kamkeel.npcdbc.api.client.overlay.IOverlayChain;
import kamkeel.npcdbc.core.overlay.OverlayLayer;
import kamkeel.npcdbc.core.overlay.RecordOverlay;
import kamkeel.npcdbc.data.form.FacePartData;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

public class OverlayChain implements IOverlayChain {

    public final ArrayList<Overlay> overlays = new ArrayList<>();

    public String name = "";
    public boolean enabled = true;

    public Set<FacePartData.Part> disabledParts = new HashSet<>();

    public Function<OverlayContext, Boolean> condition;


    public OverlayChain() {
    }

    public OverlayChain(String name) {
        this.name = name;
    }


    /** The chain that draws like an overlay record. */
    public static OverlayChain of(RecordOverlay record) {
        OverlayChain chain = new OverlayChain(record.name());
        chain.enabled = record.enabled();
        // Face parts are hidden by every chain, switched off or not.
        if (record.enabled()) {
            for (RecordOverlay.FacePart part : record.hidden())
                chain.disabledParts.add(FacePartData.Part.valueOf(part.name()));
        }
        for (OverlayLayer layer : record.layers()) {
            chain.add(IOverlay.Type.valueOf(layer.part().name()), layer.texture())
                .colorType(IOverlay.ColorType.valueOf(layer.colorType().name()))
                .color(layer.color(), layer.alpha())
                .glow(layer.glow())
                .enabled(layer.enabled());
        }
        return chain;
    }

    @Override
    public OverlayChain disable(FacePartData.Part... parts) {
        for (FacePartData.Part part : parts)
            disabledParts.add(part);

        return this;
    }

    public static OverlayChain create(String name) {
        return new OverlayChain(name);
    }

    @Override
    public OverlayChain condition(Function<OverlayContext, Boolean> condition) {
        this.condition = condition;
        return this;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean checkCondition(OverlayContext ctx) {
        return condition.apply(ctx);
    }


    public Overlay add(IOverlay.Type type) {
        Overlay o = ((Overlay) type.create()).chain(this);
        this.overlays.add(o);
        return o;
    }

    public Overlay add(IOverlay.Type type, String texture) {
        Overlay o = ((Overlay) type.create()).chain(this).texture(texture);
        this.overlays.add(o);
        return o;
    }

    public Overlay add(IOverlay.Type type, IOverlay.TextureFunction texture) {
        Overlay o = ((Overlay) type.create()).chain(this).texture(texture);
        this.overlays.add(o);
        return o;
    }

    public Overlay add(IOverlay.Type type, IOverlay.ColorType colorType) {
        Overlay o = ((Overlay) type.create()).chain(this).colorType(colorType);
        this.overlays.add(o);
        return o;
    }

    public Overlay add(IOverlay.Type type, int color) {
        Overlay o = ((Overlay) type.create()).chain(this).colorType(IOverlay.ColorType.Custom).color(color);
        this.overlays.add(o);
        return o;
    }

    public Overlay add(IOverlay.Type type, IOverlay.ColorType colorType, String texture) {
        Overlay o = ((Overlay) type.create()).chain(this).texture(texture).colorType(colorType);
        this.overlays.add(o);
        return o;
    }

    public Overlay add(IOverlay.Type type, IOverlay.ColorType colorType, IOverlay.TextureFunction texture) {
        Overlay o = ((Overlay) type.create()).chain(this).texture(texture).colorType(colorType);
        this.overlays.add(o);
        return o;
    }

    public Overlay add(IOverlay.Type type, int color, String texture) {
        Overlay o = ((Overlay) type.create()).chain(this).texture(texture).colorType(IOverlay.ColorType.Custom).color(color);
        this.overlays.add(o);
        return o;
    }

    public Overlay add(IOverlay.Type type, int color, IOverlay.TextureFunction texture) {
        Overlay o = ((Overlay) type.create()).chain(this).texture(texture).colorType(IOverlay.ColorType.Custom).color(color);
        this.overlays.add(o);
        return o;
    }

    public Overlay add(IOverlay.Type type, IOverlay.ColorType colorType, boolean glow, String texture) {
        Overlay o = ((Overlay) type.create()).chain(this).texture(texture).colorType(colorType).glow(glow);
        this.overlays.add(o);
        return o.color(0xffffff);
    }

    public Overlay add(IOverlay.Type type, IOverlay.ColorType colorType, boolean glow, IOverlay.TextureFunction texture) {
        Overlay o = ((Overlay) type.create()).chain(this).texture(texture).colorType(colorType).glow(glow);
        this.overlays.add(o);
        return o.color(0xffffff);
    }

    public Overlay add(IOverlay.Type type, int color, boolean glow, String texture) {
        Overlay o = ((Overlay) type.create()).chain(this).texture(texture).colorType(IOverlay.ColorType.Custom).color(color).glow(glow);
        this.overlays.add(o);
        return o.color(0xffffff);
    }

    public Overlay add(IOverlay.Type type, int color, boolean glow, IOverlay.TextureFunction texture) {
        Overlay o = ((Overlay) type.create()).chain(this).texture(texture).colorType(IOverlay.ColorType.Custom).color(color).glow(glow);
        this.overlays.add(o);
        return o.color(0xffffff);
    }

    public Overlay get(int id) {
        if (id < this.overlays.size())
            return this.overlays.get(id);
        return null;
    }

    public Overlay deleteOverlay(int id) {
        if (id >= this.overlays.size())
            return null;

        return this.overlays.remove(id);
    }

    public void replaceOverlay(IOverlay oldOverlay, IOverlay newOverlay) {
        if (!(oldOverlay instanceof Overlay) || !(newOverlay instanceof Overlay))
            return;

        int index = overlays.indexOf(oldOverlay);
        if (index != -1)
            overlays.set(index, (Overlay) newOverlay);
    }
    
    public List<Overlay> getOverlays() {
        return this.overlays;
    }

    // ── IOverlayChain implementation ──

    public String getName() {
        return this.name;
    }

    public IOverlayChain setEnabled(boolean enable) {
        this.enabled = enable;
        return this;
    }

    public IOverlay getOverlay(int index) {
        return get(index);
    }
    
    public int size() {
        return overlays.size();
    }

    public IOverlay addOverlay(IOverlay.Type type) {
        return add(type);
    }

    public IOverlay removeOverlay(int index) {
        return deleteOverlay(index);
    }

    public boolean replaceOverlay(int index, IOverlay newOverlay) {
        if (index < 0 || index >= overlays.size() || !(newOverlay instanceof Overlay))
            return false;
        overlays.set(index, (Overlay) newOverlay);
        return true;
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public OverlayChain enable(boolean enable) {
        this.enabled = enable;
        return this;
    }

    public void readFromNBT(NBTTagCompound compound) {
        enabled = compound.getBoolean("hasOverlays");
        overlays.clear();
        NBTTagCompound rendering = compound.getCompoundTag("overlayData");

        int i = 0;
        while (rendering.hasKey("overlay" + i)) {
            NBTTagCompound overlayCompound = rendering.getCompoundTag("overlay" + i);

            int type = overlayCompound.hasKey("type", Constants.NBT.TAG_INT) ? overlayCompound.getInteger("type") : 0;
            Overlay overlay = (Overlay) IOverlay.Type.create(type);

            if (overlay != null) {
                overlay.readFromNBT(overlayCompound);
                overlays.add(i, overlay);
            }
            i++;
        }

        if (compound.hasKey("disabledParts")) {
            disabledParts.clear();
            FacePartData.Part[] values = FacePartData.Part.values();
            for (byte ordinal : compound.getByteArray("disabledParts")) {
                if (ordinal >= 0 && ordinal < values.length)
                    disabledParts.add(values[ordinal]);
            }
        }
    }

    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        compound.setBoolean("hasOverlays", enabled);

        NBTTagCompound rendering = new NBTTagCompound();

        for (int i = 0; i < overlays.size(); i++) {
            rendering.setTag("overlay" + i, overlays.get(i).writeToNBT());
        }

        if (!disabledParts.isEmpty()) {
            byte[] arr = new byte[disabledParts.size()];
            int i = 0;
            for (FacePartData.Part t : disabledParts)
                arr[i++] = (byte) t.ordinal();
            compound.setByteArray("disabledParts", arr);
        }

        compound.setTag("overlayData", rendering);
        return compound;
    }
}
