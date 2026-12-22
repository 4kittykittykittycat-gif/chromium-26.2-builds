package eagler.oneclient.config;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.lax1dude.eaglercraft.v1_8.EagRuntime;

/**
 * Persists every OneClient setting in browser storage, one entry per config profile (OneConfig's
 * profiles), as key=value lines. Writes are batched: {@link #put} marks the store dirty and
 * {@link #flush} (client tick, menus closing) writes it out.
 *
 * <p>If a store cannot be read, that session keeps its defaults in memory only, so a transient
 * storage failure never overwrites saved settings with defaults.
 */
public final class OCConfig {
   private static final String LIST_KEY = "oneclient_profiles_v1";
   private static final String DEFAULT_KEY = "oneclient_config_v1";
   public static final String DEFAULT_PROFILE = "Default";
   private static final Map<String, String> VALUES = new HashMap<>();
   private static final List<String> PROFILES = new ArrayList<>();
   private static String active = DEFAULT_PROFILE;
   private static boolean loaded;
   private static boolean readFailed;
   private static boolean dirty;
   private static boolean fresh;

   private OCConfig() {
   }

   private static String storageKey(final String profile) {
      if (DEFAULT_PROFILE.equals(profile)) return DEFAULT_KEY;
      StringBuilder sb = new StringBuilder("oneclient_cfg_");
      for (int i = 0; i < profile.length(); i++) {
         char c = profile.charAt(i);
         sb.append(Character.isLetterOrDigit(c) ? c : '_');
      }
      return sb.append('_').append(Integer.toHexString(profile.hashCode())).toString();
   }

   public static void load() {
      if (loaded) return;
      try {
         PROFILES.clear();
         byte[] list = EagRuntime.getStorage(LIST_KEY);
         if (list != null && list.length > 0) {
            String[] lines = new String(list, StandardCharsets.UTF_8).split("\n");
            for (String line : lines) {
               if (line.startsWith("active=")) active = line.substring(7);
               else if (line.startsWith("p=")) PROFILES.add(line.substring(2));
            }
         }
         if (!PROFILES.contains(DEFAULT_PROFILE)) PROFILES.add(0, DEFAULT_PROFILE);
         if (!PROFILES.contains(active)) active = DEFAULT_PROFILE;
         readProfile(active);
         loaded = true;
         readFailed = false;
      } catch (Throwable t) {
         readFailed = true;
         System.err.println("[OneClient] could not read settings, using defaults for this session: " + t);
      }
   }

   private static void readProfile(final String profile) {
      VALUES.clear();
      byte[] bytes = EagRuntime.getStorage(storageKey(profile));
      fresh = bytes == null || bytes.length == 0;
      if (fresh) return;
      String raw = new String(bytes, StandardCharsets.UTF_8);
      int start = 0;
      int len = raw.length();
      while (start < len) {
         int end = raw.indexOf('\n', start);
         if (end < 0) end = len;
         String line = raw.substring(start, end);
         int eq = line.indexOf('=');
         if (eq > 0) VALUES.put(line.substring(0, eq), unescape(line.substring(eq + 1)));
         start = end + 1;
      }
   }

   /** True when the active profile had nothing saved yet (first launch). */
   public static boolean isFresh() {
      return fresh;
   }

   public static String get(final String key) {
      return VALUES.get(key);
   }

   public static void put(final String key, final String value) {
      String old = VALUES.put(key, value);
      if (old == null || !old.equals(value)) dirty = true;
   }

   public static void flush() {
      if (!dirty || !loaded || readFailed) return;
      dirty = false;
      writeProfile(active, VALUES);
   }

   private static void writeProfile(final String profile, final Map<String, String> values) {
      StringBuilder sb = new StringBuilder(values.size() * 32);
      for (Map.Entry<String, String> e : values.entrySet()) {
         sb.append(e.getKey()).append('=').append(escape(e.getValue())).append('\n');
      }
      try {
         EagRuntime.setStorage(storageKey(profile), sb.toString().getBytes(StandardCharsets.UTF_8));
      } catch (Throwable t) {
         dirty = true;
         System.err.println("[OneClient] could not save settings: " + t);
      }
   }

