package jeu.ecrans;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.*;
import jeu.base.Dessin;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.camp.Horloge;
import jeu.camp.Tente;
import jeu.campagne.Campagne;
import jeu.campagne.Decors;
import jeu.persos.Perso;
import jeu.persos.Tenue;

/** Le camp du menu est vivant : les persos débloqués s'y promènent (sauf celui qui garde le mur), entrent dans les tentes, en ressortent, et répondent quand on clique dessus, comme le Sergent.
 *  Leurs répliques sont dans camp.json ; certaines n'arrivent qu'après une mission. */
public final class Habitants {
    // Les endroits où l'on peut s'arrêter (au niveau des pieds) et les chemins qui les relient, entre les tentes, le labo et la jeep
    private static final double[][] LIEUX = { { 60, 125 }, { 92, 125 }, { 152, 125 }, { 90, 216 }, { 152, 212 }, { 60, 222 }, { 122, 216 }, { 195, 218 }, { 195, 276 }, { 122, 248 } };
    private static final int[][] CHEMINS = { { 1 }, { 0, 2, 3 }, { 1, 4 }, { 1, 5, 6 }, { 2, 6, 7 }, { 3 }, { 3, 4, 9 }, { 4, 8 }, { 7 }, { 6 } };
    /** Pour entrer dans une tente : de quel lieu on part, puis par où l'on passe jusqu'à sa porte. */
    private static final Map<Tente, double[][]> PORTES = new EnumMap<>(Map.of(
        Tente.SOUVENIRS, new double[][] { { 0 }, { 39, 68 } }, Tente.SOLDAT, new double[][] { { 2 }, { 129, 82 } }, Tente.BRUTUS, new double[][] { { 5 }, { 47, 186 } },
        Tente.SERGENT, new double[][] { { 9 }, { 142, 272 }, { 130, 332 }, { 84, 354 }, { 40, 346 } },
        Tente.MIRA, new double[][] { { 9 }, { 142, 272 }, { 146, 336 }, { 152, 388 }, { 123, 394 } }, Tente.LASSIE, new double[][] { { 9 }, { 142, 272 }, { 146, 336 }, { 152, 388 }, { 181, 395 } }));
    private static final double ENTRER = 0.45, SEUIL = 14;   // la chance d'entrer quand on passe devant ; où l'on commence à disparaître
    private static final double SERGENT_X = 150, SERGENT_Y = 120, MARCHE = 0.135, DUREE_BULLE = 5;
    private static final Donnees REPLIQUES = Donnees.lire("camp");

    /** Quelqu'un du camp ; perso nul : le Sergent, qui ne quitte pas son poste. */
    public static final class Habitant {
        public final Perso perso;
        public double x, y, attente, temps;          // x : son milieu ; y : ses pieds
        private int lieu;
        private Tente dans, vers;                    // la tente où il est, celle où il va
        private final Deque<double[]> route = new ArrayDeque<>();   // le chemin de la porte, à l'aller ou au retour
        private boolean aGauche;
        private String derniere = "";
        Habitant(Perso perso, int lieu) { this.perso = perso; this.lieu = lieu; x = LIEUX[lieu][0]; y = LIEUX[lieu][1]; attente = Monde.hasard(0.5, 5); }
        private Habitant() { perso = null; x = SERGENT_X + 32; y = SERGENT_Y + 64; }
        String nom() { return perso == null ? "Sergent" : perso.nom; }
        String couleur() { return perso == null ? "#c8d890" : switch (perso) { case SOLDAT -> "#a8b8c8"; case BRUTUS -> "#ff9a5a"; case MIRA -> "#ff7ab0"; case LASSIE -> "#7ad8ff"; }; }
        private boolean marche() { return perso != null && attente <= 0; }
        public Tente dans() { return dans; }
        private void entrer(Tente t) { dans = t; vers = null; route.clear(); lieu = (int) PORTES.get(t)[0][0]; attente = Monde.hasard(15, 40); double[] p = PORTES.get(t)[PORTES.get(t).length - 1]; x = p[0]; y = p[1]; }
        /** Il ressort, par le même chemin. */
        public void dehors() {
            double[][] p = PORTES.get(dans);
            for (int k = p.length - 2; k > 0; k--) route.add(p[k]);
            route.add(LIEUX[lieu]);
            dans = null; attente = temps = 0;
        }
        /** On lui parle : il ne s'en va pas maintenant. */
        public void rester() { attente = Math.max(attente, 6); }
        /** De 0 à 1 : on ne le voit plus en passant la porte. */
        private double visible() {
            if (vers == null && route.isEmpty()) return 1;
            double[][] p = PORTES.get(vers != null ? vers : PORTES.keySet().stream().min(Comparator.comparingDouble(t -> distance(PORTES.get(t)[PORTES.get(t).length - 1]))).get());
            return Math.min(1, distance(p[p.length - 1]) / SEUIL);
        }
        private double distance(double[] p) { return Math.hypot(p[0] - x, p[1] - y); }
    }

