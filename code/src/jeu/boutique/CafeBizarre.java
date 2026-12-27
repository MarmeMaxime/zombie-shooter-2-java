package jeu.boutique;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import jeu.Fenetre;
import jeu.base.Son;
import jeu.camp.Tente;
import jeu.ecrans.Menu;
import jeu.ecrans.Ui;
import jeu.progression.Sauvegarde;

/** L'avertissement, avant de boire le café périmé de Monsieur Andrée. */
class CafeBizarre extends Menu {
    private final EcranCaisses boutique;
    private final Andree andree = new Andree();
    private double dt;

    CafeBizarre(Fenetre f, EcranCaisses boutique) {
        super(f);
        this.boutique = boutique;
        andree.dire("Celui-là ? Il était déjà périmé avant la fin du monde. Croyez-moi, ce n'est pas une bonne idée.");
    }
    @Override public void dessinerFond(Graphics2D g, double dt) { super.dessinerFond(g, dt); this.dt = dt; }
    @Override public void retour() { f.montrer(boutique); boutique.dire("Voilà une décision raisonnable. On en prend peu, dans ma boutique."); }
    private void boire() {
        Tente.cafeBu();
        Sauvegarde.ecrire("sousCafe", true);
        Son.effet("danseur");
        f.montrer(boutique);
        boutique.dire("Vous l'aurez voulu. J'ai l'antidote derrière le comptoir : il suffira de me le demander.");
    }
    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.92);
        double y = ui.carte(560, 414, "LE CAFÉ BIZARRE", 51, 24, "#b070ff", Ui.ROUGE, "#333333"), x = ui.cx() - 248;
        andree.dessiner(ui, x, y + 82, 72, 412, dt);
        arrondi(ui.g, x, y + 164, 496, 112, 6, "#ffb84d");
        arrondi(ui.g, x + 1, y + 165, 494, 110, 5, "#312a1f");
        paragraphe(ui.g, "⚠ L'écran tangue et ondule, et des lumières de toutes les couleurs bougent sans arrêt. Cela peut donner la nausée. À éviter si tu es sensible aux lumières ou si tu as vite le mal des transports.",
            ui.cx(), y + 189, 470, 18.2, police(15.2, false, 0), "#ffd890", 0);
        paragraphe(ui.g, "Toutes tes parties se joueront ainsi, avec les règles du Hardcore. Pour que ça s'arrête : demande l'antidote à Monsieur Andrée.",
            ui.cx(), y + 298, 490, 18.2, police(15.2, false, 0), "#e8e4da", 0);
        ui.bouton("BOIRE QUAND MÊME", x, y + 350, 244, 36.3, 14.4, Ui.Style.CONTOUR, this::boire);
        ui.parDefaut();
        ui.bouton("NON, MERCI", x + 252, y + 350, 244, 36.3, 14.4, Ui.Style.CONTOUR, this::retour);
    }
}