   private static void writeList() {
      StringBuilder sb = new StringBuilder("active=").append(active).append('\n');
      for (String p : PROFILES) sb.append("p=").append(p).append('\n');
      try {
         EagRuntime.setStorage(LIST_KEY, sb.toString().getBytes(StandardCharsets.UTF_8));
      } catch (Throwable t) {
         System.err.println("[OneClient] could not save the profile list: " + t);
      }
   }

   // ------------------------------------------------------------------ profiles

   public static List<String> profiles() {
      return new ArrayList<>(PROFILES);
   }

   public static String activeProfile() {
      return active;
   }

   public static boolean validName(final String name) {
      String n = name == null ? "" : name.trim();
      return !n.isEmpty() && n.length() <= 24 && n.indexOf('\n') < 0 && !PROFILES.contains(n);
   }

   /** Switch to another profile; the caller reloads the modules afterwards. */
   public static void switchTo(final String profile) {
      if (!loaded || readFailed || !PROFILES.contains(profile) || profile.equals(active)) return;
      flush();
      active = profile;
      readProfile(profile);
      dirty = false;
      writeList();
   }

   /** New profile, starting as a copy of {@code copyFrom} (or empty = defaults). */
   public static boolean create(final String name, final String copyFrom) {
      if (!loaded || readFailed || !validName(name)) return false;
      flush();
      String n = name.trim();
      Map<String, String> data = new HashMap<>();
      if (copyFrom != null && PROFILES.contains(copyFrom)) {
         if (copyFrom.equals(active)) {
            data.putAll(VALUES);
         } else {
            Map<String, String> save = new HashMap<>(VALUES);
            readProfile(copyFrom);
            data.putAll(VALUES);
            VALUES.clear();
            VALUES.putAll(save);
         }
      }
      PROFILES.add(n);
      writeProfile(n, data);
      writeList();
      return true;
   }

   public static boolean rename(final String from, final String to) {
      if (!loaded || readFailed || DEFAULT_PROFILE.equals(from) || !PROFILES.contains(from) || !validName(to)) return false;
      flush();
      String n = to.trim();
      Map<String, String> save = new HashMap<>(VALUES);
      readProfile(from);
      Map<String, String> data = new HashMap<>(VALUES);
      VALUES.clear();
      VALUES.putAll(save);
      writeProfile(n, data);
      EagRuntime.setStorage(storageKey(from), new byte[0]);
      PROFILES.set(PROFILES.indexOf(from), n);
      if (active.equals(from)) active = n;
      writeList();
      return true;
   }

   public static boolean delete(final String profile) {
      if (!loaded || readFailed || DEFAULT_PROFILE.equals(profile) || !PROFILES.contains(profile)) return false;
      if (active.equals(profile)) switchTo(DEFAULT_PROFILE);
      PROFILES.remove(profile);
      EagRuntime.setStorage(storageKey(profile), new byte[0]);
      writeList();
      return true;
   }

   // ------------------------------------------------------------------ encoding

   private static String escape(final String s) {
      if (s.indexOf('\\') < 0 && s.indexOf('\n') < 0 && s.indexOf('\r') < 0) return s;
      StringBuilder sb = new StringBuilder(s.length() + 8);
      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         if (c == '\\') sb.append("\\\\");
         else if (c == '\n') sb.append("\\n");
         else if (c == '\r') sb.append("\\r");
         else sb.append(c);
      }
      return sb.toString();
   }

   private static String unescape(final String s) {
      if (s.indexOf('\\') < 0) return s;
      StringBuilder sb = new StringBuilder(s.length());
      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         if (c == '\\' && i + 1 < s.length()) {
            char n = s.charAt(++i);
            if (n == 'n') sb.append('\n');
            else if (n == 'r') sb.append('\r');
            else sb.append(n);
         } else {
            sb.append(c);
         }
      }
      return sb.toString();
   }
}
