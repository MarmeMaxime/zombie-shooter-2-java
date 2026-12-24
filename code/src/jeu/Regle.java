package jeu;

import java.awt.Graphics2D;

/** Ce qu'une mission a de particulier : un camion à escorter, un orage, des tapis roulants… Chaque règle ne change que ce qui la concerne ;
 *  sans rien changer, c'est la mission de base : repousser des zombies, ou une horde puis un boss. */
class Regle {
    /** Un spécial propre à la mission, à la place de celui du perso. */
    interface Special { int victimes(); boolean possible(); void activer(); }

    Mission m;
    Partie p;
    Donnees d;               // les réglages de la règle dans la mission

    static Regle pour(Donnees mission) {
        String[] noms = { "camion", "chantier", "brutus", "boxe", "charges", "orage", "murets", "voitures", "centrale", "monteCharge", "disjoncteurs", "tapis", "gala" };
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
                default -> new Gala();
            };
            r.d = mission.de(n);
            return r;
        }
        return new Regle();
    }

    final double mode(String cle) { return d.de(cle).mode(p.hardcore).nombre(); }

    void demarrer() { }
    /** Après les premières répliques. */
    void go() { }
    /** La mission est finie, gagnée ou perdue. */
    void terminer(boolean victoire) { }
    /** On quitte la partie. */
    void arreter() { }
    /** Rend true si plus personne n'apparaît à ce pas. */
    boolean maj(double dt) { return false; }
    /** Après le déplacement des monstres. */
    void apres(double dt) { }
    /** Elle remplace toute la partie : ni zombies, ni tirs (un combat de boxe). */
    boolean toutSeule() { return false; }
    /** Une commande du joueur ; rend true si la règle s'en est servie. */
    boolean commande(Commande c, boolean appui) { return false; }
    /** Un monstre vient d'arriver. « ecart » : jamais plus loin du précédent que ça, plus ce que le joueur a eu le temps de parcourir
     *  (avec une arme lente, deux arrivées aux deux bouts de l'écran ne laissaient aucune chance). */
    void apparu(Monstre z, Donnees apparition) {
        if (!apparition.a("ecart")) return;
        double loin = apparition.nombre("ecart") + p.joueur.vitesse * (p.temps - dernier);
        if (dernier > 0) z.y = Monde.hasard(Math.max(Monde.Y_MIN, hauteur - loin), Math.min(Monde.Y_MAX, hauteur + loin));
        hauteur = z.y;
        dernier = p.temps;
    }
    private double hauteur, dernier;   // celle de la dernière arrivée, et quand
    /** Rend true si les victimes ne comptent pas (le but est ailleurs). */
    boolean tue(Monstre z) { return false; }
    /** Rend true si la règle s'occupe de la suite (sinon la mission est gagnée). */
    boolean objectifAtteint() { return false; }
    /** Ce que montre la barre du haut à la place du compte (null : le compte). */
    String hud() { return null; }
    String suffixe() { return ""; }
    boolean alerte() { return false; }
    /** Qui arrive, et à quel rythme (vide : ceux de la mission). */
    Donnees apparition() { return Donnees.RIEN; }
    /** Son propre décor ; rend false pour garder celui de la mission. */
    boolean fond(Graphics2D g) { return false; }
    void dessinerSol(Graphics2D g) { }
    void dessinerDessus(Graphics2D g) { }
    double nuit() { return 0; }
    double[][] neons() { return null; }
    Special special() { return null; }
    /** Une arrivée finale : plus rien ne coûte de vie. */
    boolean finale() { return false; }
    /** Le monstre est emmené par autre chose que ses jambes. */
    boolean porte(Monstre z) { return false; }

    /* ---------- Les tirs ---------- */
    /** Rend true si ce tir est arrêté là. */
    boolean arrete(Boite trajet) { return false; }
    /** x de ce qui fait exploser une grenade sur ce trajet (NaN : rien). */
    double obstacle(Boite trajet) { return Double.NaN; }
    /** Le souffle des explosions : 1 par temps sec. */
    double souffle() { return 1; }
    void explosion(double x, double y, double rayon, boolean duCiel) { }
    boolean protege(double x, double y, Monstre z) { return false; }
    /** Le spécial du perso vient de partir. */
    void pouvoir() { }

    /** Où la mission veut le perso, pour la console (NaN : n'importe où). */
    double cible() { return Double.NaN; }

    /* ---------- Les textes ---------- */
    String resume() { return ""; }
    String texteEchec() { return ""; }
}
