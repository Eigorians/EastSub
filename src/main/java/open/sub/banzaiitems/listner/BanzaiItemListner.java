package open.sub.banzaiitems.listner;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import open.sub.banzaiitems.BanzaiEntityManager;
import open.sub.banzaiitems.BanzaiItem;
import open.sub.banzaiitems.BanzaiItemRegistry;
import open.sub.main.Main;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;

import java.util.Random;

public class BanzaiItemListner implements Listener {

    private final Random random = new Random();

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        // オフハンド除外
        if (event.getHand() == EquipmentSlot.OFF_HAND) return;

        ItemStack item = event.getItem();
        if (item == null) return;
        BanzaiItem banzaiItem = BanzaiItemRegistry.get(item);
        if (banzaiItem == null) return;

        // 感圧版などの物理干渉を除外
        if (event.getAction() == Action.PHYSICAL) return;

        // 右クリック・左クリックの振り分け
        if (event.getAction().name().contains("RIGHT")) {
            banzaiItem.onRightClick(event);
        } else if (event.getAction().name().contains("LEFT")) {
            banzaiItem.onLeftClick(event);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        ItemStack droppedItem = event.getItemDrop().getItemStack();
        BanzaiItem banzaiItem = BanzaiItemRegistry.get(droppedItem);
        if (banzaiItem == null) return;

        banzaiItem.onDrop(event);
    }

    @EventHandler
    public void onSlotChange(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        ItemStack previousItem = player.getInventory().getItem(event.getPreviousSlot());

        BanzaiItem banzaiItem = BanzaiItemRegistry.get(previousItem);
        if (banzaiItem == null) return;

        banzaiItem.onSlotChange(event);
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        ItemStack item = event.getItemInHand();
        BanzaiItem banzaiItem = BanzaiItemRegistry.get(item);
        if (banzaiItem == null) return;

        banzaiItem.onBlockPlace(event);
    }

}