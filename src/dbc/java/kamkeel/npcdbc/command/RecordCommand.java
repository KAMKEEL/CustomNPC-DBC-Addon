package kamkeel.npcdbc.command;

import kamkeel.npcdbc.NPCDBC;
import kamkeel.npcdbc.core.Content;
import kamkeel.npcdbc.core.key.ContentKind;
import kamkeel.npcdbc.core.record.ChildPolicy;
import kamkeel.npcdbc.core.record.ContentRecord;
import kamkeel.npcdbc.core.record.RecordStore;
import kamkeel.npcdbc.storage.WorldStorage;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.util.ChatComponentText;

import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * A command on records of one kind, until CustomNPC+ or Scribe handles permissions: everyone may act on their
 * own, operators on anyone's and on the records.
 */
public abstract class RecordCommand extends CommandBase {
    private static final int OPERATOR = 2;

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        try {
            if (!run(sender, action, args))
                throw new WrongUsageException(getCommandUsage(sender));
        } catch (UncheckedIOException e) {
            NPCDBC.LOG.error("Could not save", e);
            throw new CommandException("It could not be saved, see the server log.");
        }
    }

    /** False if the arguments don't fit. */
    protected abstract boolean run(ICommandSender sender, String action, String[] args);

    protected void requireOperator(ICommandSender sender) {
        if (!sender.canCommandSenderUseCommand(OPERATOR, getCommandName()))
            throw new CommandException("commands.generic.permission");
    }

    protected static <T> T known(T found, String kind, String typed) {
        if (found == null)
            throw new CommandException("Unknown " + kind + ": %s", typed);
        return found;
    }

    /** Reads every record and player file again. */
    protected void reload(ICommandSender sender) {
        requireOperator(sender);
        WorldStorage.reload();
        say(sender, "Records and player files were read again.");
    }

    /** {@code delete <record> [confirm <promote|grandparent|cascade>]}. False if the arguments don't fit. */
    protected boolean delete(ICommandSender sender, ContentKind kind, String[] args) {
        requireOperator(sender);
        if (args.length != 2 && !(args.length == 4 && args[2].equalsIgnoreCase("confirm")))
            return false;
        RecordStore records = Content.records();
        ContentRecord record = known(records.findTyped(kind, args[1]), kind.getName(), args[1]);
        if (args.length == 2) {
            say(sender, record.key() + ": inheriting from it: " + keys(records.children(record.id())));
            say(sender, "Embedding it, and would lose it: " + keys(records.embedding(record.id())));
            say(sender, "To delete it, add: confirm <promote|grandparent|cascade> (what happens to those that inherit)");
            return true;
        }
        ChildPolicy policy = policy(args[3]);
        if (policy == null)
            return false;
        records.delete(record.id(), policy);
        say(sender, "Deleted " + record.key());
        return true;
    }

    private static String keys(List<ContentRecord> records) {
        return records.isEmpty() ? "none" : records.stream().map(record -> record.key().toString()).collect(Collectors.joining(", "));
    }

    private static ChildPolicy policy(String typed) {
        switch (typed.toLowerCase(Locale.ROOT)) {
            case "promote":
                return ChildPolicy.PROMOTE;
            case "grandparent":
                return ChildPolicy.TO_GRANDPARENT;
            case "cascade":
                return ChildPolicy.CASCADE;
            default:
                return null;
        }
    }

    protected static void say(ICommandSender sender, String message) {
        sender.addChatMessage(new ChatComponentText(message));
    }
}
