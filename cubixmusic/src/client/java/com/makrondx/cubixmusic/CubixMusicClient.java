package com.makrondx.cubixmusic;

import com.makrondx.cubixmusic.artwork.ArtworkCache;
import com.makrondx.cubixmusic.config.CubixConfig;
import com.makrondx.cubixmusic.download.DownloadManager;
import com.makrondx.cubixmusic.equalizer.Equalizer;
import com.makrondx.cubixmusic.gui.screens.CubixHomeScreen;
import com.makrondx.cubixmusic.library.MusicLibrary;
import com.makrondx.cubixmusic.lyrics.LyricsManager;
import com.makrondx.cubixmusic.player.MusicPlayer;
import com.makrondx.cubixmusic.visualizer.Visualizer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CubixMusicClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("cubixmusic-client");
	private static KeyMapping openPlayerKey;

	@Override
	public void onInitializeClient() {
		LOGGER.info("Cubix Music Client starting...");

		CubixConfig.load();
		MusicPlayer.get();
		Equalizer.get();
		Visualizer.get();
		LyricsManager.get();
		ArtworkCache.get();
		DownloadManager.get();

		// Background library scan
		new Thread(() -> {
			try {
				MusicLibrary.get().scanLibrary();
				LOGGER.info("Local music library scanned");
			} catch (Exception e) {
				LOGGER.error("Library scan error", e);
			}
		}, "Cubix-LibraryScan").start();

		openPlayerKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.cubixmusic.open",
			GLFW.GLFW_KEY_M,
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath("cubixmusic", "general"))
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openPlayerKey.consumeClick()) {
				if (client.player != null) {
					client.setScreen(new CubixHomeScreen());
				}
			}
		});

		LOGGER.info("Cubix Music ready — Press [M] to open");
	}
}
