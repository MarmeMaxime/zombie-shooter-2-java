package jeu.campagne.regles;

import java.awt.Graphics2D;
import jeu.base.Boite;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.campagne.Mission;
import jeu.commandes.Commande;
import jeu.monstres.Monstre;
import jeu.partie.Partie;
import jeu.persos.Joueur;
import jeu.persos.Tirs;

/** Ce qu'une mission a de particulier : un camion à escorter, un orage, des tapis roulants… Chaque règle ne change que ce qui la concerne ;
 *  sans rien changer, c'est la mission de base : repousser des zombies, ou une horde puis un boss. */
public class Regle {
    /** Un spécial propre à la mission, à la place de celui du perso. */
    public interface Special { int victimes(); boolean possible(); void activer(); }

    public Mission m;
    public Partie p;
    Donnees d;               // les réglages de la règle dans la mission

    public static Regle pour(Donnees mission) {
        String[] noms = { "camion", "chantier", "brutus", "boxe", "charges", "orage", "murets", "voitures", "centrale", "monteCharge", "disjoncteurs", "tapis", "gala", "desert", "refugies", "encerclement", "archives", "labo" };
        for (String n : noms) if (mission.a(n)) {
            Regle r = switch (n) {
                case "camion" -> new Camion();
                case "chantier" -> new Chantier();
                case "brutus" -> new Debandade();
                case "boxe" -> new Boxe();
                case "charges" -> new Charges();
                case "orage" -> new Orage();
                case "murets" -> new Murets();
                case "voitures" -> new Voitures();
                case "centrale" -> new Centrale();
                case "monteCharge" -> new MonteCharge();
                case "disjoncteurs" -> new Disjoncteurs();
                case "tapis" -> new Tapis();
                case "desert" -> new Desert();
                case "refugies" -> new Refugies();
                case "encerclement" -> new Encerclement();
                case "archives" -> new Archives();
                case "labo" -> new Labo();
                default -> new Gala();
            };
            r.d = mission.de(n);
            return r;
        }
        return new Regle();
    }

    final double mode(String cle) { return d.de(cle).mode(p.hardcore).nombre(); }

    public void demarrer() { }
    /** Après les premières répliques. */
    public void go() { }
    /** La mission est finie, gagnée ou perdue. */
    public void terminer(boolean victoire) { }
    /** On quitte la partie. */
    public void arreter() { }
    /** Rend true si plus personne n'apparaît à ce pas. */
    public boolean maj(double dt) { return false; }
    /** Après le déplacement des monstres. */
    public void apres(double dt) { }
    /** Elle remplace toute la partie : ni zombies, ni tirs (un combat de boxe). */
    public boolean toutSeule() { return false; }
    /** Une commande du joueur ; rend true si la règle s'en est servie. */
    public boolean commande(Commande c, boolean appui) { return false; }
    /** Un monstre vient d'arriver. « ecart » : jamais plus loin du précédent que ça, plus ce que le joueur a eu le temps de parcourir
     *  (avec une arme lente, deux arrivées aux deux bouts de l'écran ne laissaient aucune chance). */
    public void apparu(Monstre z, Donnees apparition) {
        if (!apparition.a("ecart")) return;
        double loin = apparition.nombre("ecart") + p.joueur.vitesse * (p.temps - dernier);
        if (dernier > 0) z.y = Monde.hasard(Math.max(Monde.Y_MIN, hauteur - loin), Math.min(Monde.Y_MAX, hauteur + loin));
        hauteur = z.y;
        dernier = p.temps;
    }
    private double hauteur, dernier;   // celle de la dernière arrivée, et quand
    /** Rend true si les victimes ne comptent pas (le but est ailleurs). */
    public boolean tue(Monstre z) { return false; }
    /** Rend true si la règle s'occupe de la suite (sinon la mission est gagnée). */
    public boolean objectifAtteint() { return false; }
    /** Ce que montre la barre du haut à la place du compte (null : le compte). */
    public String hud() { return null; }
    public String suffixe() { return ""; }
    public boolean alerte() { return false; }
    /** Qui arrive, et à quel rythme (vide : ceux de la mission). */
    public Donnees apparition() { return Donnees.RIEN; }
    /** Son propre décor ; rend false pour garder celui de la mission. */
    public boolean fond(Graphics2D g) { return false; }
    public void dessinerSol(Graphics2D g) { }
    public void dessinerDessus(Graphics2D g) { }
    public double nuit() { return 0; }
    public double[][] neons() { return null; }
    public Special special() { return null; }
    /** Une arrivée finale : plus rien ne coûte de vie. */
    public boolean finale() { return false; }
    /** Le monstre est emmené par autre chose que ses jambes. */
    public boolean porte(Monstre z) { return false; }

    /* ---------- Les tirs ---------- */
    /** Rend true si ce tir est arrêté là. */
    public boolean arrete(Boite trajet) { return false; }
    /** Le joueur vient de tirer. */
    public void tir(Joueur j) { }
    /** Rend true si ce tir s'arrête avant le monstre qu'il allait toucher (cible : null s'il n'y en a pas). */
    public boolean barre(Tirs.Projectile t, Boite trajet, Monstre cible) { return false; }
    /** Un monstre qui passe derrière le joueur ne coûte rien. */
    public boolean sansLigne() { return false; }
    /** Ce monstre a survécu à un coup. */
    public void blesse(Monstre z) { }
    /** Un Guetteur a hurlé ; rend true si la règle s'occupe de la suite. */
    public boolean cri(Monstre z) { return false; }
    /** Quelque chose cache le joueur à ce monstre. */
    public boolean cache(Monstre z, Joueur j) { return false; }
    /** x de ce qui fait exploser une grenade sur ce trajet (NaN : rien). */
    public double obstacle(Boite trajet) { return Double.NaN; }
    /** Le souffle des explosions : 1 par temps sec. */
    public double souffle() { return 1; }
    public void explosion(double x, double y, double rayon, boolean duCiel) { }
    public boolean protege(double x, double y, Monstre z) { return false; }
    /** Le spécial du perso vient de partir. */
    public void pouvoir() { }

    /* ---------- Pour le pilote de la difficulté Bébé ---------- */
    /** Le x où ce monstre commence à faire du dégât. */
    public double limite(Monstre z) { return Joueur.X + Joueur.TAILLE; }
    /** Un tir de cette hauteur casserait quelque chose avant ce x. */
    public boolean epargne(double y, double x) { return false; }
    /** Un tir sur cette ligne sert à autre chose qu'à un monstre. */
    public boolean tirUtile(double y) { return false; }
    /** Ce que le décor peut ajouter à la vitesse des monstres. */
    public double elan() { return 0; }
    public boolean pouvoirPermis() { return true; }

    /** En Bébé, la règle dirige elle-même le Sergent. */
    public boolean pilote(Joueur j, double dt) { return false; }
    /** Où la mission veut le perso, pour la console (NaN : n'importe où). */
    public double cible() { return Double.NaN; }

    /* ---------- Les textes ---------- */
    public String resume() { return ""; }
    public String texteEchec() { return ""; }
}
