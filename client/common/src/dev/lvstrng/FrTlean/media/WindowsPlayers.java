package dev.lvstrng.FrTlean.media;

import java.io.IOException;
import java.io.InputStream;
import java.lang.ProcessBuilder.Redirect;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * Windows only shows its media controls to programs written for it, so a small script of Windows PowerShell asks in the game's place. It is a process of its own:
 * whatever goes wrong in there, the game does not notice.
 */
final class WindowsPlayers extends Told {
   private static int failures;
   private final Path script;
   private final Process process;

   WindowsPlayers() throws IOException {
      if (failures >= 3) {
         throw new IOException("This Windows does not tell what plays");
      }

      failures++;
      this.script = Files.createTempFile("flipper-playing", ".ps1");
      this.script.toFile().deleteOnExit();

      try (InputStream in = WindowsPlayers.class.getResourceAsStream("/assets/flipperv2/media/playing.ps1")) {
         Files.write(this.script, in.readAllBytes());
      }

      String root = System.getenv("SystemRoot") == null ? "C:\\Windows" : System.getenv("SystemRoot");
      String shell = System.getProperty("flipperv2.powershell", root + "\\System32\\WindowsPowerShell\\v1.0\\powershell.exe");
      this.process = new ProcessBuilder(shell, "-NoLogo", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-File", this.script.toString())
         .redirectError(Redirect.DISCARD)
         .start();
      this.listen(this.process.getInputStream(), this.process.getOutputStream());
   }

   @Override
   void works() {
      failures = 0;
   }

   @Override
   public void close() throws IOException {
      try {
         // Without anyone to talk to it ends by itself
         this.process.getOutputStream().close();
         if (!this.process.waitFor(300L, TimeUnit.MILLISECONDS)) {
            this.process.destroy();
         }
      } catch (IOException | InterruptedException e) {
         this.process.destroy();
      }

      Files.deleteIfExists(this.script);
   }
}
