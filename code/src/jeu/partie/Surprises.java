package jeu.partie;

import static jeu.base.Dessin.*;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.*;
import jeu.base.Boite;
import jeu.base.Confort;
import jeu.base.Images;
import jeu.base.Langue;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.boutique.Caisse;
import jeu.modes.Bizarrerie;
import jeu.monstres.Cadavre;
import jeu.monstres.Monstre;
import jeu.persos.Joueur;
import jeu.progression.Progres;

/** Les événements surprises du mode Vagues : le train fantôme (là où il y a des rails), la caisse larguée et le brouillard.
 *  Ailleurs (en Classique, à deux, et avec la règle « Heure de pointe »), seul le train passe, de temps en temps. */
public final class Surprises {
    public enum Sorte { TRAIN, CAISSE, BROUILLARD }
    private static final double CHANCE = 0.4, ALERTE = 2.6, VITESSE = 950, DUREE_BROUILLARD = 20;
    // Le milieu de chaque voie libre. Au métro, une rame est garée sur celle du haut.
    private static final Map<String, double[]> VOIES = Map.of("desert", new double[] { 132, 216 }, "metro", new double[] { 262 });
    private static final double DEVANT = 30, DERRIERE = 26;   // jusqu'où la voie prend les pieds, plus bas et plus haut que son milieu

    private final Partie p;
    private Sorte prevue, derniere;
    private double quand, chrono;
    // Le train
    private double voie = -1, alerte, avant;                   // avant : le nez du train
    private boolean versGauche, metro, bossTouche;
    private final Set<Joueur> touches = new HashSet<>();
    private double attente;                                    // hors des Vagues : avant le prochain
    private Son.Voix bruit;
    // La caisse, sous son parachute puis au sol
    private boolean caisse;
    private double cx, sol, hauteur, age;
    // Le brouillard
    private double reste, epaisseur;

    Surprises(Partie p) { this.p = p; attente = p.a(Bizarrerie.TRAIN) ? 3 : 120; }
    public static boolean rails(String decor) { return VOIES.containsKey(decor); }

    /* ---------- Quand ---------- */
    /** Une vague commence : lui réserve-t-on quelque chose ? */
    void preparer(int numero, boolean boss, boolean nuit) {
        arreter();
        prevue = null;
        chrono = 0;
        if (numero < 3 || Math.random() >= CHANCE) return;
        List<Sorte> l = new ArrayList<>(List.of(Sorte.values()));
        if (boss || nuit) l.remove(Sorte.BROUILLARD);          // (on n'y verrait plus rien du tout)
        if (voies().length == 0) l.remove(Sorte.TRAIN);
        if (l.size() > 1) l.remove(derniere);
        prevue = l.get((int) (Math.random() * l.size()));
        quand = Monde.hasard(5, 11);
    }
    /** La dernière surprise vue (ou null) : on n'en donne pas deux fois la même de suite. */
    Sorte derniere() { return derniere; }
    void reprendre(Sorte derniere) { this.derniere = derniere; prevue = null; }
    public void arreter() {
        voie = -1;
        caisse = false;
        reste = epaisseur = 0;
        if (bruit != null) bruit.arreter(0.3);
        bruit = null;
    }
    /** Le décor qu'on voit vraiment (la console peut en changer). */
    private String decor() { return p.decor(); }
    private double[] voies() { return Arrays.stream(VOIES.getOrDefault(decor(), new double[0])).filter(v -> p.vagues == null || !p.vagues.barre(v - DERRIERE, v + DEVANT)).toArray(); }

    /** Rend false si ce n'est pas possible ici : pas de rails, ou une barricade dessus. */
    public boolean lancer(Sorte s) {
        switch (s) {
            case TRAIN -> {
                double[] libres = voies();
                if (libres.length == 0 || trainLa()) return false;
                voie = libres[(int) (Math.random() * libres.length)];
                metro = decor().equals("metro");
                versGauche = Math.random() < 0.5;
                alerte = ALERTE;
                bossTouche = false;
                touches.clear();
                avant = versGauche ? Monde.largeur + 30 : -30;
                p.bandeau("LE TRAIN ARRIVE : ÉCARTE-TOI !");
                Son.effet("klaxonTrain");
            }
            case CAISSE -> {
                caisse = true;
                age = 0;
                cx = Monde.largeur * Monde.hasard(0.34, 0.48);
                sol = Monde.hasard(130, 350);
                hauteur = sol + 40;
                p.bandeau("CAISSE LARGUÉE : TIRE DESSUS !");
                Son.effet("sifflement");
            }
            case BROUILLARD -> { reste = DUREE_BROUILLARD; p.bandeau("LE BROUILLARD SE LÈVE"); Son.effet("fumigene"); }
        }
        derniere = s;
        return true;
    }

