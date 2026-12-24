package jeu;

import static jeu.Dessin.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;

/** L'interface, aux mesures de la feuille de style de la version web (pensée pour 800×400, puis agrandie).
 *  Les boutons sont redessinés à chaque image ; ils marchent à la souris, ou aux flèches et Entrée. */
final class Ui {
    /** CONTOUR : transparent bordé de blanc ; CHOISI : l'option active, rouge ; PLEIN : l'action principale, rouge et en gras ;
     *  DISCRET : gris, à côté d'un autre ; DORE : ce que propose le Sergent. */
    enum Style { CONTOUR, CHOISI, PLEIN, DISCRET, DORE }
    private record Bouton(Boite zone, Runnable action, DoubleConsumer reglage, double valeur, boolean actif, Boite masque) { }

    static final String ROUGE = "#ff3333", OR = "#ffd23c", BLANC = "#ffffff", GRIS = "#bbbbbb";
    /** 1,25 si Windows est réglé sur 125 % : un navigateur agrandit d'autant, donc nous aussi. */
    private static final double ZOOM_WINDOWS = GraphicsEnvironment.isHeadless() ? 1 : Math.max(1, Toolkit.getDefaultToolkit().getScreenResolution() / 96.0);
    Graphics2D g;
    private AffineTransform origine;
    double l = 800, h = 400;
    private double echelle = 1, reduction = 1, sourisX = -1, sourisY = -1;
    private List<Bouton> boutons = new ArrayList<>();
    private int focus = -1, parDefaut, glisse = -1;
    private boolean clavier;          // le focus ne se voit que si on navigue au clavier
    private Boite masque;             // la partie visible de la liste en cours (null hors des listes)
    private int debutListe;
    private Boite barre, curseur;     // la barre de défilement de la liste, et ce qu'on y attrape (null : rien à faire défiler)
    private double prise = -1;        // où la souris tient le curseur ; négatif : elle ne le tient pas
    private boolean suivre;           // on vient de bouger au clavier : la liste doit montrer le bouton choisi

    void commencer(Graphics2D g, int largeurEcran, int hauteurEcran) {
        this.g = g;
        echelle = Monde.borner(Math.min(hauteurEcran / 400.0, largeurEcran / 800.0), 0.5, 2.6 * ZOOM_WINDOWS);
        l = largeurEcran / echelle;
        h = hauteurEcran / echelle;
        reduction = 1;
        masque = barre = null;
        g.scale(echelle, echelle);
        origine = g.getTransform();
        boutons = new ArrayList<>();
    }
    void changerEcran() { focus = -1; parDefaut = 0; glisse = -1; prise = -1; barre = null; suivre = false; boutons = new ArrayList<>(); }
    double cx() { return l / 2; }
    double cy() { return h / 2; }

