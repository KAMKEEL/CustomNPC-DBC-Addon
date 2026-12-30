package kamkeel.npcdbc.network;

import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordListener;
import kamkeel.npcdbc.core.record.RecordMessages;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.network.packets.get.RecordsPacket;
import net.minecraft.entity.player.EntityPlayerMP;

/** Keeps the clients' copies of the server's records up to date. */
public final class RecordSync implements RecordListener {
    private static final RecordSync SENDER = new RecordSync();
    private static RecordStore listened;

    private RecordSync() {
    }

    /** On the server thread. Sends everything, and from the first player on each change to everyone. */
    public static void join(EntityPlayerMP player) {
        RecordStore records = Content.records();
        if (records == null)
            return;
        if (records != listened) {
            records.listen(SENDER);
            listened = records;
        }
        DBCNetwork.sendToPlayer(new RecordsPacket(RecordMessages.all(records.all())), player);
    }

    @Override
    public void changed(ContentRecord record) {
        DBCNetwork.sendToAll(new RecordsPacket(RecordMessages.changed(record)));
    }

    @Override
    public void removed(RecordId id) {
        DBCNetwork.sendToAll(new RecordsPacket(RecordMessages.removed(id)));
    }
}
