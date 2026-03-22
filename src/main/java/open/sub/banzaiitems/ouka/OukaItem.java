package open.sub.banzaiitems.ouka;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import open.sub.banzaiitems.BanzaiItem;
import open.sub.banzaiitems.BanzaiItemUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public class OukaItem implements BanzaiItem {

    private final int MAX_AMMO = 10;

    @Override
    public String getId() { return "ouka"; }

    public String Description() {
        return """
                【特殊攻撃機 桜花】
                機首に大型爆薬を搭載した有人誘導兵器。
                \s
                ・右クリック - 地面に桜花を設置し、搭乗します。
                ・特攻 - 敵軍の拠点を完膚なきまでに破壊します。""";
    }

    @Override
    public ItemStack create() {
        ItemStack item = new ItemStack(Material.BLAZE_ROD);
        item.editMeta(meta -> {
            meta.setItemModel(NamespacedKey.fromString("eastcompany:" + getId()));
            meta.displayName(Component.text("桜花", NamedTextColor.WHITE)
                    .decoration(TextDecoration.ITALIC, false));
        });
        BanzaiItemUtil.applyTag(item, getId());
        return item;
    }
    @Override
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null) return;
        Player player = event.getPlayer();
        if (player.getVehicle() != null) return;

        Location spawnLoc = event.getClickedBlock().getLocation().add(0.5, 1.0, 0.5);
        spawnLoc.setYaw(player.getLocation().getYaw());

        OukaVehicle fighter = new OukaVehicle(spawnLoc, player);
        OukaManager.getInstance().addFighter(fighter);
    }
}