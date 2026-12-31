package jeu.poker;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import jeu.base.Images;
import jeu.persos.Tenue;

/** L'attitude de chacun derrière la table, avec ce qui le trahit. Rien n'est expliqué : c'est au joueur de remarquer. */
final class Tics {
    private static final double DISCRET = 1.5;            // le geste du Soldat s'arrête bien avant celui des autres

    /** Dans la tenue qu'il porte ; Or massif, Fantôme et Arc-en-ciel sont des filtres sur ses images de base. */
    static void dessiner(Graphics2D g, Caractere c, String pose, double t, double x, double y, double l, double h) {
        Tenue tenue = c.perso == null ? null : Tenue.portee(c.perso);   // (le Sergent n'en a pas)
        String habit = tenue == null || tenue.perso() == null ? "" : tenue.id().substring(tenue.id().indexOf('_') + 1) + "/";
        BufferedImage i = Tenue.filtrer(tenue, Images.une("poker/joueurs/" + c.name().toLowerCase() + "/" + habit + pose), t);
        image(g, i, x, y, l, h);
        if (tenue != null && tenue.id().equals("fantome")) image(g, i, x, y, l, h);   // moins transparent que dehors : il faut pouvoir lire ses gestes
    }
    /** parle : il dit quelque chose en ce moment. */
    static String pose(Siege s, boolean fini, boolean gagne, boolean parle, double t) {
        if (gagne) return "gagne";
        if (!s.enMain()) return "couche";
        boolean bouche = (int) (t * 7) % 2 == 0;
        if (fini) return parle && bouche && s.qui != Caractere.SOLDAT ? "parle" : "repos";
        if (s.accuseur > 0) return "accuse";
        if (s.geste > (s.qui == Caractere.SOLDAT ? DISCRET : 0) && s.qui != Caractere.SERGENT) return "triche";
        if (parle && s.qui != Caractere.SOLDAT) return bouche ? "parle" : "repos";
        if (s.main > 0) return "mise";
        switch (s.qui) {
            case SERGENT -> { if (t % (s.tic ? 1.1 : 6) < 0.55) return "tic"; }          // il tire sur son cigare, plus ou moins souvent
            case MIRA, LASSIE -> { if (s.tic) return "tic"; }
            case BRUTUS -> { if (!s.tic && t % 2.6 < 1.5) return bouche ? "parle" : "repos"; }   // il marmonne tout le temps
            case SOLDAT -> { }
        }
        return s.regard > Partie.PREVENIR && (t + s.qui.ordinal() * 1.7) % 5 < 2.2 ? "regarde" : "repos";   // le nez dans ses cartes : il ne nous regarde pas
    }
    /** Ce que « dit » le Soldat au dernier tour, au-dessus de sa tête. */
    static void points(Graphics2D g, Siege s, double x, double y) {
        double l = s.tic ? 24 : 44;
        arrondi(g, x - l / 2 - 1.5, y - 1.5, l + 3, 17, 5, "#000000");
        arrondi(g, x - l / 2, y, l, 14, 4, "#f4efe0");
        for (int k = 0; k < (s.tic ? 3 : 6); k++) rect(g, x - l / 2 + 4.5 + k * 6 + (k > 2 ? 3 : 0), y + 8, 3, 3, "#1a1a1a");
    }
    private Tics() { }
}
