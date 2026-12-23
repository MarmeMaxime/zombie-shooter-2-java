package jeu;

import static jeu.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.List;

/** La boxe sur le ring de Gégé, à deux ou en solo contre un Bot : les règles sont dans Combat, ici les manches, ce qu'on voit et ce qu'on entend. */
final class BoxeADeux extends Duo implements Combat.Suites {
    static final int POUR_GAGNER = 2;
    static final String[] SOLO = { "TOI", "BOT" };
    private static final double ECH = 2.25, SOL = Ring.SOL, ECART = 50, ANNONCE = 1.5, APRES = 2.8;
    private enum Phase { ANNONCE, COMBAT, APRES, FINI }

    private final Bot bot;                 // celui d'en face, ou null à deux
    private final int[] victoires;         // les combats gagnés, tant qu'on enchaîne les revanches
    final int[] manches = new int[2];
    private final int[] coups = new int[2], esquives = new int[2], contres = new int[2];
    private final Regle regle = new Regle() { @Override boolean toutSeule() { return true; } @Override String hud() { return ""; } };
    private final double[] axeAvant = new double[2];
    private final boolean[] tirAvant = new boolean[2];
    private Ring ring;
    private Combat combat;
    private Phase phase = Phase.ANNONCE;
    private int numero = 1;
    private double t, age, arret, choc;
    private int cogneur;                   // celui qui vient de placer son uppercut

    BoxeADeux(List<Perso> equipe) { this(equipe, new int[2], false, null); }
    private BoxeADeux(List<Perso> equipe, int[] victoires, boolean hardcore, Bot bot) { super(equipe, hardcore, false); this.victoires = victoires; this.bot = bot; }
    static BoxeADeux solo(List<Perso> equipe, boolean hardcore) { return new BoxeADeux(equipe, new int[2], hardcore, new Bot(hardcore, new java.util.Random())); }
    boolean solo() { return bot != null; }
    /** Comment s'appelle ce côté du ring. */
    String nom(int i) { return solo() ? SOLO[i] : "JOUEUR " + (i + 1); }

    /** Ceux du camp qui savent boxer : il leur faut leurs images. */
    private static List<Perso> camp() { return java.util.Arrays.stream(Perso.values()).filter(q -> Campagne.debloque(q) && BoxeADeux.class.getResource("/persos/" + q.name().toLowerCase() + "/boxe/garde1.png") != null).toList(); }
    static boolean possible() { return !camp().isEmpty(); }
    private static String cle(boolean solo) { return solo ? "boxe.solo" : "boxe.persos"; }
    /** Les deux boxeurs choisis, gardés d'une fois sur l'autre. */
    static List<Perso> boxeurs(boolean solo) {
        List<Perso> camp = camp(), l = new java.util.ArrayList<>();
        for (String n : Sauvegarde.lire(cle(solo), "").split(",")) for (Perso q : camp) if (q.name().equals(n) && l.size() < 2) l.add(q);
        while (l.size() < 2) l.add(camp.getFirst());
        return l;
    }
    static boolean choix() { return camp().size() > 1; }
    static void choisir(boolean solo, int joueur, int sens) {
        List<Perso> camp = camp(), l = boxeurs(solo);
        l.set(joueur, camp.get(Math.floorMod(camp.indexOf(l.get(joueur)) + sens, camp.size())));
        Sauvegarde.ecrire(cle(solo), l.get(0).name() + "," + l.get(1).name());
    }

    @Override BoxeADeux nouveau() { return new BoxeADeux(equipe, victoires, hardcore, solo() ? new Bot(hardcore, new java.util.Random()) : null); }
    @Override Duo avec(boolean hardcore) { return solo() ? solo(equipe, hardcore) : nouveau(); }
    @Override String musique() { return hardcore ? "hardcore" : "normal"; }
    @Override String decor() { return "arene"; }
    @Override Regle regle() { return regle; }
    @Override boolean sansRecompense() { return true; }
    @Override boolean sansAchat() { return true; }
    @Override boolean train() { return false; }
    @Override void garder() { }
    @Override String record() { return ""; }
    @Override void demarrer() { p.suivi.actif = false; ring = new Ring(); manche(0, 0); }

