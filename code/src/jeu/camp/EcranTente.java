package jeu.camp;

import static jeu.base.Dessin.*;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import jeu.Fenetre;
import jeu.base.Album;
import jeu.base.Boite;
import jeu.base.Donnees;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.camp.Horloge.Moment;
import jeu.commandes.Manette;
import jeu.ecrans.Ecran;
import jeu.ecrans.Menu;
import jeu.ecrans.MenuPrincipal;
import jeu.ecrans.Ui;
import jeu.monstres.Espece;
import jeu.partie.Dialogue;
import jeu.partie.Orateur;
import jeu.progression.Sauvegarde;

/** Dans une tente. Chaque chose a sa place, et n'est là qu'une fois gagnée : rien ne dit ce qui manque. */
public final class EcranTente extends Menu {
    private static final int FENETRE_X = 386, FENETRE_Y = 50, COUVERTURE_X = 237, COUVERTURE_Y = 121, CADRE_X = 250, CADRE_Y = 57;
    private static final Boite PHOTO = new Boite(255, 66, 34, 19), CADRE = new Boite(CADRE_X, CADRE_Y, 44, 33);
    private static final double DOIGT = 44;          // de quoi viser sans s'appliquer
    static final String ACCROCHEE = "tente.photo";   // le nom du fichier dans le cadre
    private final Ecran avant;                       // d'où l'on vient : le camp, ou le menu
    private Tente tente;
    private String nom = "", phrase = "", cle = "";
    private List<Tente.Objet> contenu = List.of();
    private BufferedImage piece;

    public EcranTente(Fenetre f, Tente tente, Ecran avant) { super(f); this.tente = tente; this.avant = avant; }
    @Override public void retour() { f.montrer(avant instanceof EcranCamp ? new EcranCamp(f) : new MenuPrincipal(f)); }

    /* ---------- Toucher ---------- */
    private static final Donnees TOUCHES = Donnees.lire("camp/touches");
    private final Reactions reactions = new Reactions();
    private boolean eteinte;                         // on a touché à la lampe
    private int essais;                              // combien de fois on a touché à ce qu'il ne fallait pas
    private final Dialogue dialogue = new Dialogue(); // celui à qui est la tente, quand on le dérange

