package org.apache.logging.log4j;

/**
 * Chromium Client: minimal Log4j 2 API bridge for Fabric mods (Minecraft itself logs through SLF4J,
 * and the browser build has no Log4j). Every call is forwarded to an SLF4J logger of the same name.
 */
public interface Logger {
   org.slf4j.Logger slf4j();

   default String getName() { return slf4j().getName(); }

   default void trace(final String message) { slf4j().trace(message); }
   default void trace(final String message, final Object p0) { slf4j().trace(message, p0); }
   default void trace(final String message, final Object p0, final Object p1) { slf4j().trace(message, p0, p1); }
   default void trace(final String message, final Object p0, final Object p1, final Object p2) { slf4j().trace(message, new Object[] { p0, p1, p2 }); }
   default void trace(final String message, final Object p0, final Object p1, final Object p2, final Object p3) { slf4j().trace(message, new Object[] { p0, p1, p2, p3 }); }
   default void trace(final String message, final Object... params) { slf4j().trace(message, params); }
   default void trace(final String message, final Throwable t) { slf4j().trace(message, t); }
   default void trace(final Object message) { slf4j().trace(String.valueOf(message)); }
   default void trace(final Object message, final Throwable t) { slf4j().trace(String.valueOf(message), t); }
   default void trace(final CharSequence message) { slf4j().trace(String.valueOf(message)); }
   default void trace(final CharSequence message, final Throwable t) { slf4j().trace(String.valueOf(message), t); }
   default boolean isTraceEnabled() { return slf4j().isTraceEnabled(); }
   default void debug(final String message) { slf4j().debug(message); }
   default void debug(final String message, final Object p0) { slf4j().debug(message, p0); }
   default void debug(final String message, final Object p0, final Object p1) { slf4j().debug(message, p0, p1); }
   default void debug(final String message, final Object p0, final Object p1, final Object p2) { slf4j().debug(message, new Object[] { p0, p1, p2 }); }
   default void debug(final String message, final Object p0, final Object p1, final Object p2, final Object p3) { slf4j().debug(message, new Object[] { p0, p1, p2, p3 }); }
   default void debug(final String message, final Object... params) { slf4j().debug(message, params); }
   default void debug(final String message, final Throwable t) { slf4j().debug(message, t); }
   default void debug(final Object message) { slf4j().debug(String.valueOf(message)); }
   default void debug(final Object message, final Throwable t) { slf4j().debug(String.valueOf(message), t); }
   default void debug(final CharSequence message) { slf4j().debug(String.valueOf(message)); }
   default void debug(final CharSequence message, final Throwable t) { slf4j().debug(String.valueOf(message), t); }
   default boolean isDebugEnabled() { return slf4j().isDebugEnabled(); }
   default void info(final String message) { slf4j().info(message); }
   default void info(final String message, final Object p0) { slf4j().info(message, p0); }
   default void info(final String message, final Object p0, final Object p1) { slf4j().info(message, p0, p1); }
   default void info(final String message, final Object p0, final Object p1, final Object p2) { slf4j().info(message, new Object[] { p0, p1, p2 }); }
   default void info(final String message, final Object p0, final Object p1, final Object p2, final Object p3) { slf4j().info(message, new Object[] { p0, p1, p2, p3 }); }
   default void info(final String message, final Object... params) { slf4j().info(message, params); }
   default void info(final String message, final Throwable t) { slf4j().info(message, t); }
   default void info(final Object message) { slf4j().info(String.valueOf(message)); }
   default void info(final Object message, final Throwable t) { slf4j().info(String.valueOf(message), t); }
   default void info(final CharSequence message) { slf4j().info(String.valueOf(message)); }
   default void info(final CharSequence message, final Throwable t) { slf4j().info(String.valueOf(message), t); }
   default boolean isInfoEnabled() { return slf4j().isInfoEnabled(); }
   default void warn(final String message) { slf4j().warn(message); }
   default void warn(final String message, final Object p0) { slf4j().warn(message, p0); }
   default void warn(final String message, final Object p0, final Object p1) { slf4j().warn(message, p0, p1); }
   default void warn(final String message, final Object p0, final Object p1, final Object p2) { slf4j().warn(message, new Object[] { p0, p1, p2 }); }
   default void warn(final String message, final Object p0, final Object p1, final Object p2, final Object p3) { slf4j().warn(message, new Object[] { p0, p1, p2, p3 }); }
   default void warn(final String message, final Object... params) { slf4j().warn(message, params); }
   default void warn(final String message, final Throwable t) { slf4j().warn(message, t); }
   default void warn(final Object message) { slf4j().warn(String.valueOf(message)); }
   default void warn(final Object message, final Throwable t) { slf4j().warn(String.valueOf(message), t); }
   default void warn(final CharSequence message) { slf4j().warn(String.valueOf(message)); }
   default void warn(final CharSequence message, final Throwable t) { slf4j().warn(String.valueOf(message), t); }
   default boolean isWarnEnabled() { return slf4j().isWarnEnabled(); }
   default void error(final String message) { slf4j().error(message); }
   default void error(final String message, final Object p0) { slf4j().error(message, p0); }
   default void error(final String message, final Object p0, final Object p1) { slf4j().error(message, p0, p1); }
   default void error(final String message, final Object p0, final Object p1, final Object p2) { slf4j().error(message, new Object[] { p0, p1, p2 }); }
   default void error(final String message, final Object p0, final Object p1, final Object p2, final Object p3) { slf4j().error(message, new Object[] { p0, p1, p2, p3 }); }
   default void error(final String message, final Object... params) { slf4j().error(message, params); }
   default void error(final String message, final Throwable t) { slf4j().error(message, t); }
   default void error(final Object message) { slf4j().error(String.valueOf(message)); }
   default void error(final Object message, final Throwable t) { slf4j().error(String.valueOf(message), t); }
   default void error(final CharSequence message) { slf4j().error(String.valueOf(message)); }
   default void error(final CharSequence message, final Throwable t) { slf4j().error(String.valueOf(message), t); }
   default boolean isErrorEnabled() { return slf4j().isErrorEnabled(); }
   default void fatal(final String message) { slf4j().error(message); }
   default void fatal(final String message, final Object p0) { slf4j().error(message, p0); }
   default void fatal(final String message, final Object p0, final Object p1) { slf4j().error(message, p0, p1); }
   default void fatal(final String message, final Object p0, final Object p1, final Object p2) { slf4j().error(message, new Object[] { p0, p1, p2 }); }
   default void fatal(final String message, final Object p0, final Object p1, final Object p2, final Object p3) { slf4j().error(message, new Object[] { p0, p1, p2, p3 }); }
   default void fatal(final String message, final Object... params) { slf4j().error(message, params); }
   default void fatal(final String message, final Throwable t) { slf4j().error(message, t); }
   default void fatal(final Object message) { slf4j().error(String.valueOf(message)); }
   default void fatal(final Object message, final Throwable t) { slf4j().error(String.valueOf(message), t); }
   default void fatal(final CharSequence message) { slf4j().error(String.valueOf(message)); }
   default void fatal(final CharSequence message, final Throwable t) { slf4j().error(String.valueOf(message), t); }
   default boolean isFatalEnabled() { return slf4j().isErrorEnabled(); }

