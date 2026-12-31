package kamkeel.npcdbc.mixins.late.impl.dbc.client;

import JinRyuu.JRMCore.JRMCoreGuiButtons00;
import JinRyuu.JRMCore.JRMCoreGuiScreen;
import JinRyuu.JRMCore.JRMCoreH;
import cpw.mods.fml.common.FMLCommonHandler;
import kamkeel.npcdbc.client.gui.dbc.StatSheetGui;
import kamkeel.npcdbc.client.gui.dbc.constants.GuiInfo;
import kamkeel.npcdbc.config.ConfigDBCClient;
import kamkeel.npcdbc.mixins.late.IDBCGuiScreen;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** DBC's stat sheet gives way to ours. */
@Mixin(value = JRMCoreGuiScreen.class, remap = false)
public abstract class MixinStatSheetScreen extends GuiScreen implements IDBCGuiScreen {
    @Unique
    private static final int OLD_OR_NEW_BUTTON = 303030303;

    @Shadow
    public int guiID;
    @Unique
    private int newGuiID;
    @Unique
    private boolean ignoreInit = false;

    @Inject(method = "updateScreen", at = @At("HEAD"), remap = true)
    private void openOurStatSheet(CallbackInfo ci) {
        if (guiID == 10 && (ConfigDBCClient.EnhancedGui || !ConfigDBCClient.EnableDebugStatSheetSwitching) && JRMCoreH.Pwrtyp == 1)
            FMLCommonHandler.instance().showGuiScreen(new StatSheetGui());
    }

    @Inject(method = "initGui", at = @At("RETURN"), remap = true)
    private void openGivenPage(CallbackInfo ci) {
        if (ignoreInit) {
            guiID = newGuiID;
            if (guiID == GuiInfo.ReferenceIDs.SERVER_SHOP.getGuiID())
                JRMCoreH.jrmcDataFC(80, "q");
        }
    }

    @Inject(method = "drawScreen", at = @At(value = "INVOKE", target = "Ljava/util/List;clear()V", shift = At.Shift.AFTER), remap = true)
    private void addOldOrNewButton(CallbackInfo ci) {
        if (guiID != 10 || !ConfigDBCClient.EnableDebugStatSheetSwitching)
            return;
        String text = (!ConfigDBCClient.EnhancedGui ? "Old" : "§aModern") + " GUI";
        int textWidth = fontRendererObj.getStringWidth(text) + 10;
        buttonList.add(new JRMCoreGuiButtons00(OLD_OR_NEW_BUTTON, (width - textWidth) / 2 + 154, (height - 159) / 2 + 65,
            textWidth + 8, 20, text, 0));
    }

    @Inject(method = "actionPerformed(Lnet/minecraft/client/gui/GuiButton;)V", at = @At("HEAD"), remap = true)
    private void switchToOurStatSheet(GuiButton button, CallbackInfo ci) {
        if (button.id == OLD_OR_NEW_BUTTON) {
            ConfigDBCClient.EnhancedGui = true;
            ConfigDBCClient.EnhancedGuiProperty.set(true);
            ConfigDBCClient.config.save();
        }
    }

    @Unique
    public void setGuiIDPostInit(int id) {
        newGuiID = id;
        ignoreInit = true;
    }
}
