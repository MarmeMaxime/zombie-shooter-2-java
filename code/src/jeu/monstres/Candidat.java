package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.image.BufferedImage;
import jeu.base.Boite;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Pilote;
import jeu.campagne.regles.Gala;
import jeu.partie.Partie;

/** Bouchons de champagne, promesses à couper, bain de foule dans la fumée. */
public class Candidat extends Boss {
    private enum Acte { VISE, TIRE, PROMESSE, COUPE, DISPARAIT, ABSENT, PANNE }
    public static final BufferedImage[] DISCOURS = Images.serie("monstres/candidat/discours", 4);
    private static final BufferedImage[] BOUCHON = Images.serie("monstres/candidat/bouchon", 2), COUPE = Images.serie("monstres/candidat/coupe", 2);
    private static final int[][] YEUX = { { 53, 19 }, { 54, 20 }, { 54, 22 }, { 53, 21 }, { 53, 19 }, { 53, 20 }, { 52, 22 }, { 52, 20 } }, YEUX_DISCOURS = { { 55, 20 }, { 58, 19 }, { 55, 20 }, { 58, 19 } }, YEUX_COUPE = { { 46, 27 }, { 46, 28 } };
    private static final Espece[] PUBLIC = { Espece.NORMAL, Espece.NORMAL, Espece.NORMAL, Espece.NORMAL, Espece.POURRI, Espece.JOGGEUR, Espece.TANK, Espece.EMEUTIER };
    private static final double GOULOT_X = 18, GOULOT_Y = 56, DUREE_PROMESSE = 3;
    private Acte acte;
    private double reste, recu, repos = mode(5.2, 4.2) * 0.7, bouchon = mode(2.6, 2), venue = 1.5, enfume;
    private int numero;                 // l'acte suivant
    private final Gala salle;           // sa soirée électorale, dans la campagne (null ailleurs) : la sono, et la panne

    Candidat(Partie p) { super(p, Espece.CANDIDAT, 4, 42); salle = p.regle() instanceof Gala g ? g : null; }
    private void dire(String quoi) { if (salle != null) salle.evenement(quoi); }
    /** Où il s'installe : au fond de la salle dans sa mission. */
    private double place() { return Monde.largeur * (salle != null ? 0.62 : 0.55); }

    @Override public String nomAffiche() { return espece.nom + (acte == Acte.COUPE ? " · SANS VOIX !" : ""); }

    @Override public double degats(double d, int tir) {
        if (acte == Acte.COUPE) return d * 2;
        if (acte == Acte.PROMESSE && (recu += d) >= mode(2, 3)) { jouer(Acte.COUPE, 2.6); Son.effet("megaphone"); p.suivi.compter("promessesCoupees", 1); dire("coupe"); }
        return d;
    }
    @Override public boolean sousTerre() { return acte == Acte.ABSENT; }   // dans sa fumée, il n'est plus là

    private void jouer(Acte a, double duree) { acte = a; reste = duree; etape = 0; }
    private void faireVenir(int n) { for (int k = 0; k < n && p.monstres.size() <= mode(9, 10); k++) p.ajouter(PUBLIC[(int) (Math.random() * PUBLIC.length)]); }

    @Override void maj(double dt) {
        age += dt;
        if (salle == null && (venue -= dt) <= 0) { venue = 3.4; faireVenir(2); }
        if (pv <= pvMax * 0.2 && (enfume -= dt) <= 0) { enfume = 8; p.fumee.noyer(); dire("enfume"); }
        if (acte != null) { if ((reste -= dt) <= 0) finir(); return; }
        suivreJoueur(p.vise(y + GOULOT_Y).cy() - GOULOT_Y, mode(34, 44), dt);
        if (x > place() + 30) return;
        repos -= dt;
        bouchon -= dt;
        if (repos <= 0) {
            recu = 0;
            int n = numero++ % (salle != null ? 3 : 2);
            if (n == 0) { jouer(Acte.PROMESSE, DUREE_PROMESSE); Son.effet("megaphone"); dire("promesse"); }
            else if (n == 2 && salle.peutCouper()) { jouer(Acte.PANNE, 1.1); dire("panne"); }
            else { p.fumee.lacher(x + 60, y + 60, y + taille - 16, 3); jouer(Acte.DISPARAIT, 0.9); dire("foule"); }
        } else if (bouchon <= 0) { jouer(Acte.VISE, mode(0.95, 0.8)); Son.effet("muselet"); }
    }

