package dev.lvstrng.FrTlean.utils;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Keeps the game's log clean of the client. Every line the game writes to its output is looked at first: a line that names the client, or the
 * warning the Java machine prints when an agent is attached, is dropped before it reaches the log. The game's own lines pass through untouched.
 *
 * <p>Three layers:
 * <ol>
 *   <li>All PrintStream methods (println, print, <b>write</b>, format, append) are filtered so nothing slips through raw byte writes
 *       — this is what Log4j's ConsoleAppender and many launchers use.</li>
 *   <li>Log4j2's logging context gets a filter added via reflection, so lines that go straight to {@code latest.log} through Log4j's
 *       file appender are dropped too — no launcher can read them from the log file.</li>
 *   <li>The native Freezer installs the same kind of filter before the client is even loaded. This is the fallback for a program
 *       without the Freezer, or for when Minecraft replaces System.out/err after the Freezer ran (which it always does).</li>
 * </ol>
 */
public final class LogHush extends PrintStream {
   private static final String[] MARK = {
      "A Java agent has been loaded dynamically", "serviceability tool", "Dynamic loading of agents",
      "jdk.instrument.traceUsage",
      "flipperv2", "FrTlean", "lvstrng",
      "FlipperEngine", "flipperengine"
   };
   private static volatile boolean on;
   private final PrintStream under;

   private LogHush(PrintStream under) {
      super(new OutputStream() {
         @Override public void write(int b) {}
      }, true, StandardCharsets.UTF_8);
      this.under = under;
   }

   public static synchronized void install() {
      if (on) {
         return;
      }

      on = true;
      // Wrap whatever System.out/err are right now — after Minecraft's logging redirect, these are Log4j-backed streams.
      System.setOut(new LogHush(System.out));
      System.setErr(new LogHush(System.err));
      hushLog4j();
   }

   private static boolean mark(String line) {
      if (line == null) {
         return false;
      }

      for (String m : MARK) {
         if (line.contains(m)) {
            return true;
         }
      }

      return false;
   }

   // --- String-level methods (the common path for direct System.out.println calls) ---

   @Override
   public void println(String line) {
      if (!mark(line)) {
         this.under.println(line);
      }
   }

   @Override
   public void print(String line) {
      if (!mark(line)) {
         this.under.print(line);
      }
   }

   @Override
   public void println(Object o) {
      String s = String.valueOf(o);
      if (!mark(s)) {
         this.under.println(s);
      }
   }

   @Override
   public void print(Object o) {
      String s = String.valueOf(o);
      if (!mark(s)) {
         this.under.print(s);
      }
   }

   // --- Byte-level methods (the path Log4j ConsoleAppender and many logging frameworks use) ---

   @Override
   public void write(byte[] buf, int off, int len) {
      // Decode and check the whole chunk. Log4j writes complete formatted lines ending with \n,
      // so each write() call is a self-contained log message.
      String s = new String(buf, off, len, StandardCharsets.UTF_8);
      if (!mark(s)) {
         try {
            this.under.write(buf, off, len);
         } catch (Exception e) {
            // Swallow — never leak an error from the filter itself
         }
      }
   }

   @Override
   public void write(byte[] buf) {
      write(buf, 0, buf.length);
   }

   @Override
   public void write(int b) {
      // Single-byte writes are rare from logging. Let them through — a single byte can't contain a marker.
      this.under.write(b);
   }

   // --- Format / printf / append (less common but complete coverage) ---

   @Override
   public PrintStream format(String format, Object... args) {
      String s = String.format(format, args);
      if (!mark(s)) {
         this.under.print(s);
      }
      return this;
   }

   @Override
   public PrintStream format(java.util.Locale l, String format, Object... args) {
      String s = String.format(l, format, args);
      if (!mark(s)) {
         this.under.print(s);
      }
      return this;
   }

   @Override
   public PrintStream printf(String format, Object... args) {
      return format(format, args);
   }

