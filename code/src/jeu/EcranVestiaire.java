package jeu;

import static jeu.Dessin.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;

/** La cabine à gauche, toutes les tenues à droite : survoler pour essayer, cliquer pour porter. */
class EcranVestiaire extends Menu {
    private Perso perso;
    private Tenue essai;
    private Caisse.Dechet dechet;
    private double age, dt;

    private final EcranCaisses boutique;   // celle d'où on vient
    EcranVestiaire(Fenetre f) { this(f, null); }
    EcranVestiaire(Fenetre f, EcranCaisses boutique) { super(f); this.boutique = boutique; choisir(f.perso); }
    @Override public void dessinerFond(Graphics2D g, double dt) { super.dessinerFond(g, dt); age += this.dt = dt; }
    @Override public void retour() { f.montrer(boutique != null ? boutique : new EcranCaisses(f)); }
    private void choisir(Perso p) { perso = p; essayer(Tenue.portee(p)); }
    private void essayer(Tenue t) { if (t != essai || dechet != null) age = 0; essai = t; dechet = null; }
    private boolean connue(Tenue t) { return t == null || t.possedee(perso); }

    @Override public void dessiner(Ui ui) {
        Graphics2D g = ui.g;
        ui.voile(0, 0, 0, 0.92);
        double y = ui.carte(640, 384, "VESTIAIRE", 23, 19.2, Ui.ROUGE, Ui.ROUGE, "#333333"), x = ui.cx() - 300;
        for (Perso p : Perso.values()) {
            double ox = x + p.ordinal() * 151.5;
            boolean survol = ui.zone(ox, y + 35, 145.5, 28.7, true, () -> choisir(p)), actif = p == perso;
            if (actif || survol) rect(g, ox, y + 35, 145.5, 28.7, actif ? "#3a8dff" : Ui.BLANC); else ui.cadre(ox, y + 35, 145.5, 28.7, 2, "#555555");
            ui.texte(p.nom + " " + Tenue.possedees(p) + "/" + Tenue.pour(p).size(), ox + 72.7, y + 53.5, 12.8, false, actif ? Ui.BLANC : survol ? "#000000" : Ui.GRIS);
            if (Progres.liste("nouveautes").stream().anyMatch(n -> n.startsWith(p.name().toLowerCase() + ":"))) ui.pastille(ox + 145.5, y + 35, temps());
        }

        double tx = x + 197, ty = y + 71.7;
        boolean regarde = false;
        List<Tenue> tenues = Tenue.pour(perso);
        for (int i = 0; i <= tenues.size(); i++) regarde |= tenue(ui, i == 0 ? null : tenues.get(i - 1), tx + i % 5 * 81.8, ty + i / 5 * 70);
        Caisse.Dechet[] d = Caisse.Dechet.values();
        int trouves = 0;
        for (Caisse.Dechet q : d) if (q.combien() > 0) trouves++;
        ui.texte("Collection inutile : " + trouves + " / " + d.length, tx + 201, y + 223, 11.2, false, "#999999");
        double total = -5;
        for (Caisse.Dechet q : d) total += 5 + largeurDechet(g, q);
        double dx = tx + 201 - total / 2;
        for (Caisse.Dechet q : d) {
            double l = largeurDechet(g, q);
            int n = q.combien();
            boolean survol = ui.zone(dx, y + 231.3, l, 20, true, null);
            if (survol) { dechet = q; regarde = true; }
            ui.cadre(dx, y + 231.3, l, 20, 1, survol ? Ui.BLANC : "#666666");
            ui.texte(n > 0 ? q.emoji + " ×" + n : "?", dx + l / 2, y + 245, 11.2, false, n > 0 ? Ui.BLANC : "#777777");
            dx += l + 5;
        }
        if (!regarde) essayer(Tenue.portee(perso));   // la souris s'en va : il remet la tenue qu'il porte vraiment

        Rarete r = essai == null ? null : essai.rarete();
        String couleur = dechet != null ? "#9a9a9a" : r == null ? Ui.BLANC : r.couleur, titre, texte;
        if (dechet != null) { boolean a = dechet.combien() > 0; titre = a ? dechet.nom + " ×" + dechet.combien() : "???"; texte = a ? dechet.texte : "Pas encore trouvé. Rien ne presse : il ne sert à rien."; }
        else {
            String portee = Tenue.portee(perso) == essai ? " · ✓ portée" : "";
            titre = essai == null ? perso.nom + " · Par défaut" + portee : (connue(essai) ? essai.nom() : "???") + " · " + r.nom + portee;
            texte = essai == null ? perso.description : connue(essai) ? essai.texte() : "Pas encore à toi. Elle se cache dans une caisse douteuse.";
        }
        cabine(ui, x, y + 71.7, couleur);
        arrondi(g, x, y + 260.7, 600, 62, 6, "#444444");
        arrondi(g, x + 1, y + 261.7, 598, 60, 5, "#151515");
        int n = lignes(g, texte, 580, police(12, false, 0));
        ui.texte(titre, ui.cx(), y + 291 - n * 7.5, 13.6, true, couleur);
        paragraphe(g, texte, ui.cx(), y + 309 - n * 7.5, 580, 15, police(12, false, 0), "#cccccc", 0);
        ui.parDefaut();
        ui.bouton("FERMER", x, y + 330.7, 600, 40, 17.6, Ui.Style.PLEIN, this::retour);
    }
    private static double largeurDechet(Graphics2D g, Caisse.Dechet q) { return q.combien() > 0 ? largeur(g, q.emoji + " ×" + q.combien(), police(11.2, false, 0)) + 14 : 20.7; }

