package kamkeel.npcdbc.network.packets.request.form;

import io.netty.buffer.ByteBuf;
import kamkeel.npcdbc.controllers.FormController;
import kamkeel.npcdbc.data.form.Form;
import kamkeel.npcdbc.data.registry.ResourceKey;
import kamkeel.npcdbc.network.AbstractPacket;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.NetworkUtility;
import kamkeel.npcdbc.network.PacketChannel;
import kamkeel.npcdbc.network.packets.EnumPacketRequest;
import kamkeel.npcs.network.packets.data.large.GuiDataPacket;
import kamkeel.npcs.util.ByteBufUtils;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import noppes.npcs.CustomNpcsPermissions;

import java.io.IOException;
import java.util.Objects;

import static kamkeel.npcdbc.network.DBCAddonPermissions.GLOBAL_DBCFORM;

public class DBCSaveForm extends AbstractPacket {
    public static final String packetName = "NPC|SaveForm";

    private String prevName;
    private NBTTagCompound form;

    public DBCSaveForm(NBTTagCompound compound, String prevName) {
        this.form = compound;
        this.prevName = prevName;
    }

    public DBCSaveForm() {

    }

    @Override
    public Enum getType() {
        return EnumPacketRequest.FormSave;
    }

    @Override
    public PacketChannel getChannel() {
        return DBCPacketHandler.REQUEST_PACKETS;
    }

    @Override
    public void sendData(ByteBuf out) throws IOException {
        ByteBufUtils.writeString(out, prevName);
        ByteBufUtils.writeNBT(out, form);
    }

    @Override
    public void receiveData(ByteBuf in, EntityPlayer player) throws IOException {
        if (!CustomNpcsPermissions.hasPermission(player, GLOBAL_DBCFORM))
            return;
        String prevName = ByteBufUtils.readString(in);

        Form form = new Form();
        form.readFromNBT(ByteBufUtils.readNBT(in));


        Form original = FormController.getInstance().get(form.id);
        ResourceKey oldParentKey = original != null ? original.parentForm.key : null;
        ResourceKey oldChildKey = original != null ? original.childForm.key : null;

        if (!Objects.equals(form.parentForm.key, oldParentKey) || !Objects.equals(form.childForm.key, oldChildKey)) {
            Form newParent = form.getParent();
            Form newChild = form.getChild();
            form.removeParentForm();
            form.linkParent(newParent);
            form.removeChildForm();
            form.linkChild(newChild);

            Form parent = form.getParent();
            Form child = form.getChild();
            Form oldParent = FormController.getInstance().get(oldParentKey);
            Form oldChild = FormController.getInstance().get(oldChildKey);

            if (parent != null)
                parent.save();

            if (child != null)
                child.save();

            if (oldParent != null)
                oldParent.save();

            if (oldChild != null)
                oldChild.save();
        }

        FormController.getInstance().saveForm(form);
        if (!prevName.isEmpty() && !prevName.equals(form.name)) {
            FormController.getInstance().deleteFile(prevName);
        }

        NetworkUtility.sendCustomFormDataAll((EntityPlayerMP) player);
        GuiDataPacket.sendGuiData((EntityPlayerMP) player, form.writeToNBT());
    }
}
