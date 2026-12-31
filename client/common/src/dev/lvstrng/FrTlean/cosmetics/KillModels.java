package dev.lvstrng.FrTlean.cosmetics;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The models of the kill effects. The shuttle is a real one, with a round nose, delta wings, a tail and three engines, but its hull is formed like a body:
 * round muscles that press against each other, over a frame of ribs and plates. In here x is to the right, y is up and the front is -z, in sixteenths of a block.
 */
final class KillModels {
   private static final Mesh.Material TILE = new Mesh.Material(0xFF6E7684, 0xFFD5DAE2, 0xFFFFFFFF, 18.0, 0.45, false);
   private static final Mesh.Material PLATE = new Mesh.Material(0xFF59606D, 0xFFB9C0CB, 0xFFF1F4F8, 18.0, 0.40, false);
   private static final Mesh.Material HEAT = new Mesh.Material(0xFF0A0B0E, 0xFF23262D, 0xFF5A616E, 24.0, 0.55, false);
   private static final Mesh.Material VISOR = new Mesh.Material(0xFF050A18, 0xFF1C4C8C, 0xFFA9DBFF, 40.0, 1.0, false);
   private static final Mesh.Material SEAM = new Mesh.Material(0xFF2E333D, 0xFF7D8592, 0xFFB9C0CB, 10.0, 0.2, false);
   private static final Mesh.Material BELLY = new Mesh.Material(0xFF101217, 0xFF343943, 0xFF9AA4B4, 20.0, 0.55, false);
   private static final Mesh.Material NOZZLE = new Mesh.Material(0xFF15171C, 0xFF5E6672, 0xFFE3EAF2, 40.0, 0.9, false);
   private static final Mesh.Material FIRE = new Mesh.Material(0xFFFF8A1E, 0xFFFFA63A, 0xFFFFD27A, 4.0, 0.0, true);
   private static final Mesh.Material CORE = new Mesh.Material(0xFFFFF0C8, 0xFFFFFFFF, 0xFFFFFFFF, 4.0, 0.0, true);
   private static final Mesh.Material GOLD = new Mesh.Material(0xFF6B4506, 0xFFD69E22, 0xFFFFEDA0, 22.0, 0.75, false);
   private static final Mesh.Material SMOKE = new Mesh.Material(0xFFB4BAC2, 0xFFF2F4F7, 0xFFFFFFFF, 4.0, 0.1, false);
   private static final Map<String, Mesh> BUILT = new HashMap<>();
   /** Where the arms are fixed to the shuttle, and how long their two halves are. */
   static final double[] SHOULDER = {9.8, -1.5, -9.0};
   static final double[][] ENGINES = {{0.0, 4.2}, {-3.1, -0.6}, {3.1, -0.6}};
   static final double UPPER = 10.0;
   static final double FORE = 11.5;

   private KillModels() {
   }

   private interface Shape {
      /** How far this place is from the surface; below zero inside. */
      double at(double x, double y, double z);
   }

   private interface Paint {
      Mesh.Material at(double x, double y, double z);
   }

   private static synchronized Mesh get(String name, Supplier<Mesh> build) {
      Mesh mesh = BUILT.get(name);
      if (mesh == null) {
         mesh = build.get();
         BUILT.put(name, mesh);
      }

      return mesh;
   }

   /** Builds the large ones ahead of time, away from the game's own thread. */
   static void prepare() {
      Thread builder = new Thread(() -> {
         shuttle();
         upperArm();
         foreArm();
      }, "Render worker");
      builder.setDaemon(true);
      builder.start();
   }

   private static double ball(double x, double y, double z, double cx, double cy, double cz, double rx, double ry, double rz) {
      double a = (x - cx) / rx;
      double b = (y - cy) / ry;
      double c = (z - cz) / rz;
      double k = Math.sqrt(a * a + b * b + c * c);
      double g = Math.sqrt(a * a / (rx * rx) + b * b / (ry * ry) + c * c / (rz * rz));
      return g < 1.0E-9 ? -Math.min(rx, Math.min(ry, rz)) : k * (k - 1.0) / g;
   }

