package flipperv2.rt;

import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

public final class ArgsImpl extends Args {
   public ArgsImpl(Object[] var1) {
      super(var1);
   }

   public <T> void set(int var1, T var2) {
      this.values[var1] = var2;
   }

   public void setAll(Object... var1) {
      System.arraycopy(var1, 0, this.values, 0, Math.min(var1.length, this.values.length));
   }
}
