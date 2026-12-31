package jeu.base;

import java.util.*;
import java.util.function.Consumer;
import java.util.regex.*;

/** Une langue traduite mot à mot par langues.json : texte français → [anglais, espagnol]. Un texte absent reste en français. */
public final class Dictionnaire extends Langue {
    /** Une phrase à trous : « Record de {nom} : vague {n} ». */
    private record Modele(Pattern forme, List<String> trous, String traduit, int lettres) { }
    private static final Pattern TROU = Pattern.compile("\\{(\\w+)}");
    private static final Pattern NOMBRE = Pattern.compile("(.*\\p{L}.*?)( [(×+]?\\d[^\\p{L}]*)");   // « Légendaire 65 % », « Défis réussis (2) »
    private static final Pattern MOT = Pattern.compile("\\p{L}{3}");
    public static Consumer<String> absent = t -> { };               // (pour les essais : ce qui manque au dictionnaire)

    private final int colonne;
    private Map<String, String> textes, sansCasse;
    private List<Modele> modeles;
    Dictionnaire(String code, String nom, int colonne) { super(code, nom); this.colonne = colonne; }

    private void charger() {
        if (textes != null) return;
        textes = new HashMap<>();
        sansCasse = new HashMap<>();
        modeles = new ArrayList<>();
        ((Map<?, ?>) Donnees.lire("langues").valeur()).forEach((k, v) -> {
            String fr = (String) k, ici = (String) ((List<?>) v).get(colonne);
            ajouter(fr.strip(), ici.strip());
        });
        // Sans leur émoji de début, au cas où il est dessiné à part (« 🎵 Musique »)
        ((Map<?, ?>) Donnees.lire("langues").valeur()).forEach((k, v) -> {
            String fr = sansEmoji((String) k), ici = sansEmoji((String) ((List<?>) v).get(colonne));
            if (!fr.equals(k) && !textes.containsKey(fr)) ajouter(fr, ici);
        });
        modeles.sort(Comparator.comparingInt((Modele m) -> -m.lettres));   // la phrase la plus précise d'abord
    }
    private void ajouter(String fr, String ici) {
        if (TROU.matcher(fr).find()) modeles.add(modele(fr, ici)); else { textes.put(fr, ici); sansCasse.putIfAbsent(fr.toLowerCase(), ici); }
    }
    private static String sansEmoji(String t) {
        int k = t.indexOf(' ');
        return k > 0 && t.codePointAt(0) > 0x2000 && t.substring(0, k).codePoints().noneMatch(c -> Character.isLetterOrDigit(c) || "«“¿¡{".indexOf(c) >= 0) ? t.substring(k + 1) : t;
    }
    private static Modele modele(String fr, String ici) {
        List<String> trous = new ArrayList<>();
        StringBuilder forme = new StringBuilder();
        Matcher m = TROU.matcher(fr);
        int fin = 0, lettres = 0;
        while (m.find()) {
            forme.append(Pattern.quote(fr.substring(fin, m.start()))).append("nms".contains(m.group(1)) ? "(\\P{L}.*?)" : "(.+?)");   // {n}, {m} et {s} : des nombres
            lettres += m.start() - fin;
            trous.add(m.group(1));
            fin = m.end();
        }
        return new Modele(Pattern.compile(forme + Pattern.quote(fr.substring(fin)), Pattern.DOTALL), trous, ici, lettres + fr.length() - fin);
    }

    @Override String dire(String t) {
        charger();
        String propre = t.replace('\u00a0', ' ').strip();
        if (propre.chars().filter(Character::isLetter).limit(2).count() < 2) return t;
        String r = chercher(propre);
        if (r == null) { absent.accept(propre); return t; }
        int debut = t.indexOf(t.strip()), fin = debut + t.strip().length();
        return t.substring(0, debut) + r + t.substring(fin);
    }
    /** La traduction, ou null. */
    private String chercher(String t) {
        String r = entier(t);
        if (r != null) return r;
        if (t.indexOf('\n') >= 0) return t.lines().map(this::ou).collect(java.util.stream.Collectors.joining("\n"));
        if (t.startsWith("[") && t.endsWith("]") && t.length() > 2) return "[" + ou(t.substring(1, t.length() - 1)) + "]";
        if (t.startsWith("(") && t.endsWith(")") && t.length() > 2 && (r = chercher(t.substring(1, t.length() - 1))) != null) return "(" + r + ")";
        int et = t.indexOf(" et ");
        if (et > 0) {
            String a = chercher(t.substring(0, et)), b = a == null ? null : chercher(t.substring(et + 4));
            if (b != null) return a + " " + textes.get("et") + " " + b;
        }
        for (Modele m : modeles) {
            Matcher x = m.forme.matcher(t);
            if (!x.matches()) continue;
            r = m.traduit;
            for (int i = 0; i < m.trous.size(); i++) r = r.replace("{" + m.trous.get(i) + "}", ou(x.group(i + 1)));
            return r;
        }
        // Rien d'entier : sans le symbole du début (« 🌙 Mission 2 — Couvre-feu »)
        int s = t.indexOf(' ');
        if (s > 0 && t.substring(0, s).codePoints().noneMatch(Character::isLetterOrDigit) && (r = chercher(t.substring(s + 1))) != null) return t.substring(0, s + 1) + r;
        // Puis morceau par morceau. D'abord une étiquette (« Vies : 3 », « BOUTIQUE · 20 »), puis ce qui est séparé
        for (String entre : new String[] { " · ", " — ", ". ", " : ", " / ", " + ", ", " }) {
            int k = t.indexOf(entre);
            if (k < 0) continue;
            String a = t.substring(0, k), b = t.substring(k + entre.length()), tb = chercher(b);
            if ((r = entier(a + entre.stripTrailing())) != null) return r + " " + ou(b);
            String ta = chercher(a);
            boolean phrase = !entre.startsWith(" ");         // une phrase à moitié traduite serait pire que rien
            if (phrase ? ta != null && tb != null : ta != null || tb != null) return ou(a) + (entre.equals(" : ") ? ": " : entre) + ou(b);
        }
        Matcher n = NOMBRE.matcher(t);
        if (n.matches() && (r = chercher(n.group(1))) != null) return r + n.group(2);
        return null;
    }
    /** Ce texte exact, à la casse près. */
    private String entier(String t) {
        String r = textes.get(t);
        if (r != null || (r = sansCasse.get(t.toLowerCase())) == null) return r;
        return t.equals(t.toUpperCase()) ? r.toUpperCase() : r;
    }
    /** La traduction, ou le texte français. */
    private String ou(String t) {
        String r = chercher(t);
        if (r == null && MOT.matcher(t).find()) absent.accept("… " + t);
        return r == null ? t : r;
    }
}
