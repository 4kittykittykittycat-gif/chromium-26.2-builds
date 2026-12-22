package chromium.fabric;

import com.google.gson.*;
import java.nio.file.Path;
import java.util.*;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.*;

/** A baked mod: metadata parsed from its fabric.mod.json. Mod files live inside the client, so there are no paths. */
final class ChromiumModContainer implements ModContainer, ModMetadata {
   final JsonObject json;
   final String id;
   ChromiumModContainer parent;
   final List<ModContainer> children = new ArrayList<>();

   ChromiumModContainer(JsonObject json) {
      this.json = json;
      this.id = str("id");
   }

   private String str(String key) {
      JsonElement e = json.get(key);
      return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
   }

   // ---- ModContainer
   @Override public ModMetadata getMetadata() { return this; }
   @Override public List<Path> getRootPaths() { return Collections.emptyList(); }
   /**
    * Mods read their own files (icons, data, tags) through real paths. In the browser every file lives in
    * the game's one asset pack, so a file is copied once into the game folder and every mod gets that same
    * path. The answer is remembered, so asking again (some mods ask every tick) never touches storage.
    */
   private static final Map<String, Optional<Path>> FOUND = new HashMap<>();

   @Override public Optional<Path> findPath(String file) {
      if (file == null) return Optional.empty();
      String p = file.replace('\\', '/');
      while (p.startsWith("/")) p = p.substring(1);
      if (p.isEmpty() || p.contains("..")) return Optional.empty();
      synchronized (FOUND) {
         Optional<Path> known = FOUND.get(p);
         if (known != null) return known;
         Optional<Path> res = extract(p);
         FOUND.put(p, res);
         return res;
      }
   }

   /** Chromium 162: files of mods loaded live (their Mod Menu icons), which aren't in the game's asset pack. */
   public static final Map<String, byte[]> LIVE_FILES = new HashMap<>();

   private static Optional<Path> extract(String p) {
      byte[] data;
      synchronized (LIVE_FILES) {
         data = LIVE_FILES.get(p);
      }
      if (data == null) data = net.lax1dude.eaglercraft.v1_8.EagRuntime.getResourceBytes(p);
      if (data == null) return Optional.empty();
      try {
         Path out = ChromiumFabric.LOADER.getGameDir().resolve(".chromium-fabric").resolve("_files").resolve(p);
         if (!java.nio.file.Files.exists(out) || java.nio.file.Files.size(out) != data.length) {
            java.nio.file.Files.createDirectories(out.getParent());
            java.nio.file.Files.write(out, data);
         }
         return Optional.of(out);
      } catch (Throwable t) {
         return Optional.empty();
      }
   }
   @Override public Optional<ModContainer> getContainingMod() { return Optional.ofNullable(parent); }
   @Override public Collection<ModContainer> getContainedMods() { return children; }
   @Override public ModOrigin getOrigin() {
      return new ModOrigin() {
         public Kind getKind() { return parent != null ? Kind.NESTED : Kind.UNKNOWN; }
         public List<Path> getPaths() { return Collections.emptyList(); }
         public String getParentModId() { return parent != null ? parent.id : null; }
         public String getParentSubLocation() { return null; }
      };
   }

