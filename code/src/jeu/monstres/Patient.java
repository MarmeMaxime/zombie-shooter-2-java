package jeu.monstres;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import jeu.base.Boite;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.campagne.Pilote;
import jeu.campagne.regles.Labo;
import jeu.partie.Partie;

/** Le premier de tous. La rage lui fait craindre l'eau : trempé, il recule et souffre vraiment. Plus il est blessé, plus il va vite.
 *  Trois phases : il bondit ; sous les deux tiers de sa vie,
 *  il enchaîne deux bonds et crache sa bave en éventail ; sous le dernier tiers, trois bonds et deux éventails de suite, décalés. */
public class Patient extends Boss {
    private enum Acte { MARCHE, ARME, FONCE, GRIFFE, REVIENT, TREMPE, COLERE, CRACHE }
    private static final BufferedImage[] RECUL = Images.toutes("monstres/patientzero/recul"), CRI = Images.toutes("monstres/patientzero/cri"), RAGE = Images.toutes("monstres/patientzero/rage");
    public static final double DUREE_TREMPE = 3.4;
    private static final double SEC = 0.3, FONCE = 620;
    private static final double MILIEU = 88;             // à quatre pattes, il n'occupe que le bas de son image
    private Acte acte = Acte.MARCHE;
    private double reste, depart, repos = 3, appel = 6, humide;
    private int phase = 1, jets;       // de 1 à 3 ; les éventails qu'il lui reste à cracher
    private boolean aCrache;           // ce qu'il a fait en dernier
    private int bonds;                 // ceux qu'il lui reste à enchaîner
    private final boolean eau;        // il y a de quoi l'arroser : à sec, il ne sent presque rien

    Patient(Partie p) { super(p, Espece.PATIENT, 6, 90); eau = p.regle() instanceof Labo || p.vannes != null; }

    /** De 0 à 1. */
    private double rage() { return 1 - pv / pvMax; }
    private double entreAttaques() { return switch (phase) { case 1 -> mode(4, 3.4) - 1.2 * rage(); case 2 -> mode(2.4, 2); default -> mode(1.9, 1.5); }; }
    public int phase() { return phase; }
    private int phaseDue() { double q = pv / pvMax; return q > 0.67 ? 1 : q > 0.34 ? 2 : 3; }
    public boolean trempe() { return acte == Acte.TREMPE; }
    /** Il va foncer sur cette ligne. */
    public boolean arme() { return acte == Acte.ARME; }
    public boolean fonce() { return acte == Acte.FONCE || acte == Acte.GRIFFE; }
    @Override public String nomAffiche() { return espece.nom + (trempe() ? " · TREMPÉ !" : ""); }
    @Override public double degats(double d, int tir) { return trempe() || !eau ? d : d * SEC; }
    /** L'eau l'atteint ; rend false s'il l'était déjà. */
    public boolean tremper() {
        if (trempe()) return false;
        acte = Acte.TREMPE;
        bonds = 0;
        reste = DUREE_TREMPE;
        etape = 0;
        Son.effet("grognementTank");
        p.secouer(2);
        return true;
    }
    private double griffeX() { return p.joueur.x + 92; }

