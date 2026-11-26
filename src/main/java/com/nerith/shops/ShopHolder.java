package com.nerith.shops;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

public final class ShopHolder implements InventoryHolder {

    private final UUID shopId;
    private final boolean setup;
    private Inventory inventory;

    public ShopHolder(UUID shopId, boolean setup) {
        this.shopId = shopId;
        this.setup = setup;
    }

    public UUID getShopId() {
        return shopId;
    }

    public boolean isSetup() {
        return setup;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }
}
