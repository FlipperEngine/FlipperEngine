package flipperengine.injector;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

/**
 * The subscription side of the injector.
 *
 * <p>A person makes an account and waits; once the owner lets them in, the server hands over the client itself, wrapped with the key of this one computer, so the bytes are of no use on
 * any other. The client is never part of the download — it arrives only after a login the owner has approved, and it is tied to one machine.
 */
final class Account {
   /** Where the license server lives. Overridable for a local run with -Dflipperv2.license=http://127.0.0.1:8789 */
   private static final String SERVER = System.getProperty("flipperv2.license", "https://flipperengine-license.pages.dev").replaceAll("/+$", "");

   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12)).build();

   /** The note the server gave this computer after the first sign-in. It takes the place of name and password, and opens nothing without the keys in {@link Device}. The password itself is never kept. */
   private static final Object LOCK = new Object();

   private Account() {
   }

   /** What the server said about a login attempt. state is one of: approved, pending, wrong_device, blocked, expired, bad, offline. */
   record Status(String state, String token, long expiresAt) {
      boolean approved() {
         return "approved".equals(this.state);
      }
   }

   /** A client for one game version with the pass the game asks the server with, or why there is none, in words for the person. */
   record Delivery(byte[] client, String pass, String problem) {
      private static Delivery none(String problem) {
         return new Delivery(null, "", problem);
      }
   }

   /** Who signed in on this computer before, or "" when nobody did. */
   static String remembered() {
      return note()[0];
   }

   private static Path noteFile() {
      return configDir().resolve("session");
   }

   private static String[] note() {
      synchronized (LOCK) {
         try {
            String[] lines = Files.readString(noteFile(), StandardCharsets.UTF_8).trim().split("\n");
            if (lines.length == 2 && lines[0].matches("[a-zA-Z0-9_.-]{3,24}") && !lines[1].isBlank()) {
               return new String[]{lines[0], lines[1].trim()};
            }
         } catch (Exception e) {
            // Nobody signed in here yet.
         }

         return new String[]{"", ""};
      }
   }

   private static void keep(String name, String session) {
      synchronized (LOCK) {
         try {
            Path file = noteFile();
            Files.createDirectories(file.getParent());
            Path fresh = file.resolveSibling("session.new");
            Files.deleteIfExists(fresh);
            if (File.separatorChar == '/') {
               // Readable for this user alone from the first moment. On Windows the folder already is.
               Files.createFile(fresh, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
            }

            Files.writeString(fresh, name + "\n" + session + "\n", StandardCharsets.UTF_8);
            Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING);
         } catch (Exception e) {
            System.err.println("This sign-in could not be remembered: " + e);
         }
      }
   }

   static void signOut() {
      synchronized (LOCK) {
         try {
            Files.deleteIfExists(noteFile());
         } catch (Exception e) {
            System.err.println("Could not sign out: " + e);
         }
      }
   }

   /** Asks the server for this account; a name it does not know yet becomes a new account that waits for the owner. */
   static Status login(String username, String password) {
      return ask(username, "\"username\":" + quote(username) + ",\"password\":" + quote(password));
   }

   /** The same without a password, on a computer somebody signed in on before. */
   static Status resume() {
      String[] note = note();
      if (note[0].isEmpty()) {
         return new Status("signed_out", "", 0L);
      }

      Status status = ask(note[0], "\"session\":" + quote(note[1]));
      if ("signed_out".equals(status.state())) {
         signOut();
      }

      return status;
   }

   /** What this computer sends with a request to show that it is the one: its two open keys and its answer to a question of the server. */
   private static String proof(String purpose) throws Exception {
      String question = field(get("/api/challenge"), "challenge");
      String device = deviceId();
      String[] open = Device.open();
      String answer = Device.answer(String.join("|", "FlipperEngine computer", purpose, question, device, open[0], open[1]));
      return ",\"device\":" + quote(device) + ",\"challenge\":" + quote(question) + ",\"sign\":" + quote(open[0]) + ",\"seal\":" + quote(open[1]) + ",\"proof\":" + quote(answer) + "}";
   }

   /** A pass for the newest program, or "" when nobody is signed in here. */
   static String ticket() throws Exception {
      String session = note()[1];
      return session.isEmpty() ? "" : field(tell("/api/ticket", "{\"session\":" + quote(session) + proof("ticket"), 15), "ticket");
   }

   private static Status ask(String username, String fields) {
      try {
         String body = "{" + fields + proof("login");
         HttpResponse<String> res = HTTP.send(
            post("/api/login", HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build(),
            HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
         );
         String json = res.body();
         String state = field(json, "status");
         if (res.statusCode() != 200 || state.isEmpty()) {
            return new Status("offline", "", 0L);
         }

         String session = field(json, "session");
         if (!session.isEmpty() && !session.equals(note()[1])) {
            keep(username, session);
         }

         return new Status(state, field(json, "token"), number(json, "expiresAt"));
      } catch (Device.Unknown e) {
         return new Status("unknown_computer", "", 0L);
      } catch (Exception e) {
         return new Status("offline", "", 0L);
      }
   }

   /** The client for one game version, already unwrapped, ready to inject. Always the newest: the server is asked every time. */
   static Delivery client(String version) {
      Status status = resume();
      if (!status.approved()) {
         return Delivery.none(words(status.state()));
      }

      try {
         String body = "{\"token\":" + quote(status.token()) + ",\"device\":" + quote(deviceId()) + ",\"version\":" + quote(version) + "}";
         HttpResponse<byte[]> res = HTTP.send(
            post("/api/client", HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build(),
            HttpResponse.BodyHandlers.ofByteArray()
         );
         return switch (res.statusCode()) {
            case 200 -> {
               byte[] client = Device.unwrap(res.body(), res.headers().firstValue("x-open").orElse(""), status.token());
               yield Trust.client(version, sha256(client), res.headers().firstValue("x-signature").orElse(""))
                  ? new Delivery(client, res.headers().firstValue("x-game").orElse("").replaceAll("[^A-Za-z0-9._-]", ""), "")
                  : Delivery.none("This client is not signed by the owner of FlipperEngine, so it was not started. Tell the owner.");
            }
            case 404 -> Delivery.none("The client for Minecraft " + version + " is not on the server yet.");
            case 403 -> Delivery.none("The server did not allow this download. Sign in again.");
            default -> Delivery.none("The server has a problem. Try again in a minute.");
         };
      } catch (GeneralSecurityException e) {
         return Delivery.none("The download arrived damaged. Try again.");
      } catch (Exception e) {
         return Delivery.none(words("offline"));
      }
   }

   /** Shows the owner who plays: the name in the game and its skin, as everybody on a Minecraft server sees them. Nothing else goes along. */
   static void playing(String pass, String player) {
      if (pass.isEmpty() || !player.matches("[A-Za-z0-9_]{1,16}")) {
         return;
      }

      String skin = "";
      boolean slim = false;

      try {
         String id = field(ask("https://api.mojang.com/users/profiles/minecraft/" + player), "id");
         if (id.matches("[a-f0-9]{32}")) {
            String worn = new String(
               Base64.getDecoder().decode(field(ask("https://sessionserver.mojang.com/session/minecraft/profile/" + id), "value")), StandardCharsets.UTF_8
            );
            int from = worn.indexOf("\"SKIN\"");
            int cape = worn.indexOf("\"CAPE\"");
            worn = from < 0 ? "" : worn.substring(from, cape > from ? cape : worn.length());
            String address = field(worn, "url");
            skin = address.substring(address.lastIndexOf('/') + 1);
            slim = "slim".equals(field(worn, "model"));
         }
      } catch (Exception e) {
         // The name alone will do.
      }

      try {
         tell("/api/playing", "{\"token\":" + quote(pass) + ",\"player\":" + quote(player) + ",\"skin\":" + quote(skin) + ",\"slim\":" + slim + "}", 5);
      } catch (Exception e) {
         // The next start tells it.
      }
   }

   private static String ask(String address) throws Exception {
      HttpRequest request = HttpRequest.newBuilder(URI.create(address)).timeout(Duration.ofSeconds(2)).build();
      return HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).body();
   }

   /** Tells the server that this person said yes to Owner control. @return its answer, or "" when it did not take it */
   static String agree(Status status, String report) throws Exception {
      return tell("/api/helper/start", "{\"agreed\":true,\"token\":" + quote(status.token()) + ",\"device\":" + quote(deviceId()) + ",\"report\":" + report + "}", 20);
   }

   /** Sends something to the server and gives back what it answered, whatever that is. */
   static String tell(String path, String json, int seconds) throws Exception {
      return HTTP.send(
         post(path, HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8)).timeout(Duration.ofSeconds(seconds)).build(),
         HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
      ).body();
   }

   /** A page of the server that needs no sign-in. */
   static String get(String path) throws Exception {
      HttpResponse<String> res = HTTP.send(
         HttpRequest.newBuilder(URI.create(SERVER + path)).timeout(Duration.ofSeconds(8)).build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
      );
      if (res.statusCode() != 200) {
         throw new IOException("The server said " + res.statusCode());
      }

      return res.body();
   }

   static void download(String path, Path to) throws Exception {
      HttpResponse<Path> res = HTTP.send(
         HttpRequest.newBuilder(URI.create(SERVER + path)).timeout(Duration.ofMinutes(10)).build(), HttpResponse.BodyHandlers.ofFile(to)
      );
      if (res.statusCode() != 200) {
         throw new IOException("The server said " + res.statusCode());
      }
   }

   /** What a state means, for the person who reads it. */
   static String words(String state) {
      return switch (state) {
         case "approved" -> "";
         case "pending" -> "Your request reached the owner. The eye opens once you are approved.";
         case "wrong_device" -> "This account belongs to another computer. Ask the owner to reset it.";
         case "blocked" -> "Blocked by user. The owner closed this account.";
         case "expired" -> "Your subscription has ended. Ask the owner for more time.";
         case "signed_out" -> "Sign in again: the owner reset this account.";
         case "weak" -> "This name is new. A new account needs a password of 8 characters or more, without the name in it.";
         case "slow" -> "Too many tries. Wait 15 minutes and try again.";
         case "retry" -> "That took too long. Try again.";
         case "outdated" -> "This program is too old. Ask the owner for the newest one.";
         case "unknown_computer" -> "Your computer did not say which one it is. Close the program and open it again.";
         case "bad" -> "Wrong password, or this name is already taken.";
         default -> "No answer from the server. Check your internet and try again.";
      };
   }

   // --- this one machine --------------------------------------------------------

   /** A steady name for this computer, kept in the config folder. Resetting it (or the owner's reset) frees the account for a new machine. */
   static String deviceId() {
      try {
         Path file = configDir().resolve("device");
         if (Files.isRegularFile(file)) {
            String kept = Files.readString(file, StandardCharsets.UTF_8).trim();
            if (kept.matches("[a-f0-9]{16,128}")) {
               return kept;
            }
         }
         byte[] seed = new byte[32];
         new SecureRandom().nextBytes(seed);
         String id = hex(seed);
         Files.createDirectories(file.getParent());
         Files.writeString(file, id, StandardCharsets.UTF_8);
         return id;
      } catch (Exception e) {
         // A fallback that is at least steady on one machine.
         return hex(digest((System.getProperty("user.name", "") + "@" + System.getProperty("os.name", "") + "/" + UUID.nameUUIDFromBytes(
            (System.getProperty("user.home", "") + System.getProperty("user.name", "")).getBytes(StandardCharsets.UTF_8)
         )).getBytes(StandardCharsets.UTF_8)));
      }
   }

   static Path configDir() {
      String appdata = System.getenv("APPDATA");
      if (appdata != null && !appdata.isBlank()) {
         return Path.of(appdata, "FlipperEngine");
      }
      return Path.of(System.getProperty("user.home", "."), ".flipperengine");
   }

   // --- small helpers (no outside library) --------------------------------------

   private static HttpRequest.Builder post(String path, HttpRequest.BodyPublisher body) {
      return HttpRequest.newBuilder(URI.create(SERVER + path)).timeout(Duration.ofSeconds(30)).header("content-type", "application/json").POST(body);
   }

   static String sha256(byte[] in) {
      return hex(digest(in));
   }

   private static byte[] digest(byte[] in) {
      try {
         return MessageDigest.getInstance("SHA-256").digest(in);
      } catch (Exception e) {
         throw new IllegalStateException(e);
      }
   }

   private static String hex(byte[] b) {
      StringBuilder s = new StringBuilder(b.length * 2);
      for (byte x : b) {
         s.append(Character.forDigit((x >> 4) & 0xF, 16)).append(Character.forDigit(x & 0xF, 16));
      }
      return s.toString();
   }

   static String quote(String s) {
      StringBuilder out = new StringBuilder("\"");
      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         switch (c) {
            case '"' -> out.append("\\\"");
            case '\\' -> out.append("\\\\");
            case '\n' -> out.append("\\n");
            case '\r' -> out.append("\\r");
            case '\t' -> out.append("\\t");
            default -> {
               if (c < 0x20) {
                  out.append(String.format("\\u%04x", (int)c));
               } else {
                  out.append(c);
               }
            }
         }
      }
      return out.append('"').toString();
   }

   /** The text value of a top-level string field, or "" when it is missing. */
   static String field(String json, String name) {
      String key = "\"" + name + "\"";
      int at = json.indexOf(key);
      if (at < 0) {
         return "";
      }
      int colon = json.indexOf(':', at + key.length());
      if (colon < 0) {
         return "";
      }
      int i = colon + 1;
      while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
         i++;
      }
      if (i >= json.length() || json.charAt(i) != '"') {
         return "";
      }
      StringBuilder out = new StringBuilder();
      for (i++; i < json.length(); i++) {
         char c = json.charAt(i);
         if (c == '\\' && i + 1 < json.length()) {
            char n = json.charAt(++i);
            out.append(switch (n) {
               case 'n' -> '\n';
               case 'r' -> '\r';
               case 't' -> '\t';
               default -> n;
            });
         } else if (c == '"') {
            break;
         } else {
            out.append(c);
         }
      }
      return out.toString();
   }

   static long number(String json, String name) {
      String key = "\"" + name + "\"";
      int at = json.indexOf(key);
      if (at < 0) {
         return 0L;
      }
      int colon = json.indexOf(':', at + key.length());
      int i = colon + 1;
      while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
         i++;
      }
      int start = i;
      while (i < json.length() && (Character.isDigit(json.charAt(i)) || json.charAt(i) == '-')) {
         i++;
      }
      try {
         return start == i ? 0L : Long.parseLong(json.substring(start, i));
      } catch (NumberFormatException e) {
         return 0L;
      }
   }
}
