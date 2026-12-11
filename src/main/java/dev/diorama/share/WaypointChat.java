package dev.diorama.share;

import dev.diorama.waypoint.WaypointLine;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;

/**
 * On the server: a chat message that carries a shared waypoint ({@link WaypointLine}) goes out as
 * a readable line instead, by translation key, so a chat formatter such as Lightning Text can
 * restyle it ({@code pyro_messages.json}). Its "[Añadir]" link runs Diorama's client command.
 */
public final class WaypointChat {
	static final String SHARED = "message.diorama.waypoint_shared";
	static final String ADD = "message.diorama.waypoint_add";
	static final String ADD_HOVER = "message.diorama.waypoint_add_hover";

	private WaypointChat() {
	}

	/** False when the message was a shared waypoint, which this sent in its place. */
	public static boolean allow(PlayerChatMessage message, ServerPlayer sender) {
		Optional<WaypointLine.Shared> found = WaypointLine.parse(message.signedContent());
		if (found.isEmpty()) {
			return true;
		}
		WaypointLine.Shared shared = found.get();
		int y = shared.y() != null ? shared.y() : sender.getBlockY();
		String command = "/diorama waypoint add " + shared.x() + " " + y + " " + shared.z() + " " + shared.colorIndex()
			+ " \"" + shared.dimension() + "\" \"" + shared.initials() + "\" " + shared.name();
		Component link = Component.translatableWithFallback(ADD, "[Añadir]").withStyle(style -> style
			.withColor(ChatFormatting.GREEN)
			.withClickEvent(new ClickEvent.RunCommand(command))
			.withHoverEvent(new HoverEvent.ShowText(Component.translatableWithFallback(ADD_HOVER, "Añadir %s a tus waypoints", shared.name()))));
		Component name = Component.literal(shared.name()).withStyle(ChatFormatting.values()[Math.min(15, shared.colorIndex())]);
		Component line = Component.translatableWithFallback(SHARED, "%s compartió el punto %s en %s, %s, %s %s",
			sender.getDisplayName(), name, shared.x(), y, shared.z(), link);
		sender.level().getServer().getPlayerList().broadcastSystemMessage(line, false);
		return false;
	}
}