    Combat combat() { return combat; }
    boolean enCombat() { return phase == Phase.COMBAT; }
    int victoires(int i) { return victoires[i]; }
    int vainqueur() { return manches[0] >= POUR_GAGNER ? 0 : manches[1] >= POUR_GAGNER ? 1 : -1; }
    int coups(int i) { return coups[i]; }
    int esquives(int i) { return esquives[i]; }
    int contres(int i) { return contres[i]; }
    @Override String titreFin() { return !solo() ? "JOUEUR " + (vainqueur() + 1) + " GAGNE !" : vainqueur() == 0 ? "TU GAGNES !" : "LE BOT GAGNE !"; }

    private void passer(Phase q) { phase = q; age = 0; }
    /** Chacun garde sa jauge d'une manche à l'autre. */
    private void manche(double jauge1, double jauge2) {
        combat = new Combat(this, jauge1, jauge2);
        if (bot != null) bot.oublier();
        passer(Phase.ANNONCE);
        ring.mot("MANCHE " + numero, Monde.largeur / 2, 190, "#ffd060", 26, ANNONCE - 0.1);
    }

    /* ---------- Les commandes ---------- */
    static String action(Commande c) {
        return switch (c) { case HAUT -> "Esquiver"; case BAS -> "Se garder"; case TIR -> "Coup rapide"; case VIE -> "Coup lourd"; default -> "Uppercut"; };
    }
    static final Commande[] ACTIONS = { Commande.TIR, Commande.VIE, Commande.HAUT, Commande.BAS, Commande.POUVOIR };
    /** Un appui est un ordre ; la garde, elle, se tient (Joueur.bas). */
    @Override boolean commande(Joueur j, Commande c, boolean appui) {
        if (c == Commande.BAS) return false;
        if (appui && phase == Phase.COMBAT) combat.ordonner(p.joueurs.indexOf(j), switch (c) {
            case HAUT -> Combat.Ordre.ESQUIVE; case TIR -> Combat.Ordre.RAPIDE; case VIE -> Combat.Ordre.LOURD; default -> Combat.Ordre.UPPERCUT; });
        return true;
    }
    /** La manette n'a pas d'appuis pour le stick et la gâchette : on regarde quand ils bougent. */
    private void manette(int i) {
        Joueur j = p.joueurs.get(i);
        if (j.axe < -0.5 && axeAvant[i] >= -0.5) commande(j, Commande.HAUT, true);
        if (j.tirManette && !tirAvant[i]) commande(j, Commande.TIR, true);
        axeAvant[i] = j.axe;
        tirAvant[i] = j.tirManette;
        combat.b[i].garde = j.bas || j.axe > 0.5;
    }

    private int humains() { return solo() ? 1 : 2; }

    /* ---------- Le déroulement ---------- */
    @Override void maj(double dt) {
        t += dt;
        age += dt;
        choc = Math.max(0, choc - dt);
        for (int i = 0; i < humains(); i++) manette(i);
        ring.maj(dt);
        switch (phase) {
            case ANNONCE -> {
                if (age < ANNONCE) return;
                passer(Phase.COMBAT);
                Son.effet("cloche");
                ring.mot("COMBAT !", Monde.largeur / 2, 190, "#ffd060", 26, 0.9);
            }
            case COMBAT -> {
                if ((arret -= dt) > 0) return;     // un gros coup fige tout un instant
                if (bot != null) bot.jouer(combat, 1, dt);
                combat.maj(dt);
                if (combat.fini) finManche();
            }
            case APRES -> {
                combat.maj(dt);
                if (age < APRES) return;
                if (vainqueur() < 0) { numero++; manche(combat.b[0].jauge, combat.b[1].jauge); return; }
                victoires[vainqueur()]++;
                passer(Phase.FINI);
                p.enCours = false;
            }
            case FINI -> { }
        }
    }
    private void finManche() {
        int v = combat.vainqueur();
        if (v >= 0) manches[v]++;
        passer(Phase.APRES);
        Son.effet("cloche");
        Son.effet("foule");
        ring.chauffer(1);
        ring.mot(v < 0 ? "DOUBLE K.-O. !" : "K.-O. !", Monde.largeur / 2, 245, v < 0 ? "#ffffff" : COULEURS[v], 30, APRES - 0.3);
        if (v < 0) ring.mot("La manche est à refaire", Monde.largeur / 2, 271, "#ffffff", 13, APRES - 0.3);
    }

