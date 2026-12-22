package chromium.fabric;

import java.util.*;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.Version;

/** Simple semantic version: numeric components, optional -prerelease and +build. */
public final class ChromiumVersion implements SemanticVersion {
   private final String friendly;
   private final int[] parts;
   private final String pre;
   private final String build;

   private ChromiumVersion(String s) {
      this.friendly = s;
      String core = s;
      int plus = core.indexOf('+');
      this.build = plus >= 0 ? core.substring(plus + 1) : null;
      if (plus >= 0) core = core.substring(0, plus);
      int dash = core.indexOf('-');
      this.pre = dash >= 0 ? core.substring(dash + 1) : null;
      if (dash >= 0) core = core.substring(0, dash);
      String[] bits = core.split("\\.");
      int[] p = new int[bits.length];
      for (int i = 0; i < bits.length; i++) {
         try { p[i] = bits[i].equals("x") || bits[i].equals("*") ? COMPONENT_WILDCARD : Integer.parseInt(bits[i]); }
         catch (NumberFormatException e) { p[i] = 0; }
      }
      this.parts = p;
   }

   public static ChromiumVersion of(String s) { return new ChromiumVersion(s == null ? "0" : s); }

   @Override public String getFriendlyString() { return friendly; }
   @Override public int getVersionComponentCount() { return parts.length; }
   @Override public int getVersionComponent(int pos) { return pos < parts.length ? parts[pos] : 0; }
   @Override public Optional<String> getPrereleaseKey() { return Optional.ofNullable(pre); }
   @Override public Optional<String> getBuildKey() { return Optional.ofNullable(build); }
   @Override public boolean hasWildcard() { for (int p : parts) if (p == COMPONENT_WILDCARD) return true; return false; }
   @Override public String toString() { return friendly; }

   @Override public int compareTo(Version o) {
      if (!(o instanceof ChromiumVersion v)) return friendly.compareTo(o.getFriendlyString());
      int n = Math.max(parts.length, v.parts.length);
      for (int i = 0; i < n; i++) {
         int c = Integer.compare(getVersionComponent(i), v.getVersionComponent(i));
         if (c != 0) return c;
      }
      if (pre == null && v.pre != null) return 1;
      if (pre != null && v.pre == null) return -1;
      return pre == null ? 0 : pre.compareTo(v.pre);
   }
}
