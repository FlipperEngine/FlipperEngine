package flipperengine.injector;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * The keys of this one computer. With the first it answers the server's question who it is, with the second it opens the client that was wrapped for it.
 *
 * <p>They are made here and never sent anywhere. The file they lie in is locked with something only this computer knows about itself, so a copy of the folder
 * is of no use on another one.
 */
final class Device {
   private static KeyPair sign;
   private static KeyPair seal;

   private Device() {
   }

   /** Thrown when the computer does not say who it is right now. The keys stay as they are and the next try may work. */
   static final class Unknown extends IOException {
      Unknown() {
         super("This computer could not be recognised");
      }
   }

   /** The two halves everybody may know. */
   static synchronized String[] open() throws Exception {
      load();
      return new String[]{text(sign.getPublic().getEncoded()), text(seal.getPublic().getEncoded())};
   }

   static synchronized String answer(String question) throws Exception {
      load();
      Signature hand = Signature.getInstance("Ed25519");
      hand.initSign(sign.getPrivate());
      hand.update(question.getBytes(StandardCharsets.UTF_8));
      return text(hand.sign());
   }

   /** Undoes what the server did for this computer: AES-GCM with a key that takes the half that never left it. */
   static synchronized byte[] unwrap(byte[] sealed, String open, String pass) throws Exception {
      load();
      KeyAgreement agreement = KeyAgreement.getInstance("X25519");
      agreement.init(seal.getPrivate());
      agreement.doPhase(half("X25519", open), true);
      String shared = HexFormat.of().formatHex(agreement.generateSecret());
      return cipher(Cipher.DECRYPT_MODE, digest(String.join("|", "FlipperEngine-computer", pass, open, shared)), sealed).doFinal(sealed, 12, sealed.length - 12);
   }

   private static void load() throws Exception {
      if (sign != null) {
         return;
      }

      Path file = Account.configDir().resolve("keys");
      String computer = computer();
      if (computer.isEmpty()) {
         throw new Unknown();
      }

      Files.createDirectories(file.getParent());
      // The program and Always inject may start at the same moment; only one of them makes the keys.
      try (FileChannel gate = FileChannel.open(file.resolveSibling("keys.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE); FileLock held = gate.lock()) {
         if (Files.isRegularFile(file)) {
            try {
               read(Files.readAllBytes(file), computer);
               return;
            } catch (AEADBadTagException | IllegalArgumentException e) {
               // It came from another computer. That one's keys are put aside, and this one gets its own.
               Files.move(file, file.resolveSibling("keys.other"), StandardCopyOption.REPLACE_EXISTING);
            }
         }

         KeyPair one = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
         KeyPair two = KeyPairGenerator.getInstance("X25519").generateKeyPair();
         write(file, String.join("\n", text(one.getPrivate().getEncoded()), text(one.getPublic().getEncoded()), text(two.getPrivate().getEncoded()), text(two.getPublic().getEncoded())), computer);
         sign = one;
         seal = two;
      }
   }

   private static void read(byte[] sealed, String computer) throws Exception {
      if (sealed.length < 12 + 16) {
         throw new IllegalArgumentException("too short");
      }

      String[] lines = new String(cipher(Cipher.DECRYPT_MODE, digest(computer), sealed).doFinal(sealed, 12, sealed.length - 12), StandardCharsets.UTF_8).split("\n");
      KeyPair one = new KeyPair(half("Ed25519", lines[1]), whole("Ed25519", lines[0]));
      KeyPair two = new KeyPair(half("X25519", lines[3]), whole("X25519", lines[2]));
      sign = one;
      seal = two;
   }

   private static void write(Path file, String lines, String computer) throws Exception {
      byte[] iv = new byte[12];
      new SecureRandom().nextBytes(iv);
      byte[] body = cipher(Cipher.ENCRYPT_MODE, digest(computer), iv).doFinal(lines.getBytes(StandardCharsets.UTF_8));
      byte[] all = new byte[12 + body.length];
      System.arraycopy(iv, 0, all, 0, 12);
      System.arraycopy(body, 0, all, 12, body.length);
      Path fresh = file.resolveSibling("keys.new");
      Files.deleteIfExists(fresh);
      if (java.io.File.separatorChar == '/') {
         Files.createFile(fresh, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
      }

      Files.write(fresh, all);
      Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING);
   }

   /** What only this computer and this user of it have: the number the system got when it was installed. "" when it does not tell. */
   private static String computer() {
      String id = "";
      String windows = System.getenv("SystemRoot");
      if (windows != null) {
         try {
            Process process = new ProcessBuilder(windows + "\\System32\\reg.exe", "query", "HKLM\\SOFTWARE\\Microsoft\\Cryptography", "/v", "MachineGuid", "/reg:64")
               .redirectErrorStream(true)
               .start();
            process.getOutputStream().close();
            Matcher found = Pattern.compile("REG_SZ\\s+([0-9a-fA-F-]{16,})").matcher(new String(process.getInputStream().readAllBytes(), StandardCharsets.ISO_8859_1));
            id = found.find() ? found.group(1).toLowerCase() : "";
         } catch (Exception e) {
            // Stays unknown.
         }
      } else {
         for (String place : new String[]{"/etc/machine-id", "/var/lib/dbus/machine-id"}) {
            try {
               id = id.isEmpty() ? Files.readString(Path.of(place), StandardCharsets.UTF_8).trim() : id;
            } catch (Exception e) {
               // The next place may have it.
            }
         }
      }

      return id.isEmpty() ? "" : "FlipperEngine keys|" + id + "|" + System.getProperty("user.name", "");
   }

   private static Cipher cipher(int mode, byte[] key, byte[] iv) throws Exception {
      Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv, 0, 12));
      return cipher;
   }

   private static byte[] digest(String text) throws Exception {
      return MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
   }

   private static PublicKey half(String kind, String text) throws Exception {
      return KeyFactory.getInstance(kind).generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(text)));
   }

   private static PrivateKey whole(String kind, String text) throws Exception {
      return KeyFactory.getInstance(kind).generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(text)));
   }

   private static String text(byte[] bytes) {
      return Base64.getEncoder().encodeToString(bytes);
   }
}
