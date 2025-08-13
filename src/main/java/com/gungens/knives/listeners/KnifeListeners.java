package com.gungens.knives.listeners;

import com.gungens.knives.config.CompressedItems;
import com.gungens.knives.libs.Register;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Register
public class KnifeListeners implements Listener {

    private static final String TITLE = "§6Weapons Bench";
    private static final int SHARPNESS_CAP = 10;
    private static final int SPECIAL_ENCHANT_CAP = 2;

    private final Map<Material, Material> ingredientMap = Map.of(
            Material.WOODEN_SWORD, Material.COAL,
            Material.STONE_SWORD, Material.GUNPOWDER,
            Material.IRON_SWORD, Material.IRON_INGOT,
            Material.GOLDEN_SWORD, Material.GOLD_INGOT,
            Material.DIAMOND_SWORD, Material.DIAMOND,
            Material.NETHERITE_SWORD, Material.NETHERITE_INGOT
    );

    private final Map<Material, Material> nextTierMap = Map.of(
            Material.WOODEN_SWORD, Material.STONE_SWORD,
            Material.STONE_SWORD, Material.IRON_SWORD,
            Material.IRON_SWORD, Material.DIAMOND_SWORD,
            Material.DIAMOND_SWORD, Material.NETHERITE_SWORD
    );

    private final Map<Material, ItemStack> reforgeCostMap = Map.of(
            Material.WOODEN_SWORD, new ItemStack(Material.COBBLESTONE, 8),
            Material.STONE_SWORD, new ItemStack(Material.IRON_INGOT, 4),
            Material.IRON_SWORD, new ItemStack(Material.DIAMOND, 2),
            Material.DIAMOND_SWORD, new ItemStack(Material.NETHERITE_SCRAP, 2)
    );

    private final Map<Material, String> reforgePermissionMap = Map.of(
            Material.WOODEN_SWORD, "",
            Material.STONE_SWORD, "",
            Material.IRON_SWORD, "area.2.access",
            Material.DIAMOND_SWORD, "area.2.access"
    );

    private final Map<Enchantment, Material> specialEnchantMaterials = Map.of(
            Enchantment.FIRE_ASPECT, Material.BLAZE_POWDER,
            Enchantment.KNOCKBACK, Material.SLIME_BALL
    );

