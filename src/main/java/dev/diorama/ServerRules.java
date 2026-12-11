package dev.diorama;

import dev.diorama.share.ServerLocks;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * What the server allows minimaps to show. Servers use the chat codes Xaero's Minimap defined,
 * which players and server owners already know, sent in a system message:
 * <ul>
 *   <li>{@link #FAIR_PLAY}: no cave maps of unseen caves and no entity radar. Diorama turns cave
 *       slices into fog of war instead of switching them off, and hides the radar.</li>
 *   <li>{@link #NETHER_ALLOWED}: cave maps are fine in the Nether despite fair play.</li>
 *   <li>{@link #NO_MINIMAP}: no minimap at all.</li>
 *   <li>{@link #RESET}: clears all of the above.</li>
 * </ul>
 */
public final class ServerRules {
	static final String FAIR_PLAY = "§f§a§i§r§x§a§e§r§o";
	static final String RESET = "§r§e§s§e§t§x§a§e§r§o";
	static final String NETHER_ALLOWED = "§x§a§e§r§o§m§m§n§e§t§h§e§r§i§s§f§a§i§r";
	static final String NO_MINIMAP = "§n§o§m§i§n§i§m§a§p";

	private static boolean fairPlay;
	private static boolean netherAllowed;
	private static boolean noMinimap;
	/** What a server with Diorama locks, from its diorama-server.properties. */
	private static ServerLocks locks = ServerLocks.NONE;
	/** Player setting: fog of war everywhere, even where the server allows full cave maps. */
	private static boolean alwaysFogOfWar = Boolean.getBoolean("diorama.fogOfWar");

	private ServerRules() {
	}

	public static void onServerMessage(Component message) {
		String text = message.getString();
		if (text.contains(RESET)) {
			fairPlay = false;
			netherAllowed = false;
			noMinimap = false;
		}
		if (text.contains(FAIR_PLAY)) {
			fairPlay = true;
			Diorama.LOGGER.info("Server asked for fair play: cave slices show only what you've seen, and the radar is off");
		}
		if (text.contains(NETHER_ALLOWED)) {
			netherAllowed = true;
		}
		if (text.contains(NO_MINIMAP)) {
			noMinimap = true;
			Diorama.LOGGER.info("Server disabled minimaps");
		}
	}

	public static void onLocks(ServerLocks server) {
		if (server.any()) {
			Diorama.LOGGER.info("The server locks map settings: {}", server);
		}
		locks = server;
	}

	public static void onDisconnect() {
		fairPlay = false;
		netherAllowed = false;
		noMinimap = false;
		locks = ServerLocks.NONE;
	}

	/** The locks that hold for the player now: none in creative mode, unless the server says otherwise. */
	private static ServerLocks active() {
		if (locks.inCreative()) {
			return locks;
		}
		var player = Minecraft.getInstance().player;
		return player != null && player.isCreative() ? ServerLocks.NONE : locks;
	}

	/** Whether cave slices in this dimension should only show blocks the player has seen. */
	public static boolean fogOfWar(boolean nether) {
		return alwaysFogOfWar || fogOfWarForced(nether);
	}

	/** Whether the server turns fog of war on in this dimension, so the player can't turn it off. */
	public static boolean fogOfWarForced(boolean nether) {
		ServerLocks held = active();
		return held.caveFogOfWar() || nether && !held.caveMaps() || fairPlay && !(nether && netherAllowed);
	}

	/** Whether the map may show caves where the player is: in the Nether always, under fog of war if locked. */
	public static boolean cavesAllowed() {
		if (active().caveMaps()) {
			return true;
		}
		var level = Minecraft.getInstance().level;
		return level != null && level.dimension() == Level.NETHER;
	}

	/** Whether the server keeps the player from choosing cave maps. */
	public static boolean caveMapsLocked() {
		return !active().caveMaps();
	}

	/** Whether the map may show other players and mobs. */
	public static boolean radarAllowed() {
		return !fairPlay && active().radar();
	}

	/** Whether the server allows a minimap or map at all. */
	public static boolean minimapAllowed() {
		return !noMinimap;
	}

	/** Whether the minimap may show on the HUD. */
	public static boolean minimapShown() {
		return !noMinimap && active().minimap();
	}

	public static boolean mapMenuAllowed() {
		return active().mapMenu();
	}

	public static boolean mapButtonsAllowed() {
		return active().mapButtons();
	}

	public static boolean waypointsAllowed() {
		return active().waypoints();
	}

	public static boolean drawingAllowed() {
		return active().drawing();
	}

	public static boolean exportAllowed() {
		return active().export();
	}

	public static void setAlwaysFogOfWar(boolean value) {
		alwaysFogOfWar = value;
	}

	public static boolean alwaysFogOfWar() {
		return alwaysFogOfWar;
	}
}