    /* ---------- Souris et clavier ---------- */
    void souris(int x, int y) { sourisX = x / echelle; sourisY = y / echelle; clavier = false; }
    /** La souris est-elle sur un vrai bouton ? */
    boolean surBouton() { int i = vise(); return i >= 0 && boutons.get(i).action != null; }
    /** Rend false si le clic est tombé à côté de tous les boutons. */
    boolean clic(int x, int y) {
        souris(x, y);
        if (barre != null && sous(barre)) {   // à côté du curseur, il vient sous la souris
            prise = sous(new Boite(barre.x(), curseur.y(), barre.l(), curseur.h())) ? sourisY - curseur.y() : curseur.h() / 2;
            return true;
        }
        int i = vise();
        if (i < 0) return false;
        focus = i;
        if (boutons.get(i).reglage != null) { glisse = i; glisser(x, y); } else presser(boutons.get(i));
        return true;
    }
    /** Le bouton sous la souris : le dernier dessiné, donc celui du dessus. Une ligne de liste sans action ne cache pas les siens. */
    private int vise() {
        int fond = -1;
        for (int i = boutons.size() - 1; i >= 0; i--) if (sous(boutons.get(i).zone, boutons.get(i).masque)) {
            if (boutons.get(i).action != null || boutons.get(i).reglage != null) return i;
            fond = i;
        }
        return fond;
    }
    /** Les boutons visibles qu'un clic en leur centre n'atteindrait pas (pour les essais). */
    int[] verifier() {
        double sx = sourisX, sy = sourisY;
        int vus = 0, rates = 0;
        for (int i = 0; i < boutons.size(); i++) {
            Bouton b = boutons.get(i);
            sourisX = b.zone.x() + b.zone.l() / 2;
            sourisY = b.zone.y() + b.zone.h() / 2;
            if (b.action == null && b.reglage == null || !sous(b.zone, b.masque)) continue;
            vus++;
            if (vise() != i) rates++;
        }
        sourisX = sx;
        sourisY = sy;
        return new int[] { vus, rates };
    }
    /** La barre de défilement affichée et son curseur (pour les essais). */
    Boite barre() { return barre; }
    Boite curseur() { return curseur; }
    void dehors(Ecran e) { e.clic(sourisX, sourisY); }
    void glisser(int x, int y) {
        souris(x, y);
        if (glisse < 0 || glisse >= boutons.size()) return;
        Bouton b = boutons.get(glisse);
        regler(b, (sourisX - b.zone.x()) / b.zone.l());
    }
    void lacher() { glisse = -1; prise = -1; }
    private static void regler(Bouton b, double v) { b.reglage.accept(Math.round(Monde.borner(v, 0, 1) * 20) / 20.0); }
    private boolean sous(Boite b, Boite masque) { return sous(b) && (masque == null || sous(masque)); }
    private boolean sous(Boite b) { return sourisX >= b.x() && sourisX < b.x() + b.l() && sourisY >= b.y() && sourisY < b.y() + b.h(); }
    private int choisi() { return focus >= 0 && focus < boutons.size() ? focus : parDefaut; }
    void valider() { if (choisi() < boutons.size()) presser(boutons.get(choisi())); }
    private void presser(Bouton b) {
        if (!b.actif || b.action == null) return;
        Son.effet("bouton");
        b.action.run();
    }
    /** Va au bouton le plus proche dans cette direction (la première flèche montre juste où on est). */
    void deplacer(int dx, int dy) {
        boolean montrer = !clavier;
        clavier = suivre = true;
        focus = choisi();
        if (montrer || focus >= boutons.size()) return;
        Bouton actuel = boutons.get(focus);
        if (dx != 0 && actuel.reglage != null) { regler(actuel, actuel.valeur + dx * 0.05); return; }
        Boite de = actuel.zone;
        double meilleur = Double.MAX_VALUE;
        for (int i = 0, depart = focus; i < boutons.size(); i++) {
            Boite b = boutons.get(i).zone;
            if (i == depart) continue;
            double ex = b.x() + b.l() / 2 - de.x() - de.l() / 2, ey = b.y() + b.h() / 2 - de.y() - de.h() / 2;
            // Distances de bord à bord, dans la direction demandée puis sur le côté (nulle s'ils sont en face)
            double bordX = Math.abs(ex) - (b.l() + de.l()) / 2, bordY = Math.abs(ey) - (b.h() + de.h()) / 2;
            double devant = dx != 0 ? bordX : bordY, cote = Math.max(0, dx != 0 ? bordY : bordX);
            if (ex * dx + ey * dy > 0 && devant >= -0.01 && devant + cote * 2 < meilleur) { meilleur = devant + cote * 2; focus = i; }
        }
    }

