package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Le joueur : déplacement, cadence de tir et dessin animé (buste et jambes séparés). */
final class Joueur {
    static final double X = 50, TAILLE = 64, CANON_X = 50, CANON_Y = 28;
    private static final double ANIM_TIR = 0.3, IMAGE_MARCHE = 0.27;

    Perso perso;
    Tenue tenue;
    private Tenue.Sprites sprites;
    double y = 200, vitesse, cadence = 1, critique, recharge, animTir;
    private double foreuse;               // Kasane Teto : ses anglaises tournent encore, en secondes
    boolean incendiaire;
    // Les commandes du moment
    boolean haut, bas, tir, tirManette;   // (à la manette, tenir le bouton suffit)
    boolean avancer, avancerManette;      // vers la droite, quand la mission le permet
    boolean avance;                       // … et il avance vraiment
    double axe;                           // le stick, de -1 à 1
    private boolean gachetteRelachee = true, bouge;
    private double tempsImage, touche, elan;     // elan : de -1 (en haut) à 1 (en bas)
    private int etape;

    Joueur(Perso perso) { this.perso = perso; tenue = Tenue.portee(perso); sprites = Tenue.sprites(perso, tenue); vitesse = 120 * perso.vitesse; }

    /** Un autre perso prend sa place : son arme, sa tenue et sa vitesse (les améliorations restent). */
    void changer(Perso p) { vitesse *= p.vitesse / perso.vitesse; perso = p; tenue = Tenue.portee(p); sprites = Tenue.sprites(p, tenue); etape = 0; }
    void relacher() { haut = bas = tir = tirManette = avancer = avancerManette = avance = false; axe = 0; gachetteRelachee = true; }
    void touche() { touche = 0.5; }
    /** Son pouvoir part : les anglaises de Teto se mettent à forer (rien que pour les yeux). */
    void forer(double duree) { if (tenue != null && tenue.id().equals("mira_teto")) foreuse = duree; }
    double cx() { return X + TAILLE / 2; }
    double cy() { return y + TAILLE / 2; }
    Boite boite() { return Boite.sprite(X, y, TAILLE); }

    void maj(double dt, Partie p) {
        elan = Vertige.direction(elan, (axe != 0 ? axe : (bas ? 1 : 0) - (haut ? 1 : 0)) * (Triche.inverse ? -1 : 1), dt, Vertige.ivresse(p));
        bouge = elan != 0 || avance;
        y = Monde.borner(y + elan * vitesse * dt, Monde.Y_MIN, Monde.Y_MAX);
        recharge = Math.max(0, recharge - dt);
        animTir = Math.max(0, animTir - dt);
        touche = Math.max(0, touche - dt);
        foreuse = Math.max(0, foreuse - dt);
        // Un tir par appui, limité par la cadence de l'arme
        if (!tir) gachetteRelachee = true;
        if ((tir && gachetteRelachee || tirManette) && recharge == 0) { gachetteRelachee = false; tirer(p, perso.delaiTir * cadence); }
        if (!bouge) tempsImage = 0;
        else if ((tempsImage += dt) >= IMAGE_MARCHE) { tempsImage -= IMAGE_MARCHE; etape = (etape + 1) % 4; }
    }

    void tirer(Partie p, double delai) {
        recharge = delai;
        animTir = ANIM_TIR;
        p.tirs.tirer(this);
    }

    void dessiner(Graphics2D g, double horloge) {
        BufferedImage img = animTir > 0 ? sprites.tir() : bouge ? sprites.marche()[etape] : sprites.arret();
        boolean teto = tenue != null && tenue.id().equals("mira_teto"), fore = teto && foreuse > 0;
        if (teto && !fore && animTir <= 0 && !bouge) img = Tenue.repos(horloge);
        if (fore) img = Tenue.foreuse(img, animTir > 0, horloge);
        double dx = 0, buste;
        if (animTir > 0) {   // recul de l'arme
            double r = animTir / ANIM_TIR;
            dx = -2 * Math.max(0, r * 2 - 1);
            buste = r > 0.6 ? 1 : 0;
        } else if (bouge) buste = tempsImage > IMAGE_MARCHE / 2 ? 1 : 0;
        else buste = Math.sin(horloge * Math.PI * 1.2) > 0.2 ? 1 : 0;   // il respire
        if (touche > 0) dx -= 3 * touche / 0.5;
        boolean rouge = touche > 0 && (int) (touche * 16) % 2 == 0;
        if (rouge) img = Images.filtree(img, Images.Filtre.ROUGE);
        Tenue.dessiner(g, rouge ? null : tenue, img, X + dx, y, TAILLE, buste, horloge);
        if (fore) for (int k = 0; k < 6; k++) {   // des étincelles giclent des deux pointes
            double q = (horloge * 5 + k / 6.0) % 1, sens = k % 2 == 0 ? 1 : -1, bout = sens > 0 ? 33 : 13;
            alpha(g, 1 - q);
            rect(g, X + dx + bout + (sens * 5 + (k - 2.5) * 2) * q, y + 23 + buste + 7 * q * q - 4 * q, 1.5, 1.5, k % 3 == 0 ? "#ffffff" : "#ffe14d");
        }
        alpha(g, 1);
    }
}
