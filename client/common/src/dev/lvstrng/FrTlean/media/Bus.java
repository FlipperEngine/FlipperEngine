package dev.lvstrng.FrTlean.media;

import java.io.Closeable;
import java.io.EOFException;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.StandardProtocolFamily;
import java.net.URLDecoder;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** As much of D-Bus, the way programs on a Linux desktop talk to each other, as it takes to ask a player something. */
final class Bus implements Closeable {
   private static final int LARGEST = 8 << 20;
   private static final long PATIENCE = 1_500_000_000L;
   private final SocketChannel channel;
   private final Selector selector;
   private final SelectionKey key;
   private byte[] buffer = new byte[16384];
   private int filled;
   private int serial;

   /** The other side answered that it can't. */
   static final class Refused extends IOException {
      Refused(String message) {
         super(message);
      }
   }

   record Place(String value) {
   }

   Bus() throws IOException {
      this.channel = connect();
      this.selector = Selector.open();
      this.channel.configureBlocking(false);
      this.key = this.channel.register(this.selector, SelectionKey.OP_READ);

      try {
         String user = HexFormat.of().formatHex(String.valueOf(uid()).getBytes(StandardCharsets.US_ASCII));
         this.write(("\0AUTH EXTERNAL " + user + "\r\n").getBytes(StandardCharsets.US_ASCII));
         String line = this.line();
         if (!line.startsWith("OK")) {
            throw new IOException("The session bus said " + line);
         }

         this.write("BEGIN\r\n".getBytes(StandardCharsets.US_ASCII));
         this.call("org.freedesktop.DBus", "/org/freedesktop/DBus", "org.freedesktop.DBus", "Hello");
      } catch (IOException | RuntimeException e) {
         this.close();
         throw e;
      }
   }

   private static int uid() throws IOException {
      return (Integer)Files.getAttribute(Path.of("/proc/self"), "unix:uid");
   }

   private static SocketChannel connect() throws IOException {
      List<Path> sockets = new ArrayList<>();
      String address = System.getenv("DBUS_SESSION_BUS_ADDRESS");
      if (address != null) {
         for (String one : address.split(";")) {
            if (one.startsWith("unix:")) {
               for (String part : one.substring(5).split(",")) {
                  if (part.startsWith("path=")) {
                     sockets.add(Path.of(URLDecoder.decode(part.substring(5).replace("+", "%2B"), StandardCharsets.UTF_8)));
                  }
               }
            }
         }
      }

      if (System.getenv("XDG_RUNTIME_DIR") != null) {
         sockets.add(Path.of(System.getenv("XDG_RUNTIME_DIR"), "bus"));
      }

      sockets.add(Path.of("/run/user/" + uid() + "/bus"));

      for (Path socket : sockets) {
         if (Files.exists(socket)) {
            SocketChannel channel = SocketChannel.open(StandardProtocolFamily.UNIX);

            try {
               channel.connect(UnixDomainSocketAddress.of(socket));
               return channel;
            } catch (IOException e) {
               channel.close();
            }
         }
      }

      throw new IOException("There is no session bus");
   }

   @Override
   public void close() throws IOException {
      this.selector.close();
      this.channel.close();
   }

   private void await(int what, long until) throws IOException {
      long left = (until - System.nanoTime()) / 1_000_000L;
      if (left <= 0L) {
         throw new InterruptedIOException("No answer");
      }

      this.key.interestOps(what);
      this.selector.select(left);
      this.selector.selectedKeys().clear();
      if (Thread.currentThread().isInterrupted()) {
         throw new InterruptedIOException("Stopped");
      }
   }

   private void write(byte[] data) throws IOException {
      ByteBuffer rest = ByteBuffer.wrap(data);
      long until = System.nanoTime() + PATIENCE;

      while (rest.hasRemaining()) {
         if (this.channel.write(rest) == 0) {
            this.await(SelectionKey.OP_WRITE, until);
         }
      }
   }

   private void need(int bytes, long until) throws IOException {
      if (bytes > LARGEST) {
         throw new IOException("Too much at once");
      }

      if (this.buffer.length < bytes) {
         this.buffer = java.util.Arrays.copyOf(this.buffer, Math.max(bytes, this.buffer.length * 2));
      }

      while (this.filled < bytes) {
         int read = this.channel.read(ByteBuffer.wrap(this.buffer, this.filled, this.buffer.length - this.filled));
         if (read < 0) {
            throw new EOFException("The session bus closed");
         }

         this.filled += read;
         if (read == 0) {
            this.await(SelectionKey.OP_READ, until);
         }
      }
   }

   private void drop(int bytes) {
      System.arraycopy(this.buffer, bytes, this.buffer, 0, this.filled - bytes);
      this.filled -= bytes;
   }

