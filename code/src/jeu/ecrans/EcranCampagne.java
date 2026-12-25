package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import jeu.Fenetre;
import jeu.base.Dessin;
import jeu.base.Donnees;
import jeu.base.Images;
import jeu.base.Langue;
import jeu.base.Son;
import jeu.campagne.Bebe;
import jeu.campagne.Campagne;
import jeu.campagne.EcranScene;
import jeu.campagne.Mission;
import jeu.commandes.Manette;
import jeu.partie.Vertige;
import jeu.persos.Perso;
import jeu.persos.Tenue;
import jeu.progression.Progres;

/** Le menu de l'histoire : les chapitres en onglets, leurs missions en images sur un chemin, et en dessous celle qu'on a choisie. */
public final class EcranCampagne extends Menu {
    private static final double L = 768, VIGNETTE = 144, IMAGE = 72, ECART = 12;
    private static String derniere = "";   // celle qu'on regardait, pour la retrouver en revenant d'une scène
    private Donnees choisie;

    public EcranCampagne(Fenetre f) {
        super(f);
        Son.ambiance("menu");
        Donnees suite = Campagne.prochaine();
        choisie = Campagne.MISSIONS.stream().filter(m -> m.texte("id").equals(derniere) && Campagne.ouverte(m)).findFirst()
            .orElse(suite != null ? suite : Campagne.MISSIONS.getFirst());
    }
    private void choisir(Donnees m) { choisie = m; derniere = m.texte("id"); }
    private int chapitre() { return (int) choisie.nombre("chapitre"); }
    private static List<Donnees> missions(int chapitre) { return Campagne.MISSIONS.stream().filter(m -> m.nombre("chapitre") == chapitre).toList(); }
    /** Déjà faite, dans la difficulté choisie ou une autre. */
    private static boolean faite(Donnees m) { return Bebe.choisi() ? Campagne.passee(m.texte("id")) : Campagne.reussie(m.texte("id")); }

    @Override public boolean manette(Manette.Bouton b) {   // (elle joue la mission choisie)
        if (b == Manette.Bouton.X && Campagne.ouverte(choisie)) Campagne.lancer(f, choisie.texte("id"), null);
        return b == Manette.Bouton.X;
    }
    @Override public void dessiner(Ui ui) {
        double y = page(ui, "CAMPAGNE"), x = ui.cx() - L / 2;
        chapitres(ui, x, y);
        List<Donnees> l = missions(chapitre());
        for (int i = 0; i < l.size(); i++) {
            double vx = x + i * (VIGNETTE + ECART);
            if (i > 0) rect(ui.g, vx - ECART, y + 42 + IMAGE / 2 - 1.5, ECART, 3, Campagne.ouverte(l.get(i)) ? Ui.OR : "#444444");   // le chemin
            vignette(ui, l.get(i), vx, y + 42);
        }
        details(ui, x, y + 166);
        difficulte(ui, x, y + 310);
    }

    /* ---------- Les chapitres ---------- */
    private void chapitres(Ui ui, double x, double y) {
        int n = Campagne.CHAPITRES.size();
        boolean serre = n > 5;                                  // trop de chapitres pour écrire tous les titres
        double petit = serre ? 44 : (L - (n - 1) * 6) / n, grand = serre ? L - (n - 1) * 50 : petit;
        for (Campagne.Chapitre c : Campagne.CHAPITRES) {
            List<Donnees> l = missions(c.numero());
            boolean actif = c.numero() == chapitre(), ouvert = Campagne.ouverte(l.getFirst());
            long faites = l.stream().filter(EcranCampagne::faite).count();
            double large = actif ? grand : petit;
            boolean survol = ui.tuile(x, y, large, 34, actif, () -> choisir(l.stream().filter(m -> Campagne.ouverte(m) && !faite(m)).findFirst().orElse(l.getFirst())));
            String couleur = actif ? Ui.OR : ouvert ? "#dddddd" : "#777777";
            if (serre && !actif) ui.texte("" + c.numero(), x + large / 2, y + 21.5, 13, true, couleur);
            else {
                ui.gauche(c.numero() + ".", x + 10, y + 21.5, 13, true, couleur);
                double place = large - 32 - 46, voulue = largeur(ui.g, c.titre(), police(13, true, 0));
                ui.gauche(c.titre(), x + 32, y + 21.5, voulue > place ? 13 * place / voulue : 13, true, couleur);
                ui.droite(ouvert ? faites + "/" + l.size() : "🔒", x + large - 10, y + 21.5, 12, true, faites == l.size() ? "#7dff6a" : couleur);
            }
            x += large + 6;
        }
    }

