package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import jeu.Fenetre;
import jeu.boxe.Parfait;
import jeu.campagne.Campagne;
import jeu.partie.Triche;
import jeu.progression.ImportWeb;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Changer de partie, télécharger, importer (aussi depuis la version navigateur) ou revenir en arrière. */
public class EcranSauvegarde extends EcranListe {
    @Override protected Lieu lieu() { return Lieu.BUREAU; }
    private String message = "", couleur = Ui.BLANC, question = "";
    private Runnable oui;
    private List<Sauvegarde.Point> points = Sauvegarde.points();
    private final Properties[] parties = new Properties[Sauvegarde.EMPLACEMENTS];   // ce que contient chaque emplacement, ou null

    public EcranSauvegarde(Fenetre f) { super(f); regarder(); }
    private void regarder() {
        points = Sauvegarde.points();
        for (int n = 1; n <= parties.length; n++) parties[n - 1] = Sauvegarde.contenu(n);
    }

    /* ---------- Les emplacements ---------- */
    private static int missions(Properties d) {
        return (int) Campagne.MISSIONS.stream().map(m -> "campagne." + m.texte("id") + ".").filter(c -> d.containsKey(c + "normal") || d.containsKey(c + "hardcore")).count();
    }
    /** Celles que le Sergent a jouées en Bébé, et qui restent à gagner. */
    private static int regardees(Properties d) {
        return (int) Campagne.MISSIONS.stream().map(m -> "campagne." + m.texte("id") + ".").filter(c -> d.containsKey(c + "bebe") && !d.containsKey(c + "normal") && !d.containsKey(c + "hardcore")).count();
    }
    private void aller(int n) {
        if (Sauvegarde.aller(n)) {
            Triche.toutArreter();                       // rien de l'autre partie ne déborde sur celle-ci
            Parfait.actif = Parfait.peau = false;
            Progres.ANNONCES.clear();
            f.relire();
            Progres.verifierSucces();
            dire(parties[n - 1] == null ? "Nouvelle partie. L'autre t'attend dans son emplacement." : "C'est fait : l'autre partie t'attend dans son emplacement.", true);
        } else dire("Impossible de changer de partie : rien n'a bougé.", false);
        regarder();
    }
    private void vider(int n) {
        boolean bien = Sauvegarde.vider(n);
        dire(bien ? "Partie supprimée." : "Impossible de supprimer cette partie.", bien);
        regarder();
    }
    private void emplacement(Ui ui, int n, double x, double y) {
        Properties d = parties[n - 1];
        boolean ici = n == Sauvegarde.emplacement(), libre = d == null;
        double l = 250.6;
        boolean survol = ui.tuile(x, y, l, 104, ici, ici ? null : () -> demander(libre ? "Commencer une nouvelle partie dans cet emplacement ? Celle en cours reste dans le sien." : "Passer à cette partie ? Celle en cours reste dans son emplacement.", () -> aller(n)));
        ui.gauche("PARTIE " + n, x + 14, y + 25, 15, true, ici ? Ui.OR : Ui.BLANC);
        if (libre) { ui.gauche("Emplacement libre", x + 14, y + 52, 12.5, false, Ui.GRIS); ui.gauche("Nouvelle partie", x + 14, y + 88, 13, true, survol ? Ui.BLANC : "#7dff6a"); return; }
        if (ici) ui.droite("EN COURS", x + l - 14, y + 24, 11, true, Ui.OR);
        else ui.bouton("Supprimer", x + l - 92, y + 10, 80, 21, 11, Ui.Style.DISCRET, () -> demander("Supprimer la partie de cet emplacement (" + resume(d) + ") ? Une copie reste dans son historique.", () -> vider(n)));
        ui.ajuste("Missions : " + missions(d) + " / " + Campagne.MISSIONS.size() + (regardees(d) > 0 ? " · 🍼 " + regardees(d) : ""), x + 14, y + 52, 12.5, false, l - 28, "#dddddd", -1);
        ui.jauge(x + 14, y + 61, l - 28, 6, missions(d) / (double) Campagne.MISSIONS.size(), Ui.OR);
        ui.gauche(nombre(d, "cranes") + " 💀", x + 14, y + 89, 13, true, "#ffb04a");
    }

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
            try { Sauvegarde.ecrireDans(fichier, Sauvegarde.sansAttente(Sauvegarde.copie())); dire("Fichier enregistré. Garde-le précieusement (ou envoie-le à tes amis pour les narguer).", true); }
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
        regarder();
    }

    @Override public void retour() { if (question.isEmpty()) super.retour(); else demander("", null); }
    @Override public void dessiner(Ui ui) {
        if (!question.isEmpty()) {
            ui.voile(0, 0, 0, 0.8);
            double y = ui.carte(640, 210, "SAUVEGARDE", 41), x = ui.cx() - 300;
            paragraphe(ui.g, question, ui.cx(), y + 85, 580, 18, police(13.6, false, 0), "#dddddd", 0);
            ui.bouton("ANNULER", x, y + 150, 296, 40, 14.4, Ui.Style.CONTOUR, this::retour);
            ui.parDefaut();
            ui.bouton("CONFIRMER", x + 304, y + 150, 296, 40, 14.4, Ui.Style.PLEIN, () -> { Runnable r = oui; demander("", null); r.run(); });
            return;
        }
        double y = page(ui, "SAUVEGARDE"), x = ui.cx() - Ui.LARGE / 2;
        for (int n = 1; n <= parties.length; n++) emplacement(ui, n, x + (n - 1) * 258.7, y);
        ui.bouton("TÉLÉCHARGER", x, y + 114, 380, 32, 14, Ui.Style.CONTOUR, this::telecharger);
        ui.bouton("IMPORTER", x + 388, y + 114, 380, 32, 14, Ui.Style.CONTOUR, this::importer);
        ui.ajuste(message, ui.cx(), y + 163, 12, true, Ui.LARGE, couleur, 0);
        ui.bloc(x, y + 172, Ui.LARGE, 176, Ui.BORD);
        ui.gauche("Historique (points de restauration automatiques)", x + 12, y + 191, 12.8, true, "#aaaaaa");
        rect(ui.g, x + 12, y + 199, Ui.LARGE - 24, 1, "#333333");
        liste(ui, x + 8, y + 203, Ui.LARGE - 14, 140);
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
