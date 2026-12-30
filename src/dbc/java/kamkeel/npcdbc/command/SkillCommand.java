package kamkeel.npcdbc.command;

import kamkeel.npcdbc.NPCDBC;
import kamkeel.npcdbc.core.skill.Skill;
import kamkeel.npcdbc.core.skill.SkillBook;
import kamkeel.npcdbc.data.skill.PlayerTrainee;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;

import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;

/**
 * Skill records, until CustomNPC+ or Scribe handles permissions: everyone may act on their own skills,
 * operators on anyone's. Not {@code dbcskill}, which is DBC's.
 */
public final class SkillCommand extends CommandBase {
    private static final int OPERATOR = 2;
    private static final String USAGE = "/npcdbcskill list | upgrade <skill> | unlearn <skill> | give <player> <skill> [level] | take <player> <skill>";

    @Override
    public String getCommandName() {
        return "npcdbcskill";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return USAGE;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "list", "upgrade", "unlearn", "give", "take") : null;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        SkillBook book = SkillBook.server();
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        try {
            if (action.equals("list") && args.length == 1) {
                list(sender, book);
            } else if ((action.equals("upgrade") || action.equals("unlearn")) && args.length == 2) {
                EntityPlayerMP player = getCommandSenderAsPlayer(sender);
                Skill skill = skill(book, args[1]);
                PlayerTrainee trainee = new PlayerTrainee(player);
                report(sender, player, skill, book, action.equals("upgrade") ? book.upgrade(trainee, skill) : book.unlearn(trainee, skill));
            } else if (action.equals("give") && (args.length == 3 || args.length == 4)) {
                requireOperator(sender);
                EntityPlayerMP player = getPlayer(sender, args[1]);
                Skill skill = skill(book, args[2]);
                // Without a level, a known skill keeps its own
                int level = args.length == 4 ? parseIntBounded(sender, args[3], 1, skill.maxLevel()) : Math.max(1, book.level(player.getUniqueID(), skill));
                report(sender, player, skill, book, book.teach(new PlayerTrainee(player), skill, level));
            } else if (action.equals("take") && args.length == 3) {
                requireOperator(sender);
                EntityPlayerMP player = getPlayer(sender, args[1]);
                Skill skill = skill(book, args[2]);
                report(sender, player, skill, book, book.unlearn(new PlayerTrainee(player), skill));
            } else {
                throw new WrongUsageException(USAGE);
            }
        } catch (UncheckedIOException e) {
            NPCDBC.LOG.error("Could not save a player's skills", e);
            throw new CommandException("The player's file could not be saved, see the server log.");
        }
    }

    private void requireOperator(ICommandSender sender) {
        if (!sender.canCommandSenderUseCommand(OPERATOR, getCommandName()))
            throw new CommandException("commands.generic.permission");
    }

    private static Skill skill(SkillBook book, String typed) {
        Skill skill = book.find(typed);
        if (skill == null)
            throw new CommandException("Unknown skill: %s", typed);
        return skill;
    }

    /** Every skill, with the sender's level. */
    private static void list(ICommandSender sender, SkillBook book) {
        List<Skill> skills = book.skills();
        if (skills.isEmpty())
            say(sender, "There are no skills.");
        for (Skill skill : skills) {
            String line = skill.key() + " (" + skill.name() + ")";
            if (sender instanceof EntityPlayerMP)
                line += ": " + book.level(((EntityPlayerMP) sender).getUniqueID(), skill) + "/" + skill.maxLevel();
            if (skill.description() != null)
                line += " - " + skill.description();
            say(sender, line);
        }
    }

    private static void report(ICommandSender sender, EntityPlayerMP player, Skill skill, SkillBook book, SkillBook.Result result) {
        String who = player.getCommandSenderName() + ", " + skill.name() + ": ";
        switch (result) {
            case DONE:
                say(sender, who + "level " + book.level(player.getUniqueID(), skill) + "/" + skill.maxLevel());
                break;
            case KNOWN:
                say(sender, who + "already learned at that level");
                break;
            case NOT_LEARNED:
                say(sender, who + "not learned");
                break;
            case MAXED:
                say(sender, who + "already at the highest level");
                break;
            case NOT_ENOUGH_MIND:
                say(sender, who + "not enough mind");
                break;
            case NOT_ENOUGH_TP:
                say(sender, who + "not enough TP");
                break;
            case CANCELED:
                say(sender, who + "stopped by a script");
                break;
        }
    }

    private static void say(ICommandSender sender, String message) {
        sender.addChatMessage(new ChatComponentText(message));
    }
}
