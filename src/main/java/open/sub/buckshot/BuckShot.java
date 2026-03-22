package open.sub.buckshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CrossbowMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.bukkit.scoreboard.Team;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.md_5.bungee.api.ChatColor;
import open.sub.buckshot.utils.ActionBarUtils;
import open.sub.buckshot.utils.DisplayUtil;
import open.sub.buckshot.utils.ItemDisplayAbovePlayer;
import open.sub.main.Main;

public class BuckShot {

	private final Team team;
	private final List<Boolean> bullets;
	private final Random random = new Random();

	private final List<Player> players = new ArrayList<>();
	private int currentTurnIndex = 0;

	public final World world;

	private int itemcount = 2;

	private Scoreboard scoreboard; // スコアボードをクラス変数として保持
	private Objective healthObjective; // 体力表示用のObjective

	DisplayUtil display = new DisplayUtil();

	private int maxplayercount;

	ItemDisplayAbovePlayer itemdisplay = new ItemDisplayAbovePlayer();;

	private int turncount = 0;

	boolean isend = false;

	public static List<Player> chained = new ArrayList<Player>();

	private TextComponent save;

	HashMap<UUID, GameMode> mode = new HashMap<UUID, GameMode>();

	List<String> scorelist = new ArrayList<String>();

	BukkitTask itemtask;