    public void maj(double dt) {
        chrono += dt;
        if (p.vagues == null) passerParfois(dt);
        if (prevue != null && chrono >= quand) {
            if (!lancer(prevue)) lancer(Sorte.CAISSE);
            prevue = null;
        }
        if (trainLa()) rouler(dt);
        if (caisse) {
            hauteur = Math.max(0, hauteur - 150 * dt);
            if ((age += dt) > 18) caisse = false;
        }
        reste = Math.max(0, reste - dt);
        epaisseur = Monde.borner(epaisseur + (reste > 0 ? dt : -dt) / 2.5, 0, 1);
    }

    /* ---------- Le train fantôme ---------- */
    /** Hors des Vagues : jamais au moment où un boss s'annonce, ni par-dessus une autre annonce. */
    private void passerParfois(double dt) {
        if (trainLa() || (attente -= dt) > 0) return;
        boolean pointe = p.a(Bizarrerie.TRAIN);
        if (!pointe && (p.bossArrive() || p.ageBandeau < 2.5)) return;
        lancer(Sorte.TRAIN);
        attente = pointe ? Monde.hasard(1.5, 4) : Monde.hasard(75, 135);
    }
    public boolean trainLa() { return voie >= 0; }
    private double longueur() { return metro ? 3 * 158 : 132 + 3 * 124; }
    private double gauche() { return versGauche ? avant : avant - longueur(); }
    private boolean surLaVoie(double pieds) { return pieds > voie - DERRIERE && pieds < voie + DEVANT; }
    private static double pieds(Monstre z) { return z.y + z.taille * 0.95; }
    private static double pieds(Joueur j) { return j.y + Joueur.TAILLE * 0.95; }

    private void rouler(double dt) {
        if ((alerte -= dt) > 0) return;
        if (bruit == null) { bruit = Son.effet("train"); p.secouer(2); }
        avant += (versGauche ? -1 : 1) * VITESSE * Monde.echelleX * dt;
        double x0 = gauche(), x1 = x0 + longueur();
        // Resté sur les rails : une vie en moins, une seule par train, et il est jeté sur le côté
        if (x0 < Joueur.X + 46 && x1 > Joueur.X + 18) for (Joueur j : p.joueurs) {
            double pieds = pieds(j);
            if (pieds > voie - 20 && pieds < voie + 24 && touches.add(j)) {
                p.secouer(3);
                if (p.scenario == null) p.suivi.compter("renverse", 1);
                p.perdreVie(j, null, true);
            }
            if (surLaVoie(pieds)) j.y = Monde.borner(j.y + (pieds < voie + 2 ? -420 : 420) * dt, Monde.Y_MIN, Monde.Y_MAX);
        }
        for (Monstre z : List.copyOf(p.monstres)) {
            if (z.sousTerre() || z.cx() < x0 || z.cx() > x1 || !surLaVoie(pieds(z))) continue;
            if (!z.espece.estBoss()) ecraser(z);
            else if (!bossTouche) { bossTouche = true; z.pv = Math.max(1, z.pv - 4); z.blesse(); p.secouer(3); Son.effet("clang"); }
        }
        if (versGauche ? x1 < -30 : x0 > Monde.largeur + 30) { voie = -1; bruit = null; }
    }
    /** Pas de points, pas de jauge, rien dans les statistiques : c'est le train qui l'a eu. */
    private void ecraser(Monstre z) {
        p.monstres.remove(z);
        if (!z.pasDeCadavre()) p.cadavres.add(new Cadavre(p, z));
        z.meurt();
        for (int k = 0; k < 8; k++) p.effets.eclat(z.cx(), z.cy(), Monde.hasard(-160, 160), Monde.hasard(-190, -40), 0.5, k % 2 == 0 ? "#b01818" : "#8a0f0f");
        Son.effet("mort");
    }

