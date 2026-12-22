package net.lunar.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.lax1dude.eaglercraft.v1_8.sp.server.export.EPKCompiler;

/**
 * Lunar port CI: writes a tiny but valid resource EPK (one placeholder text file) to stand in
 * for sounds.epk / music.epk when the kit's real audio archives are not available.
 * Usage: PlaceholderEPKMain <output.epk> <name>
 */
public final class PlaceholderEPKMain {
	private PlaceholderEPKMain() {
	}

	public static void main(String[] args) throws IOException {
		if (args.length < 2) {
			throw new IllegalArgumentException("usage: PlaceholderEPKMain <output.epk> <name>");
		}
		Path out = Path.of(args[0]);
		EPKCompiler compiler = new EPKCompiler(args[1], "eagler-26.2", "epk/resources", false, true, null);
		compiler.append("lunar_placeholder_audio.txt",
				"Lunar port CI placeholder: this build has no game audio.\n".getBytes(StandardCharsets.UTF_8));
		byte[] data = compiler.complete();
		if (out.getParent() != null) {
			Files.createDirectories(out.getParent());
		}
		Files.write(out, data);
		System.out.println("wrote " + out + " (" + data.length + " bytes)");
	}
}
