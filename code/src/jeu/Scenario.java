package jeu;

import java.awt.Graphics2D;

/** Une partie écrite à l'avance : l'entraînement, une mission de la campagne. C'est elle qui fait venir les monstres. */
abstract class Scenario {
    static final Regle AUCUNE = new Regle();
    Partie p;
    Dialogue dialogue;
    Runnable fin = () -> { };            // ce qui suit, une fois terminé
    // Ce que dit quelqu'un sans arrêter le jeu
    Orateur sousTitreQui;
    String sousTitre = "";
    double ageSousTitre;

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
    /** Elle compte, mais ne rapporte pas de crânes. */
    boolean sansCranes() { return false; }
    /** Un boss qui passe ne coûte qu'une vie, pas trois. */
    boolean unSeulCoup() { return false; }
    /** Les vies ne s'achètent pas. */
    boolean sansAchat() { return false; }
    /** On y joue à plusieurs, ensemble ou l'un après l'autre : le temps et le score ne sont ceux de personne. */
    boolean collectif() { return false; }
    /** Combien de fois plus de zombies normaux, et de vie pour les boss. */
    double renfort() { return 1; }
    /** Combien de monstres spéciaux à la fois, au plus. */
    int places() { return p.hardcore ? 4 : 3; }
    /** Le train fantôme y passe-t-il de temps en temps ? */
    boolean train() { return false; }
    /** Les règles bizarres de cette partie. */
    java.util.Set<Bizarrerie> bizarreries() { return java.util.Set.of(); }
    /** À chaque pas, même quand les monstres sont figés. */
    void toujours(double dt) { }
    /** Une commande de l'un des deux ; rend true si la partie s'en est servie. */
    boolean commande(Joueur j, Commande c, boolean appui) { return false; }
    /* Au duel, chacun joue pour soi. */
    /** Ce coup-là, chacun de ceux qu'il atteint le paie. */
    boolean chacunPourSoi() { return false; }
    /** Il est touché ; rend true si ça ne coûte pas de vie. */
    boolean perd(Joueur j) { return false; }
    /** Un monstre a touché quelqu'un, ou passé la ligne ; rend true si la partie s'en est chargée. */
    boolean arrive(Monstre z) { return false; }
    /** Les points d'un monstre abattu. */
    void marquer(Monstre z, Joueur auteur, int points) { }
    /** Rien ne peut toucher le joueur pour l'instant. */
    boolean intouchable() { return false; }
    /** La dernière vie est perdue ; rend true si quelqu'un d'autre prend la suite. */
    boolean releve() { return false; }
    /** Ses records à lui, gardés même quand on abandonne. */
    void garder() { }
    /** Le temps à montrer. */
    double chrono() { return p.temps; }
    String titreFin() { return "VOUS ÊTES MORT"; }
    String texteFin() { return ""; }
    /** Le record battu, à annoncer à la fin (vide : aucun). */
    String record() { return ""; }
    /** Dans la barre du haut. */
    String hud() { return ""; }

    /* ---------- Les sous-titres ---------- */
    void dire(Orateur qui, String texte) { sousTitreQui = qui; sousTitre = texte; ageSousTitre = 0; }
    void taire() { sousTitre = ""; }
    /** Combien de temps une phrase reste affichée. */
    double dureeSousTitre() { return 4.5; }
    void majSousTitre(double dt) { if (!sousTitre.isEmpty() && (ageSousTitre += dt) > dureeSousTitre()) taire(); }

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
