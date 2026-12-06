package com.abelian.litebettica.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.abelian.litebettica.client.LitebetticaConfig;
import com.abelian.litebettica.client.ManagerInput;
import com.abelian.litebettica.client.Schematics;
import com.abelian.litebettica.client.VersionPanel;

import fi.dy.masa.litematica.gui.widgets.WidgetSchematicBrowser;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetListBase;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/** Sorts / collapses the schematic list, adds Ctrl+click multi selection and the version card. */
@Mixin(value = WidgetListBase.class, remap = false)
public class WidgetListBaseMixin {
	@Inject(method = "reCreateListEntryWidgets", at = @At("HEAD"), remap = false)
	private void litebettica$organise(CallbackInfo ci) {
		if (!((Object) this instanceof WidgetFileBrowserBase)) {
			return;
		}
		@SuppressWarnings("unchecked")
		List<DirectoryEntry> entries = (List<DirectoryEntry>) (List<?>) ((WidgetListBaseAccessor) this).litebettica$listContents();
		Schematics.organise(entries, LitebetticaConfig.get().sort);
	}

	@Inject(method = "onMouseClicked", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void litebettica$clickVersions(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof WidgetSchematicBrowser browser
				&& VersionPanel.click(browser, (int) event.x(), (int) event.y())) {
			cir.setReturnValue(true);
		}
	}

	/** The wheel belongs to the version card while the pointer is over it. */
	@Inject(method = "onMouseScrolled", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void litebettica$scrollVersions(double mouseX, double mouseY, double horizontalAmount, double verticalAmount,
			CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof WidgetSchematicBrowser browser
				&& VersionPanel.contains(browser, (int) mouseX, (int) mouseY)
				&& VersionPanel.wheel(browser, verticalAmount)) {
			cir.setReturnValue(true);
		}
	}

	/**
	 * Keyboard shortcuts of the manager (select all, copy/cut/paste, delete, rename, refresh).
	 * Injected at every return so an open search bar or the list's own arrow key navigation keeps
	 * priority: nothing happens once the widget reported the key as handled.
	 */
	@Inject(method = "onKeyTyped", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
	private void litebettica$shortcuts(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (cir.isCancelled() || cir.getReturnValueZ() || !((Object) this instanceof WidgetSchematicBrowser)) {
			return;
		}
		if (ManagerInput.key(this, event.key(), event.scancode(), 0)) {
			cir.setReturnValue(true);
		}
	}
}
