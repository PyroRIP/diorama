package dev.diorama.share;

import dev.diorama.Diorama;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.jspecify.annotations.Nullable;

/**
 * Map settings a server decides for its players with Diorama, from the same
 * {@code config/diorama-server.properties} as {@link ShareSettings}. The players' own settings
 * come back when they leave. Players in creative mode skip them unless {@code inCreative} is set.
 *
 * @param caveMaps false: no cave maps, only the view from the sky; under the Nether's roof, only
 *                 what each player has seen
 * @param caveFogOfWar true: cave maps show only what each player has seen, always
 * @param radar false: no players or mobs on the minimap or the map
 * @param minimap false: no minimap on the HUD; the map still opens
 * @param mapMenu false: no right-click menu on the map
 * @param mapButtons false: no buttons on the map
 * @param waypoints false: no waypoint list or editing, and no new waypoint key
 * @param drawing false: no drawing on the map
 * @param export false: no exporting the map as a picture
 * @param inCreative true: the locks hold in creative mode too
 */
public record ServerLocks(boolean caveMaps, boolean caveFogOfWar, boolean radar, boolean minimap, boolean mapMenu,
                          boolean mapButtons, boolean waypoints, boolean drawing, boolean export, boolean inCreative) {
	public static final ServerLocks NONE = new ServerLocks(true, false, true, true, true, true, true, true, true, false);

	/** Each lock: its key, what NONE has, and what it means, as the file explains it (one line each, without the #). */
	private record Lock(String key, boolean free, String comment) {
	}

	private static final Lock[] LOCKS = {
		new Lock("cave-maps-allowed", true, """
			Mapa de cuevas.
			true = los jugadores pueden ver las cuevas en el mapa y en el minimapa.
			false = solo ven la superficie. En el Nether, donde la superficie es el techo de bedrock,
			        siguen viendo el interior, pero solo lo que cada uno ya ha explorado."""),
		new Lock("cave-fog-of-war", false, """
			Niebla en las cuevas.
			true = en el mapa de cuevas solo se ve lo que cada jugador ya ha explorado, sin poder quitarlo.
			false = lo decide cada jugador (por defecto la niebla está puesta)."""),
		new Lock("radar-allowed", true, """
			Jugadores y mobs en el mapa.
			true = salen en el minimapa y en el mapa.
			false = no salen."""),
		new Lock("minimap-allowed", true, """
			Minimapa en pantalla.
			true = se ve el minimapa.
			false = no hay minimapa. El mapa grande se sigue abriendo con su tecla (M)."""),
		new Lock("map-menu-allowed", true, """
			Menú de clic derecho en el mapa (crear un waypoint ahí, copiar coordenadas...).
			true = el clic derecho abre el menú.
			false = el clic derecho no hace nada."""),
		new Lock("map-buttons-allowed", true, """
			Botones del mapa (abajo a la derecha).
			true = se ven los botones.
			false = no hay ningún botón; el mapa se maneja con el ratón y las teclas."""),
		new Lock("waypoints-allowed", true, """
			Waypoints del jugador.
			true = pueden abrir la lista (U), crear (P) y editar sus waypoints.
			false = no pueden abrir la lista, ni crear ni editar. Los que ya tenían y los que añaden
			        otros mods (por ejemplo, el de la hermandad) se siguen viendo."""),
		new Lock("map-drawing-allowed", true, """
			Dibujar en el mapa.
			true = se puede dibujar.
			false = no sale el botón de dibujar."""),
		new Lock("map-export-allowed", true, """
			Guardar el mapa como imagen.
			true = se puede exportar.
			false = no sale el botón de exportar."""),
		new Lock("locks-in-creative", false, """
			Jugadores en creativo.
			false = las opciones de arriba no les afectan: en creativo tienen todo permitido.
			true = también se les aplican."""),
	};

	/** Whether this locks anything at all. */
	public boolean any() {
		return !this.equals(NONE);
	}

	/** Reads the locks, adding the missing ones to the file with what they mean. */
	public static ServerLocks load(Path configFolder) {
		Path file = configFolder.resolve(ShareSettings.FILE);
		Properties properties = new Properties();
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				properties.load(reader);
			} catch (IOException | IllegalArgumentException e) {
				Diorama.LOGGER.warn("Couldn't read the map setting locks in {}; locking nothing", file, e);
				return NONE;
			}
		}
		StringBuilder missing = new StringBuilder();
		boolean[] values = new boolean[LOCKS.length];
		for (int i = 0; i < LOCKS.length; i++) {
			Lock lock = LOCKS[i];
			if (!properties.containsKey(lock.key)) {
				missing.append("\n# ").append(lock.comment.replace("\n", "\n# ")).append('\n').append(lock.key).append('=').append(lock.free).append('\n');
			}
			values[i] = flag(properties, lock.key, lock.free, file);
		}
		if (!missing.isEmpty()) {
			try {
				Files.createDirectories(configFolder);
				String before = Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : "";
				Files.writeString(file, before + missing, StandardCharsets.UTF_8);
			} catch (IOException e) {
				Diorama.LOGGER.warn("Couldn't add the map setting locks to {}", file, e);
			}
		}
		return of(values);
	}

	private static ServerLocks of(boolean[] v) {
		return new ServerLocks(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9]);
	}

	private boolean[] values() {
		return new boolean[] {this.caveMaps, this.caveFogOfWar, this.radar, this.minimap, this.mapMenu,
			this.mapButtons, this.waypoints, this.drawing, this.export, this.inCreative};
	}

	private static boolean flag(Properties properties, String key, boolean otherwise, Path file) {
		String text = properties.getProperty(key);
		if (text == null) {
			return otherwise;
		}
		text = text.trim();
		if (text.equalsIgnoreCase("true") || text.equalsIgnoreCase("false")) {
			return text.equalsIgnoreCase("true");
		}
		Diorama.LOGGER.warn("{} in {} is {}, which is neither true nor false; using {}", key, file, text, otherwise);
		return otherwise;
	}

	/** As the server sends them: the message kind, then one bit per lock. */
	byte[] encode() {
		int bits = 0;
		boolean[] values = this.values();
		for (int i = 0; i < values.length; i++) {
			if (values[i]) {
				bits |= 1 << i;
			}
		}
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(bytes)) {
			out.writeByte(ShareProtocol.LOCKS);
			out.writeInt(bits);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return bytes.toByteArray();
	}

	public static @Nullable ServerLocks decode(byte[] data) {
		try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
			if (in.readUnsignedByte() != ShareProtocol.LOCKS) {
				return null;
			}
			int bits = in.readInt();
			boolean[] values = new boolean[LOCKS.length];
			for (int i = 0; i < values.length; i++) {
				values[i] = (bits & 1 << i) != 0;
			}
			return of(values);
		} catch (IOException e) {
			return null;
		}
	}
}
