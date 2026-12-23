"""U10: a block change reaches a chunk only after the light that came with it. Usage: python3 fixes_u10.py <workspace>"""
import re, sys
for R in sys.argv[1:]:
    M=R+"/game/src/main/java/net/minecraft/client/multiplayer/"
    def ed(f,*prs):
        s=open(M+f,encoding="utf-8",newline="").read(); cr="\r\n" in s; s=s.replace("\r\n","\n")
        for a,b in prs:
            assert s.count(a)==1,(R,f,a[:70],s.count(a)); s=s.replace(a,b)
        open(M+f,"w",encoding="utf-8",newline="").write(s.replace("\n","\r\n") if cr else s)
    ed("ClientLevel.java",
     ("   private final Deque<Runnable> lightUpdateQueue = ","""   private final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap lightUpdatesPerChunk = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();

   private record QueuedLight(long chunk, Runnable update) {
   }

   private final Deque<ClientLevel.QueuedLight> lightUpdateQueue = """),
     ("""   public void queueLightUpdate(final Runnable update) {
      this.lightUpdateQueue.add(update);
   }
""","""   public void queueLightUpdate(final int chunkX, final int chunkZ, final Runnable update) {
      long chunk = lightChunkKey(chunkX, chunkZ);
      this.lightUpdateQueue.add(new ClientLevel.QueuedLight(chunk, update));
      this.lightUpdatesPerChunk.addTo(chunk, 1);
   }

   private static long lightChunkKey(final int chunkX, final int chunkZ) {
      return (long)chunkX & 4294967295L | ((long)chunkZ & 4294967295L) << 32;
   }

   private void lightUpdateDone(final long chunk) {
      if (this.lightUpdatesPerChunk.addTo(chunk, -1) <= 1) {
         this.lightUpdatesPerChunk.remove(chunk);
      }
   }

   /**
    * Eaglercraft Online: only a few light packets are taken per frame. A block that changes while its chunk still
    * waits for its light would start that section at zero light, and the server never sends the light again, so the
    * section stays black. The light of the chunk and its neighbors goes first (a block opens sections there too).
    */
   private void applyQueuedLight(final BlockPos pos) {
      if (this.lightUpdatesPerChunk == null || this.lightUpdatesPerChunk.isEmpty()) {
         return;
      }

      int chunkX = pos.getX() >> 4;
      int chunkZ = pos.getZ() >> 4;

      for (int x = chunkX - 1; x <= chunkX + 1; x++) {
         for (int z = chunkZ - 1; z <= chunkZ + 1; z++) {
            long chunk = lightChunkKey(x, z);
            if (this.lightUpdatesPerChunk.containsKey(chunk)) {
               this.applyQueuedLight(chunk);
            }
         }
      }
   }

   private void applyQueuedLight(final long chunk) {
      java.util.List<Runnable> updates = new java.util.ArrayList<>();
      java.util.Iterator<ClientLevel.QueuedLight> queue = this.lightUpdateQueue.iterator();

      while (queue.hasNext()) {
         ClientLevel.QueuedLight queued = queue.next();
         if (queued.chunk() == chunk) {
            updates.add(queued.update());
            queue.remove();
         }
      }

      this.lightUpdatesPerChunk.remove(chunk);

      for (Runnable update : updates) {
         update.run();
      }
   }
"""),
     ("         Runnable update = this.lightUpdateQueue.poll();\n","         ClientLevel.QueuedLight update = this.lightUpdateQueue.poll();\n"),
     ("         update.run();\n      }\n   }\n\n   public @Nullable EndFlashState" if False else "            break;\n         }\n\n         update.run();\n","            break;\n         }\n\n         this.lightUpdateDone(update.chunk());\n         update.update().run();\n"),
     ("      if (!this.blockStatePredictionHandler.updateKnownServerState(pos, blockState)) {\n","      this.applyQueuedLight(pos);\n      if (!this.blockStatePredictionHandler.updateKnownServerState(pos, blockState)) {\n"),
     ("      if (this.blockStatePredictionHandler.isPredicting()) {\n         BlockState oldState","      this.applyQueuedLight(pos);\n      if (this.blockStatePredictionHandler.isPredicting()) {\n         BlockState oldState"))
    ed("ClientPacketListener.java",
     ("      this.level.queueLightUpdate(() -> {\n         this.applyLightData(","      this.level.queueLightUpdate(x, z, () -> {\n         this.applyLightData("),
     ("      this.level.queueLightUpdate(() -> {\n         LevelLightEngine","      this.level.queueLightUpdate(chunkPos.x(), chunkPos.z(), () -> {\n         LevelLightEngine"),
     ("      this.level.queueLightUpdate(() -> this.applyLightData(x, z, lightData, true));","      this.level.queueLightUpdate(x, z, () -> this.applyLightData(x, z, lightData, true));"))
    print("ok",R)
