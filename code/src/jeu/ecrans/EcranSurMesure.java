package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import jeu.Fenetre;
import jeu.modes.Bizarrerie;
import jeu.modes.SurMesure;
import jeu.monstres.Espece;
import jeu.partie.Partie;
import jeu.partie.Vertige;
import jeu.progression.Sauvegarde;

/** Les réglages de la partie sur mesure : le lieu, le moment, la vitesse, et qui vient. */
public final class EcranSurMesure extends Menu {
    private static final double CASE = 70, ECART = 5.5;
    public EcranSurMesure(Fenetre f) { super(f); }
    @Override public void retour() { f.montrer(new ChoixMode(f)); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "PARTIE SUR MESURE"), x = ui.cx() - Ui.LARGE / 2;
        SurMesure.Lieu lieu = SurMesure.lieu();
        boolean nuit = SurMesure.nuitChoisie();
        apercu(ui, lieu, nuit, x, y);
        int v = SurMesure.vitesse();
        reglage(ui, "Décor : " + lieu.nom(), x + 218, y, SurMesure::lieuSuivant);
        reglage(ui, nuit ? "Moment : la nuit" : "Moment : le jour", x + 218, y + 48, () -> Sauvegarde.ecrire("surmesure.nuit", !nuit));
        reglage(ui, "Vitesse des monstres : " + SurMesure.VITESSES[v], x + 218, y + 96, () -> Sauvegarde.ecrire("surmesure.vitesse", (v + 1) % SurMesure.VITESSES.length));

        ui.bloc(x, y + 146, Ui.LARGE, 150, Ui.BORD);
        ui.gauche("Qui vient ? Clique pour inviter ou renvoyer un monstre.", x + 10, y + 165, 12.5, true, Ui.OR);
        for (int i = 0; i < SurMesure.MONSTRES.size(); i++) monstre(ui, SurMesure.MONSTRES.get(i), x + 9 + i % 10 * (CASE + ECART), y + 174 + i / 10 * 60);
        ui.parDefaut();
        ui.bouton("JOUER", x, y + 304, 230, 44, 20, Ui.Style.PLEIN, () -> f.montrer(new EcranJeu(f, new SurMesure(f.perso, f.hardcore, Vertige.sousCafe()))));
        int regles = Bizarrerie.actives().size();
        ui.bouton(regles == 0 ? "RÈGLES BIZARRES" : "RÈGLES BIZARRES (" + regles + ")", x + 238, y + 304, 530, 26, 13, regles == 0 ? Ui.Style.CONTOUR : Ui.Style.CHOISI, () -> f.montrer(new EcranBizarre(f)));
        ui.ajuste("Rien que pour s'amuser : ni crânes, ni succès, ni défis, ni records.", x + 503, y + 345, 12, false, 530, "#aaaaaa", 0);
    }
    /** Un choix qui passe au suivant à chaque clic. */
    private static void reglage(Ui ui, String t, double x, double y, Runnable suivant) {
        boolean survol = ui.tuile(x, y, Ui.LARGE - 218, 42, false, suivant);
        ui.ajuste(t, x + 16, y + 26.5, 14.4, true, Ui.LARGE - 270, survol ? Ui.BLANC : "#dddddd", -1);
        ui.droite("▶", x + Ui.LARGE - 218 - 14, y + 26, 13, true, survol ? Ui.OR : "#888888");
    }
    /** Le décor en petit. */
    private static void apercu(Ui ui, SurMesure.Lieu lieu, boolean nuit, double x, double y) {
        Graphics2D g = ui.g;
        AffineTransform avant = g.getTransform();
        Shape decoupe = g.getClip();
        g.clip(new Rectangle2D.Double(x, y, 210, 138));
        g.translate(x, y);
        g.scale(0.35, 0.35);
        Partie.dessinerDecor(g, lieu.id(), 600);
        g.setTransform(avant);
        if (nuit) { teinte(g, 0x060A1C, 0.75); rect(g, x, y, 210, 138); }
        g.setClip(decoupe);
        ui.cadre(x, y, 210, 138, 1, "#777777");
    }
    private void monstre(Ui ui, Espece e, double x, double y) {
        boolean connu = SurMesure.connu(e), pris = SurMesure.pris(e), survol = ui.zone(x, y, CASE, 54, connu, connu ? () -> SurMesure.basculer(e) : null);
        rect(ui.g, x, y, CASE, 54, pris ? Ui.CHOISI : "#141414");
        ui.cadre(x, y, CASE, 54, 2, survol && connu ? Ui.BLANC : pris ? Ui.OR : "#3a3a3a");
        if (!connu) { ui.texte("?", x + CASE / 2, y + 34, 20, true, "#555555"); return; }
        alpha(ui.g, pris ? 1 : 0.3);
        image(ui.g, e.marche[0], x + CASE / 2 - 24, y + 3, 48, 48);
        alpha(ui.g, 1);
    }
}
