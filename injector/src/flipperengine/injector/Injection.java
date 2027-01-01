package flipperengine.injector;

import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;
import dev.lvstrng.FrTlean.media.Relay;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.UnixDomainSocketAddress;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Finds running games and puts the client in or takes it out. */
final class Injection {
   static final Set<String> SUPPORTED = Set.of("1.21.1", "1.21.11");
   private static final Map<ProcessHandle, String> ASKED = new ConcurrentHashMap<>();
   private static final Set<String> FROZEN = ConcurrentHashMap.newKeySet();
   private static final Pattern VERSION = Pattern.compile("(1\\.\\d+(?:\\.\\d+)?)");

   private Injection() {
   }

   record Game(String pid, String version, boolean injected) {
      boolean supported() {
         return SUPPORTED.contains(this.version);
      }
   }

   /** @param settings what became of the settings that should come along, or "" */
   record Result(boolean ok, String message, String player, String settings) {
      Result(boolean ok, String message, String player) {
         this(ok, message, player, "");
      }
   }

   static List<Game> games() {
      List<Game> games = new ArrayList<>();

      Map<String, String> commands = new LinkedHashMap<>();

      for (VirtualMachineDescriptor process : VirtualMachine.list()) {
         commands.put(process.id(), process.displayName());
      }

      addUnlisted(commands);
      commands.forEach((pid, name) -> {
         if (name.contains("net.fabricmc") || name.toLowerCase().contains("knot")) {
            Matcher version = VERSION.matcher(name.substring(Math.max(0, name.indexOf("--version"))));
            games.add(new Game(pid, version.find() ? version.group(1) : "?", isIn(pid)));
         }
      });
      return games;
   }

   /**
    * Java lists its programs in the temporary folder. On Windows that fails when the user name has letters the system language does not have, for example
    * an Arabic name on an English Windows. Each missing Java program is then asked once what it runs.
    */
   private static void addUnlisted(Map<String, String> commands) {
      if (File.separatorChar != '\\') {
         return;
      }

      Set<ProcessHandle> running = ProcessHandle.allProcesses()
         .filter(process -> process.pid() != ProcessHandle.current().pid())
         .filter(process -> process.info().command().map(path -> path.toLowerCase().matches(".*\\\\javaw?\\.exe")).orElse(false))
         .collect(Collectors.toSet());
      ASKED.keySet().retainAll(running);

      for (ProcessHandle process : running) {
         String pid = Long.toString(process.pid());
         if (!commands.containsKey(pid)) {
            String command = ASKED.get(process);
            if (command == null) {
               try {
                  VirtualMachine machine = VirtualMachine.attach(pid);

                  try {
                     command = machine.getSystemProperties().getProperty("sun.java.command", "");
                  } finally {
                     machine.detach();
                  }

                  ASKED.put(process, command);
               } catch (Exception e) {
                  // Still starting, or it belongs to someone else.
                  continue;
               }
            }

            commands.put(pid, command);
         }
      }
   }

   private static boolean isIn(String pid) {
      try {
         Path file = GameFiles.of(pid).state();
         if (!Files.isRegularFile(file)) {
            return false;
         }

         String[] state = Files.readString(file, StandardCharsets.UTF_8).trim().split("\\|");
         long saved = state.length > 1 ? Long.parseLong(state[1]) : 0L;
         long started = ProcessHandle.of(Long.parseLong(pid)).flatMap(process -> process.info().startInstant()).map(Instant::toEpochMilli).orElse(-1L);
         if (saved != 0L && Math.abs(started - saved) > 2000L) {
            // Left behind by an earlier game that had the same process number.
            Files.deleteIfExists(file);
            return false;
         }

         return "in".equals(state[0]);
      } catch (Exception e) {
         return false;
      }
   }

   static Result run(Game game, boolean remove) {
      return run(game, remove, "");
   }

