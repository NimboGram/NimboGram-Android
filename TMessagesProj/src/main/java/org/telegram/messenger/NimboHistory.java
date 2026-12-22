package org.telegram.messenger;

import android.text.TextUtils;
import android.util.Pair;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.SQLite.SQLiteDatabase;
import org.telegram.SQLite.SQLiteException;
import org.telegram.SQLite.SQLitePreparedStatement;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;
import org.telegram.utils.settings.SharedSettings;

import org.telegram.messenger.support.LongSparseIntArray;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Messages deleted by someone else and earlier texts of edited ones. Everything stays in the local database:
 * a kept message is left in messages_v2 and only marked in nimbo_deleted.
 */
public class NimboHistory {
    /** For the queries that reset a chat's cache: what must survive them. */
    static final String SURVIVES_RESET = " AND mid NOT IN (SELECT mid FROM nimbo_deleted WHERE uid = %1$d UNION SELECT mid FROM nimbo_edits WHERE uid = %1$d)";

    private static final NimboHistory[] instances = new NimboHistory[UserConfig.MAX_ACCOUNT_COUNT];

    private final int account;
    private final Map<Long, Set<Integer>> deleted = new ConcurrentHashMap<>();
    private final Map<Long, Set<Integer>> edited = new ConcurrentHashMap<>();

    public static synchronized NimboHistory getInstance(int account) {
        if (instances[account] == null) {
            instances[account] = new NimboHistory(account);
        }
        return instances[account];
    }

    private NimboHistory(int account) {
        this.account = account;
    }

    void open(SQLiteDatabase database) throws SQLiteException {
        database.executeFast("CREATE TABLE IF NOT EXISTS nimbo_deleted(uid INTEGER, mid INTEGER, date INTEGER, PRIMARY KEY(uid, mid))").stepThis().dispose();
        database.executeFast("CREATE TABLE IF NOT EXISTS nimbo_edits(uid INTEGER, mid INTEGER, date INTEGER, text TEXT)").stepThis().dispose();
        database.executeFast("CREATE INDEX IF NOT EXISTS nimbo_edits_idx ON nimbo_edits(uid, mid)").stepThis().dispose();
        database.executeFast("CREATE TABLE IF NOT EXISTS nimbo_read(uid INTEGER, max_id INTEGER, date INTEGER, PRIMARY KEY(uid, max_id))").stepThis().dispose();
        // Whatever path removes a message for good (the user, a deleted chat) removes its history too. REPLACE does not fire it.
        database.executeFast("CREATE TRIGGER IF NOT EXISTS nimbo_message_removed AFTER DELETE ON messages_v2 BEGIN "
            + "DELETE FROM nimbo_deleted WHERE uid = OLD.uid AND mid = OLD.mid; "
            + "DELETE FROM nimbo_edits WHERE uid = OLD.uid AND mid = OLD.mid; END").stepThis().dispose();
        load(database, "nimbo_deleted", deleted);
        load(database, "nimbo_edits", edited);
    }

    private static void load(SQLiteDatabase database, String table, Map<Long, Set<Integer>> to) throws SQLiteException {
        to.clear();
        final SQLiteCursor cursor = database.queryFinalized("SELECT DISTINCT uid, mid FROM " + table);
        try {
            while (cursor.next()) {
                add(to, cursor.longValue(0), cursor.intValue(1));
            }
        } finally {
            cursor.dispose();
        }
    }

    private static void add(Map<Long, Set<Integer>> to, long dialogId, int id) {
        Set<Integer> ids = to.get(dialogId);
        if (ids == null) {
            to.put(dialogId, ids = ConcurrentHashMap.newKeySet());
        }
        ids.add(id);
    }

    private static boolean has(Map<Long, Set<Integer>> in, MessageObject message) {
        final Set<Integer> ids = message == null ? null : in.get(message.getDialogId());
        return ids != null && ids.contains(message.getId());
    }

    public boolean isDeleted(MessageObject message) {
        return has(deleted, message);
    }

    public boolean hasEdits(MessageObject message) {
        return has(edited, message);
    }

    /** Secret chats, self-destructing and auto-deleting messages go away as their sender chose. */
    private boolean canKeep(long dialogId, TLRPC.Message message) {
        return !DialogObject.isEncryptedDialog(dialogId)
            && dialogId != UserConfig.getInstance(account).getClientUserId()
            && !(message instanceof TLRPC.TL_messageEmpty)
            && (message.action == null || message.action instanceof TLRPC.TL_messageActionEmpty)
            && message.ttl == 0 && message.ttl_period == 0
            && (message.media == null || message.media.ttl_seconds == 0);
    }

