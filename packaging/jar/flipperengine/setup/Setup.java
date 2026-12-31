package flipperengine.setup;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * FlipperEngine for Linux as one file to double-click. The first time it puts the program, with a Java of its own, in the home folder and icons on the
 * desktop; from then on it only opens it. Any Java from 8 on can run this.
 */
public final class Setup {
   private static final File HOME = new File(System.getProperty("user.home"));
   private static final File PROGRAM = new File(HOME, "FlipperEngineV2.1-linux");
   private static final File START = new File(PROGRAM, "start.sh");
   private static final File MARK = new File(PROGRAM, "setup.txt");
   private static JFrame window;

   private Setup() {
   }

   public static void main(String[] args) {
      try {
         String machine = System.getProperty("os.arch");
         if (!System.getProperty("os.name").equals("Linux") || !machine.equals("amd64") && !machine.equals("x86_64")) {
            throw new IOException("This download is for Linux on x86_64 computers. Windows has its own on the website.");
         }

         String build = text("/build.txt");
         if (!START.isFile() || !MARK.isFile() || !new String(Files.readAllBytes(MARK.toPath()), StandardCharsets.UTF_8).equals(build)) {
            show();
            install(build);
         }

         new ProcessBuilder("setsid", START.getPath()).directory(PROGRAM).redirectErrorStream(true).redirectOutput(new File("/dev/null")).start();
         System.exit(0);
      } catch (Exception e) {
         String why = e.getMessage() == null ? e.toString() : e.getMessage();
         System.err.println(why);
         if (!GraphicsEnvironment.isHeadless()) {
            JOptionPane.showMessageDialog(window, why, "FlipperEngine", JOptionPane.ERROR_MESSAGE);
         }

         System.exit(1);
      }
   }

   private static void install(String build) throws Exception {
      Path work = Files.createTempDirectory(HOME.toPath(), ".flipperengine-setup-");
      try {
         Path pack = work.resolve("package.tar.gz");
         try (InputStream in = Setup.class.getResourceAsStream("/package.tar.gz")) {
            Files.copy(in, pack, StandardCopyOption.REPLACE_EXISTING);
         }

         run(work, "tar", "-xzf", pack.toString(), "-C", work.toString());
         run(work, work.resolve("FlipperEngineV2.1-linux/install.sh").toString());
         Files.write(MARK.toPath(), build.getBytes(StandardCharsets.UTF_8));
      } finally {
         try (Stream<Path> all = Files.walk(work)) {
            all.sorted((a, b) -> b.compareTo(a)).forEach(path -> path.toFile().delete());
         }
      }
   }

   private static void run(Path work, String... command) throws Exception {
      File said = work.resolve("said.txt").toFile();
      ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(said);
      // Nobody can be asked here, so it replaces its own folder and leaves every other file alone.
      builder.environment().put("FLIPPER_ONLY_OWN", "1");
      if (builder.start().waitFor() != 0) {
         String[] lines = new String(Files.readAllBytes(said.toPath()), StandardCharsets.UTF_8).trim().split("\n");
         throw new IOException("FlipperEngine could not be installed. " + lines[lines.length - 1]);
      }
   }

   private static String text(String name) throws IOException {
      try (InputStream in = Setup.class.getResourceAsStream(name)) {
         byte[] all = new byte[256];
         return new String(all, 0, Math.max(0, in.read(all)), StandardCharsets.UTF_8).trim();
      }
   }

   private static void show() throws Exception {
      System.out.println("Installing FlipperEngine...");
      if (GraphicsEnvironment.isHeadless()) {
         return;
      }

      SwingUtilities.invokeAndWait(() -> {
         ImageIcon eye = new ImageIcon(Setup.class.getResource("/eye.png"));
         JLabel label = new JLabel("Installing FlipperEngine...", new ImageIcon(eye.getImage().getScaledInstance(72, 72, java.awt.Image.SCALE_SMOOTH)), JLabel.LEFT);
         label.setIconTextGap(20);
         label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
         label.setForeground(Color.WHITE);
         label.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 36));
         window = new JFrame("FlipperEngine");
         window.setIconImage(eye.getImage());
         window.getContentPane().setBackground(new Color(12, 12, 14));
         window.add(label, BorderLayout.CENTER);
         window.pack();
         window.setLocationRelativeTo(null);
         window.setVisible(true);
      });
   }
}
