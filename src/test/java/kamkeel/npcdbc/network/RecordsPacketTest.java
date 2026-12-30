package kamkeel.npcdbc.network;

import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import io.netty.buffer.ByteBuf;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.key.ResourceKey;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.Fields;
import kamkeel.npcdbc.core.record.RecordCodec;
import kamkeel.npcdbc.core.record.RecordId;
import kamkeel.npcdbc.core.record.RecordMessages;
import kamkeel.npcdbc.core.record.Value;
import kamkeel.npcdbc.network.packets.get.RecordsPacket;
import org.junit.Test;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class RecordsPacketTest {
    @Test
    public void aLargeMessageIsSplitAndJoined() throws IOException {
        String text = String.join("", Collections.nCopies(5000, "record "));
        ContentRecord record = new ContentRecord(RecordId.random(), ContentKind.FORM, ResourceKey.custom("big"), null,
            Fields.builder().set("text", Value.constant(text)).build());

        List<FMLProxyPacket> pieces = new RecordsPacket(RecordMessages.all(Collections.singletonList(record))).generatePackets();
        assertTrue(pieces.size() > 1);
        for (FMLProxyPacket piece : pieces) {
            ByteBuf data = piece.payload();
            data.readInt();
            data.readInt();
            new RecordsPacket().receiveData(data, null);
        }

        assertEquals(RecordCodec.write(record), RecordCodec.write(Content.CLIENT.get(record.id())));
        Content.CLIENT.all(Collections.emptyList());
    }
}
