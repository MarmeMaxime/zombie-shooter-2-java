package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import jeu.Fenetre;
import jeu.base.Boite;
import jeu.base.Monde;
import jeu.camp.EcranTente;
import jeu.camp.Tente;

/** Un écran posé sur le camp : on peut parler à ceux qui s'y promènent, et entrer dans les tentes. */
public abstract class SurCamp extends Menu {
    protected SurCamp(Fenetre f) { super(f); }
    @Override protected Lieu lieu() { return null; }
    /** Où est le camp dans l'écran (0 : contre le bord gauche). */
    protected double decalage() { return -FondMenu.recul(); }
    @Override public void dessinerFond(Graphics2D g, double dt) { avancer(dt); f.fond.dessiner(g, dt, f.perso, decalage()); }

    /** À côté des boutons : c'est le décor qu'on touche, et il réagit. */
    @Override public void clic(double x, double y) {
        double k = f.ui.l / Monde.largeur;
        f.fond.toucher(x / k, (y - f.ui.cy()) / k + Monde.HAUTEUR / 2, decalage());
    }

    private final List<Boite> portes = new ArrayList<>();   // où l'on clique pour entrer dans les tentes
    /** Ceux qui se promènent dans le camp, derrière : un clic, et ils répondent. droite : jusqu'où leur bulle peut aller ; libre : ce que les panneaux laissent voir. */
    protected final void habitants(Ui ui, double droite, Boite libre) {
        Habitants h = f.fond.habitants;
        double k = ui.l / Monde.largeur, dx = decalage();   // du décor à l'écran
        for (Habitants.Habitant r : h.tous()) {
            double x = (r.x + dx) * k, bas = ui.cy() + (r.y - Monde.HAUTEUR / 2) * k;
            if (h.parle != r && !libre.contient(x, bas - 30 * k)) continue;
            if (h.parle != r && portes.stream().anyMatch(b -> b.contient(x, bas - 30 * k))) continue;   // devant une tente, c'est elle qu'on vise
            if (ui.zone(x - 15 * k, bas - 60 * k, 30 * k, 60 * k, true, () -> h.parler(r)) && h.parle != r) etiquette(ui, r.nom(), r.couleur(), x, bas - 66 * k);
        }
        Habitants.Habitant q = h.parle;                        // la bulle en dernier, par-dessus les noms
        if (q != null) { double bas = ui.cy() + (q.y - Monde.HAUTEUR / 2) * k; bulle(ui, q, h.bulle, (q.x + dx) * k, bas - 60 * k, bas, droite); }
    }
    /** Les tentes où l'on peut entrer ; noms : leur nom reste affiché, et il se clique aussi.
     *  Dans libre seulement : ce que les panneaux cachent ne se clique pas. */
    protected final void tentes(Ui ui, boolean noms, Boite libre) {
        double k = ui.l / Monde.largeur, dx = decalage();
        portes.clear();
        for (Tente t : Tente.montees()) {
            Boite b = t.dehors;
            double haut = ui.cy() + (b.y() - Monde.HAUTEUR / 2) * k, m = (b.x() + b.l() / 2 + dx) * k, nom = noms ? Math.max(libre.y() + 14, haut - 8) : 0;
            double x0 = Math.max(libre.x(), (b.x() + dx) * k), x1 = Math.min(libre.x() + libre.l(), (b.x() + b.l() + dx) * k), y0 = Math.max(libre.y(), noms ? nom - 14 : haut), y1 = Math.min(libre.y() + libre.h(), haut + b.h() * k);
            if (x1 - x0 < 24 || y1 - y0 < 22) continue;
            portes.add(new Boite(x0, y0, x1 - x0, y1 - y0));
            boolean survol = ui.zone(x0, y0, x1 - x0, y1 - y0, true, () -> f.montrer(new EcranTente(f, t, this)));
            if (survol) { alpha(ui.g, 0.9); couleur(ui.g, Ui.OR); trait(ui.g, 2); ligne(ui.g, (b.x() + dx) * k - 3, haut + b.h() * k, m, haut - 3, (b.x() + b.l() + dx) * k + 3, haut + b.h() * k); alpha(ui.g, 1); }
            if (noms || survol) etiquette(ui, t.nom, survol ? Ui.OR : Ui.BLANC, noms ? m : Monde.borner(m, x0, x1), noms ? nom : Math.max(libre.y() + 14, haut - 8));
        }
    }
    /** Autre chose du camp qu'on ouvre d'un clic, son nom au-dessus. */
    protected final void porte(Ui ui, String nom, Boite b, Boite libre, Runnable action) {
        double k = ui.l / Monde.largeur, x = (b.x() + decalage()) * k, y = ui.cy() + (b.y() - Monde.HAUTEUR / 2) * k, haut = y - 22;
        if (!libre.contient(x + b.l() * k / 2, y)) return;
        boolean survol = ui.zone(x, haut, b.l() * k, b.h() * k + 22, true, action);
        if (survol) ui.cadre(x - 3, y - 3, b.l() * k + 6, b.h() * k + 6, 2, Ui.OR);
        etiquette(ui, nom, survol ? Ui.OR : Ui.BLANC, x + b.l() * k / 2, y - 8);
    }
    private static void etiquette(Ui ui, String nom, String couleur, double x, double y) {
        double l = largeur(ui.g, nom, police(12.8, true, 0)) + 16, x0 = Math.max(6, x - l / 2);
        teinte(ui.g, 0, 0.75);
        rect(ui.g, x0, y - 14, l, 20);
        ui.texte(nom, x0 + l / 2, y + 0.5, 12.8, true, couleur);
    }
    /** Sa réplique, au-dessus de lui ou à ses pieds : elle reste dans le camp, sans cacher ni le titre ni les boutons (quatre lignes au plus). */
    private static void bulle(Ui ui, Habitants.Habitant q, String texte, double x, double tete, double pieds, double droite) {
        Graphics2D g = ui.g;
        Font police = police(12, true, 0);
        double l = 214, h = 25 + 15 * lignes(g, texte, l - 18, police), x0 = Monde.borner(x - 60, 8, Math.max(8, droite - l)), haut = ui.cy() - 141;
        boolean dessous = tete - h - 8 < haut && pieds + 10 + h < ui.cy() + 148;
        double y0 = dessous ? pieds + 10 : Math.max(haut, tete - h - 8), p = Monde.borner(x, x0 + 14, x0 + l - 14), base = dessous ? y0 + 1 : y0 + h - 1;
        couleur(g, "#000000");
        Path2D.Double pointe = new Path2D.Double();
        pointe.moveTo(p - 8, base); pointe.lineTo(p + 8, base); pointe.lineTo(p, base + (dessous ? -9 : 9)); pointe.closePath();
        g.fill(pointe);
        rect(g, x0, y0, l, h);
        rect(g, x0 + 2, y0 + 2, l - 4, h - 4, "#f4efe0");
        rect(g, x0 + 2, y0 + 2, l - 4, 16, "#2a2a2a");
        ui.gauche(q.nom(), x0 + 9, y0 + 14, 11.2, true, q.couleur());
        paragraphe(g, texte, x0 + 9, y0 + 31, l - 18, 15, police, "#1a1a1a", -1);
    }
}
