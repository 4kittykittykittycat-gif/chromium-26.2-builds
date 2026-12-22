package chromium.fabric;

import net.minecraft.client.gui.screens.Screen;

/**
 * Placeholder compiled with the game. The Fabric baker replaces this class in the baked game jar
 * with a generated version that knows the baked mods (metadata + direct entrypoint constructors).
 */
public final class BakedMods {
   private BakedMods() { }
   /** fabric.mod.json text of every baked mod. */
   public static String[] metadata() { return new String[0]; }
   /** Creates an instance of an entrypoint class by name, or returns null if it is not baked in. */
   public static Object create(String className) { return null; }
   /** New instances of every implementation a baked mod lists in META-INF/services for this interface. */
   public static Object[] services(String interfaceName) { return new Object[0]; }
   /** Mod Menu's mod list screen, or null when Mod Menu is not baked in. */
   public static Screen modMenuScreen(Screen parent) { return null; }
}
