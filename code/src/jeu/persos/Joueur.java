package jeu.persos;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import jeu.base.Boite;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.modes.Bizarrerie;
import jeu.monstres.Espece;
import jeu.partie.Partie;
import jeu.partie.Triche;
import jeu.partie.Vertige;

/** Le joueur : déplacement, cadence de tir et dessin animé (buste et jambes séparés). */
public final class Joueur {
    public static final double X = 50, TAILLE = 64, CANON_X = 50, CANON_Y = 28;
    private static final double ANIM_TIR = 0.3, IMAGE_MARCHE = 0.135;

    public Perso perso;
    Tenue tenue;
    public Pouvoir pouvoir;                      // sa jauge à lui
    public int victimes;                         // (à deux, on dit à la fin ce que chacun a abattu)
    public final java.util.Map<Espece, Integer> tues = new java.util.EnumMap<>(Espece.class);
    public int points;                           // Au duel : les siens, parfois sous zéro
    public double surBoss, repit;                // … ce qu'il a infligé au boss du moment, et le temps où plus rien ne lui coûte
    private Tenue.Sprites sprites;
    public double x = X;                         // au milieu quand on est encerclé
    public boolean gauche;                       // … et tourné vers la gauche
    public double y = 200, vitesse, cadence = 1, critique, recharge, animTir;
    private double foreuse;               // Kasane Teto : ses anglaises tournent encore, en secondes
    private double depuisTir = 99, depuisOnde = 99;   // Le Vétéran : sa chèvre sursaute, puis se remet
    private boolean protege;               // il vient d'entrer : rien ne le touche encore
    private double energie, force;        // Le Prototype : ses lignes s'emballent pendant la rafale
    public boolean incendiaire;
    // Les commandes du moment
    public boolean haut, bas, tir, tirManette;
    /** L'option « Tir automatique » : tenir le bouton suffit, au clavier, à la souris et à la manette. */
    public static boolean tirAuto;
    public boolean tirPilote;                    // le pilote automatique : lui, il n'a pas à réappuyer
    public boolean avancer, avancerManette;      // vers la droite, quand la mission le permet
    public boolean reculer, reculerManette;      // … et vers la gauche
    public boolean avance;                       // … et il avance vraiment
    public double axe;                           // le stick, de -1 à 1
    private boolean gachetteRelachee = true, manetteRelachee = true, bouge;
    private double tempsImage, touche, elan;     // elan : de -1 (en haut) à 1 (en bas)
    private int etape;

    public Joueur(Perso perso) { this.perso = perso; tenue = Tenue.portee(perso); sprites = Tenue.sprites(perso, tenue); vitesse = 120 * perso.vitesse; }

    /** Un autre perso prend sa place : son arme, sa tenue et sa vitesse (les améliorations restent). */
    public void changer(Perso p) { vitesse *= p.vitesse / perso.vitesse; perso = p; tenue = Tenue.portee(p); sprites = Tenue.sprites(p, tenue); etape = 0; }
    /** Au relais : le nouveau entre les mains vides, sans rien garder des gestes de celui d'avant. */
    public void releve(Perso p) { changer(p); recharge = animTir = foreuse = touche = tempsImage = energie = force = 0; depuisTir = depuisOnde = 99; }
    /** Quelqu'un d'autre à l'écran, avec l'arme et le pouvoir de ce perso. */
    public void incarner(Tenue.Sprites s) { tenue = null; sprites = s; }
    public void relacher() { haut = bas = tir = tirManette = tirPilote = avancer = avancerManette = reculer = reculerManette = avance = false; axe = 0; gachetteRelachee = manetteRelachee = true; }
    /** Un nouvel appui sur la gâchette, même si l'écran n'a pas eu le temps de la voir se relever. */
    public void appuyer() { tir = true; gachetteRelachee = true; }
    /** Pareil à la manette : A et la gâchette comptent chacun pour un appui. */
    public void appuyerManette() { manetteRelachee = true; }
    /** Il bouge ou il tire. */
    public boolean agit() { return bouge || animTir > 0; }
    public void touche() { touche = 0.5; }
    /** Son pouvoir part : les anglaises de Teto se mettent à forer (rien que pour les yeux). */
    void forer(double duree) { if (tenue != null && tenue.id().equals("mira_teto")) foreuse = duree; }
    /** L'onde de choc de Brutus part : le béret et la chèvre s'envolent (rien que pour les yeux, eux aussi). */
    public void sauter() { depuisOnde = 0; }
    public double cx() { return x + TAILLE / 2; }
    public double cy() { return y + TAILLE / 2; }
    public Boite boite() { return Boite.sprite(x, y, TAILLE); }

