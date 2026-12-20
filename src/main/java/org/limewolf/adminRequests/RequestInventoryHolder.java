package org.limewolf.adminRequests;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;

// Inventory Holder class for the request queue inventory UI
public class RequestInventoryHolder implements InventoryHolder {
    public final HashMap<Integer, Player> slotIndexToPlayerMap = new HashMap<>();
    private final Inventory inventory;

    public RequestInventoryHolder(int size, String title) {
        this.inventory = Bukkit.createInventory(this, size, title);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}