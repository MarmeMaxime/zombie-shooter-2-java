package jeu.camp;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import jeu.base.Dessin;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.campagne.Decors;
import jeu.ecrans.Habitants;
import jeu.partie.Orateur;
import jeu.persos.Perso;
import jeu.persos.Tenue;

/** Ceux qui sont dans la tente où l'on est : ils y marchent, y entrent et en sortent en même temps que dans le camp. */
final class Presents {
    /** Quelqu'un ; perso nul : le Sergent. habitant : celui du camp (null : il n'est venu que pour la visite). */
    static final class Present {
        final Perso perso;
        final Habitants.Habitant habitant;
        double x, y;                                  // son milieu et ses pieds, dans le monde
        private double cible, attente = Monde.hasard(1, 4), temps;
        private boolean aGauche, sort;
        Present(Perso perso, Habitants.Habitant habitant, double x) { this.perso = perso; this.habitant = habitant; this.x = cible = x; y = Monde.hasard(SOL - 8, SOL); }
        Orateur orateur() { return perso == null ? Orateur.SERGENT : Orateur.valueOf(perso.name()); }
        private boolean marche() { return Math.abs(cible - x) > 0.5; }
    }
    /** Un pixel d'eux vaut un pixel de la tente. */
    static final double TAILLE = 64 * Tente.PIXEL;
    private static final double SOL = 328, DEHORS = 70, PAS = 0.135, DELAI = 1, PIEDS = 18;   // PIEDS : leur arme prend de la place devant eux
    private static final int MARGE = 32;

    private final List<Present> la = new ArrayList<>();
    private final Habitants habitants;
    private Tente tente;
    private Visite visite;                            // la scène en cours, ou null
    private double delai;

    Presents(Habitants habitants) { this.habitants = habitants; }
    List<Present> tous() { return la; }
    boolean contient(Perso p) { return la.stream().anyMatch(q -> q.perso == p); }

    /** On vient d'entrer dans cette tente. */
    void installer(Tente t) {
        tente = t;
        la.clear();
        visite = Visite.tirer(t);
        delai = DELAI;
        if (visite == null) { for (Habitants.Habitant h : habitants.dedans(t)) la.add(new Present(h.perso, h, Monde.largeur * Monde.hasard(0.15, 0.85))); return; }
        // Pour une scène, il n'y a qu'eux, à gauche : la boîte de dialogue prend la droite
        for (Habitants.Habitant h : habitants.dedans(t)) h.dehors();
        for (Orateur o : visite.qui()) {
            Perso p = Visite.perso(o);
            Present q = new Present(p, p == null ? null : habitants.inviter(p, t), Monde.largeur * (la.isEmpty() ? 0.12 : 0.38));
            q.aGauche = !la.isEmpty();
            la.add(q);
        }
    }
    /** La scène à jouer maintenant, une seule fois ; null s'il n'y en a pas. */
    Visite aJouer(double dt) {
        if (visite == null || (delai -= dt) > 0) return null;
        Visite v = visite;
        visite = null;
        return v;
    }
    /** immobiles : quelqu'un parle, on l'écoute. */
    void avancer(double dt, boolean immobiles) {
        for (Present q : la) q.temps += dt;
        if (immobiles || visite != null) { for (Present q : la) if (q.habitant != null) q.habitant.rester(); return; }
        for (Habitants.Habitant h : habitants.dedans(tente)) if (la.stream().noneMatch(q -> q.habitant == h)) la.add(new Present(h.perso, h, Math.random() < 0.5 ? -DEHORS : Monde.largeur + DEHORS));
        for (Present q : la) {
            if (!q.sort && (q.habitant == null || q.habitant.dans() != tente)) { q.sort = true; q.cible = q.x < Monde.largeur / 2 ? -DEHORS : Monde.largeur + DEHORS; }
            if (!q.marche()) {
                if ((q.attente -= dt) > 0) continue;
                q.attente = Monde.hasard(2, 6);
                q.cible = Monde.largeur * Monde.hasard(0.12, 0.88);
                q.temps = 0;
            }
            double d = q.cible - q.x, pas = 52 * (q.perso == null ? 1 : q.perso.vitesse) * dt;
            q.aGauche = d < 0;
            q.x += Math.abs(d) < pas ? d : Math.signum(d) * pas;
        }
        la.removeIf(q -> q.sort && !q.marche());
    }

    /** ombre : la lumière de la tente (null : rien à assombrir) ; bouche : celui dont les lèvres bougent, ou null. */
    void dessiner(Graphics2D g, double t, Color ombre, Orateur bouche, boolean immobiles) {
        la.sort(Comparator.comparingDouble(q -> q.y));
        for (Present q : la) {
            boolean marche = q.marche() && !immobiles;
            BufferedImage i = Images.vide(64 + 2 * MARGE, 64 + 2 * MARGE);
            Graphics2D d = i.createGraphics();
            if (q.perso == null) Decors.sergent(d, MARGE, MARGE - (marche ? Math.round(2 * Math.abs(Math.sin(q.temps * 12))) : 0), t, false, bouche == Orateur.SERGENT);
            else {
                Tenue tenue = Tenue.portee(q.perso);
                Tenue.Sprites s = Tenue.sprites(q.perso, tenue);
                double buste = marche ? 0 : Math.sin(t * Math.PI * 1.2 + q.perso.ordinal()) > 0.2 ? 1 : 0;
                Tenue.dessiner(d, tenue, marche ? s.marche()[(int) (q.temps / PAS) % 8] : s.arret(), MARGE, MARGE, 64, buste, t);
            }
            if (ombre != null) { d.setComposite(AlphaComposite.SrcAtop); d.setColor(ombre); d.fillRect(0, 0, i.getWidth(), i.getHeight()); }
            d.dispose();
            Dessin.couleur(g, "#000000"); Dessin.alpha(g, 0.28); Dessin.ovale(g, q.x, q.y, 30, 6); Dessin.alpha(g, 1);
            double cote = TAILLE + 2 * MARGE * Tente.PIXEL, x = Math.round(q.x - cote / 2 + (q.perso == null ? 0 : q.aGauche ? -PIEDS : PIEDS)), y = Math.round(q.y - TAILLE + 4 - MARGE * Tente.PIXEL);
            if (q.aGauche) g.drawImage(i, (int) (x + cote), (int) y, (int) -cote, (int) cote, null); else g.drawImage(i, (int) x, (int) y, (int) cote, (int) cote, null);
        }
    }
}
