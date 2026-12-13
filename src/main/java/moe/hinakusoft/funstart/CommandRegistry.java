package moe.hinakusoft.funstart;

import moe.hinakusoft.funstart.command.FsshopCommand;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

public final class CommandRegistry {
	private CommandRegistry() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) ->
			FsshopCommand.register(dispatcher));
	}
}