   default boolean isEnabled(final Level level) {
      return switch (level.name()) {
         case "TRACE", "ALL" -> isTraceEnabled();
         case "DEBUG" -> isDebugEnabled();
         case "INFO" -> isInfoEnabled();
         case "WARN" -> isWarnEnabled();
         case "OFF" -> false;
         default -> isErrorEnabled();
      };
   }

   default void log(final Level level, final String message) { log(level, message, new Object[0]); }

   default void log(final Level level, final String message, final Throwable t) {
      switch (level.name()) {
         case "TRACE", "ALL" -> trace(message, t);
         case "DEBUG" -> debug(message, t);
         case "INFO" -> info(message, t);
         case "WARN" -> warn(message, t);
         case "OFF" -> { }
         default -> error(message, t);
      }
   }

   default void log(final Level level, final String message, final Object... params) {
      switch (level.name()) {
         case "TRACE", "ALL" -> trace(message, params);
         case "DEBUG" -> debug(message, params);
         case "INFO" -> info(message, params);
         case "WARN" -> warn(message, params);
         case "OFF" -> { }
         default -> error(message, params);
      }
   }

   default void catching(final Throwable t) { slf4j().error("Catching", t); }

   default <T extends Throwable> T throwing(final T t) { slf4j().error("Throwing", t); return t; }
}
