package org.limewolf.adminRequests;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class AdminRequests extends JavaPlugin implements Listener {
    // Plugin startup logic
    @Override
    public void onEnable() {
        Bukkit.getConsoleSender().sendMessage("Started NeedAdmin Plugin (Revamped)");
        PluginCommand needAdminCommand = getCommand("needadmin");

        if (needAdminCommand != null) {
            // Set Executor Object
            getCommand("needadmin").setExecutor(new Commands(this));

            // Tab completer
            getCommand("needadmin").setTabCompleter((sender, command, alias, args) -> {
                String[] results = {"request", "queue", "cancel", "cancelAll"};
                List<String> out = new ArrayList<String>();

                // Complete first argument
                if (args.length == 1)
                    for (String result : results)
                        if (result.toLowerCase().startsWith(args[0].toLowerCase()))
                            out.add(result);

                // Op cancel for other players
                if (args.length == 2 && args[0].equals("cancel") && sender.isOp())
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        Boolean isWaiting = p.getPersistentDataContainer().get(Commands.isWaitingNamespacedKey, PersistentDataType.BOOLEAN);
                        if (isWaiting)
                            out.add(p.getName());
                    }

                return out;
            });

            Bukkit.getPluginManager().registerEvents(this, this);
        }
    }

    // Cancel player request on leave
    @EventHandler
    private void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Commands.cancelRequest(player);
    }

    @EventHandler
    private void onInventoryClose(InventoryCloseEvent e) {
        Inventory topInventory = e.getView().getTopInventory();
        if (topInventory.getHolder() instanceof RequestInventoryHolder requestInventoryHolder) {
            Player sender = (Player) e.getPlayer();
            Commands.operatorsViewingQueueList.remove(sender);
        }
    }

    @EventHandler
    private void onInventoryClick(InventoryClickEvent e) {
        Inventory topInventory = e.getView().getTopInventory();
        if (topInventory.getHolder() instanceof RequestInventoryHolder requestInventoryHolder) {
            e.setCancelled(true);
            int slotIndex = e.getSlot();
            Player sender = (Player) e.getWhoClicked();
            Player clickedPlayer = requestInventoryHolder.slotIndexToPlayerMap.get(slotIndex);

            if (clickedPlayer == null) {
                return;
            }

            switch (e.getClick()) {
                case ClickType.LEFT:
                    sender.teleport(clickedPlayer);
                    topInventory.close();
                    sender.sendMessage("[NEEDADMIN] Teleported to " + clickedPlayer.getName());
                    clickedPlayer.sendMessage(ChatColor.GREEN + "[NEEDADMIN] You are now being helped by: " + sender.getName());
                    clickedPlayer.getPersistentDataContainer().set(Commands.timeoutNamespacedKey, PersistentDataType.INTEGER, 20); // will need to change to custom logic when command to change exists
                    clickedPlayer.getPersistentDataContainer().set(Commands.acceptedByNamespacedKey, PersistentDataType.STRING, sender.getName());
                    break;
                case ClickType.RIGHT:
                    Commands.cancelRequest(clickedPlayer);
                    topInventory.close();
                    Commands.openRequestQueue(sender);

                    sender.sendMessage("[NEEDADMIN] Cancelled request for " + clickedPlayer.getName());
                    break;
            }
        }
    }
}