    /* ---------- Textes et émojis ---------- */
    void texte(String t, double x, double y, double taille, boolean gras, String c) { Dessin.texte(g, t, x, y, police(taille, gras, 0), c, 0, null); }
    void gauche(String t, double x, double y, double taille, boolean gras, String c) { Dessin.texte(g, t, x, y, police(taille, gras, 0), c, -1, null); }
    void droite(String t, double x, double y, double taille, boolean gras, String c) { Dessin.texte(g, t, x, y, police(taille, gras, 0), c, 1, null); }
    /** Une ligne centrée faite de plusieurs couleurs : texte, couleur, texte, couleur… */
    void morceaux(double x, double y, double taille, boolean gras, String... m) {
        double total = 0;
        for (int i = 0; i < m.length; i += 2) total += largeur(g, m[i], police(taille, gras, 0));
        x -= total / 2;
        for (int i = 0; i < m.length; i += 2) { gauche(m[i], x, y, taille, gras, m[i + 1]); x += largeur(g, m[i], police(taille, gras, 0)); }
    }
    /** Un émoji centré, de la taille d'un texte. Java ne les dessine pas en couleur : ce sont des images. */
    void emoji(String nom, double x, double y, double taille) {
        Dessin.emoji(g, nom, x, y, taille);
    }

    /* ---------- Fonds et cartes ---------- */
    void voile(int r, int v, int b, double opacite) { g.setColor(new Color(r, v, b, (int) (opacite * 255))); rect(g, 0, 0, l, h); }
    /** Un voile plus sombre sur les bords qu'au centre. */
    void vignette(Color centre, Color bord, double fin) {
        int lp = Math.max(1, (int) Math.ceil(l * echelle)), hp = Math.max(1, (int) Math.ceil(h * echelle));
        String cle = lp + "×" + hp + centre + bord + fin;
        if (!cle.equals(cleVignette)) {   // calculée une fois par taille de fenêtre : c'est long, et elle ne change pas
            cleVignette = cle;
            vignette = Images.vide(lp, hp);
            Graphics2D i = vignette.createGraphics();
            double r2 = Math.sqrt(2);
            AffineTransform ellipse = AffineTransform.getTranslateInstance(lp / 2.0, hp / 2.0);
            ellipse.scale(lp / 2.0 * r2, hp / 2.0 * r2);
            i.setPaint(new RadialGradientPaint(new Point(0, 0), 1, new Point(0, 0), new float[] { 0, (float) fin }, new Color[] { centre, bord },
                MultipleGradientPaint.CycleMethod.NO_CYCLE, MultipleGradientPaint.ColorSpaceType.SRGB, ellipse));
            i.fillRect(0, 0, lp, hp);
            i.dispose();
        }
        image(g, vignette, 0, 0, lp / echelle, hp / echelle);
    }
    private String cleVignette = "";
    private java.awt.image.BufferedImage vignette;

    double carte(double largeur, double hauteur, String titre, double yTitre) { return carte(largeur, hauteur, titre, yTitre, 24, ROUGE, ROUGE, "#333333"); }
    /** La carte sombre, centrée, avec son titre souligné ; trop haute pour l'écran, elle rétrécit. Rend son y. */
    double carte(double largeur, double hauteur, String titre, double yTitre, double taille, String bord, String couleurTitre, String souligne) {
        double x = cx() - largeur / 2, y = cy() - hauteur / 2;
        if (hauteur > h * 0.96) {
            reduction = h * 0.96 / hauteur;
            g.translate(cx(), cy()); g.scale(reduction, reduction); g.translate(-cx(), -cy());
        }
        ombre(x, y, largeur, hauteur);
        rect(g, x, y, largeur, hauteur, "#444444");
        rect(g, x + 2, y + 4, largeur - 4, hauteur - 6, "#1a1a1a");
        rect(g, x, y, largeur, 4, bord);
        Dessin.texte(g, titre, cx(), y + yTitre, police(taille, true, 2), couleurTitre, 0, null);
        double marge = largeur == 640 ? 20 : largeur >= 720 ? 22 : 32;
        rect(g, x + marge, y + yTitre + taille * 0.65, largeur - 2 * marge, 1, souligne);
        return y;
    }

