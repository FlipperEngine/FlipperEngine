package dev.lvstrng.FrTlean;

import java.io.IOException;
import net.fabricmc.api.ModInitializer;

public final class Main implements ModInitializer {
   public void onInitialize() {
      try {
         new FrTlean();
      } catch (InterruptedException | IOException var2) {
      }
   }
}
