package jeu.miseajour;

import static jeu.base.Dessin.*;
import jeu.ecrans.Ui;
import jeu.progression.Progres;

/** Ce que le joueur voit d'une mise à jour qui arrive. */
public final class PanneauMiseAJour {
    private static String annoncee = "";          // ce que le bandeau doré a déjà dit
    private static double vu;                    // la barre avance doucement vers le vrai pourcentage, sans jamais le dépasser
    private static long derniere;

    /** À chaque image : prévient quand elle arrive, puis quand elle est prête ; dans le menu, un panneau montre où elle en est. */
    public static void dessiner(Ui ui, boolean menu) {
        MiseAJour.Avancee a = MiseAJour.avancee;
        long t = System.nanoTime();
        double dt = Math.min(0.05, (t - derniere) / 1e9);
        derniere = t;
        if (a == null) { vu = 0; return; }
        vu = Math.min(a.pour(), vu + 60 * dt);
        boolean prete = a.prete() && vu >= 100;
        String dire = a.version() + (prete ? " prête" : " arrive");
        if (!annoncee.equals(dire)) {
            annoncee = dire;
            Progres.annoncer(prete ? "✅ Mise à jour " + a.version() + " prête : relance le jeu pour l'installer" : "⬇ Mise à jour " + a.version() + " : elle se télécharge pendant que tu joues");
        }
        if (!menu) return;
        double l = 188, x = ui.l - l - 12, y = 70;   // sous les boutons du coin, loin de la barre du menu
        teinte(ui.g, 0x0C0A0E, 0.8);
        rect(ui.g, x, y, l, 42);
        ui.cadre(x, y, l, 42, 1.5, prete ? "#7dff6a" : Ui.OR);
        ui.gauche("Mise à jour " + a.version(), x + 9, y + 15, 11.5, true, prete ? "#7dff6a" : Ui.OR);
        if (!prete) ui.droite((int) vu + " %", x + l - 9, y + 15, 11.5, true, Ui.BLANC);
        barre(ui, x + 9, y + 20, l - 18, 7);
        ui.gauche(prete ? "Prête : relance le jeu" : "Téléchargement en cours…", x + 9, y + 37, 9.5, false, "#cccccc");
    }
    /** La barre de chargement (rien, si aucune version n'arrive). */
    public static void barre(Ui ui, double x, double y, double l, double h) {
        MiseAJour.Avancee a = MiseAJour.avancee;
        if (a == null) return;
        rect(ui.g, x, y, l, h, "#3a3640");
        rect(ui.g, x, y, l * vu / 100, h, a.prete() && vu >= 100 ? "#4fbf3f" : Ui.OR);
    }
    private PanneauMiseAJour() { }
}