   private static double box(double x, double y, double z, double cx, double cy, double cz, double hx, double hy, double hz, double round) {
      double a = Math.abs(x - cx) - hx + round;
      double b = Math.abs(y - cy) - hy + round;
      double c = Math.abs(z - cz) - hz + round;
      double out = Math.sqrt(Math.max(a, 0.0) * Math.max(a, 0.0) + Math.max(b, 0.0) * Math.max(b, 0.0) + Math.max(c, 0.0) * Math.max(c, 0.0));
      return out + Math.min(0.0, Math.max(a, Math.max(b, c))) - round;
   }

   /** Two shapes grown together; the smaller the third number, the deeper the line between them. */
   private static double join(double a, double b, double soft) {
      double h = Math.max(soft - Math.abs(a - b), 0.0) / soft;
      return Math.min(a, b) - h * h * soft * 0.25;
   }

   /** Lays plates over a shape: in every small cell the surface runs through there is one corner, and the corners of cells side by side make a plate. */
   private static void build(Mesh mesh, Shape shape, Paint paint, double size, double[] low, double[] high) {
      mesh.solid = true;
      int nx = (int)Math.ceil((high[0] - low[0]) / size) + 1;
      int ny = (int)Math.ceil((high[1] - low[1]) / size) + 1;
      int nz = (int)Math.ceil((high[2] - low[2]) / size) + 1;
      double[][][] far = new double[nx][ny][nz];

      for (int i = 0; i < nx; i++) {
         for (int j = 0; j < ny; j++) {
            for (int k = 0; k < nz; k++) {
               far[i][j][k] = shape.at(low[0] + i * size, low[1] + j * size, low[2] + k * size);
            }
         }
      }

      Corner[][][] corners = new Corner[nx][ny][nz];

      for (int i = 0; i < nx - 1; i++) {
         for (int j = 0; j < ny - 1; j++) {
            for (int k = 0; k < nz - 1; k++) {
               corners[i][j][k] = corner(far, i, j, k, shape, paint, size, low);
            }
         }
      }

      for (int i = 1; i < nx - 1; i++) {
         for (int j = 1; j < ny - 1; j++) {
            for (int k = 1; k < nz - 1; k++) {
               boolean in = far[i][j][k] < 0.0;
               if (in != far[i + 1][j][k] < 0.0) {
                  plate(mesh, corners[i][j - 1][k - 1], corners[i][j][k - 1], corners[i][j][k], corners[i][j - 1][k]);
               }

               if (in != far[i][j + 1][k] < 0.0) {
                  plate(mesh, corners[i - 1][j][k - 1], corners[i][j][k - 1], corners[i][j][k], corners[i - 1][j][k]);
               }

               if (in != far[i][j][k + 1] < 0.0) {
                  plate(mesh, corners[i - 1][j - 1][k], corners[i][j - 1][k], corners[i][j][k], corners[i - 1][j][k]);
               }
            }
         }
      }
   }

   private record Corner(float[] at, float[] facing, int color) {
   }

   private static Corner corner(double[][][] far, int i, int j, int k, Shape shape, Paint paint, double size, double[] low) {
      double[] sum = new double[3];
      int cuts = 0;

      for (int a = 0; a < 8; a++) {
         for (int axis = 0; axis < 3; axis++) {
            int b = a | 1 << axis;
            if (a == b) {
               continue;
            }

            double one = far[i + (a & 1)][j + (a >> 1 & 1)][k + (a >> 2)];
            double two = far[i + (b & 1)][j + (b >> 1 & 1)][k + (b >> 2)];
            if (one < 0.0 == two < 0.0) {
               continue;
            }

            for (int c = 0; c < 3; c++) {
               sum[c] += (a >> c & 1) + (c == axis ? one / (one - two) : 0.0);
            }

            cuts++;
         }
      }

      if (cuts == 0) {
         return null;
      }

      double[] p = {low[0] + (i + sum[0] / cuts) * size, low[1] + (j + sum[1] / cuts) * size, low[2] + (k + sum[2] / cuts) * size};
      double e = 0.30;
      double[] n = Mesh.norm(new double[]{
         shape.at(p[0] + e, p[1], p[2]) - shape.at(p[0] - e, p[1], p[2]),
         shape.at(p[0], p[1] + e, p[2]) - shape.at(p[0], p[1] - e, p[2]),
         shape.at(p[0], p[1], p[2] + e) - shape.at(p[0], p[1], p[2] - e)
      });
      // How open it is in front of this place: between two muscles it is dark.
      double open = 1.0;

      for (double reach = 0.9; reach < 4.0; reach *= 2.0) {
         open -= Math.max(0.0, reach - shape.at(p[0] + n[0] * reach, p[1] + n[1] * reach, p[2] + n[2] * reach)) / reach * 0.42;
      }

      double[] turned = {-n[0], -n[1], n[2]};
      return new Corner(
         new float[]{(float)-p[0], (float)-p[1], (float)p[2]}, new float[]{(float)turned[0], (float)turned[1], (float)turned[2]},
         Mesh.blend(0xFF000000, paint.at(p[0], p[1], p[2]).shade(turned), 0.20 + 0.80 * Math.max(0.0, open))
      );
   }

