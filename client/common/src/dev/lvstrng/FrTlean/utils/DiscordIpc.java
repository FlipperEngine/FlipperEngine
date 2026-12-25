package dev.lvstrng.FrTlean.utils;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Closeable;
import java.io.EOFException;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Talks to the Discord app on this computer, which shows the activity in the profile. Nothing is sent anywhere else. */
public final class DiscordIpc implements AutoCloseable {
   private static final int HELLO = 0;
   private static final int MESSAGE = 1;
   private static final int CLOSED = 2;
   private final Line line;

   /** @throws IOException when Discord is not open or does not know the application */
   public DiscordIpc(String application) throws IOException {
      this.line = File.separatorChar == '\\' ? pipe() : socket();

      try {
         JsonObject hello = new JsonObject();
         hello.addProperty("v", 1);
         hello.addProperty("client_id", application);
         this.send(HELLO, hello);
         this.read();
      } catch (IOException | RuntimeException e) {
         this.close();
         throw e;
      }
   }

   /** The connection itself, which is not the same thing on every system. */
   private interface Line extends Closeable {
      void write(byte[] data) throws IOException;

      /** @return how many bytes came, or -1 at the end */
      int read(byte[] data, int from) throws IOException;
   }

   private static Line pipe() throws IOException {
      for (int i = 0; i < 10; i++) {
         RandomAccessFile file;

         try {
            file = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw");
         } catch (FileNotFoundException e) {
            continue;
         }

         return new Line() {
            @Override
            public void write(byte[] data) throws IOException {
               file.write(data);
            }

            @Override
            public int read(byte[] data, int from) throws IOException {
               return file.read(data, from, data.length - from);
            }

            @Override
            public void close() throws IOException {
               file.close();
            }
         };
      }

      throw new IOException("Discord is not open");
   }

   private static Line socket() throws IOException {
      for (Path folder : folders()) {
         for (int i = 0; i < 10; i++) {
            Path socket = folder.resolve("discord-ipc-" + i);
            if (Files.exists(socket)) {
               SocketChannel channel = SocketChannel.open(StandardProtocolFamily.UNIX);

               try {
                  channel.connect(UnixDomainSocketAddress.of(socket));
                  return new Line() {
                     @Override
                     public void write(byte[] data) throws IOException {
                        ByteBuffer rest = ByteBuffer.wrap(data);

                        while (rest.hasRemaining()) {
                           channel.write(rest);
                        }
                     }

                     @Override
                     public int read(byte[] data, int from) throws IOException {
                        return channel.read(ByteBuffer.wrap(data, from, data.length - from));
                     }

                     @Override
                     public void close() throws IOException {
                        channel.close();
                     }
                  };
               } catch (IOException e) {
                  // Left behind by a Discord that is closed.
                  channel.close();
               }
            }
         }
      }

      throw new IOException("Discord is not open");
   }

   /** The normal app first, then Flatpak and Snap ones. */
   private static List<Path> folders() {
      List<Path> folders = new ArrayList<>();

      for (String name : new String[]{"XDG_RUNTIME_DIR", "TMPDIR"}) {
         String value = System.getenv(name);
         if (value != null && !value.isBlank()) {
            Path base = Path.of(value);
            folders.add(base);
            folders.add(base.resolve("app/com.discordapp.Discord"));
            folders.add(base.resolve(".flatpak/com.discordapp.Discord/xdg-run"));
            folders.add(base.resolve("snap.discord"));
         }
      }

      folders.add(Path.of("/tmp"));
      return folders;
   }

   /** @param activity null takes it out of the profile */
   public void show(JsonObject activity) throws IOException {
      JsonObject arguments = new JsonObject();
      arguments.addProperty("pid", ProcessHandle.current().pid());
      if (activity != null) {
         arguments.add("activity", activity);
      }

      JsonObject message = new JsonObject();
      message.addProperty("cmd", "SET_ACTIVITY");
      message.add("args", arguments);
      message.addProperty("nonce", UUID.randomUUID().toString());
      this.send(MESSAGE, message);
      this.read();
   }

   private void send(int kind, JsonObject message) throws IOException {
      byte[] text = message.toString().getBytes(StandardCharsets.UTF_8);
      this.line.write(ByteBuffer.allocate(8 + text.length).order(ByteOrder.LITTLE_ENDIAN).putInt(kind).putInt(text.length).put(text).array());
   }

   private void read() throws IOException {
      ByteBuffer head = ByteBuffer.wrap(this.read(8)).order(ByteOrder.LITTLE_ENDIAN);
      int kind = head.getInt();
      int size = head.getInt();
      if (size < 0 || size > 1 << 20) {
         throw new IOException("Discord sent something unexpected");
      }

      JsonObject answer = JsonParser.parseString(new String(this.read(size), StandardCharsets.UTF_8)).getAsJsonObject();
      if (kind == CLOSED) {
         throw new IOException("Discord refused: " + (answer.has("message") ? answer.get("message").getAsString() : "unknown App ID"));
      }

      if (answer.has("evt") && !answer.get("evt").isJsonNull() && "ERROR".equals(answer.get("evt").getAsString())) {
         throw new IOException("Discord refused: " + answer.getAsJsonObject("data").get("message").getAsString());
      }
   }

   private byte[] read(int size) throws IOException {
      byte[] data = new byte[size];

      for (int from = 0; from < size;) {
         int came = this.line.read(data, from);
         if (came < 0) {
            throw new EOFException("Discord closed the connection");
         }

         from += came;
      }

      return data;
   }

   @Override
   public void close() {
      try {
         this.line.close();
      } catch (IOException e) {
         // Already gone.
      }
   }
}
