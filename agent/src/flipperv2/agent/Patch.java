package flipperv2.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class Patch implements Opcodes {
   private static final String CI = "org/spongepowered/asm/mixin/injection/callback/CallbackInfo";
   private static final String CIR = "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable";
   private static final String ARGS = "org/spongepowered/asm/mixin/injection/invoke/arg/Args";
   private static final String ARGS_IMPL = "flipperv2/rt/ArgsImpl";
   /** What the mod loader calls the methods it copies into game classes for other mods. */
   private static final Pattern MIXIN_NAME = Pattern.compile("^[A-Za-z]+\\$[a-z]{3}\\d{3}\\$|\\$mixinextras\\$");
   private static final String[][] BOX = new String[][]{
      {"Z", "java/lang/Boolean", "booleanValue"},
      {"B", "java/lang/Byte", "byteValue"},
      {"C", "java/lang/Character", "charValue"},
      {"S", "java/lang/Short", "shortValue"},
      {"I", "java/lang/Integer", "intValue"},
      {"J", "java/lang/Long", "longValue"},
      {"F", "java/lang/Float", "floatValue"},
      {"D", "java/lang/Double", "doubleValue"}
   };

   private Patch() {
   }

   public static byte[] apply(byte[] var0, List<Patch.Inj> var1, Function<String, String> var2, List<String> var3) {
      ClassNode var4 = new ClassNode();
      new ClassReader(var0).accept(var4, 0);
      int var5 = 0;

      for (Patch.Inj var7 : var1) {
         int var8 = 0;
         boolean taken = false;

         for (MethodNode var10 : var4.methods) {
            if (var7.matches(var10)) {
               if (var7.kind.endsWith("!") && (changedByMod(var10) || var4.methods.stream().anyMatch(m -> m.name.equals(var7.at) && changedByMod(m)))) {
                  taken = true;
                  continue;
               }

               try {
                  var8 += apply(var4, var10, var7);
               } catch (Throwable var12) {
                  var3.add("FAIL " + var7.hOwner + "." + var7.hName + " -> " + var4.name + "." + var10.name + ": " + var12);
               }
            }
         }

         if (taken) {
            var3.add("LEFT " + var4.name + "." + var7.method + " to another mod");
         } else if (var8 == 0) {
            var3.add("MISS " + var7.hOwner.substring(var7.hOwner.lastIndexOf(47) + 1) + "." + var7.hName + " -> " + var4.name + "." + var7.method);
         }

         var5 += var8;
      }

      if (var5 == 0) {
         return null;
      } else {
         Patch.Frames var13 = new Patch.Frames(var2);
         var4.accept(var13);
         return var13.toByteArray();
      }
   }

   /** Whether another mod already put its own code into this method. Hooks marked with ! stay away from those. */
   private static boolean changedByMod(MethodNode method) {
      if (method.visibleAnnotations != null && method.visibleAnnotations.stream().anyMatch(a -> a.desc.endsWith("/MixinMerged;"))) {
         return true;
      }

      for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
         if (insn instanceof MethodInsnNode call && MIXIN_NAME.matcher(call.name).find()) {
            return true;
         }
      }

      return false;
   }

   /** The game's own object if asked for, then as many of the method's arguments as the handler takes. */
   private static InsnList arguments(ClassNode owner, MethodNode method, Patch.Inj hook, int skip, boolean head) {
      InsnList out = new InsnList();
      int left = Type.getArgumentTypes(hook.hDesc).length - skip;
      int slot = 0;
      if ((method.access & ACC_STATIC) == 0) {
         slot = 1;
      }

      if (hook.self) {
         out.add(new VarInsnNode(ALOAD, 0));
         left--;
      }

      Type[] types = Type.getArgumentTypes(method.desc);
      for (int i = 0; i < left; i++) {
         if (!head && written(method, slot)) {
            pushDefault(out, types[i]);
         } else {
            out.add(new VarInsnNode(types[i].getOpcode(ILOAD), slot));
         }

         slot += types[i].getSize();
      }

      return out;
   }

   private static MethodInsnNode handler(Patch.Inj hook) {
      return new MethodInsnNode(INVOKESTATIC, hook.hOwner, hook.hName, hook.hDesc, false);
   }

   /** Hooks for code that runs thousands of times per frame: a plain call to the handler and nothing else. */
   private static int light(ClassNode owner, MethodNode method, Patch.Inj hook, String kind) {
      switch (kind) {
         case "CALL": {
            InsnList code = arguments(owner, method, hook, 0, true);
            code.add(handler(hook));
            method.instructions.insert(code);
            return 1;
         }
         case "SKIP": {
            InsnList code = arguments(owner, method, hook, 0, true);
            code.add(handler(hook));
            LabelNode go = new LabelNode();
            code.add(new JumpInsnNode(IFEQ, go));
            Type result = Type.getReturnType(method.desc);
            if (result.getSort() == Type.VOID) {
               code.add(new InsnNode(RETURN));
            } else {
               pushDefault(code, result);
               code.add(new InsnNode(result.getOpcode(IRETURN)));
            }

            code.add(go);
            method.instructions.insert(code);
            return 1;
         }
         case "ARG": {
            int slot = (method.access & ACC_STATIC) == 0 ? 1 : 0;
            Type[] types = Type.getArgumentTypes(method.desc);
            for (int i = 0; i < hook.ordinal; i++) {
               slot += types[i].getSize();
            }

            InsnList code = arguments(owner, method, hook, 0, true);
            code.add(handler(hook));
            code.add(new VarInsnNode(types[hook.ordinal].getOpcode(ISTORE), slot));
            method.instructions.insert(code);
            return 1;
         }
         case "CALL_END":
         case "RETURNS": {
            List<AbstractInsnNode> ends = new ArrayList<>();
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
               if (insn.getOpcode() >= IRETURN && insn.getOpcode() <= RETURN) {
                  ends.add(insn);
               }
            }

            for (AbstractInsnNode end : ends) {
               // The value about to be returned is on the stack, which is where the handler of RETURNS wants it.
               InsnList code = arguments(owner, method, hook, kind.equals("RETURNS") ? 1 : 0, false);
               code.add(handler(hook));
               method.instructions.insertBefore(end, code);
            }

            return ends.size();
         }
         case "CALL_AT":
         case "RESULT": {
            List<AbstractInsnNode> calls = matchingCalls(method, hook);
            for (AbstractInsnNode call : calls) {
               InsnList code = arguments(owner, method, hook, kind.equals("RESULT") ? 1 : 0, false);
               code.add(handler(hook));
               if (kind.equals("RESULT")) {
                  method.instructions.insert(call, code);
               } else {
                  method.instructions.insertBefore(call, code);
               }
            }

            return calls.size();
         }
         default:
            return -1;
      }
   }

   private static int apply(ClassNode var0, MethodNode var1, Patch.Inj var2) {
      boolean var3 = (var1.access & 8) != 0;
      String var4 = var2.kind.endsWith("!") ? var2.kind.substring(0, var2.kind.length() - 1) : var2.kind;
      int quick = light(var0, var1, var2, var4);
      if (quick >= 0) {
         return quick;
      }

      return switch (var4) {
         case "HEAD" -> {
            AbstractInsnNode var19 = var1.instructions.getFirst();
            InsnList var25 = callback(var0, var1, var2, var3, -1);
            if (var1.name.equals("<init>")) {
               yield 0;
            } else {
               var1.instructions.insert(var25);
               yield 1;
            }
         }
         case "RETURN", "TAIL" -> {
            List<AbstractInsnNode> var18 = new ArrayList<>();

            for (AbstractInsnNode var23 = var1.instructions.getFirst(); var23 != null; var23 = var23.getNext()) {
               if (var23.getOpcode() >= 172 && var23.getOpcode() <= 177) {
                  var18.add(var23);
               }
            }

            if (var18.isEmpty()) {
               yield 0;
            } else {
               if (var2.kind.equals("TAIL")) {
                  var18 = List.of(var18.get(var18.size() - 1));
               }

               for (AbstractInsnNode var29 : var18) {
                  var1.instructions.insertBefore(var29, callback(var0, var1, var2, var3, var29.getOpcode()));
               }

               yield var18.size();
            }
         }
         case "INVOKE" -> {
            int var17 = 0;

            for (AbstractInsnNode var28 : matchingCalls(var1, var2)) {
               var1.instructions.insertBefore(var28, callback(var0, var1, var2, var3, -2));
               var17++;
            }

            yield var17;
         }
         case "REDIRECT_FIELD" -> {
            int var16 = 0;
            int var21 = 0;

            for (AbstractInsnNode var27 = var1.instructions.getFirst(); var27 != null; var27 = var27.getNext()) {
               if (var27 instanceof FieldInsnNode var31
                  && var2.at.equals("L" + var31.owner + ";" + var31.name + ":" + var31.desc)
                  && (var2.ordinal < 0 || var21++ == var2.ordinal)) {
                  InsnList var33 = new InsnList();
                  if (var31.getOpcode() == 180 && var2.self) {
                     var33.add(new VarInsnNode(25, 0));
                     var33.add(new InsnNode(95));
                  }

                  var33.add(new MethodInsnNode(184, var2.hOwner, var2.hName, var2.hDesc, false));
                  var1.instructions.insertBefore(var31, var33);
                  var1.instructions.remove(var31);
                  var16++;
                  break;
               }
            }

            yield var16;
         }
         case "REDIRECT_INVOKE" -> {
            int var15 = 0;

            for (AbstractInsnNode var26 : matchingCalls(var1, var2)) {
               MethodInsnNode var30 = (MethodInsnNode)var26;
               InsnList var32 = new InsnList();
               if (var2.self) {
                  int[] var34 = spill(var1, var32, var30);
                  var32.add(new VarInsnNode(25, 0));
                  reload(var32, var30, var34);
               }

               var32.add(new MethodInsnNode(184, var2.hOwner, var2.hName, var2.hDesc, false));
               var1.instructions.insertBefore(var30, var32);
               var1.instructions.remove(var30);
               var15++;
            }

            yield var15;
         }
         case "MODIFY_ARGS" -> {
            int var6 = 0;

            for (AbstractInsnNode var8 : matchingCalls(var1, var2)) {
               MethodInsnNode var9 = (MethodInsnNode)var8;
               Type[] var10 = Type.getArgumentTypes(var9.desc);
               InsnList var11 = new InsnList();
               int[] var12 = new int[var10.length];

               for (int var13 = var10.length - 1; var13 >= 0; var13--) {
                  var12[var13] = var1.maxLocals;
                  var1.maxLocals = var1.maxLocals + var10[var13].getSize();
                  var11.add(new VarInsnNode(var10[var13].getOpcode(54), var12[var13]));
               }

               int var35 = var1.maxLocals++;
               var11.add(new TypeInsnNode(187, "flipperv2/rt/ArgsImpl"));
               var11.add(new InsnNode(89));
               var11.add(new LdcInsnNode(var10.length));
               var11.add(new TypeInsnNode(189, "java/lang/Object"));

               for (int var14 = 0; var14 < var10.length; var14++) {
                  var11.add(new InsnNode(89));
                  var11.add(new LdcInsnNode(var14));
                  var11.add(new VarInsnNode(var10[var14].getOpcode(21), var12[var14]));
                  box(var11, var10[var14]);
                  var11.add(new InsnNode(83));
               }

               var11.add(new MethodInsnNode(183, "flipperv2/rt/ArgsImpl", "<init>", "([Ljava/lang/Object;)V", false));
               var11.add(new VarInsnNode(58, var35));
               if (var2.self) {
                  var11.add(new VarInsnNode(25, 0));
               }

               var11.add(new VarInsnNode(25, var35));
               var11.add(new MethodInsnNode(184, var2.hOwner, var2.hName, var2.hDesc, false));

               for (int var36 = 0; var36 < var10.length; var36++) {
                  var11.add(new VarInsnNode(25, var35));
                  var11.add(new LdcInsnNode(var36));
                  var11.add(new MethodInsnNode(182, "org/spongepowered/asm/mixin/injection/invoke/arg/Args", "get", "(I)Ljava/lang/Object;", false));
                  unbox(var11, var10[var36]);
               }

               var1.instructions.insertBefore(var9, var11);
               var6++;
            }

            yield var6;
         }
         default -> throw new IllegalArgumentException("unknown kind " + var2.kind);
      };
   }

   /** A target that starts with * names only the end. It still fits when another mod has wrapped the call in a method of its own. */
   private static boolean calls(String wanted, MethodInsnNode call) {
      String name = "L" + call.owner + ";" + call.name + call.desc;
      return wanted.startsWith("*") ? name.endsWith(wanted.substring(1)) : wanted.equals(name);
   }

   private static List<AbstractInsnNode> matchingCalls(MethodNode var0, Patch.Inj var1) {
      ArrayList var2 = new ArrayList();
      int var3 = 0;

      for (AbstractInsnNode var4 = var0.instructions.getFirst(); var4 != null; var4 = var4.getNext()) {
         if (var4 instanceof MethodInsnNode var5
            && calls(var1.at, var5)
            && (var1.ordinal < 0 || var3++ == var1.ordinal)) {
            var2.add(var4);
         }
      }

      return var2;
   }

   private static int[] spill(MethodNode var0, InsnList var1, MethodInsnNode var2) {
      ArrayList var3 = new ArrayList();
      if (var2.getOpcode() != 184) {
         var3.add(Type.getObjectType(var2.owner));
      }

      var3.addAll(List.of(Type.getArgumentTypes(var2.desc)));
      int[] var4 = new int[var3.size()];

      for (int var5 = var3.size() - 1; var5 >= 0; var5--) {
         var4[var5] = var0.maxLocals;
         var0.maxLocals = var0.maxLocals + ((Type)var3.get(var5)).getSize();
         var1.add(new VarInsnNode(((Type)var3.get(var5)).getOpcode(54), var4[var5]));
      }

      return var4;
   }

   private static void reload(InsnList var0, MethodInsnNode var1, int[] var2) {
      ArrayList var3 = new ArrayList();
      if (var1.getOpcode() != 184) {
         var3.add(Type.getObjectType(var1.owner));
      }

      var3.addAll(List.of(Type.getArgumentTypes(var1.desc)));

      for (int var4 = 0; var4 < var3.size(); var4++) {
         var0.add(new VarInsnNode(((Type)var3.get(var4)).getOpcode(21), var2[var4]));
      }
   }

   private static InsnList callback(ClassNode var0, MethodNode var1, Patch.Inj var2, boolean var3, int var4) {
      InsnList var5 = new InsnList();
      Type[] var6 = Type.getArgumentTypes(var2.hDesc);
      Type var7 = var6[var6.length - 1];
      boolean var8 = var7.getInternalName().equals("org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable");
      Type var9 = Type.getReturnType(var1.desc);
      int var10 = var1.maxLocals++;
      int var11 = -1;
      if (var8 && var4 >= 172 && var4 <= 176) {
         var11 = var1.maxLocals;
         var1.maxLocals = var1.maxLocals + var9.getSize();
         var5.add(new VarInsnNode(var9.getOpcode(54), var11));
      }

      var5.add(
         new TypeInsnNode(
            187, var8 ? "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable" : "org/spongepowered/asm/mixin/injection/callback/CallbackInfo"
         )
      );
      var5.add(new InsnNode(89));
      var5.add(new LdcInsnNode(var1.name));
      var5.add(new InsnNode(var2.cancellable ? 4 : 3));
      if (var11 >= 0) {
         var5.add(new VarInsnNode(var9.getOpcode(21), var11));
         String var12 = var9.getSort() != 10 && var9.getSort() != 9 ? var9.getDescriptor() : "Ljava/lang/Object;";
         var5.add(
            new MethodInsnNode(
               183, "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable", "<init>", "(Ljava/lang/String;Z" + var12 + ")V", false
            )
         );
      } else {
         var5.add(
            new MethodInsnNode(
               183,
               var8 ? "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable" : "org/spongepowered/asm/mixin/injection/callback/CallbackInfo",
               "<init>",
               "(Ljava/lang/String;Z)V",
               false
            )
         );
      }

      var5.add(new VarInsnNode(58, var10));
      if (var2.self) {
         var5.add(new VarInsnNode(25, 0));
      }

      int var17 = var6.length - 1 - (var2.self ? 1 : 0);
      Type[] var13 = Type.getArgumentTypes(var1.desc);
      int var14 = var3 ? 0 : 1;

      for (int var15 = 0; var15 < var17; var15++) {
         Type var16 = var13[var15];
         if (var4 != -1 && written(var1, var14)) {
            pushDefault(var5, var16);
         } else {
            var5.add(new VarInsnNode(var16.getOpcode(21), var14));
         }

         var14 += var16.getSize();
      }

      var5.add(new VarInsnNode(25, var10));
      var5.add(new MethodInsnNode(184, var2.hOwner, var2.hName, var2.hDesc, false));
      if (var11 >= 0) {
         var5.add(new VarInsnNode(25, var10));
         returnValue(var5, var9);
      } else if (var2.cancellable && var4 == -1) {
         LabelNode var18 = new LabelNode();
         var5.add(new VarInsnNode(25, var10));
         var5.add(new MethodInsnNode(182, "org/spongepowered/asm/mixin/injection/callback/CallbackInfo", "isCancelled", "()Z", false));
         var5.add(new JumpInsnNode(153, var18));
         if (var9.getSort() == 0) {
            var5.add(new InsnNode(177));
         } else {
            var5.add(new VarInsnNode(25, var10));
            if (!var8) {
               var5.add(new TypeInsnNode(192, "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable"));
            }

            returnValue(var5, var9);
            var5.add(new InsnNode(var9.getOpcode(172)));
         }

         var5.add(var18);
      }

      return var5;
   }

   private static boolean written(MethodNode var0, int var1) {
      for (AbstractInsnNode var2 = var0.instructions.getFirst(); var2 != null; var2 = var2.getNext()) {
         if (var2 instanceof VarInsnNode var3
            && var3.getOpcode() >= 54
            && var3.getOpcode() <= 58
            && (var3.var == var1 || var3.var == var1 - 1 && (var3.getOpcode() == 55 || var3.getOpcode() == 57))) {
            return true;
         }

         if (var2 instanceof IincInsnNode var4 && var4.var == var1) {
            return true;
         }
      }

      return false;
   }

   private static void returnValue(InsnList var0, Type var1) {
      switch (var1.getSort()) {
         case 9:
         case 10:
            var0.add(
               new MethodInsnNode(182, "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable", "getReturnValue", "()Ljava/lang/Object;", false)
            );
            var0.add(new TypeInsnNode(192, var1.getInternalName()));
            break;
         default:
            var0.add(
               new MethodInsnNode(
                  182,
                  "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable",
                  "getReturnValue" + var1.getDescriptor(),
                  "()" + var1.getDescriptor(),
                  false
               )
            );
      }
   }

   private static void pushDefault(InsnList var0, Type var1) {
      switch (var1.getSort()) {
         case 6:
            var0.add(new InsnNode(11));
            break;
         case 7:
            var0.add(new InsnNode(9));
            break;
         case 8:
            var0.add(new InsnNode(14));
            break;
         case 9:
         case 10:
            var0.add(new InsnNode(1));
            break;
         default:
            var0.add(new InsnNode(3));
      }
   }

   private static void box(InsnList var0, Type var1) {
      for (String[] var5 : BOX) {
         if (var5[0].equals(var1.getDescriptor())) {
            var0.add(new MethodInsnNode(184, var5[1], "valueOf", "(" + var5[0] + ")L" + var5[1] + ";", false));
            return;
         }
      }
   }

   private static void unbox(InsnList var0, Type var1) {
      for (String[] var5 : BOX) {
         if (var5[0].equals(var1.getDescriptor())) {
            var0.add(new TypeInsnNode(192, var5[1]));
            var0.add(new MethodInsnNode(182, var5[1], var5[2], "()" + var5[0], false));
            return;
         }
      }

      var0.add(new TypeInsnNode(192, var1.getInternalName()));
   }

   static IntInsnNode unused() {
      return null;
   }

   static final class Frames extends ClassWriter {
      private final Function<String, String> superOf;

      Frames(Function<String, String> var1) {
         super(2);
         this.superOf = var1;
      }

      protected String getCommonSuperClass(String var1, String var2) {
         ArrayList var3 = new ArrayList();
         String var4 = var1;

         while (var4 != null) {
            var3.add(var4);
            var4 = this.superOf.apply(var4);
         }

         for (String var5 = var2; var5 != null; var5 = this.superOf.apply(var5)) {
            if (var3.contains(var5)) {
               return var5;
            }
         }

         return "java/lang/Object";
      }
   }

   public record Inj(
      String kind, String owner, String method, String at, int ordinal, String hOwner, String hName, String hDesc, boolean cancellable, boolean self
   ) {
      public static Patch.Inj parse(String var0) {
         String[] var1 = var0.split("\t");
         return new Patch.Inj(
            var1[0], var1[1], var1[2], var1[3], Integer.parseInt(var1[4]), var1[5], var1[6], var1[7], var1[8].equals("1"), var1[9].equals("1")
         );
      }

      public String line() {
         return String.join(
            "\t",
            this.kind,
            this.owner,
            this.method,
            this.at,
            String.valueOf(this.ordinal),
            this.hOwner,
            this.hName,
            this.hDesc,
            this.cancellable ? "1" : "0",
            this.self ? "1" : "0"
         );
      }

      boolean matches(MethodNode var1) {
         return this.method.indexOf(40) < 0 ? var1.name.equals(this.method) : (var1.name + var1.desc).equals(this.method);
      }
   }
}
