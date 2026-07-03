package com.serverbroadcasts;

import com.serverbroadcasts.command.ServerBroadcastCommand;
import com.serverbroadcasts.manager.BroadcastManager;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * ServerBroadcasts — a production-ready, configurable auto-broadcast plugin
 * for Paper 1.21.x servers.
 * <p>
 * On a configurable timer, rotates through a list of user-defined messages
 * (Discord reminders, vote reminders, store reminders, rules, tips, event
 * announcements, etc.), each of which supports legacy color codes, hex
 * colors, MiniMessage formatting, and — if installed — PlaceholderAPI
 * placeholders.
 * <p>
 * See {@code config.yml} for all configuration options and
 * {@link ServerBroadcastCommand} for the full command list.
 */
public final class ServerBroadcasts extends JavaPlugin {

    private BroadcastManager broadcastManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        broadcastManager = new BroadcastManager(this);
        broadcastManager.reload();

        ServerBroadcastCommand executor = new ServerBroadcastCommand(this);
        PluginCommand command = getCommand("serverbroadcast");
        if (command != null) {
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        } else {
            getLogger().severe("Failed to register the /serverbroadcast command — check plugin.yml.");
        }

        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            getLogger().info("PlaceholderAPI detected — %placeholder% support is enabled.");
        }

        getLogger().info("ServerBroadcasts enabled. Broadcasting every "
                + getConfig().getInt("settings.interval-seconds", 300) + " second(s).");
    }

    @Override
    public void onDisable() {
        if (broadcastManager != null) {
            broadcastManager.cancel();
        }
        getLogger().info("ServerBroadcasts disabled.");
    }

    /** @return the manager responsible for scheduling and sending broadcasts */
    public BroadcastManager getBroadcastManager() {
        return broadcastManager;
    }
}
