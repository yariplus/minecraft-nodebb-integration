package com.radiofreederp.nodebbintegration.bukkit.commands;

import com.radiofreederp.nodebbintegration.commands.CommandNodeBB;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;

public class CommandNodeBBBukkit extends CommandNodeBB implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // Make sure source can receive messages back.
        if (!(sender instanceof Player || sender instanceof ConsoleCommandSender)) return false;

        String action;
        String option = null;
        String value = null;

        if (args.length == 0) {
            action = "help";
        } else if (args.length == 1) {
            action = "get";
            option = args[0];
        } else {
            action = "set";
            option = args[0];
            // Everything after the option is the value, so names can have spaces.
            value = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        }

        return doCommand(sender, action, option, value);
    }
}
