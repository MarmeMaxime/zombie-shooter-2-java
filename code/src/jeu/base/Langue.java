package jeu.base;

import java.util.*;
import java.util.function.Predicate;

/** Une langue du jeu. Tout le jeu est écrit en français ; Dessin passe chaque texte par ici juste avant de l'écrire. */
public abstract class Langue {
    public static final List<Langue> TOUTES = List.of(
        new Langue("fr", "Français") { @Override String dire(String t) { return t; } },
        new Dictionnaire("en", "English", 0), new Dictionnaire("es", "Español", 1),
        // Un long râle : « grrrrr »
        new Cris("zombie", "Zombie 🧟", null, "grr arrgh brains uuh rhaa mmh gnn hrr blarg aah grou urgh braa heuu") {
            @Override String etirer(String cri, int n) { return (cri + cri.substring(cri.length() - 1).repeat(n)).substring(0, n); }
        },
        // Un jappement : « yiiip », et deux pour un mot long : « yip-yiiip »
        new Cris("renard", "Renard 🦊", "lassie", "yip yap kon wif kyu glap ouap nyip kekk snif kyah raow awou miw") {
            @Override String etirer(String cri, int n) {
                String debut = n > 6 ? cri + "-" : "";
                int plus = Math.max(1, n - debut.length() - cri.length() + 1);
                return debut + java.util.regex.Pattern.compile("[aeiou]").matcher(cri).replaceFirst(v -> v.group().repeat(plus));
            }
        });
    private static final char FIXE = '\u2060';               // (un caractère invisible : ce texte ne se traduit pas)
    private static final Map<String, String> DEJA = new HashMap<>();
    private static Langue courante = TOUTES.getFirst();

    public final String code, nom;
    public final String perso;                                      // elle s'apprend en débloquant ce perso : son Perso.id (ou null)
    public static Predicate<String> debloque = id -> false;         // (la fenêtre le branche sur la campagne)
    Langue(String code, String nom, String perso) { this.code = code; this.nom = nom; this.perso = perso; }
    Langue(String code, String nom) { this(code, nom, null); }

    /** Ce texte français, dans cette langue. */
    abstract String dire(String t);
    public boolean connue() { return perso == null || debloque.test(perso); }
    public static Langue actuelle() { return courante; }
    public boolean choisie() { return this == courante; }

    public static void choisir(String code) {
        courante = TOUTES.stream().filter(l -> l.code.equals(code) && l.connue()).findFirst().orElse(TOUTES.getFirst());
        synchronized (DEJA) { DEJA.clear(); }
    }
    /** Dans la langue choisie. Les mêmes textes reviennent à chaque image : on garde les réponses. */
    public static String traduire(String t) {
        if (t.isEmpty()) return t;
        if (t.charAt(0) == FIXE) return t.substring(1);
        if (courante == TOUTES.getFirst() || enFrancais) return t;
        synchronized (DEJA) {
            if (DEJA.size() > 4000) DEJA.clear();            // (les scores et les temps changent sans arrêt)
            return DEJA.computeIfAbsent(t, courante::dire);
        }
    }
    private static boolean enFrancais;
    /** Dessine sans rien traduire. */
    public static void enFrancais(Runnable dessin) { enFrancais = true; try { dessin.run(); } finally { enFrancais = false; } }
    /** Un texte à laisser tel quel : le titre du jeu, le nom des langues, ce qui est déjà traduit. */
    public static String fixe(String t) { return FIXE + t; }

    /** Les langues sans dictionnaire : chaque mot devient un cri, toujours le même pour le même mot. */
    private abstract static class Cris extends Langue {
        private static final java.util.regex.Pattern MOT = java.util.regex.Pattern.compile("[A-Za-zÀ-ÿŒœ]+(?:['’-][A-Za-zÀ-ÿŒœ]+)*");
        private final String[] cris;
        Cris(String code, String nom, String perso, String cris) { super(code, nom, perso); this.cris = cris.split(" "); }
        abstract String etirer(String cri, int n);
        @Override String dire(String t) { return MOT.matcher(t).replaceAll(m -> crier(m.group())); }
        private String crier(String mot) {
            if (mot.length() < 2) return mot;
            String z = etirer(cris[Integer.remainderUnsigned(mot.toLowerCase().hashCode(), cris.length)], Math.clamp(mot.length(), 3, 10));
            if (mot.equals(mot.toUpperCase())) return z.toUpperCase();
            return Character.isUpperCase(mot.charAt(0)) ? Character.toUpperCase(z.charAt(0)) + z.substring(1) : z;
        }
    }
}