    @Override void maj(double dt) {
        age += dt;
        humide = Math.max(0, humide - dt);
        reste -= dt;
        switch (acte) {
            case MARCHE -> {
                suivreJoueur(p.vise(cy()).cy() - MILIEU, mode(34, 42) + 40 * rage(), dt);
                if (x > Monde.largeur * 0.8) return;
                if ((appel -= dt) <= 0) { appel = mode(10, 8) - 2 * rage(); appeler(); }
                if (phase < phaseDue()) { enrager(); return; }
                if ((repos -= dt) > 0) return;
                depart = x;
                if (phase > 1 && !aCrache) { aCrache = true; acte = Acte.CRACHE; reste = mode(0.7, 0.6); jets = phase - 1; Son.effet("crachat", 0.7); return; }
                aCrache = false;
                bonds = phase - 1;
                armer(mode(1.05, 0.9) - 0.25 * rage());
            }
            case ARME -> { if (reste <= 0) { acte = Acte.FONCE; etape = 0; } }
            case FONCE -> {
                x = Math.max(griffeX(), x - FONCE * Monde.echelleX * dt);
                if (x <= griffeX()) { acte = Acte.GRIFFE; reste = 0.4; griffer(); }
            }
            case GRIFFE -> { if (reste <= 0) acte = Acte.REVIENT; }
            case REVIENT -> {
                x = Math.min(depart, x + (bonds > 0 ? 620 : 300) * Monde.echelleX * dt);
                if (bonds > 0) suivreJoueur(p.vise(cy()).cy() - MILIEU, 170, dt);   // il se remet en face pour le suivant
                if (x < depart) return;
                if (bonds > 0) { bonds--; armer(mode(0.75, 0.62)); } else { acte = Acte.MARCHE; repos = entreAttaques(); }
            }
            case TREMPE -> {
                humide = 1;
                x = Math.min(Monde.largeur - taille * 0.9, x + (reste > DUREE_TREMPE - 1 ? 190 : 30) * Monde.echelleX * dt);
                if (reste > 0) return;
                acte = Acte.MARCHE;
                repos = 2.4 - rage();
            }
            case COLERE -> { if (reste <= 0) { acte = Acte.MARCHE; repos = 0.6; } }
            case CRACHE -> {
                if (reste > 0) return;
                if (jets > 0) { eventail(jets == 1 && phase == 3); jets--; reste = 0.75; return; }
                acte = Acte.MARCHE;
                repos = entreAttaques();
            }
        }
    }
    private void armer(double duree) { acte = Acte.ARME; etape = 0; reste = duree; Son.effet("cri", 0.5); }
    private void enrager() {
        phase++;
        bonds = 0;
        acte = Acte.COLERE;
        etape = 0;
        reste = 1.4;
        Son.effet("hurlement");
        Son.effet("bossArrive");
        p.secouer(3);
    }
    /** Trois jets de bave : un sur le joueur, et un de chaque côté. Décalé, il n'y en a que deux : c'est au milieu qu'on est bien. */
    private void eventail(boolean decale) {
        double cy = p.vise(cy()).cy();
        if (decale) { bave(cy - 58); bave(cy + 58); } else for (int k = -1; k <= 1; k++) bave(cy + k * 96);
        Son.effet("crachat");
    }
    private void bave(double ligne) {
        double vitesse = mode(330, 390);
        envoyer(new Attaque() {
            double cx = x + 8, cy = y + MILIEU - 8;
            @Override public boolean maj(double dt) {
                cx -= vitesse * Monde.echelleX * dt;
                cy += Monde.borner(ligne - cy, -300 * dt, 300 * dt);
                return !p.frapper(new Boite(cx, cy - 8, 18, 16)) && cx > -20;
            }
            @Override public Pilote.Menace menace() { return traversee(ligne - 8, ligne + 8, cx, 18, vitesse); }
            @Override public void dessiner(Graphics2D g) {
                for (int k = 3; k > 0; k--) { alpha(g, 0.5 - k * 0.12); couleur(g, "#d8f0a0"); ovale(g, cx + 9 + k * 11, cy + Math.sin(p.horloge * 14 + k) * 3, 9 - k * 2, 6 - k); }
                alpha(g, 1); couleur(g, "#5a7a2a"); ovale(g, cx + 9, cy, 11, 9);
                couleur(g, "#d8f0a0"); ovale(g, cx + 9, cy, 9, 7);
                couleur(g, "#ffffff"); ovale(g, cx + 6, cy - 2, 3, 2);
            }
        });
    }
    private void appeler() {
        for (int k = 0; k < 1 + (rage() > 0.5 ? 1 : 0); k++) if (p.monstres.size() < mode(6, 8)) p.ajouter(rage() > 0.35 && Math.random() < 0.4 ? Espece.COBAYE : Espece.NORMAL);
        Son.effet("grognementTank");
    }
    private void griffer() {
        Son.effet("esquive", 0.6);
        envoyer(new Attaque() {
            final double haut = y + MILIEU - 40, bas = y + MILIEU + 40;
            double t;
            boolean touche;
            @Override public boolean maj(double dt) {
                t += dt;
                if (!touche && t < 0.22) touche = p.frapper(new Boite(p.joueur.x, haut, 100, bas - haut));
                return t < 0.3;
            }
            @Override public Pilote.Menace menace() { return new Pilote.Menace(haut - 52, bas - 12, 0, 0.3); }
            @Override public void dessiner(Graphics2D g) {
                couleur(g, "#ffffff");
                trait(g, 4);
                for (int k = 0; k < 3; k++) { double d = k * 20 - 20; alpha(g, 0.9 * (1 - t / 0.3)); ligne(g, p.joueur.x + 80 - t * 160, haut + 16 + d, p.joueur.x + 10 - t * 60, bas - 16 + d); }
                alpha(g, 1);
            }
        });
    }

