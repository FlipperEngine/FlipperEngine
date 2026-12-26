package flipperengine.injector;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public final class Main {
   private Main() {
   }

   public static void main(String[] var0) throws Exception {
      if (!hasAttach()) {
         String var1 = findJava();
         if (var1 == null) {
            JOptionPane.showMessageDialog(
               null, "FlipperEngine needs Java 21 with the attach module to inject.\nKeep the runtime folder next to the jar, or install a JDK 21.", "FlipperEngine", 0
            );
         } else {
            String var2 = new File(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getPath();
            List<String> command = new ArrayList<>(List.of(var1, "-jar", var2));
            command.addAll(List.of(var0));
            new ProcessBuilder(command).start();
         }
      } else {
         System.setProperty(Update.BASE, Path.of(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString());
         // "owner" opens the small program that lets the owner start the client for this player, and nothing else.
         String wanted = var0.length > 0 ? var0[0] : "";
         // "always" waits for the game and puts the client in by itself.
         String page = wanted.equals("owner") ? "flipperengine.injector.OwnerControl" : wanted.equals("always") ? "flipperengine.injector.AlwaysInject" : "flipperengine.injector.Window";
         SwingUtilities.invokeLater(() -> {
            try {
               if (!Update.openSaved(page)) {
                  Class.forName(page).getMethod("open").invoke(null);
               }
            } catch (Exception var1x) {
               JOptionPane.showMessageDialog(null, "The injector window could not start: " + var1x, "FlipperEngine", 0);
            }
         });
      }
   }

   private static boolean hasAttach() {
      try {
         Class.forName("com.sun.tools.attach.VirtualMachine");
         return true;
      } catch (Throwable var1) {
         return false;
      }
   }

   private static String findJava() {
      boolean windows = System.getProperty("os.name").toLowerCase().contains("win");
      List<Path> homes = new ArrayList<>();

      try {
         homes.add(Path.of(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI()).resolveSibling("runtime"));
      } catch (Exception e) {
      }

      String javaHome = System.getenv("JAVA_HOME");
      if (javaHome != null) {
         homes.add(Path.of(javaHome));
      }

      for (Path home : homes) {
         Path java = home.resolve(windows ? "bin/javaw.exe" : "bin/java");
         Path attach = home.resolve(windows ? "bin/attach.dll" : "lib/libattach.so");
         if (Files.isRegularFile(java) && Files.isRegularFile(attach)) {
            return java.toString();
         }
      }

      return null;
   }
}
