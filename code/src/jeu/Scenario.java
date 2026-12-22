package jeu;

import java.awt.Graphics2D;

/** Une partie écrite à l'avance : l'entraînement, une mission de la campagne. C'est elle qui fait venir les monstres. */
abstract class Scenario {
    static final Regle AUCUNE = new Regle();
    Partie p;
    Dialogue dialogue;
    Runnable fin = () -> { };            // ce qui suit, une fois terminé

    /** La partie où il se joue. */
    abstract Partie partie();
    /** Le même, à recommencer. */
    abstract Scenario nouveau();
    abstract String musique();
    abstract void demarrer();
    /** À chaque pas, à la place des apparitions du mode Classique. */
    abstract void maj(double dt);
    abstract String decor();
    /** On quitte la partie : plus rien ne doit tourner (un moteur, la pluie…). */
    void arreter() { }

    /** Ce que la mission change aux tirs, au pouvoir et aux monstres (rien, par défaut). */
    Regle regle() { return AUCUNE; }
    /** Un monstre vient de tomber. */
    void tue(Monstre z) { }
    /** Un Infirmier vient de soigner. */
    void soin() { }
    /** Terminé : on écoute la fin, plus rien ne coûte de vie. */
    boolean termine() { return false; }
    boolean finale() { return false; }
    /** Un coup reçu ne coûte pas de vie. */
    boolean sansDanger() { return false; }
    /** Il est allé au bout : son écran de fin est une victoire. */
    boolean victoire() { return false; }
    /** Une partie pour s'amuser : ni crânes, ni records. */
    boolean sansRecompense() { return false; }
    /** Le temps à montrer. */
    double chrono() { return p.temps; }
    String titreFin() { return "VOUS ÊTES MORT"; }
    String texteFin() { return ""; }
    /** Le record battu, à annoncer à la fin (vide : aucun). */
    String record() { return ""; }
    /** Dans la barre du haut. */
    String hud() { return ""; }

    /* ---------- Dessin ---------- */
    boolean miroir() { return false; }
    /** Son propre fond ; rend false pour le décor habituel. */
    boolean fond(Graphics2D g) { return false; }
    /** Sous les monstres. */
    void dessinerSol(Graphics2D g) { }
    /** Par-dessus tout, même la nuit. */
    void dessinerDessus(Graphics2D g) { }
    double nuit() { return 0; }
    double[][] neons() { return null; }
}
