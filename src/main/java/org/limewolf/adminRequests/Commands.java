package org.limewolf.adminRequests;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;

public class Commands implements CommandExecutor {
    static String feedbackHeader = ChatColor.GRAY + "" + ChatColor.ITALIC + "[NeedAdmin] ";
    private final String[] instructionTooltips = {ChatColor.AQUA + "Left Click: Teleport", ChatColor.AQUA + "Right Click: Cancel"};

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
                    if (sender.isOp() && args[1] != null) {
                        Player targetPlayer = Bukkit.getPlayer(args[1]);
                        cancelRequest(targetPlayer);
                    } else
                        cancelRequest(sender);
                    break;
                case "cancelAll":
                    if (sender.isOp()) cancelAllRequests(sender);
                case "queue":
                    if (sender.isOp()) openRequestQueue(sender);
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
        senderPlayer.getPersistentDataContainer().set(new NamespacedKey("request", "message"), PersistentDataType.STRING, message);
        senderPlayer.getPersistentDataContainer().set(new NamespacedKey("request", "is_waiting"), PersistentDataType.BOOLEAN, true);

        senderPlayer.sendMessage("Request sent! An admin with be with you soon\n "+ ChatColor.ITALIC + "\"" + message + "\"");
        sendToAdmins(feedbackHeader + senderPlayer.getName() + " has made a request");
    }

    // Cancel a request
    public static void cancelRequest(Player player) {
        Boolean isWaiting = player.getPersistentDataContainer().get(new NamespacedKey("request", "is_waiting"), PersistentDataType.BOOLEAN);

        if (isWaiting) {
            player.getPersistentDataContainer().set(new NamespacedKey("request", "is_waiting"), PersistentDataType.BOOLEAN, false);
            player.sendMessage("[Needadmin] Your request has been cancelled");
            Bukkit.getConsoleSender().sendMessage("Cancelled request for " + player.getName());
        }
    }

    // Cancel all requests
    public static void cancelAllRequests(Player sender) {
        int requestCount = getRequests().size();
        for (Player player : Bukkit.getOnlinePlayers())
            cancelRequest(player);

        if (requestCount > 0)
            sendToAdmins(feedbackHeader + "Cancelled requests for " + requestCount + " players");
        else
            sender.sendMessage(ChatColor.RED + "Queue is empty");
    }

    // Get count of current requests
    public static List<Player> getRequests() {
        List<Player> playerList = new ArrayList<Player>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            boolean isWaiting = player.getPersistentDataContainer().get(new NamespacedKey("request", "is_waiting"), PersistentDataType.BOOLEAN);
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
    public void openRequestQueue(Player sender) {
        List<Player> requestList = getRequests();
        int requestCount = requestList.size();
        if (requestCount > 0) {
            sender.sendMessage(ChatColor.RED + "Queue is empty");
            return;
        }

        // Create inventory
        Inventory queueInventory = Bukkit.createInventory(sender, 36); // Potential error: More requests than max inventory capacity (multipage fix)

        for (int i = 0; i < requestCount; i++) {
            Player player = requestList.get(i);

            // Create Player skull
            ItemStack playerIconStack = new ItemStack(Material.PLAYER_HEAD);
            ItemMeta playerIconMeta = playerIconStack.getItemMeta();
            SkullMeta playerIconSkullMeta = (SkullMeta) playerIconMeta;
            playerIconSkullMeta.setOwningPlayer(player);

            // Get request message
            String message = sender.getPersistentDataContainer().get(new NamespacedKey("request", "message"), PersistentDataType.STRING);

            // Create Item
            playerIconMeta.setDisplayName(player.getName()); // change colour later
            playerIconMeta.setLore(List.of(message, "", instructionTooltips[0], instructionTooltips[1]));
            playerIconStack.setItemMeta(playerIconMeta);

            // Add to inventory items
            queueInventory.setItem(i, playerIconStack);
        }

        sender.openInventory(queueInventory);
    }
}
