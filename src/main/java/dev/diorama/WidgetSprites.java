package dev.diorama;

import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

/**
 * Diorama's screens draw the game's buttons, tabs, text fields and scroll bars with
 * Diorama's own sprites (assets/diorama/textures/gui/sprites/widget), so they look the same
 * whatever resource pack the rest of the game uses.
 */
public final class WidgetSprites {
	private static final Set<String> OWN = Set.of(
		"widget/button", "widget/button_highlighted", "widget/button_disabled",
		"widget/text_field", "widget/text_field_highlighted",
		"widget/scroller", "widget/scroller_background",
		"widget/tab", "widget/tab_highlighted", "widget/tab_selected", "widget/tab_selected_highlighted");

	private WidgetSprites() {
	}

	public static Identifier swap(Identifier sprite) {
		if (!"minecraft".equals(sprite.getNamespace()) || !OWN.contains(sprite.getPath())) {
			return sprite;
		}
		Screen screen = Minecraft.getInstance().gui.screen();
		if (screen == null || !screen.getClass().getName().startsWith("dev.diorama.")) {
			return sprite;
		}
		return Diorama.id(sprite.getPath());
	}
}