   private static void plate(Mesh mesh, Corner... corners) {
      float[] pos = new float[12];
      float[] nrm = new float[12];
      int[] color = new int[4];

      for (int c = 0; c < 4; c++) {
         System.arraycopy(corners[c].at(), 0, pos, c * 3, 3);
         System.arraycopy(corners[c].facing(), 0, nrm, c * 3, 3);
         color[c] = corners[c].color();
      }

      mesh.pos.add(pos);
      mesh.nrm.add(nrm);
      mesh.col.add(color);
      mesh.glow.add(false);
   }

   /** The hull without what lies on it: a high body with a flat belly, and a blunt nose that sinks to the front. */
   private static double trunk(double a, double y, double z) {
      double nose = Math.max(0.0, Math.min(1.0, (-12.0 - z) / 16.0));
      double thin = Math.sqrt(Math.max(0.0, 1.0 - Math.pow(nose, 2.3)));
      double middle = -2.4 * nose * nose;
      double wide = 6.3 * thin;
      double top = 6.6 * thin * (1.0 - 0.30 * Math.sin(Math.min(1.0, nose * 1.3) * Math.PI / 2.0));
      double low = 5.9 * thin;
      double high = y > middle ? top : low;
      // Rounder above than below
      double power = y > middle ? 2.3 : 3.6;
      double k = Math.pow(Math.pow(a / Math.max(0.05, wide), power) + Math.pow(Math.abs(y - middle) / Math.max(0.05, high), power), 1.0 / power);
      return Math.max((k - 1.0) * Math.max(0.3, Math.min(wide, high)), Math.max(-27.8 - z, z - 22.0));
   }

   private static double hull(double x, double y, double z) {
      double a = Math.abs(x);
      double body = trunk(a, y, z);
      // The frames show through the plates behind the shoulders
      double frame = Math.abs(((z + 100.0) % 4.4) - 2.2);
      if (z > -1.0 && z < 21.0) {
         body -= 0.42 * Math.max(0.0, 1.0 - frame / 0.75);
      }

      // The cabin
      body = join(body, ball(a, y, z, 0.0, 3.2, -14.2, 5.0, 4.0, 6.0), 1.6);
      // Chest and six pack along the belly
      body = join(body, ball(a, y, z, 3.4, -5.0, -9.6, 3.7, 3.4, 4.3), 0.5);

      for (int i = 0; i < 3; i++) {
         body = join(body, ball(a, y, z, 2.35, -5.2, -2.6 + i * 4.3, 2.3, 2.6, 2.1), 0.4);
      }

      // Neck, shoulder blades, the wide muscles of the back, and the ribs of the side one after the other
      body = join(body, ball(a, y, z, 4.0, 4.2, -7.2, 3.9, 3.4, 4.6), 0.6);
      body = join(body, ball(a, y, z, 6.0, 1.6, -5.0, 3.1, 4.8, 5.4), 0.5);
      body = join(body, ball(a, y, z, 6.4, -2.4, -9.0, 3.0, 3.2, 4.4), 0.6);

      for (int i = 0; i < 4; i++) {
         double c = 1.4 + i * 3.4;
         body = join(body, ball(a, y, z + (y + 0.6) * 0.45, 6.1, -0.6 - i * 0.2, c, 1.7, 4.0, 1.65), 0.35);
      }

      // The two engine pods beside the tail
      return join(body, ball(a, y, z, 4.0, 5.2, 17.2, 3.0, 3.1, 6.4), 0.5);
   }

   /** Where a wing begins at this distance from the middle: flat first, then the real wing. */
   private static double edge(double a) {
      return a < 10.5 ? -5.0 + (a - 6.0) * 2.3 : 5.35 + (a - 10.5) * 0.92;
   }