    /** L'ombre douce autour d'une carte. La carte la cache presque toute : on ne peint que les quatre bandes qui dépassent. */
    private void ombre(double x, double y, double largeur, double hauteur) {
        AffineTransform t = g.getTransform();
        Shape avant = g.getClip();
        double x0 = t.getTranslateX() + x * t.getScaleX(), y0 = t.getTranslateY() + y * t.getScaleY();
        int gauche = (int) Math.ceil(x0) + 1, haut = (int) Math.ceil(y0) + 1, droite = (int) (x0 + largeur * t.getScaleX()) - 1, bas = (int) (y0 + hauteur * t.getScaleY()) - 1, loin = 100_000;
        int[][] bandes = { { -loin, -loin, 2 * loin, loin + haut }, { -loin, bas, 2 * loin, loin }, { -loin, haut, loin + gauche, bas - haut }, { droite, haut, loin, bas - haut } };
        alpha(g, 0.07);
        for (int[] b : bandes) {
            g.setTransform(new AffineTransform());
            g.clipRect(b[0], b[1], b[2], b[3]);
            g.setTransform(t);
            for (int i = 10; i > 0; i--) arrondi(g, x - i * 2, y + 10 - i * 2, largeur + i * 4, hauteur + i * 4, i * 2, "#000000");
            g.setClip(avant);
        }
        alpha(g, 1);
    }

    /* ---------- Boutons ---------- */
    /** Une zone cliquable, à dessiner par l'appelant ; rend true si elle est survolée (ou choisie au clavier). */
    boolean zone(double x, double y, double largeur, double hauteur, boolean actif, Runnable action) { return ajouter(x, y, largeur, hauteur, action, null, 0, actif); }
    private boolean ajouter(double x, double y, double largeur, double hauteur, Runnable action, DoubleConsumer reglage, double valeur, boolean actif) {
        Boite b = new Boite(cx() + (x - cx()) * reduction, cy() + (y - cy()) * reduction, largeur * reduction, hauteur * reduction);
        boutons.add(new Bouton(b, action, reglage, valeur, actif, masque));
        return clavier ? choisi() == boutons.size() - 1 : actif && sous(b, masque);
    }
    /** Où est la souris dans cette largeur, de 0 à 1. */
    double dans(double x, double largeur) { return Monde.borner((sourisX - cx() - (x - cx()) * reduction) / (largeur * reduction), 0, 1); }
    /** On joue aux flèches, pas à la souris. */
    boolean auClavier() { return clavier; }
    /** Le prochain bouton est celui qu'Entrée actionne d'office. */
    void parDefaut() { parDefaut = boutons.size(); }

    /* ---------- Listes qui défilent ---------- */
    private Shape decoupe;
    void debutListe(double x, double y, double largeur, double hauteur) {
        masque = new Boite(cx() + (x - cx()) * reduction, cy() + (y - cy()) * reduction, largeur * reduction, hauteur * reduction);
        debutListe = boutons.size();
        decoupe = g.getClip();
        g.clip(new java.awt.geom.Rectangle2D.Double(x, y, largeur, hauteur));
    }
    /** Ferme la liste, dessine sa barre et rend le défilement corrigé (dans les bornes, bouton choisi visible). */
    double finListe(double droite, double y, double hauteur, double contenu, double defile) {
        if (suivre && choisi() >= debutListe && choisi() < boutons.size()) {
            Boite b = boutons.get(choisi()).zone;
            if (b.y() < masque.y()) defile -= (masque.y() - b.y()) / reduction;
            else if (b.y() + b.h() > masque.y() + masque.h()) defile += (b.y() + b.h() - masque.y() - masque.h()) / reduction;
        }
        suivre = false;
        double h = Math.max(20, hauteur * hauteur / contenu), trop = contenu - hauteur;
        if (prise >= 0 && trop > 0) defile = ((sourisY - prise - masque.y()) / reduction) / (hauteur - h) * trop;
        defile = Monde.borner(defile, 0, Math.max(0, trop));
        g.setClip(decoupe);
        if (trop > 0) {
            double haut = (hauteur - h) * defile / trop;
            barre = new Boite(masque.x() + masque.l() - 8 * reduction, masque.y(), 12 * reduction, masque.h());   // un peu plus large que le dessin : plus facile à attraper
            curseur = new Boite(barre.x(), masque.y() + haut * reduction, barre.l(), h * reduction);
            rect(g, droite - 6, y, 6, hauteur, "#2a2a2a");
            arrondi(g, droite - 6, y + haut, 6, h, 3, prise >= 0 ? "#ffffff" : !clavier && sous(curseur) ? "#cccccc" : "#999999");
        }
        masque = null;
        return defile;
    }
    /** Le point rouge des nouveautés, sur le coin d'un bouton. */
    void pastille(double x, double y, double t) {
        double r = 5 + Math.sin(t * 5.2) * 0.8;
        couleur(g, "#1a1a1a"); ovale(g, x, y, r + 2, r + 2);
        couleur(g, ROUGE); ovale(g, x, y, r, r);
    }
    /** Une ligne encadrée d'une liste ; sans action, elle sert juste d'étape au clavier. Rend true si elle est survolée. */
    boolean ligne(double x, double y, double largeur, double hauteur, String fond, String bord, Runnable action) {
        boolean survol = zone(x, y, largeur, hauteur, action != null, action);
        rect(g, x, y, largeur, hauteur, clavier && survol ? BLANC : bord);
        rect(g, x + 1, y + 1, largeur - 2, hauteur - 2, fond);
        return survol;
    }