    /** Storage queue only. Marks the messages that stay and returns the ids to delete as usual. */
    ArrayList<Integer> keepDeleted(SQLiteDatabase database, long dialogId, ArrayList<Integer> ids) {
        final ArrayList<Integer> rest = new ArrayList<>(ids);
        final ArrayList<Pair<Long, Integer>> kept = new ArrayList<>();
        final ArrayList<TLRPC.Message> withMedia = new ArrayList<>();
        SQLiteCursor cursor = null;
        SQLitePreparedStatement state = null;
        try {
            cursor = database.queryFinalized(String.format(Locale.US, "SELECT uid, mid, data FROM messages_v2 WHERE mid IN(%s) AND %s",
                TextUtils.join(",", ids), dialogId != 0 ? "uid = " + dialogId : "is_channel = 0"));
            while (cursor.next()) {
                final NativeByteBuffer data = cursor.byteBufferValue(2);
                if (data == null) {
                    continue;
                }
                final TLRPC.Message message = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
                data.reuse();
                if (message != null && canKeep(cursor.longValue(0), message)) {
                    kept.add(new Pair<>(cursor.longValue(0), cursor.intValue(1)));
                    if (message.media != null) {
                        withMedia.add(message);
                    }
                }
            }
            cursor.dispose();
            cursor = null;

            state = database.executeFast("REPLACE INTO nimbo_deleted VALUES(?, ?, ?)");
            for (Pair<Long, Integer> key : kept) {
                state.requery();
                state.bindLong(1, key.first);
                state.bindInteger(2, key.second);
                state.bindInteger(3, (int) (System.currentTimeMillis() / 1000));
                state.step();
                add(deleted, key.first, key.second);
                rest.remove(key.second);
            }
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            if (cursor != null) {
                cursor.dispose();
            }
            if (state != null) {
                state.dispose();
            }
        }
        if (rest.size() != ids.size()) {
            notifyChanged();
        }
        if (SharedSettings.nimboKeepMedia.get() && !withMedia.isEmpty()) {
            Utilities.globalQueue.postRunnable(() -> saveMedia(withMedia));
        }
        return rest;
    }

    /** Where the files of kept messages are copied. It survives clearing the cache, not removing the app. */
    public static File mediaFolder() {
        final File root = ApplicationLoader.applicationContext.getExternalFilesDir(null);
        return new File(root != null ? root : ApplicationLoader.applicationContext.getFilesDir(), "Saved Attachments");
    }

    /**
     * shortcut: copies only files that were already downloaded, and the chat still shows the cached file,
     * so after clearing the cache the copy is in the folder only; download and point the chat at it if users ask.
     */
    private void saveMedia(ArrayList<TLRPC.Message> messages) {
        final File folder = mediaFolder();
        if (!folder.isDirectory() && !folder.mkdirs()) {
            return;
        }
        final FileLoader loader = FileLoader.getInstance(account);
        for (TLRPC.Message message : messages) {
            File file = loader.getPathToMessage(message);
            if (!file.exists()) {
                file = loader.getPathToMessage(message, true, true);
            }
            if (file.isFile()) {
                AndroidUtilities.copyFileSafe(file, new File(folder, MessageObject.getDialogId(message) + "_" + message.id + "_" + file.getName()));
            }
        }
    }

