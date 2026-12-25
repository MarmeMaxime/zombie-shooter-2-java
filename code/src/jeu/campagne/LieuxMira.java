package jeu.campagne;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.util.List;
import jeu.base.Confort;
import jeu.base.Donnees;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.campagne.regles.Murets;
import jeu.campagne.regles.Orage;
import jeu.campagne.regles.Voitures;
import jeu.partie.Orateur;
import jeu.partie.Partie;
import jeu.persos.Perso;
import jeu.persos.Tenue;

/** Le chapitre 3 : la caserne du génie, puis la route de Mira vers le camp. */
final class LieuxMira {
    private static final String[] ARC_EN_CIEL = { "#e8463a", "#f0a03a", "#f0e04a", "#5ac85a", "#4a8ae8", "#8a5ae0" };
    private LieuxMira() { }

    /** Mira va vers l'ouest, sa radio à la main ; sur « Averse », l'orage arrive pendant qu'elle parle. */
    static void route(Graphics2D g, double l, double t, EcranScene s) {
        String lieu = s.d.texte("lieu");
        boolean averse = lieu.equals("route"), trempe = averse && s.sortie && !s.d.a("sec");
        Partie.dessinerDecor(g, averse ? "desert" : lieu, l);
        Donnees m = Campagne.mission(s.id);
        if (lieu.equals("bouchon")) {   // (sauf celles qui seraient sous les pieds de Mira)
            List<Voitures.Voiture> v = Voitures.lire(m.de("voitures").de("liste"));
            v.removeIf(q -> Math.abs(q.part * l + Voitures.LONG / 2 - l * 0.5 - 32) < Voitures.LONG && Math.abs(q.ligne + 4 - 232) < 50);
            Voitures.dessiner(g, v, l, t);
        }
        if (lieu.equals("lotissement")) {   // debout à l'arrivée ; à la sortie, ce qu'il en reste
            List<Murets.Muret> murs = Murets.lire(m.de("murets").de("liste"), 3);
            int[] restes = { 0, 2, 0, 1, 0, 3, 0 };
            if (s.sortie) for (int k = 0; k < murs.size(); k++) murs.get(k).pv = restes[k % 7];
            Murets.dessiner(g, murs, l);
        }
        if (trempe) {
            teinte(g, 0x281E16, 0.16); rect(g, 0, 0, l, 400);
            alpha(g, 0.6);
            for (int k = 0; k < 7; k++) {
                double x = Decors.hasard(k) * l, y = 70 + Decors.hasard(k + 20) * 280, r = 18 + Decors.hasard(k + 40) * 24;
                couleur(g, "#5a4c3a"); ovale(g, x, y, r * 0.5 + 2, r * 0.17 + 1);
                couleur(g, "#8a9ca4"); ovale(g, x, y, r * 0.5, r * 0.17);
            }
            alpha(g, 1);
        }
        double fin = Math.round(l * 0.5), y = 168, a = s.sortie ? 1 : Math.min(1, t / 2.6), x = Math.round(l + 10 + (fin - l - 10) * a);
        boolean seRetourne = s.d.de("seRetourne").vide() || s.d.a("seRetourne"), ouest = s.sortie || !seRetourne || s.ligne() < s.nombreLignes() - 1;
        teinte(g, 0x1A1814, 0.3); rect(g, x + 18, y + 60, 30, 4);
        Decors.perso(g, Perso.MIRA, a < 1, x, y - s.saute(Orateur.MIRA), ouest, t);
        if (a >= 1) {
            motif(g, x + (ouest ? 38 : 20), y, "0,30,6,9,3a3e2c 2,24,1,6,22251a");
            rect(g, x + (ouest ? 39 : 21), y + 32, 2, 2, s.bouche(Orateur.SERGENT_RADIO) ? "#7cff5a" : "#2c4a22");
        }
        if (!averse) return;
        if (s.sortie) { if (trempe) arcEnCiel(g, l); return; }
        orage(g, l, t, s);
    }
    private static void arcEnCiel(Graphics2D g, double l) {
        trait(g, 4);
        alpha(g, 0.32);
        for (int k = 0; k < 6; k++) { double r = 120 - k * 4; couleur(g, ARC_EN_CIEL[k]); g.draw(new Arc2D.Double(l * 0.78 - r, 150 - r, 2 * r, 2 * r, 14.4, 151.2, Arc2D.OPEN)); }
        alpha(g, 1);
    }
    private static void orage(Graphics2D g, double l, double t, EcranScene s) {
        double sombre = Math.min(1, 0.15 + 0.85 * (s.ligne() + 1) / s.nombreLignes()), pluie = Monde.borner(s.depuis("pluie") / 1.5, 0, 1), eclair = s.depuis("tonnerre");
        teinte(g, 0x141622, 0.22 * sombre);
        for (int k = 0; k < 6; k++) ovale(g, ((Decors.hasard(k) * (l + 400) - t * (14 + k * 3)) % (l + 400) + l + 400) % (l + 400) - 200, 60 + k * 52, 110 + Decors.hasard(k + 9) * 60, 34 + Decors.hasard(k + 5) * 14);
        teinte(g, 0x121828, 0.12 + 0.3 * sombre + 0.08 * pluie); rect(g, 0, 0, l, 400);
        if (pluie > 0) Orage.gouttes(g, l, 400, t, (int) Math.round(200 * pluie));
        if (eclair >= 0 && eclair < 0.45) { teinte(g, 0xEEF4FF, Confort.doux(0.55 * (1 - eclair / 0.45))); rect(g, 0, 0, l, 400); }
    }