    void cadre(double x, double y, double largeur, double hauteur, double epaisseur, String c) {
        couleur(g, c);
        rect(g, x, y, largeur, epaisseur); rect(g, x, y + hauteur - epaisseur, largeur, epaisseur);
        rect(g, x, y + epaisseur, epaisseur, hauteur - 2 * epaisseur); rect(g, x + largeur - epaisseur, y + epaisseur, epaisseur, hauteur - 2 * epaisseur);
    }
    /** Le petit agrandissement au survol ; à annuler avec g.setTransform. */
    void grossir(double x, double y, double largeur, double hauteur, double k) {
        double mx = x + largeur / 2, my = y + hauteur / 2;
        g.translate(mx, my); g.scale(k, k); g.translate(-mx, -my);
    }

    void bouton(String t, double x, double y, double largeur, double hauteur, double taille, Style style, Runnable action) { bouton(t, "", x, y, largeur, hauteur, taille, style, action); }
    /** raccourci : la touche, écrite en petit après le texte. */
    void bouton(String t, String raccourci, double x, double y, double largeur, double hauteur, double taille, Style style, Runnable action) {
        boolean survol = zone(x, y, largeur, hauteur, true, action), plein = style == Style.PLEIN;
        AffineTransform avant = g.getTransform();
        if (survol) grossir(x, y, largeur, hauteur, 1.05);
        if (plein) arrondi(g, x, y, largeur, hauteur, 4, ROUGE);
        else if (style == Style.CHOISI) rect(g, x, y, largeur, hauteur, ROUGE);
        else if (survol) rect(g, x, y, largeur, hauteur, BLANC);
        else cadre(x, y, largeur, hauteur, style == Style.DISCRET ? 1 : 2, style == Style.DISCRET ? "#777777" : style == Style.DORE ? "#b0985c" : BLANC);
        String c = survol && !plein ? "#000000" : style == Style.DISCRET ? "#cccccc" : style == Style.DORE ? "#e8c24a" : BLANC;
        Font f = police(taille, plein, 0), petite = police(taille * 0.65, false, 0);
        double suite = raccourci.isEmpty() ? 0 : taille * 0.75 + largeur(g, raccourci, petite), x0 = x + (largeur - largeur(g, t, f) - suite) / 2, base = y + hauteur / 2 + taille * 0.29;
        Dessin.texte(g, t, x0, base, f, c, -1, null);
        if (suite > 0) { alpha(g, 0.7); Dessin.texte(g, raccourci, x0 + largeur(g, t, f) + taille * 0.75, base, petite, c, -1, null); alpha(g, 1); }
        g.setTransform(avant);
    }
    /** Un bouton à ses propres couleurs ; survolé, il prend celle de son bord. */
    void colore(String t, double x, double y, double largeur, double hauteur, double taille, String fond, String bord, String couleur, Runnable action) {
        boolean survol = zone(x, y, largeur, hauteur, true, action);
        AffineTransform avant = g.getTransform();
        if (survol) grossir(x, y, largeur, hauteur, 1.05);
        rect(g, x, y, largeur, hauteur, fond);
        cadre(x, y, largeur, hauteur, 2, bord);
        texte(t, x + largeur / 2, y + hauteur / 2 + taille * 0.29, taille, true, couleur);
        g.setTransform(avant);
    }
    /** Un bouton rond à icône (pause, options). */
    void rond(String icone, double x, double y, double cote, double taille, Color fond, Color bord, Runnable action) {
        boolean survol = zone(x, y, cote, cote, true, action);
        AffineTransform avant = g.getTransform();
        if (survol) grossir(x, y, cote, cote, 1.1);
        g.setColor(survol ? Color.LIGHT_GRAY : fond);
        ovale(g, x + cote / 2, y + cote / 2, cote / 2 - 1, cote / 2 - 1);
        g.setColor(survol ? Color.WHITE : bord);
        contour(g, x + cote / 2, y + cote / 2, cote / 2 - 1, cote / 2 - 1, 2);
        if (icone.equals("?")) texte("?", x + cote / 2, y + cote / 2 + 6, 19.2, true, survol ? "#000000" : BLANC);
        else emoji(icone, x + cote / 2, y + cote / 2, taille);
        g.setTransform(avant);
    }
    void engrenage(Runnable action) { rond("options", l - 60, 20, 40, 24, new Color(255, 255, 255, 26), new Color(255, 255, 255, 128), action); }

