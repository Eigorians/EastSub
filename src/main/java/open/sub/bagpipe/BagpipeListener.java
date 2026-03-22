package open.sub.bagpipe;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import open.sub.main.Main;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.FileReader;
import java.io.Reader;
import java.lang.reflect.Type;
import java.util.*;

public class BagpipeListener implements Listener {

    // プレイヤーごとのクールダウン管理 (UUID, 解除されるシステム時刻)
    private final HashMap<UUID, Long> cooldowns = new HashMap<>();


    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        // 棒を持って右クリックしたかチェック
        if (item == null || item.getType() != Material.STICK) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) return;

        String displayName = item.getItemMeta().getDisplayName();
        long currentTime = System.currentTimeMillis();

        // クールダウン中かチェック
        if (cooldowns.containsKey(player.getUniqueId())) {
            if (currentTime < cooldowns.get(player.getUniqueId())) {
                // まだディレイ時間内の場合は何もしない（メッセージを出してもOK）
                return;
            }
        }

        // 名前判定と実行
        if (displayName.equals("british")) {
            // 音声再生 (Namespace:SoundName, カテゴリ, 音量, ピッチ)
            player.playSound(player.getLocation(), "eastcompany:british", 1.0f, 1.0f);
            cooldowns.put(player.getUniqueId(), currentTime + (13 * 1000));

        } else if (displayName.equals("scotland")) {
            player.playSound(player.getLocation(), "eastcompany:scotland", 1.0f, 1.0f);
            cooldowns.put(player.getUniqueId(), currentTime + (9500));
        }
    }
}