package org.limewolf.adminRequests;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;

public class Commands implements CommandExecutor {
    // String styles
    private static String feedbackHeader = ChatColor.GRAY + "" + ChatColor.ITALIC + "[NeedAdmin] ";

    // List of admins currently with queue open
    public final static List<Player> operatorsViewingQueueList = new ArrayList<Player>();

    // Message string
    public static NamespacedKey messageNamespacedKey = new NamespacedKey("request", "message");
    // Has a request
    public static NamespacedKey isWaitingNamespacedKey = new NamespacedKey("request", "is_waiting");
    // Time until auto cancel after accepted
    public static NamespacedKey timeoutNamespacedKey = new NamespacedKey("request", "timeout");
    // Admin name who helped
    public static NamespacedKey acceptedByNamespacedKey = new NamespacedKey("request", "helped_by");

    public Commands(JavaPlugin plugin) {
        BukkitRunnable requestTimeoutRunnable = new BukkitRunnable() {
            @Override
            public void run() { // Request timeout runnable responsible for the auto cancel after a request is answered
                for (Player player : Bukkit.getOnlinePlayers()) {
                    Integer remainingTime = player.getPersistentDataContainer().get(timeoutNamespacedKey, PersistentDataType.INTEGER);

                    if (remainingTime == null || remainingTime == -1)
                        continue;

                    if (remainingTime > 1) { // Decrement timer
                        player.getPersistentDataContainer().set(timeoutNamespacedKey, PersistentDataType.INTEGER, remainingTime - 1);
                    }
                    else { // If timer finishes, cancel request & update player timer attribute
                        cancelRequest(player);
                        player.getPersistentDataContainer().set(timeoutNamespacedKey, PersistentDataType.INTEGER, -1);
                    }
                }

                boolean isQueueEmpty = getWaitingPlayers().isEmpty();

                // Refresh queue UI for admins
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (operatorsViewingQueueList.contains(player))
                        if (isQueueEmpty)
                            player.closeInventory();
                        else
                            openRequestQueue(player);
                }
            }
        };
        requestTimeoutRunnable.runTaskTimer(plugin, 0, 20);
    }

    @Override
    public boolean onCommand(@NonNull CommandSender commandSender, @NonNull Command command, @NonNull String label, String @NonNull [] args) {
        if (commandSender instanceof Player sender) {
            // No arguments -> (default commands)
            if (args.length == 0) {
                if (sender.isOp()) {
                    openRequestQueue(sender);
                } else {
                    requestAdmin(sender, args);
                }
                return true;
            }

            // Arguments present
            switch (args[0]) {
                case "request":
                    requestAdmin(sender, args);
                    break;

                case "cancel":
                    // Op cancel for other players
                    if (sender.isOp() && args.length > 1) {
                        Player targetPlayer = Bukkit.getPlayer(args[1]);
                        if (targetPlayer != null)
                            if (cancelRequest(targetPlayer))
                                sender.sendMessage("[NEEDADMIN] Cancelled request for " + targetPlayer.getName());
                            else
                                sender.sendMessage("[NEEDADMIN] No request found");

                    } else
                        // players cancel their own request
                        cancelRequest(sender);
                    break;

                case "cancelAll":
                    if (sender.isOp()) cancelAllRequests(sender);
                    break;

                case "queue":
                    if (sender.isOp()) openRequestQueue(sender);
                    break;

                case "setAcceptedTimeout":
                    // need to implement a system where users can change the timeout after a request has been accepted
                    break;
            }
        }
        return true;
    }

    // Player has made a request:
    public static void requestAdmin(Player senderPlayer, String[] commandArguments)
    {
        // Rebuild message
        StringBuilder sbMessage = new StringBuilder();
        for (int i = 1; i < commandArguments.length; i++)
            sbMessage.append(commandArguments[i]).append(" ");

        String message = sbMessage.toString();

        // Limit character count at 50
        if (message.length() > 50) { message = message.substring(0, 50); }

        // Update player request data (message & isWaiting)
        senderPlayer.getPersistentDataContainer().set(messageNamespacedKey, PersistentDataType.STRING, message);
        senderPlayer.getPersistentDataContainer().set(isWaitingNamespacedKey, PersistentDataType.BOOLEAN, true);

        senderPlayer.sendMessage("Request sent! An admin with be with you soon\n "+ ChatColor.ITALIC + "\"" + message.strip() + "\"");
        sendToAdmins(feedbackHeader + senderPlayer.getName() + " has made a request");
    }

    // Cancel a request
    public static boolean cancelRequest(Player player) {
        Boolean isWaiting = player.getPersistentDataContainer().get(isWaitingNamespacedKey, PersistentDataType.BOOLEAN);

        if (isWaiting) {
            player.getPersistentDataContainer().set(timeoutNamespacedKey, PersistentDataType.INTEGER, -1);
            player.getPersistentDataContainer().set(isWaitingNamespacedKey, PersistentDataType.BOOLEAN, false);
            player.sendMessage("[Needadmin] Your request has been cancelled");
            Bukkit.getConsoleSender().sendMessage("Cancelled request for " + player.getName());
            return true;
        }
        return false;
    }

    // Cancel all requests
    public static void cancelAllRequests(Player sender) {
        int requestCount = getWaitingPlayers().size();
        for (Player player : Bukkit.getOnlinePlayers())
            cancelRequest(player);

        if (requestCount > 0)
            sendToAdmins(feedbackHeader + "Cancelled requests for " + requestCount + " players");
        else
            sender.sendMessage(ChatColor.RED + "Queue is empty");
    }

    // Get count of current requests
    public static List<Player> getWaitingPlayers() {
        List<Player> playerList = new ArrayList<Player>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            boolean isWaiting = player.getPersistentDataContainer().get(isWaitingNamespacedKey, PersistentDataType.BOOLEAN);
            if (isWaiting)
                playerList.add(player);
        }
        return playerList;
    }

    // Send Chat message to all operators
    public static void sendToAdmins(String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.isOp()) { player.sendMessage(message); } }
    }

    // Open request queue in inventory
    public static void openRequestQueue(Player sender) {
        // Gets both requests and number of requests
        List<Player> requestList = getWaitingPlayers();
        int requestCount = requestList.size();

        // Send if no current requests
        if (requestCount == 0) {
            sender.sendMessage(ChatColor.RED + "Queue is empty");
            return;
        }

        // Create inventory
        RequestInventoryHolder requestInventoryHolder = new RequestInventoryHolder(36, "NeedAdmin"); // Potential error: More requests than max inventory capacity (multipage fix)

        for (int i = 0; i < requestCount; i++) {
            Player player = requestList.get(i);
            requestInventoryHolder.slotIndexToPlayerMap.put(i, player);

            // Create Player skull
            ItemStack playerIconStack = new ItemStack(Material.PLAYER_HEAD); // Stack of type playerHead
            ItemMeta playerIconMeta = playerIconStack.getItemMeta(); // Get data of new player skull item
            SkullMeta playerIconSkullMeta = (SkullMeta) playerIconMeta; // Convert to skull meta type
            playerIconSkullMeta.setOwningPlayer(player); // Apply current player to skull data

            // Get request message + format
            String message =  ChatColor.WHITE + "\"" + player.getPersistentDataContainer().get(messageNamespacedKey, PersistentDataType.STRING).strip() + "\"";

            // Get timeout data for requests as well as who accepted the request
            Integer remainingTime = player.getPersistentDataContainer().get(timeoutNamespacedKey, PersistentDataType.INTEGER);
            String nameOfAcceptedAdmin = player.getPersistentDataContainer().get(acceptedByNamespacedKey, PersistentDataType.STRING);

            // Sets Item Name
            playerIconMeta.setDisplayName(ChatColor.YELLOW + player.getName());

            // Sets request item's lore (dependent on if accepted or not)
            if (remainingTime != null && nameOfAcceptedAdmin != null && remainingTime > 0)
                playerIconMeta.setLore(List.of(
                        message,
                        "",
                        ChatColor.AQUA + "Left Click: Teleport",
                        ChatColor.AQUA + "Right Click: Cancel",
                        "",
                        ChatColor.GREEN + "Request accepted by " + nameOfAcceptedAdmin,
                        ChatColor.GREEN + "Auto cancels in " + remainingTime + "s"
                ));
            else {
                playerIconMeta.setLore(List.of(message,
                        "",
                        ChatColor.AQUA + "Left Click: Teleport",
                        ChatColor.AQUA + "Right Click: Cancel"));
            }

            playerIconStack.setItemMeta(playerIconMeta);

            // Add to inventory items
            requestInventoryHolder.getInventory().setItem(i, playerIconStack);
        }

        sender.openInventory(requestInventoryHolder.getInventory());
        operatorsViewingQueueList.add(sender);
    }
}
