package open.sub.banzaiitems;

import io.papermc.paper.event.player.PlayerPickItemEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.ItemStack;

public interface BanzaiItem {
    String getId();
    String Description();
    ItemStack create();
    default boolean israndom_item()  {
        return true;
    }
    // イベントを受け取る窓口
    default void onRightClick(PlayerInteractEvent event){}
    default void onInteractAtEntity(PlayerInteractAtEntityEvent event){}
    default void onLeftClick(PlayerInteractEvent event) {}
    default void onDrop(PlayerDropItemEvent event) {}
    default void onSlotChange(PlayerItemHeldEvent event) {}
    default void onPickUp(PlayerPickItemEvent event) {}
    default void onBlockPlace(BlockPlaceEvent event) {}
}