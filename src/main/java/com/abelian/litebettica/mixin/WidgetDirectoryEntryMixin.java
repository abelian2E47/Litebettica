package com.abelian.litebettica.mixin;

import java.nio.file.Files;
import java.nio.file.Path;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.abelian.litebettica.client.GroupEntry;
import com.abelian.litebettica.client.LitebetticaClient;
import com.abelian.litebettica.client.LitebetticaConfig;
import com.abelian.litebettica.client.ManagerInput;
import com.abelian.litebettica.client.RowBadges;
import com.abelian.litebettica.client.api.Litematica;

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.interfaces.IDirectoryNavigator;
import fi.dy.masa.malilib.gui.widgets.WidgetDirectoryEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase.DirectoryEntry;
import fi.dy.masa.malilib.render.GuiContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;

/**
 * Row clicks keep Litematica's meaning (plain / Ctrl / Shift / collapsed version group) through
 * {@link ManagerInput}, a double click loads the schematic, and every row carries the manager's
 * visual marks: the multi selection wash, the cut tint and a small clipboard glyph.
 */
@Mixin(value = WidgetDirectoryEntry.class, remap = false)
public class WidgetDirectoryEntryMixin {
	@Shadow
	@Final
	protected DirectoryEntry entry;

	@Shadow
	@Final
	protected IDirectoryNavigator navigator;

	@Inject(method = "onMouseClickedImpl", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void litebettica$onRowClick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (event.button() != 0 || this.entry == null || !(this.navigator instanceof WidgetFileBrowserBase browser)) {
			return;
		}
		if (ManagerInput.rowClick(browser, this.entry, GuiBase.isCtrlDown(), GuiBase.isShiftDown(), false)) {
			cir.setReturnValue(true);
		}
	}

	/** Double clicking a schematic file loads it, like Litematica's own "Load Schematic" button. */
	@Inject(method = "onMouseClickedImpl", at = @At("HEAD"), cancellable = true, order = 900, require = 0, remap = false)
	private void litebettica$onRowDoubleClick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (event.button() != 0 || this.entry == null || GroupEntry.of(this.entry) != null
				|| !LitebetticaConfig.get().doubleClickLoad) {
			return;
		}
		Path path = this.entry.getFullPath();
		if (!Files.isRegularFile(path) || !ManagerInput.isDoubleClick(path)) {
			return;
		}
		boolean loaded = Litematica.load(path);
		LitebetticaClient.notify(Minecraft.getInstance(), (loaded ? "已加载 " : "加载失败：") + path.getFileName());
		cir.setReturnValue(true);
	}

	@Inject(method = "render", at = @At("TAIL"), require = 0, remap = false)
	private void litebettica$drawRowState(GuiContext graphics, int mouseX, int mouseY, boolean isOdd, CallbackInfo ci) {
		if (this.entry == null) {
			return;
		}
		WidgetDirectoryEntry widget = (WidgetDirectoryEntry) (Object) this;
		int x = widget.getX();
		int y = widget.getY();
		int width = widget.getWidth();
		int height = widget.getHeight();
		if (width <= 0 || height <= 0) {
			return;
		}
		if (ManagerInput.isSelectedEntry(this.entry)
				|| ManagerInput.isPrimaryEntry(this.navigator, this.entry)) {
			RowBadges.selected(graphics, x, y, width, height);
		}
		boolean cut = ManagerInput.isCutEntry(this.entry);
		if (cut) {
			RowBadges.cut(graphics, x, y, width, height);
		}
		boolean mark = ManagerInput.isClipboardEntry(this.entry);
		if (mark) {
			RowBadges.clipboard(graphics, x, width, y + height / 2, cut);
		}
		RowBadges.meta(graphics, this.entry, x, width, y + height / 2, mark);
	}
}
