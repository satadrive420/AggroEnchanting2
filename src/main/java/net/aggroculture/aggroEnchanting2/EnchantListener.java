package net.aggroculture.aggroEnchanting2;

import org.bukkit.Material;
import org.bukkit.enchantments.EnchantmentOffer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.EnchantingInventory;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

public class EnchantListener implements Listener {

    private static final Logger log = Logger.getLogger("AggroEnchanting2");
    private static final ItemStack LAPIS_STACK = new ItemStack(Material.LAPIS_LAZULI, 64);

    private boolean debugLogging;
    private boolean freeLapis;

    public EnchantListener(boolean debugLogging, boolean freeLapis) {
        this.debugLogging = debugLogging;
        this.freeLapis = freeLapis;
    }

    public void reload(boolean debugLogging, boolean freeLapis) {
        this.debugLogging = debugLogging;
        this.freeLapis = freeLapis;
    }

    // Cache the offers from PrepareItemEnchantEvent so we can read getCost() later.
    private final Map<UUID, EnchantmentOffer[]> pendingOffers = new HashMap<>();

    // Guard against reentrance: setSecondary() inside onPrepareEnchant triggers
    // slotsChanged on the enchanting menu, which re-fires PrepareItemEnchantEvent.
    private boolean injectingLapis = false;

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPrepareEnchant(PrepareItemEnchantEvent event) {
        if (injectingLapis) return;

        EnchantmentOffer[] offers = event.getOffers();
        pendingOffers.put(event.getEnchanter().getUniqueId(), offers);
        if (debugLogging) {
            log.info("[AggroEnchanting2] PrepareItemEnchantEvent offers: "
                    + "[0]=" + (offers[0] != null ? offers[0].getCost() : "null")
                    + " [1]=" + (offers[1] != null ? offers[1].getCost() : "null")
                    + " [2]=" + (offers[2] != null ? offers[2].getCost() : "null"));
        }

        if (freeLapis) {
            injectingLapis = true;
            try {
                ((EnchantingInventory) event.getInventory()).setSecondary(LAPIS_STACK);
            } finally {
                injectingLapis = false;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEnchantItem(EnchantItemEvent event) {
        Player player = event.getEnchanter();
        int slot = event.whichButton(); // 0, 1, or 2

        // Resolve cost from the cached EnchantmentOffer for the clicked slot.
        EnchantmentOffer[] offers = pendingOffers.remove(player.getUniqueId());
        EnchantmentOffer offer = (offers != null && slot >= 0 && slot < offers.length)
                ? offers[slot] : null;

        int requiredLevels = (offer != null) ? offer.getCost() : event.getExpLevelCost();

        if (debugLogging) {
            log.info("[AggroEnchanting2] EnchantItemEvent slot=" + slot
                    + " offerCost=" + (offer != null ? offer.getCost() : "null(fallback)")
                    + " expLevelCost=" + event.getExpLevelCost()
                    + " charging=" + requiredLevels);
        }

        // Charging formula:
        //   Vanilla unconditionally drains (slot + 1) levels after EnchantItemEvent fires,
        //   regardless of what setExpLevelCost is set to.
        //
        //   We set expLevelCost to exactly (slot + 1) so vanilla drains that fixed amount,
        //   then we manually deduct the remainder to reach the full offer cost:
        //
        //     vanillaDrain = slot + 1          (1, 2, or 3)
        //     remaining    = offerCost - vanillaDrain
        //     total drained = vanillaDrain + remaining = offerCost
        //
        //   Example: slot 2, offerCost 30 → vanilla drains 3, we drain 27 = 30 total.
        // Vanilla always drains (slot + 1) levels regardless of setExpLevelCost.
        int vanillaDrain = slot + 1;
        event.setExpLevelCost(vanillaDrain);

        // Vanilla will drain vanillaDrain levels; we cover the rest to hit requiredLevels exactly.
        int remaining = requiredLevels - vanillaDrain;
        int newLevel = Math.max(0, player.getLevel() - remaining);
        player.setLevel(newLevel);
        // Reset progress bar so it doesn't show stale partial-XP.
        player.setExp(0f);
    }

    // Restore lapis after vanilla consumes it so the slot never appears empty.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnchantItemRestore(EnchantItemEvent event) {
        if (!freeLapis) return;
        ((EnchantingInventory) event.getInventory()).setSecondary(LAPIS_STACK);
    }

    // Prevent players from taking lapis out of the enchanting table secondary slot.
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!freeLapis) return;
        if (event.getInventory().getType() != InventoryType.ENCHANTING) return;

        // Slot 1 is the lapis (secondary) slot in the enchanting table.
        if (event.getRawSlot() == 1) {
            event.setCancelled(true);
            return;
        }

        // Also block shift-clicking lapis from the player's inventory into
        // (or more importantly out of) the enchanting table.
        if (event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            ItemStack clicked = event.getCurrentItem();
            if (clicked != null && clicked.getType() == Material.LAPIS_LAZULI) {
                event.setCancelled(true);
            }
        }
    }
}
