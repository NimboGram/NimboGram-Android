package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;

import java.nio.ByteBuffer;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.HashMap;

/**
 * NimboGram Plus. The author issues it: a signed list of
 * sha256("nimbo-plus:" + id)[:8] + expiry (0 = forever) is posted to the service channel.
 * Format: NIMBOPLUS:<payload b64url>.<ECDSA P-256 SHA256 signature b64url>,
 * payload = version(1) + issued(uint32) + N * (hash(8) + until(uint32)).
 */
public class NimboPlus {

    private static final String CHANNEL = "nimbogram_service";
    private static final String PREFIX = "NIMBOPLUS:";
    private static final String PUBLIC_KEY = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEPuCVxJ8jIbBl94QUtVxpJj7UOOYKBN9vISRb7EzwdBAbTvMZoZ7OyC4xUdE+838fvM8GtN8rXH8k8HGHz49XIA==";
    private static final long CHECK_EVERY_MS = 3 * 60 * 60 * 1000L;

    /** Result of a check, for the settings screen. */
    public static final int NONE = -1;
    public static final int FOREVER = 0;

    private static HashMap<Long, Integer> list;
    private static long lastCheck;
    private static boolean checking;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("nimbo_plus", Context.MODE_PRIVATE);
    }

    /** Expiry for the user: NONE, FOREVER or a unix time (may be in the past). */
    public static int until(long userId) {
        final Integer value = entries().get(hashKey(userId));
        return value == null ? NONE : value;
    }

    public static boolean has(int account, long userId) {
        final int value = until(userId);
        return value == FOREVER || value > ConnectionsManager.getInstance(account).getCurrentTime();
    }

    public static boolean isActive(int account) {
        return has(account, UserConfig.getInstance(account).getClientUserId());
    }

    /** Reads the newest list from the service channel, at most every few hours unless forced. */
    public static void check(int account, boolean force, Runnable done) {
        if (checking || !UserConfig.getInstance(account).isClientActivated()
                || !force && System.currentTimeMillis() - lastCheck < CHECK_EVERY_MS) {
            return;
        }
        checking = true;
        MessagesController.getInstance(account).getUserNameResolver().resolve(CHANNEL, null, peerId -> {
            if (peerId == null || peerId == Long.MAX_VALUE) {
                checking = false;
                return;
            }
            final TLRPC.TL_messages_getHistory req = new TLRPC.TL_messages_getHistory();
            req.peer = MessagesController.getInstance(account).getInputPeer(peerId);
            req.limit = 5;
            ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
                checking = false;
                if (!(response instanceof TLRPC.messages_Messages)) {
                    return;
                }
                lastCheck = System.currentTimeMillis();
                for (TLRPC.Message message : ((TLRPC.messages_Messages) response).messages) {
                    if (message.message != null && message.message.startsWith(PREFIX) && accept(message.message)) {
                        break;
                    }
                }
                if (done != null) {
                    done.run();
                }
            }));
        });
    }

    /** Verifies and stores a list. A list older than the stored one is ignored. */
    static boolean accept(String text) {
        final byte[] payload = verify(text);
        if (payload == null || payload.length < 5 || payload[0] != 1 || (payload.length - 5) % 12 != 0) {
            return false;
        }
        final long issued = ByteBuffer.wrap(payload, 1, 4).getInt() & 0xffffffffL;
        if (issued < prefs().getLong("issued", 0)) {
            return true;
        }
        prefs().edit().putLong("issued", issued)
            .putString("payload", Base64.encodeToString(payload, Base64.NO_WRAP)).apply();
        list = null;
        return true;
    }

    static byte[] verify(String text) {
        try {
            final String[] parts = text.substring(PREFIX.length()).trim().split("\\.");
            if (parts.length != 2) {
                return null;
            }
            final int flags = Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING;
            final byte[] payload = Base64.decode(parts[0], flags);
            final PublicKey key = KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(Base64.decode(PUBLIC_KEY, Base64.DEFAULT)));
            final Signature signature = Signature.getInstance("SHA256withECDSA");
            signature.initVerify(key);
            signature.update(payload);
            return signature.verify(Base64.decode(parts[1], flags)) ? payload : null;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    private static HashMap<Long, Integer> entries() {
        if (list == null) {
            final HashMap<Long, Integer> map = new HashMap<>();
            final String stored = prefs().getString("payload", null);
            if (stored != null) {
                final ByteBuffer buffer = ByteBuffer.wrap(Base64.decode(stored, Base64.NO_WRAP));
                buffer.position(5);
                while (buffer.remaining() >= 12) {
                    final long hash = buffer.getLong();
                    map.put(hash, buffer.getInt());
                }
            }
            list = map;
        }
        return list;
    }

    private static long hashKey(long userId) {
        try {
            final byte[] digest = MessageDigest.getInstance("SHA-256").digest(("nimbo-plus:" + userId).getBytes("UTF-8"));
            return ByteBuffer.wrap(digest, 0, 8).getLong();
        } catch (Exception e) {
            return 0;
        }
    }
}
