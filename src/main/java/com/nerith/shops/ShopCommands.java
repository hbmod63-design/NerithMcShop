package com.nerith.shops;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.util.RayTraceResult;

public final class ShopCommands implements CommandExecutor {

    private final NerithMcShops plugin;
    private final ShopManager shops;

    public ShopCommands(NerithMcShops plugin, ShopManager shops) {
        this.plugin = plugin;
        this.shops = shops;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("هذا الأمر للاعبين فقط");
            return true;
        }

        if (args.length == 0 || !args[0].equalsIgnoreCase("shop")) {
            player.sendMessage(command.getName().equalsIgnoreCase("create")
                    ? "§cالاستخدام: /create shop [اسم_اللاعب]"
                    : "§cالاستخدام: /delete shop");
            return true;
        }

        if (command.getName().equalsIgnoreCase("create")) {
            createShop(player, args);
        } else {
            deleteShop(player);
        }
        return true;
    }

    private void createShop(Player player, String[] args) {
        OfflinePlayer skin = null;
        if (args.length >= 2) {
            OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(args[1]);
            if (cached != null && cached.hasPlayedBefore()) {
                skin = cached;
            }
        }

        Location loc = player.getLocation().add(player.getLocation().getDirection().multiply(2));
        loc.setYaw(player.getLocation().getYaw() + 180f);
        shops.create(player, loc, skin);

        if (skin != null) {
            player.sendMessage("§aتم إنشاء الشوب بسكن §e" + skin.getName());
        } else {
            player.sendMessage("§aتم إنشاء الشوب");
        }
    }

    private void deleteShop(Player player) {
        RayTraceResult hit = player.getWorld().rayTraceEntities(
                player.getEyeLocation(),
                player.getEyeLocation().getDirection(),
                6,
                shops::isShop
        );

        if (hit == null || hit.getHitEntity() == null) {
            player.sendMessage("§cانظر إلى الشوب الذي تريد حذفه");
            return;
        }

        Entity target = hit.getHitEntity();
        if (!shops.isOwner(player, target)) {
            player.sendMessage("§cليس لديك صلاحية حذف هذا الشوب");
            return;
        }

        shops.removeShop((Villager) target, player);
        player.sendMessage("§aتم حذف الشوب وإرجاع محتوياته لك");
    }
}
