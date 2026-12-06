package com.abelian.litebettica.client.fs;

public enum SortMode {
	NAME("名称 A→Z"),
	TIME_DESC("时间 新→旧"),
	TIME_ASC("时间 旧→新"),
	SIZE_DESC("大小 大→小");

	private final String label;

	SortMode(String label) {
		this.label = label;
	}

	public String label() {
		return this.label;
	}

	/** Compact form used on the toolbar button. */
	public String shortLabel() {
		return switch (this) {
			case NAME -> "名称";
			case TIME_DESC -> "时间↓";
			case TIME_ASC -> "时间↑";
			case SIZE_DESC -> "大小";
		};
	}

	public SortMode next() {
		SortMode[] all = values();
		return all[(this.ordinal() + 1) % all.length];
	}

	public static SortMode of(String name) {
		for (SortMode m : values()) {
			if (m.name().equals(name)) {
				return m;
			}
		}
		return TIME_DESC;
	}
}
