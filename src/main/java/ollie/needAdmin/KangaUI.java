package ollie.needAdmin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class KangaUI implements Listener {
    static final Map<UUID, UUID> responseMap = new HashMap<UUID, UUID>();
    static final Map<UUID, BlockSnapshot> originalBlockMap = new HashMap<>();
    private Plugin plugin;

    public KangaUI(Plugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        ItemStack clickedItem = e.getCurrentItem();

        if (clickedItem == null || !clickedItem.hasItemMeta())
            return;

        ItemMeta itemMeta = clickedItem.getItemMeta();
        String helpPlayerName = ChatColor.stripColor(itemMeta.getDisplayName());

        if (e.getView().getTitle().equals("NeedKanga")) {
            Player target = Bukkit.getPlayer(helpPlayerName);

            if (target == null) {
                player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] Player is offline");
            }

            else if (e.isShiftClick()) {
                e.setCancelled(true);
                removeRequest(e, player, target);
                return;
            }

            else if (e.isRightClick()) {
                e.setCancelled(true);
                openMessager(player, target);
                return;
            }

            switch (clickedItem.getType()){

                case PLAYER_HEAD:
                    if (player == target) {
                        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] Can't help self");
                        e.setCancelled(true);
                        return;
                    }

                    player.teleport(target);

                    player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] Now helping " + helpPlayerName);
                    target.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] You are being helped by " + player.getName());

                    target.getPersistentDataContainer().set(new NamespacedKey("kangarequest", "colour"), PersistentDataType.STRING, ChatColor.GREEN.name());

                    BukkitScheduler scheduler = Bukkit.getScheduler();

                    scheduler.runTaskLater(plugin, () -> removeRequest(e, player, target), 400);
                    break;
            }

        }
    }

    private void openMessager(Player player, Player target) {
        Block block = player.getLocation().add(0, 4, 0).getBlock();

        BlockSnapshot blockSnapshot = new BlockSnapshot(block.getType(), block.getBlockData());
        originalBlockMap.put(player.getUniqueId(), blockSnapshot);


        block.setType(Material.OAK_SIGN);

        Bukkit.getScheduler().runTask(plugin, () -> {
            Sign sign = (Sign) block.getState();
            sign.setEditable(true);
            sign.update(true);

            responseMap.put(player.getUniqueId(), target.getUniqueId());
            player.openSign(sign);
        });
    }

    private void removeRequest(InventoryClickEvent e, Player player, Player helpPlayer) {
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] You have removed the request from: " + helpPlayer.getName());

        if (ChatColor.valueOf(helpPlayer.getPersistentDataContainer().get(new NamespacedKey("kangarequest", "colour"), PersistentDataType.STRING).toUpperCase()) != ChatColor.GREEN)
            helpPlayer.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] Your request has been denied by Kangawooo");

        KangaCommand.KangaData.removeValues(helpPlayer);

        if (e.getCurrentItem() != null)
            e.getClickedInventory().setItem(e.getSlot(), null);
    }
}
