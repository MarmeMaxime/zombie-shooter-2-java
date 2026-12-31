package jeu.modes;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.commandes.Commande;
import jeu.ecrans.Rappel;
import jeu.monstres.Espece;
import jeu.monstres.Monstre;
import jeu.monstres.Zombie;
import jeu.partie.Orateur;
import jeu.partie.Partie;
import jeu.partie.Scenario;
import jeu.persos.Joueur;
import jeu.persos.Perso;

/** Le Sergent apprend à jouer, étape par étape. On ne peut pas y mourir, et rien n'y est compté. */
public final class Entrainement extends Scenario {
    /** Il se débat au poteau : il ne peut que tirer un peu sur ses liens. */
    private static final class Attache extends Monstre {
        private static final BufferedImage[] LIENS = Images.serie("monstres/zombie-attache/attache", 8);
        private final List<Monstre> poteaux;
        Attache(Partie p, List<Monstre> poteaux) { super(p, Espece.NORMAL); this.poteaux = poteaux; }
        @Override public double rythme() { return espece.dureeImage / 0.16; }
        @Override public BufferedImage[] images() { return pv > 0 ? LIENS : espece.marche; }   // (il tombe comme un zombie ordinaire)
        @Override public void meurt() { poteaux.add(this); }
    }
    /** Une étape : la consigne, ce qui se met en place, ce qui se passe, et quand c'est réussi. */
    private abstract static class Etape {
        abstract String consigne();
        void debut() { }
        void maj() { }
        boolean finie() { return true; }
    }

    private final List<Monstre> poteaux = new ArrayList<>();
    private List<Monstre> cibles = List.of();
    private Etape etape;
    private int numero = -1;
    private double bravo;

    private final List<Etape> etapes = List.of(
        new Etape() {
            private double haut, bas;
            @Override String consigne() { return "Recrue ! Bienvenue au camp d'entraînement. Je suis ton sergent et tu es en retard. Monte avec " + touche(Commande.HAUT) + ", descends avec " + touche(Commande.BAS) + ". Exécution !"; }
            @Override void debut() { haut = bas = p.joueur.y; }
            @Override boolean finie() { haut = Math.min(haut, p.joueur.y); bas = Math.max(bas, p.joueur.y); return bas - haut > 120; }
        },
        new Etape() {
            @Override String consigne() { return "Ce zombie est attaché : il ne bougera pas. Il est plus discipliné que toi. Aligne-toi et tire avec " + touche(Commande.TIR) + " !"; }
            @Override void debut() { cibles = List.of(placer(new Attache(p, poteaux), 0.6, p.joueur.y < 200 ? 260 : 110, 0)); }
            @Override boolean finie() { return plusPersonne(); }
        },
        new Etape() {
            @Override String consigne() { return "Trois zombies, trois lignes. Tu t'alignes, tu tires, tu recommences. C'est tout le métier."; }
            @Override void debut() { cibles = troupeau(0.72, 0.07, 3, 22, 80, 180, 280); }
            @Override void maj() { repousser(); }
            @Override boolean finie() { return plusPersonne(); }
        },
        new Etape() {
            private int vies;
            @Override String consigne() { return "Ton score est vert : achète une vie avec " + touche(Commande.VIE) + ". Profites-en, c'est le seul cadeau que je te ferai."; }
            @Override void debut() { p.score = Math.max(p.score, p.prixVie); vies = p.vies; }
            @Override boolean finie() { return p.vies > vies; }
        },
        new Etape() {
            private boolean lance;
            @Override String consigne() { return "Ta jauge ★ est pleine. Lance ta " + Perso.SOLDAT.pouvoir + " avec " + touche(Commande.POUVOIR) + " et nettoie-moi ce troupeau !"; }
            @Override void maj() {
                lance |= p.pouvoir.enRafale();
                if (!lance) p.pouvoir.charge = p.pouvoir.requis();
                if (!lance && plusPersonne()) cibles = troupeau(0.68, 0.06, 2, 18, 60, 110, 160, 210, 260, 310);   // il revient tant que le pouvoir n'a pas servi
                repousser();
            }
            @Override boolean finie() { return lance && plusPersonne(); }
        },
        new Etape() {
            @Override String consigne() { return "Écoute bien : si un zombie te touche ou passe derrière toi, tu perds une vie. À zéro, c'est fini. Ici je suis gentil. Dehors, non."; }
        },
        new Etape() {
            @Override String consigne() { return "Entraînement terminé. Tu n'es pas prêt : personne ne l'est. Les monstres bizarres, je te les présenterai sur le terrain. Rompez !"; }
        });

    @Override public Partie partie() { return new Partie(Perso.SOLDAT, false, this); }
    @Override public Scenario nouveau() { return new Entrainement(); }
    @Override public String musique() { return "entrainement"; }
    @Override public String decor() { return "entrainement"; }
    @Override public boolean sansDanger() { return true; }
    @Override public void demarrer() { p.suivi.actif = false; suivante(); }

    private static String touche(Commande c) { return "[" + c.libelle() + "]"; }
    private Monstre placer(Monstre z, double part, double y, double vitesse) {
        z.x = Monde.largeur * part; z.y = y; z.vitesse = vitesse;
        p.monstres.add(z);
        return z;
    }
    private List<Monstre> troupeau(double part, double ecart, int colonnes, double vitesse, double... lignes) {
        List<Monstre> l = new ArrayList<>();
        for (int i = 0; i < lignes.length; i++) l.add(placer(new Zombie(p), part + i % colonnes * ecart, lignes[i], vitesse));
        return l;
    }
    private static final int TIR = 1;
    /** On en est à l'étape où l'on apprend à tirer. */
    public boolean tir() { return numero == TIR && etape != null; }
    private boolean plusPersonne() { return cibles.stream().noneMatch(p.monstres::contains); }
    /** Les cibles ne doivent pas atteindre la recrue : on les renvoie au fond. */
    private void repousser() { for (Monstre z : cibles) if (z.x < Joueur.X + Joueur.TAILLE + 20) z.x = Monde.largeur * 0.82; }

    /** Le Sergent donne la consigne ; l'étape se joue une fois qu'on l'a acceptée. */
    private void suivante() {
        etape = null;
        bravo = 0;
        cibles = List.of();
        if (numero == TIR) Rappel.connu();
        Etape e = etapes.get(++numero);
        boolean derniere = numero == etapes.size() - 1, explication = numero == etapes.size() - 2;
        dialogue.dire(Orateur.SERGENT, (numero > 0 && !derniere ? "Bien. " : "") + e.consigne(), derniere ? "Au combat !" : "Compris, sergent !", () -> {
            if (derniere) fin.run();
            else if (explication) suivante();
            else { e.debut(); etape = e; }
        });
    }
    @Override public void maj(double dt) {
        if (etape == null) return;
        etape.maj();
        if (etape.finie() && (bravo += dt) > 0.6) suivante();
    }
    @Override public void dessinerSol(Graphics2D g) { for (Monstre z : poteaux) image(g, Images.une("monstres/zombie-attache/poteau"), z.x, z.y, 64, 64); }
}
