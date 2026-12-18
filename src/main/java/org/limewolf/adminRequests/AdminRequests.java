package org.limewolf.adminRequests;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class AdminRequests extends JavaPlugin implements Listener {
    // Plugin startup logic
    @Override
    public void onEnable() {
        Bukkit.getConsoleSender().sendMessage("Started NeedAdmin Plugin (Revamped)");

        getCommand("needadmin").setExecutor(new Commands());

        // Tab completer
        getCommand("needadmin").setTabCompleter((sender, command, alias, args) -> {
            String[] results = {"request", "queue", "cancel", "clearAll"};
            List<String> out = new ArrayList<String>();

            // Complete first argument
            if (args.length == 1)
                for (String result : results)
                    if (result.toLowerCase().startsWith(args[0].toLowerCase()))
                        out.add(result);

            // Op cancel for other players
            if (args.length == 2 && args[1].equals("cancel") && sender.isOp())
                for (Player p : Bukkit.getOnlinePlayers()) {
                    out.add(p.getName());
                }

            return out;
        });
    }

    // Cancel player request on leave
    @EventHandler
    private void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Commands.cancelRequest(player);
    }
}
