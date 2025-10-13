package Admin.AdminSystem;

import net.md_5.bungee.api.ChatColor;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import org.bukkit.inventory.Inventory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class KangaCommand implements CommandExecutor {
    private final String[] helpLore = {"left:accept", "right:reply", "shift:delete"};

    public static final UUID kangaUUID = UUID.fromString("a9933aa8-96d0-4a5a-9907-517f16d8cb76");

    public static class KangaData {
        public static void removeValues(Player player) {
            player.getPersistentDataContainer().remove(new NamespacedKey("kangarequest", "message"));
            player.getPersistentDataContainer().remove(new NamespacedKey("kangarequest", "colour"));

        }

        public static boolean clearRequests() {
            boolean isEmpty = true;

            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getPersistentDataContainer().has(new NamespacedKey("kangarequest", "colour"))) {
                    if (ChatColor.valueOf(player.getPersistentDataContainer().get(new NamespacedKey("kangarequest", "colour"), PersistentDataType.STRING).toUpperCase()) == ChatColor.RED)
                        player.sendMessage(ChatColor.GOLD + "" + ChatColor.ITALIC + "[NEEDKANGA] Your request has been denied by Kanga");
                    isEmpty = false;
                    removeValues(player);
                }
            }

            return isEmpty;
        }
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        if (commandSender instanceof Player) {
            Player commandPlayer = (Player) commandSender;

            if (strings.length == 0) {
                viewQueue(commandPlayer);
                return true;
            }

            switch (strings[0]) {
                case "request":
                    requestKanga(commandPlayer, strings);
                    break;
                case "cancel":
                    cancelRequest(commandPlayer);
                    break;
                case "help":
                    helpMessage(commandPlayer);
                    break;
                case "clear":
                    clearRequestsCommand(commandPlayer);
                    break;
                default:
                    viewQueue(commandPlayer);
            }
        }

        return true;
    }

    private void requestKanga(Player commandPlayer, String[] strings) {
        if (!commandPlayer.isOp())
            return;
        Player kanga = Bukkit.getPlayer(kangaUUID);
        if (kanga == null || !kanga.isOnline()) {
            commandPlayer.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] Kanga isn't online");
            return;
        }
        String message = "";

        for (int i = 1; i < strings.length; i++)
            message += strings[i] + " ";

        if (message.length() > 50)
            message = message.substring(0, 46);

        message = ChatColor.AQUA + message;

        commandPlayer.getPersistentDataContainer().set(new NamespacedKey("kangarequest", "message"), PersistentDataType.STRING, message);
        commandPlayer.getPersistentDataContainer().set(new NamespacedKey("kangarequest", "colour"), PersistentDataType.STRING, ChatColor.RED.getName());

        commandPlayer.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] Your request has been sent");
        kanga.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] " + commandPlayer.getName() + " has sent a request for help");
        kanga.sendTitle(ChatColor.GOLD + commandPlayer.getName(), ChatColor.WHITE + "has sent a request for help", 10, 20, 10);

    }

    private void clearRequestsCommand(Player commandPlayer) {
        if (!commandPlayer.getUniqueId().equals(kangaUUID)) {
            commandPlayer.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] Only Kanga is able to use this command");
            return;
        }

        if (KangaData.clearRequests())
            commandPlayer.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] Queue is empty");
        else
            commandPlayer.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] All requests have been cleared");

    }

    private void cancelRequest(Player commandPlayer) {
        if (!commandPlayer.isOp())
            return;

        Player kanga = Bukkit.getPlayer(kangaUUID);
        if (kanga == null || !kanga.isOnline()) {
            commandPlayer.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] Kanga isn't online");
            return;
        }
        if (!commandPlayer.getPersistentDataContainer().has(new NamespacedKey("kangarequest", "colour"))) {
            commandPlayer.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] You have no requests sent");
            return;
        }


        KangaData.removeValues(commandPlayer);
        commandPlayer.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] Your request has been cancelled");

        kanga.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] " + commandPlayer.getName() + " has cancelled their request for help");
    }

    private void helpMessage(Player commandPlayer) {
        if (!commandPlayer.isOp())
            return;
        commandPlayer.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] Commands (For Admins): " +
                "\n - request <message> -> sends a message to Kanga " +
                "\n - cancel -> cancels request sent " +
                "\n - queue -> allows Kanga to see all requests sent" +
                "\nIn Queue Inventory (for Kanga): " +
                "\n - left click -> accepts request and teleports to request sender" +
                "\n - right click -> replies to request" +
                "\n - shift + right click -> deletes request");
    }

    private void viewQueue(Player commandPlayer) {
        if (!commandPlayer.getUniqueId().equals(kangaUUID)) {
            commandPlayer.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] Only Kanga is able to use this command");
            return;
        }

        Inventory kangaUI = Bukkit.createInventory(commandPlayer, 54, "NeedKanga");

        int index = 0;
        boolean isEmpty = true;

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getPersistentDataContainer().has(new NamespacedKey("kangarequest", "colour"))) {
                ItemStack playerIcon = new ItemStack(Material.PLAYER_HEAD);
                ItemMeta playerMeta = playerIcon.getItemMeta();

                SkullMeta skullMeta = (SkullMeta) playerMeta;
                skullMeta.setOwningPlayer(player);
                playerIcon.setItemMeta(skullMeta);

                playerMeta.setDisplayName(ChatColor.valueOf(player.getPersistentDataContainer().get(new NamespacedKey("kangarequest", "colour"), PersistentDataType.STRING).toUpperCase()) + player.getName());

                Optional.ofNullable(
                        player.getPersistentDataContainer().get(
                                new NamespacedKey("kangarequest", "message"),
                                PersistentDataType.STRING
                        )
                ).ifPresent(msg -> {
                    playerMeta.setLore(List.of(
                            ChatColor.AQUA + msg,
                            "",
                            ChatColor.GOLD + "" + ChatColor.BOLD + helpLore[0],
                            ChatColor.GOLD + "" + ChatColor.BOLD + helpLore[1],
                            ChatColor.GOLD + "" + ChatColor.BOLD + helpLore[2]
                    ));
                });


                playerIcon.setItemMeta(playerMeta);

                kangaUI.setItem(index, playerIcon);
                index++;
                isEmpty = false;
            }
        }
        if (isEmpty) {
            commandPlayer.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] Queue is empty");
            return;
        }

        commandPlayer.openInventory(kangaUI);
    }
}
