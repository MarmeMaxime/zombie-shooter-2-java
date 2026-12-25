package jeu.persos;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.*;
import jeu.base.Images;
import jeu.base.Monde;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Une tenue : pour un seul perso (de vrais dessins), ou pour tous (perso nul : un filtre de couleur). */
public record Tenue(String id, String nom, Rarete rarete, Perso perso, String texte) {
    public record Sprites(BufferedImage arret, BufferedImage tir, BufferedImage[] marche) { }
    public static final List<Tenue> LISTE = List.of(
        new Tenue("soldat_urbain", "Gris urbain", Rarete.COMMUN, Perso.SOLDAT,
            "Gris béton, gris trottoir, gris lundi matin. En ville, personne ne le remarque."),
        new Tenue("soldat_neige", "Commando des neiges", Rarete.RARE, Perso.SOLDAT,
            "Invisible dans la neige. Il n'a pas encore neigé."),
        new Tenue("soldat_jungle", "Jungle", Rarete.RARE, Perso.SOLDAT,
            "Parfait pour se fondre dans la jungle. La plus proche est à un océan d'ici."),
        new Tenue("soldat_apparat", "Tenue d'apparat", Rarete.EPIQUE, Perso.SOLDAT,
            "Pour les cérémonies et les médailles. Les taches de zombie partent à l'eau froide."),
        new Tenue("soldat_cyber", "Cyber-soldat", Rarete.LEGENDAIRE, Perso.SOLDAT,
            "Elle affiche la date, l'heure et le nombre de zombies. Le dernier chiffre clignote en rouge."),
        new Tenue("soldat_prototype", "Prototype du labo", Rarete.UNIQUE, Perso.SOLDAT,
            "Sortie du labo sans autorisation. Elle brille, et personne là-bas ne sait dire pourquoi."),
        new Tenue("brute_marcel", "Marcel blanc", Rarete.COMMUN, Perso.BRUTUS,
            "Blanc le matin. Le reste de la journée, on évite le sujet."),
        new Tenue("brute_fonce", "Brutus Black Edition", Rarete.RARE, Perso.BRUTUS,
            "Édition limitée à un seul exemplaire. Brutus trouve que c'est déjà beaucoup."),
        new Tenue("brute_hawai", "Vacances à Hawaï", Rarete.EPIQUE, Perso.BRUTUS,
            "Le voyage a été annulé. La chemise, elle, n'était pas remboursable."),
        new Tenue("brute_noel", "Père Noël en colère", Rarete.EPIQUE, Perso.BRUTUS,
            "Il a une liste. Les zombies sont tous dessus, et pas du bon côté."),
        new Tenue("brute_catch", "Légende du catch", Rarete.LEGENDAIRE, Perso.BRUTUS,
            "Invaincu depuis qu'il a mis le masque. Il l'a mis ce matin."),
        new Tenue("brute_veteran", "Vétéran des Trois Collines", Rarete.UNIQUE, Perso.BRUTUS,
            "Son ancienne tenue de la guerre des Trois Collines. Elle lui va encore, en retenant sa respiration."),
        new Tenue("mira_rousse", "Rousse incendiaire", Rarete.COMMUN, Perso.MIRA,
            "Incendiaire, c'est la couleur. Pour le reste aussi, d'ailleurs."),
        new Tenue("mira_treillis", "Treillis", Rarete.RARE, Perso.MIRA,
            "La tenue réglementaire, coupée à sa façon. Le règlement, lui, a brûlé."),
        new Tenue("mira_gothique", "Gothique", Rarete.EPIQUE, Perso.MIRA,
            "Noir comme la nuit, noir comme la poudre. Les explosions ajoutent la couleur."),
        new Tenue("mira_plage", "Tenue de plage", Rarete.EPIQUE, Perso.MIRA,
            "Crème solaire, serviette, grenades. Elle n'a rien oublié."),
        new Tenue("mira_cyber", "Néon Runner", Rarete.LEGENDAIRE, Perso.MIRA,
            "Se voit à deux kilomètres. La discrétion n'a jamais été son domaine."),
        new Tenue("mira_teto", "Kasane Teto", Rarete.UNIQUE, Perso.MIRA,
            "Deux couettes en vrille et une voix qui porte. Baguette non fournie."),
        new Tenue("lassie_arctique", "Renarde arctique", Rarete.COMMUN, Perso.LASSIE,
            "Un pelage d'hiver, porté en toute saison. Elle dit qu'elle n'a pas chaud. Elle a chaud."),
        new Tenue("lassie_kitsune", "Kitsune", Rarete.RARE, Perso.LASSIE,
            "L'esprit renard des légendes. Il paraît qu'il joue des tours. Les zombies confirment."),
        new Tenue("lassie_tempete", "Œil de la tempête", Rarete.RARE, Perso.LASSIE,
            "Au centre de l'orage, tout est calme. C'est autour que ça se gâte."),
        new Tenue("lassie_pinup", "Pin-up", Rarete.EPIQUE, Perso.LASSIE,
            "Des pois, un ruban et quelques milliers de volts."),
        new Tenue("lassie_kyubi", "Kyūbi aux neuf queues", Rarete.LEGENDAIRE, Perso.LASSIE,
            "Neuf queues. Passer une porte demande de l'organisation."),
        new Tenue("lassie_celeste", "Renarde céleste", Rarete.UNIQUE, Perso.LASSIE,
            "Un morceau de ciel nocturne cousu dans la fourrure. Les étoiles bougent vraiment."),
        new Tenue("or", "Or massif", Rarete.LEGENDAIRE, null,
            "Vingt-quatre carats, zéro discrétion. Les zombies ne savent même pas ce que ça vaut."),
        new Tenue("fantome", "Fantôme", Rarete.LEGENDAIRE, null,
            "On voit à travers. Les zombies aussi, et ça ne les arrête pas."),
        new Tenue("arcenciel", "Arc-en-ciel RGB", Rarete.MYTHIQUE, null,
            "Toutes les couleurs, une par une, sans jamais choisir. Performances inchangées.")
    );
    private static final Map<String, Sprites> SPRITES = new HashMap<>();
    private static final Map<String, BufferedImage> FILTREES = new HashMap<>(), HALOS = new HashMap<>(), FOREUSES = new HashMap<>();
    private static final Map<BufferedImage, List<int[]>> PELAGES = new HashMap<>();
    private static final Set<Integer> ETOILEES = Set.of(0x2A3272, 0x1A1E4A, 0x3A44A0, 0x202662, 0x6A7AD8);   // les couleurs du pelage céleste