   private String line() throws IOException {
      long until = System.nanoTime() + PATIENCE;

      for (int i = 0; ; i++) {
         this.need(i + 1, until);
         if (this.buffer[i] == '\n') {
            String line = new String(this.buffer, 0, i, StandardCharsets.US_ASCII).trim();
            this.drop(i + 1);
            return line;
         }
      }
   }

   /** Asks and waits for the answer. The things to hand over are texts, paths and long numbers. */
   List<Object> call(String to, String path, String part, String name, Object... things) throws IOException {
      Writer body = new Writer();
      StringBuilder kinds = new StringBuilder();

      for (Object thing : things) {
         if (thing instanceof Long number) {
            body.align(8);
            body.number(number, 8);
            kinds.append('x');
         } else if (thing instanceof Integer number) {
            body.align(4);
            body.number(number, 4);
            kinds.append('u');
         } else if (thing instanceof List<?> texts) {
            Writer list = new Writer();
            texts.forEach(text -> list.text((String)text));
            body.align(4);
            body.number(list.length, 4);
            body.bytes(list);
            kinds.append("as");
         } else {
            body.text(thing instanceof Place p ? p.value() : (String)thing);
            kinds.append(thing instanceof Place ? 'o' : 's');
         }
      }

      int mine = ++this.serial;
      Writer message = new Writer();
      message.number('l' | 1 << 8 | 1 << 24, 4);
      message.number(body.length, 4);
      message.number(mine, 4);
      Writer fields = new Writer();
      fields.field(1, "o", path);
      fields.field(2, "s", part);
      fields.field(3, "s", name);
      fields.field(6, "s", to);
      if (!kinds.isEmpty()) {
         fields.field(8, "g", kinds.toString());
      }

      message.number(fields.length, 4);
      message.bytes(fields);
      message.align(8);
      message.bytes(body);
      this.write(java.util.Arrays.copyOf(message.data, message.length));
      long until = System.nanoTime() + PATIENCE;

      while (true) {
         Message answer = this.receive(until);
         if (answer.answers != mine || answer.kind != 2 && answer.kind != 3) {
            continue;
         }

         List<Object> all = answer.read(answer.signature);
         if (answer.kind == 3) {
            throw new Refused(all.isEmpty() ? "" : String.valueOf(all.get(0)));
         }

         return all;
      }
   }

   /** From here on this connection only listens: it gets a copy of every message the rule fits, and can't ask anything any more. */
   void listen(String rule) throws IOException {
      this.call("org.freedesktop.DBus", "/org/freedesktop/DBus", "org.freedesktop.DBus.Monitoring", "BecomeMonitor", List.of(rule), 0);
   }

   /** The first texts and numbers of the next message with this name, or null if none came in time. */
   List<Object> hear(String name, String kinds, long milliseconds) throws IOException {
      long until = System.nanoTime() + milliseconds * 1_000_000L;

      while (System.nanoTime() < until) {
         Message message;

         try {
            message = this.receive(until);
         } catch (InterruptedIOException e) {
            if (Thread.currentThread().isInterrupted()) {
               throw e;
            }

            return null;
         }

         if (message.kind == 1 && name.equals(message.name) && message.signature.startsWith(kinds)) {
            return message.read(kinds);
         }
      }

      return null;
   }

   private record Message(int kind, long answers, String name, String signature, Reader body) {
      List<Object> read(String kinds) throws IOException {
         return this.body.all(kinds);
      }
   }

   private Message receive(long until) throws IOException {
      this.need(16, until);
      ByteOrder order = this.buffer[0] == 'l' ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN;
      ByteBuffer head = ByteBuffer.wrap(this.buffer).order(order);
      int kind = this.buffer[1];
      long size = head.getInt(4) & 0xFFFFFFFFL;
      long start = 16L + (head.getInt(12) & 0xFFFFFFFFL) + 7L & ~7L;
      if (start + size > LARGEST) {
         throw new IOException("Too much at once");
      }

      int whole = (int)(start + size);
      this.need(whole, until);
      Reader reader = new Reader(ByteBuffer.wrap(java.util.Arrays.copyOf(this.buffer, whole)).order(order));
      this.drop(whole);
      reader.data.position(12);
      long answers = -1L;
      String signature = "";
      String name = "";

      for (Object field : (List<?>)reader.read("a(yv)")) {
         List<?> pair = (List<?>)field;
         long code = (Long)pair.get(0);
         if (code == 5L) {
            answers = (Long)pair.get(1);
         } else if (code == 8L) {
            signature = (String)pair.get(1);
         } else if (code == 3L) {
            name = (String)pair.get(1);
         }
      }

      reader.data.position((int)start);
      return new Message(kind, answers, name, signature, reader);
   }

   private static final class Writer {
      private byte[] data = new byte[256];
      private int length;

      private void room(int more) {
         if (this.length + more > this.data.length) {
            this.data = java.util.Arrays.copyOf(this.data, Math.max(this.length + more, this.data.length * 2));
         }
      }

