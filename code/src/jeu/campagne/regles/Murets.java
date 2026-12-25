package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.util.*;
import jeu.base.Boite;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.monstres.Espece;
import jeu.monstres.Monstre;
import jeu.partie.Orateur;

/** Le lotissement : une grenade explose contre un muret, qui protège ceux de derrière ; au troisième coup, il s'écroule. */
public class Murets extends Regle {
    public static final class Muret { double part, haut, bas, secousse; public int pv; double x() { return Math.round(part * Monde.largeur); } }
    /** Un monstre arrêté derrière un muret, puis en train de l'enjamber. */
    private static final class Passage { Muret mur; double attente, xMax; boolean enjambe; }
    private static final class Eclat { double x, y, vx, vy, age, duree; String c; }
    private static final double EPAIS = 12;
    private static final String[] PIERRES = { "#a8a296", "#9a948a", "#b4aea2", "#8e887e" };

    private List<Muret> murets = List.of();
    private final List<Eclat> eclats = new ArrayList<>();
    private final Map<Monstre, Passage> passages = new HashMap<>();
    private final Map<Monstre, Set<Muret>> passes = new HashMap<>();
    private final Map<Monstre, Double> avant = new HashMap<>();
    private int tombes;

    /** Les murets d'une mission, avec ces points de vie. */
    public static List<Muret> lire(Donnees liste, int pv) {
        List<Muret> l = new ArrayList<>();
        for (Donnees q : liste.liste()) {
            Muret mur = new Muret();
            mur.part = q.liste().get(0).nombre(); mur.haut = q.liste().get(1).nombre(); mur.bas = q.liste().get(2).nombre(); mur.pv = pv;
            l.add(mur);
        }
        return l;
    }
    private double reglage(String cle) { return d.mode(p.hardcore).nombre(cle); }
    @Override public void demarrer() { murets = lire(d.de("liste"), (int) reglage("pv")); }
    @Override public String suffixe() { return " · 🧱 " + murets.stream().filter(q -> q.pv > 0).count(); }

    @Override public double obstacle(Boite t) {
        double x = Double.NaN;
        for (Muret q : murets) if (q.pv > 0 && t.touche(new Boite(q.x(), q.haut, EPAIS, q.bas - q.haut)) && !(q.x() >= x)) x = q.x();
        return x;
    }
    private static double ligne(Monstre z) { return z.y + z.taille - 34; }   // sa ligne, lue à ses pieds
    @Override public boolean protege(double cx, double cy, Monstre z) {
        Passage e = passages.get(z);
        if (e != null && e.enjambe) return false;   // dessus, il est à découvert
        double zx = z.boite().x() + z.boite().l() / 2, zy = ligne(z);
        for (Muret q : murets) {
            double mx = q.x() + EPAIS / 2;
            if (q.pv <= 0 || (mx - cx) * (mx - zx) >= 0) continue;
            double y = cy + (zy - cy) * (mx - cx) / (zx - cx);
            if (y >= q.haut - 6 && y <= q.bas + 6) return true;
        }
        return false;
    }
    @Override public void explosion(double cx, double cy, double rayon, boolean duCiel) {
        if (duCiel) return;
        for (Muret q : murets) {
            double x = q.x(), dx = Math.max(Math.max(x - cx, 0), cx - x - EPAIS), dy = Math.max(Math.max(q.haut - cy, 0), cy - q.bas);
            if (q.pv <= 0 || Math.hypot(dx, dy) > rayon * 0.6) continue;
            q.pv--;
            q.secousse = 0.2;
            for (int k = 0; k < (q.pv > 0 ? 5 : 16); k++) {
                Eclat e = new Eclat();
                e.x = x + EPAIS / 2; e.y = Monde.hasard(q.haut, q.bas) + 30; e.vx = Monde.hasard(-70, 70); e.vy = Monde.hasard(-160, -40); e.duree = Monde.hasard(0.5, 0.9);
                e.c = Math.random() < 0.5 ? "#9a948a" : "#6e6a62";
                eclats.add(e);
            }
            Son.effet(q.pv > 0 ? "pierre" : "eboulement");
            if (q.pv > 0) continue;
            passages.values().removeIf(e -> e.mur == q);
            List<Donnees> r = d.liste("repliques");
            m.dire(Orateur.MIRA, r.get(tombes++ % r.size()).texte());
        }
    }

