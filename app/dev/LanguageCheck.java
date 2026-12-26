package io.github.seandettmann.schoolbag.core;

/**
 * T172: which language the app shows and which words the mod gets: every code, an unknown one, none, a change
 * between runs, and that Japanese, Korean and Chinese send English words while the app keeps its own.
 *
 *   java -cp <classes> io.github.seandettmann.schoolbag.core.LanguageCheck
 */
public final class LanguageCheck {
    static int failures = 0;

    static void is(String what, Object got, Object want) {
        if (want.equals(got)) return;
        failures++;
        System.out.println("FAIL " + what + ": " + got + " (wanted " + want + ")");
    }

    static Json.J state(String game) throws Exception {
        return Json.parse(game == null ? "{\"inRun\":false}" : "{\"inRun\":true,\"options\":{\"language\":\"" + game + "\"}}");
    }

    /** The app's and the mod's language, "app/mod", for a game code on a Thor language. */
    static String pick(String thor, String game) throws Exception {
        Language l = new Language(thor);
        l.read(state(game));
        return l.app() + "/" + l.mod();
    }

    public static void main(String[] a) throws Exception {
        String[][] codes = {{"es", "es/es"}, {"de", "de/de"}, {"fr", "fr/fr"}, {"ru", "ru/ru"},
                {"ja", "ja/en"}, {"ko", "ko/en"}, {"zh", "zh/en"}, {"jp", "ja/en"}, {"kr", "ko/en"}};
        for (String[] c : codes) is("game " + c[0] + " on an English Thor", pick("en", c[0]), c[1]);
        // English, unknown and none: the Thor's
        for (String game : new String[]{"en", "xx", null}) {
            is("game " + game + " on a German Thor", pick("de", game), "de/de");
            is("game " + game + " on a Japanese Thor", pick("ja", game), "ja/en");
            is("game " + game + " on a Thor the app hasn't got", pick("it", game), "en/en");
        }
        is("a game language beats the Thor's", pick("es", "fr"), "fr/fr");

        // what's sent: the first time, when the mod has none, and whenever it differs from the last
        Language l = new Language("en");
        is("the first connection sends", l.due(false), true);
        l.sent(l.mod());
        is("then not again", l.due(false), false);
        is("a mod with none gets them", l.due(true), true);
        l.read(state("en"));
        l.read(state(null));
        l.read(state("ru"));   // changed between runs, without restarting the app
        is("a change between runs", l.app(), "ru");
        is("...is sent", l.due(false), true);
        l.sent(l.mod());
        l.read(state(null));
        is("a state without the language keeps it", l.app(), "ru");
        l.read(state("ko"));
        is("Korean after Russian: the app's own", l.app(), "ko");
        is("...English to the mod", l.mod(), "en");
        is("...and sent, to overwrite the Russian", l.due(false), true);
        l.sent(l.mod());
        l.read(state("ja"));
        is("Japanese after Korean: the same words, not sent again", l.due(false), false);
        l.read(state("en"));
        is("English again: nothing new to send", l.due(false), false);

        System.out.println(failures == 0 ? "LanguageCheck ok" : failures + " failures");
        if (failures > 0) System.exit(1);
    }
}