    public static Tenue une(String id) { for (Tenue t : LISTE) if (t.id.equals(id)) return t; return null; }
    public static List<Tenue> pour(Perso p) { return LISTE.stream().filter(t -> t.perso == null || t.perso == p).sorted(Comparator.comparing(Tenue::rarete)).toList(); }
    public String cle(Perso p) { return p.name().toLowerCase() + ":" + id; }
    public boolean possedee(Perso p) { return Progres.liste("tenues").contains(cle(p)); }
    public static int possedees(Perso p) { return (int) pour(p).stream().filter(t -> t.possedee(p)).count(); }

    /** Celle que le perso porte ; null pour sa tenue d'origine. */
    public static Tenue portee(Perso p) {
        Tenue t = une(Sauvegarde.lire(Progres.cle(p, "tenue"), ""));
        return t != null && t.possedee(p) ? t : null;
    }
    public static void porter(Perso p, Tenue t) { Sauvegarde.ecrire(Progres.cle(p, "tenue"), t == null ? "" : t.id); }

    /** Où sont les images de ce perso, habillé ainsi. */
    public static String dossier(Perso p, Tenue t) { return t == null || t.perso == null ? "persos/" + p.name().toLowerCase() + "/" : "tenues/" + t.perso.name().toLowerCase() + "/" + t.id.substring(t.id.indexOf('_') + 1) + "/"; }
    public static Sprites sprites(Perso p, Tenue t) {
        if (t == null || t.perso == null) return new Sprites(p.arret, p.tir, p.marche);
        return SPRITES.computeIfAbsent(t.id, c -> {
            String d = dossier(p, t);
            return new Sprites(Images.une(d + "arret"), Images.une(d + "tir"), Images.serie(d + "marche", 8));
        });
    }

