package jeu;

import static jeu.Dessin.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Télécharger, importer (aussi depuis la version navigateur) ou revenir en arrière. */
class EcranSauvegarde extends EcranListe {
    private String message = "", couleur = Ui.BLANC, question = "";
    private Runnable oui;
    private List<Sauvegarde.Point> points = Sauvegarde.points();

    EcranSauvegarde(Fenetre f) { super(f); }

    private static String resume(Properties d) {
        String tenues = d.getProperty("tenues", "");
        return nombre(d, "cranes") + " 💀 · " + (tenues.isEmpty() ? 0 : tenues.split(",").length) + " skin(s) · " + nombre(d, "ouvertes") + " caisse(s) ouverte(s)";
    }
    private static String nombre(Properties d, String cle) {
        try { return EcranStats.nombre(Integer.parseInt(d.getProperty(cle, "0"))); } catch (NumberFormatException e) { return "0"; }
    }
    private void dire(String t, boolean bien) { message = t; couleur = bien ? "#3cff7a" : Ui.ROUGE; }
    private void demander(String q, Runnable r) { question = q; oui = r; f.ui.changerEcran(); }

    private void telecharger() {
        f.choisirFichier(false, "zombie-shooter-2-sauvegarde.properties", fichier -> {
            try { Sauvegarde.ecrireDans(fichier, Sauvegarde.copie()); dire("Fichier enregistré. Garde-le précieusement (ou envoie-le à tes amis pour les narguer).", true); }
            catch (IOException e) { dire("Impossible d'écrire ce fichier.", false); }
        });
    }
    private void importer() {
        f.choisirFichier(true, "*.json;*.properties", fichier -> {
            try {
                boolean web = fichier.toString().toLowerCase().endsWith(".json");
                Properties d = web ? ImportWeb.convertir(Files.readString(fichier)) : Sauvegarde.lireDans(fichier);
                if (!web && !d.containsKey("cranes") && !d.containsKey("perso") && !d.containsKey("parties")) throw new IllegalArgumentException("Ce fichier n'est pas une sauvegarde de Zombie Shooter 2.");
                demander("Importer cette sauvegarde (" + resume(d) + ") ? L'état actuel sera gardé dans l'historique.", () -> { remplacer(d, "Avant import"); dire("Sauvegarde importée.", true); });
            } catch (IOException | RuntimeException e) {
                dire(e.getMessage() != null && e.getMessage().startsWith("Ce fichier") ? e.getMessage() : "Ce fichier n'est pas une sauvegarde lisible.", false);
            }
        });
    }
    private void remplacer(Properties d, String raison) {
        Sauvegarde.remplacer(d, raison);
        f.relire();
        Progres.verifierSucces();
        points = Sauvegarde.points();
    }

    @Override public void retour() { if (question.isEmpty()) super.retour(); else demander("", null); }
    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.9);
        double x = ui.cx() - 300;
        if (!question.isEmpty()) {
            double y = ui.carte(640, 210, "SAUVEGARDE", 41);
            paragraphe(ui.g, question, ui.cx(), y + 85, 580, 18, police(13.6, false, 0), "#dddddd", 0);
            ui.bouton("ANNULER", x, y + 150, 296, 40, 14.4, Ui.Style.CONTOUR, this::retour);
            ui.parDefaut();
            ui.bouton("CONFIRMER", x + 304, y + 150, 296, 40, 14.4, Ui.Style.PLEIN, () -> { Runnable r = oui; demander("", null); r.run(); });
            return;
        }
        double y = ui.carte(640, 385, "SAUVEGARDE", 41);
        String etat = "Actuellement : " + resume(Sauvegarde.copie());
        ui.texte(etat, ui.cx(), y + 70, Math.min(14.4, 14.4 * 600 / largeur(ui.g, etat, police(14.4, true, 0))), true, "#ffb04a");
        ui.bouton("TÉLÉCHARGER", x, y + 84.7, 296, 40, 14.4, Ui.Style.CONTOUR, this::telecharger);
        ui.bouton("IMPORTER", x + 304, y + 84.7, 296, 40, 14.4, Ui.Style.CONTOUR, this::importer);
        ui.texte(message, ui.cx(), y + 142, 11.5, false, couleur);
        ui.gauche("Historique (points de restauration automatiques)", x, y + 164, 12.8, true, "#aaaaaa");
        arrondi(ui.g, x, y + 170.7, 600, 150, 4, "#333333");
        arrondi(ui.g, x + 1, y + 171.7, 598, 148, 3, "#111111");
        liste(ui, x + 5, y + 174, 593, 143);
        fermer(ui, x, y + 330.7);
    }
    @Override double contenu(Ui ui, double x, double y, double l) {
        if (points.isEmpty()) { ui.gauche("Aucun point de restauration pour l'instant. Il s'en crée un après chaque partie.", x + 4, y + 16, 11.5, false, "#cccccc"); return 20; }
        double debut = y;
        for (Sauvegarde.Point p : points) {
            paragraphe(ui.g, p.date() + " — " + p.raison() + " — " + resume(p.donnees()), x + 4, y + 15, l - 100, 13.5, police(11.5, false, 0), "#cccccc", -1);
            ui.bouton("Restaurer", x + l - 84, y + 7, 80, 22.7, 11.2, Ui.Style.CONTOUR, () -> demander("Revenir à ce point (" + resume(p.donnees()) + ") ? L'état actuel sera lui-même gardé dans l'historique.",
                () -> { remplacer(p.donnees(), "Avant restauration"); dire("C'est fait : retour au " + p.date() + ".", true); }));
            rect(ui.g, x, y + 36.7, l, 1, "#262626");
            y += 37.7;
        }
        return y - debut;
    }
}
