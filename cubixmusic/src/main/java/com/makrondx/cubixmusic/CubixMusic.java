package com.makrondx.cubixmusic;

import com.makrondx.cubixmusic.config.CubixConfig;
import com.makrondx.cubixmusic.library.MusicLibrary;
import com.makrondx.cubixmusic.online.MusicApiManager;
import com.makrondx.cubixmusic.playlist.PlaylistManager;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CubixMusic implements ModInitializer {
	public static final String MOD_ID = "cubixmusic";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("========================================");
		LOGGER.info("  CUBIX MUSIC v1.0.0");
		LOGGER.info("  Your Music. Your Minecraft. Your Cubix.");
		LOGGER.info("  Developed by MakronDX");
		LOGGER.info("========================================");

		CubixConfig.load();
		MusicApiManager.get();
		PlaylistManager.get();
		MusicLibrary.get();

		LOGGER.info("Cubix Music common initialization complete");
	}
}
