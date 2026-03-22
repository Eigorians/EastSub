package open.sub.banzaiitems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class BanzaiCommand implements CommandExecutor, TabCompleter {

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("このコマンドはプレイヤーのみ実行可能です。");
            return true;
        }

        // 引数がない場合、または第一引数が "items" ではない場合の処理
        if (args.length == 0 || !args[0].equalsIgnoreCase("items")) {
            player.sendMessage(Component.text("使用法: /banzaiitem items <ID>", NamedTextColor.RED));
            return true;
        }

        // items メソッドのロジックを実行
        executeItemsCommand(player, args);
        return true;
    }

    /**
     * items サブコマンドのメインロジック
     */
    private void executeItemsCommand(Player player, String[] args) {
        if (args.length < 2) {
            String available = String.join("|", BanzaiItemRegistry.getAllIds());
            player.sendMessage(Component.text("使用法: /banzaiitem items <" + available + ">", NamedTextColor.RED));
            return;
        }

        String targetId = args[1].toLowerCase();
        BanzaiItem bItem = BanzaiItemRegistry.ITEMS.get(targetId);

        if (bItem != null) {
            player.getInventory().addItem(bItem.create());
            player.sendMessage(Component.text(targetId + " を入手しました！", NamedTextColor.GREEN));
            player.sendMessage(bItem.Description());
        } else {
            player.sendMessage(Component.text("アイテム '" + targetId + "' は存在しません。", NamedTextColor.RED));
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        // 第一引数の補完 (/banzai [items])
        if (args.length == 1) {
            return List.of("items").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        // 第二引数の補完 (/banzai items [ID])
        if (args.length == 2 && args[0].equalsIgnoreCase("items")) {
            String input = args[1].toLowerCase();
            return BanzaiItemRegistry.getAllIds().stream()
                    .filter(s -> s.startsWith(input))
                    .collect(Collectors.toList());
        }

        return new ArrayList<>();
    }
}