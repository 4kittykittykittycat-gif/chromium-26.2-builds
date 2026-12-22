package net.minecraft.util.crypto;

import com.google.common.primitives.Bytes;
import com.google.common.primitives.Longs;
import io.netty.channel.ChannelId;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.NamedParameterSpec;
import javax.crypto.KDF;
import javax.crypto.KeyAgreement;
import javax.crypto.SecretKey;
import javax.crypto.spec.HKDFParameterSpec;
import javax.crypto.spec.HKDFParameterSpec.Builder;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;

public class SessionKeyExchange {
   public static final SessionKeyExchange.Side DEFAULT_CLIENT_SIDE = SessionKeyExchange.Side.B;
   public static final SessionKeyExchange.Side DEFAULT_SERVER_SIDE = SessionKeyExchange.Side.A;
   private static final byte[] SALT = Bytes.concat(
      new byte[][]{Longs.toByteArray(3195254534265565831L), Longs.toByteArray(8302438179253405948L), Longs.toByteArray(6794457759077931664L)}
   );
   private static final String KEY_ALGORITHM = "XDH";
   private static final String KEY_ENCHANGE_ALGORITHM = "XDH";
   public static final String INTEGRITY_SIGNATURE_ALGORITHM = "HmacSHA256";
   public static final int INTEGRITY_SIGNATURE_KEY_SIZE = 256;
   private final SessionCommonInfo commonInfo;
   private final String ownName;
   private final SessionKeyExchange.Side ownSide;
   private final KeyPair ownKeyPair;

   public SessionKeyExchange(final SessionCommonInfo commonInfo, final SessionKeyExchange.Side ownSide, final String ownName, final KeyPair ownKeyPair) {
      this.commonInfo = commonInfo;
      this.ownSide = ownSide;
      this.ownName = ownName;
      this.ownKeyPair = ownKeyPair;
   }

   public static KeyPair createKeyPair(final SecureRandom random) {
      // Eagler 26.4: the browser has no JCA XDH provider; X25519 is done in plain Java.
      return net.lax1dude.eaglercraft.v1_8.crypto.EaglerX25519.generateKeyPair(random);
   }

   public SessionCommonInfo commonInfo() {
      return this.commonInfo;
   }

   public PublicKey publicKey() {
      return this.ownKeyPair.getPublic();
   }

   public SessionKeys createSessionKeys(final PublicPeerInfo peerInfo) {
      // Same derivation as vanilla (X25519 shared secret, HKDF-SHA256 with the session salt
      // followed by SALT, four labelled expansions), using the plain-Java primitives.
      PublicPeerInfo ownInfo = new PublicPeerInfo(this.ownKeyPair.getPublic(), this.ownName);
      PublicPeerInfo peerAInfo = this.pickA(ownInfo, peerInfo);
      PublicPeerInfo peerBInfo = this.pickB(ownInfo, peerInfo);
      String connectionParams = this.connectionParams(peerAInfo, peerBInfo);
      String authParams = this.authParams(peerAInfo, peerBInfo);
      byte[] sharedSecret = net.lax1dude.eaglercraft.v1_8.crypto.EaglerX25519.agree(this.ownKeyPair.getPrivate(), peerInfo.publicKey());
      byte[] salt = Bytes.concat(Longs.toByteArray(this.commonInfo.salt()), SALT);
      SecretKey aToB = new javax.crypto.spec.SecretKeySpec(net.lax1dude.eaglercraft.v1_8.crypto.EaglerHmacSha256.hkdf(
         sharedSecret, salt, ("a_to_b;" + connectionParams).getBytes(StandardCharsets.UTF_8), 16), "AES");
      SecretKey bToA = new javax.crypto.spec.SecretKeySpec(net.lax1dude.eaglercraft.v1_8.crypto.EaglerHmacSha256.hkdf(
         sharedSecret, salt, ("b_to_a;" + connectionParams).getBytes(StandardCharsets.UTF_8), 16), "AES");
      SecretKey authSignatureKey = new javax.crypto.spec.SecretKeySpec(net.lax1dude.eaglercraft.v1_8.crypto.EaglerHmacSha256.hkdf(
         sharedSecret, salt, ("authenticate;" + authParams).getBytes(StandardCharsets.UTF_8), 32), "HmacSHA256");
      SecretKey integritySignatureKey = new javax.crypto.spec.SecretKeySpec(net.lax1dude.eaglercraft.v1_8.crypto.EaglerHmacSha256.hkdf(
         sharedSecret, salt, ("verify;" + authParams).getBytes(StandardCharsets.UTF_8), 32), "HmacSHA256");
      return new SessionKeys(this.commonInfo, peerAInfo, peerBInfo, aToB, bToA, authSignatureKey, integritySignatureKey);
   }

