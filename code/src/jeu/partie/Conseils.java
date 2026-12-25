package jeu.partie;

import jeu.commandes.Commande;
import jeu.monstres.Espece;
import jeu.progression.Fiche;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Pendant une vraie partie, le Sergent explique chaque nouveauté, une seule fois (réglable dans les options). */
public final class Conseils {
    public static boolean actifs = true;

    private static void dire(Partie p, String cle, String message) {
        if (p.dialogue == null || p.dialogue.ouvert() || p.scenario != null || !actifs || !p.enCours || !Progres.ajouter("conseilsVus", cle)) return;
        Sauvegarde.sauver();
        p.dialogue.dire(Orateur.SERGENT, message, "Compris, sergent !", null);
    }
    public static void monstre(Partie p, Espece e) {
        if (e == Espece.NORMAL) return;
        for (Fiche f : Fiche.LISTE) if (f.espece() == e) dire(p, "monstre_" + e.id(), f.nom() + " en approche ! " + f.conseil());
    }
    public static void pouvoirPret(Partie p) { dire(p, "pouvoir", "Ta jauge ★ est pleine ! Lance ton pouvoir avec [" + Commande.POUVOIR.libelle() + "]."); }
    static void scoreVert(Partie p) { if (p.vagues == null && p.viePossible()) dire(p, "vie", "Ton score est vert : [" + Commande.VIE.libelle() + "] pour acheter une vie."); }

    private Conseils() { }
}
