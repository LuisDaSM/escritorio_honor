package cr.luis.escritorio;

/** Elige el tamaño de ventana según el tipo de app. Sin dependencias de Android. */
final class Tamano {
    static final int AUTO = 0, COMPACTA = 1, VERTICAL = 2, MEDIANA = 3, AMPLIA = 4;
    static final String[] NOMBRES = { "Automático", "Compacta", "Vertical", "Mediana", "Amplia" };

    private static final String[] MEDIANAS = { "com.google.android.apps.youtube.music", "com.google.android.gm",
            "com.android.settings", "com.google.android.calendar", "com.hihonor.calendar" };
    private static final String[] COMPACTAS = { "calculator", "calculadora", "deskclock", "soundrecorder",
            "recorder", "flashlight", "compass" };
    private static final String[] VERTICALES = { "com.whatsapp", "org.telegram", "org.thoughtcrime.securesms",
            "com.facebook.orca", "com.instagram", "com.anthropic.claude", "com.openai.chatgpt",
            "com.google.android.apps.bard", "ai.perplexity", "com.microsoft.copilot", "com.deepseek",
            "com.zhiliaoapp.musically", "com.ss.android.ugc", "com.snapchat", "com.twitter.android",
            "com.google.android.apps.messaging", "com.google.android.apps.translate", "com.spotify.music" };
    private static final String[] VERTICALES_PALABRA = { "contacts", "dialer", "weather", ".mms" };
    private static final String[] AMPLIAS = { "com.android.chrome", "org.mozilla", "com.microsoft.emmx", "com.brave",
            "com.opera", "com.google.android.apps.docs", "com.microsoft.office", "cn.wps",
            "com.google.android.youtube", "com.netflix", "com.disney", "com.amazon.avod", "com.adobe.reader",
            "notion.id", "md.obsidian", "us.zoom", "com.microsoft.teams", "com.google.android.apps.tachyon",
            "com.google.android.apps.meetings", "com.google.android.apps.classroom", "com.moodle",
            "com.discord", "com.canva", "com.figma", "com.google.android.apps.photos", "com.hihonor.photos" };
    private static final String[] AMPLIAS_PALABRA = { "browser", "uned", "office", "pdf", "gallery" };

    private static boolean starts(String s, String[] l) { for (String x : l) if (s.startsWith(x)) return true; return false; }
    private static boolean has(String s, String[] l) { for (String x : l) if (s.contains(x)) return true; return false; }

    /** orientation: ActivityInfo.screenOrientation. category: ApplicationInfo.category (-1 si no se sabe). */
    static int detect(String pkg, String label, int orientation, int category) {
        String p = pkg.toLowerCase(java.util.Locale.ROOT), all = p + " " + label.toLowerCase(java.util.Locale.ROOT);
        if (starts(p, MEDIANAS)) return MEDIANA;
        if (has(all, COMPACTAS) || p.endsWith(".clock")) return COMPACTA;
        if (starts(p, VERTICALES)) return VERTICAL;
        if (starts(p, AMPLIAS)) return AMPLIA;
        if (has(p, VERTICALES_PALABRA)) return VERTICAL;
        if (has(all, AMPLIAS_PALABRA)) return AMPLIA;
        if (orientation == 1 || orientation == 7 || orientation == 9 || orientation == 12) return VERTICAL;
        if (category == 4) return VERTICAL;                     // social
        if (category == 0 || category == 2) return AMPLIA;      // juegos y video
        return MEDIANA;
    }

    /** Devuelve ancho y alto en píxeles. */
    static int[] size(int kind, int sw, int sh, float density) {
        int w, h;
        if (kind == COMPACTA) { w = Math.round(340 * density); h = Math.round(540 * density); }
        else if (kind == VERTICAL) { h = sh * 80 / 100; w = Math.max(Math.round(360 * density), h * 66 / 100); }
        else if (kind == AMPLIA) { w = sw * 80 / 100; h = sh * 80 / 100; }
        else { w = sw * 64 / 100; h = sh * 70 / 100; }
        return new int[] { Math.min(w, sw * 94 / 100), Math.min(h, sh * 82 / 100) };
    }
}