   private String connectionParams(final PublicPeerInfo peerA, final PublicPeerInfo peerB) {
      return "a=" + peerA.name() + ";b=" + peerB.name() + ";protocol=" + this.commonInfo.protocolVersion();
   }

   private String authParams(final PublicPeerInfo peerA, final PublicPeerInfo peerB) {
      return "a=" + peerA.name() + ";b=" + peerB.name();
   }

   private <T> T pickA(final T self, final T peer) {
      return (T)(switch (this.ownSide) {
         case A -> self;
         case B -> peer;
      });
   }

   private <T> T pickB(final T self, final T peer) {
      return (T)(switch (this.ownSide) {
         case A -> peer;
         case B -> self;
      });
   }

   public static SessionKeyExchange createClientSide(final String clientName, final int protocolVersion, final long salt, final boolean authenticationRequested) {
      SessionCommonInfo info = new SessionCommonInfo(protocolVersion, salt, authenticationRequested);
      SecureRandom random = new SecureRandom();
      return new SessionKeyExchange(info, DEFAULT_CLIENT_SIDE, clientName, createKeyPair(random));
   }

   public static class ServerSideFactory {
      private final SecureRandom secureRandom;
      private RandomSource random;
      private KeyPair keyPair;
      private long lastRekeyTimeMs;
      private final long minRekeyTimeMs;

      public ServerSideFactory(final SecureRandom secureRandom, final long minRekeyTimeMs) {
         this.secureRandom = secureRandom;
         this.minRekeyTimeMs = minRekeyTimeMs;
         // Eagler 26.4: generated lazily (only an authenticated remote login needs it).
      }

      private void rekey() {
         this.random = RandomSource.createThreadLocalInstance(this.secureRandom.nextLong());
         this.keyPair = SessionKeyExchange.createKeyPair(this.secureRandom);
         this.lastRekeyTimeMs = Util.getMillis();
      }

      private void rekeyIfNeeded() {
         if (this.minRekeyTimeMs == 0L || this.keyPair == null) {
            this.rekey();
         } else {
            long currentTime = Util.getMillis();
            if (currentTime - this.lastRekeyTimeMs > this.minRekeyTimeMs) {
               this.rekey();
            }
         }
      }

      public SessionKeyExchange createServerSide(
         final ChannelId channelId, final String serverName, final int protocolVersion, final boolean authenticationRequested
      ) {
         this.rekeyIfNeeded();
         long salt = this.nextNonce(channelId);
         SessionCommonInfo info = new SessionCommonInfo(protocolVersion, salt, authenticationRequested);
         return this.createExchange(info, serverName);
      }

      private SessionKeyExchange createExchange(final SessionCommonInfo sessionCommonInfo, final String serverName) {
         return new SessionKeyExchange(sessionCommonInfo, SessionKeyExchange.DEFAULT_SERVER_SIDE, serverName, this.keyPair);
      }

      private long nextNonce(final ChannelId channelId) {
         long originalSeed = this.random.nextLong();
         return originalSeed + channelId.hashCode();
      }
   }

   public enum Side {
      A,
      B;
   }
}