    @Override public void apres(double dt) {
        for (Eclat e : eclats) { e.x += e.vx * dt; e.y += e.vy * dt; e.vy += 320 * dt; e.age += dt; }
        eclats.removeIf(e -> e.age >= e.duree);
        for (Muret q : murets) q.secousse = Math.max(0, q.secousse - dt);
        Set<Monstre> la = new HashSet<>(p.monstres);
        passages.keySet().retainAll(la); passes.keySet().retainAll(la); avant.keySet().retainAll(la);
        for (Monstre z : p.monstres) {
            if (z.espece == Espece.CHIEN || z.espece.estBoss()) continue;   // les chiens sautent par-dessus
            double creux = z.taille * 0.32, devant = z.x + creux;
            Double ancien = avant.put(z, devant);
            Passage e = passages.get(z);
            if (e != null) {
                double x = e.mur.x();
                if (!e.enjambe) {
                    z.x = Math.max(z.x, x + EPAIS - creux);
                    if ((e.attente -= dt) <= 0) { e.enjambe = true; e.xMax = z.x; }
                } else {
                    e.xMax -= z.vitesseActuelle * reglage("lenteur") * Monde.echelleX * dt;
                    z.x = Math.max(z.x, e.xMax);
                    if (z.x + z.taille * 0.75 < x) { passes.computeIfAbsent(z, k -> new HashSet<>()).add(e.mur); passages.remove(z); }
                }
                continue;
            }
            for (Muret q : murets) {
                double x = q.x();
                if (q.pv <= 0 || passes.getOrDefault(z, Set.of()).contains(q) || ligne(z) < q.haut || ligne(z) > q.bas || ancien == null || ancien <= x + EPAIS - 0.5 || devant > x + EPAIS) continue;
                double[] a = d.mode(p.hardcore).nombres("attente");
                Passage n = new Passage();
                n.mur = q; n.attente = Monde.hasard(a[0], a[1]);
                passages.put(z, n);
                z.x = x + EPAIS - creux;
                break;
            }
        }
    }

    @Override public void dessinerSol(Graphics2D g) { dessiner(g, murets, Monde.largeur); }
    @Override public void dessinerDessus(Graphics2D g) {
        for (Eclat e : eclats) { alpha(g, 1 - e.age / e.duree); pave(g, e.x, e.y, 3, 3, e.c); }
        alpha(g, 1);
    }
    private static double graine(Muret q, double k) { double s = Math.sin((q.part * 97 + k) * 12.9898) * 43758.5453; return s - Math.floor(s); }
    /** Des pierres sèches vues de dessus : fissurées, puis ébréchées, puis en gravats. */
    public static void dessiner(Graphics2D g, List<Muret> murets, double largeur) {
        for (Muret q : murets) {
            double x = Math.round(q.part * largeur) + (q.secousse > 0 ? Math.round((Math.random() - 0.5) * 3) : 0), y0 = q.haut + 26, y1 = q.bas + 40, haut = y1 - y0;
            if (q.pv <= 0) {
                for (int k = 0; k < haut / 4; k++) pave(g, x - 8 + graine(q, k) * 28, y0 + graine(q, k + 50) * haut, 3 + Math.round(graine(q, k + 9) * 4), 3, graine(q, k + 3) < 0.5 ? "#8a847a" : "#6e6a62");
                continue;
            }
            alpha(g, 0.3); rect(g, x + EPAIS, y0 + 3, 7, haut, "#1e1a14"); alpha(g, 1);
            rect(g, x - 1, y0 - 1, EPAIS + 2, haut + 2, "#3e3a34");
            int rang = 0;
            for (double y = y0; y < y1; rang++) {
                double h = 6 + Math.round(graine(q, rang) * 5), l = graine(q, rang + 20) < 0.5 ? EPAIS : EPAIS / 2, plein = Math.min(h, y1 - y) - 1;
                rect(g, x, y, l, plein, PIERRES[(int) (graine(q, rang + 40) * 4)]);
                if (l < EPAIS) rect(g, x + l, y, EPAIS - l, plein, "#9e988c");
                rect(g, x + 1, y, l - 2, 1, "#c4beb2");
                y += h;
            }
            if (graine(q, 77) < 0.6) pave(g, x + 2, y0 + graine(q, 78) * haut * 0.7, 3, 4, "#5c7a3a");
            if (q.pv <= 2) for (int k = 0; k < 3; k++) motif(g, x, Math.round(y0 + graine(q, k + 60) * (haut - 12)), "3,0,1,5,2e2a24 4,4,1,4,2e2a24 5,7,1,3,2e2a24");
            if (q.pv <= 1) {
                for (int k = 0; k < 3; k++) pave(g, x + Math.round(graine(q, k + 70) * 6), y0 + graine(q, k + 80) * haut, 6, 6, "#4e4a42");
                for (int k = 0; k < 6; k++) pave(g, x - 6 + graine(q, k + 90) * 22, y1 - 6 + graine(q, k + 95) * 8, 3, 3, "#8a847a");
            }
        }
    }
}
