public class TerminalGorunumu {
    private static final boolean RENK = System.console() != null
        && System.getenv("NO_COLOR") == null
        && !"dumb".equals(System.getenv("TERM"));
    private static final String SIFIRLA = "\u001b[0m";
    private static final String MAVI = "\u001b[38;2;90;218;201m";
    private static final String YESIL = "\u001b[38;2;91;210;157m";
    private static final String SARI = "\u001b[38;2;255;180;110m";
    private static final String GRI = "\u001b[38;2;148;163;184m";
    private static final String BEYAZ = "\u001b[1;38;2;237;243;255m";

    public static void temizle() {
        if (RENK) System.out.print("\u001b[2J\u001b[H");
    }

    public static void anaBaslik(String altBaslik) {
        String sol = "  TK  KARGO";
        String sag = SunumSaati.aktif() ? "SUNUM  ·  " + SunumSaati.tarih() + "  " : "KARGO TAKİP SİSTEMİ  ";
        String bosluk = " ".repeat(70 - sol.length() - sag.length());
        System.out.println(renk("╭──────────────────────────────────────────────────────────────────────╮", MAVI));
        System.out.println(renk("│", MAVI) + renk(sol, BEYAZ)
            + bosluk + renk(sag, GRI)
            + renk("│", MAVI));
        System.out.println(renk("╰──────────────────────────────────────────────────────────────────────╯", MAVI));
        System.out.println("  " + renk(altBaslik, GRI) + "\n");
    }

    public static void bolum(String baslik) {
        System.out.println("\n" + renk("  ── " + baslik + " ", BEYAZ)
            + renk("─".repeat(Math.max(0, 64 - baslik.length())), GRI) + "\n");
    }

    public static void secenek(String numara, String baslik, String aciklama) {
        System.out.println("    " + renk(String.format("%2s", numara), MAVI)
            + "   " + renk(String.format("%-27s", baslik), BEYAZ) + renk(aciklama, GRI));
    }

    public static void basari(String mesaj) {
        System.out.println("\n  " + renk("✓  " + mesaj, YESIL));
    }

    public static void uyari(String mesaj) {
        System.out.println("\n  " + renk("!  " + mesaj, SARI));
    }

    public static String mavi(String metin) { return renk(metin, MAVI); }
    public static String yesil(String metin) { return renk(metin, YESIL); }
    public static String soluk(String metin) { return renk(metin, GRI); }
    public static boolean etkilesimli() { return System.console() != null; }

    private static String renk(String metin, String kod) {
        return RENK ? kod + metin + SIFIRLA : metin;
    }
}
