package kamkeel.npcdbc.network;

import java.util.HashSet;
import java.util.Hashtable;
import java.util.Map;
import java.util.Set;

public class PacketChannel {

    private String channelName;
    private EnumChannelType channelType;

    public Map<Integer, AbstractPacket> packets = new Hashtable<>();
    private final Set<AbstractPacket> clientOnly = new HashSet<>();

    public PacketChannel(String channelName, EnumChannelType channelType) {
        this.channelName = channelName;
        this.channelType = channelType;
    }

    public String getChannelName() {
        return channelName;
    }

    public void setChannelName(String channelName) {
        this.channelName = channelName;
    }

    public EnumChannelType getChannelType() {
        return channelType;
    }

    public void setChannelType(EnumChannelType channelType) {
        this.channelType = channelType;
    }

    /**
     * For a packet that only the server sends. The server drops it when a client sends it.
     */
    public void registerClientOnly(AbstractPacket packet) {
        clientOnly.add(packet);
        registerPacket(packet);
    }

    boolean isClientOnly(AbstractPacket packet) {
        return clientOnly.contains(packet);
    }

    public void registerPacket(AbstractPacket packet) {
        if (packets.containsKey(packet.getType().ordinal())) {
            System.out.println("Packet ID: " + packet.getType().ordinal() + " is already registered in " + this.channelName);
            return;
        }
        this.packets.put(packet.getType().ordinal(), packet);
    }
}
