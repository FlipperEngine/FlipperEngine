package dev.lvstrng.FrTlean.boost;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Bridge;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.lang.invoke.MethodHandle;
import java.util.ArrayList;
import java.util.List;
import java.util.SequencedMap;
import net.minecraft.class_1921;
import net.minecraft.class_4597;
import net.minecraft.class_9799;

/**
 * Minecraft 1.21.1 sends everything it has to the graphics card each time an entity needs another texture, hundreds of
 * times per frame in a crowd. Here every texture gets a buffer of its own for the time entities are drawn, and each buffer
 * is sent once at the end. Within one entity the textures keep their order, so what lies on top stays on top.
 */
public final class Batch {
   private static final MethodHandle BUFFERS = Bridge.mh(
      Batch.class,
      0,
      "net/minecraft/class_4597$class_4598",
      "field_20953",
      "Ljava/util/SequencedMap;",
      "(Lnet/minecraft/class_4597$class_4598;)Ljava/util/SequencedMap;"
   );
   private static final int OFF = 0;
   private static final int ENTITIES = 1;
   private static final int BLOCKS = 2;

   /** The order layers go out in when nothing else decides it. LOOSE marks layers that never touch the others of their entity. */
   private static final int SOLID = 0;
   private static final int OVERLAY = 1;
   private static final int CLEAR = 2;
   private static final int SHADOW = 3;
   private static final int TEXT = 4;
   private static final int LOOSE = 8;

   /** Buffers of layers nobody has asked for in this long are given back. */
   private static final long KEEP = 10_000_000_000L;
   private static final int MANY = 512;

   private static int stage;
   private static class_4597.class_4598 target;
   private static SequencedMap<class_1921, class_9799> buffers;
   /** Every layer keeps its buffer from frame to frame, so each grows only as far as its own layer needs. */
   private static final Reference2ObjectOpenHashMap<class_1921, Node> nodes = new Reference2ObjectOpenHashMap<>();
   private static final List<Node> used = new ArrayList<>();
   private static final List<Node> sorted = new ArrayList<>();
   private static long swept;
   private static long now;
   private static int entity;
   private static Node last;
   private static Node under;

   private static final class Node {
      final class_1921 layer;
      final int kind;
      final class_9799 buffer;
      final List<Node> below = new ArrayList<>(2);
      long seen;
      int entity;
      boolean drawing;
      boolean placed;

      Node(class_1921 layer) {
         this.layer = layer;
         this.kind = kind(layer);
         this.buffer = new class_9799(Math.max(Math.min(layer.method_22722(), 1 << 16), 1 << 13));
      }
   }

   private Batch() {
   }

   /** The game is about to draw the world. */
   @SuppressWarnings("unchecked")
   public static void begin() {
      end();
      now = System.nanoTime();
      if (now - swept > KEEP / 4 || nodes.size() > MANY) {
         swept = now;
         sweep(nodes.size() > MANY ? 0L : KEEP);
      }

      if (!Boost.draws) {
         return;
      }

      class_4597.class_4598 game = FrTlean.mc.method_22940().method_23000();
      // Iris and other mods bring a class of their own that already does this.
      if (game.getClass() != class_4597.class_4598.class) {
         return;
      }

      try {
         buffers = (SequencedMap<class_1921, class_9799>)(SequencedMap<?, ?>)(SequencedMap)BUFFERS.invokeExact(game);
         target = game;
         stage = ENTITIES;
      } catch (Throwable error) {
         Boost.failed("draws", error);
      }
   }

   private static void sweep(long keep) {
      nodes.values().removeIf(node -> {
         if (now - node.seen <= keep) {
            return false;
         }

         node.buffer.close();
         return true;
      });
   }

   /** Gives all memory back. */
   public static void clear() {
      if (stage == OFF && !nodes.isEmpty()) {
         now = System.nanoTime();
         sweep(-1L);
         target = null;
         buffers = null;
      }
   }

   /** The world is drawn. */
   public static void end() {
      if (stage != OFF) {
         draw();
         stage = OFF;
      }
   }

   /** The next entity or block starts. */
   public static void next() {
      entity++;
      under = null;
   }

   /** Someone asks the game for a layer to draw with. */
   public static void ask(class_4597.class_4598 self, class_1921 layer) {
      if (stage == OFF || self != target) {
         return;
      }

      Node node = last;
      if (node == null || node.layer != layer) {
         node = nodes.get(layer);
         if (node == null || !node.drawing) {
            if (buffers.containsKey(layer)) {
               return;
            }

            if (node == null) {
               if (!layer.method_43332()) {
                  return;
               }

               node = new Node(layer);
               nodes.put(layer, node);
            }

            node.drawing = true;
            node.placed = false;
            node.entity = entity - 1;
            node.seen = now;
            used.add(node);
            buffers.put(layer, node.buffer);
         }

         last = node;
      }

      if (node.entity != entity) {
         node.entity = entity;
         if ((node.kind & LOOSE) == 0) {
            if (under != null && !node.below.contains(under)) {
               node.below.add(under);
            }

            under = node;
         }
      }
   }

   /** All entities, or all blocks with a model, are collected. */
   public static void flush() {
      if (stage != OFF) {
         draw();
         stage = stage == ENTITIES ? BLOCKS : OFF;
      }
   }

   private static void draw() {
      if (used.isEmpty()) {
         return;
      }

      for (int kind = SOLID; kind <= TEXT; kind++) {
         for (int i = 0; i < used.size(); i++) {
            Node node = used.get(i);
            if ((node.kind & 7) == kind) {
               place(node);
            }
         }
      }

      for (int i = 0; i < sorted.size(); i++) {
         target.method_22994(sorted.get(i).layer);
      }

      for (int i = 0; i < used.size(); i++) {
         Node node = used.get(i);
         buffers.remove(node.layer);
         node.below.clear();
         node.drawing = false;
      }

      sorted.clear();
      used.clear();
      last = null;
      under = null;
   }

   private static void place(Node node) {
      if (!node.placed) {
         node.placed = true;
         for (int i = 0; i < node.below.size(); i++) {
            place(node.below.get(i));
         }

         sorted.add(node);
      }
   }

   private static int kind(class_1921 layer) {
      String text = layer.toString();
      int kind;
      if (text.startsWith("RenderType[entity_shadow:")) {
         kind = SHADOW | LOOSE;
      } else if (text.startsWith("RenderType[text") || text.startsWith("RenderType[lines")) {
         kind = TEXT;
      } else if (text.contains("armor_trims") || text.contains("depth_test[==]")) {
         // Painted on something solid, so it goes after all of those and nothing waits for it.
         kind = OVERLAY | LOOSE;
      } else if (text.contains("no_transparency")) {
         // Armor stands away from the body on every side.
         kind = text.startsWith("RenderType[armor_cutout_no_cull:") ? SOLID | LOOSE : SOLID;
      } else {
         kind = CLEAR;
      }

      return kind;
   }
}
