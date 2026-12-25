package dev.lvstrng.FrTlean.managers;

import dev.lvstrng.FrTlean.FrTlean;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.class_1657;
import net.minecraft.class_3966;

public final class FriendManager {
   private final Set<String> friends = new HashSet<>();

   public void addFriend(class_1657 player) {
      this.friends.add(player.method_5477().getString());
   }

   public void removeFriend(class_1657 player) {
      this.friends.remove(player.method_5477().getString());
   }

   public boolean isFriend(class_1657 player) {
      return this.friends.contains(player.method_5477().getString());
   }

   public boolean isAimingOverFriend() {
      return FrTlean.mc.field_1765 instanceof class_3966 class_3966 && class_3966.method_17782() instanceof class_1657 class_1657
         ? this.isFriend(class_1657)
         : false;
   }
}
