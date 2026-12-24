package eaglercraftonline;

/** What differs between the 26.2 builds. ci/apply_eo.py fills this in for each one. */
public final class EaglercraftOnlineBuild {
	private EaglercraftOnlineBuild() {
	}

	/** Goes up by one on every update (eaglercraftonline/VERSION). */
	public static final String UPDATE = "14";
	/** Extra words after the version line, for the unofficial ports; empty for ours. */
	public static final String PORT_LABEL = "Lunar Client, unofficial port, not endorsed";
	/** True when another part of the build already draws the tag in the tab list and over heads (Chromium Social). */
	public static final boolean TAG_BUILT_IN = false;

	public static String versionLine() {
		return "Minecraft " + net.minecraft.SharedConstants.getCurrentVersion().name() + " U" + UPDATE + " by maz_35";
	}
}