    /* ---------- Les missions ---------- */
    private void vignette(Ui ui, Donnees m, double x, double y) {
        Graphics2D g = ui.g;
        String id = m.texte("id");
        boolean ouverte = Campagne.ouverte(m), ici = m == choisie, prochaine = m == Campagne.prochaine();
        boolean survol = ui.zone(x, y, VIGNETTE, 116, true, () -> choisir(m));
        rect(g, x, y, VIGNETTE, 116, ici ? Ui.CHOISI : survol ? "#303030" : Ui.FOND);
        image(g, id, x, y);
        if (!ouverte) { teinte(g, 0, 0.72); rect(g, x, y, VIGNETTE, IMAGE); alpha(g, 1); ui.texte("🔒", x + VIGNETTE / 2, y + 45, 22, false, Ui.BLANC); }
        double cote = 22, bx = x + VIGNETTE - cote - 4;
        if (Campagne.reussie(id)) { teinte(g, 0, 0.7); rect(g, bx, y + 4, cote, cote); alpha(g, 1); ui.texte("✔", bx + cote / 2, y + 20, 14, true, Ui.BLANC); }
        else if (Bebe.regardee(id)) { teinte(g, 0, 0.7); rect(g, bx, y + 4, cote, cote); alpha(g, 1); ui.texte("🍼", bx + cote / 2, y + 20, 13, false, Ui.BLANC); }
        paragraphe(g, nom(m), x + VIGNETTE / 2, y + IMAGE + (deuxLignes(g, m) ? 17 : 25), VIGNETTE - 12, 15, police(12.5, true, 0), ouverte ? ici ? Ui.OR : "#dddddd" : "#777777", 0);
        if (prochaine && !ici) alpha(g, 0.55 + 0.45 * Math.sin(temps() * 4));   // c'est là qu'on en est
        ui.cadre(x, y, VIGNETTE, 116, ici || prochaine ? 3 : 1, ici || prochaine ? Ui.OR : survol ? Ui.BLANC : "#444444");
        alpha(g, 1);
    }
    private static String nom(Donnees m) { return Langue.fixe((int) m.nombre("numero") + ". " + Langue.traduire(m.texte("titre"))); }
    private static boolean deuxLignes(Graphics2D g, Donnees m) { return lignes(g, nom(m), VIGNETTE - 12, police(12.5, true, 0)) > 1; }
    private static void image(Graphics2D g, String id, double x, double y) {
        if (!Images.existe("campagne/vignettes/" + id)) return;
        BufferedImage v = Images.une("campagne/vignettes/" + id);
        Object avant = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        Dessin.image(g, v, x, y, VIGNETTE, IMAGE);
        if (avant != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, avant);
    }