    public double voieDuTrain() { return voie; }
    /** Ce qui est derrière le train : ses pieds sont plus haut que la voie. */
    boolean derriere(Monstre z) { return enGare() && pieds(z) < voie + 2; }
    boolean derriere(Joueur j) { return enGare() && pieds(j) < voie + 2; }
    private boolean enGare() { return trainLa() && alerte <= 0; }
    /** Où il éclaire la nuit : le bout de ses phares (ou null). */
    double[] phare() { return enGare() ? new double[] { avant + (versGauche ? -50 : 50), voie } : null; }

    void dessinerTrain(Graphics2D g) {
        if (!enGare()) return;
        double x = gauche(), y = voie - 30;
        alpha(g, 0.35); rect(g, x + 4, voie + 18, longueur() - 4, 10, "#000000"); alpha(g, 1);
        AffineTransform droit = g.getTransform();
        if (!versGauche) { g.translate(2 * x + longueur(), 0); g.scale(-1, 1); }
        BufferedImage[] v = metro ? RAMES : WAGONS;
        double l = metro ? 158 : 124;
        double xv = x;
        for (int k = 0; k < (metro ? 3 : 4); k++) {
            BufferedImage i = k == 0 ? v[0] : v[1];
            image(g, i, xv, y, i.getWidth(), i.getHeight());
            xv += !metro && k == 0 ? 132 : l;
        }
        g.setTransform(droit);
    }

    // Dessinés une seule fois, le nez à gauche : la rame du métro (celle qui est garée dans le décor) et le train de marchandises
    private static final BufferedImage[] RAMES = { rame(true), rame(false) }, WAGONS = { locomotive(), wagon() };
    /** Pour l'écran de fin. */
    public static final BufferedImage locomotive = WAGONS[0];
    private static BufferedImage rame(boolean tete) {
        BufferedImage i = Images.vide(158, 56);
        Graphics2D g = i.createGraphics();
        rect(g, 154, 20, 4, 16, "#3a3e46");
        rect(g, 0, 2, 154, 52, "#5a6068"); rect(g, 1, 3, 152, 49, "#c8ccd2"); rect(g, 1, 3, 152, 3, "#eceef0"); rect(g, 1, 48, 152, 4, "#9aa0a8");
        rect(g, 1, 35, 152, 6, "#2a4f9a");
        for (int k = 0; k < 4; k++) { rect(g, 18 + k * 34, 10, 24, 15, "#8a9098"); rect(g, 20 + k * 34, 12, 20, 11, "#26303a"); rect(g, 22 + k * 34, 13, 5, 4, "#4a5a68"); }
        for (int k = 0; k < 2; k++) rect(g, 25 + k * 68, 15, 4, 4, "#b8f0c0");   // (les voyageurs n'ont pas l'air frais)
        if (tete) { rect(g, 0, 8, 10, 20, "#1c2630"); rect(g, 0, 29, 5, 5, "#fff6c0"); rect(g, 0, 43, 5, 5, "#fff6c0"); rect(g, 0, 50, 14, 4, "#6a1414"); }
        g.dispose();
        return i;
    }
    private static BufferedImage locomotive() {
        BufferedImage i = Images.vide(132, 56);
        Graphics2D g = i.createGraphics();
        rect(g, 126, 30, 6, 5, "#2a2620");
        for (int k = 0; k < 6; k++) { rect(g, 14 + k * 18, 44, 12, 11, "#1c1a18"); rect(g, 17 + k * 18, 47, 6, 5, "#5a564e"); }
        rect(g, 4, 40, 122, 8, "#2a2620");
        rect(g, 8, 16, 76, 25, "#4a2a20"); rect(g, 9, 17, 74, 5, "#7a4632"); rect(g, 9, 35, 74, 5, "#331c15");
        for (int k = 0; k < 5; k++) rect(g, 24 + k * 12, 24, 7, 9, "#2c1812");
        rect(g, 84, 4, 40, 37, "#5c3426"); rect(g, 80, 2, 48, 5, "#2a1a14"); rect(g, 90, 11, 13, 12, "#1a2420"); rect(g, 107, 11, 11, 12, "#1a2420");
        rect(g, 94, 15, 3, 3, "#8aff9a"); rect(g, 99, 15, 2, 3);                  // deux yeux dans la cabine
        rect(g, 20, 4, 9, 13, "#1c1a18"); rect(g, 18, 2, 13, 4, "#34302a");       // la cheminée
        rect(g, 4, 20, 5, 8, "#fff2b0"); rect(g, 3, 19, 2, 10, "#8a8060");
        rect(g, 0, 42, 8, 11, "#7a1a14"); rect(g, 0, 48, 12, 6, "#a02a1e");       // le chasse-zombies
        rect(g, 12, 38, 9, 3, "#7a1010"); rect(g, 30, 39, 5, 3); rect(g, 9, 30, 4, 7);
        g.dispose();
        return i;
    }
    private static BufferedImage wagon() {
        BufferedImage i = Images.vide(124, 56);
        Graphics2D g = i.createGraphics();
        rect(g, 118, 30, 6, 5, "#2a2620");
        for (int k : new int[] { 10, 26, 80, 96 }) { rect(g, k, 44, 12, 11, "#1c1a18"); rect(g, k + 3, 47, 6, 5, "#5a564e"); }
        rect(g, 2, 40, 116, 6, "#2a2620");
        rect(g, 2, 6, 116, 35, "#3a2a1c"); rect(g, 3, 7, 114, 33, "#7a5a38");
        for (int k = 0; k < 14; k++) rect(g, 3 + k * 8.2, 7, 1, 33, "#5a4026");
        rect(g, 3, 7, 114, 3, "#a07a4c"); rect(g, 44, 9, 32, 31, "#4e3822"); rect(g, 46, 11, 28, 27, "#684a2c"); rect(g, 70, 23, 3, 6, "#c0b090");
        rect(g, 14, 18, 20, 2, "#c8b890"); rect(g, 14, 22, 14, 2);
        rect(g, 88, 15, 16, 9, "#1c140c"); rect(g, 91, 18, 3, 3, "#8aff9a"); rect(g, 97, 18, 3, 3);   // il y a quelqu'un
        g.dispose();
        return i;
    }