    /** Un curseur de réglage, de 0 à 1. */
    void curseur(double x, double y, double largeur, double valeur, DoubleConsumer reglage) {
        boolean survol = ajouter(x, y - 9, largeur, 18, null, reglage, valeur, true);
        double r = survol ? 8.5 : 7.5, bouton = x + 7.5 + (largeur - 15) * valeur;
        arrondi(g, x, y - 4, largeur, 8, 4, "#efefef");
        arrondi(g, x, y - 4, bouton - x, 8, 4, ROUGE);
        ovale(g, bouton, y, r, r);
        if (clavier && survol) { couleur(g, BLANC); contour(g, bouton, y, r, r, 2); }
    }

    /* ---------- Le bandeau doré des succès et des défis ---------- */
    private String annonce = "";
    private double ageAnnonce;
    /** plus : de combien la descendre. */
    void annonce(double dt, double plus) {
        ageAnnonce += dt;
        if (annonce.isEmpty() || ageAnnonce > 3.5 || Progres.presse) {
            if (Progres.presse && !annonce.isEmpty() && ageAnnonce < 1.5) { String apres = Progres.ANNONCES.poll(); Progres.ANNONCES.addFirst(annonce); Progres.ANNONCES.addFirst(apres); }   // à peine vue : elle repassera
            Progres.presse = false;
            annonce = Progres.ANNONCES.isEmpty() ? "" : Progres.ANNONCES.poll();
            if (annonce.isEmpty()) return;
            ageAnnonce = 0;
            Son.effet("succes");
        }
        if (ageAnnonce > 3.2) return;
        g.setTransform(origine);   // (une carte trop haute a pu réduire le dessin)
        double taille = 12.8, lt = largeur(g, annonce, police(taille, true, 0)), max = l * 0.92 - 36;
        if (lt > max) { taille *= max / lt; lt = max; }
        double q = Math.min(1, ageAnnonce / 0.4), y = 12 + plus - (60 + plus) * (1 - q) * (1 - q), x = cx() - lt / 2 - 18;
        for (int i = 9; i > 0; i--) { alpha(g, 0.06); arrondi(g, x - i * 2, y - i * 2, lt + 36 + i * 4, 34 + i * 4, 6 + i * 2, "#ffd700"); }
        alpha(g, 1);
        arrondi(g, x, y, lt + 36, 34, 6, "#ffd700");
        arrondi(g, x + 2, y + 2, lt + 32, 30, 4, "#1a1a1a");
        texte(annonce, cx(), y + 21.5, taille, true, "#ffd700");
    }
}
