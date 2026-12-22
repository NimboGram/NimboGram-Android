package org.telegram.messenger;

/** NimboGram Plus is coming soon. This placeholder is used when its private part is not available. */
public class NimboPlus {

    public static final int NONE = -1;
    public static final int FOREVER = 0;

    public static int until(long userId) {
        return NONE;
    }

    public static boolean has(int account, long userId) {
        return false;
    }

    public static boolean isActive(int account) {
        return false;
    }

    public static void check(int account, boolean force, Runnable done) {
        if (done != null) {
            done.run();
        }
    }
}
