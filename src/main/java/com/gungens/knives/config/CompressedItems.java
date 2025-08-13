package com.gungens.knives.config;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class CompressedItems {

    private static final Map<Material, String> COMPRESSED_COLORS = new HashMap<>() {{
        put(Material.COAL, "&8");
        put(Material.IRON_INGOT, "&f");
        put(Material.GOLD_INGOT, "&6");
        put(Material.DIAMOND, "&b");
        put(Material.EMERALD, "&a");
        put(Material.LAPIS_LAZULI, "&9");
        put(Material.REDSTONE, "&c");
        put(Material.QUARTZ, "&f");
        put(Material.NETHERITE_INGOT, "&8");
        put(Material.NETHERITE_SCRAP, "&8");
        put(Material.AMETHYST_SHARD, "&d");
        put(Material.COPPER_INGOT, "&6");
        put(Material.FLINT, "&7");
        put(Material.GUNPOWDER, "&7");
        put(Material.BLAZE_POWDER, "&e");
        put(Material.SLIME_BALL, "&a");
        put(Material.COBBLESTONE, "&7");
    }};

    public static ItemStack createCompressedItem(Material baseMaterial, int amount) {
        // If amount is less than 64, just return the regular item
        if (amount < 1) {
            amount = 1;
        }
        if (amount < 64) {
            return new ItemStack(baseMaterial, amount);
        }

        // Calculate the number of compressed items (1 compressed = 64 regular)
        int compressedAmount = amount / 64;

        // Create the compressed item (using the base material but with glowing effect)
        ItemStack compressedItem = new ItemStack(baseMaterial, Math.min(compressedAmount, 64));
        ItemMeta meta = compressedItem.getItemMeta();
        // Get the color code for this material
        String colorCode = COMPRESSED_COLORS.getOrDefault(baseMaterial, "&f");

        // Set name with appropriate color
        meta.setDisplayName(colorCode + "Compressed " + formatMaterialName(baseMaterial.name()));

        // Add lore to indicate the value
        meta.setLore(Arrays.asList(
                "§7Each item equals 64 regular " + formatMaterialName(baseMaterial.name()),
                "§7Total value: " + (compressedAmount * 64) + " " + formatMaterialName(baseMaterial.name())
        ));

        // Add enchant glow effect
        meta.addEnchant(Enchantment.UNBREAKING, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

        compressedItem.setItemMeta(meta);
        return compressedItem;
    }

    private static String formatMaterialName(String materialName) {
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

    public static boolean isCompressedItem(ItemStack item) {
        if (item == null || !item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) {
            return false;
        }

        String displayName = item.getItemMeta().getDisplayName();
        return displayName.contains("Compressed ");
    }

    public static int getRegularAmount(ItemStack compressedItem) {
        if (!isCompressedItem(compressedItem)) {
            return compressedItem.getAmount();
        }

        return compressedItem.getAmount() * 64;
    }
}