package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import jeu.Fenetre;
import jeu.base.Images;
import jeu.monstres.Espece;
import jeu.progression.Fiche;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Tous les monstres à gauche, la fiche de celui qu'on a choisi à droite. */
public class EcranBestiaire extends EcranListe {
    @Override protected Lieu lieu() { return Lieu.BUREAU; }
    private static final int COLONNES = 5;
    private static final double GAUCHE = 392, CASE = 70, ECART = 7;
    private final Set<String> nouveaux = new HashSet<>(Progres.liste("nouveautes"));
    private Fiche vue;
    private boolean ouvert;

    public EcranBestiaire(Fenetre f) {
        super(f);
        vue = Fiche.LISTE.stream().filter(this::nouveau).findFirst().orElse(Fiche.LISTE.stream().filter(Fiche::connue).findFirst().orElse(Fiche.LISTE.getFirst()));
        for (Fiche q : Fiche.LISTE) Progres.retirer("nouveautes", "monstre:" + q.espece().id());   // on les regarde : ils sont vus
        Sauvegarde.sauver();
    }
    private boolean nouveau(Fiche q) { return nouveaux.contains("monstre:" + q.espece().id()); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "BESTIAIRE"), x = ui.cx() - Ui.LARGE / 2;
        ui.bloc(x, y, GAUCHE, 32, Ui.BORD);
        ui.ajuste(Fiche.connues() + " / " + Fiche.LISTE.size() + " monstres découverts", x + 12, y + 21, 12.5, true, 230, "#8fe0b0", -1);
        ui.jauge(x + 250, y + 13, GAUCHE - 262, 7, Fiche.connues() / (double) Fiche.LISTE.size(), "#8fe0b0");
        liste(ui, x, y + 39, GAUCHE, Ui.HAUT - 39);
        fiche(ui, vue, x + GAUCHE + 8, y, Ui.LARGE - GAUCHE - 8);
    }
    @Override double contenu(Ui ui, double x, double y, double l) {
        double hauteur = (Fiche.LISTE.size() + COLONNES - 1) / COLONNES * (CASE + ECART) - ECART;
        if (!ouvert) { ouvert = true; defile = Math.max(0, Fiche.LISTE.indexOf(vue) / COLONNES * (CASE + ECART) - 80); }   // on arrive sur le premier nouveau
        for (int i = 0; i < Fiche.LISTE.size(); i++) {
            Fiche q = Fiche.LISTE.get(i);
            double cx = x + i % COLONNES * (CASE + ECART), cy = y + i / COLONNES * (CASE + ECART);
            boolean connue = q.connue(), boss = q.espece().estBoss();
            ui.tuile(cx, cy, CASE, CASE, q == vue, () -> { vue = q; nouveaux.remove("monstre:" + q.espece().id()); });
            if (boss && q != vue) ui.cadre(cx, cy, CASE, CASE, 1, "#8a3030");
            BufferedImage img = q.espece().marche[0];
            alpha(ui.g, connue ? 1 : 0.6);
            image(ui.g, connue ? img : Images.ombre(img), cx + 5, cy + 5, CASE - 10, CASE - 10);
            alpha(ui.g, 1);
            if (nouveau(q)) ui.pastille(cx + CASE - 8, cy + 8, temps());
        }
        return hauteur;
    }

    /* ---------- La fiche ---------- */
    private void fiche(Ui ui, Fiche q, double x, double y, double l) {
        Graphics2D g = ui.g;
        boolean connue = q.connue(), boss = q.espece().estBoss();
        ui.bloc(x, y, l, Ui.HAUT, Ui.BORD);
        rect(g, x + 1, y + 1, l - 2, 138, boss ? "#2a1212" : "#24261f");
        g.setPaint(new RadialGradientPaint((float) (x + l / 2), (float) y + 80, 170, new float[] { 0, 1 }, new Color[] { new Color(255, 255, 255, 28), new Color(0, 0, 0, 150) }));
        rect(g, x + 1, y + 1, l - 2, 138);
        teinte(g, 0, 0.35); ovale(g, x + l / 2, y + 126, 48, 7);
        BufferedImage[] pas = q.espece().marche;
        BufferedImage img = pas[(int) (temps() / q.espece().dureeImage) % pas.length];
        alpha(g, connue ? 1 : 0.7);
        image(g, connue ? img : Images.ombre(img), x + l / 2 - 62, y + 6, 124, 124);
        alpha(g, 1);
        ui.ajuste(connue ? q.nom() : "???", x + 14, y + 163, 17, true, l - 120, connue ? Ui.BLANC : "#888888", -1);
        if (boss || q.hardcore()) etiquette(ui, boss ? "BOSS" : "HARDCORE", x + l - 12, y + 150);
        rect(g, x + 14, y + 172, l - 28, 1, "#333333");
        if (!connue) {
            paragraphe(g, q.hardcore() ? "Pas encore rencontré. Il rôde en hardcore…" : q.espece() == Espece.DANSEUR ? "Pas encore rencontré. Il attend que le disco tourne…" : "Pas encore rencontré.", x + 14, y + 194, l - 28, 16, italique(12), "#999999", -1);
            return;
        }
        String conseil = "💡 " + q.conseil();
        double taille = 12, place = 134;
        int n = lignes(g, q.description(), l - 28, police(taille, false, 0)) + lignes(g, conseil, l - 28, police(taille, false, 0));
        while (taille > 9.5 && n * taille * 1.28 > place) { taille -= 0.5; n = lignes(g, q.description(), l - 28, police(taille, false, 0)) + lignes(g, conseil, l - 28, police(taille, false, 0)); }
        double suite = paragraphe(g, q.description(), x + 14, y + 191, l - 28, taille * 1.28, police(taille, false, 0), "#cccccc", -1);
        paragraphe(g, conseil, x + 14, suite + 5, l - 28, taille * 1.28, police(taille, false, 0), Ui.OR, -1);
        ui.gauche("Tués : " + EcranStats.nombre(Progres.tues(q.compte())), x + 14, y + Ui.HAUT - 10, 12, true, "#8fe0b0");
    }
    private static void etiquette(Ui ui, String t, double droite, double y) {
        double l = largeur(ui.g, t, police(9.6, true, 0)) + 12;
        ui.cadre(droite - l, y, l, 16, 1, Ui.ROUGE);
        ui.texte(t, droite - l / 2, y + 11.3, 9.6, true, "#ff6a6a");
    }
}
