package net.minecraft.util.crypto;

import java.security.GeneralSecurityException;
import java.util.Arrays;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import org.apache.commons.codec.binary.Base32;

public record SessionKeys(
   SessionCommonInfo sessionCommonInfo,
   PublicPeerInfo peerInfoA,
   PublicPeerInfo peerInfoB,
   SecretKey streamAToB,
   SecretKey streamBToA,
   SecretKey authSignature,
   SecretKey integritySignature
) {
   private static final Base32 BASE_32_HEX = Base32.builder().setHexEncodeTable(true).get();
   public static final byte DIGEST_SEPARATOR = 43;

   public SecretKey inboundStreamKey(final SessionKeyExchange.Side ownSide) {
      return switch (ownSide) {
         case A -> this.streamBToA();
         case B -> this.streamAToB();
      };
   }

   public SecretKey outboundStreamKey(final SessionKeyExchange.Side ownSide) {
      return switch (ownSide) {
         case A -> this.streamAToB();
         case B -> this.streamBToA();
      };
   }

   public PublicPeerInfo peerInfo(final SessionKeyExchange.Side ownSide) {
      return switch (ownSide) {
         case A -> this.peerInfoA;
         case B -> this.peerInfoB;
      };
   }

   public String computeKeysAuthenticationDigest() {
      net.lax1dude.eaglercraft.v1_8.crypto.EaglerHmacSha256 mac = new net.lax1dude.eaglercraft.v1_8.crypto.EaglerHmacSha256(this.authSignature.getEncoded());
      mac.update(this.peerInfoA.publicKey().getEncoded());
      mac.update((byte)43);
      mac.update(this.peerInfoB.publicKey().getEncoded());
      byte[] authDigest = mac.doFinal();
      return BASE_32_HEX.encodeToString(Arrays.copyOf(authDigest, 25));
   }

   public byte[] computeIntegrityDigest() {
      // Byte-for-byte what SessionCommonInfo/PublicPeerInfo.addToDigest feed a JCA Mac.
      net.lax1dude.eaglercraft.v1_8.crypto.EaglerHmacSha256 mac = new net.lax1dude.eaglercraft.v1_8.crypto.EaglerHmacSha256(this.integritySignature.getEncoded());
      mac.update(com.google.common.primitives.Ints.toByteArray(this.sessionCommonInfo.protocolVersion()));
      mac.update((byte)43);
      mac.update(com.google.common.primitives.Longs.toByteArray(this.sessionCommonInfo.salt()));
      mac.update((byte)43);
      mac.update((byte)(this.sessionCommonInfo.authenticationRequested() ? 1 : 2));
      mac.update((byte)43);
      eaglerAddPeer(mac, this.peerInfoA);
      mac.update((byte)43);
      eaglerAddPeer(mac, this.peerInfoB);
      return mac.doFinal();
   }

   private static void eaglerAddPeer(final net.lax1dude.eaglercraft.v1_8.crypto.EaglerHmacSha256 mac, final PublicPeerInfo peer) {
      mac.update(peer.name().getBytes(java.nio.charset.StandardCharsets.UTF_8));
      mac.update((byte)43);
      mac.update(peer.publicKey().getEncoded());
   }
}
