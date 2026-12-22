package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.utils.settings.SharedSettings;

/** The side menu AyuGram users know: accounts, the ghost switch and shortcuts. Telegram 13 has none of its own. */
public class NimboDrawer {

    public static void show(DialogsActivity fragment) {
        final Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        final Dialog dialog = new Dialog(activity, R.style.TransparentDialog);
        final int account = fragment.getCurrentAccount();
        final int text = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, fragment.getResourceProvider());
        final int gray = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, fragment.getResourceProvider());

        final LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, AndroidUtilities.statusBarHeight + dp(16), 0, dp(16));

        final TLRPC.User self = UserConfig.getInstance(account).getCurrentUser();
        list.addView(selfAvatar(activity, self), LayoutHelper.createLinear(84, 78, Gravity.LEFT, 10, 0, 0, 6));
        list.addView(label(activity, UserObject.getUserName(self), 18, text), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 20, 0, 20, 0));
        if (self != null && !TextUtils.isEmpty(UserObject.getPublicUsername(self))) {
            list.addView(label(activity, "@" + UserObject.getPublicUsername(self), 14, gray), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 20, 2, 20, 0));
        }
        list.addView(divider(activity), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1, 0, 16, 0, 8));

        int free = -1;
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; ++a) {
            final UserConfig config = UserConfig.getInstance(a);
            if (!config.isClientActivated()) {
                if (free < 0) {
                    free = a;
                }
                continue;
            }
            final int other = a;
            final LinearLayout row = new LinearLayout(activity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Theme.getSelectorDrawable(false));
            row.addView(avatar(activity, config.getCurrentUser(), 34), LayoutHelper.createLinear(34, 34, Gravity.CENTER_VERTICAL, 20, 0, 18, 0));
            row.addView(label(activity, UserObject.getUserName(config.getCurrentUser()), 16, text), LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL, 0, 0, 20, 0));
            if (other == account) {
                row.setAlpha(1f);
                ((TextView) row.getChildAt(1)).setTypeface(AndroidUtilities.bold());
            }
            row.setOnClickListener(v -> {
                dialog.dismiss();
                if (other != account && activity instanceof LaunchActivity) {
                    ((LaunchActivity) activity).switchToAccount(other, true);
                }
            });
            list.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 52));
        }
        if (free >= 0) {
            final int freeAccount = free;
            list.addView(item(activity, dialog, R.drawable.msg_add, getString(R.string.AddAccount), () -> fragment.presentFragment(new LoginActivity(freeAccount))));
        }
        list.addView(divider(activity), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1, 0, 8, 0, 8));

        final boolean ghost = SharedSettings.nimboGhost.get();
        list.addView(item(activity, dialog, R.drawable.nimbo_ghost, getString(ghost ? R.string.NimboGhostTurnOff : R.string.NimboGhostTurnOn), () -> {
            SharedSettings.nimboGhost.set(!ghost);
            BulletinFactory.of(fragment).createSimpleBulletin(R.raw.contact_check, getString(ghost ? R.string.NimboGhostIsOff : R.string.NimboGhostIsOn)).show();
        }));
        list.addView(divider(activity), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1, 0, 8, 0, 8));

        list.addView(item(activity, dialog, R.drawable.msg_archive, getString(R.string.ArchivedChats), () -> {
            final Bundle args = new Bundle();
            args.putInt("folderId", 1);
            fragment.presentFragment(new DialogsActivity(args));
        }));
        list.addView(item(activity, dialog, R.drawable.outline_groups_24, getString(R.string.NewGroup), () -> fragment.presentFragment(new GroupCreateActivity(new Bundle()))));
        list.addView(item(activity, dialog, R.drawable.outline_saved_24, getString(R.string.SavedMessages), () -> {
            final Bundle args = new Bundle();
            args.putLong("user_id", UserConfig.getInstance(account).getClientUserId());
            fragment.presentFragment(new ChatActivity(args));
        }));
        list.addView(item(activity, dialog, R.drawable.msg_settings_old, getString(R.string.Settings), () -> fragment.presentFragment(new SettingsActivity())));
        list.addView(item(activity, dialog, R.drawable.msg_openprofile, getString(R.string.MyProfile), () -> {
            final Bundle args = new Bundle();
            args.putLong("user_id", UserConfig.getInstance(account).getClientUserId());
            args.putBoolean("my_profile", true);
            fragment.presentFragment(new ProfileActivity(args, null));
        }));
        list.addView(item(activity, dialog, R.drawable.msg_contacts, getString(R.string.Contacts), () -> fragment.presentFragment(new ContactsActivity(null))));
        list.addView(item(activity, dialog, R.drawable.msg_calls, getString(R.string.Calls), () -> fragment.presentFragment(new CallLogActivity())));

        final ScrollView scroll = new ScrollView(activity);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite, fragment.getResourceProvider()));
        scroll.addView(list);
        dialog.setContentView(scroll);
        dialog.setCanceledOnTouchOutside(true);

        final Window window = dialog.getWindow();
        if (window != null) {
            window.setGravity(Gravity.LEFT | Gravity.TOP);
            window.setLayout(Math.min(dp(320), (int) (AndroidUtilities.displaySize.x * 0.82f)), ViewGroup.LayoutParams.MATCH_PARENT);
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
            window.setDimAmount(0.4f);
            window.setWindowAnimations(R.style.NimboDrawerAnimation);
        }
        dialog.show();
    }

    /** With the halo: dots in the ghost mode, as nobody sees us online. */
    private static BackupImageView selfAvatar(Activity activity, TLRPC.User user) {
        final android.graphics.RectF photo = new android.graphics.RectF();
        final BackupImageView image = new BackupImageView(activity) {
            @Override
            protected void onDraw(android.graphics.Canvas canvas) {
                super.onDraw(canvas);
                if (NimboSky.haloShown()) {
                    photo.set(imageReceiver.getImageX(), imageReceiver.getImageY(), imageReceiver.getImageX2(), imageReceiver.getImageY2());
                    final int color = SharedSettings.nimboHaloColor.get();
                    NimboSky.draw(this, canvas, photo, SharedSettings.nimboGhost.get() ? NimboSky.GHOST : NimboSky.ONLINE, color != 0 ? color : 0xFFFF8A3D, 0);
                }
            }
        };
        image.setSize(dp(60), dp(60));
        image.setRoundRadius(dp(30));
        image.setForUserOrChat(user, new AvatarDrawable(user));
        return image;
    }

    private static BackupImageView avatar(Activity activity, TLRPC.User user, int size) {
        final BackupImageView image = new BackupImageView(activity);
        image.setRoundRadius(dp(size / 2f));
        image.setForUserOrChat(user, new AvatarDrawable(user));
        return image;
    }

    private static TextView label(Activity activity, CharSequence value, int sizeDp, int color) {
        final TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizeDp);
        view.setTextColor(color);
        view.setSingleLine(true);
        view.setEllipsize(TextUtils.TruncateAt.END);
        return view;
    }

    private static View divider(Activity activity) {
        final View view = new View(activity);
        view.setBackgroundColor(Theme.getColor(Theme.key_divider));
        return view;
    }

    private static TextCell item(Activity activity, Dialog dialog, int icon, CharSequence title, Runnable action) {
        final TextCell cell = new TextCell(activity);
        cell.setTextAndIcon(title, icon, false);
        cell.setBackground(Theme.getSelectorDrawable(false));
        cell.setOnClickListener(v -> {
            dialog.dismiss();
            action.run();
        });
        return cell;
    }
}
