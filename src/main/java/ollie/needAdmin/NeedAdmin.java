package ollie.needAdmin;

import org.bukkit.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.event.player.PlayerQuitEvent;

import org.bukkit.event.Listener;

import java.util.ArrayList;
import java.util.List;

public final class NeedAdmin extends JavaPlugin implements Listener {
    @Override
    public void onEnable() {
        Bukkit.getScheduler().runTask(this, () -> {
            getCommand("needadmin").setExecutor(new AdminCommand());
            getCommand("needadmin").setTabCompleter((sender, command, alias, args) -> {
                String[] results = {"request", "queue", "cancel", "help", "clear"};
                List<String> out = new ArrayList<String>();

                if (args.length == 1)
                    for (String result : results)
                        if (result.toLowerCase().startsWith(args[0].toLowerCase()))
                            out.add(result);
                return out;
            });

            getCommand("needkanga").setExecutor(new KangaCommand());
            getCommand("needkanga").setTabCompleter((sender, command, alias, args) -> {
                String[] results = {"request", "queue", "cancel", "help", "clear"};
                List<String> out = new ArrayList<String>();

                if (args.length == 1)
                    for (String result : results)
                        if (result.toLowerCase().startsWith(args[0].toLowerCase()))
                            out.add(result);
                return out;
            });

            AdminCommand.AdminData.clearRequests();
            KangaCommand.KangaData.clearRequests();
        });

        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getPluginManager().registerEvents(new AdminUI(this), this);
        Bukkit.getPluginManager().registerEvents(new KangaUI(this), this);
    }

    @EventHandler
    private void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (player.getPersistentDataContainer().has(new NamespacedKey("request", "colour")))
            AdminCommand.AdminData.removeValues(player);
        if (player.getPersistentDataContainer().has(new NamespacedKey("kangarequest", "colour")))
            KangaCommand.KangaData.removeValues(player);
    }

    @EventHandler
    public void onSignChange(SignChangeEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();


        if (block.getLocation().getBlockY() - player.getLocation().getBlockY() == 4) { // need kanga

            String[] lines = event.getLines();
            Bukkit.getPlayer(KangaUI.responseMap.get(player.getUniqueId())).sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "[NEEDKANGA] %s: ".formatted(player.getName()) + String.join(" ", lines));

            BlockSnapshot originalBlockSnapshot = KangaUI.originalBlockMap.get(player.getUniqueId());

            block.setType(originalBlockSnapshot.type());
            block.setBlockData(originalBlockSnapshot.data());

            KangaUI.responseMap.remove(player.getUniqueId());
            KangaUI.originalBlockMap.remove(player.getUniqueId());
        }
        else if (block.getLocation().getBlockY() - player.getLocation().getBlockY() == 3) { // need admin
            String[] lines = event.getLines();
            Bukkit.getPlayer(AdminUI.responseMap.get(player.getUniqueId())).sendMessage(ChatColor.RED + "" + ChatColor.BOLD + "[NEEDADMIN] %s: ".formatted(player.getName()) + String.join(" ", lines));


            BlockSnapshot originalBlockSnapshot = AdminUI.originalBlockMap.get(player.getUniqueId());

            block.setType(originalBlockSnapshot.type());
            block.setBlockData(originalBlockSnapshot.data());

            AdminUI.responseMap.remove(player.getUniqueId());
            AdminUI.originalBlockMap.remove(player.getUniqueId());
        }
    }
}
