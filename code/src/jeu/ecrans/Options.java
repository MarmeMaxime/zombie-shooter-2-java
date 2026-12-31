package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Desktop;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.*;
import java.util.function.DoubleConsumer;
import jeu.Fenetre;
import jeu.base.Confort;
import jeu.base.Langue;
import jeu.miseajour.MiseAJour;
import jeu.base.Playlist;
import jeu.base.Son;
import jeu.boxe.BoxeADeux;
import jeu.commandes.Commande;
import jeu.commandes.CommandeBoxe;
import jeu.commandes.CommandeDuo;
import jeu.commandes.Manette;
import jeu.commandes.Reglable;
import jeu.miseajour.PanneauMiseAJour;
import jeu.partie.Conseils;
import jeu.progression.Sauvegarde;
import jeu.persos.Joueur;

/** Le son, l'affichage et les touches. Ouvert depuis le menu ou depuis la partie : il revient d'où il vient. */
public class Options extends EcranListe {
    private static final Font TOUCHE = new Font(Font.SANS_SERIF, Font.BOLD, 12);
    final Ecran avant;
    private Reglable attente;                     // l'action dont on attend la nouvelle touche
    private int clics;
    private long dernierClic;

    public Options(Fenetre f, Ecran avant) { this(f, avant, null); }
    /** vers : ouvertes directement sur la liste de touches qui commence par celle-là. */
    public Options(Fenetre f, Ecran avant, Reglable vers) {
        super(f);
        this.avant = avant;
        for (Rubrique r : Rubrique.values()) if (vers != null && r.touches != null && r.touches[0] == vers) rubrique = r;
    }
    @Override public void dessinerFond(Graphics2D g, double dt) { if (avant instanceof Menu) super.dessinerFond(g, dt); else avant.dessinerFond(g, 0); }   // en pause, la partie reste derrière
    @Override public void retour() { f.montrer(avant); }
    @Override public Ecran dessous() { return avant; }