    private void toucher(Tente.Objet o) {
        double x = bord(), p = Tente.PIXEL;
        if (o.bruit().a("geste")) for (Tente.Pose q : o.poses()) if (!fixe(q)) {
            BufferedImage i = img("tentes/" + tente.id() + "/" + q.image());
            reactions.bouger(o.id(), i, null, x + q.x() * p, q.y() * p, i.getWidth() * p, i.getHeight() * p, o.bruit().texte("geste"), o.poses().indexOf(q));
        }
        Boite b = o.zone() != null ? o.zone() : new Boite(o.poses().getFirst().x(), o.poses().getFirst().y(), 40, 20);
        reactions.jouer(o.bruit(), x + (b.x() + b.l() / 2) * p, (b.y() + b.h() / 2) * p);
        nom = o.nom(); phrase = o.dit();
        if (!o.interdit() || tente.menaces.isEmpty()) return;
        phrase = "";
        boolean derniere = ++essais >= tente.menaces.size();
        dialogue.dire(Orateur.valueOf(tente.name()), tente.menaces.get(essais - 1), "Suite ▶", () -> { if (derniere) sortir(); });
    }
    /** Les ombres restent par terre. */
    private static boolean fixe(Tente.Pose p) { return p.image().endsWith("-ombre"); }
    /** Trois fois, c'est trop : on nous met dehors. */
    private void sortir() { Son.effet("impactTerre"); f.montrer(new EcranCamp(f)); }
    @Override public boolean touche(int code, boolean appui) { return dialogue.ouvert() && appui && dialogue.touche(code) || super.touche(code, appui); }
    @Override public boolean manette(Manette.Bouton b) { return dialogue.ouvert() && dialogue.manette(b) || super.manette(b); }
    /** À côté des objets : les meubles, la lampe, la toile. */
    @Override public void clic(double xe, double ye) {
        double k = f.ui.l / Monde.largeur, x = xe / k, y = (ye - f.ui.cy()) / k + Monde.HAUTEUR / 2, tx = (x - bord()) / Tente.PIXEL, ty = y / Tente.PIXEL;
        if (dialogue.ouvert()) return;
        for (Tente.Objet o : contenu.reversed()) for (Tente.Pose q : o.poses()) {
            BufferedImage i = img("tentes/" + tente.id() + "/" + q.image());
            int u = (int) Math.floor(tx - q.x()), v = (int) Math.floor(ty - q.y());
            if (u >= 0 && v >= 0 && u < i.getWidth() && v < i.getHeight() && i.getRGB(u, v) >>> 24 > 128) { toucher(o); return; }
        }
        phrase = "";
        for (Donnees d : TOUCHES.liste("tente")) {
            double[] z = d.nombres("zone");
            if (!new Boite(z[0], z[1], z[2], z[3]).contient(tx, ty)) continue;
            if (d.a("lampe")) eteinte = !eteinte;
            if (d.a("passant")) passant = 0;
            if (d.a("geste")) {   // un meuble : on secoue ce morceau de l'image
                int u = Math.max(0, (int) z[0]), v = Math.max(0, (int) z[1]), l = Math.min((int) z[2], Tente.LARGEUR - u), h = Math.min((int) z[3], Tente.HAUTEUR - v);
                reactions.bouger("meuble", copie(piece, u, v, l, h), null, bord() + u * Tente.PIXEL, v * Tente.PIXEL, l * Tente.PIXEL, h * Tente.PIXEL, d.texte("geste"), 0);
            }
            reactions.jouer(d, x, y);
            return;
        }
        reactions.jouer(Donnees.RIEN, x, y);
    }

    static BufferedImage copie(BufferedImage i, int x, int y, int l, int h) {
        BufferedImage r = Images.vide(l, h);
        Graphics2D g = r.createGraphics();
        g.drawImage(i, -x, -y, null);
        g.dispose();
        return r;
    }
    /** Quelqu'un passe derrière la fenêtre : -1, personne. */
    private double passant = -1;
    private static final double TRAVERSEE = 3;
    private void passant(Graphics2D g, double x) {
        BufferedImage i = Reactions.teintee(Espece.NORMAL.marche[(int) (passant * 6) % Espece.NORMAL.marche.length], new Color(20, 14, 24, 200));
        var avant = g.getClip();
        java.awt.geom.Area vitres = new java.awt.geom.Area();
        for (int[] v : new int[][] { { 388, 53, 18, 10 }, { 408, 53, 18, 10 }, { 388, 65, 18, 10 }, { 408, 65, 18, 10 } }) vitres.add(new java.awt.geom.Area(new java.awt.geom.Rectangle2D.Double(x + v[0] * 2, v[1] * 2, v[2] * 2, v[3] * 2)));
        g.clip(vitres);
        alpha(g, 0.85);
        image(g, i, x + 860 - 130 * passant / TRAVERSEE, 100, 72, 72);
        alpha(g, 1);
        g.setClip(avant);
    }

    private void aller(int sens) {
        reactions.oublier();
        essais = 0;
        List<Tente> l = Tente.montees();
        tente = l.get(Math.floorMod(l.indexOf(tente) + sens, l.size()));
        phrase = "";
    }

