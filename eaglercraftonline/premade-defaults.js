/* Which built-in mods are on when the game is opened without the launcher (no mods= in the address).
   Before, that turned on every mod at once: three keystroke displays, two maps and FPS counters over each other.
   A mods= list from the launcher always wins. */
(function () {
	try {
		var all = (location.hash || "").replace(/^#/, "&") + "&" + (location.search || "").replace(/^\?/, "");
		if (/(?:^|&)mods=/.test(all)) return;
		var on = ["fabric-api", "modmenu", "cloth-config", "malilib", "placeholder-api", "walksylib", "ukulib",
			"chromium_fps", "chromium_sodium", "chromiumsocial", "chromiumreplay",
			"appleskin", "zoomx_smooth", "mousetweaks", "shulkerboxtooltip", "held-item-info",
			"skinlayers3d", "waveycapes", "chat_heads"];
		var h = (location.hash || "").replace(/^#/, "");
		history.replaceState(history.state, "", location.pathname + location.search + "#" + (h ? h + "&" : "") + "mods=" + on.join(","));
	} catch (e) { }
})();
