package chromium.fabric;

import java.util.*;
import java.util.concurrent.*;

/**
 * Stand-ins for newer JDK APIs that the browser's Java runtime does not have. The Fabric baker
 * redirects mod calls to these. Tasks run immediately on the calling thread, which is how this
 * Eaglercraft port already runs the game's own background executors; failures are kept in the Future.
 */
public final class Compat {
   private Compat() { }

   public static ExecutorService newThreadPerTaskExecutor(ThreadFactory factory) { return new InlineExecutor(); }
   public static ExecutorService newVirtualThreadPerTaskExecutor() { return new InlineExecutor(); }

   static final class DoneFuture<T> implements Future<T> {
      private final T value;
      private final Throwable error;
      DoneFuture(T value, Throwable error) { this.value = value; this.error = error; }
      @Override public boolean cancel(boolean mayInterrupt) { return false; }
      @Override public boolean isCancelled() { return false; }
      @Override public boolean isDone() { return true; }
      @Override public T get() throws ExecutionException { if (error != null) throw new ExecutionException(error); return value; }
      @Override public T get(long timeout, TimeUnit unit) throws ExecutionException { return get(); }
   }

   static final class InlineExecutor implements ExecutorService {
      private boolean shutdown;
      @Override public void execute(Runnable command) {
         try { command.run(); } catch (Throwable t) { org.slf4j.LoggerFactory.getLogger("ChromiumFabric").warn("Background task failed", t); }
      }
      @Override public <T> Future<T> submit(Callable<T> task) {
         try { return new DoneFuture<>(task.call(), null); } catch (Throwable t) { return new DoneFuture<>(null, t); }
      }
      @Override public <T> Future<T> submit(Runnable task, T result) {
         try { task.run(); return new DoneFuture<>(result, null); } catch (Throwable t) { return new DoneFuture<>(null, t); }
      }
      @Override public Future<?> submit(Runnable task) { return submit(task, null); }
      @Override public <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks) {
         List<Future<T>> out = new ArrayList<>();
         for (Callable<T> c : tasks) out.add(submit(c));
         return out;
      }
      @Override public <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks, long timeout, TimeUnit unit) { return invokeAll(tasks); }
      @Override public <T> T invokeAny(Collection<? extends Callable<T>> tasks) throws ExecutionException {
         Throwable last = null;
         for (Callable<T> c : tasks) { try { return c.call(); } catch (Throwable t) { last = t; } }
         throw new ExecutionException(last);
      }
      @Override public <T> T invokeAny(Collection<? extends Callable<T>> tasks, long timeout, TimeUnit unit) throws ExecutionException { return invokeAny(tasks); }
      @Override public void shutdown() { shutdown = true; }
      @Override public List<Runnable> shutdownNow() { shutdown = true; return new ArrayList<>(); }
      @Override public boolean isShutdown() { return shutdown; }
      @Override public boolean isTerminated() { return shutdown; }
      @Override public boolean awaitTermination(long timeout, TimeUnit unit) { return true; }
      public void close() { shutdown = true; }
   }

   /**
    * String.splitWithDelimiters (Java 21) for the browser runtime: like split(regex, limit), but the
    * matched delimiters are kept as their own elements.
    */
   public static String[] splitWithDelimiters(final String text, final String regex, final int limit) {
      java.util.List<String> out = new java.util.ArrayList<>();
      java.util.regex.Matcher m = java.util.regex.Pattern.compile(regex).matcher(text);
      int index = 0;
      int matches = 0;
      while (m.find()) {
         if (limit > 0 && matches >= limit - 1) {
            break;
         }
         if (m.end() == 0) {
            continue; // a zero-width match at the very beginning never splits
         }
         out.add(text.substring(index, m.start()));
         out.add(m.group());
         index = m.end();
         matches++;
      }
      out.add(text.substring(index));
      if (limit == 0) {
         int size = out.size();
         while (size > 0 && out.get(size - 1).isEmpty()) {
            size--;
         }
         out = out.subList(0, size);
      }
      return out.toArray(new String[0]);
   }
}
