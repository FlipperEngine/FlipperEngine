package dev.lvstrng.FrTlean.media;

import java.io.IOException;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.nio.file.Files;
import java.nio.file.Path;

/** Inside a sandbox: listens to the {@link Relay} that the injector started outside. */
final class RelayPlayers extends Told {
   private final SocketChannel channel;

   private RelayPlayers(Path socket) throws IOException {
      this.channel = SocketChannel.open(StandardProtocolFamily.UNIX);

      try {
         this.channel.connect(UnixDomainSocketAddress.of(socket));
      } catch (IOException e) {
         this.channel.close();
         throw e;
      }

      this.listen(Channels.newInputStream(this.channel), Channels.newOutputStream(this.channel));
   }

   static RelayPlayers find() throws IOException {
      String folder = System.getProperty("flipperv2.folder");
      Path socket = folder == null ? null : Path.of(folder, Relay.name(Long.toString(ProcessHandle.current().pid())));
      return socket != null && Files.exists(socket) ? new RelayPlayers(socket) : null;
   }

   @Override
   public void close() throws IOException {
      this.channel.close();
   }
}