    @EventHandler(ignoreCancelled = true)
    public void onAnvilRightClick(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block b = e.getClickedBlock();
        if (b == null || b.getType() != Material.ANVIL) return;

        Player p = e.getPlayer();
        ItemStack hand = p.getInventory().getItemInMainHand();
        Material mat = hand.getType();

        if (!p.isOp()) {
            e.setCancelled(true);
        }

        if (!ingredientMap.containsKey(mat)) return;

        ItemStack original = hand.clone();
        p.getInventory().setItemInMainHand(null);

        Inventory gui = Bukkit.createInventory(null, 27, TITLE);
        gui.setItem(13, original);

        int damage = original.getDurability();
        int cost = (int) Math.ceil(Math.pow(damage, 1.5) / 2.0);
        Material costMat = ingredientMap.get(mat);

        ItemStack repair = CompressedItems.createCompressedItem(costMat, cost);
        ItemMeta rMeta = repair.getItemMeta();
        rMeta.setDisplayName("§aRepair fully for " + cost + "× " + formatMaterialName(costMat.name()));
        repair.setItemMeta(rMeta);
        gui.setItem(0, repair);

        Material next = nextTierMap.get(mat);
        if (next != null) {
            ItemStack reforge = new ItemStack(Material.ANVIL);
            ItemMeta rfMeta = reforge.getItemMeta();
            ItemStack reforgeCost = reforgeCostMap.get(mat);
            String permission = reforgePermissionMap.getOrDefault(mat, "");

            String displayName = "§bReforge to " + formatMaterialName(next.name()) + " (Costs: " + reforgeCost.getAmount() + "× " + formatMaterialName(reforgeCost.getType().name()) + ")";
            List<String> lore = new ArrayList<>();
            if (!permission.isEmpty()) {
                lore.add("§c§oRequires: " + capitalizeFirst(permission.split("\\.")));
            }
            rfMeta.setLore(lore);
            rfMeta.setDisplayName(displayName);
            reforge.setItemMeta(rfMeta);
            gui.setItem(8, reforge);
        }

        ItemStack sword = gui.getItem(13);
        int currentSharpness = sword.getEnchantmentLevel(Enchantment.SHARPNESS);
        if (currentSharpness < SHARPNESS_CAP) {
            int sharpCost = calculateSharpnessCost(currentSharpness);
            ItemStack sharpen = CompressedItems.createCompressedItem(Material.FLINT, sharpCost);
            ItemMeta sMeta = sharpen.getItemMeta();
            sMeta.setDisplayName("§eSharpen Weapon (Sharpness " + (currentSharpness + 1) + ")");
            sMeta.setLore(Collections.singletonList("§eCosts: " + sharpCost + "× Flint"));
            sharpen.setItemMeta(sMeta);
            gui.setItem(2, sharpen);
        }

        int currentFireAspect = sword.getEnchantmentLevel(Enchantment.FIRE_ASPECT);
        if (currentFireAspect < SPECIAL_ENCHANT_CAP) {
            int fireAspectCost = (currentFireAspect + 1) * 10;
            ItemStack fireAspectItem = CompressedItems.createCompressedItem(Material.BLAZE_POWDER, fireAspectCost);
            ItemMeta faMeta = fireAspectItem.getItemMeta();
            faMeta.setDisplayName("§6Add Fire Aspect " + (currentFireAspect + 1));
            faMeta.setLore(Collections.singletonList("§6Costs: " + fireAspectCost + "× Blaze Powder"));
            fireAspectItem.setItemMeta(faMeta);
            gui.setItem(4, fireAspectItem);
        }

        int currentKnockback = sword.getEnchantmentLevel(Enchantment.KNOCKBACK);
        if (currentKnockback < SPECIAL_ENCHANT_CAP) {
            int knockbackCost = (currentKnockback + 1) * 8;
            ItemStack knockbackItem = CompressedItems.createCompressedItem(Material.SLIME_BALL, knockbackCost);
            ItemMeta kbMeta = knockbackItem.getItemMeta();
            kbMeta.setDisplayName("§aAdd Knockback " + (currentKnockback + 1));
            kbMeta.setLore(Collections.singletonList("§aCosts: " + knockbackCost + "× Slime Ball"));
            knockbackItem.setItemMeta(kbMeta);
            gui.setItem(6, knockbackItem);
        }

        p.openInventory(gui);
        e.setCancelled(true);
    }

    private int calculateSharpnessCost(int currentLevel) {
        if (currentLevel == 0) return 3;

        if (currentLevel < 5) return 3 + (currentLevel * 2);

        return 3 + (currentLevel * 5);
    }

    private String formatMaterialName(String materialName) {
        String[] words = materialName.toLowerCase().replace("_", " ").split(" ");
        StringBuilder formattedName = new StringBuilder();

        for (String word : words) {
            if (word.length() > 0) {
                formattedName.append(Character.toUpperCase(word.charAt(0)))
                        .append(word.substring(1))
                        .append(" ");
            }
        }

        return formattedName.toString().trim();
    }

    private String capitalizeFirst(String[] s) {
        StringBuilder b = new StringBuilder();
        for (String string : s) {
            b.append(string.substring(0, 1).toUpperCase())
                    .append(string.substring(1).toLowerCase())
                    .append(" ");
        }
        return b.toString();
    }