    @Override double vitesseDuMoment() { return acte == Acte.MARCHE ? x > Monde.largeur * 0.8 ? 60 : vitesse * (1 + 1.3 * rage()) : 0; }
    @Override public double rythme() { return arme() ? 1.2 : fonce() ? 3 : 1 + rage(); }
    @Override public BufferedImage[] images() { return trempe() ? RECUL : arme() || acte == Acte.COLERE || acte == Acte.CRACHE ? CRI : fonce() || phase > 1 ? RAGE : espece.marche; }
    @Override public Boite corps() { return new Boite(x + 14, y + 50, 96, 74); }
    @Override Cadavre.Mort mort() { return new Cadavre.Mort(Cadavre.Style.COLOSSE, 60, "#8a0f0f", "#b01818", "#d8d8c8"); }
    @Override public int[][] yeux() {
        BufferedImage[] i = images();
        if (i == RECUL) return new int[0][];                          // (il se cache la tête)
        if (i == CRI) return new int[][][] { oeil(15, 78), oeil(20, 45), oeil(21, 33), oeil(20, 45) }[etape % 4];
        return oeil(i == RAGE ? 13 : 15, (i == RAGE ? 80 : 78) + new int[] { 0, 2, 0, -2 }[etape % 4]);
    }
    @Override public void dessiner(Graphics2D g) {
        double dx = 0;
        if (acte == Acte.ARME) {   // la ligne où il va foncer
            alpha(g, 0.2 + 0.15 * Math.sin(p.horloge * 24));
            rect(g, p.joueur.x, y + MILIEU - 40, x - p.joueur.x + 20, 80, "#ff3020");
            alpha(g, 1);
            dx = Math.sin(p.horloge * 60) * 3;
        }
        if (acte == Acte.COLERE) {
            dx = Math.sin(p.horloge * 70) * 4;
            for (int k = 0; k < 3; k++) { double r = ((1.4 - reste) * 190 + k * 45) % 140; alpha(g, 0.7 * (1 - r / 140)); couleur(g, "#ff3020"); contour(g, x + 30, y + 74, 20 + r, (20 + r) * 0.6, 3); }
        }
        alpha(g, 0.3); couleur(g, "#000000"); ovale(g, cx(), y + 121, 36, 6); alpha(g, 1);
        image(g, eclairee(imageDuMoment()), x + dx, y, taille, taille);
        if (!trempe() && phase > 1) rougeoyer(g, phase == 2 ? "#ff9030" : "#ff2020");
        if (humide > 0) for (int k = 0; k < 8; k++) {   // il dégouline
            double q = (p.horloge * 2 + k * 0.37) % 1;
            alpha(g, humide * (1 - q)); rect(g, x + 24 + k * 11, y + 52 + (k * 37 % 30) + q * 44, 2, 6, "#9ad8ff");
        }
        alpha(g, 1);
    }
}
