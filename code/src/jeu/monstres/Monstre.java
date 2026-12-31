package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import jeu.base.Boite;
import jeu.base.Confort;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.modes.Bizarrerie;
import jeu.partie.Partie;
import jeu.partie.Triche;

/** Ce que tous les monstres ont en commun. Chaque espèce hérite de cette classe et ne change que ce qui lui est propre. */
public abstract class Monstre {
    final Partie p;
    public final Espece espece;
    public double x, y, taille, vitesse, pv, pvMax, tempsImage, vitesseActuelle;
    public double acclame;            // le Candidat les a galvanisés : ils courent encore ce temps-là
    public double allure;             // en groupe, il ne va pas plus vite que ça (0 : comme il veut)
    public double traque;             // un Guetteur l'a prévenu : il vient sur la ligne du joueur encore ce temps-là
    public double danse;              // le Danseur le fait danser sur place
    public int etape;                 // l'image de marche en cours
    public double levain;             // Levure : depuis combien de temps il gonfle
    public boolean popcorn;           // sorti d'un autre : il n'en fera pas sortir
    public boolean foudroye, retirer, vu;
    public boolean versDroite;        // il marche dans l'autre sens
    private double touche = -9;       // quand il a pris son dernier coup (rien que pour les yeux)

    public Monstre(Partie p, Espece espece) {
        this.p = p;
        this.espece = espece;
        x = Monde.largeur;
        y = Monde.yAuHasard();
        taille = espece.taille;
        vitesse = mode(espece.vitesseN, espece.vitesseH) + Math.random() * espece.vitesseHasard;
        pv = pvMax = espece.pv;
    }

    /* ---------- Ce qu'une espèce peut changer ---------- */
    public void apparait() { }                                     // il vient d'entrer dans la partie
    void maj(double dt) { }
    double vitesseDuMoment() { return vitesse; }
    public double rythme() { return 1; }                           // vitesse de l'animation de marche
    public BufferedImage[] images() { return espece.marche; }
    /** Dessiné retourné : le moonwalk de la console, ou un zombie que le Danseur fait danser (il se tourne en rythme). */
    public final boolean aLEnvers() { return versDroite != (espece != Espece.CANDIDAT && (Triche.moonwalk || p.a(Bizarrerie.MOONWALK)) != (danse > 0 && (int) (p.temps * 3) % 2 == 1)); }
    /** Plus grand ou plus petit que d'habitude, les pieds sur la même ligne. */
    public final void tailler(double facteur) { double t = espece.taille * facteur; y += taille - t; taille = t; }
    public double degats(double d, int tir) { return d; }          // dégâts vraiment reçus ; négatif : tir sans effet
    public void blesse() { }
    public void meurt() { }
    public boolean sousTerre() { return false; }                   // hors d'atteinte
    public boolean pasDeCadavre() { return false; }
    public Boite corps() { return Boite.sprite(x, y, taille); }
    public int[][] yeux() {                                        // où ils brillent la nuit (pixels du sprite)
        int[][] o = { { 28, 8 }, { 27, 8 }, { 26, 8 }, { 25, 8 }, { 25, 8 }, { 27, 8 } };
        return new int[][] { o[etape % 6] };
    }
    Cadavre.Mort mort() { return foudroye ? Cadavre.Mort.ELECTRO : Cadavre.Mort.ORDINAIRE; }
    public void dessiner(Graphics2D g) { image(g, eclairee(imageDuMoment()), x, y, taille, taille); }

    /* ---------- Un coup qu'il encaisse : un éclat blanc et un petit sursaut du dessin, jamais de sa vraie position ---------- */
    private static final double ECLAT = 0.07, SURSAUT = 0.14;
    public final void encaisser() { touche = p.horloge; }
    /** Son image, blanche un instant quand il vient d'être touché. */
    final BufferedImage eclairee(BufferedImage i) { return p.horloge - touche < ECLAT && !Confort.reduit ? Images.filtree(i, Images.Filtre.ECLAT) : i; }
    /** De combien son dessin recule. */
    public final double sursaut() { double q = (p.horloge - touche) / SURSAUT; return q < 0 || q >= 1 ? 0 : (versDroite ? -4 : 4) * (1 - q); }

    /* ---------- Outils ---------- */
    final double mode(double normal, double hardcore) { return p.hardcore ? hardcore : normal; }
    public final BufferedImage imageDuMoment() { BufferedImage[] i = images(); return i[etape % i.length]; }
    public final double cx() { return x + taille / 2; }
    public final double cy() { return y + taille / 2; }
    final int[][] oeil(int ox, int oy) { return new int[][] { { ox, oy } }; }
    /** L'œil relevé sur chaque image d'une série. */
    final int[][] oeil(int[][] serie) { return new int[][] { serie[etape % serie.length] }; }
    final int[][] oeilTank() {
        int[][] o = { { 27, 7 }, { 30, 7 }, { 27, 7 }, { 32, 7 }, { 29, 7 }, { 34, 7 }, { 30, 6 }, { 29, 6 }, { 28, 6 }, { 28, 7 }, { 33, 7 }, { 29, 7 } };
        return new int[][] { o[etape % 12] };
    }

    /** Ce qui le touche (joueur, explosions). */
    public final Boite boite() { return sousTerre() ? Boite.HORS_ATTEINTE : corps(); }
    /** Pour les tirs, la hitbox va du haut du crâne jusqu'aux pieds. */
    public final Boite silhouette() {
        if (sousTerre()) return Boite.HORS_ATTEINTE;
        double haut = switch (espece) {
            case JOGGEUR, INFIRMIER -> 0.08; case EMEUTE -> 0.05; case PONDEUSE -> 0.14; case BOXEUR -> 0.06; case LARVE, CHIEN -> 0.19;
            case RAMPANT -> 0.46; case TOMBE -> 0.16; case FOSSOYEUR -> 0.03; case FERRAILLEUR -> 0.05; case CANDIDAT -> 0.02; case PATIENT -> 0.36; default -> 0; };
        double bas = switch (espece) { case INFIRMIER, RAMPANT, FERRAILLEUR -> 0.98; case BOXEUR, CHIEN -> 0.94; case LARVE -> 0.9; case FOSSOYEUR, CANDIDAT -> 0.98; default -> 1; };
        Boite c = corps();
        return new Boite(c.x(), y + taille * haut, c.l(), taille * (bas - haut));
    }

    public static final double TRAQUE = 6;
    /** Il quitte sa ligne pour celle du joueur. */
    public final void traquer(double dt) {
        traque -= dt;
        if (sousTerre() || vitesseActuelle <= 0) return;
        double dy = p.vise(cy()).y + 64 - y - taille, pas = mode(45, 60) * dt;
        y += Monde.borner(dy, -pas, pas);
    }

    /** Avance d'une image. Rend false s'il doit disparaître sans mourir. */
    public final boolean avancer(double dt) {
        maj(dt);
        if (retirer) return false;
        vitesseActuelle = vitesseDuMoment();
        if (allure > 0) vitesseActuelle = Math.min(vitesseActuelle, allure);
        if (!p.regle().porte(this)) x -= vitesseActuelle * Monde.echelleX * dt * (versDroite ? -1 : 1);
        tempsImage += dt * rythme();
        if (tempsImage >= espece.dureeImage) { tempsImage -= espece.dureeImage; etape = (etape + 1) % images().length; }
        return true;
    }
}
