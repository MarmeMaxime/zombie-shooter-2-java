package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.util.*;
import jeu.base.Boite;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.monstres.Chanteuse;
import jeu.monstres.Espece;
import jeu.monstres.Monstre;
import jeu.partie.Orateur;

/** « Bouchon » : une explosion déclenche l'alarme d'une voiture ; ils s'y regroupent tant qu'elle hurle, puis elle met un moment à se recharger. */
public class Voitures extends Regle {
    public static final double LONG = 70;
    private static final double DEMI = 15;
    private static final String[][] COULEURS = { { "#c8402e", "#8e2a1e" }, { "#3a6aa8", "#264a78" }, { "#d8c8a0", "#a8987a" }, { "#4a8a4e", "#2e6232" }, { "#9a9aa2", "#6a6a72" }, { "#e0b030", "#a07a18" } };
    public static final class Voiture { public double part, ligne, alarme, recharge; int k; boolean prete() { return alarme <= 0 && recharge <= 0; } double x(double l) { return Math.round(part * l); } double x() { return x(Monde.largeur); } }

    private List<Voiture> voitures = List.of();
    private final Map<Monstre, Double> places = new HashMap<>();
    private int alarmes;
    private Son.Voix son;

    public static List<Voiture> lire(Donnees liste) {
        List<Voiture> l = new ArrayList<>();
        for (Donnees q : liste.liste()) { Voiture v = new Voiture(); v.part = q.liste().get(0).nombre(); v.ligne = q.liste().get(1).nombre(); v.k = l.size(); l.add(v); }
        return l;
    }
    private double reglage(String cle) { return d.mode(p.hardcore).nombre(cle); }
    @Override public void demarrer() { voitures = lire(d.de("liste")); }
    private void taire() { if (son != null) son.arreter(0.15); son = null; }
    @Override public void arreter() { taire(); }
    @Override public void terminer(boolean victoire) { taire(); for (Voiture v : voitures) v.alarme = 0; }
    @Override public String suffixe() { return " · 🚨 " + voitures.stream().filter(Voiture::prete).count(); }

    @Override public double obstacle(Boite t) {
        double x = Double.NaN;
        for (Voiture v : voitures) if (v.prete() && t.touche(new Boite(v.x(), v.ligne - DEMI, LONG, 2 * DEMI)) && !(v.x() >= x)) x = v.x();
        return x;
    }
    @Override public void explosion(double cx, double cy, double rayon, boolean duCiel) {
        for (Voiture v : voitures) {
            double x = v.x(), dx = Math.max(Math.max(x - cx, 0), cx - x - LONG), dy = Math.max(Math.abs(cy - v.ligne) - DEMI, 0);
            if (!v.prete() || Math.hypot(dx, dy) > rayon * 0.5) continue;
            v.alarme = reglage("duree");
            v.recharge = reglage("recharge");
            List<Donnees> r = d.liste("repliques");
            m.dire(Orateur.MIRA, r.get(alarmes++ % r.size()).texte());
        }
    }
    @Override public void apres(double dt) {
        List<Voiture> sonnent = new ArrayList<>();
        for (Voiture v : voitures) {
            if ((v.alarme = Math.max(0, v.alarme - dt)) > 0) sonnent.add(v);
            else if (v.recharge > 0 && (v.recharge -= dt) <= 0 && !m.termine()) Son.effet("pouvoirPret");
        }
        if (sonnent.isEmpty()) { taire(); return; }
        if (son == null && !m.termine()) son = Son.boucle("alarme", 1);
        if (p.monstres.stream().anyMatch(z -> z instanceof Chanteuse c && c.chante())) return;   // la Diva couvre les alarmes
        places.keySet().retainAll(new HashSet<>(p.monstres));
        for (Monstre z : p.monstres) {
            if (z.espece.estBoss() || z.espece == Espece.CHANTEUSE) continue;
            Voiture la = null;
            for (Voiture v : sonnent) if (z.cx() >= v.x() - LONG / 2 && (la == null || Math.abs(z.cx() - v.x() - LONG / 2) < Math.abs(z.cx() - la.x() - LONG / 2))) la = v;
            if (la == null) continue;
            double dy = la.ligne - 30 + places.computeIfAbsent(z, k -> Monde.hasard(-20, 20)) - z.y, pas = reglage("glisse") * dt;
            z.y = Monde.borner(z.y + (Math.abs(dy) < pas ? dy : Math.signum(dy) * pas), Monde.Y_MIN, Monde.Y_MAX);
            if (Math.abs(z.cx() - la.x() - LONG / 2) < LONG) z.x += z.vitesseActuelle * Monde.echelleX * dt * reglage("traine");
        }
    }