	public BuckShot(Team team, World world) {
		this.team = team;
		this.bullets = new ArrayList<>(Collections.nCopies(BuckShotManager.bulletsize, false));
		this.world = world;
		if (world != null && Boolean.TRUE.equals(world.getGameRuleValue(GameRules.NATURAL_HEALTH_REGENERATION))) {
			world.setGameRule(GameRules.NATURAL_HEALTH_REGENERATION, false);
		}
		Scoreboard();
		refreshPlayers();
		maxplayercount = players.size();
		itemcount = maxplayercount / 2;
		BuckShotManager.bulletsize = 3 + maxplayercount;
		for (Player player : players) {
			player.setHealth(20);
			player.setSaturation(20);
			mode.put(player.getUniqueId(), player.getGameMode());
			player.setGameMode(GameMode.ADVENTURE);
			player.setScoreboard(scoreboard); // スコアボードをプレイヤーに設定
			BuckShotItems.removeBuckShotItems(player);
		}
		updatePlayerHealth();
		display.createDisplay(BuckShotManager.getCenterLocation(world));
		refillBullets();
		nextTurn();
		giveitems();
		try {
			setitemdisplay();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	private void setitemdisplay() {
		itemtask = new BukkitRunnable() {
			@Override
			public void run() {
				for (Player player : players) {
					itemdisplay.updateItemDisplays(player);
				}
			}
		}.runTaskTimer(Main.getInstance(), 0L, 4L);
	}

	public ItemStack createLoadedCrossbow() {
		ItemStack crossbow = new ItemStack(Material.CROSSBOW, 1);
		CrossbowMeta meta = (CrossbowMeta) crossbow.getItemMeta();
		if (meta != null) {
			meta.displayName(
					Component.text("【クロスボウ】", NamedTextColor.RED)
							.append(Component.text("残弾数: " + bullets.size() + "発", NamedTextColor.YELLOW)));
			meta.setUnbreakable(false);
			crossbow = BuckShotItems.setMeta(crossbow);
			crossbow.setItemMeta(meta);
		}
		return crossbow;
	}

	public boolean getNextBullet() {
		return bullets.get(0);
	}

	@SuppressWarnings("deprecation")
	public void Scoreboard() {
		ScoreboardManager manager = Bukkit.getScoreboardManager();
		if (manager != null) {
			this.scoreboard = manager.getNewScoreboard();
			// "dummy"基準でObjectiveを作成
			this.healthObjective = scoreboard.registerNewObjective("playerHealth", "dummy", "§c体力");
			this.healthObjective.setDisplaySlot(DisplaySlot.SIDEBAR); // サイドバーに表示
		}
	}

	public void updatePlayerHealth() {
		for (String score : scorelist) {
			scoreboard.resetScores(score);
		}
		scorelist.clear(); // リストをクリアして重複を防ぐ

		for (Player player : players) {
			if (healthObjective != null && player != null && player.isOnline()) {
				// 既存のスコアをクリア（必要に応じて）

				try {
					int count = (int) (player.getHealth() / BuckShotManager.damage); // ハートの数
					String hearts = player.getName() + " " + ChatColor.RED; // プレイヤー名 + スペース
					if (getCurrentPlayer().equals(player)) {
						hearts = "・" + hearts;
					}
					for (int i = 0; i < count; i++) {
						hearts = hearts + "⚡";
					}
					String scoreEntry = hearts.toString();
					healthObjective.getScore(scoreEntry).setScore(1); // スコアボードに表示
					scorelist.add(scoreEntry); // リストに追加
				} catch (Exception e) {
					Bukkit.getLogger().severe("プレイヤー " + player.getName() + " のスコア更新に失敗: " + e.getMessage());
				}
			}
		}

	}

	public void refreshPlayers() {
		synchronized (players) {
			players.clear();
			for (String name : team.getEntries()) {
				Player p = Bukkit.getPlayer(name);
				if (p != null) {
					players.add(p);
				}
			}
			Collections.shuffle(players, random);
			currentTurnIndex = 0;
		}
	}

	public Player getCurrentPlayer() {
		synchronized (players) {
			return players.isEmpty() ? null : players.get(currentTurnIndex);
		}
	}

	public boolean shoot(boolean self) {
		boolean bullet;
		synchronized (bullets) {
			bullet = bullets.remove(0);
			if (bullets.isEmpty()) {
				refillBullets();
			}
		}
		if (!bullet) {
			if (self) {
				giveCrossbowToCurrentPlayer();
				return bullet;
			}
		}
		nextTurn();
		return bullet;
	}

	public void nextTurn() {
		new BukkitRunnable() {
			@Override
			public void run() {
				try {
					if (!isend) {
						synchronized (players) {
							if (players.size() <= 1) {
								return;
							}
							currentTurnIndex = (currentTurnIndex + 1) % players.size();
						}
					}
					Player current = getCurrentPlayer();
					if (current != null) {
						// 拘束されている場合、スキップして拘束解除
						if (chained.contains(current)) {
							chained.remove(current); // 1ターン休み終了
							Bukkit.broadcast(Component.text("§7[システム] §a" + current.getName() + "§fの拘束が解除された"));
							nextTurn(); // 次のプレイヤーに進む
							return;
						}
						for (Player p : players) {
							ActionBarUtils.sendActionBar(p, "§e【ターン通知】§f現在のターンは §a" + current.getName() + " §fです");
						}
						if (turncount >= maxplayercount) {
							giveitems();
						}
						turncount = turncount + 1;
						giveCrossbowToCurrentPlayer();
					}
				} catch (Exception e) {
					cancel();
				}
				updatePlayerHealth();
			}
		}.runTaskLater(Main.getInstance(), 40L);
	}

	public void handcuffPlayer(Player target) {
		if (!chained.contains(target)) {
			chained.add(target);
			target.addPotionEffect(new PotionEffect(
					PotionEffectType.SLOWNESS,
					20,
					255,
					false,
					false));
		}
	}

	public boolean iseend() {
		if (!isend) {
			synchronized (players) {
				if (players.size() <= 1) {
					if (players.size() == 1) {
						Player winner = players.get(0);
						Bukkit.getServer().broadcast(Component.text("§a" + winner.getName() + " が最後の生存者です"));
					}
					endGame();
					return true;
				}
				currentTurnIndex = (currentTurnIndex + 1) % players.size();
			}
		}
		return false;
	}

	public void updatedisplay() {
		display.setMessageNodelay(bullets.size(), save);
	}

	private void giveitems() {
		for (Player player : players) {
			for (ItemStack item : BuckShotManager.buckShotItems.getItem(itemcount)) {
				player.getInventory().addItem(item);
			}
		}
		turncount = 0;
	}

	public void endGame() {
		if (team != null) {
			team.unregister();
		}
		if (world != null) {
			world.setGameRule(GameRules.NATURAL_HEALTH_REGENERATION, true);
		}

		for (Player player : players) {
			BuckShotItems.removeBuckShotItems(player);
			player.setGameMode(mode.get(player.getUniqueId()));
		}
		display.remove();
		chained.clear(); // 拘束リストをクリア
		if (scoreboard != null) {
			for (String score : scorelist) {
				scoreboard.resetScores(score);
			}
		}
		if (healthObjective != null) {
			healthObjective.unregister();
		}
		itemtask.cancel();
		itemdisplay.removeAll();
		BuckShotManager.game = null;
	}

	public void giveCrossbowToCurrentPlayer() {
		Player current = getCurrentPlayer();
		if (current != null) {
			ItemStack crossbow = createLoadedCrossbow();
			current.getInventory().addItem(crossbow);
			ItemStack arrow = new ItemStack(Material.ARROW);
			arrow = BuckShotItems.setMeta(arrow);
			current.getInventory().addItem(arrow);
			current.playSound(current.getLocation(), Sound.ENTITY_ITEM_PICKUP, 3F, 0.8F);
			ActionBarUtils.sendActionBar(current, "§eあなたの番だ");
		}
	}

	public void removePlayer(Player player) {
		synchronized (players) {
			int index = players.indexOf(player);
			if (index == -1)
				return;
			players.remove(index);
			if (index < currentTurnIndex) {
				currentTurnIndex--;
			} else if (index == currentTurnIndex && !players.isEmpty()) {
				currentTurnIndex = currentTurnIndex % players.size();
			}
			itemdisplay.removePlayer(player);
			BuckShotItems.removeBuckShotItems(player);
		}
		player.setGameMode(mode.get(player.getUniqueId()));
	}

	public List<Player> getPlayers() {
		synchronized (players) {
			return new ArrayList<>(players);
		}
	}

	private void refillBullets() {
		synchronized (bullets) {
			bullets.clear();
			int min = Math.max(0, (BuckShotManager.bulletsize / 2));
			int max = Math.min(BuckShotManager.bulletsize, (BuckShotManager.bulletsize / 2) + 1);
			int trueCount = random.nextInt((max - min) + 1) + min;
			List<Integer> indices = new ArrayList<>();
			for (int i = 0; i < BuckShotManager.bulletsize; i++) {
				indices.add(i);
				bullets.add(false);
			}
			Collections.shuffle(indices, random);
			for (int i = 0; i < trueCount; i++) {
				bullets.set(indices.get(i), true);
			}
			int falseCount = BuckShotManager.bulletsize - trueCount;
			TextComponent text = Component.text("■".repeat(falseCount), NamedTextColor.GRAY)
					.append(Component.text("■".repeat(trueCount), NamedTextColor.RED));
			save = text;
			display.setMessage(bullets.size(), text);
			for (Player player : players) {
				player.getWorld().playSound(player.getLocation(), Sound.BLOCK_IRON_DOOR_OPEN, 3.0f, 0.5f);
			}
		}
	}

	public List<Boolean> getBullets() {
		synchronized (bullets) {
			return new ArrayList<>(bullets);
		}
	}

	public boolean extractNextBullet() {
		synchronized (bullets) {
			if (bullets.isEmpty()) {
				return false; // 弾がない場合はfalseを返す
			}
			boolean bullet = bullets.remove(0); // 先頭の弾を取り出す
			updatedisplay();
			if (bullets.isEmpty()) {
				refillBullets(); // リストが空なら補充
			} else {
				display.setMessageNodelay(bullets.size(), save);
			}
			return bullet; // 実包(true)または空包(false)を返す
		}
	}
}