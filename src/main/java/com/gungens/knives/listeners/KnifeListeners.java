package com.gungens.knives.listeners;

import com.gungens.knives.config.CompressedItems;
import com.gungens.knives.libs.Register;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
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

import java.util.*;

@Register
public class KnifeListeners implements Listener {

    private static final String TITLE = "§6Weapons Bench";
    private static final int SHARPNESS_CAP = 10;
    private static final int SPECIAL_ENCHANT_CAP = 2;

    // === CONFIG (edit these to your custom item display names) ===
    private static final String NAME_SHARPEN = cc("&1Planetary Gem");
    private static final String NAME_FIRE    = cc("&6Blaze Powder");
    private static final String NAME_KNOCK   = cc("&aSlimeball");

    // Fallback materials if no name-matching items are found
    private static final Material FALLBACK_SHARPEN_MAT = Material.LAPIS_LAZULI;
    private static final Material FALLBACK_FIRE_MAT    = Material.BLAZE_POWDER;
    private static final Material FALLBACK_KNOCK_MAT   = Material.SLIME_BALL;

    private static String cc(String s){ return ChatColor.translateAlternateColorCodes('&', s); }
    private static String plain(String s){ return ChatColor.stripColor(s == null ? "" : s); }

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
            Material.WOODEN_SWORD, new ItemStack(Material.COAL_BLOCK, 32),
            Material.STONE_SWORD, new ItemStack(Material.IRON_BLOCK, 64),
            Material.IRON_SWORD, new ItemStack(Material.DIAMOND, 192),
            Material.DIAMOND_SWORD, new ItemStack(Material.NETHERITE_SCRAP, 16)
    );

    private final Map<Material, String> reforgePermissionMap = Map.of(
            Material.WOODEN_SWORD, "",
            Material.STONE_SWORD, "",
            Material.IRON_SWORD, "area.2.access",
            Material.DIAMOND_SWORD, "area.2.access"
    );

    @EventHandler(ignoreCancelled = true)
    public void onAnvilRightClick(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block b = e.getClickedBlock();
        if (b == null || b.getType() != Material.ANVIL) return;

        Player p = e.getPlayer();
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand == null) return;
        Material mat = hand.getType();

        if (!p.isOp()) e.setCancelled(true);
        if (!ingredientMap.containsKey(mat)) return;

        ItemStack original = hand.clone();
        p.getInventory().setItemInMainHand(null);

        Inventory gui = Bukkit.createInventory(null, 27, TITLE);
        gui.setItem(13, original);

        // Repair (material-based)
        int damage = hand.getDurability(); // fine for simplicity; swap to Damageable if you prefer
        int repairCost = (int) Math.ceil(Math.pow(damage, 1.5) / 2.0);
        Material costMat = ingredientMap.get(mat);
        ItemStack repairBtn = CompressedItems.createCompressedItem(costMat, repairCost);
        ItemMeta rMeta = repairBtn.getItemMeta();
        rMeta.setDisplayName("§aRepair fully for " + repairCost + "× " + formatMaterialName(costMat.name()));
        repairBtn.setItemMeta(rMeta);
        gui.setItem(0, repairBtn);

        // Reforge (material-based + perm)
        Material next = nextTierMap.get(mat);
        if (next != null) {
            ItemStack reforge = new ItemStack(Material.ANVIL);
            ItemMeta rfMeta = reforge.getItemMeta();
            ItemStack reforgeCost = reforgeCostMap.get(mat);

            String permission = reforgePermissionMap.getOrDefault(mat, "");
            rfMeta.setDisplayName("§bReforge to " + formatMaterialName(next.name()) +
                    " (Costs: " + reforgeCost.getAmount() + "× " + formatMaterialName(reforgeCost.getType().name()) + ")");
            List<String> lore = new ArrayList<>();
            if (!permission.isEmpty()) lore.add("§c§oRequires: " + capitalizeFirst(permission.split("\\.")));
            rfMeta.setLore(lore);
            reforge.setItemMeta(rfMeta);
            gui.setItem(8, reforge);
        }

        ItemStack sword = gui.getItem(13);
        // Sharpen (name-first, fallback: Lapis)
        int curSharp = sword.getEnchantmentLevel(Enchantment.SHARPNESS);
        if (curSharp < SHARPNESS_CAP) {
            int sharpCost = calculateSharpnessCost(curSharp);
            ItemStack sharpenBtn = CompressedItems.createCompressedItem(FALLBACK_SHARPEN_MAT, sharpCost);
            ItemMeta sMeta = sharpenBtn.getItemMeta();
            sMeta.setDisplayName("§1Sharpen Weapon (Sharpness " + (curSharp + 1) + ")");
            sMeta.setLore(Collections.singletonList("§eCosts: " + sharpCost + "× " + plain(NAME_SHARPEN)));
            sharpenBtn.setItemMeta(sMeta);
            gui.setItem(2, sharpenBtn);
        }

        // Fire Aspect (name-first, fallback: Blaze Powder)
        int curFA = sword.getEnchantmentLevel(Enchantment.FIRE_ASPECT);
        if (curFA < SPECIAL_ENCHANT_CAP) {
            int fireCost = (curFA + 1) * 10;
            ItemStack fireBtn = CompressedItems.createCompressedItem(FALLBACK_FIRE_MAT, fireCost);
            ItemMeta faMeta = fireBtn.getItemMeta();
            faMeta.setDisplayName("§6Add Fire Aspect " + (curFA + 1));
            faMeta.setLore(Collections.singletonList("§6Costs: " + fireCost + "× " + plain(NAME_FIRE)));
            fireBtn.setItemMeta(faMeta);
            gui.setItem(4, fireBtn);
        }

        // Knockback (name-first, fallback: Slime Ball)
        int curKB = sword.getEnchantmentLevel(Enchantment.KNOCKBACK);
        if (curKB < SPECIAL_ENCHANT_CAP) {
            int kbCost = (curKB + 1) * 64;
            ItemStack kbBtn = CompressedItems.createCompressedItem(FALLBACK_KNOCK_MAT, kbCost);
            ItemMeta kbMeta = kbBtn.getItemMeta();
            kbMeta.setDisplayName("§aAdd Knockback " + (curKB + 1));
            kbMeta.setLore(Collections.singletonList("§aCosts: " + kbCost + "× " + plain(NAME_KNOCK)));
            kbBtn.setItemMeta(kbMeta);
            gui.setItem(6, kbBtn);
        }

        p.openInventory(gui);
        e.setCancelled(true);
    }

    private int calculateSharpnessCost(int currentLevel) {
        if (currentLevel == 0) return 12;
        if (currentLevel < 5) return 12 + (currentLevel * 2);
        return 12 + (currentLevel * 8);
    }

    private String formatMaterialName(String materialName) {
        String[] words = materialName.toLowerCase().replace("_", " ").split(" ");
        StringBuilder formattedName = new StringBuilder();
        for (String w : words) if (!w.isEmpty())
            formattedName.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(" ");
        return formattedName.toString().trim();
    }

    private String capitalizeFirst(String[] s) {
        StringBuilder b = new StringBuilder();
        for (String x : s) b.append(x.substring(0,1).toUpperCase()).append(x.substring(1).toLowerCase()).append(" ");
        return b.toString().trim();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!TITLE.equals(e.getView().getTitle())) return;
        e.setCancelled(true);

        int slot = e.getRawSlot();
        Player p = (Player) e.getWhoClicked();
        Inventory inv = e.getInventory();
        ItemStack sword = inv.getItem(13);
        if (sword == null) return;

        switch (slot) {
            case 0 -> { // Repair (material-based)
                ItemStack btn = inv.getItem(0);
                if (btn == null) return;
                Material mat = btn.getType();
                int needed = CompressedItems.isCompressedItem(btn) ? CompressedItems.getRegularAmount(btn) : btn.getAmount();

                if (hasEnoughMaterials(p, mat, needed)) {
                    removeMaterials(p, mat, needed);
                    sword.setDurability((short) 0);
                    p.sendMessage("§aYour weapon has been fully repaired!");
                } else {
                    p.sendMessage("§cYou don't have enough resources for repair!");
                }
                p.closeInventory();
            }
            case 2 -> { // Sharpen (name-first)
                int cur = sword.getEnchantmentLevel(Enchantment.SHARPNESS);
                int cost = calculateSharpnessCost(cur);
                if (consumeByNameOrMaterial(p, NAME_SHARPEN, FALLBACK_SHARPEN_MAT, cost)) {
                    ItemMeta meta = sword.getItemMeta();
                    meta.addEnchant(Enchantment.SHARPNESS, cur + 1, true);
                    sword.setItemMeta(meta);
                    p.sendMessage("§aSuccessfully sharpened your weapon to Sharpness " + (cur + 1) + "!");
                } else {
                    p.sendMessage("§cYou don't have enough " + plain(NAME_SHARPEN) + "!");
                }
                p.closeInventory();
            }
            case 4 -> { // Fire Aspect (name-first)
                int cur = sword.getEnchantmentLevel(Enchantment.FIRE_ASPECT);
                int cost = (cur + 1) * 10;
                if (consumeByNameOrMaterial(p, NAME_FIRE, FALLBACK_FIRE_MAT, cost)) {
                    ItemMeta meta = sword.getItemMeta();
                    meta.addEnchant(Enchantment.FIRE_ASPECT, cur + 1, true);
                    sword.setItemMeta(meta);
                    p.sendMessage("§aSuccessfully added Fire Aspect " + (cur + 1) + "!");
                } else {
                    p.sendMessage("§cYou don't have enough " + plain(NAME_FIRE) + "!");
                }
                p.closeInventory();
            }
            case 6 -> { // Knockback (name-first)
                int cur = sword.getEnchantmentLevel(Enchantment.KNOCKBACK);
                int cost = (cur + 1) * 8;
                if (consumeByNameOrMaterial(p, NAME_KNOCK, FALLBACK_KNOCK_MAT, cost)) {
                    ItemMeta meta = sword.getItemMeta();
                    meta.addEnchant(Enchantment.KNOCKBACK, cur + 1, true);
                    sword.setItemMeta(meta);
                    p.sendMessage("§aSuccessfully added Knockback " + (cur + 1) + "!");
                } else {
                    p.sendMessage("§cYou don't have enough " + plain(NAME_KNOCK) + "!");
                }
                p.closeInventory();
            }
            case 8 -> { // Reforge (material-based + perm)
                Material curMat = sword.getType();
                Material next = nextTierMap.get(curMat);
                ItemStack cost = reforgeCostMap.get(curMat);

                String perm = reforgePermissionMap.getOrDefault(curMat, "");

                if (next == null || cost == null) {
                    p.sendMessage("§cThis weapon cannot be reforged further!");
                    p.closeInventory();
                    return;
                }
                if (!perm.isEmpty() && !p.hasPermission(perm)) {
                    p.sendMessage("§cYou don't have the required permission: " + perm);
                    p.closeInventory();
                    return;
                }
                if (!hasEnoughMaterials(p, cost.getType(), cost.getAmount())) {
                    p.sendMessage("§cYou don't have enough resources for reforging!");
                    p.closeInventory();
                    return;
                }

                removeMaterials(p, cost.getType(), cost.getAmount());
                ItemStack newSword = new ItemStack(next, 1);
                ItemMeta oldMeta = sword.getItemMeta();
                ItemMeta newMeta = newSword.getItemMeta();
                sword.getEnchantments().forEach((ench, lvl) -> newMeta.addEnchant(ench, lvl, true));
                if (oldMeta != null && oldMeta.hasDisplayName()) newMeta.setDisplayName(oldMeta.getDisplayName());
                newSword.setItemMeta(newMeta);
                inv.setItem(13, newSword);
                p.sendMessage("§aSuccessfully reforged to " + formatMaterialName(next.name()) + "!");
                p.closeInventory();
            }
            case 13 -> p.closeInventory();
        }
    }

    // === Inventory consumption helpers ===

    private boolean consumeByNameOrMaterial(Player p, String requiredName, Material fallback, int amount) {
        // Try by display name first
        if (hasEnoughByDisplayName(p, requiredName, amount)) {
            removeByDisplayName(p, requiredName, amount, fallback);
            return true;
        }
        // Fallback by material type
        if (hasEnoughMaterials(p, fallback, amount)) {
            removeMaterials(p, fallback, amount);
            return true;
        }
        return false;
    }

    private boolean hasEnoughByDisplayName(Player p, String displayName, int amount) {
        int available = 0;
        String want = plain(displayName);
        for (ItemStack it : p.getInventory().getContents()) {
            if (it == null) continue;
            if (!matchesDisplayName(it, want)) continue;

            available += CompressedItems.isCompressedItem(it)
                    ? CompressedItems.getRegularAmount(it)
                    : it.getAmount();

            if (available >= amount) return true;
        }
        return false;
    }

    private void removeByDisplayName(Player p, String displayName, int amount, Material refundAs) {
        int remaining = amount;
        String want = plain(displayName);

        // 1) Remove normal named items first
        for (int i = 0; i < p.getInventory().getSize() && remaining > 0; i++) {
            ItemStack it = p.getInventory().getItem(i);
            if (it == null || CompressedItems.isCompressedItem(it)) continue;
            if (!matchesDisplayName(it, want)) continue;

            int take = Math.min(remaining, it.getAmount());
            remaining -= take;
            if (it.getAmount() == take) p.getInventory().setItem(i, null);
            else it.setAmount(it.getAmount() - take);
        }

        // 2) Then consume named compressed items (worth 64 each). Refund excess as base material.
        for (int i = 0; i < p.getInventory().getSize() && remaining > 0; i++) {
            ItemStack it = p.getInventory().getItem(i);
            if (it == null || !CompressedItems.isCompressedItem(it)) continue;
            if (!matchesDisplayName(it, want)) continue;

            final int worth = 64;
            int maxProvide = it.getAmount() * worth;
            int toProvide = Math.min(remaining, maxProvide);

            int fullConsume = toProvide / worth;
            int remainder = toProvide % worth;

            // Consume full compressed
            if (fullConsume > 0) {
                if (it.getAmount() > fullConsume) it.setAmount(it.getAmount() - fullConsume);
                else p.getInventory().setItem(i, null);
            }

            // Partial compressed item
            if (remainder > 0) {
                ItemStack slot = p.getInventory().getItem(i);
                if (slot != null && slot.getAmount() > 1) slot.setAmount(slot.getAmount() - 1);
                else p.getInventory().setItem(i, null);

                int refund = worth - remainder; // give back as base material (un-named)
                if (refund > 0) p.getInventory().addItem(new ItemStack(refundAs, refund));
            }

            remaining -= toProvide;
        }

        p.updateInventory();
    }

    private boolean matchesDisplayName(ItemStack it, String plainWanted) {
        ItemMeta meta = it.getItemMeta();
        if (meta == null || !meta.hasDisplayName()) return false;
        return plain(meta.getDisplayName()).equalsIgnoreCase(plainWanted);
    }

    // === Material-based (repair/reforge) ===

    private boolean hasEnoughMaterials(Player player, Material material, int amount) {
        int available = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getType() != material) continue;
            available += CompressedItems.isCompressedItem(item)
                    ? CompressedItems.getRegularAmount(item)
                    : item.getAmount();
            if (available >= amount) return true;
        }
        return false;
    }

    private void removeMaterials(Player player, Material material, int amount) {
        int remaining = amount;

        // Normal stacks first
        for (int i = 0; i < player.getInventory().getSize() && remaining > 0; i++) {
            ItemStack it = player.getInventory().getItem(i);
            if (it == null || it.getType() != material || CompressedItems.isCompressedItem(it)) continue;
            if (it.getItemMeta() == null || !it.getItemMeta().hasDisplayName()) continue;
            if (it.getItemMeta().getDisplayName().contains("SUPER")) return;
            int take = Math.min(remaining, it.getAmount());
            remaining -= take;
            if (it.getAmount() == take) player.getInventory().setItem(i, null);
            else it.setAmount(it.getAmount() - take);
        }

        // Then compressed (worth 64)
        for (int i = 0; i < player.getInventory().getSize() && remaining > 0; i++) {
            ItemStack it = player.getInventory().getItem(i);
            if (it == null || it.getType() != material || !CompressedItems.isCompressedItem(it)) continue;
            if (it.getItemMeta() == null || !it.getItemMeta().hasDisplayName()) continue;
            if (it.getItemMeta().getDisplayName().contains("SUPER")) return;
            final int worth = 64;
            int maxProvide = it.getAmount() * worth;
            int toProvide = Math.min(remaining, maxProvide);

            int fullConsume = toProvide / worth;
            int remainder = toProvide % worth;

            if (fullConsume > 0) {
                if (it.getAmount() > fullConsume) it.setAmount(it.getAmount() - fullConsume);
                else player.getInventory().setItem(i, null);
            }

            if (remainder > 0) {
                ItemStack slot = player.getInventory().getItem(i);
                if (slot != null && slot.getAmount() > 1) slot.setAmount(slot.getAmount() - 1);
                else player.getInventory().setItem(i, null);

                int refund = worth - remainder;
                if (refund > 0) player.getInventory().addItem(new ItemStack(material, refund));
            }

            remaining -= toProvide;
        }

        player.updateInventory();
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent e) {
        if (!TITLE.equals(e.getView().getTitle())) return;
        Player p = (Player) e.getPlayer();
        Inventory inv = e.getInventory();
        ItemStack sword = inv.getItem(13);
        if (sword == null) return;

        ItemStack mainHand = p.getInventory().getItemInMainHand();
        if (mainHand == null || mainHand.getType() == Material.AIR) p.getInventory().setItemInMainHand(sword);
        else p.getInventory().addItem(sword);

        p.sendMessage("§6Your weapon has been returned to your inventory.");
    }
}