    /** La nouvelle touche passe avant tout le reste ; Échap annule. */
    @Override public boolean touche(int code, boolean appui) {
        if (attente == null || !appui) return attente != null;
        if (code != KeyEvent.VK_ESCAPE) attente.changer(code);
        attente = null;
        return true;
    }
    /** Une action peut aussi se faire avec un bouton de la souris. */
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
        boolean titre = Math.abs(x - f.ui.cx()) < 120 && y < f.ui.cy() - 150 * Math.min(1, f.ui.h / 410);
        long t = System.nanoTime();
        clics = !titre ? 0 : t - dernierClic < 1_000_000_000L ? clics + 1 : 1;
        dernierClic = t;
        if (clics == 3) { clics = 0; f.montrer(new Console(f, this)); }
    }

    /* ---------- Les rubriques, à gauche ---------- */
    private enum Rubrique {
        SON("SON", null), AFFICHAGE("AFFICHAGE ET AIDE", null), TOUCHES("TOUCHES", Commande.values()), DUO("TOUCHES À DEUX", CommandeDuo.values()),
        BOXE_SOLO("TOUCHES DE LA BOXE EN SOLO", CommandeBoxe.famille(true)), BOXE_DUO("TOUCHES DE LA BOXE À DEUX", CommandeBoxe.famille(false)), LANGUE("LANGUE", null);
        final String nom;
        final Reglable[] touches;          // celles qu'on y règle, ou null
        Rubrique(String nom, Reglable[] touches) { this.nom = nom; this.touches = touches; }
        boolean visible() { return this != BOXE_SOLO && this != BOXE_DUO || BoxeADeux.possible(); }   // (tant que la boxe est fermée, on n'en parle pas)
    }
    private Rubrique rubrique = Rubrique.SON;

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "OPTIONS"), x = ui.cx() - Ui.LARGE / 2, ly = y;
        for (Rubrique r : Rubrique.values()) if (r.visible()) {
            boolean survol = ui.tuile(x, ly, 222, 40, r == rubrique, () -> { rubrique = r; attente = null; defile = 0; });
            String c = r == rubrique ? Ui.OR : survol ? Ui.BLANC : "#dddddd";
            int n = lignes(ui.g, r.nom, 200, police(12.5, true, 0));
            paragraphe(ui.g, r.nom, x + 12, ly + (n == 1 ? 24.5 : 17), 200, 14, police(12.5, true, 0), c, -1);
            ly += 46;
        }
        ui.bloc(x + 230, y, Ui.LARGE - 230, Ui.HAUT, Ui.BORD);
        liste(ui, x + 242, y + 10, Ui.LARGE - 254, Ui.HAUT - 20);
    }
    @Override double contenu(Ui ui, double x, double y, double l) {
        double haut = y;
        l -= 5;
        y = switch (rubrique) {
            case SON -> son(ui, x, y, l);
            case AFFICHAGE -> affichage(ui, x, y, l);
            case LANGUE -> langues(ui, x, y, l);
            case TOUCHES -> actions(ui, rubrique.touches, x, tirAuto(ui, x, y, l), l);
            default -> actions(ui, rubrique.touches, x, y, l);
        };
        return y - haut;
    }
    private double son(Ui ui, double x, double y, double l) {
        bascule(ui, "Son : ", Son.actif, "activé", "coupé", x, y, l, () -> { Son.actif = !Son.actif; Sauvegarde.ecrire("son", Son.actif); });
        volume(ui, x, y += 44, l, "musique", "Musique", Son.volumeMusique, v -> { Son.volumeMusique = v; Sauvegarde.ecrire("volume.musique", Math.round(v * 100)); });
        volume(ui, x, y += 44, l, "effets", "Effets", Son.volumeEffets, v -> { Son.volumeEffets = v; Sauvegarde.ecrire("volume.effets", Math.round(v * 100)); });
        bascule(ui, "Vibrations de la manette : ", Manette.vibrations, "activées", "coupées", x, y += 44, l,
            () -> { Manette.vibrations = !Manette.vibrations; Sauvegarde.ecrire("vibrations", Manette.vibrations); Manette.vibrer(0.5, 120); });
        ui.bloc(x, y += 44, l, 38, Ui.BORD);
        ui.ajuste("Playlist du Hardcore", x + 14, y + 24, 13.5, true, l - 260, "#dddddd", -1);
        for (int i = 0; i < 2; i++) { boolean euro = i == 1; ui.onglet(euro ? "Alternatif" : "Classique", "", x + l - 236 + 116 * i, y + 5, 112, 28, Playlist.eurobeat() == euro, () -> playlist(euro)); }
        int n = Playlist.cochees();
        boolean survol = ui.tuile(x, y += 44, l, 38, false, () -> f.montrer(new Jukebox(f, this)));
        ui.gauche("Jukebox", x + 14, y + 24, 13.5, true, survol ? Ui.BLANC : "#dddddd");
        ui.ajuste(n == 0 ? "Playlists habituelles ▶" : n == 1 ? "1 musique choisie ▶" : n + " musiques choisies ▶", x + l - 14, y + 24, 13, true, l - 120, n == 0 ? "#999999" : Ui.OR, 1);
        return y + 38;
    }
    private double tirAuto(Ui ui, double x, double y, double l) {
        bascule(ui, "Tir automatique : ", Joueur.tirAuto, "activé", "désactivé", x, y, l, () -> { attente = null; Joueur.tirAuto = !Joueur.tirAuto; Sauvegarde.ecrire("tirAuto", Joueur.tirAuto); });
        return y + 46;
    }
    private static void playlist(boolean eurobeat) {
        Playlist.eurobeat(eurobeat);
        Sauvegarde.ecrire("musique.hardcore", eurobeat ? "eurobeat" : "classique");
        Son.choixChange();
    }
    private double affichage(Ui ui, double x, double y, double l) {
        bascule(ui, "Plein écran : ", f.pleinEcran, "activé (F11)", "désactivé (F11)", x, y, l, f::basculerPleinEcran);
        bascule(ui, "Conseils du sergent : ", Conseils.actifs, "activés", "coupés", x, y += 44, l, () -> { Conseils.actifs = !Conseils.actifs; Sauvegarde.ecrire("conseils", Conseils.actifs); });
        bascule(ui, "Secousses et flashs : ", !Confort.reduit, "normaux", "réduits", x, y += 44, l, () -> { Confort.reduit = !Confort.reduit; Sauvegarde.ecrire("confort", Confort.reduit); });
        bascule(ui, "Mises à jour automatiques : ", MiseAJour.actives, "activées", "coupées", x, y += 44, l, MiseAJour::basculer);
        ui.gauche(MiseAJour.etat(), x + 12, y += 58, 11.5, false, "#999999");
        PanneauMiseAJour.barre(ui, x + 12, y + 8, l - 24, 4);
        ui.bouton("Quoi de neuf ?", x + 4, y += 26, (l - 16) / 2, 34, 13, Ui.Style.CONTOUR, () -> f.montrer(new QuoiDeNeuf(f, this)));
        ui.bouton("Signaler un problème", x + 12 + (l - 16) / 2, y, (l - 16) / 2, 34, 13, Ui.Style.CONTOUR, () -> f.montrer(new Signaler()));
        return y + 38;
    }
    /** (Une langue pas encore apprise n'apparaît pas du tout : c'est une surprise.) */
    private double langues(Ui ui, double x, double y, double l) {
        for (Langue langue : Langue.TOUTES) if (langue.connue()) {
            boolean ici = langue.choisie(), survol = ui.tuile(x, y, l, 38, ici, () -> { Langue.choisir(langue.code); Sauvegarde.ecrire("langue", langue.code); });
            ui.gauche(Langue.fixe(langue.nom), x + 14, y + 24, 14, true, ici ? Ui.OR : survol ? Ui.BLANC : "#dddddd");
            if (ici) ui.droite("✓", x + l - 14, y + 24, 15, true, Ui.OR);
            y += 44;
        }
        return y - 6;
    }
    /** Une liste d'actions, et son retour aux touches par défaut. */
    private double actions(Ui ui, Reglable[] famille, double x, double y, double l) {
        ui.ajuste("Clique sur une action, puis appuie sur la touche ou le bouton de la souris.", x + l / 2, y + 12, 11.2, false, l, "#999999", 0);
        y += 22;
        for (Reglable c : famille) { ligne(ui, c, x, y, l); y += 38; }
        ui.bouton("Touches par défaut", x + l / 2 - 95, y + 6, 190, 28, 12.8, Ui.Style.CONTOUR, () -> { attente = null; Reglable.toutParDefaut(famille); });
        return y + 40;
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

    /** Un réglage qui a deux positions, avec son interrupteur. */
    private static void bascule(Ui ui, String nom, boolean actif, String oui, String non, double x, double y, double l, Runnable action) {
        boolean survol = ui.tuile(x, y, l, 38, false, action);
        ui.ajuste(nom + (actif ? oui : non), x + 14, y + 24, 13.5, true, l - 84, survol ? Ui.BLANC : "#dddddd", -1);
        arrondi(ui.g, x + l - 56, y + 10, 42, 18, 9, actif ? "#3f9a4a" : "#555555");
        couleur(ui.g, Ui.BLANC);
        ovale(ui.g, x + l - (actif ? 23 : 47), y + 19, 7, 7);
    }
    private static void volume(Ui ui, double x, double y, double l, String icone, String nom, double v, DoubleConsumer changer) {
        ui.bloc(x, y, l, 38, Ui.BORD);
        ui.emoji(icone, x + 22, y + 19, 15);
        ui.ajuste(nom, x + 40, y + 24, 13.5, true, 130, "#dddddd", -1);
        ui.curseur(x + 180, y + 19, l - 244, v, changer);
        ui.droite(Math.round(v * 100) + " %", x + l - 14, y + 24, 13, true, Ui.OR);
    }
    private void ligne(Ui ui, Reglable c, double x, double y, double l) {
        Graphics2D g = ui.g;
        boolean attend = attente == c;
        ui.tuile(x, y, l, 32, attend, () -> attente = c);
        ui.ajuste(c.nom(), x + 12, y + 20.5, 12.5, true, l * 0.45, attend ? Ui.OR : "#dddddd", -1);
        String t = attend ? c.souris() ? "Appuie ou clique… (Échap pour annuler)" : "Appuie sur une touche… (Échap pour annuler)" : c.libelles();
        double large = Math.max(30, largeur(g, t, TOUCHE) + 16), droite = x + l - 10 - large;
        arrondi(g, droite, y + 6, large, 21, 5, "#999999");
        arrondi(g, droite, y + 6, large, 19, 5, attend ? "#ffe9a0" : "#e0e0e0");
        texte(g, t, droite + large / 2, y + 19.5, TOUCHE, "#333333", 0, null);
    }
}
