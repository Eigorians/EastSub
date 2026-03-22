package open.sub.dice;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.Arrays;
import java.util.List;

import javax.imageio.ImageIO;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.util.Vector;

import net.md_5.bungee.api.ChatColor;
import open.sub.buckshot.utils.BroadcastUtil;
import open.sub.main.Config;
import open.sub.main.Main;

@SuppressWarnings("deprecation")
public class RollingDice implements CommandExecutor, TabCompleter {

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if (sender instanceof Player) {
			Player player = (Player) sender;
			if (args.length == 0) {
				Location loc = player.getLocation().add(0, 1, 0); // プレイヤーの1ブロック上の位置

				ItemDisplay itemDisplay = (ItemDisplay) player.getWorld().spawnEntity(loc, EntityType.ITEM_DISPLAY);
				itemDisplay.setItemStack(DiceUtils.dice);

				// サイコロを飛ばす初期速度（プレイヤーの向きに応じた方向）
				Vector direction = player.getLocation().getDirection().normalize().multiply(1.5);
				new RollDiceTask(itemDisplay, direction, player).runTaskTimer(Main.getInstance(), 0L, 1L); // 1ティックごとに更新
			} else {

				if (args[0].equals("yes")) {
					BroadcastUtil.broadcastMessage(player.getName() + ": " + ChatColor.GREEN + "やります！");
				} else if (args[0].equals("no")) {
					BroadcastUtil.broadcastMessage(player.getName() + ": " + ChatColor.GREEN + "やりません");
				}

				if (args[0].equals("aaa")) {
					PlayerProfile profile = player.getPlayerProfile();
					ItemStack head = new ItemStack(Material.PLAYER_HEAD);
					SkullMeta meta = (SkullMeta) head.getItemMeta();
					meta.setOwnerProfile(profile);
					head.setItemMeta(meta);
					player.getInventory().setItemInMainHand(head);
				}

				try {
					Integer c = Integer.parseInt(args[0]);
					if (c < 6) {
						for (int i = 0; i < c; i++) {
							Location loc = player.getLocation().add(0, 1, 0); // プレイヤーの1ブロック上の位置

							ItemDisplay itemDisplay = (ItemDisplay) player.getWorld().spawnEntity(loc,
									EntityType.ITEM_DISPLAY);
							itemDisplay.setItemStack(DiceUtils.dice);

							// プレイヤーの視線方向を取得
							Vector direction = player.getLocation().getDirection().normalize().multiply(1.5);

							// 左右方向にずらすためのランダムなオフセットを生成
							double offset = Math.random() * 0.5 - 0.25; // -0.25から0.25の範囲でランダムな値を生成
							Vector right = player.getLocation().getDirection().crossProduct(new Vector(0, 1, 0))
									.normalize().multiply(offset);

							// 発射方向を決定
							Vector finalDirection = direction.add(right);

							// RollDiceTaskでサイコロを転がす
							new RollDiceTask(itemDisplay, finalDirection, player).runTaskTimer(Main.getInstance(), 0L,
									1L);
						}
						return true;
					}
				} catch (Exception e) {
				}
				if (!player.isOp()) {
					return false;
				}

				args[0] = args[0].toLowerCase();

				if (args[0].equals("head")) {
					PlayerProfile profile = player.getPlayerProfile();
					ItemStack head = new ItemStack(Material.PLAYER_HEAD);
					SkullMeta meta = (SkullMeta) head.getItemMeta();
					meta.setOwnerProfile(profile);
					head.setItemMeta(meta);
					Config.setconfig("head", head);
					player.getInventory().setItemInMainHand(head);
					DiceUtils.dice = head;
				} else if (args[0].equals("broadcast")) {
					Main.getInstance().setBroadcast(!Main.getInstance().isBroadcastEnabled());
					if (Main.getInstance().isBroadcastEnabled()) {
						player.sendMessage("broadcast on");
					} else {
						player.sendMessage("broadcast off");
					}
				}
			}
		}
		return false;
	}

	public BufferedImage makeImageTransparent(URL skinUrl, String outputPath) {
		try {
			// URLから画像を読み込む
			BufferedImage originalImage = ImageIO.read(skinUrl);
			int width = originalImage.getWidth();
			int height = originalImage.getHeight();

			// 透明な画像を作成するためのBufferedImage
			BufferedImage transparentImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g2d = transparentImage.createGraphics();

			// 透明度を設定
			g2d.drawImage(originalImage, 0, 0, null);
			g2d.dispose();

			// 全てのピクセルを完全に透明にする
			for (int y = 0; y < height; y++) {
				for (int x = 0; x < width; x++) {
					int rgba = transparentImage.getRGB(x, y);
					int alpha = 0; // アルファ値を0に設定（完全に透明）
					int newRGBA = (alpha << 24) | (rgba & 0x00FFFFFF); // 新しいピクセル値
					transparentImage.setRGB(x, y, newRGBA);
				}
			}

			// 画像をファイルに保存
			File outputFile = new File(outputPath);
			ImageIO.write(transparentImage, "png", outputFile);
			return transparentImage;
		} catch (IOException e) {
			e.printStackTrace();
		}
		return null;
	}

	public void saveSkinImage(URL skinUrl, String outputPath) {
		try {
			// URLから画像を読み込む
			BufferedImage skinImage = ImageIO.read(skinUrl);

			// 画像をファイルに保存する
			File outputFile = new File(outputPath);
			ImageIO.write(skinImage, "png", outputFile); // "png"は保存する画像のフォーマット
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	public BufferedImage loadSkinFromURL(URL skinUrl) {
		BufferedImage skinImage = null;
		try {
			skinImage = ImageIO.read(skinUrl);
		} catch (IOException e) {
			e.printStackTrace();
		}
		return skinImage;
	}

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
		String[] list = { "head", "broadcast" };
		if (!sender.isOp()) {
			return null;
		}

		return Arrays.asList(list);
	}
}