   private static double wings(double x, double y, double z) {
      double a = Math.abs(x);
      double thick = 1.35 - a * 0.030;
      double wing = Math.max(Math.abs(y + 4.4 - a * 0.045) - thick * Math.min(1.0, 0.45 + (z - edge(a)) * 0.16), Math.max((edge(a) - z) * 0.70, Math.max(z - 20.6, a - 23.0)));
      double begins = 9.0 + (y - 5.0) * 0.80;
      double ends = 21.8 + (y - 5.0) * 0.34;
      double fin = Math.max(Math.max(a - 1.05, y - 22.0), Math.max(Math.max((begins - z) * 0.78, (z - ends) * 0.94), 3.0 - y));
      return Math.min(wing, fin);
   }

   private static double engines(double x, double y, double z) {
      double all = 1.0E9;

      for (double[] at : ENGINES) {
         double r = Math.sqrt((x - at[0]) * (x - at[0]) + (y - at[1]) * (y - at[1]));
         double bell = 1.8 + Math.max(0.0, z - 21.5) * 0.30;
         all = Math.min(all, Math.max(Math.max(r - bell, bell - 1.35 - r), Math.max(21.0 - z, z - 26.4)));
      }

      return all;
   }

   private static double shuttleShape(double x, double y, double z) {
      return Math.min(join(hull(x, y, z), wings(x, y, z), 0.9), engines(x, y, z));
   }

   private static Mesh.Material shuttlePaint(double x, double y, double z) {
      double a = Math.abs(x);
      if (z > 21.6 && engines(x, y, z) < 0.5) {
         return NOZZLE;
      }

      if (hull(x, y, z) > 0.55) {
         if (y > 5.5) {
            // Tail: dark in front, a line where the rudder begins
            double begins = 9.0 + (y - 5.0) * 0.80;
            double rudder = 17.0 + (y - 5.0) * 0.46;
            return z < begins + 1.3 ? HEAT : Math.abs(z - rudder) < 0.4 ? SEAM : TILE;
         }

         if (z < edge(a) + 1.6) {
            return HEAT;
         }

         return y < -4.4 + a * 0.045 - 0.3 ? BELLY : Math.abs(z - 17.0) < 0.4 || Math.abs(a - 14.0) < 0.4 && z > 17.0 ? SEAM : TILE;
      }

      if (z < -24.6) {
         return HEAT;
      }

      // Six windows around the cabin
      if (z < -14.8 && z > -20.6 && y > 0.9 && y < 4.9) {
         return a < 0.45 ? TILE : VISOR;
      }

      if (y < -2.9 - (z < -14.0 ? (-14.0 - z) * 0.10 : 0.0)) {
         // Dark tiles below, but the chest and the six pack carry light ones
         return z > -14.0 && z < 8.6 && a < 6.2 && trunk(a, y, z) > 0.35 ? PLATE : BELLY;
      }

      // The doors of the bay on top: the line between them, and their hinges
      if (z > -5.5 && z < 12.5 && y > 3.0 && (a < 0.38 || Math.abs(a - 5.2) < 0.35 && y < 5.4)) {
         return SEAM;
      }

      return Math.abs(z + 5.5) < 0.35 && y > 2.0 || Math.abs(z - 12.5) < 0.35 && y > 2.0 ? SEAM : TILE;
   }

   static Mesh shuttle() {
      return get("shuttle", () -> {
         Mesh mesh = new Mesh();
         build(mesh, KillModels::shuttleShape, KillModels::shuttlePaint, 0.72, new double[]{-24.1, -9.6, -29.6}, new double[]{24.1, 23.4, 31.0});
         return mesh;
      });
   }

   /** Hangs down from the shoulder. The biceps is on the front, -z. */
   static Mesh upperArm() {
      return get("upper", () -> {
         Mesh mesh = new Mesh();
         build(mesh, (x, y, z) -> {
            double arm = Math.max(Math.sqrt(x * x + z * z) - 1.9, Math.max(y, -UPPER - y - 1.0));
            arm = join(arm, ball(x, y, z, 0.0, -1.0, 0.0, 4.4, 4.9, 4.3), 0.9);
            arm = join(arm, ball(x, y, z, 0.0, -6.3, -1.5, 2.9, 4.6, 3.0), 0.5);
            return join(arm, ball(x, y, z, 0.2, -6.0, 1.7, 2.8, 5.0, 2.5), 0.5);
         }, (x, y, z) -> Math.abs(y + 1.4) < 0.35 ? SEAM : TILE, 0.72, new double[]{-5.6, -12.0, -5.6}, new double[]{5.6, 4.0, 5.6});
         return mesh;
      });
   }