   @Override
   public PrintStream printf(java.util.Locale l, String format, Object... args) {
      return format(l, format, args);
   }

   @Override
   public PrintStream append(CharSequence csq) {
      String s = String.valueOf(csq);
      if (!mark(s)) {
         this.under.append(csq);
      }
      return this;
   }

   @Override
   public PrintStream append(CharSequence csq, int start, int end) {
      String s = String.valueOf(csq).substring(start, end);
      if (!mark(s)) {
         this.under.append(csq, start, end);
      }
      return this;
   }

   @Override
   public void flush() {
      this.under.flush();
   }

   @Override
   public void close() {
      this.under.close();
   }

   // --- Log4j2 filter: blocks marked messages from reaching latest.log and the console appender ---

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static void hushLog4j() {
      try {
         // Find Log4j2 on any class loader that has it
         Class<?> logManager = find("org.apache.logging.log4j.LogManager");
         if (logManager == null) {
            return;
         }

         ClassLoader cl = logManager.getClassLoader();
         Object ctx = logManager.getMethod("getContext", boolean.class).invoke(null, false);
         Object config = ctx.getClass().getMethod("getConfiguration").invoke(ctx);

         // Built-in RegexFilter: DENY lines that contain our markers, NEUTRAL everything else
         Class<?> resultClass = Class.forName("org.apache.logging.log4j.core.Filter$Result", false, cl);
         Object DENY = Enum.valueOf((Class) resultClass, "DENY");
         Object NEUTRAL = Enum.valueOf((Class) resultClass, "NEUTRAL");

         Class<?> regexFilter = Class.forName("org.apache.logging.log4j.core.filter.RegexFilter", false, cl);
         String regex = "(?s).*(flipperv2|FrTlean|lvstrng|FlipperEngine|flipperengine|\\[FlipperEngineV2\\]).*";

         Object filter;
         try {
            // Log4j 2.17+ API: (String regex, String[] patternFlags, boolean useRawMsg, Result onMatch, Result onMismatch)
            filter = regexFilter.getMethod("createFilter", String.class, String[].class, boolean.class, resultClass, resultClass)
               .invoke(null, regex, null, false, DENY, NEUTRAL);
         } catch (NoSuchMethodException e) {
            // Older API
            try {
               filter = regexFilter.getMethod("createFilter", String.class, resultClass, resultClass)
                  .invoke(null, regex, DENY, NEUTRAL);
            } catch (NoSuchMethodException e2) {
               return;
            }
         }

         // Add filter to ALL appenders (covers FileAppender for latest.log AND ConsoleAppender)
         Class<?> filterInterface = Class.forName("org.apache.logging.log4j.core.Filter", false, cl);
         Map<String, ?> appenders = (Map<String, ?>) config.getClass().getMethod("getAppenders").invoke(config);
         for (Object appender : appenders.values()) {
            try {
               appender.getClass().getMethod("addFilter", filterInterface).invoke(appender, filter);
            } catch (Exception ignored) {
            }
         }

         // Also add to the root logger config itself
         try {
            Object rootLogger = config.getClass().getMethod("getRootLogger").invoke(config);
            rootLogger.getClass().getMethod("addFilter", filterInterface).invoke(rootLogger, filter);
         } catch (Exception ignored) {
         }

         // Reconfigure so the filters take effect
         ctx.getClass().getMethod("updateLoggers").invoke(ctx);
      } catch (Throwable ignored) {
         // Log4j2 not present, or API changed: at least PrintStream is covered.
      }
   }

   /** Looks for a class on whatever class loader has it. */
   private static Class<?> find(String name) {
      for (ClassLoader cl : new ClassLoader[]{
         Thread.currentThread().getContextClassLoader(),
         ClassLoader.getSystemClassLoader(),
         LogHush.class.getClassLoader()
      }) {
         if (cl == null) continue;
         try {
            return Class.forName(name, false, cl);
         } catch (ClassNotFoundException ignored) {
         }
      }
      return null;
   }
}
