package flipperengine.injector;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The folder the injector and one running game exchange files through.
 *
 * <p>Sandboxed launchers (Flatpak, Snap, containers) give the game its own /tmp and its own process numbers. The same folder then has one path for the
 * injector and another for the game.
 */
record GameFiles(Path here, String inGame, String gamePid) {
   private static final String FOLDER = "flipperenginev2";

   static GameFiles of(String pid) {
      Path tmp = Path.of("/proc", pid, "root", "tmp");
      if (Files.isDirectory(tmp)) {
         return new GameFiles(tmp.resolve(FOLDER), "/tmp/" + FOLDER, pidInGame(pid));
      }

      Path shared = Path.of(System.getProperty("java.io.tmpdir"), FOLDER);
      String everyone = System.getenv("PUBLIC");
      if (everyone != null && !shared.toString().chars().allMatch(c -> c < 128)) {
         // Windows cannot hand an agent over by a path with, for example, an Arabic user name in it.
         shared = Path.of(everyone, FOLDER);
      }

      return new GameFiles(shared, shared.toAbsolutePath().toString(), pid);
   }

   private static String pidInGame(String pid) {
      try {
         for (String line : Files.readAllLines(Path.of("/proc", pid, "status"))) {
            if (line.startsWith("NSpid:")) {
               String[] pids = line.substring(6).trim().split("\\s+");
               return pids[pids.length - 1];
            }
         }
      } catch (IOException e) {
      }

      return pid;
   }

   Path state() {
      return this.here.resolve("state-" + this.gamePid + ".txt");
   }

   String pathInGame(Path file) {
      return Path.of(this.inGame).resolve(file.getFileName()).toString();
   }
}
