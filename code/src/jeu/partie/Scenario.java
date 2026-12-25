package jeu.partie;

import java.awt.Graphics2D;
import jeu.campagne.regles.Regle;
import jeu.commandes.Commande;
import jeu.modes.Bizarrerie;
import jeu.monstres.Monstre;
import jeu.persos.Joueur;

/** Une partie écrite à l'avance : l'entraînement, une mission de la campagne. C'est elle qui fait venir les monstres. */
public abstract class Scenario {
    static final Regle AUCUNE = new Regle();
    public Partie p;
    public Dialogue dialogue;
    public Runnable fin = () -> { };            // ce qui suit, une fois terminé
    // Ce que dit quelqu'un sans arrêter le jeu
    public Orateur sousTitreQui;
    public String sousTitre = "";
    public double ageSousTitre;

    /** La partie où il se joue. */
    public abstract Partie partie();
    /** Le même, à recommencer. */
    public abstract Scenario nouveau();
    public abstract String musique();
    public abstract void demarrer();
    /** À chaque pas, à la place des apparitions du mode Classique. */
    public abstract void maj(double dt);
    public abstract String decor();
    /** On quitte la partie : plus rien ne doit tourner (un moteur, la pluie…). */
    public void arreter() { }

    /** Ce que la mission change aux tirs, au pouvoir et aux monstres (rien, par défaut). */
    public Regle regle() { return AUCUNE; }
    /** Un monstre vient de tomber. */
    public void tue(Monstre z) { }
    /** Un Infirmier vient de soigner. */
    public void soin() { }
    /** Terminé : on écoute la fin, plus rien ne coûte de vie. */
    public boolean termine() { return false; }
    public boolean finale() { return false; }
    /** Un coup reçu ne coûte pas de vie. */
    public boolean sansDanger() { return false; }
    /** Il est allé au bout : son écran de fin est une victoire. */
    public boolean victoire() { return false; }
    /** Une partie pour s'amuser : ni crânes, ni records. */
    public boolean sansRecompense() { return false; }
    /** Elle compte, mais ne rapporte pas de crânes. */
    public boolean sansCranes() { return false; }
    /** Un boss qui passe ne coûte qu'une vie, pas trois. */
    public boolean unSeulCoup() { return false; }
    /** Les vies ne s'achètent pas. */
    public boolean sansAchat() { return false; }
    /** On y joue à plusieurs, ensemble ou l'un après l'autre : le temps et le score ne sont ceux de personne. */
    public boolean collectif() { return false; }
    /** Combien de fois plus de zombies normaux, et de vie pour les boss. */
    public double renfort() { return 1; }
    /** Combien de monstres spéciaux à la fois, au plus. */
    public int places() { return p.hardcore ? 4 : 3; }
    /** Le train fantôme y passe-t-il de temps en temps ? */
    public boolean train() { return false; }
    /** Les règles bizarres de cette partie. */
    public java.util.Set<Bizarrerie> bizarreries() { return java.util.Set.of(); }
    /** À chaque pas, même quand les monstres sont figés. */
    public void toujours(double dt) { }
    /** Une commande de l'un des deux ; rend true si la partie s'en est servie. */
    public boolean commande(Joueur j, Commande c, boolean appui) { return false; }
    /* Au duel, chacun joue pour soi. */
    /** Ce coup-là, chacun de ceux qu'il atteint le paie. */
    public boolean chacunPourSoi() { return false; }
    /** Il est touché ; rend true si ça ne coûte pas de vie. */
    public boolean perd(Joueur j) { return false; }
    /** Un monstre a touché quelqu'un, ou passé la ligne ; rend true si la partie s'en est chargée. */
    public boolean arrive(Monstre z) { return false; }
    /** Les points d'un monstre abattu. */
    public void marquer(Monstre z, Joueur auteur, int points) { }
    /** Chaque coup au but est le bon (sauf sur un boss). */
    public boolean infaillible() { return false; }
    /** Le boss attend un peu avant de lancer autre chose. */
    public boolean deborde() { return false; }
    /** Rien ne peut toucher le joueur pour l'instant. */
    public boolean intouchable() { return false; }
    /** La dernière vie est perdue ; rend true si quelqu'un d'autre prend la suite. */
    public boolean releve() { return false; }
    /** Ses records à lui, gardés même quand on abandonne. */
    public void garder() { }
    /** Le temps à montrer. */
    public double chrono() { return p.temps; }
    public String titreFin() { return "VOUS ÊTES MORT"; }
    public String texteFin() { return ""; }
    /** Le record battu, à annoncer à la fin (vide : aucun). */
    public String record() { return ""; }
    /** Dans la barre du haut. */
    public String hud() { return ""; }

    /* ---------- Les sous-titres ---------- */
    public void dire(Orateur qui, String texte) { sousTitreQui = qui; sousTitre = texte; ageSousTitre = 0; }
    public void taire() { sousTitre = ""; }
    /** Combien de temps une phrase reste affichée. */
    public double dureeSousTitre() { return 4.5; }
    public void majSousTitre(double dt) { if (!sousTitre.isEmpty() && (ageSousTitre += dt) > dureeSousTitre()) taire(); }

    /* ---------- Dessin ---------- */
    public boolean miroir() { return false; }
    /** Son propre fond ; rend false pour le décor habituel. */
    public boolean fond(Graphics2D g) { return false; }
    /** Sous les monstres. */
    public void dessinerSol(Graphics2D g) { }
    /** Par-dessus tout, même la nuit. */
    public void dessinerDessus(Graphics2D g) { }
    public double nuit() { return 0; }
    public double[][] neons() { return null; }
}
