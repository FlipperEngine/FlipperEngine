package flipperengine.injector;

import java.awt.Window;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/**
 * Keeps the program itself up to date.
 *
 * <p>The newest one is kept in the config folder and opened from there. The file somebody downloaded stays as it is: Windows would not let a running
 * program be replaced, and this way there is always one to fall back on.
 *
 * <p>Nothing is kept or opened here unless the owner signed it. The server only passes it on.
 */
final class Update {
   /** Where the downloaded program lies, for the files next to it. */
   static final String BASE = "flipperv2.base";
   private static final long LARGEST = 40L * 1024L * 1024L;

   /** Goes up with every program that is published. Programs compare only this, so the name people see may also end in +1. */
   private static final String NUMBER = "1.0.20";

   private Update() {
   }

   private static Path folder() {
      return Account.configDir().resolve("program");
   }

   private static Path file(String version) {
      return folder().resolve("FlipperEngine-" + version + ".jar");
   }

   static boolean isNewer(String version) {
      if (!version.matches("\\d{1,4}\\.\\d{1,4}\\.\\d{1,4}")) {
         return false;
      }

      String[] there = version.split("\\.");
      String[] here = NUMBER.split("\\.");

      for (int i = 0; i < 3; i++) {
         int by = Integer.parseInt(there[i]) - (i < here.length ? Integer.parseInt(here[i]) : 0);
         if (by != 0) {
            return by > 0;
         }
      }

      return false;
   }

   /** Opens the newer program that came down earlier. @return whether it runs now, in the place of this one */
   static boolean openSaved(String page) {
      List<Window> before = List.of(Window.getWindows());

      try {
         Path note = folder().resolve("newest");
         if (!Files.isRegularFile(note)) {
            return false;
         }

         String[] newest = Files.readString(note, StandardCharsets.UTF_8).trim().split(" ");
         if (newest.length != 2 || !isNewer(newest[0])) {
            return false;
         }

         byte[] program = Files.readAllBytes(file(newest[0]));
         String signature = Files.readString(folder().resolve("newest.sig"), StandardCharsets.UTF_8).trim();
         if (!newest[1].equals(Account.sha256(program)) || !Trust.program(newest[0], newest[1], program.length, signature)) {
            return false;
         }

         URL jar = file(newest[0]).toUri().toURL();
         ClassLoader loader = new URLClassLoader("FlipperEngine " + newest[0], new URL[]{jar}, ClassLoader.getPlatformClassLoader());
         Thread.currentThread().setContextClassLoader(loader);
         Class.forName(page, true, loader).getMethod("open").invoke(null);
         return true;
      } catch (Throwable e) {
         System.err.println("The saved update could not start: " + e);
         Thread.currentThread().setContextClassLoader(Update.class.getClassLoader());

         for (Window window : Window.getWindows()) {
            if (!before.contains(window)) {
               window.dispose();
            }
         }

         return false;
      }
   }

   /** Fetches the newest program when there is one. @return whether it is ready to be opened */
   static boolean fetch() {
      try {
         String about = Account.get("/api/program");
         String version = Account.field(about, "version");
         String sum = Account.field(about, "sha256");
         String signature = Account.field(about, "signature");
         long size = Account.number(about, "size");
         if (!isNewer(version) || size > LARGEST || !Trust.program(version, sum, size, signature)) {
            return false;
         }

         Files.createDirectories(folder());
         Path file = file(version);
         if (!Files.isRegularFile(file) || !sum.equals(Account.sha256(Files.readAllBytes(file)))) {
            Path part = Files.createTempFile(folder(), "new-", ".part");

            try {
               String ticket = Account.ticket();
               if (ticket.isEmpty()) {
                  return false;
               }

               Account.download("/download/program?k=" + ticket, part);
               if (Files.size(part) != size || !sum.equals(Account.sha256(Files.readAllBytes(part)))) {
                  return false;
               }

               Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
            } finally {
               Files.deleteIfExists(part);
            }
         }

         // Next to the note and not in it, because a downloaded VFX 1.0.8 reads the note as well.
         Files.writeString(folder().resolve("newest.sig"), signature, StandardCharsets.UTF_8);
         Files.writeString(folder().resolve("newest"), version + " " + sum, StandardCharsets.UTF_8);
         clean(file);
         return true;
      } catch (Exception e) {
         // Without an answer the program at hand simply goes on.
         return false;
      }
   }

   private static void clean(Path keep) {
      try (DirectoryStream<Path> old = Files.newDirectoryStream(folder(), "FlipperEngine-*.jar")) {
         for (Path file : old) {
            if (!file.equals(keep)) {
               try {
                  Files.deleteIfExists(file);
               } catch (Exception e) {
                  // It is the one that runs right now; the next update takes it away.
               }
            }
         }
      } catch (Exception e) {
      }
   }
}
