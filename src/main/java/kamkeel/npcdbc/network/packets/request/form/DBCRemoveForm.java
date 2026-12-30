package kamkeel.npcdbc.network.packets.request.form;

import io.netty.buffer.ByteBuf;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.network.AbstractPacket;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.NetworkUtility;
import kamkeel.npcdbc.network.PacketChannel;
import kamkeel.npcdbc.network.packets.EnumPacketRequest;
import kamkeel.npcs.network.packets.data.large.GuiDataPacket;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

import java.io.IOException;

public class DBCRemoveForm extends AbstractPacket {
    public static final String packetName = "NPC|RemForm";

    private int formID;

    public DBCRemoveForm(int formID) {
        this.formID = formID;
    }

    public DBCRemoveForm() {

    }

    @Override
    public Enum getType() {
        return EnumPacketRequest.FormRemove;
    }

    @Override
    public PacketChannel getChannel() {
        return DBCPacketHandler.REQUEST_PACKETS;
    }

    @Override
    public void sendData(ByteBuf out) throws IOException {
        out.writeInt(this.formID);
    }

    @Override
    public void receiveData(ByteBuf in, EntityPlayer player) throws IOException {
        if (!Hooks.MAY_EDIT.get().test(player, ContentKind.FORM))
            return;

        int formID = in.readInt();
        FormController.getInstance().delete(formID);
        NetworkUtility.sendCustomFormDataAll((EntityPlayerMP) player);
        NBTTagCompound compound = (new Form()).writeToNBT();
        GuiDataPacket.sendGuiData((EntityPlayerMP) player, compound);
    }
}