    /* ---------- La tente ---------- */
    /** x du bord gauche des images dans le monde : on en montre le milieu. */
    private static double bord() { return Monde.largeur / 2 - Tente.LARGEUR * Tente.PIXEL / 2.0; }
    @Override public void dessinerFond(Graphics2D g, double dt) {
        avancer(dt);
        reactions.avancer(dt);
        dialogue.maj(dt);
        if (passant >= 0 && (passant += dt) > TRAVERSEE) passant = -1;
        preparer();
        double x = bord();
        rect(g, 0, 0, Monde.largeur, Monde.HAUTEUR, "#14100a");
        if (tente == Tente.SOUVENIRS) photo(g, x + PHOTO.x() * Tente.PIXEL, PHOTO.y() * Tente.PIXEL, PHOTO.l() * Tente.PIXEL, PHOTO.h() * Tente.PIXEL);
        image(g, piece, x, 0, Tente.LARGEUR * Tente.PIXEL, Tente.HAUTEUR * Tente.PIXEL);
        if (passant >= 0) passant(g, x);
        reactions.gestes(g, teinte());
        reactions.eclats(g);
    }
    private static BufferedImage img(String nom) { return Images.une("camp/" + nom); }
    /** Tout ce qui ne bouge pas, en une image ; refaite si quelque chose arrive, ou si l'heure tourne. */
    private void preparer() {
        Moment m = Horloge.moment();
        contenu = tente.contenu();
        String neuve = tente + " " + m + eteinte + Horloge.saison() + contenu.stream().map(o -> reactions.bouge(o.id()) ? "~" + o.id() : o.id()).toList();
        if (neuve.equals(cle)) return;
        cle = neuve;
        String dossier = "tentes/" + tente.id() + "/";
        piece = Images.vide(Tente.LARGEUR, Tente.HAUTEUR);
        Graphics2D g = piece.createGraphics();
        g.drawImage(img("fenetres/fenetre-" + m.id() + "-" + Horloge.saison().id()), FENETRE_X, FENETRE_Y, null);
        g.drawImage(img(dossier + "vide"), 0, 0, null);
        if (tente == Tente.SOUVENIRS) {
            g.drawImage(img(dossier + "couverture-" + Horloge.saison().id()), COUVERTURE_X, COUVERTURE_Y, null);
            g.drawImage(img(dossier + "cadre"), CADRE_X, CADRE_Y, null);
            g.setComposite(AlphaComposite.Clear);        // la photo se voit à travers
            g.fillRect((int) PHOTO.x(), (int) PHOTO.y(), (int) PHOTO.l(), (int) PHOTO.h());
        }
        g.setComposite(AlphaComposite.SrcOver);
        for (Tente.Objet o : contenu) for (Tente.Pose p : o.poses()) if (fixe(p) || !reactions.bouge(o.id())) g.drawImage(img(dossier + p.image()), p.x(), p.y(), null);
        g.setColor(teinte(m));
        g.fillRect(0, 0, Tente.LARGEUR, Tente.HAUTEUR);
        if (eteinte) { g.setColor(new Color(4, 6, 18, 120)); g.fillRect(0, 0, Tente.LARGEUR, Tente.HAUTEUR); }
        else { alpha(g, m == Moment.SOIR || m == Moment.NUIT ? 1 : 0.3); g.drawImage(img("lumiere"), 0, 0, null); }
        g.dispose();
    }
    private static Color teinte(Moment m) { return switch (m) { case MATIN -> new Color(255, 216, 160, 15); case JOUR -> new Color(0, 0, 0, 0); case SOIR -> new Color(58, 28, 48, 56); case NUIT -> new Color(6, 10, 30, 92); }; }
    /** Pour ce qui bouge par-dessus : la même ombre que le reste (null : rien à assombrir). */
    private Color teinte() { return eteinte ? new Color(4, 6, 18, 130) : Horloge.moment() == Moment.JOUR ? null : teinte(Horloge.moment()); }
    /** La photo choisie, recadrée ; sans photo (ou si elle a été effacée), le cadre est vide. */
    private static void photo(Graphics2D g, double x, double y, double l, double h) {
        rect(g, x, y, l, h, "#2a2018");
        String nom = Sauvegarde.lire(ACCROCHEE, "");
        BufferedImage i = nom.isEmpty() ? null : Album.image(nom, 480);
        if (i == null || i == Album.ILLISIBLE) return;
        double k = Math.max(l / i.getWidth(), h / i.getHeight()), li = i.getWidth() * k, hi = i.getHeight() * k;
        var decoupe = g.getClip();
        Object lissage = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.clip(new java.awt.geom.Rectangle2D.Double(x, y, l, h));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        image(g, i, x + (l - li) / 2, y + (h - hi) / 2, li, hi);
        if (lissage != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, lissage);
        g.setClip(decoupe);
    }

