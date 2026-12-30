package kamkeel.npcdbc.command;

import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.outline.OutlineBook;
import kamkeel.npcdbc.core.outline.RecordOutline;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.List;

/** Outline records. */
public final class OutlineRecordCommand extends RecordCommand {
    private static final String USAGE = "/npcdbcoutline list | select <outline> | clear | give <player> <outline> | take <player> <outline> | reload | delete <outline>";

    @Override
    public String getCommandName() {
        return "npcdbcoutline";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return USAGE;
    }

    @Override
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "list", "select", "clear", "give", "take", "reload", "delete") : null;
    }

    @Override
    protected boolean run(ICommandSender sender, String action, String[] args) {
        OutlineBook book = OutlineBook.server();
        if (action.equals("list") && args.length == 1) {
            list(sender, book);
        } else if (action.equals("select") && args.length == 2) {
            EntityPlayerMP player = getCommandSenderAsPlayer(sender);
            RecordOutline outline = outline(book, args[1]);
            say(sender, book.select(player.getUniqueID(), outline) ? "Selected " + outline.name() : "You don't have " + outline.name());
        } else if (action.equals("clear") && args.length == 1) {
            book.clear(getCommandSenderAsPlayer(sender).getUniqueID());
            say(sender, "No outline selected.");
        } else if ((action.equals("give") || action.equals("take")) && args.length == 3) {
            requireOperator(sender);
            EntityPlayerMP player = getPlayer(sender, args[1]);
            RecordOutline outline = outline(book, args[2]);
            String who = player.getCommandSenderName() + ": " + outline.name();
            if (action.equals("give")) {
                book.give(player.getUniqueID(), outline);
                say(sender, who + " given");
            } else {
                say(sender, who + (book.take(player.getUniqueID(), outline) ? " taken" : " was not given"));
            }
        } else if (action.equals("reload") && args.length == 1) {
            reload(sender);
        } else if (action.equals("delete")) {
            return delete(sender, ContentKind.OUTLINE, args);
        } else {
            return false;
        }
        return true;
    }

    private static RecordOutline outline(OutlineBook book, String typed) {
        return known(book.find(typed), "outline", typed);
    }

    /** Every outline, saying which the sender has and has selected. */
    private static void list(ICommandSender sender, OutlineBook book) {
        List<RecordOutline> outlines = book.outlines();
        if (outlines.isEmpty())
            say(sender, "There are no outlines.");
        for (RecordOutline outline : outlines) {
            String line = outline.key() + " (" + outline.name() + ")";
            if (sender instanceof EntityPlayerMP) {
                EntityPlayerMP player = (EntityPlayerMP) sender;
                RecordOutline selected = book.selected(player.getUniqueID());
                if (selected != null && selected.id().equals(outline.id()))
                    line += ": selected";
                else if (book.has(player.getUniqueID(), outline))
                    line += ": yours";
            }
            say(sender, line);
        }
    }
}