   /** @param code six letters that stand for settings the client starts with, or "" */
   static Result run(Game game, boolean remove, String code) {
      try {
         GameFiles shared = GameFiles.of(game.pid());
         Files.createDirectories(shared.here());
         clean(shared.here());
         long id = System.currentTimeMillis();
         Path agent = shared.here().resolve("agent-" + id + ".jar");
         Path status = shared.here().resolve("status-" + id + ".txt");
         String options = "disinject|";
         String pass = "";
         boolean whole = unpack("/agent.jar", agent);
         if (!remove) {
            Path client = shared.here().resolve("client-" + game.pid() + "-" + id + ".jar");
            // The client is not inside the download. It comes from the server, wrapped, only after a login the owner let in,
            // and is unwrapped here into a file that is thrown away the moment the game is done with it.
            Account.Delivery delivery = Account.client(game.version());
            if (delivery.client() == null) {
               return new Result(false, delivery.problem(), "");
            }
            Files.write(client, delivery.client());
            client.toFile().deleteOnExit();
            pass = delivery.pass();
            relay(game.pid(), shared);
            options = "client:" + game.version() + ":" + shared.pathInGame(client) + "|" + discord() + "pass:" + delivery.pass() + "|" + (code.matches("[2-9A-Z]{6}") ? "config:" + code + "|" : "");
         }

         if (!whole) {
            return new Result(false, "A part of the program is missing. Download it again.", "");
         }

         agent.toFile().deleteOnExit();
         status.toFile().deleteOnExit();
         VirtualMachine machine = VirtualMachine.attach(game.pid());

         try {
            if (!remove && !FROZEN.contains(game.pid()) && freeze(machine, shared)) {
               FROZEN.add(game.pid());
            }

            machine.loadAgent(shared.pathInGame(agent), options + shared.pathInGame(status));
         } finally {
            machine.detach();
         }

         String answer = Files.isRegularFile(status) ? Files.readString(status, StandardCharsets.UTF_8).trim() : "";
         if (answer.startsWith("OK")) {
            String[] part = answer.split("\\|", 3);
            if (!remove && part.length > 1) {
               String known = pass;
               Thread tell = new Thread(() -> Account.playing(known, part[1]), "playing");
               tell.setDaemon(true);
               tell.start();
            }

            return new Result(true, remove ? "It is out. Every module is off." : "", part.length < 2 ? "" : part[1], part.length < 3 ? "" : part[2]);
         }

         return new Result(false, answer.isEmpty() ? "The game did not answer. Its log may say why." : answer.replaceFirst("^FAIL (\\w+Exception: )?", ""), "");
      } catch (Throwable e) {
         return new Result(false, "Could not inject: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()), "");
      }
   }

   /** A game in a sandbox cannot see the browser, Spotify or Discord, so a small program out here tells its Sound HUD what plays and its Discord Chat who writes. */
   private static void relay(String pid, GameFiles shared) {
      try {
         Path socket = shared.here().resolve(Relay.name(shared.gamePid()));
         Path notes = shared.here().resolve(Relay.notes(shared.gamePid()));
         if (File.separatorChar == '\\' || Files.isSameFile(Path.of("/tmp"), Path.of("/proc", pid, "root", "tmp")) || answers(socket) && answers(notes)) {
            return;
         }

         String jar = Path.of(Injection.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
         new ProcessBuilder(
            "setsid", Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-Xmx48m", "-Xss256k", "-cp", jar, Relay.class.getName(), pid, socket.toString(), notes.toString()
         ).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();

         for (int i = 0; i < 30 && !(Files.exists(socket) && Files.exists(notes)); i++) {
            Thread.sleep(100L);
         }
      } catch (Exception e) {
         // Only the Sound HUD and Discord Chat miss it.
      }
   }

   private static boolean answers(Path socket) {
      try (SocketChannel ignored = SocketChannel.open(UnixDomainSocketAddress.of(socket))) {
         return true;
      } catch (IOException e) {
         return false;
      }
   }

   /**
    * Loads the native Freezer into the game before the client goes in. It wraps the game's log so the warning the Java machine prints when an agent is
    * attached, and every line that names the client, never reach the log. A native library attaches without that warning, so the Freezer itself leaves
    * nothing. Only x64 Windows and Linux carry a Freezer; anywhere else the client is put in as before, with the one machine warning on the first inject.
    */
   private static boolean freeze(VirtualMachine machine, GameFiles shared) {
      String name = freezer();
      if (name == null) {
         return false;
      }

      try {
         Path lib = shared.here().resolve("boot-" + System.nanoTime() + name.substring(name.lastIndexOf('.')));
         if (!unpack(name, lib)) {
            return false;
         }

         lib.toFile().deleteOnExit();
         machine.loadAgentPath(shared.pathInGame(lib), null);
         return true;
      } catch (Throwable e) {
         // No Freezer for this game, or it would not load. Put the client in anyway.
         return false;
      }
   }

   private static String freezer() {
      String os = System.getProperty("os.name", "").toLowerCase();
      String arch = System.getProperty("os.arch", "").toLowerCase();
      if (!arch.equals("amd64") && !arch.equals("x86_64")) {
         return null;
      }

      if (os.contains("win")) {
         return "/freezer-win-x64.dll";
      }

      return os.contains("linux") ? "/freezer-linux-x64.so" : null;
   }

   private static boolean unpack(String name, Path to) throws IOException {
      try (InputStream in = Injection.class.getResourceAsStream(name)) {
         if (in == null) {
            return false;
         }

         Files.copy(in, to, StandardCopyOption.REPLACE_EXISTING);
         return true;
      }
   }

   /** Whether a client file may belong to a game that is still open. The game reads from it as long as it runs. */
   private static boolean inUse(Path file) {
      String name = file.getFileName().toString();
      Matcher pid = Pattern.compile("client-(\\d+)-\\d+\\.jar").matcher(name);
      return name.startsWith("client-") && (!pid.matches() || ProcessHandle.of(Long.parseLong(pid.group(1))).isPresent());
   }

   /** Windows keeps an agent file locked while its game runs, so old ones can only go later. */
   private static void clean(Path folder) throws IOException {
      try (DirectoryStream<Path> old = Files.newDirectoryStream(folder, "{agent,client,status,boot}-*")) {
         for (Path file : old) {
            try {
               if (!inUse(file) && Files.getLastModifiedTime(file).toMillis() < System.currentTimeMillis() - 60000L) {
                  Files.deleteIfExists(file);
               }
            } catch (IOException e) {
               // Still in use.
            }
         }
      }
   }

   /** The Discord App ID from discord.txt next to the program, for the Discord Presence module. */
   private static String discord() {
      try {
         Path file = Path.of(System.getProperty(Update.BASE)).resolveSibling("discord.txt");
         Matcher id = Pattern.compile("(?m)^\\s*(\\d{17,20})\\s*$").matcher(Files.readString(file));
         return id.find() ? "app:" + id.group(1) + "|" : "";
      } catch (Exception e) {
         return "";
      }
   }
}
