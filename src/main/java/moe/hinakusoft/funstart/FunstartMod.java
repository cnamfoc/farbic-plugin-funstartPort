package moe.hinakusoft.funstart;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FunstartMod implements ModInitializer {
	public static final String MOD_ID = "funstart";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static FunstartMod instance;

	public static FunstartMod getInstance() {
		return instance;
	}

	@Override
	public void onInitialize() {
		instance = this;
		LOGGER.info("Funstart fabric mod initialized");
	}
}
