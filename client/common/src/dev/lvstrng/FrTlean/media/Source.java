package dev.lvstrng.FrTlean.media;

import java.io.Closeable;
import java.io.IOException;

/** Where a system tells what plays. */
interface Source extends Closeable {
   /** What plays or was paused last, or null. */
   Track look() throws IOException;

   void send(Media.Order order, long position) throws IOException;
}