    /* ---------- Ses effets ---------- */
    /** Kasane Teto à l'arrêt : elle respire, ses anglaises se balancent, et elle cligne des yeux. */
    static BufferedImage repos(double t) {
        return Images.une("tenues/mira/teto/" + (t % 3.4 < 0.13 ? "cligne" : "repos" + ((int) (t * 2.4) % 4 + 1)));
    }
    /** Kasane Teto pendant son pouvoir : le buste aux anglaises qui forent, sur les jambes du moment. */
    static BufferedImage foreuse(BufferedImage jambes, boolean tire, double t) {
        BufferedImage buste = Images.une("tenues/mira/teto/foreuse" + (tire ? "-tir" : "") + ((int) (t * 24) % 4 + 1));
        return FOREUSES.computeIfAbsent(System.identityHashCode(buste) + "+" + System.identityHashCode(jambes), c -> {
            BufferedImage r = Images.vide(64, 64);
            Graphics2D g = r.createGraphics();
            g.drawImage(buste.getSubimage(0, 0, 64, 40), 0, 0, null);
            g.drawImage(jambes.getSubimage(0, 40, 64, 24), 0, 40, null);
            g.dispose();
            return r;
        });
    }
    /** L'image avec le filtre de la tenue, préparée une fois (t en secondes, pour l'arc-en-ciel). */
    public static BufferedImage filtrer(Tenue tenue, BufferedImage img, double t) {
        if (tenue == null || tenue.perso != null) return img;
        int pas = tenue.id.equals("arcenciel") ? (int) (t * 20) % 60 : 0;
        return FILTREES.computeIfAbsent(tenue.id + pas + "@" + System.identityHashCode(img), c -> {
            BufferedImage r = Images.vide(img.getWidth(), img.getHeight());
            for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
                int p = img.getRGB(x, y);
                double[] v = { p >> 16 & 255, p >> 8 & 255, p & 255 };
                double opacite = 1;
                switch (tenue.id) {
                    case "or" -> v = fois(saturer(matrice(v, 0.393, 0.769, 0.189, 0.349, 0.686, 0.168, 0.272, 0.534, 0.131), 5), 1.1);
                    case "fantome" -> { v = fois(saturer(v, 0), 1.8); opacite = 0.55; }
                    default -> v = saturer(tourner(v, Math.toRadians(pas * 6)), 1.8);
                }
                r.setRGB(x, y, (int) ((p >>> 24) * opacite) << 24 | (int) v[0] << 16 | (int) v[1] << 8 | (int) v[2]);
            }
            return r;
        });
    }
    private static double[] matrice(double[] v, double... m) {
        double[] r = new double[3];
        for (int k = 0; k < 3; k++) r[k] = Monde.borner(m[k * 3] * v[0] + m[k * 3 + 1] * v[1] + m[k * 3 + 2] * v[2], 0, 255);
        return r;
    }
    private static double[] fois(double[] v, double k) { return matrice(v, k, 0, 0, 0, k, 0, 0, 0, k); }
    private static double[] saturer(double[] v, double s) {
        double a = 0.213 * (1 - s), b = 0.715 * (1 - s), c = 0.072 * (1 - s);
        return matrice(v, a + s, b, c, a, b + s, c, a, b, c + s);
    }
    private static double[] tourner(double[] v, double angle) {
        double c = Math.cos(angle), s = Math.sin(angle);
        return matrice(v, 0.213 + c * 0.787 - s * 0.213, 0.715 - c * 0.715 - s * 0.715, 0.072 - c * 0.072 + s * 0.928,
            0.213 - c * 0.213 + s * 0.143, 0.715 + c * 0.285 + s * 0.140, 0.072 - c * 0.072 - s * 0.283,
            0.213 - c * 0.213 - s * 0.787, 0.715 - c * 0.715 + s * 0.715, 0.072 + c * 0.928 + s * 0.072);
    }

    /** Dessine un perso debout, buste et jambes séparés : halo, filtre et étoiles compris. */
    public static void dessiner(Graphics2D g, Tenue tenue, BufferedImage img, double x, double y, double taille, double buste, double t) { dessiner(g, tenue, img, x, y, taille, buste, t, t * 0.8, 0); }
    /** energie, force : le Prototype du labo, qui s'emballe pendant la rafale. */
    static void dessiner(Graphics2D g, Tenue tenue, BufferedImage img, double x, double y, double taille, double buste, double t, double energie, double force) {
        if (tenue != null && tenue.id.equals("brute_veteran")) {   // lui, c'est tout un petit théâtre
            Sprites s = sprites(Perso.BRUTUS, tenue);
            Veteran.dessiner(g, Veteran.image(Arrays.asList(s.marche).indexOf(img), img == s.tir ? 0.13 : -1, -1, t), x, y, taille);
            return;
        }
        double hanche = 0.62;
        boolean prototype = tenue != null && tenue.id.equals("soldat_prototype"), celeste = tenue != null && tenue.id.equals("lassie_celeste");
        if (prototype) {
            BufferedImage halo = HALOS.computeIfAbsent("" + System.identityHashCode(img), c -> halo(img));
            alpha(g, Math.max(force, 0.7 + 0.3 * Math.sin(t * 4)));
            for (int k = 0; k < (force > 0.5 ? 3 : 1); k++) image(g, halo, x - 10 * taille / 64, y - 10 * taille / 64, taille * 84 / 64, taille * 84 / 64);
            alpha(g, 1);
        }
        if (celeste) Celeste.etoileFilante(g, x, y, taille, t);
        BufferedImage f = prototype ? Prototype.charger(img, energie, force) : celeste ? Celeste.onduler(img, t) : filtrer(tenue, img, t);
        image(g, Images.tranche(f, hanche, 1), x, y + taille * hanche, taille, taille * (1 - hanche));
        image(g, Images.tranche(f, 0, hanche), x, y + buste, taille, taille * hanche);
        if (prototype) { Prototype.visiere(g, img, x, y + buste, taille, t, force); if (force > 0.5) Prototype.arcs(g, x, y + buste, taille, t); }
        if (celeste) etoiles(g, f, x, y, taille, buste, t);
    }
    private static BufferedImage halo(BufferedImage img) {
        int cote = 84 * 3;
        BufferedImage o = Images.vide(cote, cote);
        for (int y = 0; y < cote; y++) for (int x = 0; x < cote; x++) {
            int sx = (x - 30) * img.getWidth() / 192, sy = (y - 30) * img.getHeight() / 192;
            if (x >= 30 && y >= 30 && sx < img.getWidth() && sy < img.getHeight() && img.getRGB(sx, sy) >>> 24 > 100) o.setRGB(x, y, 0xff3cf0ff);
        }
        float[] n = new float[13];
        Arrays.fill(n, 1f / 13);
        for (int k = 0; k < 2; k++) {
            o = new java.awt.image.ConvolveOp(new java.awt.image.Kernel(13, 1, n)).filter(o, null);
            o = new java.awt.image.ConvolveOp(new java.awt.image.Kernel(1, 13, n)).filter(o, null);
        }
        // Le flou mélange aussi les couleurs avec le noir d'à côté : on ne garde que sa transparence
        for (int y = 0; y < cote; y++) for (int x = 0; x < cote; x++) o.setRGB(x, y, o.getRGB(x, y) & 0xff000000 | 0x3cf0ff);
        return o;
    }
    /** La Renarde céleste : six étoiles à la fois scintillent dans le pelage. */
    public static void etoiles(Graphics2D g, BufferedImage img, double x, double y, double taille, double buste, double t) {
        List<int[]> pelage = PELAGES.computeIfAbsent(img, c -> {
            List<int[]> l = new ArrayList<>();
            for (int b = 0; b < img.getHeight(); b++) for (int a = 0; a < img.getWidth(); a++) if (img.getRGB(a, b) >>> 24 > 200 && ETOILEES.contains(img.getRGB(a, b) & 0xffffff)) l.add(new int[] { a, b });
            return l;
        });
        if (pelage.isEmpty()) return;
        double s = taille / img.getWidth();
        for (int k = 0; k < 6; k++) {
            double cycle = t / 0.8 + k / 6.0, n = Math.floor(cycle), a = Math.sin((cycle - n) * Math.PI), r = s * (0.6 + 1.4 * a);
            int[] p = pelage.get((int) (Math.abs(Math.sin((n * 7 + k * 13) * 12.9898) * 43758.5453) % 1 * pelage.size()));
            double ex = x + (p[0] + 0.5) * s, ey = y + (p[1] + 0.5) * s + (p[1] < img.getHeight() * 0.62 ? buste : 0);
            alpha(g, a);
            rect(g, ex - s / 2, ey - r, s, r * 2, k % 3 != 0 ? "#ffffff" : "#ffe14d");
            rect(g, ex - r, ey - s / 2, r * 2, s);
        }
        alpha(g, 1);
    }
}