    private boolean tenue(Ui ui, Tenue t, double x, double y) {
        Graphics2D g = ui.g;
        boolean connue = connue(t), portee = Tenue.portee(perso) == t;
        boolean survol = ui.zone(x, y, 75.8, 64, true, connue ? () -> Tenue.porter(perso, t) : null);
        String cle = t == null ? "" : t.cle(perso);
        if (survol) {
            essayer(t);
            if (t != null && Progres.liste("nouveautes").contains(cle)) { Progres.retirer("nouveautes", cle); Sauvegarde.sauver(); }
        }
        Color c = Color.decode(t == null ? "#888888" : t.rarete().couleur);
        if (portee) arrondi(g, x - 2, y - 2, 79.8, 68, 8, Ui.BLANC);
        arrondi(g, x, y, 75.8, 64, 6, "#151515");
        g.setPaint(new GradientPaint(0, (float) y + 64, new Color(c.getRed(), c.getGreen(), c.getBlue(), survol ? 178 : 89), 0, (float) y + 14, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)));
        rect(g, x, y, 75.8, 64);
        g.setColor(c);
        g.setStroke(connue ? new BasicStroke(2) : new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 5, 3 }, 0));
        g.draw(new RoundRectangle2D.Double(x + 1, y + 1, 73.8, 62, 10, 10));
        BufferedImage img = Tenue.sprites(perso, t).arret();
        if (connue) image(g, Tenue.filtrer(t, img, temps()), x + 8, y + 2, 60, 60);
        else { alpha(g, 0.55); image(g, Images.ombre(img), x + 8, y + 2, 60, 60); alpha(g, 1); }
        if (portee) { couleur(g, Ui.BLANC); ovale(g, x + 64, y + 12, 8, 8); ui.texte("✓", x + 64, y + 16, 12, true, "#151515"); }
        if (t != null && Progres.liste("nouveautes").contains(cle)) ui.pastille(x + 75.8, y, temps());
        return survol;
    }

    /** La cabine : toile de tente, projecteur à la couleur de la rareté, et le perso qui marche, souffle et tire. */
    private void cabine(Ui ui, double x, double y, String couleur) {
        Graphics2D g = ui.g;
        var avant = g.getTransform();
        Shape decoupe = g.getClip();
        arrondi(g, x, y, 187, 180, 6, "#444444");
        g.clip(new java.awt.geom.Rectangle2D.Double(x + 2, y + 2, 183, 176));
        g.translate(x + 2, y + 2);
        g.scale(183 / 104.0, 176 / 100.0);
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
            double phase = age % 3.9, pas = phase / 0.27;
            boolean marche = phase < 2.4, tire = phase >= 3.6;
            if (!connue(essai)) image(g, Images.ombre(s.arret()), 20, sol - 62, 64, 64);
            else Tenue.dessiner(g, essai, tire ? s.tir() : marche ? s.marche()[(int) pas % 4] : s.arret(), 20 - (tire ? 2 : 0), sol - 62, 64,
                marche ? (pas % 1 > 0.5 ? 1 : 0) : tire ? 1 : Math.sin(age * Math.PI * 1.2) > 0.2 ? 1 : 0, age);
        }
        g.setTransform(avant);
        g.setClip(decoupe);
    }
}