    /* ---------- Ce que donne un coup ---------- */
    /** Où est sa tête : à gauche pour le premier, à droite pour le second. */
    private double visage(int i) { return Monde.largeur / 2 + cote(i) * (ECART - 6); }
    private static int cote(int i) { return i == 0 ? -1 : 1; }
    @Override public void lance(int qui, Combat.Ordre o) {
        if (o == Combat.Ordre.ESQUIVE) Son.effet("esquive");
        if (o == Combat.Ordre.UPPERCUT) Son.effet("pouvoirPret");
    }
    @Override public void touche(int qui, Combat.Coup c, int degats, boolean contre) {
        boolean gros = contre || c != Combat.Coup.RAPIDE;
        double x = visage(qui), y = SOL - 122;
        coups[1 - qui]++;
        arret = Math.max(arret, c == Combat.Coup.UPPERCUT ? 0.12 : gros ? 0.07 : 0);
        Son.effet(gros ? "coupFort" : "coupPoing");
        Manette.vibrer(gros ? 1 : 0.5, 120);
        ring.eclat(x, y, gros);
        ring.mot("-" + degats, x + cote(qui) * 26, y - 6, contre ? "#ffd060" : "#ffffff", gros ? 17 : 13, 0.9);
        if (contre) { contres[1 - qui]++; ring.mot("CONTRE !", x, y - 40, "#ffd060", 16, 1); }
        ring.chauffer(gros ? 0.25 : 0.08);
        if (gros) p.secouer(c == Combat.Coup.UPPERCUT ? 4 : 2);
        if (c == Combat.Coup.UPPERCUT) { choc = 0.5; cogneur = 1 - qui; if (equipe.get(cogneur) == Perso.MIRA) Son.effet(teto() ? "artifice" : "explosion"); if (equipe.get(cogneur) == Perso.LASSIE) Son.effet("foudreImpact"); if (!contre) ring.mot("UPPERCUT !", x, y - 40, "#ffb040", 16, 1); }
    }
    @Override public void bloque(int qui) {
        Son.effet("coupBloque");
        ring.mot("BLOQUÉ", visage(qui) + cote(qui) * 10, SOL - 140, "#b8b8c0", 11, 0.6);
    }
    @Override public void casse(int qui) {
        Son.effet("coupFort");
        ring.mot("GARDE CASSÉE !", visage(qui) + cote(qui) * 20, SOL - 162, "#ff6a5a", 15, 1);
        ring.chauffer(0.2);
    }
    @Override public void feinte(int qui) {
        Son.effet("esquive");
        ring.mot("FEINTE", visage(qui) + cote(qui) * 10, SOL - 150, "#b8b8c0", 11, 0.6);
    }
    @Override public void esquive(int qui, Combat.Coup c) {
        esquives[qui]++;
        ring.mot("ESQUIVÉ !", visage(qui) + cote(qui) * 40, SOL - 140, "#7aff9a", 14, 0.8);
        ring.chauffer(0.12);
    }

