package org.telegram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.text.InputFilter;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import androidx.core.content.FileProvider;

import org.telegram.ui.Components.ColorPicker;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NimboFilter;
import org.telegram.messenger.NimboHistory;
import org.telegram.messenger.NimboPlus;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;
import org.telegram.utils.settings.IntSetting;
import org.telegram.utils.settings.BooleanSetting;
import org.telegram.utils.settings.SharedSettings;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;

/** NimboGram's own settings: a list of sections, each on its own screen, laid out like AyuGram's. */
public class NimboSettingsActivity extends UniversalFragment {
    private static final int PAGE_ROOT = 0;
    private static final int PAGE_GHOST = 1;
    private static final int PAGE_SPY = 2;
    private static final int PAGE_LOOK = 3;

    private static final int ID_PREMIUM = 1;
    private static final int ID_GIFTS = 2;
    private static final int ID_SIMILAR = 3;
    private static final int ID_STORIES = 4;
    private static final int ID_SETTINGS_ROWS = 5;
    private static final int ID_ADS = 6;
    private static final int ID_THEMES = 7;
    private static final int ID_COLORS = 8;
    private static final int ID_BACKGROUND = 9;
    private static final int ID_KEEP_DELETED = 10;
    private static final int ID_KEEP_EDITS = 11;
    private static final int ID_CLEAR_KEPT = 12;
    private static final int ID_STAY_ONLINE = 13;
    private static final int ID_STAY_ONLINE_TEXT = 14;
    private static final int ID_CHAT_PREVIEW = 15;
    private static final int ID_FILTERS = 16;
    private static final int ID_GHOST_READ = 17;
    private static final int ID_GHOST_STORIES = 18;
    private static final int ID_GHOST_ONLINE = 19;
    private static final int ID_GHOST_TYPING = 20;
    private static final int ID_GHOST = 21;
    private static final int ID_GHOST_OFFLINE = 22;
    private static final int ID_GHOST_READ_ON_ACTION = 23;
    private static final int ID_GHOST_DELAY = 24;
    private static final int ID_KEEP_MEDIA = 25;
    private static final int ID_READ_DATES = 26;
    private static final int ID_LAST_ONLINE = 27;
    private static final int ID_EXPORT = 28;
    private static final int ID_IMPORT = 29;
    private static final int ID_TRANSLUCENT = 30;
    private static final int ID_LOCAL_PREMIUM = 31;
    private static final int ID_OPEN_GHOST = 32;
    private static final int ID_OPEN_SPY = 33;
    private static final int ID_OPEN_LOOK = 34;
    private static final int ID_PLUS = 35;

    private static final int REQUEST_IMPORT = 4321;

    /** The choices of the trash mark color, 0 for the theme's own, as in AyuGram. */
    private static final int ID_HALO = 120, ID_HALO_COLOR = 121, ID_SKY = 122, ID_SKY_COLOR = 123, ID_ORIGINAL_LOOK = 124;
    private static final int[] HALO_COLORS = {0, 0xffffc94d, 0xffff5c5c, 0xffff6fb1, 0xffa878ff, 0xff5b8cff, 0xff35b8d6, 0xff3dbb6b};
    private static final int[] SKY_COLORS = {0, 0xffffb08a, 0xffe8694a, 0xffd983a6, 0xff8f7ad1, 0xff8cc4ea, 0xff7dbfa0, 0xff1a1430};
    private static final int[] MARK_COLORS = {0, 0xffff0000, 0xffe53935, 0xffd81b60, 0xffc026d3, 0xff9333ea, 0xff5b4bdb, 0xff2563eb};

    private static final int[] GHOST_PARTS = {ID_GHOST_READ, ID_GHOST_STORIES, ID_GHOST_ONLINE, ID_GHOST_TYPING, ID_GHOST_OFFLINE};

    private final int page;
    private boolean ghostExpanded = true;

    public NimboSettingsActivity() {
        this(PAGE_ROOT);
    }

