package chromium.fabric;

import com.google.gson.*;
import java.io.File;
import java.nio.file.Path;
import java.util.*;
import java.util.function.BiConsumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.*;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Chromium Client's Fabric Loader stand-in. Fabric mods are applied to the game at build time by the
 * Fabric baker; this class gives them the Fabric Loader API at runtime and runs their entrypoints.
 */
public final class ChromiumFabric implements FabricLoader {
   private static final Logger LOGGER = LoggerFactory.getLogger("ChromiumFabric");
   public static final ChromiumFabric LOADER = new ChromiumFabric();

   private final Map<String, ChromiumModContainer> mods = new LinkedHashMap<>();
   private final Map<String, Object> share = new HashMap<>();
   private final Map<String, Object> entrypointInstances = new HashMap<>();
   private boolean loaded;
   private boolean started;
   private Path gameDir = new File(".").toPath();
   private EnvType env = EnvType.CLIENT;
   private Object gameInstance;

   private ChromiumFabric() { }

   private static final String[][] BUILTIN = {
      {"minecraft", "Minecraft", "26.2", "builtin"},
      {"java", "Java", "25", "builtin"},
      {"fabricloader", "Fabric Loader", "0.19.5", "Chromium Client's built-in Fabric Loader stand-in. Mods are baked in at build time."},
      {"chromium-client", "Chromium Client", "1.0.0", "Chromium Client by maz_35, based on Eaglercraft 26.2 by maz_35."},
   };

   private synchronized void load() {
      if (loaded) return;
      loaded = true;
      for (String[] b : BUILTIN) {
         JsonObject o = new JsonObject();
         o.addProperty("id", b[0]); o.addProperty("name", b[1]); o.addProperty("version", b[2]); o.addProperty("description", b[3]);
         JsonObject custom = new JsonObject(); JsonObject mm = new JsonObject(); JsonArray badges = new JsonArray(); badges.add("library");
         mm.add("badges", badges); custom.add("modmenu", mm); o.add("custom", custom);
         mods.put(b[0], new ChromiumModContainer(o));
      }
      for (String text : BakedMods.metadata()) {
         try {
            JsonObject o = JsonParser.parseString(text).getAsJsonObject();
            ChromiumModContainer c = new ChromiumModContainer(o);
            mods.put(c.id, c);
         } catch (Throwable t) {
            LOGGER.error("Could not read baked mod metadata", t);
         }
      }
      // a helper library whose own mod is not here: Mod Menu would show that missing mod as a row without a name
      for (ChromiumModContainer c : mods.values()) {
         JsonElement cu = c.json.get("custom");
         JsonElement mm = cu != null && cu.isJsonObject() ? cu.getAsJsonObject().get("modmenu") : null;
         JsonElement pa = mm != null && mm.isJsonObject() ? mm.getAsJsonObject().get("parent") : null;
         if (pa == null || !pa.isJsonObject() || pa.getAsJsonObject().has("name")) continue;
         JsonElement pid = pa.getAsJsonObject().get("id");
         if (pid != null && mods.containsKey(pid.getAsString())) continue;
         mm.getAsJsonObject().remove("parent");
         JsonArray badges = new JsonArray(); badges.add("library");
         mm.getAsJsonObject().add("badges", badges);
      }
      // link nested (jar-in-jar) mods to the mod that bundled them
      for (ChromiumModContainer c : mods.values()) {
         JsonElement jars = c.json.get("jars");
         if (jars == null || !jars.isJsonArray()) continue;
         for (JsonElement j : jars.getAsJsonArray()) {
            String file = j.getAsJsonObject().get("file").getAsString();
            for (ChromiumModContainer child : mods.values()) {
               if (child != c && file.contains(child.id + "-")) { child.parent = c; c.children.add(child); }
            }
         }
      }
      LOGGER.info("Chromium Fabric: {} baked mods", BakedMods.metadata().length);
   }