    private final Habitant sergent = new Habitant();
    private final List<Habitant> promeneurs = new ArrayList<>();
    public Habitant parle;                            // celui à qui on vient de parler
    public String bulle = "";
    private double ageBulle;

    /** Ceux qui sont dans cette tente. */
    public List<Habitant> dedans(Tente t) { return promeneurs.stream().filter(h -> h.dans == t).toList(); }
    /** Il vient dans cette tente, tout de suite ; null s'il n'est pas dans le camp (il dort, ou il garde le mur). */
    public Habitant inviter(Perso q, Tente t) {
        Habitant h = promeneurs.stream().filter(r -> r.perso == q).findFirst().orElse(null);
        if (h != null) h.entrer(t);
        return h;
    }
    /** Ceux qu'on voit dehors. */
    public List<Habitant> tous() { List<Habitant> l = new ArrayList<>(promeneurs); l.removeIf(h -> h.dans != null); l.add(sergent); l.sort(Comparator.comparingDouble(h -> h.y)); return l; }

    /** La nuit, tout le monde dort, sauf le Sergent et l'un d'eux, à tour de rôle : il reste toujours quelqu'un à qui parler. */
    private Perso veilleur(Perso garde) {
        if (Horloge.moment() != Horloge.Moment.NUIT) return null;
        List<Perso> l = Arrays.stream(Perso.values()).filter(q -> q != garde && Campagne.debloque(q)).toList();
        return l.isEmpty() ? null : l.get((int) (Horloge.nuit() % l.size()));
    }
    /** Débloqué, mais couché. */
    public boolean dort(Perso q) { return q != null && Horloge.moment() == Horloge.Moment.NUIT && Campagne.debloque(q) && promeneurs.stream().noneMatch(h -> h.perso == q); }

    /** Ceux qui sont là : tous les persos débloqués, moins celui qui se bat devant et ceux qui dorment. */
    private void recenser(Perso garde) {
        Perso veille = veilleur(garde);
        boolean nuit = Horloge.moment() == Horloge.Moment.NUIT;
        promeneurs.removeIf(h -> h.perso == garde || !Campagne.debloque(h.perso) || nuit && h.perso != veille);
        for (Perso q : Perso.values()) {
            if (q == garde || !Campagne.debloque(q) || nuit && q != veille || promeneurs.stream().anyMatch(h -> h.perso == q)) continue;
            List<Integer> libres = new ArrayList<>();
            for (int k = 0; k < LIEUX.length; k++) if (libre(k)) libres.add(k);
            Habitant h = new Habitant(q, libres.get((int) (Math.random() * libres.size())));
            if (Math.random() < 0.3) Tente.montees().stream().filter(t -> t.perso == q).findFirst().ifPresent(h::entrer);   // il est peut-être chez lui
            promeneurs.add(h);
        }
        if (parle != null && parle != sergent && !promeneurs.contains(parle)) parle = null;
    }
    private boolean libre(int lieu) { return promeneurs.stream().noneMatch(h -> h.lieu == lieu); }