   // ---- ModMetadata
   @Override public String getType() { return "fabric"; }
   @Override public String getId() { return id; }
   @Override public Collection<String> getProvides() {
      List<String> out = new ArrayList<>();
      JsonElement p = json.get("provides");
      if (p != null && p.isJsonArray()) for (JsonElement x : p.getAsJsonArray()) out.add(x.getAsString());
      return out;
   }
   @Override public Version getVersion() { return ChromiumVersion.of(str("version")); }
   @Override public ModEnvironment getEnvironment() {
      String env = str("environment");
      return env.equals("client") ? ModEnvironment.CLIENT : env.equals("server") ? ModEnvironment.SERVER : ModEnvironment.UNIVERSAL;
   }
   @Override public Collection<ModDependency> getDependencies() {
      List<ModDependency> out = new ArrayList<>();
      addDeps(out, "depends", ModDependency.Kind.DEPENDS);
      addDeps(out, "recommends", ModDependency.Kind.RECOMMENDS);
      addDeps(out, "suggests", ModDependency.Kind.SUGGESTS);
      addDeps(out, "conflicts", ModDependency.Kind.CONFLICTS);
      addDeps(out, "breaks", ModDependency.Kind.BREAKS);
      return out;
   }
   private void addDeps(List<ModDependency> out, String key, ModDependency.Kind kind) {
      JsonElement d = json.get(key);
      if (d == null || !d.isJsonObject()) return;
      for (String modId : d.getAsJsonObject().keySet()) {
         out.add(new ModDependency() {
            public Kind getKind() { return kind; }
            public String getModId() { return modId; }
         });
      }
   }
   @Override public String getName() { String n = str("name"); return n.isEmpty() ? id : n; }
   @Override public String getDescription() { return str("description"); }
   @Override public Collection<Person> getAuthors() { return people("authors"); }
   @Override public Collection<Person> getContributors() { return people("contributors"); }
   private Collection<Person> people(String key) {
      List<Person> out = new ArrayList<>();
      JsonElement a = json.get(key);
      if (a == null || !a.isJsonArray()) return out;
      for (JsonElement x : a.getAsJsonArray()) {
         final String name;
         final ContactInformation contact;
         if (x.isJsonObject()) {
            JsonElement n = x.getAsJsonObject().get("name");
            name = n == null ? "" : n.getAsString();
            contact = contactOf(x.getAsJsonObject().get("contact"));
         } else {
            name = x.getAsString();
            contact = ContactInformation.EMPTY;
         }
         out.add(new Person() {
            public String getName() { return name; }
            public ContactInformation getContact() { return contact; }
         });
      }
      return out;
   }
   private static ContactInformation contactOf(JsonElement c) {
      if (c == null || !c.isJsonObject()) return ContactInformation.EMPTY;
      Map<String, String> map = new LinkedHashMap<>();
      for (Map.Entry<String, JsonElement> en : c.getAsJsonObject().entrySet()) if (en.getValue().isJsonPrimitive()) map.put(en.getKey(), en.getValue().getAsString());
      return new ContactInformation() {
         public Optional<String> get(String key) { return Optional.ofNullable(map.get(key)); }
         public Map<String, String> asMap() { return Collections.unmodifiableMap(map); }
      };
   }
   @Override public ContactInformation getContact() { return contactOf(json.get("contact")); }
   @Override public Collection<String> getLicense() {
      List<String> out = new ArrayList<>();
      JsonElement l = json.get("license");
      if (l == null) return out;
      if (l.isJsonArray()) for (JsonElement x : l.getAsJsonArray()) out.add(x.getAsString());
      else out.add(l.getAsString());
      return out;
   }
   @Override public Optional<String> getIconPath(int size) {
      JsonElement i = json.get("icon");
      if (i == null) return Optional.empty();
      if (i.isJsonPrimitive()) return Optional.of(i.getAsString());
      if (i.isJsonObject()) {
         String best = null; int bestDiff = Integer.MAX_VALUE;
         for (Map.Entry<String, JsonElement> en : i.getAsJsonObject().entrySet()) {
            try {
               int diff = Math.abs(Integer.parseInt(en.getKey()) - size);
               if (diff < bestDiff) { bestDiff = diff; best = en.getValue().getAsString(); }
            } catch (NumberFormatException ignored) { }
         }
         return Optional.ofNullable(best);
      }
      return Optional.empty();
   }
   private JsonObject custom() { JsonElement c = json.get("custom"); return c != null && c.isJsonObject() ? c.getAsJsonObject() : new JsonObject(); }
   @Override public boolean containsCustomValue(String key) { return custom().has(key); }
   @Override public CustomValue getCustomValue(String key) { return JsonCustomValue.wrap(custom().get(key)); }
   @Override public Map<String, CustomValue> getCustomValues() {
      Map<String, CustomValue> out = new LinkedHashMap<>();
      for (Map.Entry<String, JsonElement> en : custom().entrySet()) out.put(en.getKey(), JsonCustomValue.wrap(en.getValue()));
      return out;
   }
}
