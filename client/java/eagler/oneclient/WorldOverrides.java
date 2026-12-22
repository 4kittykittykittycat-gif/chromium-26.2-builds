package eagler.oneclient;

/**
 * Values read by shared (client + server) game code. This class must not reference any client
 * class: {@code net.minecraft.world.level.Level} also links into Eaglercraft's integrated-server
 * worker, which has no client classes. The client writes these fields; the server worker never
 * does, so it always sees the defaults.
 */
public final class WorldOverrides {
   /** Rain level 0..1 to force on client levels, or a negative value for no override. */
   public static volatile float rain = -1.0F;
   /** Thunder level 0..1 to force on client levels, or a negative value for no override. */
   public static volatile float thunder = -1.0F;

   private WorldOverrides() {
   }

   public static float rain(final boolean clientSide, final float vanilla) {
      return clientSide && rain >= 0.0F ? rain : vanilla;
   }

   public static float thunder(final boolean clientSide, final float vanilla) {
      return clientSide && thunder >= 0.0F ? thunder : vanilla;
   }
}
