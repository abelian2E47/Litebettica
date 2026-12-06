package com.abelian.litebettica.client;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.abelian.litebettica.client.api.Litematica;

import fi.dy.masa.malilib.gui.widgets.WidgetFileBrowserBase;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Layout of the schematic browser: where the tool row sits, the clickable path next to
 * Litematica's title, and the hint for an empty folder.
 *
 * <p>Text only - no panels, no skins. Every clickable thing is still a MaLiLib widget; this class
 * only decides positions.
 */
public final class Chrome {
	/** Tool row: one button high, right under Litematica's own title. */
	public static final int TOOLBAR_Y = 26;
	/** The file list starts under the tool row. */
	public static final int LIST_TOP = 50;
	public static final int TOP_SHIFT = LIST_TOP - 24;

	private static final int TEXT = 0xFFC0C0C0;
	private static final int MUTED = 0xFF7E7E7E;
	private static final int BRIGHT = 0xFFFFFFFF;
	private static final int ROW_HOVER = 0x30FFFFFF;

	private record Crumb(int x, int width, File dir) {
	}

	private static final List<Crumb> CRUMBS = new ArrayList<>();

	private Chrome() {
	}

	/** {@code schematics / 机器库}, right aligned in the title row, every segment clickable. */
	public static void breadcrumb(GuiGraphics graphics, Object gui, int mouseX, int mouseY) {
		CRUMBS.clear();
		if (!(gui instanceof fi.dy.masa.malilib.gui.GuiBase base)) {
			return;
		}
		Path root = Litematica.schematicsDir().toPath().toAbsolutePath().normalize();
		Path current = Browser.currentDir(gui).toPath().toAbsolutePath().normalize();
		List<String> labels = new ArrayList<>();
		List<File> dirs = new ArrayList<>();
		labels.add("schematics");
		dirs.add(root.toFile());
		if (current.startsWith(root) && !current.equals(root)) {
			Path walk = root;
			for (Path part : root.relativize(current)) {
				walk = walk.resolve(part);
				labels.add(part.toString());
				dirs.add(walk.toFile());
			}
		}

		int y = 11;
		int right = base.getScreenWidth() - 12;
		int left = 12 + base.getStringWidth(base.getTitleString()) + 14;
		if (right - left < 60) {
			return;
		}

		// a deep path keeps its tail: drop leading segments until it fits next to the title
		boolean cut = false;
		while (labels.size() > 1 && totalWidth(base, labels) > right - left) {
			labels.remove(0);
			dirs.remove(0);
			cut = true;
		}
		int x = right - totalWidth(base, labels) - (cut ? base.getStringWidth("… ") : 0);
		if (cut) {
			graphics.drawString(base.mc.font, "…", x, y, MUTED, false);
			x += base.getStringWidth("… ");
		}

		boolean hoverRow = mouseY >= y - 2 && mouseY <= y + 10;
		for (int i = 0; i < labels.size(); i++) {
			String label = labels.get(i);
			int width = base.getStringWidth(label);
			if (i > 0) {
				graphics.drawString(base.mc.font, "/", x + 3, y, MUTED, false);
				x += base.getStringWidth(" / ") + 2;
			}
			boolean hovered = hoverRow && mouseX >= x - 2 && mouseX < x + width + 2;
			int color = i == labels.size() - 1 ? TEXT : hovered ? BRIGHT : MUTED;
			graphics.drawString(base.mc.font, label, x, y, color, false);
			if (hovered) {
				graphics.fill(x, y + 10, x + width, y + 11, ROW_HOVER);
			}
			CRUMBS.add(new Crumb(x - 2, width + 4, dirs.get(i)));
			x += width;
		}
	}

	private static int totalWidth(fi.dy.masa.malilib.gui.GuiBase base, List<String> labels) {
		int total = 0;
		for (int i = 0; i < labels.size(); i++) {
			total += base.getStringWidth(labels.get(i));
			if (i > 0) {
				total += base.getStringWidth(" / ") + 2;
			}
		}
		return total;
	}

	/** Handles a click on a path segment: navigate instead of touching the list. */
	public static boolean click(Object gui, int mouseX, int mouseY) {
		if (mouseY < 9 || mouseY > 23) {
			return false;
		}
		for (Crumb crumb : CRUMBS) {
			if (mouseX >= crumb.x() && mouseX < crumb.x() + crumb.width()) {
				Browser.navigate(gui, crumb.dir());
				return true;
			}
		}
		return false;
	}

	/** A quiet hint in the middle of an empty folder instead of a blank list. */
	public static void emptyState(GuiGraphics graphics, Object browser) {
		if (!(browser instanceof WidgetFileBrowserBase list) || !Browser.entries(list).isEmpty()) {
			return;
		}
		Browser.Rect area = Browser.area(list);
		int centerX = area.x() + area.width() / 2;
		int centerY = area.y() + area.height() / 2;
		drawCentered(graphics, "这个文件夹是空的", centerX, centerY - 6, TEXT);
		drawCentered(graphics, "右键新建文件夹，或把 .litematic 拖进来", centerX, centerY + 8, MUTED);
	}

	private static void drawCentered(GuiGraphics graphics, String text, int centerX, int y, int color) {
		graphics.drawString(net.minecraft.client.Minecraft.getInstance().font, text,
				centerX - net.minecraft.client.Minecraft.getInstance().font.width(text) / 2, y, color, false);
	}
}
