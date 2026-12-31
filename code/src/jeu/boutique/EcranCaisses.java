package jeu.boutique;

import static jeu.base.Dessin.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import jeu.Fenetre;
import jeu.base.Confort;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.commandes.Manette;
import jeu.ecrans.EcranStats;
import jeu.ecrans.EcranVestiaire;
import jeu.ecrans.Lieu;
import jeu.ecrans.Menu;
import jeu.ecrans.Ui;
import jeu.partie.Vertige;
import jeu.persos.Rarete;
import jeu.persos.Tenue;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** La boutique de Monsieur Andrée : la roulette, le résultat, et les effets qui vont avec. */
public class EcranCaisses extends Menu {
    @Override protected Lieu lieu() { return Lieu.RESERVE; }
    private static final double DUREE = 4.2, CASE = 72, RETOUR = 8, LARGE = Ui.LARGE, SCENE = 141, ZOOM = 1.4, BANDE = LARGE / ZOOM;   // RETOUR : quand le comptoir revient, après un résultat ; BANDE : ce qu'on voit de la roulette, dessinée puis agrandie
    private static final int GAGNANT = 34;
    private record Confetti(double x, double derive, double duree, double retard, String couleur) { }

    private final Andree andree = new Andree();
    private final List<Confetti> confettis = new ArrayList<>();
    private List<Caisse.Objet> bande = List.of(), lot = List.of();
    private Caisse.Objet meilleur;
    private final SceneCafe scene = new SceneCafe();
    private final SceneCaisse comptoir = new SceneCaisse();
    private boolean tourne, cafe;   // cafe : on est à la réserve du torréfacteur
    private double age, decalage, dt, tremble, dureeTremble = 1, forceTremble;
    private int derniereCase, bavardages, niveau, repliques;

    public EcranCaisses(Fenetre f) {
        super(f);
        Son.ambiance("boutique");
        andree.parler("caisse");
    }
    @Override public void dessinerFond(Graphics2D g, double dt) { super.dessinerFond(g, dt); this.dt = dt; }
    @Override public void retour() {
        if (tourne) return;
        Sauvegarde.point("Après la boutique");
        super.retour();
    }

    /** Passe de la caisse à la réserve du torréfacteur. */
    public void onglet(boolean reserve) {
        if (tourne) return;
        cafe = reserve;
        meilleur = null;
        lot = List.of();
        bande = List.of();
        confettis.clear();
        scene.ranger();
        Son.ambiance(musique());
        andree.parler(cafe ? "cafe" : "caisse");
    }
    private String musique() { return cafe ? "cafe" : "boutique"; }
    /** Une phrase précise de Monsieur Andrée. */
    void dire(String t) { lot = List.of(); andree.dire(t); }

    private void moudre() {
        Caisse.Objet o = tourne ? null : Caisse.moudre();
        if (o == null) return;
        lot = List.of(o);
        meilleur = o;
        tourne = true;
        age = 0;
        confettis.clear();
        scene.moudre(o);
        andree.parler("attenteCafe");
        andree.portrait().humeur(PortraitAndree.Humeur.ATTENTE);
        Son.effet("caisse-ouverture");
        Son.ambiance("suspense");
    }
    void echanger(int n) {
        if (tourne || !Caisse.acheterGrains(n)) return;
        scene.ranger();
        lot = List.of();
        Son.effet("caisse-ouverture");
        andree.parler(Progres.compte("grains") >= Caisse.GRAINS_PRIX ? "sacPlein" : "echange");
    }
    /** Le café périmé, ou l'antidote si on en a bu. */
    private void bizarre() {
        if (tourne) return;
        scene.ranger();
        if (!Vertige.sousCafe()) { f.montrer(new CafeBizarre(f, this)); return; }
        Sauvegarde.ecrire("sousCafe", false);
        Son.effet("soin");
        dire("Cul sec. Cela a un goût de chaussette, mais les murs vont se rasseoir.");
    }

