package kamkeel.npcdbc.network;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.FMLEventChannel;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import kamkeel.npcdbc.NPCDBC;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.network.packets.get.CapsuleInfo;
import kamkeel.npcdbc.network.packets.get.PlayersPacket;
import kamkeel.npcdbc.network.packets.get.RecordsPacket;
import kamkeel.npcdbc.network.packets.player.DBCSetFlight;
import kamkeel.npcdbc.network.packets.player.FormHeatPacket;
import kamkeel.npcdbc.network.packets.player.FormRequest;
import kamkeel.npcdbc.network.packets.player.KiAttackColorSyncPacket;
import kamkeel.npcdbc.network.packets.player.LoginInfo;
import kamkeel.npcdbc.network.packets.player.PlaySound;
import kamkeel.npcdbc.network.packets.player.SendChat;
import kamkeel.npcdbc.network.packets.player.StopSound;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;

import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;

public class DBCPacketHandler implements PacketSender {
    public static DBCPacketHandler Instance;

    public Map<EnumChannelType, FMLEventChannel> channels = new Hashtable<>();

    public static final PacketChannel REQUEST_PACKETS = new PacketChannel("NPCDBC|REQUEST", EnumChannelType.REQUEST);
    public static final PacketChannel GET_PACKETS = new PacketChannel("NPCDBC|GET", EnumChannelType.GET);
    public static final PacketChannel PLAYER_PACKETS = new PacketChannel("NPCDBC|PLAYER", EnumChannelType.PLAYER);


    public static final List<PacketChannel> packetChannels = new ArrayList<>();

    public DBCPacketHandler() {
        packetChannels.add(REQUEST_PACKETS);
        packetChannels.add(GET_PACKETS);
        packetChannels.add(PLAYER_PACKETS);

        GET_PACKETS.registerClientOnly(new CapsuleInfo());
        GET_PACKETS.registerClientOnly(new RecordsPacket());
        GET_PACKETS.registerClientOnly(new PlayersPacket());

        PLAYER_PACKETS.registerClientOnly(new DBCSetFlight());
        PLAYER_PACKETS.registerPacket(new PlaySound());
        PLAYER_PACKETS.registerPacket(new StopSound());
        PLAYER_PACKETS.registerClientOnly(new SendChat());
        PLAYER_PACKETS.registerClientOnly(new KiAttackColorSyncPacket());
        PLAYER_PACKETS.registerClientOnly(new LoginInfo());
        PLAYER_PACKETS.registerPacket(new FormRequest());
        PLAYER_PACKETS.registerClientOnly(new FormHeatPacket());
    }

    public void registerChannels() {
        for (PacketChannel channel : packetChannels) {
            FMLEventChannel eventChannel =
                NetworkRegistry.INSTANCE.newEventDrivenChannel(channel.getChannelName());
            eventChannel.register(this);
            channels.put(channel.getChannelType(), eventChannel);
        }
    }

    public PacketChannel getPacketChannel(EnumChannelType type) {
        return packetChannels.stream()
            .filter(channel -> channel.getChannelType() == type)
            .findFirst()
            .orElse(null);
    }

    public FMLEventChannel getEventChannel(AbstractPacket abstractPacket) {
        PacketChannel packetChannel = getPacketChannel(abstractPacket.getChannel().getChannelType());
        if (packetChannel == null) {
            return null;
        }
        return channels.get(packetChannel.getChannelType());
    }

    @SubscribeEvent
    public void onServerPacket(FMLNetworkEvent.ServerCustomPacketEvent event) {
        handlePacket(event.packet, ((NetHandlerPlayServer) event.handler).playerEntity, Side.SERVER);
    }

    @SubscribeEvent
    public void onClientPacket(FMLNetworkEvent.ClientCustomPacketEvent event) {
        handlePacket(event.packet, clientPlayer(), Side.CLIENT);
    }

    @SideOnly(Side.CLIENT)
    private static EntityPlayer clientPlayer() {
        return Minecraft.getMinecraft().thePlayer;
    }