    @SuppressWarnings("all")
    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!e.getView().getTitle().equals(TITLE)) return;
        e.setCancelled(true);
        int slot = e.getRawSlot();
        Player p = (Player)e.getWhoClicked();
        Inventory inv = e.getInventory();
        ItemStack sword = inv.getItem(13);
        if (sword == null) return;

        switch (slot) {
            case 0 -> {
                ItemStack costItem = inv.getItem(0);
                if (CompressedItems.isCompressedItem(costItem)) {
                    Material material = costItem.getType();
                    int requiredAmount = CompressedItems.getRegularAmount(costItem);

                    if (hasEnoughMaterials(p, material, requiredAmount)) {
                        removeMaterials(p, material, requiredAmount);
                        sword.setDurability((short)0);
                        p.sendMessage("§aYour weapon has been fully repaired!");
                    } else {
                        p.sendMessage("§cYou don't have enough resources for repair!");
                    }
                } else if (p.getInventory().containsAtLeast(costItem, costItem.getAmount())) {
                    p.getInventory().removeItem(costItem);
                    sword.setDurability((short)0);
                    p.sendMessage("§aYour weapon has been fully repaired!");
                } else {
                    p.sendMessage("§cYou don't have enough resources for repair!");
                }
                p.closeInventory();
            }
            case 2 -> {
                int currentSharpness = sword.getEnchantmentLevel(Enchantment.SHARPNESS);
                int sharpCost = calculateSharpnessCost(currentSharpness);

                if (hasEnoughMaterials(p, Material.FLINT, sharpCost)) {
                    removeMaterials(p, Material.FLINT, sharpCost);

                    ItemMeta meta = sword.getItemMeta();
                    meta.addEnchant(Enchantment.SHARPNESS, currentSharpness + 1, true);
                    sword.setItemMeta(meta);
                    p.sendMessage("§aSuccessfully sharpened your weapon to Sharpness " + (currentSharpness + 1) + "!");
                } else {
                    p.sendMessage("§cYou don't have enough flint for sharpening!");
                }
                p.closeInventory();
            }
            case 4 -> {
                int currentFireAspect = sword.getEnchantmentLevel(Enchantment.FIRE_ASPECT);
                int fireAspectCost = (currentFireAspect + 1) * 10;

                if (hasEnoughMaterials(p, Material.BLAZE_POWDER, fireAspectCost)) {
                    removeMaterials(p, Material.BLAZE_POWDER, fireAspectCost);

                    ItemMeta meta = sword.getItemMeta();
                    meta.addEnchant(Enchantment.FIRE_ASPECT, currentFireAspect + 1, true);
                    sword.setItemMeta(meta);
                    p.sendMessage("§aSuccessfully added Fire Aspect " + (currentFireAspect + 1) + " to your weapon!");
                } else {
                    p.sendMessage("§cYou don't have enough blaze powder!");
                }
                p.closeInventory();
            }
            case 6 -> {
                int currentKnockback = sword.getEnchantmentLevel(Enchantment.KNOCKBACK);
                int knockbackCost = (currentKnockback + 1) * 8;

                if (hasEnoughMaterials(p, Material.SLIME_BALL, knockbackCost)) {
                    removeMaterials(p, Material.SLIME_BALL, knockbackCost);

                    ItemMeta meta = sword.getItemMeta();
                    meta.addEnchant(Enchantment.KNOCKBACK, currentKnockback + 1, true);
                    sword.setItemMeta(meta);
                    p.sendMessage("§aSuccessfully added Knockback " + (currentKnockback + 1) + " to your weapon!");
                } else {
                    p.sendMessage("§cYou don't have enough slime balls!");
                }
                p.closeInventory();
            }
            case 8 -> {
                Material mat = sword.getType();
                Material next = nextTierMap.get(mat);
                ItemStack reforgeCost = reforgeCostMap.get(mat);
                String permission = reforgePermissionMap.getOrDefault(mat, "");

                if (next != null && reforgeCost != null) {
                    if (!permission.isEmpty() && !p.hasPermission(permission)) {
                        p.sendMessage("§cYou don't have the required permission: " + permission);
                        p.closeInventory();
                        return;
                    }

                    if (hasEnoughMaterials(p, reforgeCost.getType(), reforgeCost.getAmount())) {
                        removeMaterials(p, reforgeCost.getType(), reforgeCost.getAmount());

                        ItemStack newSword = new ItemStack(next, 1);
                        ItemMeta oldMeta = sword.getItemMeta();
                        ItemMeta newMeta = newSword.getItemMeta();

                        for (Map.Entry<Enchantment, Integer> entry : sword.getEnchantments().entrySet()) {
                            newMeta.addEnchant(entry.getKey(), entry.getValue(), true);
                        }

                        if (oldMeta.hasDisplayName()) {
                            newMeta.setDisplayName(oldMeta.getDisplayName());
                        }

                        newSword.setItemMeta(newMeta);

                        inv.setItem(13, newSword);

                        p.sendMessage("§aSuccessfully reforged to " + formatMaterialName(next.name()) + "!");
                    } else {
                        p.sendMessage("§cYou don't have enough resources for reforging!");
                    }
                } else {
                    p.sendMessage("§cThis weapon cannot be reforged further!");
                }
                p.closeInventory();
            }
            case 13 -> {
                p.closeInventory();
            }
        }
    }

    private boolean hasEnoughMaterials(Player player, Material material, int amount) {
        int available = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material) {
                if (CompressedItems.isCompressedItem(item)) {
                    available += CompressedItems.getRegularAmount(item);
                } else {
                    available += item.getAmount();
                }

                if (available >= amount) {
                    return true;
                }
            }
        }
        return false;
    }

    private void removeMaterials(Player player, Material material, int amount) {
        int remaining = amount;

        // First, try to use normal items
        for (int i = 0; i < player.getInventory().getSize() && remaining > 0; i++) {
            ItemStack item = player.getInventory().getItem(i);

            if (item != null && item.getType() == material && !CompressedItems.isCompressedItem(item)) {
                int itemAmount = item.getAmount();

                if (itemAmount <= remaining) {
                    remaining -= itemAmount;
                    player.getInventory().setItem(i, null);
                } else {
                    item.setAmount(itemAmount - remaining);
                    remaining = 0;
                }
            }
        }

        // If we still need more, use compressed items
        if (remaining > 0) {
            for (int i = 0; i < player.getInventory().getSize() && remaining > 0; i++) {
                ItemStack item = player.getInventory().getItem(i);

                if (item != null && item.getType() == material && CompressedItems.isCompressedItem(item)) {
                    int compressedWorth = 64;
                    int compressedAmount = item.getAmount();

                    int compressedToUse = (remaining + compressedWorth - 1) / compressedWorth; // Ceiling division
                    compressedToUse = Math.min(compressedToUse, compressedAmount);

                    int materialsUsed = compressedToUse * compressedWorth;
                    remaining -= Math.min(materialsUsed, remaining);

                    if (compressedAmount > compressedToUse) {
                        item.setAmount(compressedAmount - compressedToUse);
                    } else {
                        player.getInventory().setItem(i, null);
                    }

                    // If we used less than a full compressed item's worth, give back the excess
                    int excess = materialsUsed - Math.min(materialsUsed, amount);
                    if (excess > 0) {
                        player.getInventory().addItem(new ItemStack(material, excess));
                    }
                }
            }
        }

        player.updateInventory();
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent e) {
        if (!e.getView().getTitle().equals(TITLE)) return;
        Player p = (Player)e.getPlayer();
        Inventory inv = e.getInventory();
        ItemStack sword = inv.getItem(13);
        if (sword == null) return;

        ItemStack mainHand = p.getInventory().getItemInMainHand();
        if (mainHand == null || mainHand.getType() == Material.AIR) {
            p.getInventory().setItemInMainHand(sword);
        } else {
            p.getInventory().addItem(sword);
        }
        p.sendMessage("§6Your weapon has been returned to your inventory.");
    }
}