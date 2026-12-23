package jeu;

import static jeu.Dessin.*;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Set;

class EcranBestiaire extends EcranListe {
    private final Set<String> nouveaux = Progres.liste("nouveautes");
    private boolean ouvert;

    EcranBestiaire(Fenetre f) {
        super(f);
        for (Fiche q : Fiche.LISTE) Progres.retirer("nouveautes", "monstre:" + q.espece().id());   // on les regarde : ils sont vus
        Sauvegarde.sauver();
    }
    private boolean nouveau(Fiche q) { return nouveaux.contains("monstre:" + q.espece().id()); }

    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.9);
        double y = ui.carte(640, 407, "BESTIAIRE", 41), x = ui.cx() - 300;
        ui.texte(Fiche.connues() + " / " + Fiche.LISTE.size() + " monstres découverts", ui.cx(), y + 66, 12.8, false, "#8fe0b0");
        liste(ui, x, y + 77.3, 600, 260);
        fermer(ui, x, y + 347.3);
    }
    @Override double contenu(Ui ui, double x, double y, double l) {
        Graphics2D g = ui.g;
        double debut = y;
        Font corps = police(11.5, false, 0), petite = police(10.9, false, 0);
        for (Fiche q : Fiche.LISTE) {
            boolean connue = q.connue(), boss = q.espece().estBoss();
            String conseil = "💡 " + q.conseil() + " · Tués : " + Progres.tues(q.compte());
            double lt = l - 90, h = Math.max(70, connue ? 38 + 15.5 * lignes(g, q.description(), lt, corps) + 13 * lignes(g, conseil, lt, petite) : 0);
            if (!ouvert && nouveau(q)) { defile = y - debut; ouvert = true; }   // on arrive sur le premier nouveau
            ui.ligne(x, y, l, h, boss ? "#1e1212" : "#151515", boss ? "#6a2a2a" : "#333333", null);
            if (!g.hitClip((int) x, (int) y - 1, (int) l, (int) h + 3)) { y += h + 6; continue; }   // plus haut ou plus bas que la liste
            BufferedImage img = q.espece().marche[0];
            rect(g, x + 9, y + 7, 56, 56, "#3a3a3a");
            rect(g, x + 10, y + 8, 54, 54, connue ? "#222222" : "#0b0b0b");
            alpha(g, connue ? 1 : 0.6);
            image(g, connue ? img : Images.ombre(img), x + 10, y + 8, 54, 54);
            alpha(g, 1);
            double tx = x + 76;
            String nom = connue ? q.nom() : "???";
            Font fn = police(13.6, true, 0);
            texte(g, nom, tx, y + 19, connue ? fn : fn.deriveFont(Font.BOLD | Font.ITALIC), connue ? "#ffffff" : "#777777", -1, null);
            double etiquette = tx + largeur(g, nom, fn) + 8;
            if (boss || q.hardcore()) etiquette = etiquette(ui, boss ? "BOSS" : "HARDCORE", etiquette, y + 9, false);
            if (nouveau(q)) etiquette(ui, "NOUVEAU", etiquette, y + 9, true);
            if (connue) {
                double suite = paragraphe(g, q.description(), tx, y + 37, lt, 15.5, corps, "#cccccc", -1);
                paragraphe(g, conseil, tx, suite, lt, 13, petite, Ui.OR, -1);
            } else texte(g, q.hardcore() ? "Pas encore rencontré. Il rôde en hardcore…" : q.espece() == Espece.DANSEUR ? "Pas encore rencontré. Il attend que le disco tourne…" : "Pas encore rencontré.", tx, y + 38, italique(11.5), "#777777", -1, null);
            y += h + 6;
        }
        ouvert = true;
        return y - debut - 6;
    }
    private static double etiquette(Ui ui, String t, double x, double y, boolean plein) {
        double l = largeur(ui.g, t, police(9.6, true, 0)) + 10;
        if (plein) rect(ui.g, x, y, l, 14, Ui.ROUGE); else ui.cadre(x, y, l, 14, 1, Ui.ROUGE);
        ui.gauche(t, x + 5, y + 10.3, 9.6, true, plein ? Ui.BLANC : "#ff6a6a");
        return x + l + 6;
    }
}
