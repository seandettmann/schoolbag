package io.github.seandettmann.schoolbag.core;

/**
 * Which language the app shows, and which words the mod gets (T172; there is no setting). The app follows the
 * game's (the state's options.language) when it is one the app has and isn't English, otherwise the Thor's. The
 * mod gets the same words, except for Japanese, Korean and Chinese, whose characters the banner fonts lack: it
 * gets the English ones. Read on the poller's thread and the main one.
 */
public final class Language {
    private final String thor;
    private volatile String game = "";   // the last the game reported; "" before any
    private volatile String sent = "";   // the words last sent to the mod; "" before any

    public Language(String thorLanguage) {
        String t = code(thorLanguage);
        thor = t == null ? "en" : t;
    }

    /** A language code as the app names it, or null for one it hasn't got. */
    static String code(String c) {
        if (c == null) return null;
        switch (c) {
            case "en": case "es": case "de": case "fr": case "ru": case "ja": case "ko": case "zh": return c;
            case "jp": return "ja";
            case "kr": return "ko";
            default: return null;
        }
    }

    /** Takes the game's language from a state; one without it (between runs, an older mod) keeps the last. */
    public void read(Json.J state) {
        String l = state.get("options").get("language").str("");
        if (!l.isEmpty()) game = l;
    }

    /** The app's own language. */
    public String app() {
        String g = code(game);
        return g == null || g.equals("en") ? thor : g;
    }

    /** The language of the words the mod should have. */
    public String mod() {
        String a = app();
        return a.equals("ja") || a.equals("ko") || a.equals("zh") ? "en" : a;
    }

    /** Whether to send the words: the mod has none, or they aren't what was last sent. */
    public boolean due(boolean modHasNone) {
        return modHasNone || !mod().equals(sent);
    }

    /** The words in this language reached the mod. */
    public void sent(String code) {
        sent = code;
    }
}