    @Override public void dessinerSol(Graphics2D g) {
        dessiner(g, voitures, Monde.largeur, p.temps);
        for (Voiture v : voitures) if (v.alarme <= 0 && v.recharge > 0) {   // éteinte, le temps que la batterie se recharge
            alpha(g, 0.45); rect(g, v.x() - 3, v.ligne + 34 - 2 * DEMI, LONG + 5, 2 * DEMI, "#15120e"); alpha(g, 1);
            rect(g, v.x() + 10, v.ligne + 39, 50, 5, "#14181c"); rect(g, v.x() + 11, v.ligne + 40, 48 * (1 - v.recharge / reglage("recharge")), 3, "#ffb030");
        }
    }
    /** Vues de dessus, à moitié démontées ; les feux clignotent quand l'alarme sonne. */
    public static void dessiner(Graphics2D g, List<Voiture> voitures, double largeur, double t) {
        for (Voiture v : voitures) {
            double x = v.x(largeur), y = v.ligne + 34 - 2 * DEMI, h = 2 * DEMI;
            String c = COULEURS[v.k % 6][0], f = COULEURS[v.k % 6][1];
            boolean pareChocs = v.k % 4 == 2;
            alpha(g, 0.3); rect(g, x + 4, y + 4, LONG, h, "#1a1612"); alpha(g, 1);
            double[][] roues = { { 8, -2 }, { LONG - 20, -2 }, { 8, h - 3 }, { LONG - 20, h - 3 } };
            for (int k = 0; k < 4; k++) if (v.k % 2 == 1 && k == 3) rect(g, x + roues[k][0] + 3, y + roues[k][1] + 1, 6, 3, "#4a4a4a"); else rect(g, x + roues[k][0], y + roues[k][1], 12, 5, "#1a1a1c");
            rect(g, x, y, LONG, h, c);
            alpha(g, 0.35); rect(g, x, y, LONG, 2, "#ffffff"); alpha(g, 1);
            rect(g, x, y + h - 2, LONG, 2, f); rect(g, x + 18, y + 4, 32, h - 8);
            rect(g, x + 14, y + 5, 5, h - 10, "#9ac0d0"); rect(g, x + 50, y + 5, 4, h - 10, "#7a9aa8");
            if (v.k % 3 == 0) { rect(g, x + 22, y + h - 4, 22, 4, "#2a2420"); rect(g, x + 24, y + h - 6, 8, 2, "#6a4a3a"); }
            if (pareChocs) rect(g, x - 2, y + 4, 2, h - 8, "#5a5a5e"); else rect(g, x - 3, y + 3, 3, h - 6, "#b8b8c0");
            rect(g, x + LONG, y + 3, 2, h - 6, pareChocs ? "#5a5a5e" : "#b8b8c0");
            boolean allume = v.alarme > 0 && (int) (t * 6) % 2 == 0;
            couleur(g, allume ? "#fff6c0" : "#d8d8c8"); rect(g, x - 1, y + 3, 2, 4); rect(g, x - 1, y + h - 7, 2, 4);
            couleur(g, allume ? "#ffa020" : "#a04020"); rect(g, x + LONG - 1, y + 3, 2, 3); rect(g, x + LONG - 1, y + h - 6, 2, 3);
            if (allume) { alpha(g, 0.25); couleur(g, "#ffb030"); ovale(g, x + LONG / 2, y + h / 2, LONG * 0.75, h * 1.1); alpha(g, 1); }
        }
    }
}
