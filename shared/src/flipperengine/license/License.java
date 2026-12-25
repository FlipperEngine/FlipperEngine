package flipperengine.license;

import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A copy made for one person runs on one Windows computer only. Everything is read and compared on that computer and never leaves it.
 * Whom a copy is for comes from {@code Owner}, which build.sh writes. An ordinary copy has no owner and asks for nothing.
 */
public final class License {
   private static final Pattern MODEL = Pattern.compile("i\\d-\\w+|ryzen \\d \\w+|ultra \\d \\w+");
   private static final int[] SIZES = {4, 8, 12, 16, 20, 24, 32, 40, 48, 64, 96, 128};

   private License() {
   }

   public static boolean personal() {
      return !Owner.NAME.isEmpty();
   }

   public static String owner() {
      return Owner.NAME;
   }

   public static String plan() {
      return Owner.PLAN;
   }

   /** Whether name and processor are the right ones. This is all the game can ask for: its Java may lack the part that knows the memory. */
   public static boolean fitsMachine() {
      return !personal() || Owner.MACHINE.equals(seal(computer(), processor()));
   }

   public static boolean fits() {
      return !personal() || fitsMachine() && memory() == Owner.MEMORY;
   }

   /** What this computer is, for its owner to read. */
   public static String thisComputer() {
      String processor = processor();
      int memory = memory();
      return (computer().isEmpty() ? "no name" : computer()) + ", " + (processor.isEmpty() ? "unknown processor" : processor) + ", "
         + (memory == 0 ? "unknown memory" : memory + " GB");
   }

   private static String computer() {
      return registry("HKLM\\SYSTEM\\CurrentControlSet\\Control\\ComputerName\\ActiveComputerName", "ComputerName");
   }

   private static String processor() {
      return registry("HKLM\\HARDWARE\\DESCRIPTION\\System\\CentralProcessor\\0", "ProcessorNameString").replaceAll("\\s+", " ");
   }

   /** The size on the box, in GB. Windows shows a little less, since the graphics chip keeps a part. */
   private static int memory() {
      try {
         double seen = ((com.sun.management.OperatingSystemMXBean)ManagementFactory.getOperatingSystemMXBean()).getTotalMemorySize() / 1073741824.0;

         for (int size : SIZES) {
            if (seen <= size + 0.1) {
               return size;
            }
         }
      } catch (Throwable e) {
         // Stays unknown.
      }

      return 0;
   }

   private static String registry(String key, String value) {
      String windows = System.getenv("SystemRoot");
      if (windows == null) {
         return "";
      }

      try {
         Process process = new ProcessBuilder(windows + "\\System32\\reg.exe", "query", key, "/v", value).redirectErrorStream(true).start();
         process.getOutputStream().close();
         String answer = new String(process.getInputStream().readAllBytes(), StandardCharsets.ISO_8859_1);
         Matcher found = Pattern.compile("REG_SZ\\s+(.+)").matcher(answer);
         return found.find() ? found.group(1).trim() : "";
      } catch (Exception e) {
         return "";
      }
   }

   private static String seal(String computer, String processor) {
      Matcher model = MODEL.matcher(processor.toLowerCase());
      String all = String.join("|", Owner.NAME, Owner.PLAN, computer.toUpperCase(), model.find() ? model.group() : "?");

      try {
         return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(all.getBytes(StandardCharsets.UTF_8)));
      } catch (Exception e) {
         return "";
      }
   }
}
