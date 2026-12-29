package jeu.partie;

import static jeu.base.Dessin.*;
import java.awt.Color;
import java.awt.event.KeyEvent;
import java.util.List;
import jeu.base.Donnees;
import jeu.base.Son;
import jeu.commandes.Manette;
import jeu.ecrans.Ui;

/** La boîte de dialogue : quelqu'un parle, on l'accepte, la suite arrive. Tant qu'elle est ouverte, la partie attend. */
public final class Dialogue {
    /** Une réplique. « action » : ce qui se passe à ce moment-là dans la scène (vide : rien). */
    public record Replique(Orateur qui, String texte, String bouton, String action) {
        Replique(Orateur qui, String texte) { this(qui, texte, "", ""); }
        public static Replique de(Orateur qui, String texte) { return new Replique(qui, texte); }
        /** Les répliques écrites dans les données de l'histoire. */
        public static List<Replique> toutes(Donnees d) { return d.liste().stream().map(r -> new Replique(Orateur.de(r.texte("qui")), r.texte("texte"), r.texte("bouton"), r.texte("action"))).toList(); }
        public Replique bouton(String b) { return new Replique(qui, texte, b, action); }
        Replique action(String a) { return new Replique(qui, texte, bouton, a); }
    }
    /** Une réplique de la campagne reste au moins ce temps-là : on tire avec Espace, il ne faut pas la passer sans l'avoir vue. */
    public static final double LECTURE = 1;
    private static final double SYLLABE = 0.13;

    private Orateur qui;
    private String texte, bouton;
    private Runnable suite, avant;
    private boolean passer, bouche;
    private double age, bloque, parole, syllabe;

    public boolean ouvert() { return qui != null; }
    /** Elle vient d'apparaître : on tirait peut-être encore. */
    public boolean recente() { return qui != null && age < 0.6; }
    /** Il bouge encore les lèvres. */
    public boolean parle(Orateur o) { return qui == o && age < parole; }
    public boolean bouche(Orateur o) { return qui == o && bouche; }
    Orateur orateur() { return qui; }

    public void dire(Orateur o, String t, String nomBouton, Runnable ensuite) { dire(o, t, nomBouton, 0, false, ensuite, null); }
    /** attente : secondes avant de pouvoir accepter ; passer : d'autres répliques suivent ; precedente : pour revenir en arrière. */
    public void dire(Orateur o, String t, String nomBouton, double attente, boolean passer, Runnable ensuite, Runnable precedente) {
        qui = o; texte = t; bouton = nomBouton; bloque = attente; suite = ensuite; avant = precedente;
        this.passer = passer;
        age = syllabe = 0;
        bouche = false;
        parole = Math.min(2.6, 0.4 + t.length() * 0.03);
        if (o.parRadio()) Son.effet("radio");
    }
    /** Plusieurs répliques à la suite. */
    public void raconter(List<Replique> lignes, Runnable ensuite) { raconter(lignes, 0, false, ensuite); }
    private void raconter(List<Replique> lignes, int i, boolean relue, Runnable ensuite) {
        if (i >= lignes.size()) { ensuite.run(); return; }
        Replique r = lignes.get(i);
        dire(r.qui, r.texte, r.bouton.isEmpty() ? "Suite ▶" : r.bouton, relue ? 0 : LECTURE, i < lignes.size() - 1,
            () -> raconter(lignes, i + 1, false, ensuite), i > 0 ? () -> raconter(lignes, i - 1, true, ensuite) : null);
    }

    public void fermer() { qui = null; suite = avant = null; }
    public void valider() {
        if (qui == null || age < bloque) return;
        Runnable r = suite;
        fermer();
        if (r != null) r.run();
    }
    void revenir() {
        if (qui == null || avant == null) return;
        Runnable r = avant;
        fermer();
        r.run();
    }
    /** Toute la discussion d'un coup : chaque réplique est acceptée, avec ce qu'elle déclenche. */
    public void toutPasser() { while (qui != null) { age = bloque; valider(); } }