    /* ---------- La caisse larguée ---------- */
    private static final double COTE = 34;
    private Boite boite() { return new Boite(cx - COTE / 2, sol - hauteur - COTE, COTE, COTE); }
    /** Un tir l'ouvre, s'il ne touche pas quelqu'un avant elle. */
    public boolean tiree(Boite trajet, Monstre cible) {
        if (!caisse || !trajet.touche(boite()) || cible != null && cible.x < cx) return false;
        ouvrir();
        return true;
    }
    public void souffle(double x, double y, double rayon) { if (caisse && Math.hypot(cx - x, sol - hauteur - COTE / 2 - y) < rayon) ouvrir(); }
    /** Fin de la vague : ce qui restait par terre est ramassé. */
    public void ramasser() { if (caisse) ouvrir(); }

    private void ouvrir() {
        caisse = false;
        for (int k = 0; k < 14; k++) p.effets.eclat(cx, sol - hauteur - 14, Monde.hasard(-150, 150), Monde.hasard(-200, -60), 0.6, k % 2 == 0 ? "#9c6a34" : "#5a3a1c");
        if (Math.random() < 0.5) {
            int points = 10 * (int) Monde.hasard(4, 11);       // de 40 à 100 : ils se dépensent, mais ne font pas de crânes
            p.score += points;
            p.bandeau("CAISSE : +" + points + " POINTS");
            Son.effet("pouvoirPret");
            return;
        }
        Caisse.Dechet[] d = Caisse.Dechet.values();
        Caisse.Dechet q = d[(int) (Math.random() * d.length)];
        if (p.suivi.actif) Progres.plus(q.cle(), 1);
        p.bandeau("CAISSE : " + q.nom);
        Son.effet("caisse-commun");
    }