    /** Remembers when our messages were read: max ids by chat, from the updates. */
    void saveReads(LongSparseIntArray outbox) {
        if (outbox == null || !SharedSettings.nimboReadDates.get()) {
            return;
        }
        final int now = ConnectionsManager.getInstance(account).getCurrentTime();
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            SQLitePreparedStatement state = null;
            try {
                state = storage.getDatabase().executeFast("INSERT OR IGNORE INTO nimbo_read VALUES(?, ?, ?)");
                for (int i = 0; i < outbox.size(); ++i) {
                    state.requery();
                    state.bindLong(1, outbox.keyAt(i));
                    state.bindInteger(2, outbox.valueAt(i));
                    state.bindInteger(3, now);
                    state.step();
                }
            } catch (Exception e) {
                FileLog.e(e);
            } finally {
                if (state != null) {
                    state.dispose();
                }
            }
        });
    }

    /** When we first learned that this message of ours was read, 0 if we never did. */
    public void loadReadDate(MessageObject message, Utilities.Callback<Integer> done) {
        final long dialogId = message.getDialogId();
        final int id = message.getId();
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            int date = 0;
            SQLiteCursor cursor = null;
            try {
                cursor = storage.getDatabase().queryFinalized("SELECT MIN(date) FROM nimbo_read WHERE uid = " + dialogId + " AND max_id >= " + id);
                if (cursor.next()) {
                    date = cursor.intValue(0);
                }
            } catch (Exception e) {
                FileLog.e(e);
            } finally {
                if (cursor != null) {
                    cursor.dispose();
                }
            }
            final int result = date;
            AndroidUtilities.runOnUIThread(() -> done.run(result));
        });
    }

    /** Storage queue only. */
    void saveEdit(SQLiteDatabase database, TLRPC.Message before, TLRPC.Message after) {
        final long dialogId = MessageObject.getDialogId(after);
        if (!SharedSettings.nimboKeepEdits.get() || TextUtils.isEmpty(before.message) || before.message.equals(after.message) || !canKeep(dialogId, before)) {
            return;
        }
        SQLitePreparedStatement state = null;
        try {
            state = database.executeFast("INSERT INTO nimbo_edits VALUES(?, ?, ?, ?)");
            state.requery();
            state.bindLong(1, dialogId);
            state.bindInteger(2, after.id);
            state.bindInteger(3, before.edit_date != 0 ? before.edit_date : before.date);
            state.bindString(4, before.message);
            state.step();
            add(edited, dialogId, after.id);
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            if (state != null) {
                state.dispose();
            }
        }
    }

    /** Earlier texts with their dates, oldest first. */
    public void loadEdits(MessageObject message, Utilities.Callback<ArrayList<Pair<Integer, String>>> done) {
        final long dialogId = message.getDialogId();
        final int id = message.getId();
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            final ArrayList<Pair<Integer, String>> result = new ArrayList<>();
            SQLiteCursor cursor = null;
            try {
                cursor = storage.getDatabase().queryFinalized("SELECT date, text FROM nimbo_edits WHERE uid = " + dialogId + " AND mid = " + id + " ORDER BY rowid");
                while (cursor.next()) {
                    result.add(new Pair<>(cursor.intValue(0), cursor.stringValue(1)));
                }
            } catch (Exception e) {
                FileLog.e(e);
            } finally {
                if (cursor != null) {
                    cursor.dispose();
                }
            }
            AndroidUtilities.runOnUIThread(() -> done.run(result));
        });
    }

    /**
     * History that came from the server has no kept messages: put them back in their places.
     * shortcut: main history only, a forum topic shows them after it is opened from the cache; extend if topics need it.
     */
    void addDeletedTo(ArrayList<TLRPC.Message> messages, long dialogId, int loadType, int maxId, int lastMessageId) {
        final Set<Integer> ids = deleted.get(dialogId);
        if (ids == null || ids.isEmpty() || messages.isEmpty()) {
            return;
        }
        int from = Integer.MAX_VALUE, to = 0;
        for (TLRPC.Message message : messages) {
            from = Math.min(from, message.id);
            to = Math.max(to, message.id);
        }
        if (loadType == MessagesController.LOAD_FORWARD) {
            from = Math.min(from, maxId);
        } else if (loadType == MessagesController.LOAD_BACKWARD && maxId > 0) {
            to = maxId;
        }
        if (maxId == 0 || to >= lastMessageId && loadType != MessagesController.LOAD_BACKWARD) {
            to = Integer.MAX_VALUE;
        }
        boolean added = false;
        for (int id : ids) {
            if (id > from && id < to) {
                final TLRPC.Message message = MessagesStorage.getInstance(account).getMessage(dialogId, id);
                if (message != null) {
                    messages.add(message);
                    added = true;
                }
            }
        }
        if (added) {
            Collections.sort(messages, (a, b) -> Integer.compare(b.id, a.id));
        }
    }

    /** Removes everything that was kept for this account. */
    public void clear() {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            final HashMap<Long, ArrayList<Integer>> chats = new HashMap<>();
            final HashMap<Long, ArrayList<Integer>> channels = new HashMap<>();
            SQLiteCursor cursor = null;
            try {
                cursor = storage.getDatabase().queryFinalized("SELECT d.uid, d.mid, m.is_channel FROM nimbo_deleted AS d INNER JOIN messages_v2 AS m ON m.mid = d.mid AND m.uid = d.uid");
                while (cursor.next()) {
                    final HashMap<Long, ArrayList<Integer>> to = cursor.intValue(2) != 0 ? channels : chats;
                    ArrayList<Integer> ids = to.get(cursor.longValue(0));
                    if (ids == null) {
                        to.put(cursor.longValue(0), ids = new ArrayList<>());
                    }
                    ids.add(cursor.intValue(1));
                }
                cursor.dispose();
                cursor = null;
                storage.getDatabase().executeFast("DELETE FROM nimbo_edits").stepThis().dispose();
                storage.getDatabase().executeFast("DELETE FROM nimbo_read").stepThis().dispose();
                storage.getDatabase().executeFast("DELETE FROM nimbo_deleted").stepThis().dispose();
                edited.clear();
                deleted.clear();
            } catch (Exception e) {
                FileLog.e(e);
            } finally {
                if (cursor != null) {
                    cursor.dispose();
                }
            }
            final MessagesController controller = MessagesController.getInstance(account);
            for (Map.Entry<Long, ArrayList<Integer>> chat : chats.entrySet()) {
                controller.deleteMessagesNow(chat.getKey(), chat.getValue(), 0);
            }
            for (Map.Entry<Long, ArrayList<Integer>> channel : channels.entrySet()) {
                controller.deleteMessagesNow(channel.getKey(), channel.getValue(), -channel.getKey());
            }
            notifyChanged();
        });
    }

    private static final String[] TABLES = {"nimbo_deleted", "nimbo_edits", "nimbo_read"};

    /** Writes everything kept for this account, with the kept messages themselves, into a separate database file. */
    public void exportTo(File file, Utilities.Callback<Boolean> done) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            boolean ok = false;
            final SQLiteDatabase database = storage.getDatabase();
            try {
                file.delete();
                database.executeFast("ATTACH DATABASE '" + file.getAbsolutePath().replace("'", "''") + "' AS nimbo_out").stepThis().dispose();
                try {
                    for (String table : TABLES) {
                        database.executeFast("CREATE TABLE nimbo_out." + table + " AS SELECT * FROM " + table).stepThis().dispose();
                    }
                    database.executeFast("CREATE TABLE nimbo_out.messages AS SELECT m.* FROM messages_v2 AS m INNER JOIN nimbo_deleted AS d ON m.uid = d.uid AND m.mid = d.mid").stepThis().dispose();
                    ok = true;
                } finally {
                    database.executeFast("DETACH DATABASE nimbo_out").stepThis().dispose();
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
            final boolean result = ok;
            AndroidUtilities.runOnUIThread(() -> done.run(result));
        });
    }

    /** Adds what an exported file holds; what is here already stays. */
    public void importFrom(File file, Utilities.Callback<Boolean> done) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            boolean ok = false;
            final SQLiteDatabase database = storage.getDatabase();
            try {
                database.executeFast("ATTACH DATABASE '" + file.getAbsolutePath().replace("'", "''") + "' AS nimbo_in").stepThis().dispose();
                try {
                    database.beginTransaction();
                    try {
                        // Messages first: the trigger on messages_v2 must not see them as removed.
                        database.executeFast("INSERT OR IGNORE INTO messages_v2 SELECT * FROM nimbo_in.messages").stepThis().dispose();
                        for (String table : TABLES) {
                            database.executeFast("INSERT OR IGNORE INTO " + table + " SELECT * FROM nimbo_in." + table).stepThis().dispose();
                        }
                        database.commitTransaction();
                        ok = true;
                    } catch (Exception e) {
                        database.commitTransaction();
                        throw e;
                    }
                } finally {
                    database.executeFast("DETACH DATABASE nimbo_in").stepThis().dispose();
                }
                load(database, "nimbo_deleted", deleted);
                load(database, "nimbo_edits", edited);
            } catch (Exception e) {
                FileLog.e(e);
            }
            if (ok) {
                notifyChanged();
            }
            final boolean result = ok;
            AndroidUtilities.runOnUIThread(() -> done.run(result));
        });
    }

    private void notifyChanged() {
        AndroidUtilities.runOnUIThread(() -> NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.nimboHistoryUpdated));
    }
}
