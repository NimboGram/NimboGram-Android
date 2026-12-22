package org.telegram.messenger;

import android.text.TextUtils;

import org.telegram.utils.settings.SharedSettings;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Hides incoming messages whose text matches the user's rules: one rule per line, a line like /this/ is a regular expression. */
public final class NimboFilter {

    private static volatile List<Pattern> rules;

    private NimboFilter() {
    }

    public static boolean isActive() {
        return !rules().isEmpty();
    }

    /** Saves the rules. Returns the first line that is not a valid regular expression, or null when all were saved. */
    public static String save(String text) {
        for (String line : text.split("\n")) {
            try {
                compile(line);
            } catch (PatternSyntaxException e) {
                return line.trim();
            }
        }
        SharedSettings.nimboFilters.set(TextUtils.isEmpty(text.trim()) ? null : text.trim());
        rules = null;
        return null;
    }

    public static boolean hides(MessageObject message) {
        if (message == null || message.messageOwner == null || message.contentType != 0 || message.isOutOwner()) {
            return false;
        }
        final List<Pattern> rules = rules();
        if (rules.isEmpty()) {
            return false;
        }
        if (message.nimboFilterRules != rules) {
            message.nimboFiltered = matches(rules, message.messageOwner.message);
            message.nimboFilterRules = rules;
        }
        return message.nimboFiltered;
    }

    // shortcut: a very heavy regular expression can slow a chat down, add a time limit if users report it
    private static boolean matches(List<Pattern> rules, String text) {
        if (TextUtils.isEmpty(text)) {
            return false;
        }
        for (Pattern rule : rules) {
            try {
                if (rule.matcher(text).find()) {
                    return true;
                }
            } catch (StackOverflowError e) {
                FileLog.e(e);
            }
        }
        return false;
    }

    private static List<Pattern> rules() {
        List<Pattern> result = rules;
        if (result == null) {
            result = new ArrayList<>();
            final String text = SharedSettings.nimboFilters.get();
            if (text != null) {
                for (String line : text.split("\n")) {
                    try {
                        final Pattern rule = compile(line);
                        if (rule != null) {
                            result.add(rule);
                        }
                    } catch (PatternSyntaxException e) {
                        FileLog.e(e);
                    }
                }
            }
            rules = result;
        }
        return result;
    }

    private static Pattern compile(String line) {
        line = line.trim();
        if (line.isEmpty()) {
            return null;
        }
        final boolean regex = line.length() > 2 && line.startsWith("/") && line.endsWith("/");
        return Pattern.compile(regex ? line.substring(1, line.length() - 1) : Pattern.quote(line), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }
}