   /** Called from Minecraft's constructor, before options and key mappings are created. */
   public static void startClient(File gameDirectory, Object minecraft) {
      ChromiumFabric f = LOADER;
      if (f.started) return;
      f.started = true;
      eaglercraftonline.MenuWidgets.modsScreen = BakedMods::modMenuScreen; // Options > Mods and extras
      f.env = EnvType.CLIENT;
      f.gameDir = gameDirectory.toPath();
      f.gameInstance = minecraft;
      f.load();
      for (ModInitializer m : f.getEntrypoints("main", ModInitializer.class)) {
         try { m.onInitialize(); } catch (Throwable t) { LOGGER.error("Fabric main entrypoint failed: {}", m.getClass().getName(), t); }
      }
      for (ClientModInitializer m : f.getEntrypoints("client", ClientModInitializer.class)) {
         try { m.onInitializeClient(); } catch (Throwable t) { LOGGER.error("Fabric client entrypoint failed: {}", m.getClass().getName(), t); }
      }
   }

   public static boolean hasBakedMods() { return BakedMods.metadata().length > 0; }

   private static String entrypointValue(JsonElement e) {
      if (e.isJsonPrimitive()) return e.getAsString();
      JsonElement v = e.getAsJsonObject().get("value");
      return v == null ? "" : v.getAsString();
   }

   @SuppressWarnings("unchecked")
   @Override public <T> List<EntrypointContainer<T>> getEntrypointContainers(String key, Class<T> type) {
      load();
      List<EntrypointContainer<T>> out = new ArrayList<>();
      for (ChromiumModContainer c : mods.values()) {
         JsonElement eps = c.json.get("entrypoints");
         if (eps == null || !eps.isJsonObject()) continue;
         JsonElement list = eps.getAsJsonObject().get(key);
         if (list == null || !list.isJsonArray()) continue;
         for (JsonElement e : list.getAsJsonArray()) {
            String value = entrypointValue(e);
            Object instance = entrypointInstances.get(value);
            if (instance == null) {
               try { instance = BakedMods.create(value); } catch (Throwable t) { LOGGER.error("Could not create entrypoint {}", value, t); }
               if (instance == null) { LOGGER.warn("Entrypoint {} of {} is not available in Chromium Client", value, c.id); continue; }
               entrypointInstances.put(value, instance);
            }
            if (!type.isInstance(instance)) continue;
            final T t = (T) instance;
            final ModContainer provider = c;
            out.add(new EntrypointContainer<T>() {
               public T getEntrypoint() { return t; }
               public ModContainer getProvider() { return provider; }
               public String getDefinition() { return value; }
            });
         }
      }
      return out;
   }

   @Override public <T> List<T> getEntrypoints(String key, Class<T> type) {
      List<T> out = new ArrayList<>();
      for (EntrypointContainer<T> c : getEntrypointContainers(key, type)) out.add(c.getEntrypoint());
      return out;
   }

   @Override public ObjectShare getObjectShare() {
      return new ObjectShare() {
         public Object get(String key) { return share.get(key); }
         public void whenAvailable(String key, BiConsumer<String, Object> consumer) { Object v = share.get(key); if (v != null) consumer.accept(key, v); }
         public Object put(String key, Object value) { return share.put(key, value); }
         public Object putIfAbsent(String key, Object value) { return share.putIfAbsent(key, value); }
         public Object remove(String key) { return share.remove(key); }
      };
   }

   @Override public Optional<ModContainer> getModContainer(String id) { load(); return Optional.ofNullable(mods.get(id)); }
   @Override public Collection<ModContainer> getAllMods() { load(); return Collections.unmodifiableCollection(new ArrayList<>(mods.values())); }
   @Override public boolean isModLoaded(String id) { load(); return mods.containsKey(id); }
   @Override public boolean isDevelopmentEnvironment() { return false; }
   @Override public EnvType getEnvironmentType() { return env; }
   @Override public Object getGameInstance() { return gameInstance; }
   @Override public Path getGameDir() { return gameDir; }
   @Override public Path getConfigDir() { return gameDir.resolve("config"); }
   @Override public String[] getLaunchArguments(boolean sanitize) { return new String[0]; }
}