    public void ouvrir(int n) {
        List<Caisse.Objet> l = tourne ? List.of() : Caisse.ouvrir(n);
        if (l.isEmpty()) return;
        lot = l;
        meilleur = lot.stream().max(Comparator.comparing(Caisse.Objet::rarete)).get();   // la roulette s'arrête sur le plus bel objet
        bande = new ArrayList<>();
        // Quelques légendaires « presque gagnés » juste à côté, comme dans les vrais jeux
        for (int i = 0; i < GAGNANT + 6; i++) bande.add(i == GAGNANT ? meilleur : Caisse.tirer(Math.abs(i - GAGNANT) == 1 && Math.random() < 0.6));
        decalage = (Math.random() - 0.5) * (CASE - 20);
        tourne = true;
        age = 0;
        derniereCase = 0;
        confettis.clear();
        andree.parler("attenteCaisse");
        andree.portrait().humeur(PortraitAndree.Humeur.ATTENTE);
        comptoir.secouer();
        Son.effet("caisse-ouverture");
        Son.ambiance("suspense");
        trembler(1);
    }
    private void trembler(int n) {
        if (n == 0) return;
        Manette.vibrer(n / 4.0, 60 + n * 50);
        forceTremble = Confort.doux(new double[] { 2, 4, 7, 11 }[n - 1]);
        tremble = dureeTremble = new double[] { 0.5, 0.6, 0.75, 0.84 }[n - 1];
    }
    private void reveler() {
        tourne = false;
        age = 0;
        repliques = 0;
        andree.taire();
        Son.ambiance("");
        Rarete r = meilleur.rarete();
        niveau = r.ordinal();
        Son.effet("caisse-" + r.name().toLowerCase());
        trembler(Math.min(4, niveau));
        if (niveau >= 3) lancerConfettis(niveau >= 5 ? 140 : niveau == 4 ? 90 : 50, r.couleur, "#ffe14d", "#ffffff", "#ff6ec7", "#3cf0ff");
        Progres.verifierSucces();
    }
    /** Un légendaire, ou mieux, juste à côté de la case gagnante. */
    private boolean rate(int i) { return Math.abs(i - GAGNANT) == 1 && i < bande.size() && bande.get(i).rarete().ordinal() >= 3 && bande.get(i).rarete().ordinal() > meilleur.rarete().ordinal(); }
    private PortraitAndree.Humeur humeur() {
        if (niveau >= 3) return PortraitAndree.Humeur.MONOCLE;
        if (age < 1.6 && (rate(GAGNANT - 1) || rate(GAGNANT + 1))) return PortraitAndree.Humeur.PRESQUE;   // si près…
        return meilleur.dechet() != null ? PortraitAndree.Humeur.SOURCIL : meilleur.doublon() ? PortraitAndree.Humeur.DOUBLON : PortraitAndree.Humeur.CALME;
    }
    private void lancerConfettis(int n, String... couleurs) {
        for (int i = 0; i < n; i++) confettis.add(new Confetti(Math.random(), (Math.random() - 0.5) * 160, 1.2 + Math.random() * 1.3, age + Math.random() * 0.4, couleurs[i % couleurs.length]));
    }
    private void bavarder() { if (!tourne) { lot = List.of(); if (!cafe) meilleur = null; andree.parler(++bavardages % 3 != 0 ? cafe ? "cafe" : "caisse" : "protips"); } }

    /** La courbe du ralentissement : cubic-bezier(0.08, 0.6, 0.12, 1). */
    private static double freiner(double p) {
        double a = 0, b = 1;
        for (int i = 0; i < 20; i++) { double m = (a + b) / 2, x = 3 * (1 - m) * (1 - m) * m * 0.08 + 3 * (1 - m) * m * m * 0.12 + m * m * m; if (x < p) a = m; else b = m; }
        return 3 * (1 - a) * (1 - a) * a * 0.6 + 3 * (1 - a) * a * a + a * a * a;
    }
    private double glissement() { return bande.isEmpty() ? 0 : (GAGNANT * CASE - BANDE / 2 + CASE / 2 + 2 + decalage) * (tourne ? freiner(Math.min(1, age / DUREE)) : 1); }

