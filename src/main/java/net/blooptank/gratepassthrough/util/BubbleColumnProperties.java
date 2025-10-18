package net.blooptank.gratepassthrough.util;

import net.minecraft.util.StringIdentifiable;

public enum BubbleColumnProperties implements StringIdentifiable {
	FALSE("false"),
	UPWARDS("upwards"),
	DOWNWARDS("downwards");

	private final String name;

	private BubbleColumnProperties(final String name) {
		this.name = name;
	}

	public String toString() {
		return this.asString();
	}

	@Override
	public String asString() {
		return this.name;
	}
}