    public void maj(double dt, Perso garde) {
        recenser(garde);
        if (parle != null && (ageBulle += dt) > DUREE_BULLE) parle = null;
        for (Habitant h : promeneurs) {
            h.temps += dt;
            if (h == parle) continue;          // il s'arrête pour répondre
            if (h.attente > 0) {
                if ((h.attente -= dt) > 0) continue;
                if (h.dans != null) { h.dehors(); continue; }
                List<Tente> portes = Tente.montees().stream().filter(t -> (int) PORTES.get(t)[0][0] == h.lieu && dedans(t).size() < 2).toList();
                if (!portes.isEmpty() && Math.random() < ENTRER) {
                    h.vers = portes.get((int) (Math.random() * portes.size()));
                    h.route.addAll(Arrays.asList(PORTES.get(h.vers)).subList(1, PORTES.get(h.vers).length));
                    h.temps = 0;
                    continue;
                }
                List<Integer> suite = new ArrayList<>();
                for (int k : CHEMINS[h.lieu]) if (libre(k)) suite.add(k);
                if (suite.isEmpty()) { h.attente = 1; continue; }
                h.lieu = suite.get((int) (Math.random() * suite.size()));
                h.temps = 0;
            }
            double[] but = h.route.isEmpty() ? LIEUX[h.lieu] : h.route.getFirst();
            double dx = but[0] - h.x, dy = but[1] - h.y, reste = Math.hypot(dx, dy), pas = 26 * h.perso.vitesse * dt;
            if (Math.abs(dx) > 1) h.aGauche = dx < 0;
            if (reste > pas) { h.x += dx / reste * pas; h.y += dy / reste * pas; continue; }
            h.x += dx; h.y += dy;
            if (!h.route.isEmpty()) {
                h.route.removeFirst();
                if (!h.route.isEmpty()) continue;
                if (h.vers != null) { h.entrer(h.vers); continue; }
            }
            // Une pause, ou il continue son tour
            h.attente = Math.random() < 0.3 ? 0.01 : Monde.hasard(2, 8);
            if (Math.random() < 0.4) h.aGauche = !h.aGauche;
        }
    }

    /** On lui clique dessus : une réplique, jamais deux fois la même de suite. */
    public void parler(Habitant h) {
        List<String> l = repliques(h.perso);
        if (l.size() > 1) l.remove(h.derniere);
        dire(h, l.get((int) (Math.random() * l.size())));
    }
    private void dire(Habitant h, String texte) {
        parle = h;
        ageBulle = 0;
        h.derniere = bulle = texte;
        h.aGauche = false;
        if (h.perso != Perso.SOLDAT) Son.effet("voix" + h.nom());
    }
    /** Il nous attendait dehors, avec quelque chose à dire ; false s'il n'est pas là. */
    boolean accueillir(Accueil.Mot m) {
        Habitant h = m.qui() == null ? sergent : promeneurs.stream().filter(q -> q.perso == m.qui()).findFirst().orElse(null);
        if (h == null) return false;
        if (h.dans != null || h.vers != null || !h.route.isEmpty()) {
            h.dans = h.vers = null;
            h.route.clear();
            h.x = LIEUX[h.lieu][0]; h.y = LIEUX[h.lieu][1];
        }
        h.rester();
        dire(h, m.dit());
        return true;
    }
    /** On arrive au camp : ceux qui doivent y être y sont, et l'un d'eux a peut-être un mot pour nous. */
    public void arriver(Perso garde) { recenser(garde); Accueil.arriver(this); }
    /** Tout ce qu'il peut dire à ce moment de l'histoire. */
    public static List<String> repliques(Perso q) {
        List<String> l = new ArrayList<>();
        for (Donnees d : REPLIQUES.liste(q == null ? "sergent" : q.name().toLowerCase())) if (!d.a("apres") || Campagne.passee(d.texte("apres"))) l.add(d.texte("dit"));
        return l;
    }

    void dessiner(Graphics2D g, double t) {
        for (Habitant h : tous()) {
            if (h.perso == null) { Decors.sergent(g, SERGENT_X, SERGENT_Y, t, false, h == parle && (int) (t * 7) % 2 == 0 && ageBulle < 2); continue; }
            Tenue tenue = Tenue.portee(h.perso);
            Tenue.Sprites s = Tenue.sprites(h.perso, tenue);
            boolean marche = h.marche() && h != parle;
            BufferedImage img = marche ? s.marche()[(int) (h.temps / MARCHE) % 8] : s.arret();
            double buste = marche ? 0 : Math.sin(t * Math.PI * 1.2 + h.perso.ordinal()) > 0.2 ? 1 : 0;
            AffineTransform avant = g.getTransform();
            double vu = h.visible();
            java.awt.Composite plein = g.getComposite();
            if (vu < 1) g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, (float) vu));
            Dessin.couleur(g, "#000000"); if (vu == 1) Dessin.alpha(g, 0.25); if (vu == 1) Dessin.ovale(g, h.x, h.y, 15, 3.5); if (vu == 1) Dessin.alpha(g, 1);
            if (h.aGauche) { g.translate(2 * h.x, 0); g.scale(-1, 1); }
            Tenue.dessiner(g, tenue, img, h.x - 32, h.y - 62, 64, buste, t);
            g.setComposite(plein);
            g.setTransform(avant);
        }
    }
}
