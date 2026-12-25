package jeu.base;

import java.util.*;

/** Lit un texte JSON : objets en Map, listes en List, nombres en Double. */
public final class Json {
    private final String t;
    private int i;
    private Json(String t) { this.t = t; }

    public static Object lire(String texte) {
        Json j = new Json(texte);
        Object v = j.valeur(0);
        j.blancs();
        if (j.i < j.t.length()) throw new IllegalArgumentException("texte en trop");
        return v;
    }
    private void blancs() { while (i < t.length() && (Character.isWhitespace(t.charAt(i)) || t.charAt(i) == '\uFEFF')) i++; }
    private char suivant() { if (i >= t.length()) throw new IllegalArgumentException("fichier coupé"); return t.charAt(i++); }
    private boolean mange(char c) { blancs(); if (i < t.length() && t.charAt(i) == c) { i++; return true; } return false; }
    private void exige(char c) { if (!mange(c)) throw new IllegalArgumentException("« " + c + " » attendu"); }

    private Object valeur(int profondeur) {
        if (profondeur > 50) throw new IllegalArgumentException("trop profond");
        if (mange('{')) {
            Map<String, Object> m = new LinkedHashMap<>();
            if (mange('}')) return m;
            do { exige('"'); String cle = chaine(); exige(':'); m.put(cle, valeur(profondeur + 1)); } while (mange(','));
            exige('}');
            return m;
        }
        if (mange('[')) {
            List<Object> l = new ArrayList<>();
            if (mange(']')) return l;
            do l.add(valeur(profondeur + 1)); while (mange(','));
            exige(']');
            return l;
        }
        if (mange('"')) return chaine();
        int debut = i;
        while (i < t.length() && "{}[],:\"".indexOf(t.charAt(i)) < 0 && !Character.isWhitespace(t.charAt(i))) i++;
        String mot = t.substring(debut, i);
        return switch (mot) { case "true" -> true; case "false" -> false; case "null" -> null; default -> Double.parseDouble(mot); };
    }
    private String chaine() {
        StringBuilder s = new StringBuilder();
        for (char c; (c = suivant()) != '"'; ) {
            if (c != '\\') { s.append(c); continue; }
            c = suivant();
            switch (c) {
                case 'n' -> s.append('\n');
                case 't' -> s.append('\t');
                case 'r', 'b', 'f' -> { }
                case 'u' -> { StringBuilder h = new StringBuilder(); for (int k = 0; k < 4; k++) h.append(suivant()); s.append((char) Integer.parseInt(h.toString(), 16)); }
                default -> s.append(c);
            }
        }
        return s.toString();
    }
}
