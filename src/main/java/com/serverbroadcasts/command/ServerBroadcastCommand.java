package com.serverbroadcasts.command;

import com.serverbroadcasts.ServerBroadcasts;
import com.serverbroadcasts.util.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Handles every {@code /serverbroadcast} subcommand:
 * <ul>
 *     <li>{@code reload} — reload config.yml and restart the timer (requires {@code serverbroadcast.reload})</li>
 *     <li>{@code toggle} — enable/disable the auto-broadcaster at runtime (requires {@code serverbroadcast.admin})</li>
 *     <li>{@code send <id>} — immediately fire one configured broadcast (requires {@code serverbroadcast.admin})</li>
 *     <li>{@code list} — list all configured broadcast ids</li>
 *     <li>{@code help} — show the command list (default when no/invalid args are given)</li>
 * </ul>
 */
public final class ServerBroadcastCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("reload", "toggle", "send", "list", "help");

    private final ServerBroadcasts plugin;

    public ServerBroadcastCommand(ServerBroadcasts plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                              @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> handleReload(sender);
            case "toggle" -> handleToggle(sender);
            case "send" -> handleSend(sender, args);
            case "list" -> handleList(sender);
            default -> sendHelp(sender);
        }
        return true;
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("serverbroadcast.reload")) {
            sender.sendMessage(MessageUtil.parse(msg("no-permission")));
            return;
        }
        plugin.reloadConfig();
        plugin.getBroadcastManager().reload();
        sender.sendMessage(MessageUtil.parse(msg("reload-success")));
    }

    private void handleToggle(CommandSender sender) {
        if (!sender.hasPermission("serverbroadcast.admin")) {
            sender.sendMessage(MessageUtil.parse(msg("no-permission")));
            return;
        }
        boolean nowEnabled = plugin.getBroadcastManager().toggle();
        sender.sendMessage(MessageUtil.parse(msg(nowEnabled ? "toggled-on" : "toggled-off")));
    }

    private void handleSend(CommandSender sender, String[] args) {
        if (!sender.hasPermission("serverbroadcast.admin")) {
            sender.sendMessage(MessageUtil.parse(msg("no-permission")));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(MessageUtil.parse(msg("usage-send")));
            return;
        }
        boolean found = plugin.getBroadcastManager().sendById(args[1]);
        if (!found) {
            sender.sendMessage(MessageUtil.parse(msg("unknown-id")));
        }
    }

    private void handleList(CommandSender sender) {
        List<String> ids = plugin.getBroadcastManager().getBroadcastIds();
        if (ids.isEmpty()) {
            sender.sendMessage(MessageUtil.parse("&7No broadcasts are currently configured/enabled."));
            return;
        }
        sender.sendMessage(MessageUtil.parse("&6Configured broadcasts: &f" + String.join("&7, &f", ids)));
    }

    private void sendHelp(CommandSender sender) {
        for (String line : plugin.getConfig().getStringList("messages.help")) {
            sender.sendMessage(MessageUtil.parse(line));
        }
    }

    private String msg(String key) {
        return plugin.getConfig().getString("messages." + key, "");
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                  @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String partial = args[0].toLowerCase(Locale.ROOT);
            return SUBCOMMANDS.stream()
                    .filter(s -> s.startsWith(partial))
                    .collect(Collectors.toList());
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("send")) {
            String partial = args[1].toLowerCase(Locale.ROOT);
            return plugin.getBroadcastManager().getBroadcastIds().stream()
                    .filter(id -> id.toLowerCase(Locale.ROOT).startsWith(partial))
                    .collect(Collectors.toList());
        }

        return Collections.emptyList();
    }
}
