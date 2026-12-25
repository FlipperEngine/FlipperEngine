import dev.lvstrng.FrTlean.cosmetics.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Draws the doll without the game, lit as the game would: Show <doll.bin> <doll.png> <out.png> <view degrees> <pitch degrees> <states...>. A state is name or name@seconds. */
public class Show {
   static int[] tex; static int N;
   public static void main(String[] a) throws Exception {
      DollMesh mesh = new DollMesh(new FileInputStream(a[0])); BufferedImage t = ImageIO.read(new File(a[1])); N = t.getWidth(); tex = t.getRGB(0, 0, N, N, null, 0, N);
      double yaw = Math.toRadians(Double.parseDouble(a[3])), pitch = Math.toRadians(Double.parseDouble(a[4])); int w = 440, h = 760; double scale = 20.0, midY = 8.0;
      String zoom = System.getProperty("zoom"); if (zoom != null) { String[] z = zoom.split(","); scale = Double.parseDouble(z[0]); midY = Double.parseDouble(z[1]); h = 620; w = 560; }
      BufferedImage all = new BufferedImage(w * (a.length - 5), h, BufferedImage.TYPE_INT_RGB);
      for (int i = 5; i < a.length; i++) { BufferedImage one = draw(mesh, a[i], yaw, pitch, w, h, scale, midY); all.createGraphics().drawImage(one, (i - 5) * w, 0, null); }
      ImageIO.write(all, "png", new File(a[2]));
   }
   static void state(DollPose.In in, String s, double t) {
      in.seconds = 100 + t; in.ground = true; in.pace = 0; in.forward = 0; in.up = 0; in.headPitch = 0; in.headYaw = 0; double v = 0;
      if (s.startsWith("walk")) { v = 4.3; in.pace = .86f; } else if (s.startsWith("back")) { v = -4.3; in.pace = .86f; } else if (s.startsWith("run")) { v = 5.6; in.pace = 1; in.sprint = true; } else if (s.startsWith("sneakwalk")) { v = 1.3; in.pace = .26f; in.sneak = true; }
      if (s.contains("sneak")) in.sneak = true; if (s.contains("jump")) { in.ground = false; in.up = 3; in.forward = 4; } if (s.contains("fall")) { in.ground = false; in.up = -16; } if (s.contains("sit")) in.sit = true;
      if (s.contains("item") || s.contains("hit")) in.rightItem = true; if (s.contains("hit")) { in.swing = Float.parseFloat(s.substring(s.indexOf("hit") + 3)); in.swingRight = true; } if (s.contains("down")) in.headPitch = .9f; if (s.contains("up")) in.headPitch = -1.0f; if (s.contains("look")) in.headYaw = .8f;
      if (s.contains("bow")) { in.rightItem = true; in.rightHeld = in.leftHeld = 1; in.rightArm[0] = -1.57f; in.rightArm[1] = -.1f; in.leftArm[0] = -1.57f; in.leftArm[1] = .5f; }
      if (s.contains("spin")) in.bodyYaw = (float)(t * 5); in.forward = (float)(v != 0 ? v : in.forward); in.limb = (float)(t * 20 * in.pace);
   }
   static BufferedImage draw(DollMesh mesh, String state, double yaw, double pitch, int w, int h, double scale, double midY) {
      String s = state; double end = 2; int at = s.indexOf('@'); if (at > 0) { end = 2 + Double.parseDouble(s.substring(at + 1)); s = s.substring(0, at); }
      DollPose pose = new DollPose(mesh.pivots, mesh.parents); DollPose.In in = new DollPose.In(); float[] bones = new float[43 * 12];
      for (double t = 0; t < end; t += 1 / 120.0) { state(in, s, t); pose.pose(in, bones); }
      state(in, s, end); pose.pose(in, bones); int S = 2, W = w * S, H = h * S; float[] z = new float[W * H]; Arrays.fill(z, -1e9f); int[] px = new int[W * H]; Arrays.fill(px, 0x9AA2AE);
      // The game holds the front at -z: turned so that yaw 0 looks her in the face; x right, y down, larger z nearer
      double cy = Math.cos(yaw + Math.PI), sy = Math.sin(yaw + Math.PI), cp = Math.cos(pitch), sp = Math.sin(pitch), k = scale * S; double[][] R = {{cy, 0, sy}, {0, 1, 0}, {-sy, 0, cy}}, P = {{1, 0, 0}, {0, cp, -sp}, {0, sp, cp}}; float[] v = new float[12];
      double[][] m = new double[3][3]; for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) for (int q = 0; q < 3; q++) m[i][j] += P[i][q] * R[q][j];
      for (int i = 0; i < 3; i++) { for (int j = 0; j < 3; j++) v[i * 4 + j] = (float)(m[i][j] * k); v[i * 4 + 3] = (float)(-m[i][1] * midY * k + (i == 0 ? W / 2.0 : i == 1 ? H / 2.0 : 0)); }
      double[] l0 = light(m, .2, -1, -.7), l1 = light(m, -.2, -1, .7); List<float[]> c = new ArrayList<>();
      mesh.draw(bones, v, true, s.contains("blink"), 0, (x, y, zz, col, u, vv, nx, ny, nz) -> { double lit = Math.min(1, .4 + .6 * (Math.max(0, nx * l0[0] + ny * l0[1] + nz * l0[2]) + Math.max(0, nx * l1[0] + ny * l1[1] + nz * l1[2]))); c.add(new float[]{x, y, zz, u, vv, (float)((col >> 16 & 255) / 255.0 * lit), (float)((col >> 8 & 255) / 255.0 * lit), (float)((col & 255) / 255.0 * lit)}); });
      for (int i = 0; i < c.size(); i += 4) { tri(c.get(i), c.get(i + 1), c.get(i + 2), W, H, z, px); tri(c.get(i), c.get(i + 2), c.get(i + 3), W, H, z, px); }
      if (s.contains("item") || s.contains("hit") || s.contains("bow")) { float[] g = new float[12]; pose.grip(true, g); float[][] p = {{1, 10, -2}, {1, 10, -14}}; for (int q = 0; q < 60; q++) { double f = q / 59.0; double[] o = new double[3]; for (int i = 0; i < 3; i++) { double e = 0; for (int j = 0; j < 3; j++) { double r = g[j * 4 + 3]; r += g[j * 4] * 1 + g[j * 4 + 1] * 10 + g[j * 4 + 2] * (-2 - 12 * f); e += v[i * 4 + j] * r; } o[i] = e + v[i * 4 + 3]; } int X = (int)o[0], Y = (int)o[1]; for (int dx = -4; dx < 5; dx++) for (int dy = -4; dy < 5; dy++) { int n = (Y + dy) * W + X + dx; if (n >= 0 && n < px.length && z[n] < o[2]) { px[n] = 0x3060C0; z[n] = (float)o[2]; } } } }
      BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int r = 0, g = 0, b = 0; for (int q = 0; q < 4; q++) { int p = px[(y * 2 + q / 2) * W + x * 2 + q % 2]; r += p >> 16 & 255; g += p >> 8 & 255; b += p & 255; } out.setRGB(x, y, r / 4 << 16 | g / 4 << 8 | b / 4); } out.getGraphics().drawString(state, 8, 16); return out;
   }
   static double[] light(double[][] m, double x, double y, double z) { double l = Math.sqrt(x * x + y * y + z * z); double[] o = new double[3]; for (int i = 0; i < 3; i++) o[i] = (m[i][0] * x + m[i][1] * y + m[i][2] * z) / l; return o; }
   static void tri(float[] a, float[] b, float[] c, int W, int H, float[] z, int[] px) {
      float area = (b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1]); if (Math.abs(area) < 1e-6) return; int x0 = (int)Math.max(0, Math.min(a[0], Math.min(b[0], c[0]))), x1 = (int)Math.min(W - 1, Math.max(a[0], Math.max(b[0], c[0])) + 1), y0 = (int)Math.max(0, Math.min(a[1], Math.min(b[1], c[1]))), y1 = (int)Math.min(H - 1, Math.max(a[1], Math.max(b[1], c[1])) + 1);
      for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) { float px_ = x + .5f, py = y + .5f; float w1 = ((px_ - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (py - a[1])) / area, w2 = ((b[0] - a[0]) * (py - a[1]) - (px_ - a[0]) * (b[1] - a[1])) / area, w0 = 1 - w1 - w2; if (w0 < 0 || w1 < 0 || w2 < 0) continue; float zz = w0 * a[2] + w1 * b[2] + w2 * c[2]; if (zz <= z[y * W + x]) continue; z[y * W + x] = zz;
         float u = w0 * a[3] + w1 * b[3] + w2 * c[3], v = w0 * a[4] + w1 * b[4] + w2 * c[4]; int q = tex[Math.min(N - 1, Math.max(0, (int)(v * N))) * N + Math.min(N - 1, Math.max(0, (int)(u * N)))]; int r = (int)((q >> 16 & 255) * (w0 * a[5] + w1 * b[5] + w2 * c[5])), g = (int)((q >> 8 & 255) * (w0 * a[6] + w1 * b[6] + w2 * c[6])), bl = (int)((q & 255) * (w0 * a[7] + w1 * b[7] + w2 * c[7])); px[y * W + x] = r << 16 | g << 8 | bl; }
   }
}