   /** Hangs down from the elbow and ends in a fist. */
   static Mesh foreArm() {
      return get("fore", () -> {
         Mesh mesh = new Mesh();
         build(mesh, (x, y, z) -> {
            double arm = Math.max(Math.sqrt(x * x + z * z) - 1.55, Math.max(y - 0.6, -FORE - y));
            arm = join(arm, ball(x, y, z, -0.9, -3.2, -0.4, 2.2, 5.0, 2.5), 0.5);
            arm = join(arm, ball(x, y, z, 1.0, -2.8, 0.4, 2.1, 4.9, 2.5), 0.5);
            double cuff = Math.max(Math.sqrt(x * x + z * z) - 2.5, Math.abs(y + 7.8) - 0.8);
            double fist = box(x, y, z, 0.0, -11.0, 0.0, 2.7, 2.5, 2.4, 0.9);
            // Lines between the fingers
            double line = Math.abs((x + 10.8) % 1.8 - 0.9);
            if (z < -1.0 && y < -9.6) {
               fist += line > 0.62 ? 0.8 : 0.0;
            }

            double thumb = ball(x, y, z, 2.6, -10.2, -1.3, 1.1, 1.8, 1.1);
            return Math.min(Math.min(arm, cuff), Math.min(fist, thumb));
         }, (x, y, z) -> y < -8.6 ? HEAT : y < -6.9 ? PLATE : TILE, 0.72, new double[]{-4.8, -14.4, -4.8}, new double[]{4.8, 2.4, 4.8});
         return mesh;
      });
   }

   /** A ray of light from the origin upwards, 16 long and 2 wide before it is stretched. */
   static Mesh ray() {
      return get("ray", () -> {
         Mesh mesh = new Mesh();
         int middle = 0xB0EAF2FF;
         int edge = 0x00EAF2FF;

         for (int i = 0; i < 3; i++) {
            double x = Math.cos(Math.PI * i / 3.0);
            double z = Math.sin(Math.PI * i / 3.0);

            for (int side = -1; side <= 1; side += 2) {
               double[] a = Mesh.v(0.0, 0.0, 0.0);
               double[] b = Mesh.v(0.0, -16.0, 0.0);
               double[] c = Mesh.v(x * side, -16.0, z * side);
               double[] d = Mesh.v(x * side * 0.35, 0.0, z * side * 0.35);
               mesh.halo(a, b, c, middle, middle, edge);
               mesh.halo(a, c, d, middle, edge, edge);
            }
         }

         return mesh;
      });
   }

   /** One flame of an engine, pointing down; one block long before it is stretched. */
   static Mesh flame() {
      return get("flame", () -> {
         Mesh mesh = new Mesh();
         int around = 14;

         for (int layer = 0; layer < 2; layer++) {
            double wide = layer == 0 ? 3.0 : 1.7;
            double[][] rings = layer == 0
               ? new double[][]{{0.0, 0.75, 0xFF9A3A, 0.55}, {3.0, 1.0, 0xFF7A1E, 0.55}, {8.0, 0.72, 0xE8450A, 0.32}, {16.0, 0.05, 0x5A1200, 0.0}}
               : new double[][]{{0.0, 0.8, 0xFFFFFF, 0.95}, {2.5, 1.0, 0xDCEBFF, 0.9}, {6.0, 0.6, 0xFFD890, 0.6}, {10.5, 0.05, 0xFF9A3A, 0.0}};

            for (int r = 0; r < rings.length - 1; r++) {
               for (int i = 0; i < around; i++) {
                  double[][] p = new double[4][];
                  int[] c = new int[4];

                  for (int k = 0; k < 4; k++) {
                     double[] ring = rings[r + (k < 2 ? 0 : 1)];
                     double a = Math.PI * 2.0 * (i + (k == 0 || k == 3 ? 0 : 1)) / around;
                     p[k] = Mesh.v(Math.cos(a) * ring[1] * wide, ring[0], Math.sin(a) * ring[1] * wide);
                     c[k] = (int)(ring[3] * 255.0) << 24 | (int)ring[2];
                  }

                  mesh.halo(p[0], p[1], p[2], c[0], c[1], c[2]);
                  mesh.halo(p[0], p[2], p[3], c[0], c[2], c[3]);
               }
            }
         }

         // Added light is lost before a bright sky, so there is something solid in it
         mesh.lathe(0.0, 0.0, new double[][]{{-0.4, 1.5}, {2.0, 2.1}, {5.5, 1.5}, {11.5, 0.05}}, 12, 1.0, 1.0, FIRE);
         mesh.lathe(0.0, 0.0, new double[][]{{-0.2, 1.1}, {1.4, 2.35}, {2.8, 1.0}}, 12, 1.0, 1.0, CORE);
         CosmeticModels.glowBall(mesh, Mesh.v(0.0, 1.0, 0.0), 6.5, 0x70FF8A30);
         return mesh;
      });
   }