    public void maj(double dt) {
        if (qui == null) return;
        age += dt;
        if ((syllabe += dt) < SYLLABE) return;
        syllabe -= SYLLABE;
        bouche = age < parole && !bouche;
        if (bouche && !qui.voix.isEmpty()) Son.effet(qui.voix);
    }

    /** Rend true si la touche l'a concerné. */
    public boolean touche(int code) {
        switch (code) {
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> valider();
            case KeyEvent.VK_LEFT -> revenir();
            case KeyEvent.VK_TAB -> toutPasser();
            default -> { return false; }
        }
        return true;
    }
    public boolean manette(Manette.Bouton b) {
        switch (b) { case A -> valider(); case B -> revenir(); case Y -> toutPasser(); default -> { return false; } }
        return true;
    }

    /** Au milieu de l'écran, le terrain assombri derrière ; ou à droite, pendant une scène. */
    public void dessiner(Ui ui, boolean scene) { dessiner(ui, scene, false); }
    public void dessiner(Ui ui, boolean scene, boolean aGauche) {
        if (qui == null) return;
        double l = scene ? Math.min(400, ui.l * 0.48) : Math.min(560, ui.l * 0.9), large = l - 116;
        int n = lignes(ui.g, texte, large, police(14.4, false, 0));
        double h = Math.max(104, 82.8 + 20.16 * n), x = scene ? aGauche ? 16 : ui.l - 16 - l : ui.cx() - l / 2, y = ui.cy() - h / 2, tx = x + 102;
        if (scene) for (int i = 8; i > 0; i--) { alpha(ui.g, 0.06); arrondi(ui.g, x - i, y + 4 - i, l + 2 * i, h + 2 * i, 6 + i, "#000000"); }
        else ui.voile(0, 0, 0, 0.45);
        alpha(ui.g, 1);
        arrondi(ui.g, x, y, l, h, 6, "#b0985c");
        arrondi(ui.g, x + 2, y + 2, l - 4, h - 4, 4, "#0f0f0f");
        portrait(ui, qui, bouche, x + 12, y + 12, 80, 1);
        ui.g.setColor(Color.WHITE);
        texte(ui.g, qui.nom.toUpperCase(), tx, y + 25, police(12.8, true, 1), "#e8c24a", -1, null);
        paragraphe(ui.g, texte, tx, y + 47.4, large, 20.16, police(14.4, false, 0), Ui.BLANC, -1);

        double by = y + h - 40.7, bx = tx;
        if (avant != null) bx = bouton(ui, "◀", "", bx, by, Ui.Style.DISCRET, this::revenir);
        ui.parDefaut();
        alpha(ui.g, age < bloque ? 0.4 : 1);
        bx = bouton(ui, bouton, "", bx, by, Ui.Style.CONTOUR, this::valider);
        alpha(ui.g, 1);
        if (passer) bouton(ui, "Tout passer ⏭", Manette.branchee() ? "Y" : "Tab", bx, by, Ui.Style.DISCRET, this::toutPasser);
    }
    private static double bouton(Ui ui, String t, String touche, double x, double y, Ui.Style style, Runnable action) {
        double l = largeur(ui.g, t, police(12.8, false, 0)) + (touche.isEmpty() ? 0 : 10 + largeur(ui.g, touche, police(8.3, false, 0))) + 28;
        ui.bouton(t, touche, x, y, l, 28.7, 12.8, style, action);
        return x + l + 6;
    }
    public static void portrait(Ui ui, Orateur o, boolean ouvert, double x, double y, double cote, double bord) {
        rect(ui.g, x, y, cote, cote, "#b0985c");
        rect(ui.g, x + bord, y + bord, cote - 2 * bord, cote - 2 * bord, "#3a2e1e");
        image(ui.g, o.visage(ouvert), x + bord, y + bord, cote - 2 * bord, cote - 2 * bord);
    }
}
