package org.apache.logging.log4j;

/** Chromium Client: Log4j 2 LogManager bridge (loggers forward to SLF4J). */
public final class LogManager {
   public static final String ROOT_LOGGER_NAME = "";

   private LogManager() {
   }

   private static Logger wrap(final org.slf4j.Logger delegate) {
      return () -> delegate;
   }

   public static Logger getLogger() {
      return wrap(org.slf4j.LoggerFactory.getLogger("Mod"));
   }

   public static Logger getLogger(final Class<?> clazz) {
      return wrap(org.slf4j.LoggerFactory.getLogger(clazz));
   }

   public static Logger getLogger(final String name) {
      return wrap(org.slf4j.LoggerFactory.getLogger(name == null || name.isEmpty() ? "ROOT" : name));
   }

   public static Logger getLogger(final Object value) {
      return getLogger(value == null ? "ROOT" : value.getClass().getName());
   }

   public static Logger getRootLogger() {
      return getLogger(ROOT_LOGGER_NAME);
   }

   public static Logger getFormatterLogger(final Class<?> clazz) {
      return getLogger(clazz);
   }

   public static Logger getFormatterLogger(final String name) {
      return getLogger(name);
   }
}