      void align(int to) {
         this.room(to);

         while (this.length % to != 0) {
            this.data[this.length++] = 0;
         }
      }

      void number(long value, int bytes) {
         this.room(bytes);

         for (int i = 0; i < bytes; i++) {
            this.data[this.length++] = (byte)(value >> 8 * i);
         }
      }

      void bytes(Writer other) {
         this.room(other.length);
         System.arraycopy(other.data, 0, this.data, this.length, other.length);
         this.length += other.length;
      }

      void raw(String text) {
         byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
         this.room(bytes.length + 1);
         System.arraycopy(bytes, 0, this.data, this.length, bytes.length);
         this.length += bytes.length;
         this.data[this.length++] = 0;
      }

      void text(String text) {
         this.align(4);
         this.number(text.getBytes(StandardCharsets.UTF_8).length, 4);
         this.raw(text);
      }

      /** Written on its own, but the fields start at 16, so its places line up. */
      void field(int code, String kind, String value) {
         this.align(8);
         this.number(code, 1);
         this.number(1, 1);
         this.raw(kind);
         if (kind.equals("g")) {
            this.number(value.length(), 1);
            this.raw(value);
         } else {
            this.text(value);
         }
      }
   }

   /** Whole numbers come out as Long, texts as String, lists as List and dictionaries as Map. */
   private static final class Reader {
      private final ByteBuffer data;
      private String kinds;
      private int at;
      private int depth;

      Reader(ByteBuffer data) {
         this.data = data;
      }

      List<Object> all(String signature) throws IOException {
         String before = this.kinds;
         int was = this.at;
         this.kinds = signature;
         this.at = 0;
         List<Object> all = new ArrayList<>();

         try {
            while (this.at < signature.length()) {
               all.add(this.next());
            }
         } catch (RuntimeException e) {
            throw new IOException("Not understood", e);
         }

         this.kinds = before;
         this.at = was;
         return all;
      }

      Object read(String signature) throws IOException {
         return this.all(signature).get(0);
      }

      private void align(int to) {
         this.data.position(this.data.position() + to - 1 & -to);
      }

      private String text(int length) {
         String text = new String(this.data.array(), this.data.position(), length, StandardCharsets.UTF_8);
         this.data.position(this.data.position() + length + 1);
         return text;
      }

      /** The end of the kind that starts here. */
      private int skip(int from) {
         char c = this.kinds.charAt(from);
         if (c == 'a') {
            return this.skip(from + 1);
         } else if (c == '(' || c == '{') {
            int i = from + 1;

            while (this.kinds.charAt(i) != ')' && this.kinds.charAt(i) != '}') {
               i = this.skip(i);
            }

            return i + 1;
         } else {
            return from + 1;
         }
      }

      private static int alignment(char kind) {
         return switch (kind) {
            case 'n', 'q' -> 2;
            case 'b', 'i', 'u', 's', 'o', 'a', 'h' -> 4;
            case 'x', 't', 'd', '(', '{' -> 8;
            default -> 1;
         };
      }

      private Object next() throws IOException {
         if (++this.depth > 40) {
            throw new IOException("Too deep");
         }

         char kind = this.kinds.charAt(this.at++);
         this.align(alignment(kind));

         Object value = switch (kind) {
            case 'y' -> (long)(this.data.get() & 0xFF);
            case 'n' -> (long)this.data.getShort();
            case 'q' -> (long)(this.data.getShort() & 0xFFFF);
            case 'b' -> this.data.getInt() != 0;
            case 'i' -> (long)this.data.getInt();
            case 'u', 'h' -> this.data.getInt() & 0xFFFFFFFFL;
            case 'x', 't' -> this.data.getLong();
            case 'd' -> this.data.getDouble();
            case 's', 'o' -> this.text(this.data.getInt());
            case 'g' -> this.text(this.data.get() & 0xFF);
            case 'v' -> this.read(this.text(this.data.get() & 0xFF));
            case 'a' -> this.list();
            case '(' -> {
               List<Object> parts = new ArrayList<>();

               while (this.kinds.charAt(this.at) != ')') {
                  parts.add(this.next());
               }

               this.at++;
               yield parts;
            }
            default -> throw new IOException("Unknown kind " + kind);
         };
         this.depth--;
         return value;
      }

      private Object list() throws IOException {
         int bytes = this.data.getInt();
         int first = this.at;
         int end = this.skip(first);
         boolean pairs = this.kinds.charAt(first) == '{';
         this.align(alignment(this.kinds.charAt(first)));
         int stop = this.data.position() + bytes;
         Map<Object, Object> map = new LinkedHashMap<>();
         List<Object> list = new ArrayList<>();

         while (this.data.position() < stop) {
            this.at = first;
            if (pairs) {
               this.align(8);
               this.at++;
               Object key = this.next();
               map.put(key, this.next());
            } else {
               list.add(this.next());
            }
         }

         this.at = end;
         return pairs ? map : list;
      }
   }
}
