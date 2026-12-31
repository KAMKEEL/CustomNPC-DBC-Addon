package kamkeel.npcdbc.command;

import kamkeel.npcdbc.ContentSystem;
import kamkeel.npcdbc.config.ConfigDBCGeneral;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.form.FormBook;
import kamkeel.npcdbc.core.form.RecordForm;
import kamkeel.npcdbc.core.record.SelectableBook;
import kamkeel.npcdbc.form.PlayerForms;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.List;
import java.util.Locale;

/**
 * {@code /npcdbcform}: what {@link SelectableRecordCommand} does, and being in a form. Transforming by command is for
 * operators, as it skips the rage charge.
 */
public final class FormRecordCommand extends SelectableRecordCommand<RecordForm> {
    public FormRecordCommand() {
        super(FormBook.SHELF);
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return super.getCommandUsage(sender) + " | revert | transform <player> <form> | mastery <player> <form> <level>";
    }

    @Override
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "list", "select", "clear", "revert", "transform",
            "give", "take", "mastery", "reload", "delete") : null;
    }

    @Override
    protected boolean run(ICommandSender sender, String action, String[] args) {
        if ((action.equals("revert") || action.equals("transform")) && !ContentSystem.usesRecords())
            throw new CommandException("The old forms are live, see the content system in the config.");
        if (action.equals("revert") && args.length == 1) {
            FormBook.Descended descended = PlayerForms.descend(getCommandSenderAsPlayer(sender), false, false);
            if (descended == null)
                say(sender, "You are in no form.");
        } else if (action.equals("transform") && args.length == 3) {
            requireOperator(sender);
            EntityPlayerMP player = getPlayer(sender, args[1]);
            RecordForm form = find(book(), args[2]);
            FormBook.Ascent ascent = PlayerForms.transform(player, form);
            String who = player.getCommandSenderName() + ": ";
            say(sender, ascent.refusal() == null ? who + "transformed into " + ascent.form().name()
                : who + "can't take " + form.name() + " (" + ascent.refusal().name().toLowerCase(Locale.ROOT).replace('_', ' ') + ")");
        } else if (action.equals("mastery") && args.length == 4) {
            requireOperator(sender);
            EntityPlayerMP player = getPlayer(sender, args[1]);
            RecordForm form = find(book(), args[2]);
            if (!PlayerForms.records(player).owns(form.id()))
                throw new CommandException("%s was not given %s", player.getCommandSenderName(), form.name());
            PlayerForms.setLevel(player, form, (float) parseDouble(sender, args[3]));
            say(sender, player.getCommandSenderName() + ": " + form.name() + " is at "
                + FormBook.level(PlayerForms.records(player), form.id()));
        } else {
            return super.run(sender, action, args);
        }
        return true;
    }

    /** A taken form is left first. */
    @Override
    protected boolean take(SelectableBook<RecordForm> book, EntityPlayerMP player, RecordForm form) {
        PlayerForms.flush(player.getUniqueID());
        RecordForm active = Content.players().load(player.getUniqueID()).owns(form.id()) ? PlayerForms.active(player) : null;
        if (active != null && active.id().equals(form.id()))
            PlayerForms.drop(player);
        boolean taken = super.take(book, player, form);
        // As 1.2.1, also of a form the player lacks, such as one a mastery link gave a level
        if (ConfigDBCGeneral.FORM_MASTERIES_CLEAR_ON_REMOVE)
            PlayerForms.forgetMastery(player, form.id());
        return taken;
    }
}
