package open.sub.main;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

public class CustomConfig {

	private Plugin plugin;
	private String file;
	private File configFile;
	private FileConfiguration config = null;

	public CustomConfig(Plugin plugin) {
		this(plugin, "config.yml");
	}

	public CustomConfig(Plugin plugin, String fileName) {
		this.plugin = plugin;
		this.file = fileName;
		this.configFile = new File(plugin.getDataFolder(), this.file);
	}

	public void saveDefaultConfig() {
		if (!this.configFile.exists()) {
			this.plugin.saveResource(this.file, false);
		}
	}

	public void reloadConfig() {
		this.config = YamlConfiguration.loadConfiguration(this.configFile);

		InputStream defConfigStream = this.plugin.getResource(this.file);
		if (defConfigStream == null) {
			return;
		}

		this.config.setDefaults(
				YamlConfiguration.loadConfiguration(new InputStreamReader(defConfigStream, StandardCharsets.UTF_8)));
	}

	public FileConfiguration getConfig() {
		if (this.config == null) {
			reloadConfig();
		}
		return this.config;
	}

	public void saveConfig() {
		if (this.config == null) {
			return;
		}
		try {
			getConfig().save(this.configFile);
		} catch (IOException ex) {
			this.plugin.getLogger().log(Level.SEVERE, "Could not save config to " + this.configFile, ex);
		}
	}
}
