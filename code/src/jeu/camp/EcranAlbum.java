package jeu.camp;

import static jeu.base.Dessin.*;
import java.awt.Desktop;
import java.awt.EventQueue;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import jeu.Fenetre;
import jeu.base.Album;
import jeu.base.Langue;
import jeu.base.Monde;
import jeu.base.Photos;
import jeu.ecrans.Ecran;
import jeu.ecrans.Menu;
import jeu.ecrans.Ui;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** L'album : les photos prises pendant les parties. On les feuillette, et on en accroche une dans la tente. */
public final class EcranAlbum extends Menu {
    private static final String PHRASE = "Des souvenirs. Personne ne sourit, mais tout le monde est vivant.";
    private static final int VIGNETTES = 9;
    private final Ecran avant;
    private int page;
    private volatile boolean rate;          // le dossier n'a pas voulu s'ouvrir

    EcranAlbum(Fenetre f, Ecran avant) { super(f); this.avant = avant; Album.ouvrir(); }
    @Override public void retour() { f.montrer(new EcranTente(f, Tente.SOUVENIRS, avant)); }
    @Override public void molette(double crans) { tourner(crans > 0 ? 1 : -1); }
    private void tourner(int n) { List<Path> l = Album.photos(); if (l != null && !l.isEmpty()) page = (int) Monde.borner(page + n, 0, l.size() - 1); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "ALBUM PHOTO"), x = ui.cx() - 384, droite = x + 524;
        Graphics2D g = ui.g;
        List<Path> l = Album.photos();
        boolean vide = l == null || l.isEmpty();
        if (!vide) page = Math.min(page, l.size() - 1);
        ui.bloc(x, y, 512, 288, Ui.BORD);
        ui.bloc(droite, y, 244, 288, Ui.BORD);
        paragraphe(g, PHRASE, droite + 122, y + 30, 216, 17, police(12.5, true, 0), "#f4efe0", 0);
        if (vide) {
            ui.texte(l == null ? "…" : "Aucune photo pour l'instant.", x + 256, y + 138, 17, true, Ui.BLANC);
            if (l != null) ui.texte("Pour en prendre une : PHOTO, dans la pause.", x + 256, y + 162, 13, false, Ui.GRIS);
        } else {
            String nom = l.get(page).getFileName().toString();
            montrer(ui, Album.image(nom, 960), x + 3, y + 3, 506, 282, true);
            if (page > 0) ui.bouton("◀", x + 10, y + 120, 44, 48, 17, Ui.Style.CONTOUR, () -> tourner(-1));
            if (page < l.size() - 1) ui.bouton("▶", x + 458, y + 120, 44, 48, 17, Ui.Style.CONTOUR, () -> tourner(1));
            ui.texte(Langue.fixe(page + 1 + " / " + l.size()), droite + 122, y + 116, 19, true, Ui.OR);
            ui.ajuste(Langue.fixe(nom.replaceFirst("\\.[^.]+$", "")), droite + 122, y + 138, 12, false, 216, Ui.GRIS, 0);
            boolean la = nom.equals(Sauvegarde.lire(EcranTente.ACCROCHEE, ""));
            ui.parDefaut();
            if (la || Album.image(nom, 960) != Album.ILLISIBLE) ui.bouton(la ? "Décrocher" : "Accrocher dans la tente", droite + 14, y + 160, 216, 38, 13.5, la ? Ui.Style.CHOISI : Ui.Style.PLEIN, () -> { Sauvegarde.ecrire(EcranTente.ACCROCHEE, la ? "" : nom); Progres.verifierSucces(); });
            // En bas, celles d'à côté
            int n = Math.min(VIGNETTES, l.size()), de = (int) Monde.borner(page - VIGNETTES / 2, 0, l.size() - n);
            for (int i = 0; i < n; i++) {
                int q = de + i;
                double xv = x + i * 86, yv = y + 296;
                ui.tuile(xv, yv, 80, 48, q == page, () -> page = q);
                montrer(ui, Album.image(l.get(q).getFileName().toString(), 160), xv + 3, yv + 3, 74, 42, false);
            }
        }
        ui.bouton("Ouvrir le dossier", droite + 14, y + 206, 216, 34, 13, Ui.Style.CONTOUR, this::dossier);
        if (rate) { ui.texte("Impossible d'ouvrir le dossier :", droite + 122, y + 258, 11, false, "#999999"); ui.ajuste(Langue.fixe(Photos.LIEU), droite + 122, y + 273, 11, false, 216, "#999999", 0); }
    }
    /** Une photo entière dans ce rectangle ; pas encore lue : trois points ; abîmée : une croix. */
    private static void montrer(Ui ui, BufferedImage i, double x, double y, double l, double h, boolean grande) {
        if (i == null || i == Album.ILLISIBLE) {
            ui.texte(i == null ? "…" : grande ? "Cette photo ne s'ouvre pas." : "✕", x + l / 2, y + h / 2 + 5, grande ? 15 : 13, false, "#999999");
            return;
        }
        double k = Math.min(l / i.getWidth(), h / i.getHeight()), li = i.getWidth() * k, hi = i.getHeight() * k;
        Object avant = ui.g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        ui.g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        image(ui.g, i, x + (l - li) / 2, y + (h - hi) / 2, li, hi);
        if (avant != null) ui.g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, avant);
    }
    private void dossier() {
        EventQueue.invokeLater(() -> {
            try { Files.createDirectories(Photos.dossier()); Desktop.getDesktop().open(Photos.dossier().toFile()); rate = false; }
            catch (IOException | RuntimeException e) { rate = true; }
        });
    }
}
