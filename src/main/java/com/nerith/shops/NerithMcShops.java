package com.nerith.shops;

import org.bukkit.plugin.java.JavaPlugin;

public final class NerithMcShops extends JavaPlugin {

    private ShopManager shops;

    @Override
    public void onEnable() {
        shops = new ShopManager(this);

        ShopCommands commands = new ShopCommands(this, shops);
        getCommand("create").setExecutor(commands);
        getCommand("delete").setExecutor(commands);

        getServer().getPluginManager().registerEvents(new ShopListener(this, shops), this);
        getLogger().info("NerithMcShops enabled");
    }

    @Override
    public void onDisable() {
        shops.save();
    }
}