    private void finir() {
        Acte fini = acte;
        acte = null;
        etape = 0;
        switch (fini) {
            case VISE -> { lancerBouchon(); Son.effet("bouchon"); jouer(Acte.TIRE, 0.35); bouchon = mode(2.6, 2); }
            case DISPARAIT -> jouer(Acte.ABSENT, 1.5);
            case PROMESSE -> {   // on l'a laissé finir : tout le monde accélère
                seReposer();
                if (salle == null) faireVenir(3);
                for (int k = 0; k < (p.hardcore ? 2 : 1); k++) p.ajouter(Espece.NORMAL);
                for (Monstre z : p.monstres) if (z != this) z.acclame = 4;
                Son.effet("foule");
                dire("acclame");
            }
            case PANNE -> { seReposer(); salle.couper(); }
            case ABSENT -> {     // il ressort ailleurs, bien entouré
                seReposer();
                double ancien = y;
                do y = -10 + Math.random() * (Monde.HAUTEUR - taille + 20); while (Math.abs(y - ancien) < 70);
                if (salle == null) faireVenir(1);
                p.fumee.lacher(x + 60, y + 70, y + taille - 16, 1);
                for (int k = 0; k < (p.hardcore ? 2 : 1); k++) {
                    Monstre e = p.ajouter(Espece.EMEUTIER);
                    e.x = x + 40;
                    e.y = Monde.borner(y + 32 + (k == 1 ? 62 : -62), Monde.Y_MIN, Monde.Y_MAX);
                }
            }
            case COUPE -> seReposer();
            case TIRE -> { }
        }
    }
    private void seReposer() { repos = mode(5.2, 4.2); bouchon = Math.max(bouchon, 1); }

    private void lancerBouchon() {
        envoyer(new Attaque() {
            double bx = x + GOULOT_X, t;
            final double by = y + GOULOT_Y;
            @Override public boolean maj(double dt) {
                t += dt;
                bx -= mode(330, 380) * Monde.echelleX * dt;
                if (p.frapper(new Boite(bx - 6, by - 5, 14, 10))) return false;
                return bx > -20;
            }
            @Override public Pilote.Menace menace() { return traversee(by - 5, by + 5, bx - 6, 14, mode(330, 380)); }
            @Override public void dessiner(Graphics2D g) {
                for (int k = 1; k < 7; k++) { alpha(g, 0.55 - k * 0.07); rect(g, bx + 4 + k * 7, by - 2 + Math.sin(t * 30 + k) * 3, 5, 3, "#fffae1"); }
                alpha(g, 1);
                rect(g, bx - 7, by - 5, 14, 10, "#3a2410"); rect(g, bx - 6, by - 4, 12, 8, "#c99a5e");
                rect(g, bx - 6, by - 4, 12, 2, "#e8c48c"); rect(g, bx - 6, by - 4, 3, 8, "#e8b830");
            }
        });
    }

    @Override double vitesseDuMoment() { return acte != null ? 0 : salle == null || x <= place() || age >= 90 ? avanceJusquaSaPlace(90, 22) : vitesse; }
    @Override public BufferedImage[] images() { return acte == Acte.PROMESSE || acte == Acte.PANNE ? DISCOURS : acte == Acte.COUPE ? COUPE : espece.marche; }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.COLOSSE, 60, "#2f5fc0", "#f6f4ec", "#d03038", "#ffe060"); }
    @Override public int[][] yeux() { 
        if (sousTerre()) return new int[0][];
        if (acte == Acte.VISE) return oeil(51, 22);
        if (acte == Acte.TIRE) return oeil(61, 21);
        return oeil(images() == DISCOURS ? YEUX_DISCOURS : images() == COUPE ? YEUX_COUPE : YEUX);
    }

    @Override public void dessiner(Graphics2D g) {
        if (acte == Acte.ABSENT) return;
        double t = p.horloge;
        alpha(g, 0.3); couleur(g, "#000000"); ovale(g, x + 66, y + 123, 34, 5); alpha(g, 1);
        if (acte == Acte.VISE) {   // le trait doré de ce qui va partir
            double q = 1 - reste / mode(0.95, 0.8);
            alpha(g, 0.25 + 0.5 * q);
            for (double k = x + GOULOT_X - 8; k > 0; k -= 14) rect(g, k - t * 60 % 14, y + GOULOT_Y, 7, 2, "#ffd860");
            alpha(g, 1);
            image(g, eclairee(BOUCHON[0]), x + (q > 0.6 ? Math.sin(t * 70) : 0), y, taille, taille);
        } else if (acte == Acte.TIRE) image(g, eclairee(BOUCHON[1]), x + 2, y, taille, taille);
        else super.dessiner(g);
        if (acte == Acte.PROMESSE) {
            couleur(g, "#ffe890");
            trait(g, 2);
            for (int k = 0; k < 3; k++) { double r = (t * 40 + k * 16) % 48 + 8; alpha(g, 0.8 * (1 - r / 58)); g.draw(new Arc2D.Double(x + 38 - r, y + 36 - r, 2 * r, 2 * r, 130, 100, Arc2D.OPEN)); }
            alpha(g, 1);
            rect(g, x + 34, y - 8, 64, 8, "#141418");
            rect(g, x + 36, y - 6, 60 * (1 - reste / DUREE_PROMESSE), 4, "#ffd860");
            for (int k = 0; k < mode(2, 3); k++) rect(g, x + 36 + k * 10, y - 16, 7, 5, k < recu ? "#5ae6ff" : "#50545c");
        } else if (acte == Acte.COUPE) for (int k = 0; k < 4; k++) rect(g, x + 60 + Math.cos(t * 4 + k * 1.57) * 24, y + 12 + Math.sin(t * 4 + k * 1.57) * 6, 4, 4, k % 2 == 1 ? "#ffe860" : "#5ae6ff");
        if (age >= 90 && acte == null) rougeoyer(g, "#ff3030");
    }
}
