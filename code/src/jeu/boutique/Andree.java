package jeu.boutique;

import static jeu.base.Dessin.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import jeu.base.Son;
import jeu.boxe.Affiche;
import jeu.boxe.BoxeADeux;
import jeu.boxe.CombatSergent;
import jeu.ecrans.Ui;
import jeu.modes.Cauchemar;
import jeu.partie.Vertige;
import jeu.persos.Perso;
import jeu.progression.Progres;

/** Monsieur Andrée, qui tient le magasin : ses phrases (textes/andree.txt), sa voix et son portrait. */
public final class Andree {
    private static final Map<String, List<String>> TEXTES = new HashMap<>();
    static {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(Andree.class.getResourceAsStream("/textes/andree.txt"), StandardCharsets.UTF_8))) {
            List<String> l = null;
            for (String s; (s = r.readLine()) != null; ) if (s.startsWith("[")) TEXTES.put(s.substring(1, s.length() - 1), l = new ArrayList<>()); else if (!s.isBlank()) l.add(s);
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    private static final Map<String, Deque<String>> PAQUETS = new HashMap<>();   // ce qui lui reste à dire, liste par liste
    private static final Map<String, Integer> TAILLES = new HashMap<>();
    private static String derniere = "";

    private final PortraitAndree portrait = new PortraitAndree();
    private String phrase = "";
    private boolean protip;
    private double age;
    private int syllabes, dites;

    public static List<String> liste(String nom) { return TEXTES.get(nom); }
    /** Ce qu'il peut dire en ce moment : les phrases sur un monstre ou un boxeur attendent qu'on l'ait croisé. */
    private static List<String> repertoire(String nom) {
        List<String> l = new ArrayList<>(TEXTES.get(nom));
        if (nom.equals("protips") || nom.equals("cafe")) for (Perso p : Perso.values()) l.addAll(TEXTES.getOrDefault(nom + "." + p.name().toLowerCase(), List.of()));
        if (nom.equals("protips")) for (String m : Progres.liste("bestiaire")) l.addAll(TEXTES.getOrDefault("protips.monstre." + m, List.of()));
        if (nom.equals("protips") && Cauchemar.ouvert()) l.addAll(TEXTES.getOrDefault("protips.cauchemar", List.of()));
        if (nom.equals("protips") && BoxeADeux.possible()) l.addAll(TEXTES.get("protips.boxe"));
        if (nom.equals("protips") && CombatSergent.rencontre()) l.addAll(TEXTES.get("protips.boxe.sergent"));
        if (nom.equals("protips") && Affiche.permise()) l.addAll(TEXTES.get("protips.boxe.methode"));
        return l;
    }
    /** Pioche sans se répéter avant la fin de la liste ; l'accueil d'abord. */
    private static String piocher(String nom) {
        List<String> l = repertoire(nom);
        Deque<String> paquet = PAQUETS.get(nom);
        if (paquet == null || paquet.isEmpty() || TAILLES.get(nom) != l.size()) {
            boolean accueil = paquet == null && (nom.equals("caisse") || nom.equals("cafe"));
            String premiere = l.getFirst();
            Collections.shuffle(l);
            if (accueil) { l.remove(premiere); l.addFirst(premiere); } else if (l.getFirst().equals(derniere)) l.addLast(l.removeFirst());
            TAILLES.put(nom, l.size());
            PAQUETS.put(nom, paquet = new ArrayDeque<>(l));
        }
        return derniere = paquet.poll();
    }

    void parler(String liste) { if (liste.equals("cafe") && Vertige.sousCafe()) liste = "sousCafe"; dire(piocher(liste)); protip = liste.equals("protips"); }
    void dire(String t) { phrase = t; protip = false; portrait.humeur(PortraitAndree.Humeur.CALME); age = 0; dites = 0; syllabes = Math.min(14, (t.length() + 4) / 5); }
    void taire() { phrase = ""; }
    boolean parle() { return !phrase.isEmpty(); }

    boolean parole() { return parle() && age < syllabes * 0.15; }
    PortraitAndree portrait() { return portrait; }
    void portrait(Ui ui, double x, double y, double cote, double dt) {
        arrondi(ui.g, x, y, cote, cote, 6, "#8a5a2c");
        image(ui.g, portrait.image(dt, parole() && age % 0.15 < 0.075), x + 2, y + 2, cote - 4, cote - 4);
    }
    void dessiner(Ui ui, double x, double y, double h, double dt) { dessiner(ui, x, y, h, 515, dt); }
    void dessiner(Ui ui, double x, double y, double h, double l, double dt) {
        age += dt;
        if (dites < syllabes && age >= dites * 0.15) { dites++; Son.effet("voix"); }
        double cote = Math.min(h, 72), haut = y + (h - cote) / 2;
        portrait(ui, x, haut, cote, dt);
        double tx = x + cote + 12;
        int n = lignes(ui.g, phrase, l, police(13.6, false, 0));
        double ty = y + h / 2 - (n + 1) * 8.5 + 12;
        ui.gauche("Monsieur Andrée" + (protip ? " · 💡 Protip" : ""), tx, ty, 13.6, true, "#f0c078");
        paragraphe(ui.g, phrase, tx, ty + 17, l, 17, police(13.6, false, 0), "#cccccc", -1);
    }
}
