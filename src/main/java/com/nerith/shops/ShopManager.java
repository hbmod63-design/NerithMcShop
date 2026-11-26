package com.nerith.shops;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.Map;

public final class ShopManager {

    public static final int EDITABLE_SLOTS = 27; // صف 1 (الدفع) + صف 2 (إضافي) + صف 3 (الشراء)

    private final NerithMcShops plugin;
    private final NamespacedKey key;
    private final File file;
    private final FileConfiguration data;

    public ShopManager(NerithMcShops plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "shop");
        if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        this.file = new File(plugin.getDataFolder(), "shops.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public static String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    public void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save shops.yml: " + e.getMessage());
        }
    }

    public boolean isShop(Entity entity) {
        return entity instanceof Villager
                && entity.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    public boolean isOwner(Player player, Entity shop) {
        String owner = data.getString(id(shop) + ".owner");
        return player.getUniqueId().toString().equals(owner) || player.isOp();
    }

    public Villager create(Player owner, Location loc, OfflinePlayer skin) {
        Villager villager = loc.getWorld().spawn(loc, Villager.class, v -> {
            v.setAI(false);
            v.setInvulnerable(true);
            v.setSilent(true);
            v.setPersistent(true);
            v.setRemoveWhenFarAway(false);
            v.setProfession(Villager.Profession.NONE);
            v.setCustomNameVisible(true);
            v.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
            v.setCustomName(color("&6Shop"));

            if (skin != null) {
                ItemStack head = new ItemStack(Material.PLAYER_HEAD);
                SkullMeta meta = (SkullMeta) head.getItemMeta();
                meta.setOwningPlayer(skin);
                head.setItemMeta(meta);
                v.getEquipment().setHelmet(head);
                v.getEquipment().setHelmetDropChance(0f);
            }
        });

        String id = villager.getUniqueId().toString();
        data.set(id + ".owner", owner.getUniqueId().toString());
        data.set(id + ".name", "&6Shop");
        save();
        return villager;
    }

    public String getName(Entity shop) {
        return data.getString(id(shop) + ".name", "&6Shop");
    }

    public void setName(Entity shop, String rawName) {
        data.set(id(shop) + ".name", rawName);
        shop.setCustomName(color(rawName));
        save();
    }

    public ItemStack[] getSlots(Entity shop) {
        ItemStack[] slots = new ItemStack[EDITABLE_SLOTS];
        for (int i = 0; i < EDITABLE_SLOTS; i++) {
            slots[i] = data.getItemStack(id(shop) + ".slots." + i);
        }
        return slots;
    }

    public void saveSlots(Entity shop, Inventory inv) {
        String base = id(shop) + ".slots";
        data.set(base, null);
        for (int i = 0; i < EDITABLE_SLOTS; i++) {
            ItemStack item = inv.getItem(i);
            if (item != null && !item.getType().isAir()) {
                data.set(base + "." + i, item.clone());
            }
        }
        save();
    }

    public void removeShop(Villager villager, Player to) {
        String id = villager.getUniqueId().toString();
        for (int i = 0; i < EDITABLE_SLOTS; i++) {
            ItemStack item = data.getItemStack(id + ".slots." + i);
            if (item == null) continue;
            if (to != null) {
                for (ItemStack leftover : to.getInventory().addItem(item).values()) {
                    to.getWorld().dropItemNaturally(to.getLocation(), leftover);
                }
            } else {
                villager.getWorld().dropItemNaturally(villager.getLocation(), item);
            }
        }
        data.set(id, null);
        save();
        villager.remove();
    }

    private String id(Entity shop) {
        return shop.getUniqueId().toString();
    }
}
