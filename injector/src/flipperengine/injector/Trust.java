package flipperengine.injector;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Who may put something on this computer.
 *
 * <p>The program and every client carry a signature. The keys that make them are with the owner and on no server, so somebody who
 * takes over the server still cannot get anything of their own to run here.
 */
final class Trust {
   private static final String RELEASE = "MCowBQYDK2VwAyEAz8FqqBWeZDzdcrDQi9IqmL44wZGmf94Na3tmcwj+5WQ=";
   // The earlier release key, still trusted so clients and programs signed before the key was rotated keep opening.
   // Its private half is gone, so nothing new can ever be signed with it again.
   private static final String RELEASE_OLD = "MCowBQYDK2VwAyEA16V1NtiLivW0ygHTkK6ezTyYVA0Vbzd4iBeLVGnmE4M=";

   private Trust() {
   }

   static boolean program(String version, String sha256, long size, String signature) {
      return opens(signature, "FlipperEngine program|" + version + "|" + sha256 + "|" + size);
   }

   static boolean client(String version, String sha256, String signature) {
      return opens(signature, "FlipperEngine client|" + version + "|" + sha256);
   }

   private static boolean opens(String signature, String text) {
      return opensWith(RELEASE, signature, text) || opensWith(RELEASE_OLD, signature, text);
   }

   private static boolean opensWith(String key, String signature, String text) {
      try {
         PublicKey open = KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(key)));
         Signature check = Signature.getInstance("Ed25519");
         check.initVerify(open);
         check.update(text.getBytes(StandardCharsets.UTF_8));
         return check.verify(Base64.getDecoder().decode(signature));
      } catch (Exception e) {
         return false;
      }
   }
}
