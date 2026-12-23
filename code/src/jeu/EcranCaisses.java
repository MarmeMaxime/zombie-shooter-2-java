package jeu;

import static jeu.Dessin.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

/** La boutique de Monsieur Andrée : la roulette, le résultat, et les effets qui vont avec. */
class EcranCaisses extends Menu {
    private static final double DUREE = 4.2, CASE = 72, RETOUR = 8;   // RETOUR : quand le comptoir revient, après un résultat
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

    EcranCaisses(Fenetre f) {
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
    void onglet(boolean reserve) {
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
    private void echanger(int n) {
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

    void ouvrir(int n) {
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
    private double glissement() { return bande.isEmpty() ? 0 : (GAGNANT * CASE - 298 + CASE / 2 + 4 + decalage) * (tourne ? freiner(Math.min(1, age / DUREE)) : 1); }

    @Override public void dessiner(Ui ui) {
        age += dt;
        tremble = Math.max(0, tremble - dt);
        if (tourne) {
            int k = (int) Math.floor((298 + glissement() - 4) / CASE);
            if (!cafe && k != derniereCase) { derniereCase = k; Son.effet("caisse-tick", 1 + 0.6 * Math.min(1, age / DUREE)); }
            if (age >= (cafe ? SceneCafe.OUVERTURE : DUREE)) reveler();
        } else if (meilleur != null) {
            if (age >= 2.6 && age - dt < 2.6) Son.ambiance(musique());   // une fois la fanfare passée
            if (niveau >= 4 && repliques == 0 && age > 0.7) { repliques = 1; trembler(3); }
            if (niveau >= 5 && repliques == 1 && age > 1.4) { repliques = 2; trembler(4); lancerConfettis(80, "#ff2e4d", "#ff9a1a", "#ffe14d", "#4ad060", "#3a8dff", "#b04aff", "#3cf0ff"); }
        }
        Graphics2D g = ui.g;
        ui.voile(0, 0, 0, 0.9);
        if (tremble > 0) g.translate(forceTremble * Math.sin(temps() * 70) * tremble / dureeTremble, forceTremble * 0.6 * Math.cos(temps() * 83) * tremble / dureeTremble);
        int cranes = Progres.compte("cranes");
        double x = ui.cx() - 300, y;
        if (cafe) {
            y = ui.carte(640, 393, " ", 23, 19.2, "#d89a48", "#f0c078", "#333333");
            g.setPaint(new GradientPaint(0, (float) y, new Color(0x24160e), 0, (float) y + 393, new Color(0x150c07)));
            rect(g, x - 18, y + 4, 636, 387);
            texte(g, "RÉSERVE DU TORRÉFACTEUR", ui.cx(), y + 23, police(19.2, true, 2), "#f0c078", 0, null);
        } else y = ui.carte(640, 393, "CAISSE DE RAVITAILLEMENT DOUTEUSE", 23, 19.2, Ui.ROUGE, Ui.ROUGE, "#333333");
        rect(g, x, y + 63.7, 600, 2, cafe ? "#8a5a2c" : "#444444");
        boolean reserve = Caisse.cafeOuvert() || Vertige.sousCafe();   // (l'antidote reste toujours à portée)
        languette(ui, "Caisse douteuse", "caisse", x, y + 33, 158.9, !cafe, reserve, () -> onglet(false));
        if (reserve) languette(ui, "Réserve du torréfacteur", "sac", x + 165, y + 33, 215, cafe, true, () -> onglet(true));
        // Les soldes, à droite des onglets : écrits plus petit si leurs nombres sont trop longs
        double droite = x + 598, place = droite - (reserve ? x + 390 : x + 170) - (reserve ? 40 : 0);
        String solde = EcranStats.nombre(cranes) + " 💀", grains = reserve ? EcranStats.nombre(Progres.compte("grains")) : "";
        double t = Math.min(16, 16 * place / (largeur(g, solde, police(16, true, 0)) + largeur(g, grains, police(16, true, 0))));
        if (reserve) {
            image(g, Images.une("boutique/grain"), droite - 18, y + 41, 17.5, 16);
            ui.droite(grains, droite - 23, y + 55, t, true, "#ffb04a");
            droite -= 40 + largeur(g, grains, police(t, true, 0));
        }
        ui.droite(solde, droite, y + 55, t, true, "#ffb04a");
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
        boolean survol = cliquable && ui.zone(x, y, l, 30.7, !actif, action) && !actif;
        rect(ui.g, x, y, l, 30.7, actif ? "#ff9a1a" : "#444444");
        rect(ui.g, x + 2, y + 2, l - 4, 28.7, actif ? "#2a1c0c" : survol ? "#333333" : "#151515");
        image(ui.g, Images.une("boutique/" + icone), x + 13, y + 8, icone.equals("sac") ? 18.3 : 19.7, 16);
        ui.gauche(t, x + 39, y + 21, 12, false, actif ? "#ffb04a" : survol ? Ui.BLANC : "#999999");
    }
    private void parole(Ui ui, double x, double y, double h) {
        if (andree.parle()) { ui.zone(x, y, 600, h, !tourne, this::bavarder); andree.dessiner(ui, x, y, h, dt); }
        else if (cafe && !lot.isEmpty()) resultat(ui, ui.cx(), 590, y + (h - 90) / 2 - 9);
        else if (!lot.isEmpty()) {   // son portrait réagit, à gauche du résultat
            andree.portrait().humeur(humeur());
            ui.zone(x, y + 11, 68, 68, !tourne, this::bavarder);
            andree.portrait(ui, x, y + 11, 68, dt);
            if (lot.size() == 1) resultat(ui, x + 339, 518, y); else lot(ui, x + 339, 518, y);
        }
    }

    /* ---------- L'onglet de la réserve ---------- */
    private void reserve(Ui ui, double x, double y, int cranes) {
        Graphics2D g = ui.g;
        arrondi(g, x, y + 71.7, 600, 96, 6, "#8a5a2c");
        if (!tourne) choses(ui, scene, x + 2, y + 73.7, 92, y + 73.7, y + 165.7);
        image(g, scene.image(dt, andree.parole()), x + 2, y + 73.7, 596, 92);
        var chances = Caisse.chancesCafe();
        double cx = 8;
        for (var e : chances.entrySet()) cx -= largeur(g, chance(e), police(12, true, 0)) + 30;
        cx = ui.cx() + cx / 2;
        for (var e : chances.entrySet()) {
            double l = largeur(g, chance(e), police(12, true, 0)) + 22;
            arrondi(g, cx, y + 173.7, l, 19.7, 10, e.getKey().couleur);
            arrondi(g, cx + 1, y + 174.7, l - 2, 17.7, 9, "#120b08");
            ui.texte(chance(e), cx + l / 2, y + 187.5, 12, true, e.getKey().couleur);
            cx += l + 8;
        }
        parole(ui, x, y + 195.3, 54);

        int grains = Progres.compte("grains"), max = cranes / Caisse.CRANES_PAR_GRAIN;
        boolean pret = !tourne && grains >= Caisse.GRAINS_PRIX;
        ui.parDefaut();
        boolean survol = ui.zone(x, y + 253.3, 600, 33.3, pret, this::moudre) && pret;
        alpha(g, pret ? 1 : 0.5);
        rect(g, x, y + 253.3, 600, 33.3, survol ? "#ffd890" : "#d89a48");
        rect(g, x + 2, y + 255.3, 596, 29.3, "#2a180c");
        g.setPaint(new GradientPaint(0, (float) y + 255, new Color(0xb87838), 0, (float) y + 284, new Color(0x7a4820)));
        rect(g, x + 2, y + 255.3, 596 * Math.min(1, grains / (double) Caisse.GRAINS_PRIX), 29.3);
        avecGrain(ui, "MOUDRE " + EcranStats.nombre(grains) + " / " + Caisse.GRAINS_PRIX, ui.cx(), y + 275, true, survol ? Ui.BLANC : "#ffe0a8");
        alpha(g, 1);
        petit(ui, x, y + 292.7, !tourne && max >= 1, Ui.BLANC, "", () -> echanger(1));
        alpha(g, !tourne && max >= 1 ? 1 : 0.5);
        avecGrain(ui, "1 000 💀 → 1", x + 97.3, y + 320, false, Ui.BLANC);
        alpha(g, 1);
        petit(ui, x + 202.7, y + 292.7, !tourne && max >= 2, Ui.BLANC, max < 2 ? "Tout échanger" : "Tout échanger (" + EcranStats.nombre(max) + " grains)", () -> echanger(Progres.compte("cranes") / Caisse.CRANES_PAR_GRAIN));
        petit(ui, x + 405.4, y + 292.7, !tourne, "#b070ff", Vertige.sousCafe() ? "🧪 L'antidote, vite" : "☕ Et ce café bizarre ?", this::bizarre);
        portes(ui, x, y + 345);
    }
    private static String chance(Map.Entry<Rarete, Double> e) { return e.getKey().nom + " " + String.format("%.1f", e.getValue()).replaceAll("[.,]0$", "").replace('.', ',') + " %"; }
    private void avecGrain(Ui ui, String t, double cx, double y, boolean gras, String c) {
        double l = largeur(ui.g, t, police(14.4, gras, 0)) + 24;
        ui.gauche(t, cx - l / 2, y, 14.4, gras, c);
        image(ui.g, Images.une("boutique/grain"), cx + l / 2 - 17, y - 13, 17.5, 16);
    }
    private void petit(Ui ui, double x, double y, boolean actif, String bord, String t, Runnable action) {
        boolean survol = ui.zone(x, y, 194.6, 44, actif, action) && actif;
        alpha(ui.g, actif ? 1 : 0.5);
        if (survol) rect(ui.g, x, y, 194.6, 44, "#4a3a2c");
        ui.cadre(x, y, 194.6, 44, 2, bord);
        int n = lignes(ui.g, t, 178, police(14.4, false, 0));
        if (!t.isEmpty()) paragraphe(ui.g, t, x + 97.3, y + 27 - (n - 1) * 8.5, 178, 17, police(14.4, false, 0), bord.equals(Ui.BLANC) ? Ui.BLANC : "#dcb8ff", 0);
        alpha(ui.g, 1);
    }
    private void portes(Ui ui, double x, double y) {
        ui.bouton("VESTIAIRE", x, y, 296, 32.3, 14.4, Ui.Style.CONTOUR, () -> { if (!tourne) f.montrer(new EcranVestiaire(f, this)); });
        if (!tourne && Progres.liste("nouveautes").stream().anyMatch(n -> !n.startsWith("monstre:"))) ui.pastille(x + 296, y, temps());
        ui.bouton("RETOUR", x + 304, y, 296, 32.3, 14.4, Ui.Style.CONTOUR, this::retour);
    }

    /* ---------- L'onglet de la caisse ---------- */
    private void caisse(Ui ui, double x, double y, int cranes) {
        Graphics2D g = ui.g;
        boolean attend = !tourne && meilleur == null;   // rien ne s'ouvre : on voit le comptoir en entier
        if (tourne) andree.portrait().tendre(Math.min(1, Math.max(0, (age - 1.6) / 2)));
        if (attend) {
            choses(ui, comptoir, x + 2, y + 73.7, 107, y + 73.7, y + 180.7);
            comptoir(g, x, y + 71.7, 111, "#5a4630");
        } else {
            // La roulette descend devant le comptoir ; bien après le résultat, elle remonte
            double devant = tourne ? adoucir((age - 0.3) / 0.3) : 1 - adoucir((age - RETOUR) / 0.4);
            if (devant == 0 && !tourne) choses(ui, comptoir, x + 2, y + 61.7, 107, y + 73.7, y + 153.7);
            if (devant < 1) comptoir(g, x, y + 71.7, 84, tourne ? "#5a4630" : meilleur.rarete().couleur);
            if (devant > 0) {
                Shape avant = g.getClip();
                if (devant < 1) g.clip(new java.awt.geom.Rectangle2D.Double(x, y + 71.7, 600, 84));
                roulette(ui, x, y + 71.7 - 84 * (1 - devant));
                g.setClip(avant);
            } else if (!tourne) {   // (surtout pas avant : on verrait le lot pendant que la caisse tremble)
                case_(ui, meilleur, x + 238, y + 77, 46);   // ce qu'on a gagné, posé sur la caisse
            }
        }
        parole(ui, x, y + (attend ? 188.7 : 163.7), attend ? 62 : 90);
        ui.parDefaut();
        acheter(ui, "OUVRIR (100 💀)", 1, x, y + 257.7, 192, 17.6, Ui.Style.PLEIN, cranes);
        acheter(ui, "×5 (500 💀)", 5, x + 200, y + 257.7, 196, 14.4, Ui.Style.CONTOUR, cranes);
        acheter(ui, "×10 (1 000 💀)", 10, x + 404, y + 257.7, 196, 14.4, Ui.Style.CONTOUR, cranes);
        portes(ui, x, y + 300);
        boolean survol = ui.zone(x, y + 338.3, 600, 27.7, true, () -> { if (!tourne) f.montrer(new EcranPremium(f, this)); });
        if (survol) rect(g, x, y + 338.3, 600, 27.7, "#3cff7a");
        else { couleur(g, "#3cff7a"); g.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 3, 2 }, 0)); g.draw(new java.awt.geom.Rectangle2D.Double(x + 0.5, y + 338.8, 599, 26.7)); }
        ui.texte("💳 BOUTIQUE PREMIUM", ui.cx(), y + 356.5, 12.8, false, survol ? "#000000" : "#3cff7a");
        StringBuilder taux = new StringBuilder("Taux : ");
        for (var e : Caisse.chances().entrySet()) taux.append(taux.length() > 7 ? " · " : "").append(e.getKey().nom).append(' ').append(new java.math.BigDecimal(String.valueOf(Math.round(e.getValue() * 1000) / 1000.0)).stripTrailingZeros().toPlainString().replace('.', ',')).append(" %");
        ui.texte(taux.toString(), ui.cx(), y + 378, 8.8, false, "#666666");
    }

    /** Tout ce qu'on peut toucher dans une scène dessinée en (x, y) sur 596 de large ; haut et bas : ce qu'on en voit. Aux flèches, il n'y a que les vrais boutons. */
    private void choses(Ui ui, SceneAndree s, double x, double y, double h, double haut, double bas) {
        if (ui.auClavier()) return;
        double k = 596.0 / SceneAndree.L, v = h / (s == comptoir ? SceneCaisse.H : SceneCafe.H);
        for (SceneAndree.Chose c : s.choses()) {
            double x0 = Math.max(x, x + c.x() * k), x1 = Math.min(x + 596, x + (c.x() + c.l()) * k), y0 = Math.max(haut, y + c.y() * v), y1 = Math.min(bas, y + (c.y() + c.h()) * v);
            if (x1 - x0 < 4 || y1 - y0 < 4) continue;
            ui.zone(x0, y0, x1 - x0, y1 - y0, true, c.nom().isEmpty() ? this::bavarder : () -> s.toucher(c, ui.dans(x0, x1 - x0)));
        }
    }
    private static double adoucir(double v) { v = Monde.borner(v, 0, 1); return v * v * (3 - 2 * v); }
    /** Le comptoir ; dans le petit cadre, on rogne un peu du plafond et un peu du bois. */
    private void comptoir(Graphics2D g, double x, double y, double h, String bord) {
        arrondi(g, x, y, 600, h, 6, bord);
        Shape avant = g.getClip();
        g.clip(new java.awt.geom.Rectangle2D.Double(x + 2, y + 2, 596, h - 4));
        image(g, comptoir.image(dt, andree.parole()), x + 2, y + 2 - (h < 109 ? 12 : 0), 596, 107);
        g.setClip(avant);
    }
    private void acheter(Ui ui, String t, int n, double x, double y, double l, double taille, Ui.Style style, int cranes) {
        boolean possible = !tourne && cranes >= Caisse.PRIX * n;
        alpha(ui.g, possible ? 1 : 0.5);
        if (possible) ui.bouton(t, x, y, l, 36.3, taille, style, () -> ouvrir(n));
        else {
            ui.zone(x, y, l, 36.3, false, null);
            if (style == Ui.Style.PLEIN) arrondi(ui.g, x, y, l, 36.3, 4, Ui.ROUGE); else ui.cadre(x, y, l, 36.3, 2, Ui.BLANC);
            ui.texte(t, x + l / 2, y + 18 + taille * 0.29, taille, style == Ui.Style.PLEIN, Ui.BLANC);
        }
        alpha(ui.g, 1);
    }

    /* ---------- La roulette ---------- */
    private void roulette(Ui ui, double x, double y) {
        Graphics2D g = ui.g;
        boolean revelee = !tourne && meilleur != null;
        if (revelee) for (int i = 6; i > 0; i--) { alpha(g, 0.1); arrondi(g, x - i * 2, y - i * 2, 600 + i * 4, 84 + i * 4, 6 + i, meilleur.rarete().couleur); }
        alpha(g, 1);
        arrondi(g, x, y, 600, 84, 6, revelee ? meilleur.rarete().couleur : "#444444");
        arrondi(g, x + 2, y + 2, 596, 80, 4, "#0d0d0d");
        Shape avant = g.getClip();
        g.clip(new java.awt.geom.Rectangle2D.Double(x + 2, y + 2, 596, 80));
        double dx = x + 6 - glissement();
        for (int i = 0; i < bande.size(); i++) {
            double cx = dx + i * CASE;
            if (cx > x + 600 || cx < x - 80) continue;
            boolean gagnante = revelee && i == GAGNANT;
            AffineTransform t = g.getTransform();
            if (gagnante) ui.grossir(cx, y + 10, 64, 64, 1.12 + (age < 1.8 ? 0.1 * Math.abs(Math.sin(age / 0.6 * Math.PI)) : 0));
            // Ce qui vaut cher luit en passant près du trait, et celui qu'on a raté d'une case bat encore un moment
            int rang = bande.get(i).rarete().ordinal();
            double luit = rang < 3 ? 0 : tourne ? Monde.borner((age - 1.8) / 1.2, 0, 1) * Math.max(0, 1 - Math.abs(cx + 32 - ui.cx()) / 150) : rate(i) ? Math.min(1, Math.max(0, (RETOUR - age) / 1.5)) * (0.55 + 0.45 * Math.cos(age * 7)) : 0;
            if (luit > 0) for (int k = 4; k > 0; k--) { alpha(g, 0.22 * luit); arrondi(g, cx - k * 2, y + 10 - k * 2, 64 + k * 4, 64 + k * 4, 6 + k, bande.get(i).rarete().couleur); }
            alpha(g, 1);
            case_(ui, bande.get(i), cx, y + 10, 64);
            g.setTransform(t);
        }
        Color noir = new Color(0x0d0d0d), vide = new Color(13, 13, 13, 0);   // les bords se perdent dans l'ombre
        g.setPaint(new LinearGradientPaint((float) x, 0, (float) x + 600, 0, new float[] { 0, 0.22f, 0.78f, 1 }, new Color[] { noir, vide, vide, noir }));
        rect(g, x + 2, y + 2, 596, 80);
        for (int i = 4; i > 0; i--) { alpha(g, 0.15); rect(g, ui.cx() - 1.5 - i * 1.5, y + 2, 3 + i * 3, 80, "#ffe14d"); }
        alpha(g, 1);
        rect(g, ui.cx() - 1.5, y + 2, 3, 80, "#ffe14d");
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