    @Override public void dessiner(Ui ui) {
        age += dt;
        tremble = Math.max(0, tremble - dt);
        if (tourne) {
            int k = (int) Math.floor((BANDE / 2 + glissement() - 6) / CASE);
            if (!cafe && k != derniereCase) { derniereCase = k; Son.effet("caisse-tick", 1 + 0.6 * Math.min(1, age / DUREE)); }
            if (age >= (cafe ? SceneCafe.OUVERTURE : DUREE)) reveler();
        } else if (meilleur != null) {
            if (age >= 2.6 && age - dt < 2.6) Son.ambiance(musique());   // une fois la fanfare passée
            if (niveau >= 4 && repliques == 0 && age > 0.7) { repliques = 1; trembler(3); }
            if (niveau >= 5 && repliques == 1 && age > 1.4) { repliques = 2; trembler(4); lancerConfettis(80, "#ff2e4d", "#ff9a1a", "#ffe14d", "#4ad060", "#3a8dff", "#b04aff", "#3cf0ff"); }
        }
        Graphics2D g = ui.g;
        if (tremble > 0) g.translate(forceTremble * Math.sin(temps() * 70) * tremble / dureeTremble, forceTremble * 0.6 * Math.cos(temps() * 83) * tremble / dureeTremble);
        int cranes = Progres.compte("cranes");
        boolean reserve = Caisse.cafeOuvert() || Vertige.sousCafe();   // (l'antidote reste toujours à portée)
        double x = ui.cx() - LARGE / 2, y = ui.page(cafe ? "RÉSERVE DU TORRÉFACTEUR" : "CAISSE DE RAVITAILLEMENT DOUTEUSE", cafe ? "#f0c078" : Ui.ROUGE, reserve ? Progres.compte("grains") : -1, this::retour);
        // Les onglets, et les deux portes à droite
        languette(ui, "Caisse douteuse", "caisse", x, y, 170, !cafe, reserve, () -> onglet(false));
        if (reserve) languette(ui, "Réserve du torréfacteur", "sac", x + 176, y, 226, cafe, true, () -> onglet(true));
        porte(ui, "👕 VESTIAIRE", x + LARGE - 336, y, 144, Ui.BLANC, () -> f.montrer(new EcranVestiaire(f, this)));
        if (!tourne && Progres.liste("nouveautes").stream().anyMatch(n -> !n.startsWith("monstre:"))) ui.pastille(x + LARGE - 195, y + 3, temps());
        porte(ui, "💳 BOUTIQUE PREMIUM", x + LARGE - 186, y, 186, "#3cff7a", () -> f.montrer(new EcranPremium(f, this)));
        if (cafe) reserve(ui, x, y, cranes); else caisse(ui, x, y, cranes);

        double q = tourne || meilleur == null ? 1 : age / new double[] { 0.5, 0.7, 0.9, 1.4, 1.8, 1.8 }[niveau];
        if (q < 1) {   // l'éclair de lumière à la couleur de la rareté
            Color c = Color.decode(meilleur.rarete().couleur);
            alpha(g, Confort.doux(new double[] { 0.15, 0.35, 0.55, 0.8, 1, 1 }[niveau] * (1 - q)));
            g.setPaint(new RadialGradientPaint((float) ui.cx(), (float) (ui.h * 0.45), (float) (ui.l * 0.4), new float[] { 0, 1 }, new Color[] { c, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0) }));
            rect(g, 0, 0, ui.l, ui.h);
            alpha(g, 1);
        }
        for (Confetti c : confettis) {
            double p = (age - c.retard) / c.duree;
            if (p <= 0 || p >= 1) continue;
            p *= p;
            AffineTransform avant = g.getTransform();
            alpha(g, 1 - 0.8 * p);
            g.translate(c.x * ui.l + c.derive * p, -12 + (ui.h + 24) * p);
            g.rotate(p * 4 * Math.PI);
            rect(g, -3.5, -5.5, 7, 11, c.couleur);
            g.setTransform(avant);
        }
        alpha(g, 1);
    }

    private void languette(Ui ui, String t, String icone, double x, double y, double l, boolean actif, boolean cliquable, Runnable action) {
        boolean survol = ui.tuile(x, y, l, 32, actif, cliquable && !actif ? action : null);
        image(ui.g, Images.une("boutique/" + icone), x + 12, y + 8, icone.equals("sac") ? 18.3 : 19.7, 16);
        ui.ajuste(t, x + 38, y + 20.5, 12, true, l - 46, actif ? Ui.OR : survol ? Ui.BLANC : "#dddddd", -1);
    }
    /** Vers un autre écran ; fermée pendant qu'une caisse s'ouvre. */
    private void porte(Ui ui, String t, double x, double y, double l, String c, Runnable action) {
        boolean survol = ui.tuile(x, y, l, 32, false, tourne ? null : action);
        ui.ajuste(t, x + l / 2, y + 20.5, 12, true, l - 14, survol && !tourne ? Ui.BLANC : c, 0);
    }
    /** Ce que dit Monsieur Andrée, ou ce qu'on vient de gagner. */
    private void parole(Ui ui, double x, double y, double h) {
        ui.bloc(x, y, LARGE, h, Ui.BORD);
        if (andree.parle()) { ui.zone(x, y, LARGE, h, !tourne, this::bavarder); andree.dessiner(ui, x + 5, y + 5, h - 10, LARGE - 100, dt); }
        else if (cafe && !lot.isEmpty()) resultat(ui, ui.cx(), LARGE - 20, y + (h - 90) / 2 - 9);
        else if (!lot.isEmpty()) {   // son portrait réagit, à gauche du résultat
            andree.portrait().humeur(humeur());
            ui.zone(x + 8, y + (h - 72) / 2, 72, 72, !tourne, this::bavarder);
            andree.portrait(ui, x + 8, y + (h - 72) / 2, 72, dt);
            if (lot.size() == 1) resultat(ui, x + 426, 660, y); else lot(ui, x + 426, 660, y);
        }
    }

    /* ---------- L'onglet de la réserve ---------- */
    private void reserve(Ui ui, double x, double y, int cranes) {
        Graphics2D g = ui.g;
        rect(g, x, y + 38, LARGE, 122, "#8a5a2c");
        if (!tourne) choses(ui, scene, x + 2, y + 40, 118, y + 40, y + 158);
        image(g, scene.image(dt, andree.parole()), x + 2, y + 40, LARGE - 4, 118);
        var chances = Caisse.chancesCafe();
        double cx = x;
        for (var e : chances.entrySet()) {
            double l = largeur(g, chance(e), police(12, true, 0)) + 22;
            rect(g, cx, y + 165, l, 20, "#120b08");
            ui.cadre(cx, y + 165, l, 20, 1, e.getKey().couleur);
            ui.texte(chance(e), cx + l / 2, y + 179, 12, true, e.getKey().couleur);
            cx += l + 8;
        }
        ui.ajuste("Une tenue : " + Caisse.GRAINS_PRIX + " grains = " + EcranStats.nombre(Caisse.GRAINS_PRIX * Caisse.CRANES_PAR_GRAIN) + " 💀", x + LARGE - 4, y + 179, 12.5, true, x + LARGE - 12 - cx, "#ffb04a", 1);
        parole(ui, x, y + 190, 62);

        int grains = Progres.compte("grains"), max = cranes / Caisse.CRANES_PAR_GRAIN;
        boolean pret = !tourne && grains >= Caisse.GRAINS_PRIX;
        ui.parDefaut();
        boolean survol = ui.zone(x, y + 258, LARGE, 40, pret, this::moudre) && pret;
        alpha(g, pret ? 1 : 0.6);
        rect(g, x, y + 258, LARGE, 40, survol ? "#ffd890" : "#d89a48");
        rect(g, x + 2, y + 260, LARGE - 4, 36, "#2a180c");
        g.setPaint(new GradientPaint(0, (float) y + 260, new Color(0xb87838), 0, (float) y + 296, new Color(0x7a4820)));
        rect(g, x + 2, y + 260, (LARGE - 4) * Math.min(1, grains / (double) Caisse.GRAINS_PRIX), 36);
        avecGrain(ui, "MOUDRE " + EcranStats.nombre(grains) + " / " + Caisse.GRAINS_PRIX, ui.cx(), y + 283, true, survol ? Ui.BLANC : "#ffe0a8");
        alpha(g, 1);
        petit(ui, x, y + 304, !tourne && max >= 1, Ui.BLANC, "", () -> echanger(1));
        alpha(g, !tourne && max >= 1 ? 1 : 0.5);
        avecGrain(ui, Caisse.CRANES_PAR_GRAIN + " 💀 → 1", x + PETIT / 2, y + 331, false, Ui.BLANC);
        alpha(g, 1);
        petit(ui, x + PETIT + 8, y + 304, !tourne && max >= 2, Ui.BLANC, max < 2 ? "Tout échanger" : "Tout échanger (" + EcranStats.nombre(max) + " grains)", () -> f.montrer(new ToutEchanger(f, this)));
        petit(ui, x + 2 * (PETIT + 8), y + 304, !tourne, "#b070ff", Vertige.sousCafe() ? "🧪 L'antidote, vite" : "☕ Et ce café bizarre ?", this::bizarre);
    }
    private static final double PETIT = (LARGE - 16) / 3;
    private static String chance(Map.Entry<Rarete, Double> e) { return e.getKey().nom + " " + String.format("%.1f", e.getValue()).replaceAll("[.,]0$", "").replace('.', ',') + " %"; }
    private void avecGrain(Ui ui, String t, double cx, double y, boolean gras, String c) {
        double l = largeur(ui.g, t, police(14.4, gras, 0)) + 24;
        ui.gauche(t, cx - l / 2, y, 14.4, gras, c);
        image(ui.g, Images.une("boutique/grain"), cx + l / 2 - 17, y - 13, 17.5, 16);
    }
    private void petit(Ui ui, double x, double y, boolean actif, String bord, String t, Runnable action) {
        boolean survol = ui.zone(x, y, PETIT, 44, actif, action) && actif;
        alpha(ui.g, actif ? 0.92 : 0.6);
        rect(ui.g, x, y, PETIT, 44, survol ? "#4a3a2c" : Ui.FOND);
        alpha(ui.g, actif ? 1 : 0.5);
        ui.cadre(x, y, PETIT, 44, 2, bord);
        if (!t.isEmpty()) ui.ajuste(t, x + PETIT / 2, y + 27, 14.4, false, PETIT - 16, bord.equals(Ui.BLANC) ? Ui.BLANC : "#dcb8ff", 0);
        alpha(ui.g, 1);
    }

    /* ---------- L'onglet de la caisse ---------- */
    private void caisse(Ui ui, double x, double y, int cranes) {
        Graphics2D g = ui.g;
        boolean attend = !tourne && meilleur == null;   // rien ne s'ouvre : on voit le comptoir en entier
        if (tourne) andree.portrait().tendre(Math.min(1, Math.max(0, (age - 1.6) / 2)));
        double haut = y + 38, petite = 84 * ZOOM;       // la place de la roulette, et du comptoir quand un résultat s'affiche
        if (attend) {
            choses(ui, comptoir, x + 2, haut + 2, SCENE - 4, haut + 2, haut + SCENE - 2);
            comptoir(g, x, haut, SCENE, "#5a4630");
        } else {
            // La roulette descend devant le comptoir ; bien après le résultat, elle remonte
            double devant = tourne ? adoucir((age - 0.3) / 0.3) : 1 - adoucir((age - RETOUR) / 0.4);
            if (devant == 0 && !tourne) choses(ui, comptoir, x + 2, haut + 2 - ROGNE, SCENE - 4, haut + 2, haut + petite - 2);
            if (devant < 1) comptoir(g, x, haut, petite, tourne ? "#5a4630" : meilleur.rarete().couleur);
            if (devant > 0) {
                Shape avant = g.getClip();
                if (devant < 1) g.clip(new java.awt.geom.Rectangle2D.Double(x, haut, LARGE, petite));
                AffineTransform t = g.getTransform();
                g.translate(x, haut - petite * (1 - devant));
                g.scale(ZOOM, ZOOM);
                roulette(ui);
                g.setTransform(t);
                g.setClip(avant);
            } else if (!tourne) {   // (surtout pas avant : on verrait le lot pendant que la caisse tremble)
                case_(ui, meilleur, x + 305, haut + 6, 59);   // ce qu'on a gagné, posé sur la caisse
            }
        }
        double bas = attend ? haut + SCENE + 6 : haut + petite + 4;
        parole(ui, x, bas, y + 251 - bas);
        ui.parDefaut();
        double l = (LARGE - 16) / 3;
        acheter(ui, "OUVRIR (100 💀)", 1, x, y + 259, l, 19, Ui.Style.PLEIN, cranes);
        acheter(ui, "×5 (500 💀)", 5, x + l + 8, y + 259, l, 17, Ui.Style.CONTOUR, cranes);
        acheter(ui, "×10 (1 000 💀)", 10, x + 2 * (l + 8), y + 259, l, 17, Ui.Style.CONTOUR, cranes);
        ui.bloc(x, y + 318, LARGE, 30, Ui.BORD);
        StringBuilder taux = new StringBuilder("Taux : ");
        for (var e : Caisse.chances().entrySet()) taux.append(taux.length() > 7 ? " · " : "").append(e.getKey().nom).append(' ').append(new java.math.BigDecimal(String.valueOf(Math.round(e.getValue() * 1000) / 1000.0)).stripTrailingZeros().toPlainString().replace('.', ',')).append(" %");
        ui.ajuste(taux.toString(), ui.cx(), y + 337, 11, false, LARGE - 20, "#aaaaaa", 0);
    }
    private static final double ROGNE = 14;   // ce qu'on cache du plafond quand le comptoir a moins de place

    /** Tout ce qu'on peut toucher dans une scène dessinée en (x, y) sur toute la largeur ; haut et bas : ce qu'on en voit. Aux flèches, il n'y a que les vrais boutons. */
    private void choses(Ui ui, SceneAndree s, double x, double y, double h, double haut, double bas) {
        if (ui.auClavier()) return;
        double k = (LARGE - 4) / SceneAndree.L, v = h / (s == comptoir ? SceneCaisse.H : SceneCafe.H);
        for (SceneAndree.Chose c : s.choses()) {
            double x0 = Math.max(x, x + c.x() * k), x1 = Math.min(x + LARGE - 4, x + (c.x() + c.l()) * k), y0 = Math.max(haut, y + c.y() * v), y1 = Math.min(bas, y + (c.y() + c.h()) * v);
            if (x1 - x0 < 4 || y1 - y0 < 4) continue;
            ui.zone(x0, y0, x1 - x0, y1 - y0, true, c.nom().isEmpty() ? this::bavarder : () -> s.toucher(c, ui.dans(x0, x1 - x0)));
        }
    }
    private static double adoucir(double v) { v = Monde.borner(v, 0, 1); return v * v * (3 - 2 * v); }
    /** Le comptoir ; dans le petit cadre, on rogne un peu du plafond et un peu du bois. */
    private void comptoir(Graphics2D g, double x, double y, double h, String bord) {
        rect(g, x, y, LARGE, h, bord);
        Shape avant = g.getClip();
        g.clip(new java.awt.geom.Rectangle2D.Double(x + 2, y + 2, LARGE - 4, h - 4));
        image(g, comptoir.image(dt, andree.parole()), x + 2, y + 2 - (h < SCENE ? ROGNE : 0), LARGE - 4, SCENE - 4);
        g.setClip(avant);
    }
    private void acheter(Ui ui, String t, int n, double x, double y, double l, double taille, Ui.Style style, int cranes) {
        boolean possible = !tourne && cranes >= Caisse.PRIX * n;
        alpha(ui.g, possible ? 1 : 0.5);
        if (possible) ui.bouton(t, x, y, l, 52, taille, style, () -> ouvrir(n));
        else {
            ui.zone(x, y, l, 52, false, null);
            if (style == Ui.Style.PLEIN) arrondi(ui.g, x, y, l, 52, 4, Ui.ROUGE); else ui.cadre(x, y, l, 52, 2, Ui.BLANC);
            ui.texte(t, x + l / 2, y + 26 + taille * 0.29, taille, style == Ui.Style.PLEIN, Ui.BLANC);
        }
        alpha(ui.g, 1);
    }

    /* ---------- La roulette ---------- */
    /** À partir de (0, 0), sur BANDE de large : c'est caisse() qui la place et l'agrandit. */
    private void roulette(Ui ui) {
        Graphics2D g = ui.g;
        final double x = 0, y = 0;
        boolean revelee = !tourne && meilleur != null;
        if (revelee) for (int i = 6; i > 0; i--) { alpha(g, 0.1); arrondi(g, x - i * 2, y - i * 2, BANDE + i * 4, 84 + i * 4, 6 + i, meilleur.rarete().couleur); }
        alpha(g, 1);
        arrondi(g, x, y, BANDE, 84, 6, revelee ? meilleur.rarete().couleur : "#444444");
        arrondi(g, x + 2, y + 2, BANDE - 4, 80, 4, "#0d0d0d");
        Shape avant = g.getClip();
        g.clip(new java.awt.geom.Rectangle2D.Double(x + 2, y + 2, BANDE - 4, 80));
        double dx = x + 6 - glissement();
        for (int i = 0; i < bande.size(); i++) {
            double cx = dx + i * CASE;
            if (cx > x + BANDE || cx < x - 80) continue;
            boolean gagnante = revelee && i == GAGNANT;
            AffineTransform t = g.getTransform();
            if (gagnante) ui.grossir(cx, y + 10, 64, 64, 1.12 + (age < 1.8 ? 0.1 * Math.abs(Math.sin(age / 0.6 * Math.PI)) : 0));
            // Ce qui vaut cher luit en passant près du trait, et celui qu'on a raté d'une case bat encore un moment
            int rang = bande.get(i).rarete().ordinal();
            double luit = rang < 3 ? 0 : tourne ? Monde.borner((age - 1.8) / 1.2, 0, 1) * Math.max(0, 1 - Math.abs(cx + 32 - BANDE / 2) / 150) : rate(i) ? Math.min(1, Math.max(0, (RETOUR - age) / 1.5)) * (0.55 + 0.45 * Math.cos(age * 7)) : 0;
            if (luit > 0) for (int k = 4; k > 0; k--) { alpha(g, 0.22 * luit); arrondi(g, cx - k * 2, y + 10 - k * 2, 64 + k * 4, 64 + k * 4, 6 + k, bande.get(i).rarete().couleur); }
            alpha(g, 1);
            case_(ui, bande.get(i), cx, y + 10, 64);
            g.setTransform(t);
        }
        Color noir = new Color(0x0d0d0d), vide = new Color(13, 13, 13, 0);   // les bords se perdent dans l'ombre
        g.setPaint(new LinearGradientPaint((float) x, 0, (float) BANDE, 0, new float[] { 0, 0.22f, 0.78f, 1 }, new Color[] { noir, vide, vide, noir }));
        rect(g, x + 2, y + 2, BANDE - 4, 80);
        for (int i = 4; i > 0; i--) { alpha(g, 0.15); rect(g, BANDE / 2 - 1.5 - i * 1.5, y + 2, 3 + i * 3, 80, "#ffe14d"); }
        alpha(g, 1);
        rect(g, BANDE / 2 - 1.5, y + 2, 3, 80, "#ffe14d");
        g.setClip(avant);
    }
    private void case_(Ui ui, Caisse.Objet o, double x, double y, double cote) {
        Graphics2D g = ui.g;
        Color c = Color.decode(o.rarete().couleur);
        arrondi(g, x, y, cote, cote, 6, "#151515");
        g.setPaint(new GradientPaint(0, (float) (y + cote), new Color(c.getRed(), c.getGreen(), c.getBlue(), 85), 0, (float) (y + cote * 0.3), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)));
        rect(g, x, y, cote, cote);
        g.setColor(c);
        trait(g, 2);
        g.draw(new java.awt.geom.RoundRectangle2D.Double(x + 1, y + 1, cote - 2, cote - 2, 10, 10));
        if (o.dechet() != null) { ui.texte(o.dechet().emoji, x + cote / 2, y + cote * 0.67, cote / 2, false, "#cccccc"); return; }
        BufferedImage img = Tenue.filtrer(o.tenue(), Tenue.sprites(o.perso(), o.tenue()).arret(), temps());
        image(g, img, x + cote / 16, y + cote / 16, cote * 7 / 8, cote * 7 / 8);
    }

    /* ---------- Le résultat ---------- */
    private void porter(Caisse.Objet o) {
        Tenue.porter(o.perso(), o.tenue());
        Progres.retirer("nouveautes", o.tenue().cle(o.perso()));
        Sauvegarde.sauver();
    }
    private static double tailleQuiTient(Graphics2D g, String t, double voulue, boolean gras, double place) { return Math.min(voulue, voulue * place / largeur(g, t, police(voulue, gras, 0))); }
    /** m : le milieu ; place : la largeur disponible. */
    private void resultat(Ui ui, double m, double place, double y) {
        Caisse.Objet o = meilleur;
        String c = o.rarete().couleur, titre = o.rarete().nom.toUpperCase() + " : " + o.nom() + (cafe ? " · " + o.perso().nom : "");
        double lb = o.nouveau() ? 92 : 0, taille = tailleQuiTient(ui.g, titre, 16, true, place - lb), l = largeur(ui.g, titre, police(taille, true, 0)), tx = m - (l + lb) / 2;
        ui.gauche(titre, tx, y + 42, taille, true, c);
        if (o.nouveau()) {
            boolean portee = Tenue.portee(o.perso()) == o.tenue(), survol = ui.zone(tx + l + 10, y + 27, 82, 20, !portee, () -> porter(o));
            if (survol && !portee) rect(ui.g, tx + l + 10, y + 27, 82, 20, Ui.BLANC); else ui.cadre(tx + l + 10, y + 27, 82, 20, 1, c);
            ui.texte(portee ? "✓ ÉQUIPÉ" : "ÉQUIPER", tx + l + 51, y + 41, 11.2, false, survol && !portee ? "#000000" : c);
        }
        paragraphe(ui.g, o.dechet() != null ? o.dechet().texte : cafe ? o.doublon() ? "Vous aviez déjà tout. Beau joueur, Monsieur Andrée rend " + Caisse.GRAINS_RENDUS + " grains." : o.tenue().texte() : o.doublon() ? "Skin pour " + o.perso().nom + "… que vous aviez déjà. Compensation : " + Caisse.DOUBLON + " 💀. Quelle générosité." : "Nouveau skin pour " + o.perso().nom + " !",
            m, y + 62, place, 17, police(13.6, false, 0), c, 0);
    }
    private void lot(Ui ui, double m, double place, double y) {
        String c = meilleur.rarete().couleur;
        List<String> rangs = new ArrayList<>();
        for (int i = Rarete.values().length - 1; i >= 0; i--) { Rarete r = Rarete.values()[i]; long n = lot.stream().filter(o -> o.rarete() == r).count(); if (n > 0) rangs.add(r.nom + " ×" + n); }
        String gagnes = String.join(" · ", rangs);
        ui.texte(gagnes, m, y + 14, tailleQuiTient(ui.g, gagnes, 16, true, place), true, c);
        long nouveaux = lot.stream().filter(Caisse.Objet::nouveau).count(), doublons = lot.stream().filter(Caisse.Objet::doublon).count();
        String bilan = (nouveaux > 0 ? nouveaux + " nouveau(x) : clique pour équiper · " : "0 nouveau skin · ") + doublons + " doublon(s) : +" + doublons * Caisse.DOUBLON + " 💀";
        ui.texte(bilan, m, y + 31, tailleQuiTient(ui.g, bilan, 13, false, place), false, c);
        List<Caisse.Objet> tries = new ArrayList<>(lot);
        tries.sort(Comparator.comparing(Caisse.Objet::rarete).reversed());
        double cote = 46, cx = m - (tries.size() * (cote + 6) - 6) / 2;
        for (Caisse.Objet o : tries) {
            boolean survol = ui.zone(cx, y + 40, cote, cote, o.nouveau(), () -> porter(o));
            AffineTransform t = ui.g.getTransform();
            if (survol && o.nouveau()) ui.grossir(cx, y + 40, cote, cote, 1.08);
            alpha(ui.g, o.doublon() ? 0.4 : 1);
            case_(ui, o, cx, y + 40, cote);
            alpha(ui.g, 1);
            if (o.nouveau() && Tenue.portee(o.perso()) == o.tenue()) ui.cadre(cx - 2, y + 38, cote + 4, cote + 4, 2, Ui.BLANC);
            ui.g.setTransform(t);
            cx += cote + 6;
        }
    }
}
