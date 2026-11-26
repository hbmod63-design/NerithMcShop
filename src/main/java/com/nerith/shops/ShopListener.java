package com.nerith.shops;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.EquipmentSlot;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ShopListener implements Listener {

    private static final int NAME_TAG_SLOT = 49;
    private static final int RESULT_START = 18;
    private static final int RESULT_END = 26; // inclusive
    private static final int COST_END = 17;   // inclusive (الصف الأول والثاني)

    private final NerithMcShops plugin;
    private final ShopManager shops;
    private final Map<UUID, UUID> renaming = new ConcurrentHashMap<>();

    public ShopListener(NerithMcShops plugin, ShopManager shops) {
        this.plugin = plugin;
        this.shops = shops;
    }

    @EventHandler
    public void onInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;

        Entity clicked = event.getRightClicked();
        if (!shops.isShop(clicked)) return;

        event.setCancelled(true);
        Player player = event.getPlayer();

        boolean setup = player.isSneaking() && shops.isOwner(player, clicked);
        open(player, clicked, setup);
    }

    private void open(Player player, Entity shop, boolean setup) {
        String name = ShopManager.color(shops.getName(shop));
        ShopHolder holder = new ShopHolder(shop.getUniqueId(), setup);
        Inventory inv = Bukkit.createInventory(holder, 54, setup ? "§8إعداد: " + name : name);
        holder.setInventory(inv);

        ItemStack filler = named(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 27; i < 54; i++) {
            inv.setItem(i, filler);
        }

        ItemStack[] slots = shops.getSlots(shop);
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] != null) inv.setItem(i, slots[i]);
        }

        if (setup) {
            inv.setItem(NAME_TAG_SLOT, named(Material.NAME_TAG, "§eتغيير اسم الشوب"));
        }

        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof ShopHolder holder)) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;

        Entity shop = findShop(holder.getShopId());
        if (shop == null) {
            event.setCancelled(true);
            player.closeInventory();
            return;
        }

        int raw = event.getRawSlot();
        boolean inTop = raw >= 0 && raw < 54;

        if (holder.isSetup()) {
            if (!inTop) {
                if (event.isShiftClick()) event.setCancelled(true);
                return;
            }
            if (raw >= ShopManager.EDITABLE_SLOTS) {
                event.setCancelled(true);
                if (raw == NAME_TAG_SLOT) startRename(player, shop);
            }
            return;
        }

        // وضع الشراء: ممنوع تحريك أي شيء
        event.setCancelled(true);
        if (inTop && raw >= RESULT_START && raw <= RESULT_END) {
            ItemStack wanted = event.getCurrentItem();
            if (wanted != null && !wanted.getType().isAir()) {
                buy(player, shop, wanted);
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getInventory().getHolder() instanceof ShopHolder holder)) return;

        if (!holder.isSetup()) {
            event.setCancelled(true);
            return;
        }
        for (int raw : event.getRawSlots()) {
            if (raw < 54 && raw >= ShopManager.EDITABLE_SLOTS) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof ShopHolder holder)) return;
        if (!holder.isSetup()) return;

        Entity shop = findShop(holder.getShopId());
        if (shop != null) {
            shops.saveSlots(shop, event.getInventory());
        }
    }

    private void startRename(Player player, Entity shop) {
        renaming.put(player.getUniqueId(), shop.getUniqueId());
        player.closeInventory();
        player.sendMessage("§eاكتب اسم الشوب في الشات الآن (يدعم الألوان مثل &d&lElytra). اكتب cancel للإلغاء.");
    }

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        UUID shopId = renaming.remove(event.getPlayer().getUniqueId());
        if (shopId == null) return;

        event.setCancelled(true);
        String text = PlainTextComponentSerializer.plainText()
                .serialize(event.message()).trim();
        Player player = event.getPlayer();

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (text.equalsIgnoreCase("cancel")) {
                player.sendMessage("§cتم إلغاء تغيير الاسم");
                return;
            }
            Entity shop = Bukkit.getEntity(shopId);
            if (shop == null || !shops.isShop(shop)) {
                player.sendMessage("§cالشوب لم يعد موجوداً");
                return;
            }
            String name = text.length() > 32 ? text.substring(0, 32) : text;
            shops.setName(shop, name);
            player.sendMessage("§aتم تغيير اسم الشوب إلى: " + ShopManager.color(name));
        });
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (shops.isShop(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        if (!shops.isShop(event.getEntity())) return;
        event.getDrops().clear();
        shops.removeShop((Villager) event.getEntity(), null);
    }

    private void buy(Player player, Entity shop, ItemStack wanted) {
        ItemStack[] slots = shops.getSlots(shop);
        java.util.List<ItemStack> cost = new java.util.ArrayList<>();
        for (int i = 0; i <= COST_END; i++) {
            if (slots[i] != null) cost.add(slots[i]);
        }

        if (cost.isEmpty()) {
            player.sendMessage("§cهذا الشوب لم يتم إعداد السعر له بعد");
            return;
        }

        ItemStack[] backup = player.getInventory().getContents();
        for (ItemStack price : cost) {
            if (!player.getInventory().removeItem(price.clone()).isEmpty()) {
                player.getInventory().setContents(backup);
                player.sendMessage("§cما عندك الأغراض المطلوبة للشراء");
                return;
            }
        }

        for (ItemStack leftover : player.getInventory().addItem(wanted.clone()).values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), leftover);
        }
        player.sendMessage("§aتم الشراء بنجاح");
    }

    private Entity findShop(UUID id) {
        Entity entity = Bukkit.getEntity(id);
        return shops.isShop(entity) ? entity : null;
    }

    private ItemStack named(Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        item.setItemMeta(meta);
        return item;
    }
}
