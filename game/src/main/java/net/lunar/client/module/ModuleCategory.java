package net.lunar.client.module;

public enum ModuleCategory {
	HUD("HUD"),
	PVP("PvP"),
	VISUAL("Visual"),
	QOL("Quality of Life"),
	SERVER("Server"),
	COSMETICS("Cosmetics");

	private final String displayName;

	ModuleCategory(String displayName) {
		this.displayName = displayName;
	}

	public String displayName() {
		return displayName;
	}
}
