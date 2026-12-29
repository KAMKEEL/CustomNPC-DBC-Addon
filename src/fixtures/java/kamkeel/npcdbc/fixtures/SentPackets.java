package kamkeel.npcdbc.fixtures;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import kamkeel.npcdbc.network.AbstractPacket;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.PacketChannel;
import kamkeel.npcdbc.network.packets.get.CapsuleInfo;
import kamkeel.npcdbc.network.packets.player.LoginInfo;
import kamkeel.npcdbc.network.packets.player.PingPacket;
import kamkeel.npcs.util.ByteBufUtils;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S3FPacketCustomPayload;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** The mod packets a player is sent, ours and CustomNPC+'s, in order. They leave on a network thread. */
class SentPackets extends ChannelOutboundHandlerAdapter {
    private static final String NAME = "npcdbc_fixture";
    private final List<S3FPacketCustomPayload> packets = Collections.synchronizedList(new ArrayList<>());
    private final EntityPlayerMP player;

    SentPackets(EntityPlayerMP player) {
        this.player = player;
        player.playerNetServerHandler.netManager.channel().pipeline().addFirst(NAME, this);
    }

    void remove() {
        player.playerNetServerHandler.netManager.channel().pipeline().remove(this);
    }

    @Override
    public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) throws Exception {
        if (message instanceof S3FPacketCustomPayload)
            packets.add((S3FPacketCustomPayload) message);
        super.write(context, message, promise);
    }

    void clear() {
        packets.clear();
    }

    /** @param ignored a client value of the {@link PingPacket}s that only the fixture sent */
    List<String> describe(String ignored) throws IOException {
        List<String> lines = new ArrayList<>();
        for (S3FPacketCustomPayload packet : new ArrayList<>(packets))
            describe(packet.func_149169_c(), packet.func_149168_d(), ignored, lines);
        return lines;
    }

    private void describe(String channel, byte[] bytes, String ignored, List<String> lines) throws IOException {
        PacketChannel ours = DBCPacketHandler.packetChannels.stream().filter(each -> each.getChannelName().equals(channel)).findFirst().orElse(null);
        if (ours == null) {
            lines.add("sent " + channel);
            return;
        }
        ByteBuf data = Unpooled.wrappedBuffer(bytes);
        data.readInt();
        AbstractPacket packet = ours.packets.get(data.readInt());
        String line = "sent " + packet.getClass().getSimpleName();
        if (packet instanceof PingPacket) {
            String name = ByteBufUtils.readUTF8String(data);
            NBTTagCompound saved = ByteBufUtils.readNBT(data), client = ByteBufUtils.readNBT(data);
            if (client.hasKey(ignored))
                return;
            lines.add(line + " of " + name + " " + NbtFiller.flatten(client));
            Map<String, String> now = NbtFiller.flatten(player.getEntityData().getCompoundTag(EntityPlayerMP.PERSISTED_NBT_TAG));
            NbtFiller.flatten(saved).forEach((path, value) -> {
                if (now.containsKey(path) && !value.equals(now.get(path)))
                    lines.add("       with " + path + " = " + value + ", in the end " + now.get(path));
            });
        } else if (packet instanceof LoginInfo || packet instanceof CapsuleInfo)
            // The others can hold entity ids or random ones
            lines.add(line + " " + bytes.length + " bytes, hash " + Arrays.hashCode(bytes));
        else
            lines.add(line);
    }
}
