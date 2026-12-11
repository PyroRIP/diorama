package dev.diorama.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
//? if <1.21.2 {
/*import dev.diorama.WidgetSprites;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
*///?}

/** Swaps the game's widget sprites for Diorama's own while one of its screens is open. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class WidgetSpritesMixin {
	//? if <1.21.2 {
	/*@ModifyVariable(method = "blitSprite(Lnet/minecraft/resources/Identifier;IIIII)V", at = @At("HEAD"), argsOnly = true)
	private Identifier diorama$ownSprite(Identifier sprite) {
		return WidgetSprites.swap(sprite);
	}
	*///?}
}
