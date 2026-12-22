package org.apache.logging.log4j;

/** Chromium Client: Log4j 2 level constants for the logging bridge. */
public final class Level implements Comparable<Level> {
   public static final Level OFF = new Level("OFF", 0);
   public static final Level FATAL = new Level("FATAL", 100);
   public static final Level ERROR = new Level("ERROR", 200);
   public static final Level WARN = new Level("WARN", 300);
   public static final Level INFO = new Level("INFO", 400);
   public static final Level DEBUG = new Level("DEBUG", 500);
   public static final Level TRACE = new Level("TRACE", 600);
   public static final Level ALL = new Level("ALL", Integer.MAX_VALUE);

   private final String name;
   private final int intLevel;

   private Level(final String name, final int intLevel) {
      this.name = name;
      this.intLevel = intLevel;
   }

   public String name() { return this.name; }
   public int intLevel() { return this.intLevel; }
   public boolean isMoreSpecificThan(final Level level) { return this.intLevel <= level.intLevel; }
   public boolean isLessSpecificThan(final Level level) { return this.intLevel >= level.intLevel; }
   @Override public int compareTo(final Level other) { return Integer.compare(this.intLevel, other.intLevel); }
   @Override public String toString() { return this.name; }

   public static Level getLevel(final String name) {
      return switch (name == null ? "" : name.toUpperCase(java.util.Locale.ROOT)) {
         case "OFF" -> OFF; case "FATAL" -> FATAL; case "ERROR" -> ERROR; case "WARN" -> WARN;
         case "INFO" -> INFO; case "DEBUG" -> DEBUG; case "TRACE" -> TRACE; case "ALL" -> ALL;
         default -> null;
      };
   }

   public static Level toLevel(final String name) {
      Level l = getLevel(name);
      return l != null ? l : DEBUG;
   }
}
