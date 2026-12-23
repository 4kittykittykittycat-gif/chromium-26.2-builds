"""U12: light that was still being worked out when a chunk was sent follows later. Usage: python3 fixes_u12.py <workspace>"""
import sys
for R in sys.argv[1:]:
    M=R+"/game/src/main/java/net/minecraft/server/"
    def ed(f,*prs):
        s=open(M+f,encoding="utf-8",newline="").read(); cr="\r\n" in s; s=s.replace("\r\n","\n")
        for a,b in prs:
            assert s.count(a)==1,(R,f,a[:70],s.count(a)); s=s.replace(a,b)
        open(M+f,"w",encoding="utf-8",newline="").write(s.replace("\n","\r\n") if cr else s)
    ed("level/ChunkHolder.java",
     ("   private CompletableFuture<?> sendSync = CompletableFuture.completedFuture(null);\n","""   private CompletableFuture<?> sendSync = CompletableFuture.completedFuture(null);
   private long lastBlockChange = Long.MIN_VALUE / 2L;
   private long lightToEveryoneUntil = Long.MIN_VALUE / 2L;
"""),
     ("   public boolean blockChanged(final BlockPos pos) {\n","""   /**
    * Eaglercraft Online: a chunk is sent as soon as it is complete, even if the light of blocks that have just
    * changed isn't worked out yet. Players in the middle of their view never get light again, so for a while after
    * such a chunk was sent, its light and that of its neighbors goes to everyone. Otherwise the ground stays black.
    */
   public boolean changedRecently() {
      return net.minecraft.util.Util.getMillis() - this.lastBlockChange < 20000L;
   }

   public void sendLightToEveryone() {
      this.lightToEveryoneUntil = net.minecraft.util.Util.getMillis() + 30000L;
   }

   public boolean blockChanged(final BlockPos pos) {
      this.lastBlockChange = net.minecraft.util.Util.getMillis();
"""),
     ("this.playerProvider.getPlayers(this.pos, true);","this.playerProvider.getPlayers(\n               this.pos, net.minecraft.util.Util.getMillis() >= this.lightToEveryoneUntil\n            );"))
    ed("level/ChunkMap.java",
     ("   public void waitForLightBeforeSending(","""   /** Eaglercraft Online: called when a chunk is sent, see ChunkHolder.sendLightToEveryone. */
   public void lightFollowsChunk(final ChunkPos center) {
      java.util.List<ChunkHolder> holders = new java.util.ArrayList<>(9);
      boolean changed = false;

      for (int x = -1; x <= 1; x++) {
         for (int z = -1; z <= 1; z++) {
            ChunkHolder holder = this.getVisibleChunkIfPresent(ChunkPos.pack(center.x() + x, center.z() + z));
            if (holder != null) {
               holders.add(holder);
               changed |= holder.changedRecently();
            }
         }
      }

      if (changed) {
         for (ChunkHolder holder : holders) {
            holder.sendLightToEveryone();
         }
      }
   }

   public void waitForLightBeforeSending("""))
    ed("network/PlayerChunkSender.java",
     ("                     sendChunk(connection, level, chunk);\n","                     sendChunk(connection, level, chunk);\n                     chunkMap.lightFollowsChunk(chunk.getPos());\n"))
    print("ok",R)
