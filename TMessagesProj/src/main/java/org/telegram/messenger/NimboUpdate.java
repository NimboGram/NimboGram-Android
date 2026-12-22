package org.telegram.messenger;

import android.app.Activity;

import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.LaunchActivity;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Updates come from the NimboGram channel instead of Telegram's servers: the newest post with an .apk file and
 * the tag #v<APP_VERSION_CODE> in its caption. Android itself refuses an APK signed with another key.
 */
public class NimboUpdate {

    public static final String CHANNEL = "nimbogram";
    private static final Pattern TAG = Pattern.compile("#v(\\d+)");
    private static final long CHECK_EVERY_MS = 3 * 60 * 60 * 1000L;

    /** APP_VERSION_CODE of this build: Telegram's versionCode carries one more digit for the ABI. */
    public static int currentCode() {
        return SharedConfig.buildVersion() / 10;
    }

    /** Fetches the channel's last posts (also used to refresh an expired file reference of the update file). */
    public static void requestPosts(int account, RequestDelegate delegate) {
        MessagesController.getInstance(account).getUserNameResolver().resolve(CHANNEL, null, peerId -> {
            if (peerId == null || peerId == Long.MAX_VALUE) {
                delegate.run(null, new TLRPC.TL_error());
                return;
            }
            final TLRPC.TL_messages_getHistory req = new TLRPC.TL_messages_getHistory();
            req.peer = MessagesController.getInstance(account).getInputPeer(peerId);
            req.limit = 20;
            ConnectionsManager.getInstance(account).sendRequest(req, delegate);
        });
    }

    /** The newest update post as Telegram's own update object, or null when there is none newer than this build. */
    static TLRPC.TL_help_appUpdate find(TLRPC.messages_Messages res) {
        final int current = currentCode();
        for (TLRPC.Message message : res.messages) {
            if (!(message.media instanceof TLRPC.TL_messageMediaDocument) || message.media.document == null || message.message == null) {
                continue;
            }
            final String name = FileLoader.getDocumentFileName(message.media.document);
            final Matcher m = TAG.matcher(message.message);
            if (name == null || !name.toLowerCase().endsWith(".apk") || !m.find()) {
                continue;
            }
            final int code;
            try {
                code = Integer.parseInt(m.group(1));
            } catch (NumberFormatException e) {
                continue;
            }
            if (code <= current) {
                return null; // the newest tagged post is not newer: nothing to offer
            }
            final TLRPC.TL_help_appUpdate update = new TLRPC.TL_help_appUpdate();
            update.id = code;
            update.version = BuildVars.BUILD_VERSION_STRING + " (" + code + ")";
            update.text = m.replaceAll("").trim();
            update.document = message.media.document;
            update.flags |= 2;
            return update;
        }
        return null;
    }

    /** Replaces LaunchActivity.checkAppUpdate for this build. */
    public static void check(LaunchActivity activity, int account, boolean force, Browser.Progress progress) {
        if (!force && Math.abs(System.currentTimeMillis() - SharedConfig.lastUpdateCheckTime) < CHECK_EVERY_MS) {
            return;
        }
        if (progress != null) {
            progress.init();
        }
        requestPosts(account, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            final TLRPC.TL_help_appUpdate update = response instanceof TLRPC.messages_Messages ? find((TLRPC.messages_Messages) response) : null;
            if (response != null) {
                SharedConfig.lastUpdateCheckTime = System.currentTimeMillis();
            }
            if (update != null) {
                SharedConfig.pendingAppUpdate = update;
                SharedConfig.pendingAppUpdateBuildVersion = SharedConfig.buildVersion();
            }
            SharedConfig.saveConfig();
            if (progress != null) {
                progress.end();
            }
            if (update != null) {
                // the update button next to the menu shows it; a popup only when the user asked to check
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.appUpdateAvailable);
                if (force) ApplicationLoader.applicationLoaderInstance.showUpdateAppPopup(activity, update, account);
            } else if (update == null && progress != null) {
                final BaseFragment fragment = LaunchActivity.getLastFragment();
                if (fragment != null) {
                    BulletinFactory.of(fragment).createSimpleBulletin(R.raw.chats_infotip, LocaleController.getString(R.string.YourVersionIsLatest)).show();
                }
            }
        }));
    }
}