    private NimboSettingsActivity(int page) {
        this.page = page;
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        fragmentView = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        return fragmentView;
    }

    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    protected CharSequence getTitle() {
        switch (page) {
            case PAGE_GHOST: return getString(R.string.NimboGhostHeader);
            case PAGE_SPY: return getString(R.string.NimboSpy);
            case PAGE_LOOK: return getString(R.string.NimboLook);
            default: return getString(R.string.AppName);
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (page == PAGE_GHOST) {
            fillGhost(items);
        } else if (page == PAGE_SPY) {
            fillSpy(items);
        } else if (page == PAGE_LOOK) {
            fillLook(items);
        } else {
            items.add(UItem.asHeader(getString(R.string.AppName)));
            items.add(UItem.asButton(ID_OPEN_GHOST, R.drawable.msg_stories_stealth, getString(R.string.NimboGhostHeader),
                getString(SharedSettings.nimboGhost.get() ? R.string.NimboOn : R.string.NimboOff)));
            items.add(UItem.asButton(ID_OPEN_SPY, R.drawable.msg_secret, getString(R.string.NimboSpy)));
            items.add(UItem.asButton(ID_FILTERS, R.drawable.msg_folders, getString(R.string.NimboFilters)));
            items.add(UItem.asButton(ID_OPEN_LOOK, R.drawable.msg_palette, getString(R.string.NimboLook)));
            items.add(UItem.asShadow(getString(R.string.NimboRootInfo)));
            items.add(UItem.asButton(ID_PLUS, R.drawable.msg_premium_prolfilestar, getString(R.string.NimboPlus), plusValue()));
            items.add(UItem.asShadow(getString(R.string.NimboPlusInfo)));
        }
    }

    private String plusValue() {
        final int until = NimboPlus.until(getUserConfig().getClientUserId());
        if (until == NimboPlus.FOREVER) return getString(R.string.NimboPlusForever);
        if (until == NimboPlus.NONE || !NimboPlus.isActive(currentAccount)) return getString(R.string.NimboPlusNone);
        return LocaleController.formatString(R.string.NimboPlusUntil, LocaleController.getInstance().getFormatterYear().format(until * 1000L));
    }

    private void fillGhost(ArrayList<UItem> items) {
        int on = 0;
        for (int id : GHOST_PARTS) {
            on += setting(id).get() ? 1 : 0;
        }
        items.add(UItem.asHeader(getString(R.string.NimboGhostHeader)));
        items.add(UItem.asExpandableSwitch(ID_GHOST, getString(R.string.NimboGhostHeader), on + "/" + GHOST_PARTS.length)
            .setChecked(SharedSettings.nimboGhost.get())
            .setCollapsed(!ghostExpanded)
            .setClickCallback(v -> toggle(ID_GHOST)));
        if (ghostExpanded) {
            items.add(round(ID_GHOST_READ, R.string.NimboGhostRead));
            items.add(round(ID_GHOST_STORIES, R.string.NimboGhostStories));
            items.add(round(ID_GHOST_ONLINE, R.string.NimboGhostOnline));
            items.add(round(ID_GHOST_TYPING, R.string.NimboGhostTyping));
            items.add(round(ID_GHOST_OFFLINE, R.string.NimboGhostOffline));
        }
        items.add(UItem.asShadow(getString(R.string.NimboGhostInfo)));
        items.add(check(ID_GHOST_READ_ON_ACTION, R.string.NimboGhostReadOnAction));
        items.add(UItem.asShadow(getString(R.string.NimboGhostReadOnActionInfo)));
        items.add(check(ID_GHOST_DELAY, R.string.NimboGhostDelay));
        items.add(UItem.asShadow(getString(R.string.NimboGhostDelayInfo)));
    }

    private void fillSpy(ArrayList<UItem> items) {
        items.add(UItem.asHeader(getString(R.string.NimboSpy)));
        items.add(check(ID_KEEP_DELETED, R.string.NimboKeepDeleted));
        items.add(check(ID_KEEP_EDITS, R.string.NimboKeepEdits));
        items.add(UItem.asShadow(getString(R.string.NimboKeepInfo)));

        items.add(check(ID_KEEP_MEDIA, R.string.NimboKeepMedia));
        items.add(UItem.asShadow(LocaleController.formatString(R.string.NimboKeepMediaInfo, AndroidUtilities.formatFileSize(folderSize(NimboHistory.mediaFolder())))));

        items.add(check(ID_READ_DATES, R.string.NimboReadDates));
        items.add(UItem.asShadow(getString(R.string.NimboReadDatesInfo)));

        items.add(check(ID_LAST_ONLINE, R.string.NimboLastOnline));
        items.add(UItem.asShadow(getString(R.string.NimboLastOnlineInfo)));

        items.add(UItem.asButton(ID_EXPORT, R.drawable.msg_unarchive, getString(R.string.NimboExport)));
        items.add(UItem.asButton(ID_IMPORT, R.drawable.msg_archive, getString(R.string.NimboImport)));
        items.add(UItem.asShadow(getString(R.string.NimboExportInfo)));

        items.add(UItem.asButton(ID_CLEAR_KEPT, R.drawable.msg_delete, getString(R.string.NimboKeepClear)).red());
        items.add(UItem.asShadow(getString(R.string.NimboKeepClearHint)));
    }

    private void fillLook(ArrayList<UItem> items) {
        items.add(UItem.asHeader(getString(R.string.NimboSkyHeader)));
        items.add(check(ID_HALO, R.string.NimboHalo));
        items.add(UItem.asCustom(new MarkColors(getContext(), SharedSettings.nimboHaloColor, HALO_COLORS)));
        items.add(UItem.asButton(ID_HALO_COLOR, R.drawable.msg_colors, getString(R.string.NimboHaloColor)));
        items.add(UItem.asShadow(getString(R.string.NimboHaloInfo)));
        items.add(check(ID_SKY, R.string.NimboSky));
        items.add(UItem.asCustom(new MarkColors(getContext(), SharedSettings.nimboSkyColor, SKY_COLORS)));
        items.add(UItem.asButton(ID_SKY_COLOR, R.drawable.msg_colors, getString(R.string.NimboSkyColor)));
        items.add(UItem.asShadow(getString(R.string.NimboSkyInfo)));
        items.add(UItem.asButton(ID_ORIGINAL_LOOK, R.drawable.msg_reset, getString(R.string.NimboOriginalLook)));
        items.add(UItem.asShadow(getString(R.string.NimboOriginalLookInfo)));

        items.add(UItem.asHeader(getString(R.string.NimboLook)));
        items.add(check(ID_TRANSLUCENT, R.string.NimboTranslucent));
        items.add(UItem.asCustom(new MarkColors(getContext(), SharedSettings.nimboDeletedColor, MARK_COLORS)));
        items.add(UItem.asShadow(getString(R.string.NimboMarkInfo)));

        items.add(UItem.asButton(ID_THEMES, R.drawable.msg_colors, getString(R.string.NimboThemes)));
        items.add(UItem.asButton(ID_COLORS, R.drawable.msg_edit, getString(R.string.NimboColors)));
        items.add(UItem.asButton(ID_BACKGROUND, R.drawable.msg_background, getString(R.string.ChatBackground)));
        items.add(UItem.asShadow(getString(R.string.NimboLookInfo)));

        items.add(UItem.asHeader(getString(R.string.NimboChatsHeader)));
        items.add(check(ID_CHAT_PREVIEW, R.string.NimboChatPreview));
        items.add(UItem.asShadow(getString(R.string.NimboChatsInfo)));

        items.add(UItem.asHeader(getString(R.string.NimboUseful)));
        items.add(check(ID_STAY_ONLINE, R.string.NimboBackground));
        if (SharedSettings.nimboBackground.get()) {
            items.add(UItem.asButton(ID_STAY_ONLINE_TEXT, R.drawable.msg_edit, getString(R.string.NimboBackgroundText)));
        }
        items.add(UItem.asShadow(getString(R.string.NimboBackgroundInfo)));

        items.add(check(ID_LOCAL_PREMIUM, R.string.NimboLocalPremium));
        items.add(UItem.asShadow(getString(R.string.NimboLocalPremiumInfo)));

        items.add(check(ID_ADS, R.string.NimboHideAds));
        items.add(UItem.asShadow(getString(R.string.NimboHideAdsInfo)));

        items.add(UItem.asHeader(getString(R.string.NimboHideHeader)));
        items.add(check(ID_PREMIUM, R.string.NimboHidePremium));
        items.add(check(ID_GIFTS, R.string.NimboHideGifts));
        items.add(check(ID_SIMILAR, R.string.NimboHideSimilar));
        items.add(UItem.asShadow(getString(R.string.NimboHideInfo)));

        items.add(check(ID_STORIES, R.string.NimboHideStories));
        items.add(UItem.asShadow(getString(R.string.NimboHideStoriesInfo)));

        items.add(check(ID_SETTINGS_ROWS, R.string.NimboHideSettingsRows));
        items.add(UItem.asShadow(getString(R.string.NimboHideSettingsRowsInfo)));
    }

    private static UItem check(int id, int text) {
        return UItem.asCheck(id, getString(text)).setChecked(setting(id).get());
    }

    private static UItem round(int id, int text) {
        return UItem.asRoundCheckbox(id, getString(text)).setChecked(setting(id).get()).setPad(1);
    }

    private static BooleanSetting setting(int id) {
        switch (id) {
            case ID_CHAT_PREVIEW: return SharedSettings.nimboChatPreview;
            case ID_GHOST: return SharedSettings.nimboGhost;
            case ID_GHOST_READ: return SharedSettings.nimboGhostRead;
            case ID_GHOST_STORIES: return SharedSettings.nimboGhostStories;
            case ID_GHOST_ONLINE: return SharedSettings.nimboGhostOnline;
            case ID_GHOST_TYPING: return SharedSettings.nimboGhostTyping;
            case ID_GHOST_OFFLINE: return SharedSettings.nimboGhostOffline;
            case ID_GHOST_READ_ON_ACTION: return SharedSettings.nimboGhostReadOnAction;
            case ID_GHOST_DELAY: return SharedSettings.nimboGhostDelay;
            case ID_KEEP_MEDIA: return SharedSettings.nimboKeepMedia;
            case ID_READ_DATES: return SharedSettings.nimboReadDates;
            case ID_LAST_ONLINE: return SharedSettings.nimboLastOnline;
            case ID_HALO: return SharedSettings.nimboHalo;
            case ID_SKY: return SharedSettings.nimboSky;
            case ID_TRANSLUCENT: return SharedSettings.nimboDeletedTranslucent;
            case ID_LOCAL_PREMIUM: return SharedSettings.nimboLocalPremium;
            case ID_PREMIUM: return SharedSettings.nimboHidePremium;
            case ID_GIFTS: return SharedSettings.nimboHideGifts;
            case ID_SIMILAR: return SharedSettings.nimboHideSimilar;
            case ID_STORIES: return SharedSettings.nimboHideStories;
            case ID_SETTINGS_ROWS: return SharedSettings.nimboHideSettingsRows;
            case ID_ADS: return SharedSettings.nimboHideAds;
            case ID_KEEP_DELETED: return SharedSettings.nimboKeepDeleted;
            case ID_STAY_ONLINE: return SharedSettings.nimboBackground;
            case ID_KEEP_EDITS: return SharedSettings.nimboKeepEdits;
            default: return null;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // The ghost state on the root list may have changed in a section or in the chat list menu.
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
        }
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_PLUS) {
            NimboPlus.check(currentAccount, true, () -> {
                if (listView != null) listView.adapter.update(true);
                BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, getString(R.string.NimboPlusChecked)).show();
            });
        } else if (item.id == ID_OPEN_GHOST) {
            presentFragment(new NimboSettingsActivity(PAGE_GHOST));
        } else if (item.id == ID_OPEN_SPY) {
            presentFragment(new NimboSettingsActivity(PAGE_SPY));
        } else if (item.id == ID_OPEN_LOOK) {
            presentFragment(new NimboSettingsActivity(PAGE_LOOK));
        } else if (item.id == ID_GHOST) {
            ghostExpanded = !ghostExpanded;
            listView.adapter.update(true);
        } else if (item.id == ID_HALO_COLOR) {
            ownColor(R.string.NimboHaloColor, SharedSettings.nimboHaloColor, 0xffff8a3d);
        } else if (item.id == ID_SKY_COLOR) {
            ownColor(R.string.NimboSkyColor, SharedSettings.nimboSkyColor, 0xffffb08a);
        } else if (item.id == ID_ORIGINAL_LOOK) {
            SharedSettings.nimboHalo.set(false);
            SharedSettings.nimboSky.set(false);
            SharedSettings.nimboHaloColor.set(0);
            SharedSettings.nimboSkyColor.set(0);
            listView.adapter.update(true);
        } else if (item.id == ID_THEMES) {
            presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_THEMES_BROWSER));
        } else if (item.id == ID_COLORS) {
            AlertsCreator.createThemeCreateDialog(this, 0, null, null);
        } else if (item.id == ID_BACKGROUND) {
            presentFragment(new WallpapersListActivity(WallpapersListActivity.TYPE_ALL));
        } else if (item.id == ID_STAY_ONLINE_TEXT) {
            editText(R.string.NimboBackgroundText, R.string.NimboBackgroundTextInfo, getString(R.string.NimboBackgroundOn), SharedSettings.nimboBackgroundText.get(), false, text -> {
                SharedSettings.nimboBackgroundText.set(text.trim().isEmpty() ? null : text.trim());
                ApplicationLoader.startPushService();
                return null;
            });
        } else if (item.id == ID_FILTERS) {
            editText(R.string.NimboFilters, R.string.NimboFiltersDialog, getString(R.string.NimboFiltersHint), SharedSettings.nimboFilters.get(), true, text -> {
                final String wrong = NimboFilter.save(text);
                return wrong == null ? null : LocaleController.formatString(R.string.NimboFiltersError, wrong);
            });
        } else if (item.id == ID_EXPORT) {
            exportHistory();
        } else if (item.id == ID_IMPORT) {
            final Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.addCategory(Intent.CATEGORY_OPENABLE);
            pick.setType("*/*");
            try {
                startActivityForResult(pick, REQUEST_IMPORT);
            } catch (Exception e) {
                FileLog.e(e);
            }
        } else if (item.id == ID_CLEAR_KEPT) {
            final AlertDialog dialog = new AlertDialog.Builder(getParentActivity(), resourceProvider)
                .setTitle(getString(R.string.NimboKeepClear))
                .setMessage(getString(R.string.NimboKeepClearInfo))
                .setNegativeButton(getString(R.string.Cancel), null)
                .setPositiveButton(getString(R.string.Delete), (d, which) -> {
                    for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; ++account) {
                        if (UserConfig.getInstance(account).isClientActivated()) {
                            NimboHistory.getInstance(account).clear();
                        }
                    }
                })
                .create();
            showDialog(dialog);
            dialog.redPositive();
        } else if (setting(item.id) != null) {
            toggle(item.id);
        }
    }

    private void toggle(int id) {
        setting(id).toggle();
        listView.adapter.update(true);
        if (id == ID_STAY_ONLINE) {
            ApplicationLoader.startPushService();
        }

        // The chat list stays alive under this screen: let it redraw what the setting changes.
        for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; ++account) {
            if (!UserConfig.getInstance(account).isClientActivated()) {
                continue;
            }
            if (id == ID_STAY_ONLINE) {
                final ConnectionsManager connections = ConnectionsManager.getInstance(account);
                connections.setPushConnectionEnabled(connections.isPushConnectionEnabled());
            }
            final NotificationCenter center = NotificationCenter.getInstance(account);
            if (id == ID_STORIES) {
                center.postNotificationName(NotificationCenter.storiesEnabledUpdate);
                center.postNotificationName(NotificationCenter.storiesUpdated);
            } else if (id == ID_PREMIUM || id == ID_GIFTS || id == ID_LOCAL_PREMIUM) {
                center.postNotificationName(NotificationCenter.premiumPromoUpdated);
            } else if (id == ID_TRANSLUCENT) {
                center.postNotificationName(NotificationCenter.nimboHistoryUpdated);
            }
        }
    }

    private void exportHistory() {
        final File folder = new File(NimboHistory.mediaFolder().getParentFile(), "Backups");
        folder.mkdirs();
        final File file = new File(folder, "NimboGram-" + new java.text.SimpleDateFormat("yyyy-MM-dd-HHmmss", java.util.Locale.US).format(new java.util.Date()) + ".db");
        NimboHistory.getInstance(currentAccount).exportTo(file, ok -> {
            final Activity activity = getParentActivity();
            if (activity == null) {
                return;
            }
            if (!ok) {
                BulletinFactory.of(this).createErrorBulletin(getString(R.string.NimboExportFailed)).show();
                return;
            }
            try {
                final Uri uri = FileProvider.getUriForFile(activity, ApplicationLoader.getApplicationId() + ".provider", file);
                final Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("application/octet-stream");
                share.putExtra(Intent.EXTRA_STREAM, uri);
                share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                activity.startActivity(Intent.createChooser(share, getString(R.string.NimboExport)));
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_IMPORT || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final Uri uri = data.getData();
        final File copy = new File(ApplicationLoader.applicationContext.getCacheDir(), "nimbo-import.db");
        // The picked file may be a content:// stream: copy it to a path SQLite can attach.
        try (InputStream in = ApplicationLoader.applicationContext.getContentResolver().openInputStream(uri)) {
            if (in == null || !AndroidUtilities.copyFile(in, copy)) {
                throw new IllegalStateException("nothing copied");
            }
        } catch (Exception e) {
            FileLog.e(e);
            BulletinFactory.of(this).createErrorBulletin(getString(R.string.NimboImportFailed)).show();
            return;
        }
        NimboHistory.getInstance(currentAccount).importFrom(copy, ok -> {
            copy.delete();
            if (ok) {
                BulletinFactory.of(this).createSimpleBulletin(R.raw.contact_check, getString(R.string.NimboImportDone)).show();
            } else {
                BulletinFactory.of(this).createErrorBulletin(getString(R.string.NimboImportFailed)).show();
            }
        });
    }

    private static long folderSize(File folder) {
        long size = 0;
        final File[] files = folder.listFiles();
        if (files != null) {
            for (File file : files) {
                size += file.isFile() ? file.length() : folderSize(file);
            }
        }
        return size;
    }

    private void ownColor(int title, IntSetting setting, int byDefault) {
        final int[] picked = {setting.get() != 0 ? setting.get() : byDefault};
        final ColorPicker picker = new ColorPicker(getContext(), false, (color, num, applyNow) -> {
            if (color != 0) {
                picked[0] = color | 0xff000000;
            }
        });
        picker.setType(-1, false, 1, 1, false, 0, false);
        picker.setColor(picked[0], 0);
        final FrameLayout box = new FrameLayout(getContext());
        box.addView(picker, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 300));
        showDialog(new AlertDialog.Builder(getContext(), getResourceProvider())
            .setTitle(getString(title))
            .setView(box)
            .setPositiveButton(getString(R.string.Save), (dialog, which) -> {
                setting.set(picked[0]);
                listView.adapter.update(true);
            })
            .setNegativeButton(getString(R.string.Cancel), null)
            .create());
    }

    /** A row of color circles; the chosen one has a ring. */
    private class MarkColors extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final IntSetting setting;
        private final int[] colors;

        MarkColors(Context context, IntSetting setting, int[] colors) {
            super(context);
            this.setting = setting;
            this.colors = colors;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(64), MeasureSpec.EXACTLY));
        }

        private float step() {
            return (getWidth() - AndroidUtilities.dp(32)) / (float) colors.length;
        }

        private int color(int index) {
            return colors[index] != 0 ? colors[index] : getThemedColor(Theme.key_windowBackgroundWhiteGrayText);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final float step = step(), radius = Math.min(step / 2 - AndroidUtilities.dp(4), AndroidUtilities.dp(18)), cy = getHeight() / 2f;
            for (int i = 0; i < colors.length; ++i) {
                final float cx = AndroidUtilities.dp(16) + step * (i + 0.5f);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(color(i));
                if (colors[i] == setting.get()) {
                    canvas.drawCircle(cx, cy, radius - AndroidUtilities.dp(5), paint);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(AndroidUtilities.dp(2));
                    canvas.drawCircle(cx, cy, radius - AndroidUtilities.dp(1), paint);
                } else {
                    canvas.drawCircle(cx, cy, radius, paint);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                final int index = (int) ((event.getX() - AndroidUtilities.dp(16)) / step());
                if (index >= 0 && index < colors.length) {
                    setting.set(colors[index]);
                    invalidate();
                    for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; ++account) {
                        if (UserConfig.getInstance(account).isClientActivated()) {
                            NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.nimboHistoryUpdated);
                        }
                    }
                }
            }
            return true;
        }
    }

    private interface SaveText {
        /** Returns what is wrong with the text, or null when it was saved. */
        String save(String text);
    }

    private void editText(int title, int info, String hint, String value, boolean multiline, SaveText save) {
        final Context context = getParentActivity();
        final EditTextBoldCursor field = new EditTextBoldCursor(context);
        field.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        field.setTextColor(getThemedColor(Theme.key_dialogTextBlack));
        field.setHintTextColor(getThemedColor(Theme.key_windowBackgroundWhiteHintText));
        field.setCursorColor(getThemedColor(Theme.key_windowBackgroundWhiteInputFieldActivated));
        field.setLineColors(getThemedColor(Theme.key_windowBackgroundWhiteInputField), getThemedColor(Theme.key_windowBackgroundWhiteInputFieldActivated), getThemedColor(Theme.key_text_RedRegular));
        field.setHint(hint);
        if (multiline) {
            field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            field.setMaxLines(6);
        } else {
            field.setSingleLine(true);
            field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(100)});
        }
        field.setBackgroundDrawable(null);
        field.setPadding(0, 0, 0, AndroidUtilities.dp(multiline ? 8 : 0));
        field.setText(value);
        field.setSelection(field.length());

        final FrameLayout container = new FrameLayout(context);
        container.addView(field, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, multiline ? LayoutHelper.WRAP_CONTENT : 36, Gravity.TOP, 24, 8, 24, 8));
        final AlertDialog dialog = new AlertDialog.Builder(context, resourceProvider)
            .setTitle(getString(title))
            .setMessage(getString(info))
            .setView(container)
            .setNegativeButton(getString(R.string.Cancel), null)
            .setPositiveButton(getString(R.string.Save), (d, which) -> {
                final String error = save.save(field.getText().toString());
                if (error != null) {
                    new AlertDialog.Builder(context, resourceProvider)
                        .setTitle(getString(title))
                        .setMessage(error)
                        .setPositiveButton(getString(R.string.OK), (d2, which2) -> editText(title, info, hint, field.getText().toString(), multiline, save))
                        .show();
                }
            })
            .create();
        dialog.setOnShowListener(d -> {
            field.requestFocus();
            AndroidUtilities.showKeyboard(field);
        });
        showDialog(dialog);
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