    void dessinerCaisse(Graphics2D g) {
        if (!caisse || age > 14 && (int) (age * 6) % 2 == 0) return;
        double x = cx - COTE / 2, y = sol - hauteur - COTE;
        alpha(g, 0.35); couleur(g, "#000000"); ovale(g, cx, sol, 20 - hauteur * 0.02, 5); alpha(g, 1);
        if (hauteur > 0) {
            double b = Math.sin(age * 3) * 3;
            couleur(g, "#d8d0b8"); trait(g, 1);
            for (int k = -2; k <= 2; k++) ligne(g, cx + b + k * 13, y - 34, cx + k * 5, y + 2);
            for (int k = 0; k < 6; k++) { double r = 34 - k * k * 0.9; rect(g, cx + b - r, y - 36 - k * 4, 2 * r, 4, k % 2 == 0 ? "#c84a3a" : "#e8e0cc"); }
        }
        rect(g, x, y, COTE, COTE, "#2a1a0c"); rect(g, x + 1, y + 1, COTE - 2, COTE - 2, "#8a5a2c");
        for (int k = 0; k < 4; k++) rect(g, x + 2, y + 2 + k * 8, COTE - 4, 6, k % 2 == 0 ? "#a87038" : "#9c6a34");
        rect(g, x + 1, y + 1, 4, COTE - 2, "#6a4420"); rect(g, x + COTE - 5, y + 1, 4, COTE - 2);
        texte(g, Langue.fixe("?"), cx, y + 25, police(22, true, 0), "#ffe14d", 0, null);
    }

    /* ---------- Le brouillard ---------- */
    private static final BufferedImage NAPPE = nappe();
    private static BufferedImage nappe() {
        BufferedImage i = Images.vide(96, 48);
        for (int y = 0; y < 48; y++) for (int x = 0; x < 96; x++) {
            double d = Math.hypot((x - 47.5) / 48, (y - 23.5) / 24);
            if (d < 1) i.setRGB(x, y, (int) (Math.round((1 - d) * 8) / 8.0 * 170) << 24 | 0xc6cac6);
        }
        return i;
    }
    /** Il cache la moitié droite de l'écran. Les zombies, eux, marchent toujours aussi vite. */
    void dessinerBrouillard(Graphics2D g) {
        if (epaisseur <= 0) return;
        double l = Monde.largeur, x0 = l * 0.45, x1 = l * 0.66;
        int a = (int) (245 * epaisseur);
        g.setPaint(new GradientPaint((float) x0, 0, new Color(198, 202, 198, 0), (float) x1, 0, new Color(198, 202, 198, a)));
        rect(g, x0, 0, l - x0 + 1, Monde.HAUTEUR);
        for (int k = 0; k < 18; k++) {                         // les nappes qui glissent
            double large = 190 + k * 37 % 90, x = l * (0.42 + k * 0.618 % 1 * 0.6) + Math.sin(p.temps * 0.35 + k * 1.7) * 38, y = k * 0.381 % 1 * Monde.HAUTEUR;
            alpha(g, epaisseur * (0.6 + 0.25 * Math.sin(p.temps * 0.5 + k)));
            image(g, NAPPE, x - large / 2, y - large / 4, large, large / 2);
        }
        alpha(g, 1);
    }

    /** L'alerte du train, par-dessus la nuit : la voie clignote, et une flèche montre d'où il arrive. */
    void dessinerAlerte(Graphics2D g) {
        if (!trainLa() || alerte <= 0) return;
        double force = Confort.reduit ? 0.6 : 0.5 + 0.5 * Math.sin(p.temps * 12);
        alpha(g, 0.15 + 0.25 * force);
        rect(g, 0, voie - 17, Monde.largeur, 34, "#ff2a1a");
        alpha(g, 0.6 + 0.4 * force);
        for (int k = 0; k < 3; k++) {
            double x = versGauche ? Monde.largeur - 24 - k * 18 : 24 + k * 18, s = versGauche ? 1 : -1;
            couleur(g, "#ffe14d"); trait(g, 5);
            ligne(g, x + 6 * s, voie - 10, x - 5 * s, voie, x + 6 * s, voie + 10);
        }
        alpha(g, 1);
    }
}