    public void maj(double dt, Partie p) {
        repit = Math.max(0, repit - dt);
        protege = repit > 0 || p.scenario != null && p.scenario.intouchable();
        double voulue = (axe != 0 ? axe : (bas ? 1 : 0) - (haut ? 1 : 0)) * (Triche.inverse || p.a(Bizarrerie.INVERSE) ? -1 : 1);
        elan = p.a(Bizarrerie.SAVONNETTE) ? Vertige.glisser(elan, voulue, dt) : Vertige.direction(elan, voulue, dt, Vertige.ivresse(p));
        if (voulue == 0 && (y <= Monde.Y_MIN || y >= Monde.Y_MAX)) elan = 0;   // (la glissade s'arrête au bord)
        bouge = elan != 0 || avance;
        y = Monde.borner(y + elan * vitesse * dt, Monde.Y_MIN, Monde.Y_MAX);
        recharge = Math.max(0, recharge - dt);
        animTir = Math.max(0, animTir - dt);
        touche = Math.max(0, touche - dt);
        foreuse = Math.max(0, foreuse - dt);
        depuisTir += dt;
        if (depuisOnde < Veteran.BELE && depuisOnde + dt >= Veteran.BELE && tenue != null && tenue.id().equals("brute_veteran")) Son.effet("chevre");
        depuisOnde += dt;
        force = Monde.borner(force + (pouvoir.enRafale() ? 6 : -1.5) * dt, 0, 1);
        energie += dt * (0.8 + 2.4 * force);
        // Un tir par appui (sauf en tir automatique), limité par la cadence de l'arme
        if (!tir) gachetteRelachee = true;
        if (!tirManette) manetteRelachee = true;
        if ((tir && (gachetteRelachee || tirAuto) || tirManette && (manetteRelachee || tirAuto) || tirPilote) && recharge == 0) { gachetteRelachee = manetteRelachee = false; tirer(p, perso.delaiTir * cadence); }
        if (!bouge) tempsImage = 0;
        else if ((tempsImage += dt) >= IMAGE_MARCHE) { tempsImage -= IMAGE_MARCHE; etape = (etape + 1) % 8; }
    }

    public void tirer(Partie p, double delai) {
        recharge = delai;
        animTir = ANIM_TIR;
        depuisTir = 0;
        p.tirs.tirer(this);
        p.regle().tir(this);
    }

    public void dessiner(Graphics2D g, double horloge) {
        AffineTransform droit = g.getTransform();
        g.translate(x - X, 0);
        if (gauche) { g.translate(2 * X + TAILLE, 0); g.scale(-1, 1); }
        dessinerDroit(g, horloge);
        g.setTransform(droit);
    }
    private void dessinerDroit(Graphics2D g, double horloge) {
        if (protege) {   // sa bulle
            alpha(g, 0.22 + 0.08 * Math.sin(horloge * 9));
            couleur(g, "#8fe0ff");
            ovale(g, X + TAILLE / 2, cy(), TAILLE * 0.62, TAILLE * 0.66);
            alpha(g, 0.9);
            contour(g, X + TAILLE / 2, cy(), TAILLE * 0.62, TAILLE * 0.66, 2);
            alpha(g, 1);
        }
        BufferedImage img = animTir > 0 ? sprites.tir() : bouge ? sprites.marche()[etape] : sprites.arret();
        boolean teto = tenue != null && tenue.id().equals("mira_teto"), fore = teto && foreuse > 0;
        if (teto && !fore && animTir <= 0 && !bouge) img = Tenue.repos(horloge);
        if (fore) img = Tenue.foreuse(img, animTir > 0, horloge);
        double dx = 0, buste;
        if (animTir > 0) {   // recul de l'arme
            double r = animTir / ANIM_TIR;
            dx = -2 * Math.max(0, r * 2 - 1);
            buste = r > 0.6 ? 1 : 0;
        } else if (bouge) buste = 0;   // le balancement est déjà dans les images
        else buste = Math.sin(horloge * Math.PI * 1.2) > 0.2 ? 1 : 0;   // il respire
        if (touche > 0) dx -= 3 * touche / 0.5;
        boolean rouge = touche > 0 && (int) (touche * 16) % 2 == 0;
        if (tenue != null && tenue.id().equals("brute_veteran")) {
            BufferedImage v = Veteran.image(bouge ? etape : -1, depuisTir, depuisOnde, horloge);
            Veteran.dessiner(g, rouge ? Images.filtree(v, Images.Filtre.ROUGE) : v, X + (touche > 0 ? -3 * touche / 0.5 : 0), y, TAILLE);
            return;
        }
        if (rouge) img = Images.filtree(img, Images.Filtre.ROUGE);
        Tenue.dessiner(g, rouge ? null : tenue, img, X + dx, y, TAILLE, buste, horloge, energie, force);
        if (fore) for (int k = 0; k < 6; k++) {   // des étincelles giclent des deux pointes
            double q = (horloge * 5 + k / 6.0) % 1, sens = k % 2 == 0 ? 1 : -1, bout = sens > 0 ? 33 : 13;
            alpha(g, 1 - q);
            rect(g, X + dx + bout + (sens * 5 + (k - 2.5) * 2) * q, y + 23 + buste + 7 * q * q - 4 * q, 1.5, 1.5, k % 3 == 0 ? "#ffffff" : "#ffe14d");
        }
        alpha(g, 1);
    }
}