    /* ---------- Dessin ---------- */
    private BufferedImage image(Combat.Boxeur q, Perso perso, Tenue tenue) {
        boolean avant = q.etat == Combat.Etat.FRAPPE && q.age < q.coup.impact;
        String nom = switch (q.etat) {
            case FRAPPE -> switch (q.coup) {
                case RAPIDE -> (q.droite ? "jab" : "direct") + (avant ? 1 : q.age < q.coup.impact + 0.1 ? 2 : 1);
                case LOURD -> avant ? q.age < q.coup.impact - 0.08 ? "uppercut1" : "direct1" : q.age < q.coup.impact + 0.16 ? "direct2" : "direct1";
                case UPPERCUT -> avant ? q.age < q.coup.impact - 0.08 ? "uppercut1" : "uppercut2" : "uppercut3";
            };
            case GARDE -> "esquive2";
            case ESQUIVE -> q.age < 0.05 ? "esquive1" : "esquive2";
            case DECOUVERT, OUVERT, SONNE -> "touche";
            case KO -> "ko";
            case VICTOIRE -> "victoire";
            case REPOS -> "garde" + (1 + (int) (t * 6) % 4);
        };
        return Images.une(dossier(perso, tenue) + nom);
    }
    /** Un boxeur dans la tenue qu'il porte, sur sa toile de 80 sur 80 : filtre et armure qui brille compris. */
    static void habille(Graphics2D g, Tenue tenue, BufferedImage img, boolean debout, double x, double y, double l, double h, double t) {
        boolean prototype = tenue != null && tenue.id().equals("soldat_prototype"), celeste = tenue != null && tenue.id().equals("lassie_celeste");
        AffineTransform droit = g.getTransform();
        g.translate(x, y);
        g.scale(1, h / l);                                             // (quand il se baisse, ses lumières se tassent avec lui)
        if (celeste) Celeste.etoileFilante(g, l * 3 / 80, l * 8 / 80, l * 64 / 80, t);
        BufferedImage f = prototype ? Prototype.charger(img, t * 0.8, 0) : celeste && debout ? Celeste.onduler(img, t) : Tenue.filtrer(tenue, img, t);
        Dessin.image(g, f, 0, 0, l, l);
        if (prototype) Prototype.visiere(g, img, 0, 0, l, t, 0);
        if (celeste) Tenue.etoiles(g, f, 0, 0, l, 0, t);
        g.setTransform(droit);
    }
    static BufferedImage enGarde(Perso perso) { return Images.une(dossier(perso, Tenue.portee(perso)) + "garde1"); }
    /** Ses images de boxe ; une tenue qui n'en a pas laisse la place à la tenue d'origine. */
    private static String dossier(Perso perso, Tenue tenue) {
        String d = Tenue.dossier(perso, tenue) + "boxe/";
        return Images.existe(d + "garde1") ? d : Tenue.dossier(perso, null) + "boxe/";
    }
    /** De combien il s'avance (ou recule, en négatif) vers l'autre. */
    private static double elan(Combat.Boxeur q) {
        return switch (q.etat) {
            case FRAPPE -> {
                double recul = q.coup == Combat.Coup.RAPIDE ? -5 : q.coup == Combat.Coup.LOURD ? -20 : -12, prepare = q.coup.impact - 0.08;
                if (q.age < prepare) yield recul * Math.sin(Math.PI / 2 * q.age / prepare);
                if (q.age < q.coup.impact) yield recul + (16 - recul) * (q.age - prepare) / 0.08;
                yield 16 * Math.max(0, 1 - (q.age - q.coup.impact) / 0.25);
            }
            case ESQUIVE -> -46 * Math.sin(Math.PI / 2 * Math.min(1, q.age / 0.09));
            case DECOUVERT -> -46 * (1 - q.avance());
            case SONNE -> -20 * (1 - q.avance());
            case OUVERT -> 14;
            case KO -> -22;
            default -> 0;
        };
    }
    /** Il plonge sous le coup, ou se tasse derrière ses poings. */
    private static double baisse(Combat.Boxeur q) {
        return q.etat == Combat.Etat.ESQUIVE ? 14 * Math.sin(Math.PI / 2 * Math.min(1, q.age / 0.09)) : q.etat == Combat.Etat.DECOUVERT ? 14 * (1 - q.avance()) : 0;
    }
    /** Le second est le premier dans un miroir : ses effets aussi. */
    private void boxeur(Graphics2D g, int i) {
        Combat.Boxeur q = combat.b[i];
        double cx = Monde.largeur / 2, x = cx - ECART + elan(q), bas = baisse(q);
        AffineTransform droit = g.getTransform();
        if (i == 1) { g.translate(2 * cx, 0); g.scale(-1, 1); }
        g.setColor(new java.awt.Color(Integer.parseInt(COULEURS[i].substring(1), 16) | 0x99000000, true));
        ovale(g, x - 4, SOL, 44, 9);
        teinte(g, 0, 0.45); ovale(g, x - 4, SOL, 38, 6.5);
        if (q.etat == Combat.Etat.FRAPPE && q.coup == Combat.Coup.UPPERCUT && q.age < q.coup.impact) for (int k = 0; k < 7; k++) {   // il se charge : on doit le voir venir
            double h = (t * 90 + k * 23) % 90;
            alpha(g, 0.8 * (1 - h / 90)); pave(g, x - 42 + k * 13, SOL - h, 4, 12, k % 2 == 0 ? "#ffd060" : "#ff8a2a");
        }
        alpha(g, 1);
        Tenue tenue = Tenue.portee(equipe.get(i));
        habille(g, tenue, image(q, equipe.get(i), tenue), q.etat != Combat.Etat.KO, Math.round(x - 29 * ECH), Math.round(SOL - 71 * ECH + bas), 80 * ECH, 80 * ECH - bas, t);
        if (q.etat == Combat.Etat.GARDE) {   // la garde se voit de loin
            double use = 1 - q.souffle;                                  // elle rougit en s'usant
            g.setColor(new java.awt.Color((int) (150 + 105 * use), (int) (215 - 135 * use), (int) (255 - 185 * use), 170));
            trait(g, 3); ligne(g, x + 42, SOL - 132, x + 49, SOL - 112); ligne(g, x + 49, SOL - 112, x + 49, SOL - 84); ligne(g, x + 49, SOL - 84, x + 42, SOL - 64);
        }
        g.setTransform(droit);
        double vrai = i == 0 ? x : 2 * cx - x;
        if (q.etat == Combat.Etat.OUVERT) ring.etoiles(g, vrai, SOL - 152);
        else if (q.etat == Combat.Etat.KO) ring.etoiles(g, vrai + cote(i) * 45, SOL - 44);
        if (q.etat == Combat.Etat.FRAPPE && q.coup != Combat.Coup.RAPIDE && q.age < q.coup.impact)
            cerne(g, q.coup == Combat.Coup.LOURD ? "!" : "!!", vrai, SOL - 176, 26, 5, q.coup == Combat.Coup.LOURD ? "#ffd060" : "#ff4a3a", 0);
        else if (q.etat != Combat.Etat.KO && !solo()) {
            rect(g, vrai - 8, SOL - 180, 16, 16, "#000000"); rect(g, vrai - 7, SOL - 179, 14, 14, COULEURS[i]);
            texte(g, "" + (i + 1), vrai, SOL - 167.5, police(12, true, 0), "#1a1208", 0, null);
        }
    }
    /** L'uppercut du Soldat : un éclair de la couleur de ses yeux, sur le chemin de son poing. */
    private void eclair(Graphics2D g) {
        AffineTransform droit = g.getTransform();
        if (cogneur == 1) { g.translate(Monde.largeur, 0); g.scale(-1, 1); }
        Tenue tenue = Tenue.portee(Perso.SOLDAT);
        int[] teintes = switch (tenue == null ? "" : tenue.id()) {      // le halo, le trait, le cœur
            case "soldat_neige", "soldat_prototype" -> new int[] { 0x1e8cff, 0x3cf0ff, 0xf0ffff };
            case "soldat_cyber" -> new int[] { 0xc0106a, 0xff2e88, 0xffe0f0 };
            case "soldat_apparat" -> new int[] { 0xe8c24a, 0xfff0a0, 0xffffff };
            default -> new int[] { 0xfa6a0a, 0xf9a31b, 0xfff2c8 };
        };
        java.util.Random r = new java.util.Random((long) (choc * 25) * 31 + 7);     // il change de forme 25 fois par seconde
        double x0 = Monde.largeur / 2 - ECART;
        for (int brin = 0; brin < 3; brin++) {
            java.awt.geom.Path2D c = new java.awt.geom.Path2D.Double();
            for (int k = 0; k <= 9; k++) {
                double u = k / 9.0, ecart = k == 0 ? 0 : 7 + brin * 5;   // du bas de sa hanche jusqu'au-dessus de sa tête
                double x = x0 + 22 + 44 * Math.sin(Math.PI * Math.min(1, u * 0.85)) + (r.nextDouble() - 0.5) * ecart, y = SOL - 66 - 128 * (1 - Math.cos(Math.PI * u)) / 2 + (r.nextDouble() - 0.5) * ecart;
                if (k == 0) c.moveTo(x, y); else c.lineTo(x, y);
            }
            for (int passe = 0; passe < 3; passe++) {
                alpha(g, Confort.doux(Math.min(1, choc * 2.6) * (brin == 0 ? 1 : 0.55)) * (passe == 0 ? 0.35 : 1));
                g.setColor(new java.awt.Color(teintes[passe]));
                trait(g, (passe == 0 ? 9 : passe == 1 ? 4 : 1.6) * (brin == 0 ? 1 : 0.6));
                g.draw(c);
            }
        }
        alpha(g, 1);
        g.setTransform(droit);
    }
    private static boolean teto() { Tenue t = Tenue.portee(Perso.MIRA); return t != null && t.id().equals("mira_teto"); }
    /** L'uppercut de Mira : une petite explosion au bout du poing, les mêmes couleurs que celles de ses grenades. */
    private void boum(Graphics2D g) {
        double q = 1 - choc / 0.5, x = visage(1 - cogneur) - cote(1 - cogneur) * 10, y = SOL - 142;
        java.util.Random r = new java.util.Random(7);
        if (teto()) {                                                  // Kasane Teto : un bouquet de paillettes, comme ses grenades
            alpha(g, Confort.doux(Math.max(0, 0.6 * (1 - q * 2.5)))); couleur(g, "#ff9ad5"); ovale(g, x, y, 20 + 40 * q, 20 + 40 * q);
            for (int k = 0; k < 26; k++) {
                double a = r.nextDouble() * 2 * Math.PI, loin = (34 + 62 * r.nextDouble()) * (1 - (1 - q) * (1 - q)), c = 3 + 2.5 * Math.abs(Math.sin(q * 9 + k)), px = x + Math.cos(a) * loin, py = y + Math.sin(a) * loin - 12 * q + 34 * q * q;
                String teinte = Tirs.PAILLETTES[k % Tirs.PAILLETTES.length];
                alpha(g, 1 - q * q); rect(g, px - c, py - 1, c * 2, 2, teinte); rect(g, px - 1, py - c, 2, c * 2, teinte);
            }
            alpha(g, 1);
            return;
        }
        for (int k = 0; k < 7; k++) {                                  // la fumée monte et s'élargit
            double a = r.nextDouble() * 2 * Math.PI, loin = 14 + 30 * q, t = 7 + 9 * q;
            alpha(g, 0.55 * (1 - q)); couleur(g, k % 2 == 0 ? "#4a4640" : "#6a645c");
            ovale(g, x + Math.cos(a) * loin, y + Math.sin(a) * loin * 0.8 - 22 * q, t, t);
        }
        double r1 = 40 * (0.45 + 0.55 * Math.min(1, q * 2.5)), feu = Math.max(0, 1 - q * 1.6);
        alpha(g, Confort.doux(feu));
        couleur(g, "#ff7a1a"); ovale(g, x, y, r1, r1);
        couleur(g, "#ffb040"); ovale(g, x, y, r1 * 0.72 * feu, r1 * 0.72 * feu);
        couleur(g, "#ffe14d"); ovale(g, x, y, r1 * 0.45 * feu, r1 * 0.45 * feu);
        for (int k = 0; k < 14; k++) {                                 // les éclats
            double a = k * Math.PI / 7 + r.nextDouble() * 0.4, loin = 24 + (40 + 45 * r.nextDouble()) * q, c = 5 * (1 - q) + 1;
            alpha(g, 1 - q * q); pave(g, x + Math.cos(a) * loin, y + Math.sin(a) * loin + 50 * q * q, c, c, k % 3 == 0 ? "#ffe14d" : "#ff7a1a");
        }
        alpha(g, 1);
    }
    /** L'uppercut de Lassie : une gerbe d'étincelles, du même bleu que sa foudre ; dorées et en étoiles pour la Renarde céleste. */
    private void etincelles(Graphics2D g) {
        double q = 1 - choc / 0.5, x = visage(1 - cogneur) - cote(1 - cogneur) * 10, y = SOL - 136;
        Tenue tenue = Tenue.portee(Perso.LASSIE);
        boolean celeste = tenue != null && tenue.id().equals("lassie_celeste");
        java.util.Random r = new java.util.Random((long) (choc * 25) * 31 + 7);   // les arcs changent 25 fois par seconde
        if (q < 0.55) for (int k = 0; k < 7; k++) {
            double a = k * 2 * Math.PI / 7 + r.nextDouble() * 0.7, loin = 30 + 26 * r.nextDouble();
            double[] pts = new double[10];
            for (int i = 0; i < 5; i++) { double d = 6 + loin * i / 4, b = a + (i == 0 ? 0 : (r.nextDouble() - 0.5) * 0.7); pts[i * 2] = x + Math.cos(b) * d; pts[i * 2 + 1] = y + Math.sin(b) * d; }
            double force = Confort.doux(1 - q / 0.55);
            alpha(g, force * 0.35); couleur(g, "#2ab8ff"); trait(g, 7); ligne(g, pts);
            alpha(g, force); couleur(g, "#5ae6ff"); trait(g, 3); ligne(g, pts);
            couleur(g, "#ffffff"); trait(g, 1.2); ligne(g, pts);
        }
        alpha(g, Confort.doux(Math.max(0, 1 - q * 3))); couleur(g, "#d8fbff"); ovale(g, x, y, 14 + 20 * q, 14 + 20 * q);
        java.util.Random s = new java.util.Random(11);
        for (int k = 0; k < 24; k++) {                                 // les étincelles sautent, puis retombent
            double a = s.nextDouble() * 2 * Math.PI, v = 50 + 85 * s.nextDouble(), px = x + Math.cos(a) * v * q, py = y + Math.sin(a) * v * q - 26 * q + 95 * q * q, c = 2.5 + 3 * (1 - q);
            alpha(g, (1 - q * q) * (0.6 + 0.4 * Math.sin(q * 40 + k * 2)));
            couleur(g, celeste && k % 2 == 0 ? "#ffe14d" : k % 3 == 0 ? "#ffffff" : "#5ae6ff");
            if (celeste && k % 2 == 0) Dessin.etoile(g, px, py, c * 1.8);
            else { trait(g, 2); ligne(g, px, py, px - Math.cos(a) * c * 2, py - Math.sin(a) * c * 2); }
        }
        alpha(g, 1);
    }
    @Override void dessinerDessus(Graphics2D g) {
        ring.derriere(g);
        if (choc > 0 && equipe.get(cogneur) == Perso.BRUTUS) {   // l'uppercut de Brutus : le sol en tremble
            double r = (0.5 - choc) * 420;
            for (int k = 0; k < 2; k++) { alpha(g, Confort.doux(choc * 1.6)); trait(g, 4); g.setColor(java.awt.Color.WHITE); g.draw(forme(Monde.largeur / 2, SOL + 2, Math.max(4, r - k * 34), Math.max(1, (r - k * 34) * 0.16))); }
            alpha(g, 1);
        }
        int devant = combat.b[1].etat == Combat.Etat.FRAPPE && combat.b[0].etat != Combat.Etat.FRAPPE ? 1 : 0;   // celui qui frappe passe devant
        boxeur(g, 1 - devant);
        boxeur(g, devant);
        if (choc > 0 && equipe.get(cogneur) == Perso.SOLDAT) eclair(g);
        if (choc > 0 && equipe.get(cogneur) == Perso.MIRA) boum(g);
        if (choc > 0 && equipe.get(cogneur) == Perso.LASSIE) etincelles(g);
        ring.devant(g);
        ring.eclats(g);
        ring.mots(g);
        for (int i = 0; i < 2; i++) jauges(g, i);
        cerne(g, manches[0] + " - " + manches[1], Monde.largeur / 2, 134, 20, 4, "#ffffff", 0);
        if (phase == Phase.ANNONCE || phase == Phase.COMBAT && numero == 1 && age < 9) for (int i = 0; i < humains(); i++) touches(g, i, phase == Phase.ANNONCE ? 1 : Math.min(1, (9 - age) / 1.5));
    }
    private void jauges(Graphics2D g, int i) {
        Combat.Boxeur q = combat.b[i];
        double l = Math.min(260, Monde.largeur * 0.36), y = 124, x = i == 0 ? 16 : Monde.largeur - 16 - l, l2 = l * 0.6, x2 = i == 0 ? x : x + l - l2, part = q.jauge / Combat.JAUGE;
        boolean pret = q.jauge >= Combat.JAUGE;
        Ring.jauge(g, x, l, q.pv / Combat.PV, q.pv > 35 ? "#4ad060" : "#e83a3a", nom(i), i == 1);
        rect(g, i == 0 ? x : x + l - 40, y + 13, 40, 3, COULEURS[i]);
        teinte(g, 0, 0.6); rect(g, x2 - 2, y + 18, l2 + 4, 8);
        rect(g, i == 0 ? x2 : x2 + l2 * (1 - part), y + 20, l2 * part, 4, pret && (int) (t * 6) % 2 == 1 ? "#fff0a0" : "#ff8a2a");
        teinte(g, 0, 0.6); rect(g, x2 - 2, y + 27, l2 + 4, 7);           // ce qu'il reste de sa garde
        rect(g, i == 0 ? x2 : x2 + l2 * (1 - q.souffle), y + 29, l2 * Math.max(0, q.souffle), 3, q.souffle < 0.35 && (int) (t * 8) % 2 == 1 ? "#ff6a5a" : "#7ac8ff");
        if (pret) cerne(g, solo() && i == 1 ? "★ UPPERCUT" : "★ UPPERCUT (" + touche(i, Commande.POUVOIR, solo()) + ")", i == 0 ? x : x + l, y + 47, 11, 3, "#ffd060", i == 0 ? -1 : 1);
    }
    /** Ses touches, de son côté, au début. */
    private void touches(Graphics2D g, int i, double a) {
        double l = 190, x = i == 0 ? 12 : Monde.largeur - 12 - l, y = 176;
        alpha(g, 0.78 * a); rect(g, x, y, l, 88, "#000000");
        alpha(g, a); rect(g, i == 0 ? x : x + l - 3, y, 3, 88, COULEURS[i]);
        for (int k = 0; k < ACTIONS.length; k++) {
            texte(g, action(ACTIONS[k]), x + 12, y + 17 + k * 16, police(11, false, 0), "#cccccc", -1, null);
            texte(g, touche(i, ACTIONS[k], solo()), x + l - 12, y + 17 + k * 16, police(11, true, 0), COULEURS[i], 1, null);
        }
        alpha(g, 1);
    }
    /** En solo, la manette est toujours à toi. */
    static String touche(int i, Commande c, boolean solo) {
        if (!Manette.branchee() || !solo && Duo.manette() != i) return CommandeBoxe.de(solo, i, c).libelle();
        return switch (c) { case HAUT -> "Stick ↑"; case BAS -> "Stick ↓"; case TIR -> "A"; case VIE -> "Y"; default -> "X"; };
    }
}
