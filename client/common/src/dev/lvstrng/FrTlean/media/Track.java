package dev.lvstrng.FrTlean.media;

/**
 * What another program on this computer plays.
 *
 * @param player which program, in the words of the system
 * @param id the song, in the words of that program
 * @param length in milliseconds, 0 for something without an end
 * @param position in milliseconds, at the time {@code at}
 * @param art where the picture lies, or null
 * @param picture the picture itself where the system hands it over, or null
 */
public record Track(
   String player, String id, String title, String artist, boolean playing, long position, long at, long length, String art, byte[] picture, boolean seeks, boolean skips
) {
   /** The same as long as the same thing plays with the same picture. */
   public String key() {
      return this.title + "\n" + this.artist + "\n" + this.art;
   }

   boolean same(Track other) {
      return other != null && this.player.equals(other.player) && this.title.equals(other.title) && this.artist.equals(other.artist);
   }

   public long now() {
      long at = this.playing ? this.position + (System.nanoTime() - this.at) / 1_000_000L : this.position;
      return Math.max(0L, this.length > 0L ? Math.min(this.length, at) : at);
   }

   Track at(long position, boolean playing) {
      return new Track(this.player, this.id, this.title, this.artist, playing, position, System.nanoTime(), this.length, this.art, this.picture, this.seeks, this.skips);
   }
}