   static Mesh smoke() {
      return get("smoke", () -> {
         Mesh mesh = new Mesh();
         mesh.solid = true;
         CosmeticModels.sphere(mesh, Mesh.v(0.0, 0.0, 0.0), 1.0, 0.9, 1.0, 7, 10, SMOKE);
         CosmeticModels.sphere(mesh, Mesh.v(0.7, -0.35, 0.2), 0.65, 0.6, 0.65, 5, 8, SMOKE);
         CosmeticModels.sphere(mesh, Mesh.v(-0.65, -0.25, -0.3), 0.6, 0.55, 0.6, 5, 8, SMOKE);
         CosmeticModels.sphere(mesh, Mesh.v(0.1, -0.7, -0.5), 0.55, 0.5, 0.55, 5, 8, SMOKE);
         return mesh;
      });
   }

   /** A broken off piece of the statue. */
   static Mesh crumb() {
      return get("crumb", () -> {
         Mesh mesh = new Mesh();
         double[][] corner = {{-1, -1, -1}, {1, -1, -1}, {1, 1, -1}, {-1, 1, -1}, {-1, -1, 1}, {1, -1, 1}, {1, 1, 1}, {-1, 1, 1}};
         int[][] sides = {{0, 1, 2, 3}, {5, 4, 7, 6}, {4, 0, 3, 7}, {1, 5, 6, 2}, {4, 5, 1, 0}, {3, 2, 6, 7}};

         for (int[] s : sides) {
            mesh.flat(corner[s[0]], corner[s[1]], corner[s[2]], GOLD);
            mesh.flat(corner[s[0]], corner[s[2]], corner[s[3]], GOLD);
         }

         return mesh;
      });
   }

   /** A small point of light. */
   static Mesh spark(int color) {
      return get("spark" + color, () -> {
         Mesh mesh = new Mesh();
         CosmeticModels.flare(mesh, Mesh.v(0.0, 0.0, 0.0), 16.0, 0xFF000000 | color);
         CosmeticModels.glowBall(mesh, Mesh.v(0.0, 0.0, 0.0), 8.0, 0x90000000 | color);
         return mesh;
      });
   }

   /** A ring of light flat on the ground, one block wide in all directions. */
   static Mesh ring(int color) {
      return get("ring" + color, () -> {
         Mesh mesh = new Mesh();
         int parts = 48;
         double[] far = {0.70, 0.88, 1.0};
         int[] tint = {color, 0xC0000000 | color, color};

         for (int i = 0; i < parts; i++) {
            double a = Math.PI * 2.0 * i / parts;
            double b = Math.PI * 2.0 * (i + 1) / parts;

            for (int r = 0; r < 2; r++) {
               double[] p = Mesh.v(Math.cos(a) * far[r] * 16.0, 0.0, Math.sin(a) * far[r] * 16.0);
               double[] q = Mesh.v(Math.cos(b) * far[r] * 16.0, 0.0, Math.sin(b) * far[r] * 16.0);
               double[] s = Mesh.v(Math.cos(b) * far[r + 1] * 16.0, 0.0, Math.sin(b) * far[r + 1] * 16.0);
               double[] t = Mesh.v(Math.cos(a) * far[r + 1] * 16.0, 0.0, Math.sin(a) * far[r + 1] * 16.0);
               mesh.halo(p, q, s, tint[r], tint[r], tint[r + 1]);
               mesh.halo(p, s, t, tint[r], tint[r + 1], tint[r + 1]);
            }
         }

         return mesh;
      });
   }
}
