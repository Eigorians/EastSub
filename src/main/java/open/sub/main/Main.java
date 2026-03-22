package open.sub.main;

import java.util.ArrayList;
import java.util.List;

import open.sub.bagpipe.BagpipeListener;
import open.sub.ball.SoccerBallCommand;
import open.sub.ball.events.BallDeathListener;
import open.sub.ball.events.BallHoldListener;
import open.sub.ball.events.BallKickListener;
import open.sub.banzaiitems.BanzaiCommand;
import open.sub.banzaiitems.BanzaiEntityManager;
import open.sub.banzaiitems.listner.BanzaiItemListner;
import open.sub.buckshot.BuckShotManager;
import open.sub.dice.RollingDice;
import open.sub.dice.Takarakuji;
import open.sub.dice.Textevent;
import open.sub.pachinko.PachinkoListener;
import open.sub.pachinko.PachinkoManager;
import open.sub.pachinko.PachinkoShootListener;
import open.sub.pachinko.Pachinko_Command;
import open.sub.senkou.SenkoCommand;
import open.sub.senkou.SenkoPlugin;
import open.sub.suiri.BuildGrokChat;
import open.sub.transform.Blockevent;
import open.sub.transform.Savelocations;
import open.sub.transform.Transformation;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.checkerframework.checker.units.qual.N;

public class Main extends JavaPlugin {

	private static Main instance;
	private Config config;
	private BuildGrokChat grokChat;

	private final List<ItemDisplay> displays = new ArrayList<>();
	private boolean broadcast = false;

	@Override
	public void onEnable() {
		instance = this;
		this.config = new Config(this);

		// 各モジュールのセットアップ
		setupModules();

		getLogger().info("すべてのコンポーネントの登録が完了しました。");
	}

	@Override
	public void onDisable() {
		removeDisplays();
		cancelBlockTasks();
		BuckShotManager.endGame();

		if (grokChat != null) {
			grokChat.shutdown();
			getLogger().info("Grokプラグイン終了や！");
		}
	}

	private void setupModules() {
		// 1. コマンド登録
		registerCommand("dice", new RollingDice());
		registerCommand("takarakuji", new Takarakuji());

		Transformation trans = new Transformation();
		registerCommand("transform", trans, trans);


		// 2. 複合モジュール (コマンド + イベント)
		setupSoccerBall();
		setupPachinko();
		setupAI();
		setupSenko();
		setupBanzaiItem();

		// 3. 単独イベントリスナー
		registerEvents(new Textevent());
		registerEvents(new Blockevent());
		registerEvents(new BagpipeListener());

		// 4. マネージャー初期化
		try {
			new BuckShotManager(this);
		} catch (Exception e) {
			getLogger().severe("BuckShotManagerの初期化に失敗しました: " + e.getMessage());
		}
	}

	private void setupSoccerBall() {
		try {
			SoccerBallCommand cmd = new SoccerBallCommand();
			registerCommand("soccerball", cmd, cmd);
			registerEvents(new BallKickListener(this), new BallDeathListener(this), new BallHoldListener(this));
		} catch (Exception e) {
			getLogger().severe("SoccerBallの登録に失敗しました: " + e.getMessage());
		}
	}

	private void setupPachinko() {
		try {
			PachinkoManager manager = new PachinkoManager(this);
			registerCommand("pachinko", new Pachinko_Command(manager));
			registerEvents(new PachinkoListener(manager), new PachinkoShootListener(manager));
		} catch (Exception e) {
			getLogger().severe("Pachinkoの登録に失敗しました: " + e.getMessage());
		}
	}

	private void setupAI() {
		try {
			grokChat = new BuildGrokChat(this);
			registerCommand("ai", grokChat);
			getLogger().info("AIプラグイン起動や！");
		} catch (Exception e) {
			getLogger().severe("AIプラグインの登録に失敗しました: " + e.getMessage());
		}
	}

	private void setupSenko() {
		try {
			SenkoPlugin senko = new SenkoPlugin(this);
			registerCommand("senko", new SenkoCommand(this));
			registerEvents(senko);
			Bukkit.getScheduler().runTask(this, () -> {
				senko.registerRecipe();
				getLogger().info("線香花火レシピを追加しました！");
			});
		} catch (Exception e) {
			getLogger().severe("Senkoの登録に失敗しました: " + e.getMessage());
		}
	}

	private void setupBanzaiItem() {
		try {
			getServer().getPluginManager().registerEvents(new BanzaiItemListner(), this);
			BanzaiCommand banzaiCommand = new BanzaiCommand();
			BanzaiEntityManager.init(this);
			if (getCommand("banzaiitem") != null) {
				// Executor (実行) と TabCompleter (補完) の両方をセット
				getCommand("banzaiitem").setExecutor(banzaiCommand);
				getCommand("banzaiitem").setTabCompleter(banzaiCommand);
			}

			Bukkit.getScheduler().runTask(this, () -> {
				getLogger().info("万歳アイテム");
			});
		} catch (Exception e) {
			getLogger().severe("万歳アイテムの登録に失敗しました: " + e.getMessage());
		}
	}

	// --- ユーティリティメソッド ---

	/**
	 * コマンドを安全に登録し、必要に応じてTabCompleterも設定します。
	 */
	private void registerCommand(String name, org.bukkit.command.CommandExecutor executor) {
		registerCommand(name, executor, null);
	}

	private void registerCommand(String name, org.bukkit.command.CommandExecutor executor, org.bukkit.command.TabCompleter completer) {
		PluginCommand cmd = getCommand(name);
		if (cmd != null) {
			cmd.setExecutor(executor);
			if (completer != null) {
				cmd.setTabCompleter(completer);
			}
		} else {
			getLogger().warning("コマンド /" + name + " が plugin.yml に登録されていません。");
		}
	}

	/**
	 * 複数のリスナーをまとめて登録します。
	 */
	private void registerEvents(Listener... listeners) {
		for (Listener listener : listeners) {
			getServer().getPluginManager().registerEvents(listener, this);
		}
	}

	private void removeDisplays() {
		displays.stream().filter(java.util.Objects::nonNull).forEach(ItemDisplay::remove);
		displays.clear();
	}

	private void cancelBlockTasks() {
		Blockevent.map.values().forEach(Savelocations::canceltask);
	}

	// --- Getter / Setter ---

	public static Main getInstance() { return instance; }
	public Config getPluginConfig() { return config; }
	public List<ItemDisplay> getDisplays() { return displays; }
	public boolean isBroadcastEnabled() { return broadcast; }
	public void setBroadcast(boolean value) { this.broadcast = value; }
}