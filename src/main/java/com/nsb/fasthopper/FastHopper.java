
package com.nsb.fasthopper;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.block.BlockState;
import org.bukkit.block.Hopper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public final class FastHopper extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig();

        Bukkit.getScheduler().runTaskTimer(
            this,
            this::processHoppers,
            1L,
            1L
        );

        getLogger().info("NSB-FastHopper enabled!");
    }

    private void processHoppers() {
        int radius = Math.max(1, getConfig().getInt("hopper.radius", 5));
        double radiusSquared = (double) radius * radius;

        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                for (BlockState state : chunk.getTileEntities()) {

                    if (!(state instanceof Hopper)) continue;

                    Hopper hopper = (Hopper) state;
                    Location center = hopper.getBlock()
                        .getLocation().add(0.5, 0.5, 0.5);

                    Inventory inventory = hopper.getInventory();

                    Collection<Entity> nearby =
                        world.getNearbyEntities(
                            center, radius, radius, radius
                        );

                    for (Entity entity : nearby) {
                        if (!(entity instanceof Item)) continue;

                        Item item = (Item) entity;

                        if (item.isDead() || !item.isValid()) continue;

                        if (item.getLocation().distanceSquared(center)
                            > radiusSquared) continue;

                        ItemStack original = item.getItemStack();

                        if (!isAllowed(original.getType())) continue;

                        Map<Integer, ItemStack> leftovers =
                            inventory.addItem(original.clone());

                        int remaining = 0;

                        for (ItemStack stack : leftovers.values()) {
                            remaining += stack.getAmount();
                        }

                        if (remaining == 0) {
                            item.remove();
                        } else if (remaining < original.getAmount()) {
                            original.setAmount(remaining);
                            item.setItemStack(original);
                        }
                    }
                }
            }
        }
    }

    private boolean isAllowed(Material material) {
        if (!getConfig().getBoolean("filter.enabled", false)) {
            return true;
        }

        List<String> allowed =
            getConfig().getStringList("filter.allowed-items");

        return allowed.contains(material.name());
    }

    @Override
    public boolean onCommand(
        org.bukkit.command.CommandSender sender,
        org.bukkit.command.Command command,
        String label,
        String[] args
    ) {
        if (!command.getName().equalsIgnoreCase("nsbhopper")) {
            return false;
        }

        if (!sender.hasPermission("nsbhopper.admin")) {
            sender.sendMessage("§cNo permission!");
            return true;
        }

        if (args.length == 1 &&
            args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            sender.sendMessage("§aNSB-FastHopper reloaded!");
            return true;
        }

        if (args.length == 2 &&
            args[0].equalsIgnoreCase("radius")) {
            try {
                int radius = Integer.parseInt(args[1]);

                if (radius < 1 || radius > 100) {
                    sender.sendMessage("§cRadius must be 1-100!");
                    return true;
                }

                getConfig().set("hopper.radius", radius);
                saveConfig();

                sender.sendMessage(
                    "§aHopper radius set to " + radius + " blocks!"
                );
            } catch (NumberFormatException exception) {
                sender.sendMessage("§cInvalid number!");
            }

            return true;
        }

        sender.sendMessage("§e/nsbhopper reload");
        sender.sendMessage("§e/nsbhopper radius <blocks>");
        return true;
    }
}
