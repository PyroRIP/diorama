package dev.diorama.share;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /diorama-area}, for operators: revealed areas ({@link Areas}) in the dimension they're in.
 * {@code draw} opens their map to draw one; {@code list}, {@code remove <n>} and {@code clear} manage
 * them. Not under {@code /diorama}, which the client's own commands take.
 */
public final class AreaCommand {
	private AreaCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("diorama-area")
			//? if >=1.21.11 {
			.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
			//?} else {
			/*.requires(source -> source.hasPermission(2))
			*///?}
			.then(Commands.literal("draw").executes(AreaCommand::draw))
			.then(Commands.literal("list").executes(AreaCommand::list))
			.then(Commands.literal("show")
				.then(Commands.argument("n", IntegerArgumentType.integer(1)).executes(context ->
					show(context, IntegerArgumentType.getInteger(context, "n")))))
			.then(Commands.literal("remove")
				.then(Commands.argument("n", IntegerArgumentType.integer(1)).executes(context ->
					remove(context, IntegerArgumentType.getInteger(context, "n")))))
			.then(Commands.literal("clear").executes(AreaCommand::clear)));
	}

	private static int draw(CommandContext<CommandSourceStack> context) {
		ServerPlayer player = context.getSource().getPlayer();
		ShareServer share = ShareServer.running();
		if (player == null || share == null) {
			context.getSource().sendFailure(Component.literal("Solo un jugador con Diorama, en un servidor dedicado."));
			return 0;
		}
		ShareProtocol.send(player, new byte[] {(byte) ShareProtocol.AREA_EDIT});
		context.getSource().sendSuccess(() -> Component.literal(
			"Dibuja la zona en el mapa con la herramienta de área y ciérrala para guardarla."), false);
		return 1;
	}

	private static int list(CommandContext<CommandSourceStack> context) {
		ShareServer share = ShareServer.running();
		String dimension = dimension(context);
		List<int[]> shapes = share == null ? List.of() : share.areasIn(dimension);
		if (shapes.isEmpty()) {
			context.getSource().sendSuccess(() -> Component.literal("No hay zonas descubiertas en " + dimension + "."), false);
			return 0;
		}
		context.getSource().sendSuccess(() -> Component.literal("Zonas descubiertas en " + dimension + ":"), false);
		for (int i = 0; i < shapes.size(); i++) {
			int[] shape = shapes.get(i);
			int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
			for (int p = 0; p + 1 < shape.length; p += 2) {
				minX = Math.min(minX, shape[p]);
				maxX = Math.max(maxX, shape[p]);
				minZ = Math.min(minZ, shape[p + 1]);
				maxZ = Math.max(maxZ, shape[p + 1]);
			}
			int n = i + 1;
			int middleX = (minX + maxX) / 2;
			int middleZ = (minZ + maxZ) / 2;
			Component line = Component.literal(n + ". ").append(Component.literal("[" + middleX + ", " + middleZ + "]").withStyle(style -> style
					.withColor(ChatFormatting.AQUA)
					.withClickEvent(new ClickEvent.RunCommand("/diorama-area show " + n))
					.withHoverEvent(new HoverEvent.ShowText(Component.literal("Ver en el mapa")))))
				.append(Component.literal(" " + shape.length / 2 + " puntos, de " + minX + ", " + minZ + " a " + maxX + ", " + maxZ));
			context.getSource().sendSuccess(() -> line, false);
		}
		return shapes.size();
	}

	private static int show(CommandContext<CommandSourceStack> context, int n) {
		ServerPlayer player = context.getSource().getPlayer();
		ShareServer share = ShareServer.running();
		if (player == null || share == null || n > share.areasIn(dimension(context)).size()) {
			context.getSource().sendFailure(Component.literal("No hay zona " + n + " en " + dimension(context) + "."));
			return 0;
		}
		ShareProtocol.send(player, new byte[] {(byte) ShareProtocol.AREA_SHOW, (byte) ((n - 1) >> 8), (byte) (n - 1)});
		return 1;
	}

	private static int remove(CommandContext<CommandSourceStack> context, int n) {
		ShareServer share = ShareServer.running();
		String dimension = dimension(context);
		if (share == null || !share.removeArea(dimension, n - 1)) {
			context.getSource().sendFailure(Component.literal("No hay zona " + n + " en " + dimension + "."));
			return 0;
		}
		context.getSource().sendSuccess(() -> Component.literal("Zona " + n + " quitada de " + dimension + "."), true);
		return 1;
	}

	private static int clear(CommandContext<CommandSourceStack> context) {
		ShareServer share = ShareServer.running();
		String dimension = dimension(context);
		if (share == null) {
			return 0;
		}
		share.clearAreas(dimension);
		context.getSource().sendSuccess(() -> Component.literal("Quitadas todas las zonas de " + dimension + "."), true);
		return 1;
	}

	private static String dimension(CommandContext<CommandSourceStack> context) {
		return context.getSource().getLevel().dimension().identifier().toString();
	}
}
