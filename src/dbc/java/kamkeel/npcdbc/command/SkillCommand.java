package kamkeel.npcdbc.command;

import kamkeel.npcdbc.core.skill.Skill;
import kamkeel.npcdbc.core.skill.SkillBook;
import kamkeel.npcdbc.data.skill.PlayerTrainee;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.List;

/** Skill records. Not {@code dbcskill}, which is DBC's. */
public final class SkillCommand extends RecordCommand {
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
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "list", "upgrade", "unlearn", "give", "take") : null;
    }

    @Override
    protected boolean run(ICommandSender sender, String action, String[] args) {
        SkillBook book = SkillBook.server();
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
            return false;
        }
        return true;
    }

    private static Skill skill(SkillBook book, String typed) {
        return known(book.find(typed), "skill", typed);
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
}
