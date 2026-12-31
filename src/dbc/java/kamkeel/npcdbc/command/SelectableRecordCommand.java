package kamkeel.npcdbc.command;

import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.record.Identified;
import kamkeel.npcdbc.core.record.SelectableBook;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.List;

/** Records of which players have some and select one, such as {@code /npcdbcoutline}. */
public class SelectableRecordCommand<T extends Identified> extends RecordCommand {
    private final SelectableBook.Shelf<T> shelf;

    public SelectableRecordCommand(SelectableBook.Shelf<T> shelf) {
        this.shelf = shelf;
    }

    @Override
    public String getCommandName() {
        return "npcdbc" + noun();
    }

    private String noun() {
        return shelf.kind().getName();
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return String.format("/%1$s list | select <%2$s> | clear | give <player> <%2$s> | take <player> <%2$s> | reload | delete <%2$s>",
            getCommandName(), noun());
    }

    @Override
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "list", "select", "clear", "give", "take", "reload", "delete") : null;
    }

    protected SelectableBook<T> book() {
        return new SelectableBook<>(shelf, Content.records(), Content.resolver(), Content.players());
    }

    @Override
    protected boolean run(ICommandSender sender, String action, String[] args) {
        SelectableBook<T> book = book();
        if (action.equals("list") && args.length == 1) {
            list(sender, book);
        } else if (action.equals("select") && args.length == 2) {
            EntityPlayerMP player = getCommandSenderAsPlayer(sender);
            T record = find(book, args[1]);
            say(sender, book.select(player.getUniqueID(), record) ? "Selected " + record.name() : "You don't have " + record.name());
        } else if (action.equals("clear") && args.length == 1) {
            book.clear(getCommandSenderAsPlayer(sender).getUniqueID());
            say(sender, "No " + noun() + " selected.");
        } else if ((action.equals("give") || action.equals("take")) && args.length == 3) {
            requireOperator(sender);
            EntityPlayerMP player = getPlayer(sender, args[1]);
            T record = find(book, args[2]);
            String who = player.getCommandSenderName() + ": " + record.name();
            if (action.equals("give")) {
                give(book, player, record);
                say(sender, who + " given");
            } else {
                say(sender, who + (take(book, player, record) ? " taken" : " was not given"));
            }
        } else if (action.equals("reload") && args.length == 1) {
            reload(sender);
        } else if (action.equals("delete")) {
            return delete(sender, shelf.kind(), args);
        } else {
            return false;
        }
        return true;
    }

    protected void give(SelectableBook<T> book, EntityPlayerMP player, T record) {
        book.give(player.getUniqueID(), record);
    }

    /** False if the player didn't have it. */
    protected boolean take(SelectableBook<T> book, EntityPlayerMP player, T record) {
        return book.take(player.getUniqueID(), record);
    }

    protected T find(SelectableBook<T> book, String typed) {
        return known(book.find(typed), noun(), typed);
    }

    /** Every record, saying which the sender has and has selected. */
    private void list(ICommandSender sender, SelectableBook<T> book) {
        List<T> records = book.all();
        if (records.isEmpty())
            say(sender, "There are no " + noun() + "s.");
        for (T record : records) {
            String line = record.key() + " (" + record.name() + ")";
            if (sender instanceof EntityPlayerMP) {
                EntityPlayerMP player = (EntityPlayerMP) sender;
                T selected = book.selected(player.getUniqueID());
                if (selected != null && selected.id().equals(record.id()))
                    line += ": selected";
                else if (book.has(player.getUniqueID(), record))
                    line += ": yours";
            }
            say(sender, line);
        }
    }
}
