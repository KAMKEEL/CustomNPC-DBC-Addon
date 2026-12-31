package kamkeel.npcdbc.network.packets.player;

import cpw.mods.fml.common.network.ByteBufUtils;
import io.netty.buffer.ByteBuf;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.form.FormRequests;
import kamkeel.npcdbc.network.AbstractPacket;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.PacketChannel;
import kamkeel.npcdbc.network.packets.EnumPacketPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The four things a client may ask about its own player's record forms. */
public final class FormRequest extends AbstractPacket {
    private static final int TRANSFORM = 0, REVERT = 1, SELECT = 2, WHEEL = 3;

    private int kind;
    private boolean full;
    private List<RecordId> ids = Collections.emptyList();

    public FormRequest() {
    }

    private FormRequest(int kind, boolean full, List<RecordId> ids) {
        this.kind = kind;
        this.full = full;
        this.ids = ids;
    }

    public static FormRequest transform() {
        return new FormRequest(TRANSFORM, false, Collections.emptyList());
    }

    public static FormRequest revert(boolean full) {
        return new FormRequest(REVERT, full, Collections.emptyList());
    }

    /** A null record clears the selection. */
    public static FormRequest select(RecordId id) {
        return new FormRequest(SELECT, false, Collections.singletonList(id));
    }

    /** One entry per slot, null for an empty one. */
    public static FormRequest wheel(List<RecordId> slots) {
        return new FormRequest(WHEEL, false, new ArrayList<>(slots));
    }

    @Override
    public Enum getType() {
        return EnumPacketPlayer.FormRequest;
    }

    @Override
    public PacketChannel getChannel() {
        return DBCPacketHandler.PLAYER_PACKETS;
    }

    @Override
    public void sendData(ByteBuf out) throws IOException {
        out.writeByte(kind);
        out.writeBoolean(full);
        for (RecordId id : ids)
            ByteBufUtils.writeUTF8String(out, id == null ? "" : id.toString());
    }

    /** The registered instance receives every packet, so nothing is kept in it. */
    @Override
    public void receiveData(ByteBuf in, EntityPlayer player) throws IOException {
        if (!(player instanceof EntityPlayerMP sender))
            return;
        int kind = in.readByte();
        boolean full = in.readBoolean();
        switch (kind) {
            case TRANSFORM -> FormRequests.transform(sender);
            case REVERT -> FormRequests.revert(sender, full);
            case SELECT -> FormRequests.select(sender, read(in));
            case WHEEL -> {
                List<RecordId> slots = new ArrayList<>();
                for (int i = 0; i < FormBook.WHEEL_SLOTS; i++)
                    slots.add(read(in));
                FormRequests.saveWheel(sender, slots);
            }
            default -> {
            }
        }
    }

    /** Null for an empty entry. Anything else that is not an ID makes the request unreadable. */
    private static RecordId read(ByteBuf in) throws IOException {
        String text = ByteBufUtils.readUTF8String(in);
        if (text.isEmpty())
            return null;
        RecordId id = RecordId.parse(text);
        if (id == null)
            throw new IOException("Not a record ID");
        return id;
    }
}
