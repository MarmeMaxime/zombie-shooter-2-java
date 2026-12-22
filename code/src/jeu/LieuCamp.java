package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;

/** Le camp du Sergent : ceux qui y sont, le feu, la jeep, et la nuit. */
final class LieuCamp {
    private LieuCamp() { }

    static void dessiner(Graphics2D g, double l, double t, EcranScene s) {
        Donnees d = s.d;
        int etape = d.de("etape").vide() ? Campagne.etape() : (int) d.nombre("etape");
        Decors.camp(g, l, etape);
        if (d.a("breche")) breche(g, t); else Decors.feu(g, t);
        double a = d.a("jeep") ? Math.min(1, t / 2.4) : 1, jx = -110 + (Decors.JEEP_X + 110) * (1 - Math.pow(1 - a, 3));
        Decors.poser(g, Decors.JEEP, jx, Decors.JEEP_Y + (a < 1 ? Math.round(Math.sin(t * 30)) : 0));

        Donnees q = d.de("sergent");
        boolean pyjama = q.a("pyjama"), parle = s.bouche(pyjama ? Orateur.SERGENT_PYJAMA : Orateur.SERGENT);
        double sort = q.a("sortDe") ? Math.min(1, t / 1.2) : 1, sx = q.nombre("sortDe") + (q.nombre("x") - q.nombre("sortDe")) * sort;
        if (sort < 1) Decors.poser(g, Decors.sergent(pyjama, parle), sx, q.nombre("y") + Math.round(Math.abs(Math.sin(t * 12))));   // il trottine
        else Decors.sergent(g, q.nombre("x"), q.nombre("y"), t, pyjama, parle);
        double branche = s.depuis("branche");
        if (s.bouche(Orateur.LABO) || branche > 0.3) Decors.poser(g, Images.une("campagne/labo/porte-allumee"), Decors.LABO_X, Decors.LABO_Y);

        q = d.de("soldat");
        if (t > q.nombre("apparait")) Decors.perso(g, Perso.SOLDAT, false, q.nombre("x") + (Math.sin(t * 0.9) > 0.6 ? 1 : 0), q.nombre("y") + Math.round((Math.sin(t * 1.7 + 1) + 1) / 2), false, t);
        q = d.de("brutus");
        if (!q.vide()) Decors.perso(g, Perso.BRUTUS, false, q.nombre("x"), q.nombre("y") + (s.parle(Orateur.BRUTUS) ? Math.round(Math.abs(Math.sin(t * 8))) : Math.round((Math.sin(t * 1.3) + 1) / 2)), !q.a("versDroite"), t);
        q = d.de("mira");
        if (!q.vide()) {
            double x = arrivee(q, t);
            Decors.perso(g, Perso.MIRA, x != q.nombre("x"), x, q.nombre("y") - s.saute(Orateur.MIRA), !q.a("versDroite"), t);
        }
        q = d.de("lassie");
        if (!q.vide()) lassie(g, q, t, s);
        q = d.de("albert");
        if (!q.vide()) Decors.poser(g, Images.une("campagne/albert/" + (s.bouche(Orateur.ALBERT) ? "parle" : "repos")), q.nombre("x"), q.nombre("y") + Math.round((Math.sin(t * 1.1 + 2) + 1) / 2));
        q = d.de("lanterne");
        if (!q.vide()) {
            motif(g, q.nombre("x"), q.nombre("y"), "0,-6,1,3,2a2a2a -2,-3,5,1,2a2a2a -2,2,5,1,2a2a2a");
            rect(g, q.nombre("x") - 1, q.nombre("y") - 2, 3, 4, Math.sin(t * 9) > -0.8 ? "#ffd060" : "#e0a040");
        }
        if (!d.a("nuit")) return;
        double vacille = 1 + Math.sin(t * 7) * 0.05 + Math.sin(t * 13) * 0.03;
        List<double[]> lumieres = new ArrayList<>(List.of(new double[] { Decors.FEU_X, Decors.FEU_Y - 6, 110 * vacille, 0.95 }, new double[] { Decors.LABO_X + 58, Decors.LABO_Y + 6, 14, 0.6 }));
        if (!q.vide()) lumieres.add(new double[] { q.nombre("x"), q.nombre("y"), 46 * vacille, 0.8 });
        if (etape >= 5) for (double[] a5 : Decors.ampoules()) lumieres.add(new double[] { a5[0] + 1, a5[1] + 2, 16, 0.75 });
        Nuit.voile(g, l, 0.86, lumieres);
    }
    /** Celui qui arrive à pied : où il en est. */
    private static double arrivee(Donnees q, double t) { double de = q.nombre("depuis"), x = q.nombre("x"); return t >= 2.6 ? x : Math.round(de + (x - de) * t / 2.6); }

