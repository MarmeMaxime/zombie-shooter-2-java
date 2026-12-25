package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.List;
import jeu.Fenetre;
import jeu.base.Images;
import jeu.boutique.Caisse;
import jeu.persos.Perso;
import jeu.persos.Rarete;
import jeu.persos.Tenue;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** La cabine à gauche, toutes les tenues à droite : survoler pour essayer, cliquer pour porter. */
public class EcranVestiaire extends Menu {
    @Override protected Lieu lieu() { return Lieu.CASIERS; }
    private static final double COTE = 93.6;   // une case
    private Perso perso;
    private Tenue essai;
    private Caisse.Dechet dechet;
    private double age;

    private final Ecran avant;             // celui d'où on vient
    public EcranVestiaire(Fenetre f) { this(f, new MenuPrincipal(f)); }
    public EcranVestiaire(Fenetre f, Ecran avant) { super(f); this.avant = avant; choisir(f.perso); }
    @Override public void dessinerFond(Graphics2D g, double dt) { super.dessinerFond(g, dt); age += dt; }
    @Override public void retour() { f.montrer(avant); }
    private void choisir(Perso p) { perso = p; essayer(Tenue.portee(p)); }
    private void essayer(Tenue t) { if (t != essai || dechet != null) age = 0; essai = t; dechet = null; }
    private boolean connue(Tenue t) { return t == null || t.possedee(perso); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "VESTIAIRE"), x = ui.cx() - Ui.LARGE / 2, l = (Ui.LARGE - 24) / 4;
        for (Perso p : Perso.values()) {
            double ox = x + p.ordinal() * (l + 8);
            ui.onglet(p.nom, Tenue.possedees(p) + " / " + Tenue.pour(p).size(), ox, y, l, 34, p == perso, () -> choisir(p));
            if (Progres.liste("nouveautes").stream().anyMatch(n -> n.startsWith(p.name().toLowerCase() + ":"))) ui.pastille(ox + l - 4, y + 4, temps());
        }
        double tx = x + 268;
        boolean regarde = false;
        List<Tenue> tenues = Tenue.pour(perso);
        for (int i = 0; i <= tenues.size(); i++) regarde |= tenue(ui, i == 0 ? null : tenues.get(i - 1), tx + i % 5 * (COTE + 8), y + 42 + i / 5 * (COTE + 8));
        regarde |= collection(ui, tx, y + 252, 500);
        if (!regarde) essayer(Tenue.portee(perso));   // la souris s'en va : il remet la tenue qu'il porte vraiment
        details(ui, x, y);
    }
    /** Les trouvailles qui ne servent à rien ; rend true si la souris en regarde une. */
    private boolean collection(Ui ui, double x, double y, double l) {
        boolean regarde = false;
        Caisse.Dechet[] d = Caisse.Dechet.values();
        int trouves = 0;
        for (Caisse.Dechet q : d) if (q.combien() > 0) trouves++;
        ui.bloc(x, y, l, 30, Ui.BORD);
        ui.gauche("Collection inutile : " + trouves + " / " + d.length, x + 12, y + 19, 11.5, true, "#aaaaaa");
        double dx = x + l - 5;
        for (int i = d.length - 1; i >= 0; i--) {
            Caisse.Dechet q = d[i];
            int n = q.combien();
            String t = n > 0 ? q.emoji + " ×" + n : "?";
            double lt = Math.max(22, largeur(ui.g, t, police(11.2, false, 0)) + 12);
            dx -= lt + 4;
            boolean survol = ui.zone(dx, y + 5, lt, 20, true, null);
            if (survol) { dechet = q; regarde = true; }
            ui.cadre(dx, y + 5, lt, 20, 1, survol ? Ui.BLANC : "#666666");
            ui.texte(t, dx + lt / 2, y + 19, 11.2, false, n > 0 ? Ui.BLANC : "#777777");
        }
        return regarde;
    }
    /** La cabine, et ce qu'on y essaie. */
    private void details(Ui ui, double x, double y) {
        Rarete r = essai == null ? null : essai.rarete();
        String couleur = dechet != null ? "#9a9a9a" : r == null ? Ui.BLANC : r.couleur, titre, texte;
        if (dechet != null) { boolean a = dechet.combien() > 0; titre = a ? dechet.nom + " ×" + dechet.combien() : "???"; texte = a ? dechet.texte : "Pas encore trouvé. Rien ne presse : il ne sert à rien."; }
        else {
            String portee = Tenue.portee(perso) == essai ? " · ✓ portée" : "";
            titre = essai == null ? perso.nom + " · Par défaut" + portee : (connue(essai) ? essai.nom() : "???") + " · " + r.nom + portee;
            texte = essai == null ? perso.description : connue(essai) ? essai.texte() : "Pas encore à toi. Elle se cache dans une caisse douteuse.";
        }
        cabine(ui, x, y + 42, couleur);
        ui.bloc(x, y + 290, Ui.LARGE, 58, Ui.BORD);
        rect(ui.g, x, y + 290, 3, 58, couleur);
        int n = lignes(ui.g, texte, Ui.LARGE - 32, police(12, false, 0));
        ui.ajuste(titre, ui.cx(), y + 318 - n * 6, 14.5, true, Ui.LARGE - 32, couleur, 0);
        paragraphe(ui.g, texte, ui.cx(), y + 336 - n * 6, Ui.LARGE - 32, 14, police(12, false, 0), "#cccccc", 0);
    }

    private boolean tenue(Ui ui, Tenue t, double x, double y) {
        Graphics2D g = ui.g;
        boolean connue = connue(t), portee = Tenue.portee(perso) == t;
        boolean survol = ui.zone(x, y, COTE, COTE, true, connue ? () -> Tenue.porter(perso, t) : null);
        String cle = t == null ? "" : t.cle(perso);
        if (survol) {
            essayer(t);
            if (t != null && Progres.liste("nouveautes").contains(cle)) { Progres.retirer("nouveautes", cle); Sauvegarde.sauver(); }
        }
        Color c = Color.decode(t == null ? "#888888" : t.rarete().couleur);
        rect(g, x, y, COTE, COTE, "#151515");
        g.setPaint(new GradientPaint(0, (float) (y + COTE), new Color(c.getRed(), c.getGreen(), c.getBlue(), survol ? 178 : 89), 0, (float) (y + COTE * 0.2), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)));
        rect(g, x, y, COTE, COTE);
        g.setColor(c);
        g.setStroke(connue ? new BasicStroke(2) : new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 5, 3 }, 0));
        g.draw(new java.awt.geom.Rectangle2D.Double(x + 1, y + 1, COTE - 2, COTE - 2));
        BufferedImage img = Tenue.sprites(perso, t).arret();
        if (connue) image(g, Tenue.filtrer(t, img, temps()), x + 6, y + 6, COTE - 12, COTE - 12);
        else { alpha(g, 0.55); image(g, Images.ombre(img), x + 6, y + 6, COTE - 12, COTE - 12); alpha(g, 1); }
        if (portee) {
            ui.cadre(x - 3, y - 3, COTE + 6, COTE + 6, 3, Ui.OR);
            couleur(g, Ui.OR); ovale(g, x + COTE - 13, y + 13, 9, 9);
            ui.texte("✓", x + COTE - 13, y + 17.5, 13, true, "#151515");
        }
        if (t != null && Progres.liste("nouveautes").contains(cle)) ui.pastille(x + COTE - 3, y + 3, temps());
        return survol;
    }

    /** La cabine : toile de tente, projecteur à la couleur de la rareté, et le perso qui marche, souffle et tire. */
    private void cabine(Ui ui, double x, double y, String couleur) {
        Graphics2D g = ui.g;
        var avant = g.getTransform();
        Shape decoupe = g.getClip();
        rect(g, x, y, 260, 240, Ui.BORD);
        g.clip(new java.awt.geom.Rectangle2D.Double(x + 1, y + 1, 258, 238));
        g.translate(x + 1, y + 1);
        g.scale(258 / 104.0, 238 / 100.0);
        double sol = 86;
        rect(g, 0, 0, 104, sol, "#2c3426");
        for (int k = 0; k < 104; k += 13) { rect(g, k, 0, 4, sol, "#262d21"); rect(g, k + 4, 0, 1, sol, "#353f2e"); }
        rect(g, 0, 0, 104, 5, "#1a1f16"); rect(g, 0, 5, 104, 1, "#4a5840");
        for (int k = 6; k < 104; k += 14) rect(g, k, 2, 2, 2, "#c8a06a");
        rect(g, 0, sol, 104, 14, "#4a2a1a"); rect(g, 0, sol, 104, 1, "#6e4026");
        for (int k = 10; k < 104; k += 21) rect(g, k, sol + 1, 1, 13, "#3a2014");
        Path2D lumiere = new Path2D.Double();
        lumiere.moveTo(44, 6); lumiere.lineTo(60, 6); lumiere.lineTo(92, sol + 4); lumiere.lineTo(12, sol + 4);
        couleur(g, couleur);
        alpha(g, 0.13); g.fill(lumiere); alpha(g, 1);
        rect(g, 16, sol + 1, 72, 2);
        rect(g, 16, sol + 3, 72, 5, "#1c1210");
        if (dechet != null) texte(g, dechet.combien() > 0 ? dechet.emoji : "?", 52, sol - 18 + Math.round(Math.sin(age * 2) * 2), police(40, false, 0), Ui.BLANC, 0, null);
        else {
            Tenue.Sprites s = Tenue.sprites(perso, essai);
            double phase = age % 3.9, pas = phase / 0.135;
            boolean marche = phase < 2.4, tire = phase >= 3.6;
            if (!connue(essai)) image(g, Images.ombre(s.arret()), 20, sol - 62, 64, 64);
            else Tenue.dessiner(g, essai, tire ? s.tir() : marche ? s.marche()[(int) pas % 8] : s.arret(), 20 - (tire ? 2 : 0), sol - 62, 64,
                marche ? 0 : tire ? 1 : Math.sin(age * Math.PI * 1.2) > 0.2 ? 1 : 0, age);
        }
        g.setTransform(avant);
        g.setClip(decoupe);
    }
}
