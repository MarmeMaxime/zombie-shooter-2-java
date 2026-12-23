package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;

/** Les réglages de la partie sur mesure : le lieu, le moment, la vitesse, et qui vient. */
final class EcranSurMesure extends Menu {
    private static final double CASE = 62, ECART = 4.75;
    EcranSurMesure(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new ChoixMode(f)); }

    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.8);
        double y = ui.carte(660, 378, "PARTIE SUR MESURE", 38), x = ui.cx() - 298;
        SurMesure.Lieu lieu = SurMesure.lieu();
        boolean nuit = SurMesure.nuitChoisie();
        apercu(ui, lieu, nuit, x, y + 66);
        int v = SurMesure.vitesse();
        ui.bouton("Décor : " + lieu.nom(), x + 168, y + 66, 428, 30, 14.4, Ui.Style.CONTOUR, SurMesure::lieuSuivant);
        ui.bouton(nuit ? "Moment : la nuit" : "Moment : le jour", x + 168, y + 102, 428, 30, 14.4, Ui.Style.CONTOUR, () -> Sauvegarde.ecrire("surmesure.nuit", !nuit));
        ui.bouton("Vitesse des monstres : " + SurMesure.VITESSES[v], x + 168, y + 138, 428, 30, 14.4, Ui.Style.CONTOUR, () -> Sauvegarde.ecrire("surmesure.vitesse", (v + 1) % SurMesure.VITESSES.length));

        ui.gauche("Qui vient ? Clique pour inviter ou renvoyer un monstre.", x, y + 189, 12.5, true, Ui.OR);
        for (int i = 0; i < SurMesure.MONSTRES.size(); i++) monstre(ui, SurMesure.MONSTRES.get(i), x + i % 9 * (CASE + ECART), y + 198 + i / 9 * 54);
        ui.texte("Rien que pour s'amuser : ni crânes, ni succès, ni défis, ni records.", ui.cx(), y + 318, 11.5, false, "#999999");
        ui.parDefaut();
        ui.bouton("JOUER", x, y + 326, 194, 40, 17.6, Ui.Style.PLEIN, () -> f.montrer(new EcranJeu(f, new SurMesure(f.perso, f.hardcore, Vertige.sousCafe()))));
        int regles = Bizarrerie.actives().size();
        ui.bouton(regles == 0 ? "RÈGLES BIZARRES" : "RÈGLES BIZARRES (" + regles + ")", x + 201, y + 326, 194, 40, 13, regles == 0 ? Ui.Style.CONTOUR : Ui.Style.PLEIN, () -> f.montrer(new EcranBizarre(f)));
        ui.bouton("RETOUR", x + 402, y + 326, 194, 40, 17.6, Ui.Style.CONTOUR, this::retour);
    }
    /** Le décor en petit. */
    private static void apercu(Ui ui, SurMesure.Lieu lieu, boolean nuit, double x, double y) {
        Graphics2D g = ui.g;
        AffineTransform avant = g.getTransform();
        Shape decoupe = g.getClip();
        g.clip(new Rectangle2D.Double(x, y, 153, 102));
        g.translate(x, y);
        g.scale(0.255, 0.255);
        Partie.dessinerDecor(g, lieu.id(), 600);
        g.setTransform(avant);
        if (nuit) { teinte(g, 0x060A1C, 0.75); rect(g, x, y, 153, 102); }
        g.setClip(decoupe);
        ui.cadre(x, y, 153, 102, 2, "#777777");
    }
    private void monstre(Ui ui, Espece e, double x, double y) {
        boolean connu = SurMesure.connu(e), pris = SurMesure.pris(e), survol = ui.zone(x, y, CASE, 50, connu, connu ? () -> SurMesure.basculer(e) : null);
        rect(ui.g, x, y, CASE, 50, pris ? "#33290f" : "#141414");
        ui.cadre(x, y, CASE, 50, 2, survol && connu ? Ui.BLANC : pris ? Ui.OR : "#3a3a3a");
        if (!connu) { ui.texte("?", x + CASE / 2, y + 32, 20, true, "#555555"); return; }
        alpha(ui.g, pris ? 1 : 0.3);
        image(ui.g, e.marche[0], x + CASE / 2 - 22, y + 3, 44, 44);
        alpha(ui.g, 1);
    }
}
