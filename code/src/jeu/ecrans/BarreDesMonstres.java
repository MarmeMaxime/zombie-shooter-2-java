package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import jeu.base.Dessin;
import jeu.base.Images;
import jeu.base.Langue;
import jeu.base.Monde;
import jeu.campagne.Campagne;
import jeu.commandes.Commande;
import jeu.commandes.Manette;
import jeu.modes.Cauchemar;
import jeu.monstres.Espece;
import jeu.partie.Partie;
import jeu.persos.Pouvoir;
import jeu.progression.Fiche;

/** Le mode Cauchemar à l'écran : la barre à droite, où l'on compose son groupe, celui qu'on défie et l'heure en haut, et les commandes. */
final class BarreDesMonstres {
    static final double LARGE = 114;                      // en unités de l'interface ; le terrain s'arrête là où elle commence
    private static final double HAUT = 48, ECART = 3, CASE = (LARGE - 3 * ECART) / 2;
    private static final String ROUGE = "#ff6b5a", BLEU = "#9cc4ff", VERT = "#7dff6a";
    private static final int MONSTRES = Cauchemar.CARTES.size(), RANGEE = MONSTRES, GRAND = MONSTRES + 1, CASES = MONSTRES + 2;   // aux touches : les monstres, à la file ou écartés, le boss
    private static final int AIDE = 3;                    // après ce nombre d'envois, on sait comment faire

    private final Cauchemar c;
    private final Partie p;
    private double sourisY = -1, molette, memoire, pas, refusAge = 9;
    private boolean clavier;                              // on joue aux touches plutôt qu'à la souris
    private boolean toucheEnvoi, manetteEnvoi, haut, bas;
    private int curseur, survole = -1, partis;
    private String refus = "";

    BarreDesMonstres(Cauchemar c) { this.c = c; p = c.p; }

    /* ---------- Les commandes ---------- */
    private void suivre() { c.envoie = toucheEnvoi || manetteEnvoi || memoire > 0; }
    void relacher() { toucheEnvoi = manetteEnvoi = haut = bas = false; memoire = 0; suivre(); }
    /** Un clic un peu trop tôt n'est pas perdu : il part dès que le groupe est prêt, dans la seconde. */
    private void envoi(boolean appui) { toucheEnvoi = appui; if (appui) { memoire = 1; if (c.groupe().isEmpty()) refuser("Choisis des monstres à droite"); } suivre(); }
    void maj(double dt) {
        memoire = c.envois.size() > partis ? 0 : Math.max(0, memoire - dt);
        partis = c.envois.size();
        pas -= dt;
        refusAge += dt;
        suivre();
    }
    private void refuser(String t) { refus = t; refusAge = 0; }
    private void ajouter(Espece e) {
        if (c.ajouter(e)) return;
        refuser(c.groupe().size() >= Cauchemar.GROUPE ? "4 monstres au plus" : "2 pareils au plus");
    }
    /** Ce que fait la case du curseur. */
    private void valider() {
        if (curseur == RANGEE) c.ecartes = !c.ecartes; else if (curseur == GRAND) c.envoyerGrand(); else ajouter(Cauchemar.CARTES.get(curseur).espece());
    }
    void touche(Commande q, boolean appui) {
        clavier = true;
        switch (q) {
            case HAUT -> { if (appui && !haut) c.viser(-1); haut = appui; }
            case BAS -> { if (appui && !bas) c.viser(1); bas = appui; }
            case TIR -> envoi(appui);
            case GAUCHE -> { if (appui) curseur = Math.floorMod(curseur - 1, CASES); }
            case AVANCER -> { if (appui) curseur = (curseur + 1) % CASES; }
            case POUVOIR -> { if (appui) valider(); }
            case VIE -> { if (appui) c.retirer(c.groupe().size() - 1); }
            default -> { }
        }
    }
    /** Un clic dans le décor ; à droite, la barre a ses propres boutons. */
    void clic(Ui ui, boolean appui) {
        if (appui && ui.sourisX() >= ui.l - LARGE) return;
        if (appui) clavier = false;
        envoi(appui);
    }
    void molette(double crans) {
        molette += crans;
        clavier = false;
        if (Math.abs(molette) >= 1) { c.ecartes = !c.ecartes; molette = 0; }
    }
    /** Le stick change de ligne, puis encore s'il reste penché. */
    void stick(double axe, boolean envoi) {
        if (Math.abs(axe) < 0.5) pas = 0; else if (pas <= 0) { c.viser((int) Math.signum(axe)); pas = 0.28; }
        if (envoi != manetteEnvoi) { manetteEnvoi = envoi; if (envoi) memoire = 1; suivre(); }
    }
    void manette(Manette.Bouton b) {
        switch (b) {
            case LB, GAUCHE -> curseur = Math.floorMod(curseur - 1, CASES);
            case RB, DROITE -> curseur = (curseur + 1) % CASES;
            case X -> valider();
            case Y -> c.retirer(c.groupe().size() - 1);
            default -> { }
        }
    }

