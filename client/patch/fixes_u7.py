"""U7: block changes reach players from the moment they have a chunk. Usage: python3 fixes_u7.py <workspace>"""
import sys
for R in sys.argv[1:]:
    M=R+"/game/src/main/java/net/minecraft/server/level/"
    def ed(f,*prs):
        s=open(M+f,encoding="utf-8",newline="").read(); cr="\r\n" in s; s=s.replace("\r\n","\n")
        for a,b,n in prs:
            assert s.count(a)==n,(R,f,a[:60],s.count(a)); s=s.replace(a,b)
        open(M+f,"w",encoding="utf-8",newline="").write(s.replace("\n","\r\n") if cr else s)
    ed("ChunkHolder.java",
     ("   public @Nullable LevelChunk getChunkToSend() {","""   /**
    * Eaglercraft Online: players get a chunk as soon as it is complete, before it ticks. Changes from then on
    * have to reach them too, or a block placed in between stays invisible until the chunk is loaded again.
    */
   public @Nullable LevelChunk getChunkToBroadcast() {
      LevelChunk ticking = this.getTickingChunk();
      return ticking != null ? ticking : this.getFullChunkFuture().getNow(UNLOADED_LEVEL_CHUNK).orElse(null);
   }

   public @Nullable LevelChunk getChunkToSend() {""",1),
     ("      LevelChunk chunk = this.getTickingChunk();\n      if (chunk == null) {\n         return false;","      LevelChunk chunk = this.getChunkToBroadcast();\n      if (chunk == null) {\n         return false;",1),
     ("      LevelChunk tickingChunk = this.getTickingChunk();\n","      LevelChunk tickingChunk = this.getChunkToBroadcast();\n",1))
    ed("ServerChunkCache.java",("         LevelChunk chunk = chunkHolder.getTickingChunk();\n         if (chunk != null) {\n            chunkHolder.broadcastChanges(chunk);","         LevelChunk chunk = chunkHolder.getChunkToBroadcast();\n         if (chunk != null) {\n            chunkHolder.broadcastChanges(chunk);",1))
    print("ok",R)