    private static void lassie(Graphics2D g, Donnees q, double t, EcranScene s) {
        double x = arrivee(q, t), y = q.nombre("y");
        boolean marche = x != q.nombre("x"), droite = q.a("versDroite") && !marche;
        Decors.perso(g, Perso.LASSIE, marche, x, y - s.saute(Orateur.LASSIE), !droite, t);
        double tasse = s.depuis("tasse"), branche = s.depuis("branche");
        if (tasse >= 0) {   // sa tasse : son nom dessus, un petit camion, et la vapeur
            double tx = x + 8, ty = y + 32 - Math.round(Math.max(0, 1 - tasse / 0.3) * 8);
            motif(g, tx, ty, "-1,-1,12,12,2a1c14 -4,1,4,7,2a1c14 -3,2,2,5,f4efe2 0,0,10,10,f4efe2 0,0,10,1,5a3418 1,3,7,1,2a50c8 2,6,4,2,c8382c 6,7,2,1,c8382c 2,8,1,1,1a1a1a 6,8,1,1,1a1a1a");
            teinte(g, 0xffffff, 0.45);
            for (int k = 0; k < 4; k++) rect(g, Math.round(tx + 4 + Math.sin(t * 3 + k) * 2), ty - 3 - k * 3, 2, 2);
        }
        if (branche >= 0 && branche < 1.6) Decors.arc(g, x + (droite ? 46 : 18), y + 30, Decors.LABO_X + 40, Decors.LABO_Y + 34, t, branche < 1.2 ? 1 : 1 - (branche - 1.2) / 0.4);
    }
    /** Le mur éventré, des sacs éparpillés, et le camion garé sur le feu de camp. */
    private static void breche(Graphics2D g, double t) {
        double b = Decors.CAMP_BORD;
        rect(g, b - 18, 286, 34, 74, "#b28456");
        teinte(g, 0x7E5634, 0.5);
        for (int y = 290; y < 356; y += 6) rect(g, b - 16 + y % 12, y, 3, 2);
        for (double[] q : new double[][] { { -40, 300 }, { -52, 318 }, { 18, 296 }, { 24, 330 }, { -30, 342 }, { 6, 352 } }) {
            teinte(g, 0x5A3420, 0.3); rect(g, b + q[0] + 3, q[1] + 4, 12, 3);
            motif(g, b + q[0], q[1], "0,0,12,6,b9a578 0,0,12,1,d6c49a 0,5,12,1,8a7a54");
        }
        AffineTransform avant = g.getTransform();
        g.translate(Decors.FEU_X - 70, Decors.FEU_Y - 92);
        g.rotate(-0.06);
        Decors.poser(g, Decors.CAMION, 0, 0);
        g.setTransform(avant);
        teinte(g, 0xA0A0A0, 0.5);
        for (int k = 0; k < 4; k++) rect(g, Math.round(Decors.FEU_X + 30 + Math.sin(t * 2 + k) * 3), Math.round(Decors.FEU_Y - 30 - (t * 12 + k * 9) % 36), 3, 3);
    }
}