    /* ---------- Le terrain, en unités de l'interface ---------- */
    private static double echelle(Ui ui) { return Math.min(ui.h / Monde.HAUTEUR, (ui.l - LARGE) / 600); }
    private static double marge(Ui ui) { return (ui.h - Monde.HAUTEUR * echelle(ui)) / 2; }

    /** enJeu : on peut envoyer (sinon, en pause ou au décompte, on montre seulement). */
    void dessiner(Ui ui, boolean enJeu) {
        if (ui.sourisY() != sourisY) {                    // elle vient de bouger : c'est elle qui vise
            if (sourisY >= 0) clavier = false;
            sourisY = ui.sourisY();
        }
        if (enJeu && !clavier && !Manette.sert && ui.sourisX() < ui.l - LARGE && sourisY >= 0) {
            double y = (sourisY - marge(ui)) / echelle(ui) - 32;
            for (int i = 0; i < Cauchemar.LIGNES.length; i++) if (Math.abs(Cauchemar.LIGNES[i] - y) < Math.abs(Cauchemar.LIGNES[c.ligne] - y)) c.ligne = i;
        }
        if (enJeu) groupe(ui);
        haut(ui);
        survole = -1;
        barre(ui, enJeu);
        if (enJeu) aide(ui);
    }

    /* ---------- Le groupe, là où il entrera : le premier devant ---------- */
    private void groupe(Ui ui) {
        Graphics2D g = ui.g;
        AffineTransform avant = g.getTransform();
        double k = echelle(ui);
        g.translate(0, marge(ui));
        g.scale(k, k);
        boolean pret = c.possible();
        String couleur = pret ? Ui.OR : ROUGE;
        double[] y = c.entrees();
        int n = y.length;
        double t = 64, bord = Monde.largeur - t + 2, plusHaut = 400;
        for (int i = n - 1; i >= 0; i--) {
            Espece e = c.groupe().get(i);
            boolean file = !c.ecartes || n == 1;
            double x = bord - (file ? (n - 1 - i) * 24 : 0);
            if (!file || i == 0) {
                couleur(g, couleur);
                alpha(g, 0.6);
                g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 8, 6 }, (float) (p.horloge * 12 % 14)));
                g.draw(new Line2D.Double(150, y[i] + t / 2, x, y[i] + t / 2));
            }
            alpha(g, pret ? 0.8 : 0.35);
            for (int j = Cauchemar.carte(e).nombre() - 1; j >= 0; j--) image(g, e.marche[0], x + j * 14, y[i] + j * 10, t, t);
            plusHaut = Math.min(plusHaut, y[i]);
        }
        alpha(g, 1);
        String s = n == 0 ? "" : c.points() < c.cout() ? "encore " + (int) Math.ceil(c.cout() - c.points()) : c.complet() ? "trop de monstres dehors" : c.souffle() > 0 ? secondes(c.souffle()) : "";
        if (!s.isEmpty()) {
            String fixe = Langue.fixe(Langue.traduire(s));
            double l = largeur(g, fixe, police(12, true, 0)) + 12, by = Math.max(1, plusHaut - 15);
            alpha(g, 0.72); rect(g, Monde.largeur - l - 3, by, l, 17, "#000000"); alpha(g, 1);
            texte(g, fixe, Monde.largeur - 9, by + 13, police(12, true, 0), ROUGE, 1, null);
        }
        g.setTransform(avant);
    }
    /** 4 s, ou 1:12. */
    private static String secondes(double s) { int n = (int) Math.ceil(s); return n < 60 ? n + " s" : Campagne.duree(n); }

    /* ---------- En haut : lui, puis l'heure ---------- */
    private void haut(Ui ui) {
        Graphics2D g = ui.g;
        double x = 54, y = 9, l = Math.max(150, 20 + c.viesAuDepart() * 17);
        String nom = c.perso().nom.toUpperCase();
        double ln = largeur(g, nom, police(12, true, 0));
        l = Math.max(l, ln + 22 + c.viesAuDepart() * 17);
        boolean derniere = p.vies == 1 && p.horloge % 0.8 < 0.4;
        fond(ui, x, y, l, 36, derniere ? BarreDuHaut.ALERTE : null);
        ui.gauche(nom, x + 7, y + 17, 12, true, Ui.BLANC);
        for (int i = 0; i < c.viesAuDepart(); i++) {
            alpha(g, i < p.vies ? 1 : 0.18);
            ui.emoji("vie", x + l - 12 - (c.viesAuDepart() - 1 - i) * 17, y + 13, 14);
        }
        alpha(g, 1);
        Pouvoir q = p.pouvoir;
        double part = Math.min(1, (double) q.charge / q.requis());
        rect(g, x + 7, y + 24, l - 14, 6, "#2c2438");
        rect(g, x + 7, y + 24, (l - 14) * part, 6, q.pret() ? Ui.OR : "#9a7ad0");   // ce que nos morts lui donnent : son pouvoir
        ui.texte("★", x + 7 + (l - 14) * part, y + 31, 12, true, q.pret() ? Ui.OR : "#c8b0f0");
        heure(ui, x + l + 8, ui.l - LARGE - 52);
    }
    private void heure(Ui ui, double debut, double fin) {
        Graphics2D g = ui.g;
        double reste = c.reste(), y = 9;
        boolean presse = reste <= Cauchemar.FIN;
        double l = Math.min(presse ? 232 : 216, fin - debut), h = 36, x = Monde.borner((ui.l - LARGE) / 2 - l / 2, debut, Math.max(debut, fin - l));
        fond(ui, x, y, l, h, presse ? BarreDuHaut.ALERTE : null);
        if (presse) {
            ui.ajuste("LE JOUR SE LÈVE", x + 10, y + 15, 12.5, true, l - 66, "#ffb04a", -1);
            ui.ajuste(p.vies == 1 ? "Encore 1 vie à prendre" : "Encore " + p.vies + " vies à prendre", x + 10, y + 29, 10.5, true, l - 66, Ui.BLANC, -1);
            ui.texte("" + (int) Math.ceil(reste), x + l - 29, y + 28, 28, true, BarreDuHaut.ALERTE);
            return;
        }
        ui.ajuste("Le jour se lève dans " + Campagne.duree((int) Math.ceil(reste)), x + l / 2, y + 16, 12.5, true, l - 16, Ui.BLANC, 0);
        double part = c.temps() / c.duree();
        ui.emoji("u1f319", x + 14, y + 27, 12);
        ui.emoji("u2600", x + l - 14, y + 27, 13);
        rect(g, x + 26, y + 25, l - 52, 4, "#3a3550");
        rect(g, x + 26, y + 25, (l - 52) * part, 4, "#ffb04a");
    }
    private static void fond(Ui ui, double x, double y, double l, double h, String bord) {
        ui.g.setColor(new Color(12, 10, 14, 185));
        rect(ui.g, x, y, l, h);
        if (bord != null) ui.cadre(x, y, l, h, 1.5, bord);
    }

    /* ---------- À droite : la réserve, les monstres, le groupe et le boss ---------- */
    private void barre(Ui ui, boolean enJeu) {
        Graphics2D g = ui.g;
        double x = ui.l - LARGE, dx = x + ECART + 1, l = LARGE - 2 * ECART - 1;
        rect(g, x, 0, LARGE + 1, ui.h + 1, "#141118");
        rect(g, x, 0, 2, ui.h + 1, "#4a3a66");
        ui.texte("RÉSERVE", x + LARGE / 2, 12, 9.5, true, Ui.GRIS);
        ui.texte("" + (int) c.points(), x + LARGE / 2, 34, 22, true, VERT);
        ui.jauge(x + 8, 39, LARGE - 16, 5, c.points() / c.plafond(), VERT);
        double h = 39;
        for (int i = 0; i < MONSTRES; i++) monstre(ui, i, dx + i % 2 * (CASE + ECART), HAUT + i / 2 * (h + ECART), h, enJeu);
        rangee(ui, dx + CASE + ECART, HAUT + 5 * (h + ECART), h, enJeu);
        double y = HAUT + 6 * (h + ECART) + 4;
        ui.gauche("GROUPE", dx + 2, y + 12, 11, true, Ui.BLANC);
        Dessin.texte(g, "" + c.cout(), x + LARGE - 7, y + 13, police(15, true, 0), c.points() < c.cout() ? ROUGE : VERT, 1, null);
        double q = (l - 3 * ECART) / 4;
        for (int i = 0; i < Cauchemar.GROUPE; i++) place(ui, i, dx + i * (q + ECART), y + 18, q, 34, enJeu);
        if (c.souffle() > 0 && enJeu) rect(g, dx, y + 54, l * c.soufflePart(), 3, BLEU);
        grand(ui, dx, y + 62, l, Math.min(56, ui.h - y - 66), enJeu);
    }
    private boolean aux(int i) { return (clavier || Manette.sert) && curseur == i; }
    private void bord(Ui ui, int i, double x, double y, double l, double h, boolean choisi, boolean survol) {
        ui.cadre(x, y, l, h, aux(i) ? 2.5 : choisi ? 2 : 1, aux(i) ? Ui.BLANC : choisi ? Ui.OR : survol ? Ui.BLANC : "#4a4456");
    }
    private void monstre(Ui ui, int i, double x, double y, double h, boolean enJeu) {
        Cauchemar.Carte q = Cauchemar.CARTES.get(i);
        int n = c.combien(q.espece());
        boolean survol = enJeu && ui.zone(x, y, CASE, h, true, () -> ajouter(q.espece()));
        if (survol) survole = i;
        rect(ui.g, x, y, CASE, h, n > 0 ? Ui.CHOISI : "#26222e");
        alpha(ui.g, c.ajoutable(q.espece()) ? 1 : 0.4);
        for (int j = q.nombre() - 1; j >= 0; j--) image(ui.g, q.espece().marche[0], x + j * 7, y + 2, h - 4, h - 4);
        alpha(ui.g, 1);
        Dessin.texte(ui.g, "" + q.cout(), x + CASE - 4, y + h - 5, police(14, true, 0), VERT, 1, "#000000");
        bord(ui, i, x, y, CASE, h, n > 0, survol);
    }
    /** À la file ou écartés : des points, comme on les verra arriver. */
    private void rangee(Ui ui, double x, double y, double h, boolean enJeu) {
        boolean survol = enJeu && ui.zone(x, y, CASE, h, true, () -> c.ecartes = !c.ecartes);
        if (survol) survole = RANGEE;
        rect(ui.g, x, y, CASE, h, "#1c2436");
        couleur(ui.g, BLEU);
        for (int i = 0; i < 4; i++) if (c.ecartes) ovale(ui.g, x + CASE / 2, y + 5 + i * 6, 2.4, 2.4); else ovale(ui.g, x + CASE / 2 - 13.5 + i * 9, y + 14, 3, 3);
        ui.ajuste(c.ecartes ? "Écartés" : "À la file", x + CASE / 2, y + h - 5, 10.5, true, CASE - 4, Ui.BLANC, 0);
        bord(ui, RANGEE, x, y, CASE, h, false, survol);
    }
    private void place(Ui ui, int i, double x, double y, double l, double h, boolean enJeu) {
        boolean pris = i < c.groupe().size(), survol = pris && enJeu && ui.zone(x, y, l, h, true, () -> c.retirer(i));
        rect(ui.g, x, y, l, h, "#26222e");
        if (pris) image(ui.g, c.groupe().get(i).marche[0], x + l / 2 - 16, y + 1, 32, 32); else ui.texte("+", x + l / 2, y + h / 2 + 5, 14, true, "#5a5468");
        if (survol) ui.texte("×", x + l / 2, y + h / 2 + 8, 24, true, ROUGE);
        ui.cadre(x, y, l, h, 1, survol ? ROUGE : pris ? Ui.OR : "#4a4456");
    }
    private void grand(Ui ui, double x, double y, double l, double h, boolean enJeu) {
        boolean pret = !c.grandVenu() && c.attente() == 0, survol = enJeu && pret && ui.zone(x, y, l, h, true, c::envoyerGrand);
        rect(ui.g, x, y, l, h, pret ? "#5a1620" : "#26222e");
        BufferedImage v = Cauchemar.GRAND.marche[0];
        alpha(ui.g, pret ? 1 : 0.4);
        image(ui.g, c.grandVenu() ? Images.ombre(v) : v, x + 2, y + 2, h - 4, h - 4);
        alpha(ui.g, 1);
        if (!pret && !c.grandVenu()) { double q = c.attente() / c.boss(); teinte(ui.g, 0x2A4A8A, 0.4); rect(ui.g, x, y + h * (1 - q), l, h * q); }
        ui.ajuste(c.grandVenu() ? "fini" : pret ? "ENVOYER" : secondes(c.attente()), x + h + (l - h) / 2 - 2, y + h / 2 + 5, pret ? 12 : 14, true, l - h - 10, c.grandVenu() ? "#a0a0a0" : pret ? Ui.BLANC : BLEU, 0);
        bord(ui, GRAND, x, y, l, h, pret && p.horloge % 0.8 < 0.4, survol);
    }

    /* ---------- En bas : un refus, le monstre qu'on regarde, ou comment faire ---------- */
    /** Ce que fait chacun, sans dire contre qui il est bon : c'est à trouver. */
    private static String fait(Espece e) {
        return switch (e) {
            case NORMAL -> "ils viennent à deux";
            case POURRI -> "tué, il rampe encore";
            case JOGGEUR -> "devant, il charge s'il est en face";
            case INFIRMIER -> "soigne ceux d'à côté";
            case PONDEUSE -> "tuée, elle lâche trois larves";
            case TANK -> "lent, encaisse trois coups";
            case EMEUTIER -> "rapide, encaisse deux coups";
            case MAGICALGIRL -> "change de ligne toute seule";
            case EMEUTE -> "son bouclier couvre ceux de derrière";
            case PROMENEUR -> "son chien court plus vite que lui";
            case COBAYE -> "zigzague, s'enrage s'il est touché";
            default -> "";
        };
    }
    private void aide(Ui ui) {
        int i = survole >= 0 ? survole : (clavier || Manette.sert) && c.envois.size() >= AIDE ? curseur : -1;
        String t = refusAge < 1.6 ? Langue.traduire(refus)
            : i >= 0 && i < MONSTRES ? Langue.traduire(Fiche.nom(Cauchemar.CARTES.get(i).espece())) + " : " + Langue.traduire(fait(Cauchemar.CARTES.get(i).espece()))
            : i == RANGEE ? Langue.traduire(c.ecartes ? "Chacun sa ligne et son pas" : "Tous au pas du premier, tant qu'il est debout")
            : c.envois.size() >= AIDE ? ""
            : Manette.sert ? Langue.traduire("LB et RB : choisir") + " · " + Langue.traduire("X : ajouter") + " · " + Langue.traduire("Y : retirer") + " · " + Langue.traduire("Stick : viser") + " · " + Langue.traduire("A : envoyer")
            : clavier ? nom(Commande.GAUCHE) + " " + nom(Commande.AVANCER) + " " + Langue.traduire("choisir") + " · " + nom(Commande.POUVOIR) + " " + Langue.traduire("ajouter") + " · " + nom(Commande.VIE) + " " + Langue.traduire("retirer") + " · " + nom(Commande.HAUT) + " " + nom(Commande.BAS) + " " + Langue.traduire("viser") + " · " + nom(Commande.TIR) + " " + Langue.traduire("envoyer")
            : c.envois.isEmpty() && c.groupe().size() < 2 ? Langue.traduire("Compose un groupe à droite") : Langue.traduire("Clique sur une ligne pour l'envoyer");
        if (t.isEmpty()) return;
        String fixe = Langue.fixe(t);
        double place = ui.l - LARGE - 40, taille = Math.min(13, 13 * place / largeur(ui.g, fixe, police(13, true, 0))), l = largeur(ui.g, fixe, police(taille, true, 0)) + 26, m = (ui.l - LARGE) / 2, y = ui.h - 30;
        alpha(ui.g, 0.78); rect(ui.g, m - l / 2, y, l, 25, "#000000"); alpha(ui.g, 1);
        texte(ui.g, fixe, m, y + 17, police(taille, true, 0), refusAge < 1.6 ? ROUGE : Ui.BLANC, 0, null);
    }
    private static String nom(Commande q) { return "[" + Langue.traduire(q.libelle()) + "]"; }
}
