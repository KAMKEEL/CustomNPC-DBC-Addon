package kamkeel.npcdbc.form;

import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.RecordForm;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;

/** Tells a player why a form can't be taken, on either side. */
public final class FormRefusals {
    private FormRefusals() {
    }

    /** 1.2.1 says nothing where the reason is plain to see, such as no release or no ki. */
    public static void say(EntityPlayer player, FormBook.Refusal refusal, RecordForm form, float level) {
        String key = switch (refusal) {
            case NOT_OWNED -> "npcdbc.nextUnlocked";
            case WRONG_RACE -> "npcdbc.raceIneligible";
            case SPECTATOR -> "npcdbc.spectator";
            case TOO_HEALTHY -> "npcdbc.healthRequirement";
            case IN_PAIN -> "npcdbc.pain";
            case WRONG_STATE -> "npcdbc.wrongDBC";
            case WRONG_PREVIOUS_FORM -> "npcdbc.transformFromParent";
            case NO_TAIL -> "npcdbc.noTail";
            default -> null;
        };
        if (key == null)
            return;
        ChatComponentText message = new ChatComponentText("§c");
        message.appendSibling(refusal == FormBook.Refusal.TOO_HEALTHY
            ? new ChatComponentTranslation(key, FormBook.healthLimit(form, level), "§c")
            : new ChatComponentTranslation(key));
        player.addChatMessage(message);
    }
}