    /* ---------- Celle qu'on a choisie ---------- */
    private void details(Ui ui, double x, double y) {
        Graphics2D g = ui.g;
        Donnees m = choisie;
        String id = m.texte("id"), mode = f.hardcore ? "hardcore" : "normal";
        boolean ouverte = Campagne.ouverte(m), bebe = Bebe.choisi();
        ui.bloc(x, y, L, 136, Ui.BORD);
        // Qui la joue
        Perso p = m.a("persos") ? Campagne.dernierPerso(m) : Campagne.perso(m);
        rect(g, x + 12, y + 12, 112, 112, "#111111");
        if (bebe) Dessin.image(g, Bebe.sprites(Campagne.perso(m), id).arret(), x + 13, y + 13, 110, 110);
        else if (ouverte) { Tenue t = Tenue.portee(p); Tenue.dessiner(g, t, Tenue.sprites(p, t).arret(), x + 13, y + 13, 110, 0, temps()); }
        else ui.texte("🔒", x + 68, y + 78, 30, false, Ui.GRIS);
        double tx = x + 138;
        ui.gauche((m.a("nuit") ? "🌙 " : "") + "Mission " + (int) m.nombre("numero") + " — " + m.texte("titre"), tx, y + 28, 17, true, ouverte ? Ui.BLANC : "#888888");
        paragraphe(g, ouverte ? Mission.resume(m, f.hardcore && !bebe) : "🔒 Réussis la mission précédente pour la débloquer", tx, y + 51, 396, 16, police(12.8, false, 0), "#bbbbbb", -1);
        if (!ouverte) return;
        double cx = coche(ui, id, "normal", "Normal", tx, y + 94);
        cx = coche(ui, id, "hardcore", "Hardcore", cx, y + 94);
        if (Vertige.sousCafe() || Campagne.reussie(id, "cafe")) cx = coche(ui, id, "cafe", "Sous café", cx, y + 94);
        if (Bebe.regardee(id)) ui.gauche("🍼 Bébé", cx, y + 94, 12, true, "#e8c24a");
        int record = Progres.compte(Campagne.cleRecord(id, null, mode, "temps"));
        if (record > 0) ui.gauche("🏅 " + Campagne.duree(record) + " · ❤ " + Progres.compte(Campagne.cleRecord(id, null, mode, "vies")), tx, y + 117, 12, true, Ui.OR);

        // Les scènes déjà vues : en Bébé, celles du Sergent ; sinon l'intro, et la fin de chaque difficulté gagnée
        double bx = x + L - 222, l = 210;
        Runnable retour = () -> f.montrer(new EcranCampagne(f));
        boolean intro = bebe ? Bebe.dejaVu(id) : Campagne.introVue(id);
        boolean normal = Campagne.reussie(id, "normal"), hardcore = Campagne.reussie(id, "hardcore"), fin = bebe ? Bebe.dejaVu(id) : normal || hardcore;
        double haut = 112 - (intro ? 26 : 0) - (fin ? 26 : 0);
        ui.parDefaut();
        ui.bouton("JOUER", bx, y + 12, l, haut, 20, Ui.Style.PLEIN, () -> { choisir(m); Campagne.lancer(f, id, null); });
        double by = y + 12 + haut + 4;
        if (intro) {
            scene(ui, "Revoir l'intro", bx, by, l, true, m, () -> f.montrer(bebe ? Bebe.revoirIntro(f, id, retour) : new EcranScene(f, id, null, null, retour)));
            by += 26;
        }
        if (fin && bebe) scene(ui, "Revoir l'outro", bx, by, l, true, m, () -> f.montrer(Bebe.revoirOutro(f, id, retour)));
        else if (fin) {
            ui.gauche("Épilogue", bx, by + 15, 11.5, true, "#aaaaaa");
            scene(ui, "Normal", bx + 66, by, 70, normal, m, () -> Campagne.revoirFin(f, m, p, false, retour));
            scene(ui, "Hardcore", bx + 140, by, 70, hardcore, m, () -> Campagne.revoirFin(f, m, p, true, retour));
        }
    }
    /** Le petit bouton d'une scène à revoir ; éteint si on ne l'a pas encore gagnée. */
    private void scene(Ui ui, String t, double x, double y, double l, boolean vue, Donnees m, Runnable revoir) {
        if (vue) { ui.bouton(t, x, y, l, 22, 11, Ui.Style.CONTOUR, () -> { choisir(m); revoir.run(); }); return; }
        ui.cadre(x, y, l, 22, 1, "#444444");
        ui.texte(t, x + l / 2, y + 15, 11, false, "#666666");
    }
    /** La difficulté dans laquelle on l'a gagnée, ou pas encore ; rend le x de la suivante. */
    private static double coche(Ui ui, String id, String mode, String nom, double x, double y) {
        boolean fait = Campagne.reussie(id, mode);
        String t = (fait ? "✔ " : "✗ ") + nom;
        ui.gauche(t, x, y, 12, true, fait ? "#7dff6a" : "#888888");
        return x + largeur(ui.g, t, police(12, true, 0)) + 16;
    }

    /** Celles de l'histoire. */
    private void difficulte(Ui ui, double x, double y) {
        if (Vertige.sousCafe()) { ui.gauche("Difficulté : Sous café", x + 14, y + 24, 13, true, "#aaaaaa"); return; }
        boolean bebe = Bebe.choisi();
        ui.bloc(x, y, L, 38, Ui.BORD);
        ui.gauche("Difficulté :", x + 14, y + 24, 13, true, "#aaaaaa");
        ui.bouton("Normal", x + 122, y + 4, 208, 30, 14, !bebe && !f.hardcore ? Ui.Style.CHOISI : Ui.Style.CONTOUR, () -> f.difficulte(false));
        ui.bouton("Hardcore", x + 338, y + 4, 208, 30, 14, !bebe && f.hardcore ? Ui.Style.CHOISI : Ui.Style.CONTOUR, () -> f.difficulte(true));
        ui.bouton("🍼 Bébé", x + 554, y + 4, 208, 30, 14, bebe ? Ui.Style.CHOISI : Ui.Style.CONTOUR, () -> { if (!bebe) f.montrer(new EcranBebe(f, () -> new EcranCampagne(f))); });
    }
}
