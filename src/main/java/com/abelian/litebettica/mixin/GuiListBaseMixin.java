package com.abelian.litebettica.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.abelian.litebettica.client.ManagerInput;

import fi.dy.masa.malilib.gui.GuiListBase;

/**
 * Routes every mouse press and release of a MaLiLib list screen through the manager layer first,
 * so the context menu and the rubber band selection take the event before the list widget does.
 */
@Mixin(value = GuiListBase.class, remap = false)
public class GuiListBaseMixin {
	@Inject(method = "onMouseClicked", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void litebettica$onMouseClicked(int mouseX, int mouseY, int mouseButton, CallbackInfoReturnable<Boolean> cir) {
		if (ManagerInput.click(this, mouseX, mouseY, mouseButton)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "onMouseReleased", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void litebettica$onMouseReleased(int mouseX, int mouseY, int mouseButton, CallbackInfoReturnable<Boolean> cir) {
		if (ManagerInput.release(this, mouseX, mouseY, mouseButton)) {
			cir.setReturnValue(true);
		}
	}

	/**
	 * Second chance for the manager shortcuts: the list widget and the search bar get the key
	 * first, so nothing here fires while a text field or Litematica itself used the key.
	 */
	@Inject(method = "onKeyTyped", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
	private void litebettica$onKey(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
		if (cir.isCancelled() || cir.getReturnValueZ()) {
			return;
		}
		if (ManagerInput.key(this, keyCode, scanCode, modifiers)) {
			cir.setReturnValue(true);
		}
	}
}
