package jeu;

import static jeu.Dessin.*;
import java.awt.Desktop;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.*;
import java.util.function.DoubleConsumer;

/** Le son, l'affichage et les touches. Ouvert depuis le menu ou depuis la partie : il revient d'où il vient. */
class Options extends EcranListe {
    private static final Font TOUCHE = new Font(Font.SANS_SERIF, Font.BOLD, 12);
    final Ecran avant;
    private Reglable attente;                     // l'action dont on attend la nouvelle touche
    private int clics;
    private long dernierClic;

    Options(Fenetre f, Ecran avant) { this(f, avant, null); }
    /** vers : ouvertes directement sur la liste de touches qui commence par celle-là. */
    Options(Fenetre f, Ecran avant, Reglable vers) { super(f); this.avant = avant; this.vers = vers; }
    private Reglable vers;
    @Override public void dessinerFond(Graphics2D g, double dt) { avant.dessinerFond(g, avant instanceof Menu ? dt : 0); }
    @Override public void retour() { f.montrer(avant); }
    @Override public Ecran dessous() { return avant; }

    /** La nouvelle touche passe avant tout le reste ; Échap annule. */
    @Override public boolean touche(int code, boolean appui) {
        if (attente == null || !appui) return attente != null;
        if (code != KeyEvent.VK_ESCAPE) attente.changer(code);
        attente = null;
        return true;
    }
    /** Les touches du mode à deux et de la boxe peuvent être des boutons de la souris. */
    @Override public boolean souris(int bouton, boolean appui) {
        if (attente == null || !attente.souris() || !appui || bouton >= 0) return false;
        attente.changer(bouton);
        attente = null;
        return true;
    }
    @Override public boolean manette(Manette.Bouton b) { boolean attendait = attente != null; attente = null; return attendait; }
    /** Trois clics de suite sur le titre : la console. */
    @Override public void clic(double x, double y) {
        attente = null;
        boolean titre = Math.abs(x - f.ui.cx()) < 90 && y < f.ui.h * 0.02 + 48;
        long t = System.nanoTime();
        clics = !titre ? 0 : t - dernierClic < 1_000_000_000L ? clics + 1 : 1;
        dernierClic = t;
        if (clics == 3) { clics = 0; f.montrer(new Console(f, this)); }
    }

    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.85);
        double y = ui.carte(640, 384, "OPTIONS", 32.5), x = ui.cx() - 300;
        liste(ui, x, y + 54, 600, 270);
        ui.parDefaut();
        ui.bouton("FERMER", x, y + 332, 600, 40, 19.2, Ui.Style.CONTOUR, this::retour);
    }
    @Override double contenu(Ui ui, double x, double y, double l) {
        double haut = y;
        sousTitre(ui, "SON", y + 14);
        bascule(ui, "Son : ", Son.actif, "activé", "coupé", x, y += 24, l, () -> { Son.actif = !Son.actif; Sauvegarde.ecrire("son", Son.actif); });
        volume(ui, x, y += 42, l, "musique", "Musique", Son.volumeMusique, v -> { Son.volumeMusique = v; Sauvegarde.ecrire("volume.musique", Math.round(v * 100)); });
        volume(ui, x, y += 24, l, "effets", "Effets", Son.volumeEffets, v -> { Son.volumeEffets = v; Sauvegarde.ecrire("volume.effets", Math.round(v * 100)); });
        bascule(ui, "Vibrations de la manette : ", Manette.vibrations, "activées", "coupées", x, y += 16, l,
            () -> { Manette.vibrations = !Manette.vibrations; Sauvegarde.ecrire("vibrations", Manette.vibrations); Manette.vibrer(0.5, 120); });

        sousTitre(ui, "AFFICHAGE ET AIDE", y += 52);
        bascule(ui, "Plein écran : ", f.pleinEcran, "activé (F11)", "désactivé (F11)", x, y += 10, l, f::basculerPleinEcran);
        bascule(ui, "Conseils du sergent : ", Conseils.actifs, "activés", "coupés", x, y += 34, l, () -> { Conseils.actifs = !Conseils.actifs; Sauvegarde.ecrire("conseils", Conseils.actifs); });

        bascule(ui, "Secousses et flashs : ", Confort.reduit, "réduits", "normaux", x, y += 34, l, () -> { Confort.reduit = !Confort.reduit; Sauvegarde.ecrire("confort", Confort.reduit); });
        bascule(ui, "Mises à jour automatiques : ", MiseAJour.actives, "activées", "coupées", x, y += 34, l, MiseAJour::basculer);
        ui.texte(MiseAJour.etat(), ui.cx(), y += 43, 11.2, false, "#888888");
        MiseAJour.barre(ui, x + 16, y + 5, l - 32, 4);
        ui.bouton("Quoi de neuf ?", x + 16, y += 16, (l - 38) / 2, 27, 12.8, Ui.Style.CONTOUR, () -> f.montrer(new QuoiDeNeuf(f, this)));
        ui.bouton("Signaler un problème", x + 22 + (l - 38) / 2, y, (l - 38) / 2, 27, 12.8, Ui.Style.CONTOUR, () -> f.montrer(new Signaler()));

        sousTitre(ui, "TOUCHES", y += 54);
        ui.texte("Clique sur une action, puis appuie sur la nouvelle touche.", ui.cx(), y += 19, 11.2, false, "#888888");
        y += 10;
        for (Commande c : Commande.values()) { ligne(ui, c, x, y, l); y += 36; }
        ui.bouton("Touches par défaut", x + l / 2 - 85, y + 4, 170, 27, 12.8, Ui.Style.CONTOUR, () -> { attente = null; Commande.toutParDefaut(); });

        y = touches(ui, "TOUCHES À DEUX", CommandeDuo.values(), x, y, l, haut);
        if (BoxeADeux.possible()) {
            y = touches(ui, "TOUCHES DE LA BOXE EN SOLO", CommandeBoxe.famille(true), x, y, l, haut);
            y = touches(ui, "TOUCHES DE LA BOXE À DEUX", CommandeBoxe.famille(false), x, y, l, haut);
        }

        // (une langue pas encore apprise n'apparaît pas du tout : c'est une surprise)
        sousTitre(ui, "LANGUE", y += 60);
        y += 10;
        int n = 0;
        for (Langue langue : Langue.TOUTES) if (langue.connue()) {
            ui.bouton(Langue.fixe(langue.nom), x + 16 + n % 2 * (l - 26) / 2, y + n / 2 * 36, (l - 38) / 2, 30, 12.8, langue.choisie() ? Ui.Style.CHOISI : Ui.Style.CONTOUR,
                () -> { Langue.choisir(langue.code); Sauvegarde.ecrire("langue", langue.code); });
            n++;
        }
        return y + (n + 1) / 2 * 36 - haut;
    }
    /** Une liste d'actions qui acceptent aussi la souris, et son retour aux touches par défaut. */
    private double touches(Ui ui, String titre, Reglable[] famille, double x, double y, double l, double haut) {
        sousTitre(ui, titre, y += 60);
        if (vers == famille[0]) { defile = y - haut - 16; vers = null; }
        ui.texte("Clique sur une action, puis appuie sur la touche ou le bouton de la souris.", ui.cx(), y += 19, 11.2, false, "#888888");
        y += 10;
        for (Reglable c : famille) { ligne(ui, c, x, y, l); y += 36; }
        ui.bouton("Touches par défaut", x + l / 2 - 85, y + 4, 170, 27, 12.8, Ui.Style.CONTOUR, () -> { attente = null; Reglable.toutParDefaut(famille); });
        return y;
    }
    /** Montre où est erreurs.txt : le joueur l'envoie lui-même, rien ne part tout seul. */
    private final class Signaler extends Menu {
        private final boolean erreurs = Files.exists(Sauvegarde.erreurs());
        private volatile boolean rate;
        Signaler() { super(Options.this.f); }
        @Override public Ecran dessous() { return Options.this; }
        @Override public void dessinerFond(Graphics2D g, double dt) { Options.this.dessinerFond(g, dt); }
        @Override public void retour() { f.montrer(Options.this); }
        @Override public void dessiner(Ui ui) {
            ui.voile(0, 0, 0, 0.85);
            double y = ui.carte(640, 314, "SIGNALER UN PROBLÈME", 32.5), x = ui.cx() - 300;
            y = paragraphe(ui.g, "Raconte ce que tu faisais quand c'est arrivé à la personne qui t'a donné le jeu.", ui.cx(), y + 82, 570, 20, police(14.4, false, 0), Ui.BLANC, 0);
            y = paragraphe(ui.g, erreurs ? "Le jeu a noté des erreurs : joins aussi le fichier erreurs.txt, il est dans ce dossier." : "Le jeu n'a noté aucune erreur : ton explication suffit. Une capture d'écran aide aussi.", ui.cx(), y + 30, 570, 20, police(14.4, false, 0), Ui.OR, 0);
            ui.texte(rate ? "Impossible d'ouvrir le dossier :" : "Rien n'est envoyé tout seul.", ui.cx(), y + 32, 12, false, "#888888");
            if (rate) ui.texte(Langue.fixe(dossier().toString()), ui.cx(), y + 48, 11, false, "#888888");
            y = ui.cy() + 157 - 58;
            ui.parDefaut();
            if (erreurs) ui.bouton("OUVRIR LE DOSSIER", x, y, 296, 40, 14.4, Ui.Style.PLEIN, this::ouvrir);
            ui.bouton("RETOUR", erreurs ? x + 304 : x, y, erreurs ? 296 : 600, 40, 14.4, Ui.Style.CONTOUR, this::retour);
        }
        private static Path dossier() { return Sauvegarde.erreurs().toAbsolutePath().getParent(); }
        private void ouvrir() {
            EventQueue.invokeLater(() -> {
                try { Desktop.getDesktop().open(dossier().toFile()); }
                catch (IOException | RuntimeException e) { rate = true; }
            });
        }
    }

    private static void sousTitre(Ui ui, String t, double y) { texte(ui.g, t, ui.cx(), y, police(13.6, true, 2), "#ff6a6a", 0, null); }
    /** Un réglage qui a deux positions. (Il ne grossit pas au survol : il toucherait les bords de la liste.) */
    private static void bascule(Ui ui, String nom, boolean actif, String oui, String non, double x, double y, double l, Runnable action) {
        ui.bouton(nom + (actif ? oui : non), x + 16, y, l - 32, 27, 12.8, Ui.Style.CONTOUR, action);
    }
    private static void volume(Ui ui, double x, double y, double l, String icone, String nom, double v, DoubleConsumer changer) {
        ui.emoji(icone, x + 25, y, 12.8);
        ui.gauche(nom, x + 41, y + 4, 12.8, false, "#dddddd");
        ui.curseur(x + l - 156, y, 140, v, changer);
    }
    private void ligne(Ui ui, Reglable c, double x, double y, double l) {
        Graphics2D g = ui.g;
        boolean attend = attente == c, survol = ui.zone(x, y, l, 32, true, () -> attente = c);
        if (survol) rect(g, x, y, l, 32, "#333333");
        ui.cadre(x, y, l, 32, 2, attend ? Ui.OR : Ui.BLANC);
        ui.gauche(c.nom(), x + 10, y + 20, 12.5, false, Ui.BLANC);
        String t = attend ? c.souris() ? "Appuie ou clique… (Échap pour annuler)" : "Appuie sur une touche… (Échap pour annuler)" : c.libelles();
        double large = Math.max(30, largeur(g, t, TOUCHE) + 16), droite = x + l - 10 - large;
        arrondi(g, droite, y + 6, large, 21, 5, "#999999");
        arrondi(g, droite, y + 6, large, 19, 5, attend ? "#ffe9a0" : "#e0e0e0");
        texte(g, t, droite + large / 2, y + 19.5, TOUCHE, "#333333", 0, null);
    }
}
