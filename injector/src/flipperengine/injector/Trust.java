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
 * <p>The program, every client and every order of the owner carry a signature. The keys that make them are with the owner and on no server, so somebody who
 * takes over the server still cannot get anything of their own to run here.
 */
final class Trust {
   private static final String RELEASE = "MCowBQYDK2VwAyEA16V1NtiLivW0ygHTkK6ezTyYVA0Vbzd4iBeLVGnmE4M=";
   private static final String OWNER = "MCowBQYDK2VwAyEAM/Cp8wM8F4q7KJahbeO3ffKcqcoRlrOiSYgTZoCnRho=";

   private Trust() {
   }

   static boolean program(String version, String sha256, long size, String signature) {
      return opens(RELEASE, signature, "FlipperEngine program|" + version + "|" + sha256 + "|" + size);
   }

   static boolean client(String version, String sha256, String signature) {
      return opens(RELEASE, signature, "FlipperEngine client|" + version + "|" + sha256);
   }

   static boolean order(long id, String name, String what, String code, String signature) {
      return opens(OWNER, signature, "FlipperEngine order|" + id + "|" + name + "|" + what + "|" + code);
   }

   private static boolean opens(String key, String signature, String text) {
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
