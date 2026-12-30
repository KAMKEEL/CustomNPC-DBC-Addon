package kamkeel.npcdbc.network.packets.player;

import JinRyuu.DragonBC.common.DBCConfig;
import JinRyuu.JRMCore.server.config.dbc.JGConfigRaces;
import cpw.mods.fml.common.network.ByteBufUtils;
import io.netty.buffer.ByteBuf;
import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.config.ConfigDBCEffects;
import kamkeel.npcdbc.config.ConfigDBCGameplay;
import kamkeel.npcdbc.config.ConfigDBCGeneral;
import kamkeel.npcdbc.hook.Hooks;
import kamkeel.npcdbc.network.AbstractPacket;
import kamkeel.npcdbc.network.DBCPacketHandler;
import kamkeel.npcdbc.network.PacketChannel;
import kamkeel.npcdbc.network.packets.EnumPacketPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import java.io.IOException;
import java.util.HashMap;
import java.util.Set;

import static kamkeel.npcdbc.util.ByteBufUtils.readNBT;
import static kamkeel.npcdbc.util.ByteBufUtils.writeNBT;

public final class LoginInfo extends AbstractPacket {
    public static final String packetName = "NPC|Login";
    public float martialArtistCharge;
    public float spiritualistCharge;
    public float warriorCharge;
    public boolean chargeDex;
    public boolean transformBypass;
    private double kiProtectionValue;
    private double kiFistValue;
    public boolean kiRevamp;
    public float divineMulti;
    public HashMap<Integer, HashMap<String, Boolean>> divineApplicableForms;
    public int maxAbsorptionLevel;
    public boolean enhancedMovement;
    public boolean allowSpeedModifierTurboFlight;
    public float speedModifierTurboFlight;
    public float flightVerticalDamping;
    public String discordURL;
    private boolean usesRecords;

    public LoginInfo() {
        this.chargeDex = Hooks.OWN_COMBAT.get() && ConfigDBCGameplay.EnableChargingDex;
        this.martialArtistCharge = ConfigDBCGameplay.MartialArtistCharge;
        this.spiritualistCharge = ConfigDBCGameplay.SpiritualistCharge;
        this.warriorCharge = ConfigDBCGameplay.WarriorCharge;
        this.transformBypass = ConfigDBCGameplay.InstantTransform;
        this.kiProtectionValue = DBCConfig.ccnfKDd;
        this.kiFistValue = DBCConfig.ccnfKFd;
        this.kiRevamp = Hooks.OWN_COMBAT.get() && ConfigDBCGameplay.RevampKiCharging;
        this.divineMulti = Hooks.OWN_COMBAT.get() ? ConfigDBCEffects.getDivineMulti() : 1;
        this.divineApplicableForms = ConfigDBCEffects.getDivineApplicableForms();
        this.maxAbsorptionLevel = JGConfigRaces.CONFIG_MAJIN_ABSORPTON_MAX_LEVEL;
        this.enhancedMovement = ConfigDBCGameplay.EnhancedMovement;
        this.allowSpeedModifierTurboFlight = ConfigDBCGameplay.AllowSpeedModifierTurboFlight;
        this.speedModifierTurboFlight = ConfigDBCGameplay.SpeedModifierTurboFlight;
        this.flightVerticalDamping = ConfigDBCGameplay.FlightVerticalDamping;
        this.discordURL = ConfigDBCGeneral.getDiscordURL();
        this.usesRecords = ContentSystem.configured();
    }

    @Override
    public Enum getType() {
        return EnumPacketPlayer.LoginInfo;
    }

    @Override
    public PacketChannel getChannel() {
        return DBCPacketHandler.PLAYER_PACKETS;
    }

    @Override
    public void sendData(ByteBuf out) throws IOException {
        out.writeBoolean(this.usesRecords);
        out.writeBoolean(this.chargeDex);
        out.writeFloat(this.martialArtistCharge);
        out.writeFloat(this.spiritualistCharge);
        out.writeFloat(this.warriorCharge);

        out.writeBoolean(this.transformBypass);

        out.writeDouble(this.kiProtectionValue);
        out.writeDouble(this.kiFistValue);

        out.writeBoolean(this.kiRevamp);

        out.writeFloat(this.divineMulti);
        out.writeInt(this.maxAbsorptionLevel);
        out.writeBoolean(this.enhancedMovement);
        out.writeBoolean(this.allowSpeedModifierTurboFlight);
        out.writeFloat(this.speedModifierTurboFlight);
        out.writeFloat(this.flightVerticalDamping);
        ByteBufUtils.writeUTF8String(out, discordURL);

        NBTTagList divineApplicableRaces = new NBTTagList();
        for (int i : divineApplicableForms.keySet()) {
            HashMap<String, Boolean> divineForms = divineApplicableForms.get(i);
            if (divineForms == null)
                continue;
            NBTTagCompound forms = new NBTTagCompound();
            for (String form : divineForms.keySet()) {
                forms.setBoolean(form, divineForms.getOrDefault(form, false));
            }
            divineApplicableRaces.appendTag(forms);
        }

        NBTTagCompound compound = new NBTTagCompound();
        compound.setTag("divineRaces", divineApplicableRaces);
        writeNBT(out, compound);

    }

    @Override
    public void receiveData(ByteBuf in, EntityPlayer player) throws IOException {
        if (player.worldObj.isRemote) {
            ContentSystem.received(in.readBoolean());
            chargeDex = in.readBoolean();
            martialArtistCharge = in.readFloat();
            spiritualistCharge = in.readFloat();
            warriorCharge = in.readFloat();

            transformBypass = in.readBoolean();

            DBCConfig.cnfKDd = in.readDouble();
            DBCConfig.cnfKFd = in.readDouble();

            kiRevamp = in.readBoolean();

            divineMulti = in.readFloat();
            maxAbsorptionLevel = in.readInt();

            enhancedMovement = in.readBoolean();
            allowSpeedModifierTurboFlight = in.readBoolean();
            speedModifierTurboFlight = in.readFloat();
            flightVerticalDamping = in.readFloat();
            discordURL = ByteBufUtils.readUTF8String(in);

            divineApplicableForms = new HashMap<>();
            NBTTagCompound compound = readNBT(in);
            NBTTagList divineRaces = compound.getTagList("divineRaces", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < divineRaces.tagCount(); i++) {
                NBTTagCompound forms = divineRaces.getCompoundTagAt(i);
                HashMap<String, Boolean> formMap = new HashMap<>();

                for (String key : (Set<String>) forms.func_150296_c()) {
                    formMap.put(key, forms.getBoolean(key));
                }
                divineApplicableForms.put(i, formMap);
            }

            Hooks.SERVER_VALUES.get().received(this);
        }
    }
}
