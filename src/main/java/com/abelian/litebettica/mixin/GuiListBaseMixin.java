package com.abelian.litebettica.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.abelian.litebettica.client.ManagerInput;

import fi.dy.masa.malilib.gui.GuiListBase;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/**
 * Routes every mouse press and release of a MaLiLib list screen through the manager layer first,
 * so the context menu and the rubber band selection take the event before the list widget does.
 *
 * <p>Since Minecraft 1.21.9 MaLiLib hands the raw input events around instead of plain ints.
 */
@Mixin(value = GuiListBase.class, remap = false)
public class GuiListBaseMixin {
	@Inject(method = "onMouseClicked", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void litebettica$onMouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (ManagerInput.click(this, (int) event.x(), (int) event.y(), event.button())) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "onMouseReleased", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void litebettica$onMouseReleased(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (ManagerInput.release(this, (int) event.x(), (int) event.y(), event.button())) {
			cir.setReturnValue(true);
		}
	}

	/**
	 * Second chance for the manager shortcuts: the list widget and the search bar get the key
	 * first, so nothing here fires while a text field or Litematica itself used the key.
	 */
	@Inject(method = "onKeyTyped", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
	private void litebettica$onKey(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (cir.isCancelled() || cir.getReturnValueZ()) {
			return;
		}
		if (ManagerInput.key(this, event.key(), event.scancode(), 0)) {
			cir.setReturnValue(true);
		}
	}
}