    /* ---------- Ce qu'on touche ---------- */
    @Override public void dessiner(Ui ui) {
        if (dialogue.ouvert()) { dialogue.dessiner(ui, true); return; }   // on l'écoute d'abord
        Graphics2D g = ui.g;
        double k = ui.l / Monde.largeur, p = k * Tente.PIXEL, x0 = bord() * k, y0 = ui.cy() - Monde.HAUTEUR / 2 * k;   // un pixel de la tente dans l'interface
        List<Tente.Objet> l = contenu.stream().filter(o -> o.zone() != null).toList();
        List<Boite> formes = new java.util.ArrayList<>(l.stream().map(Tente.Objet::zone).toList());
        if (tente == Tente.SOUVENIRS) formes.add(CADRE);
        List<Boite> zones = Tente.elargir(formes, DOIGT / p);
        for (int i = 0; i < zones.size(); i++) {
            Boite z = zones.get(i), b = formes.get(i);
            Tente.Objet o = i < l.size() ? l.get(i) : null;
            boolean album = o == null || o.id().equals("album");
            if (!ui.zone(x0 + z.x() * p, y0 + z.y() * p, z.l() * p, z.h() * p, true, () -> { if (album) f.montrer(new EcranAlbum(f, avant)); else toucher(o); })) continue;
            if (o != null && reactions.bouge(o.id())) continue;      // il bouge : on ne l'éclaire pas en plus
            if (o == null) { ui.cadre(x0 + b.x() * p, y0 + b.y() * p, b.l() * p, b.h() * p, 2, Ui.OR); continue; }
            alpha(g, 0.4 + 0.12 * Math.sin(temps() * 5));
            for (Tente.Pose q : o.poses()) { BufferedImage s = Images.filtree(img("tentes/" + tente.id() + "/" + q.image()), Images.Filtre.BLANC); image(g, s, x0 + q.x() * p, y0 + q.y() * p, s.getWidth() * p, s.getHeight() * p); }
            alpha(g, 1);
        }
        if (!phrase.isEmpty()) {
            double large = 560, h = 16 + 19 * lignes(g, phrase, large - 28, police(14.4, true, 0)), y = Math.max(6, y0 + 8), titre = nom.isEmpty() ? 0 : 16;
            ui.bloc(ui.cx() - large / 2, y, large, h + titre, Ui.BORD);
            if (titre > 0) ui.ajuste(nom, ui.cx(), y + 18, 12, true, large - 28, Ui.OR, 0);   // ce que c'est
            paragraphe(g, phrase, ui.cx(), y + 21 + titre, large - 28, 19, police(14.4, true, 0), "#f4efe0", 0);
        }
        // Les boutons, sur le plancher : aucun objet ne descend jusque-là
        double y = Math.min(y0 + 166 * p, ui.h - 44);
        ui.parDefaut();
        ui.bouton("◀ RETOUR", ui.cx() - 384, y, 112, 34, 13, Ui.Style.CONTOUR, this::retour);
        ui.bouton("◀", ui.cx() - 168, y, 44, 34, 15, Ui.Style.CONTOUR, () -> aller(-1));
        ui.bloc(ui.cx() - 118, y, 236, 34, Ui.BORD);
        ui.ajuste(tente.titre, ui.cx(), y + 22, 14.4, true, 220, Ui.BLANC, 0);
        ui.bouton("▶", ui.cx() + 124, y, 44, 34, 15, Ui.Style.CONTOUR, () -> aller(1));
    }
}