    private void handlePacket(FMLProxyPacket packet, EntityPlayer player, Side side) {
        ByteBuf buf = packet.payload();
        try {
            int packetTypeOrdinal = buf.readInt();
            EnumChannelType packetType = EnumChannelType.values()[packetTypeOrdinal];

            PacketChannel packetChannel = getPacketChannel(packetType);
            if (packetChannel == null) {
                NPCDBC.LOG.error("Packet channel is null for packet type: " + packetType);
                return;
            }

            int packetId = buf.readInt();
            AbstractPacket abstractPacket = packetChannel.packets.get(packetId);
            if (abstractPacket == null) {
                NPCDBC.LOG.error("Abstract packet is null for packet ID: " + packetId);
                return;
            }

            if (side == Side.SERVER) {
                if (packetChannel.isClientOnly(abstractPacket)) {
                    NPCDBC.LOG.error("{} sent a packet only the server may send: {}", player.getCommandSenderName(), abstractPacket.getClass().getSimpleName());
                    return;
                }
                if (packetChannel == REQUEST_PACKETS && !Hooks.MAY_REQUEST.get().test(player)) {
                    NPCDBC.LOG.error("{} may not send {}", player.getCommandSenderName(), abstractPacket.getClass().getSimpleName());
                    return;
                }
            }

            // Let the packet parse the rest
            abstractPacket.receiveData(buf, player);

        } catch (Exception e) {
            NPCDBC.LOG.error("Exception in handlePacket", e);
        }
    }

    /**
     * Sends every FMLProxyPacket produced by packet.generatePackets()
     */
    private void sendAllPackets(AbstractPacket packet, SendAction action) {
        // get all generated FMLProxyPacket objects (could be 1 for normal, or many for large)
        List<FMLProxyPacket> proxyPackets = packet.generatePackets();
        if (proxyPackets.isEmpty()) {
            NPCDBC.LOG.error("No packets generated for " + packet.getClass().getName());
        }

        for (FMLProxyPacket proxy : proxyPackets) {
            action.send(proxy);
        }
    }


    @Override
    public void sendToPlayer(AbstractPacket packet, EntityPlayerMP player) {
        FMLEventChannel eventChannel = getEventChannel(packet);
        if (eventChannel == null) {
            NPCDBC.LOG.error("Event channel is null for packet: " + packet.getClass().getName());
            return;
        }
        sendAllPackets(packet, p -> eventChannel.sendTo(p, player));
    }

    @Override
    public void sendToServer(AbstractPacket packet) {
        FMLEventChannel eventChannel = getEventChannel(packet);
        if (eventChannel == null) {
            NPCDBC.LOG.error("Event channel is null for packet: " + packet.getClass().getName());
            return;
        }
        sendAllPackets(packet, eventChannel::sendToServer);
    }

    @Override
    public void sendToAll(AbstractPacket packet) {
        FMLEventChannel eventChannel = getEventChannel(packet);
        if (eventChannel == null) {
            NPCDBC.LOG.error("Event channel is null for packet: " + packet.getClass().getName());
            return;
        }
        sendAllPackets(packet, eventChannel::sendToAll);
    }

    @Override
    public void sendToDimension(AbstractPacket packet, final int dimensionId) {
        FMLEventChannel eventChannel = getEventChannel(packet);
        if (eventChannel == null) {
            NPCDBC.LOG.error("Event channel is null for packet: " + packet.getClass().getName());
            return;
        }
        sendAllPackets(packet, p -> eventChannel.sendToDimension(p, dimensionId));
    }

    @Override
    public void sendTracking(AbstractPacket packet, final Entity entity) {
        FMLEventChannel eventChannel = getEventChannel(packet);
        if (eventChannel == null) {
            NPCDBC.LOG.error("Event channel is null for packet: " + packet.getClass().getName());
            return;
        }
        final NetworkRegistry.TargetPoint point = new NetworkRegistry.TargetPoint(entity.dimension, entity.posX, entity.posY, entity.posZ, 60);
        sendAllPackets(packet, p -> eventChannel.sendToAllAround(p, point));
    }

    // Simple functional interface to unify the "send" action
    private interface SendAction {
        void send(FMLProxyPacket proxy);
    }
}
