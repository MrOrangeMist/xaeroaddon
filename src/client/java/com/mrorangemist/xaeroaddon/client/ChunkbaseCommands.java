package com.mrorangemist.xaeroaddon.client;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class ChunkbaseCommands {

	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
				ClientCommands.literal("chunkbase")
						.then(ClientCommands.argument("seed", LongArgumentType.longArg()).executes(ctx -> {
							long seed = LongArgumentType.getLong(ctx, "seed");
							ChunkbaseState.get().setSeed(seed);
							feedback(ctx, "Chunkbase включён. Сид: " + seed + ". Открой карту (M) — структуры отмечены.");
							return com.mojang.brigadier.Command.SINGLE_SUCCESS;
						}))
						.then(ClientCommands.literal("off").executes(ctx -> {
							ChunkbaseState.get().clear();
							feedback(ctx, "Chunkbase выключен.");
							return com.mojang.brigadier.Command.SINGLE_SUCCESS;
						}))
						.then(ClientCommands.literal("settings").executes(ctx -> {
							Minecraft mc = ctx.getSource().getClient();
							mc.execute(() -> mc.setScreenAndShow(new ChunkbaseScreen()));
							return com.mojang.brigadier.Command.SINGLE_SUCCESS;
						}))
		));
	}

	private static void feedback(CommandContext<net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource> ctx, String message) {
		ctx.getSource().sendFeedback(Component.literal(message));
	}

	private ChunkbaseCommands() {
	}
}
