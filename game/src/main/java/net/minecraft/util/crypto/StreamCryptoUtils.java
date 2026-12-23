package net.minecraft.util.crypto;

import java.security.Key;
import java.util.Arrays;
import java.util.Random;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;

public class StreamCryptoUtils {
   public static final String STREAM_ALGORITHM = "AES/CFB8/NoPadding";
   public static final String STREAM_ALGORITHM_KEY_TYPE = "AES";
   public static final int STREAM_ALGORITHM_KEY_SIZE = 128;

   public static Cipher getCipher(final int opMode, final Key key, final IvParameterSpec iv) throws CryptException {
      try {
         Cipher cip = Cipher.getInstance("AES/CFB8/NoPadding");
         cip.init(opMode, key, iv);
         return cip;
      } catch (Exception e) {
         throw new CryptException(e);
      }
   }

   public static class IVGenerator {
      private final Random random;

      public IVGenerator(final byte[] seed) {
         this.random = new Random(Arrays.hashCode(seed));
      }

      public IvParameterSpec generate() {
         byte[] bytes = new byte[16];
         // java.util.Random.nextBytes, written out: the browser's Java library has a different one, and the server has to
         // get the same bytes (every login to an online-mode server failed right after the encryption started)
         for (int i = 0; i < bytes.length; ) {
            for (int rnd = this.random.nextInt(), n = Math.min(bytes.length - i, 4); n-- > 0; rnd >>= 8) {
               bytes[i++] = (byte)rnd;
            }
         }
         return new IvParameterSpec(bytes);
      }

      public StreamCryptoUtils.IVPair generatePair() {
         return new StreamCryptoUtils.IVPair(this.generate(), this.generate());
      }
   }

   public record IVPair(IvParameterSpec serverToClient, IvParameterSpec clientToServer) {
   }
}