    /** Le Commandant à son bureau, la radio qui grésille, et Mira, assise sur une caisse, qui astique Ginette. */
    static void caserne(Graphics2D g, double l, double t, EcranScene s) {
        Partie.dessinerDecor(g, "caserne", l);
        Decors.poser(g, Images.une("campagne/commandant/" + (s.bouche(Orateur.COMMANDANT) ? "parle" : "repos")), 64, 150 + Math.round((Math.sin(t * 1.2) + 1) / 2));
        Decors.bureau(g, s.bouche(Orateur.SERGENT_RADIO));
        double x = Math.round(l - 170), y = 252, saut = s.saute(Orateur.MIRA);
        teinte(g, 0x1A1814, 0.3); rect(g, x + 4, y + 62, 40, 4);
        motif(g, x, y, "6,43,30,21,9a7646 6,43,30,1,b89262 35,43,1,21,6e5230 7,47,28,1,866438 7,52,28,1,866438 7,57,28,1,866438 7,62,28,1,866438 7,50,28,5,b8342a");
        assise(g, "assise", x, y - saut, t);
        AffineTransform avant = g.getTransform();
        g.translate(x + 20, y + 33 - saut);   // contre son ventre, qu'elle cache
        g.scale(0.85, 0.85);
        Decors.bombe(g, 0, 0, t);
        g.setTransform(avant);
        assise(g, !s.parle(Orateur.MIRA) && (int) (t * 6) % 2 == 1 ? "assise-bras2" : "assise-bras1", x, y - saut, t);   // le chiffon tourne
        if (s.ligne() == 2) motif(g, x + 31, Math.round(y + 18 - t * 16 % 16), "0,0,2,2,f07ab0 4,0,2,2,f07ab0 0,2,6,2,f07ab0 2,4,2,2,f07ab0");   // un cœur pour Ginette
    }
    private static void assise(Graphics2D g, String nom, double x, double y, double t) {
        Tenue tenue = Tenue.portee(Perso.MIRA);
        Decors.poser(g, Tenue.filtrer(tenue, Images.une(Tenue.dossier(Perso.MIRA, tenue) + nom), t), x, y);
    }
}
