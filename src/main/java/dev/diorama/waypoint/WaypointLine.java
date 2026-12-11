package dev.diorama.waypoint;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Reads the waypoint share line Xaero's Minimap and Diorama post in chat
 * ({@code xaero-waypoint:Name:N:x:y:z:colour:false:0:Internal-overworld-waypoints}). Names no
 * client class, so the server reads the line too ({@link dev.diorama.share.WaypointChat}).
 */
public final class WaypointLine {
	private static final Pattern SHARED = Pattern.compile(
		"xaero-waypoint:([^:]{1,160}):([^:]{0,20}):(-?\\d{1,9}):(~|-?\\d{1,5}):(-?\\d{1,9}):(\\d{1,2}):(?:true|false):-?\\d{1,5}:(Internal-[^\\s]{1,200}-waypoints)"
	);
	/** Further out than the world border, or outside any world's height, isn't a real place. */
	private static final int MAX_HORIZONTAL = 30_000_000;
	private static final int MAX_VERTICAL = 4096;
	/** The waypoint editor's limits. */
	static final int MAX_NAME = 32;
	private static final Pattern DIMENSION_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

	/** A waypoint someone shared. {@code y} is null when the sender didn't know the height. */
	public record Shared(String name, String initials, int x, Integer y, int z, int colorIndex, String dimension) {
	}

	private WaypointLine() {
	}

	public static String decode(String text) {
		return text.replace("^ast^", "*").replace("^col^", ":").replace("-", "_").replace("^min^", "-");
	}

	public static String chatSafe(String text) {
		StringBuilder out = new StringBuilder();
		text.codePoints().filter(c -> c >= ' ' && c != '§' && c != 127).forEach(out::appendCodePoint);
		return out.toString();
	}

	/** The first shared waypoint in a chat message, if there's a well-formed one. */
	public static Optional<Shared> parse(String text) {
		Matcher m = SHARED.matcher(text);
		if (!m.find()) {
			return Optional.empty();
		}
		String name = cut(chatSafe(decode(m.group(1))).trim(), MAX_NAME).trim();
		StringBuilder initials = new StringBuilder();
		decode(m.group(2)).codePoints().filter(Character::isLetterOrDigit).limit(Waypoint.MAX_INITIALS).forEach(initials::appendCodePoint);
		int x = Integer.parseInt(m.group(3));
		int z = Integer.parseInt(m.group(5));
		Integer y = "~".equals(m.group(4)) ? null : Integer.parseInt(m.group(4));
		int color = Integer.parseInt(m.group(6));
		String xaero = m.group(7).substring("Internal-".length(), m.group(7).length() - "-waypoints".length());
		String dimension = ourDimension(xaero);
		if (name.isEmpty() || Math.abs(x) > MAX_HORIZONTAL || Math.abs(z) > MAX_HORIZONTAL || (y != null && Math.abs(y) > MAX_VERTICAL)
			|| color > 15 || dimension == null) {
			return Optional.empty();
		}
		return Optional.of(new Shared(name, initials.toString(), x, y, z, color, dimension));
	}

	/** At most {@code max} characters of {@code text}, never splitting a character in two. */
	public static String cut(String text, int max) {
		if (text.length() <= max) {
			return text;
		}
		int end = Character.isHighSurrogate(text.charAt(max - 1)) ? max - 1 : max;
		return text.substring(0, end);
	}

	/** Our dimension id for Xaero's name, or null if it isn't one we can read. */
	public static @Nullable String ourDimension(String xaero) {
		String id = switch (xaero.toLowerCase(Locale.ROOT)) {
			case "overworld" -> "minecraft:overworld";
			case "the-nether" -> "minecraft:the_nether";
			case "the-end" -> "minecraft:the_end";
			default -> xaero.startsWith("dim%") ? xaero.substring(4).replace('$', ':').replace('%', '/') : null;
		};
		return id != null && DIMENSION_ID.matcher(id).matches() ? id : null;
	}
}
