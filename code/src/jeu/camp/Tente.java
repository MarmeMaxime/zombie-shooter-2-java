package jeu.camp;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import jeu.base.Boite;
import jeu.base.Donnees;
import jeu.boxe.Championnat;
import jeu.campagne.Campagne;
import jeu.monstres.Espece;
import jeu.partie.Vertige;
import jeu.persos.Perso;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Les tentes du camp où l'on peut entrer. Ce qu'il y a dedans, et quand ça arrive, est dans camp/tentes.json. */
public enum Tente {
    SOUVENIRS("Souvenirs", "La tente aux souvenirs", null), SOLDAT("Soldat", "La tente du Soldat", Perso.SOLDAT), SERGENT("Sergent", "La tente du Sergent", null),
    BRUTUS("Brutus", "La tente de Brutus", Perso.BRUTUS), MIRA("Mira", "La tente de Mira", Perso.MIRA), LASSIE("Lassie", "La tente de Lassie", Perso.LASSIE);

    /** Les images des tentes sont en gros pixels : 720 × 200, à agrandir deux fois. */
    static final int LARGEUR = 720, HAUTEUR = 200, PIXEL = 2;
    record Pose(String image, int x, int y) { }
    /** Quelque chose dans la tente. zone : ce qui se touche facilement (ou null) ; nom et dit : ce que c'est, et sa phrase, s'il en a une ;
     *  bruit : comment il réagit ; interdit : à qui est la tente n'aime pas qu'on y touche. */
    record Objet(String id, List<Pose> poses, Boite zone, String dit, String apres, String avant, Donnees bruit, boolean interdit) { String nom() { return bruit.texte("nom"); } }

    public final String nom, titre;
    public final Perso perso;                 // à qui elle est (null : aux souvenirs, ou au Sergent)
    /** Où elle est dehors, dans le décor du camp. */
    public final Boite dehors;
    /** Ce que dit celui à qui elle est, de plus en plus énervé, quand on touche à ce qu'il ne faut pas. */
    final List<String> menaces;
    private final int etape;
    private final List<Objet> objets = new ArrayList<>();

    Tente(String nom, String titre, Perso perso) {
        this.nom = nom; this.titre = titre; this.perso = perso;
        Donnees d = Donnees.lire("camp/tentes").de(id());
        double[] p = d.nombres("porte");
        dehors = new Boite(p[0], p[1], p[2], p[3]);
        etape = (int) d.nombre("etape");
        menaces = d.liste("menaces").stream().map(Donnees::texte).toList();
        for (Donnees o : d.liste("objets")) {
            double[] z = o.nombres("zone");
            List<Pose> poses = o.liste("images").stream().map(i -> new Pose(i.liste().get(0).texte(), (int) i.liste().get(1).nombre(), (int) i.liste().get(2).nombre())).toList();
            objets.add(new Objet(o.texte("id"), poses, z.length == 0 ? null : new Boite(z[0], z[1], z[2], z[3]), o.texte("dit"), o.texte("apres"), o.texte("avant"), o, o.a("interdit")));
        }
    }
    String id() { return name().toLowerCase(); }
    /** Celles qui sont montées, à ce moment de la campagne. */
    public static List<Tente> montees() { int e = Campagne.etape(); return Arrays.stream(values()).filter(t -> t.etape <= e).toList(); }

    /** Ce qu'on y voit aujourd'hui, du fond vers l'avant. */
    List<Objet> contenu() {
        return objets.stream().filter(o -> this == SOUVENIRS ? gagne(o.id) : (o.apres.isEmpty() || Campagne.passee(o.apres)) && (o.avant.isEmpty() || !Campagne.passee(o.avant))).toList();
    }
    /** Les souvenirs suivent les mêmes règles que les succès : ni le mode Bébé ni les triches n'en donnent. */
    private static boolean gagne(String souvenir) {
        return switch (souvenir) {
            case "ceinture-normal" -> Championnat.ceinture(false);
            case "ceinture-hardcore" -> Championnat.ceinture(true);
            case "piano" -> chapitre(2);
            case "bombe" -> chapitre(3);
            case "ampoule" -> chapitre(4);
            case "cuve" -> Progres.tues(Espece.PATIENT) > 0;
            case "pelle" -> Progres.tues(Espece.FOSSOYEUR) > 0;
            case "boulon" -> Progres.tues(Espece.FERRAILLEUR) > 0;
            case "micro" -> Progres.tues(Espece.CANDIDAT) > 0;
            case "lettre" -> Progres.tues(Espece.MASTODONTE) > 0;
            case "cailloux" -> Progres.compte("dechet.caillou") >= 10;
            case "tasse" -> chapitreSousCafe();
            case "fiole" -> Progres.compte(CAFE_BU) > 0;
            default -> true;
        };
    }
    /** Combien de souvenirs on a, et combien il y en a en tout (l'album, lui, est toujours là). */
    public static int souvenirs() { return (int) SOUVENIRS.objets.stream().filter(o -> !o.id.equals("album") && gagne(o.id)).count(); }
    public static int tousLesSouvenirs() { return SOUVENIRS.objets.size() - 1; }
    private static boolean chapitre(int n) { return Progres.chapitre(n, "normal", "hardcore") == 5; }
    private static boolean chapitreSousCafe() { return IntStream.rangeClosed(1, 5).anyMatch(n -> Progres.chapitre(n, "cafe") == 5); }

    /* ---------- Pour les succès du camp ---------- */
    /** Ce qu'on a touché au camp, et les tentes d'où on s'est fait sortir. */
    public static final String TOUCHE = "camp.touche", VIREE = "camp.viree";
    /** Une fois de plus dans cette liste, si elle n'y était pas. */
    static void noter(String liste, String quoi) {
        if (!Progres.ajouter(liste, quoi)) return;
        Progres.verifierSucces();
        Sauvegarde.sauver();
    }

    /* ---------- Le café bizarre : la sauvegarde ne disait que s'il fait encore effet ---------- */
    private static final String CAFE_BU = "cafeBu", MIGREE = "tentesMigrees";
    public static void cafeBu() { Progres.auMoins(CAFE_BU, 1); }
    /** Une sauvegarde d'avant les tentes : on reconnaît qui en a déjà bu. */
    public static void migrer() {
        if (Progres.compte(MIGREE) > 0) return;
        if (Vertige.sousCafe() || chapitreSousCafe()) cafeBu();
        Sauvegarde.poser(MIGREE, 1);
    }

    /** Les zones à toucher, en pixels de la tente : jamais plus petites que « cote » quand il y a la place, et jamais l'une sur l'autre. */
    static List<Boite> elargir(List<Boite> l, double cote) {
        double[][] r = l.stream().map(b -> {
            double dx = Math.max(0, cote - b.l()) / 2, dy = Math.max(0, cote - b.h()) / 2;
            return new double[] { b.x() - dx, b.y() - dy, b.x() + b.l() + dx, b.y() + b.h() + dy };
        }).toArray(double[][]::new);
        for (int i = 0; i < r.length; i++) for (int j = i + 1; j < r.length; j++) {
            if (r[i][0] >= r[j][2] || r[j][0] >= r[i][2] || r[i][1] >= r[j][3] || r[j][1] >= r[i][3]) continue;
            Boite a = l.get(i), b = l.get(j);
            double droite = b.x() - a.x() - a.l(), gauche = a.x() - b.x() - b.l(), bas = b.y() - a.y() - a.h(), haut = a.y() - b.y() - b.h(), plus = Math.max(Math.max(droite, gauche), Math.max(bas, haut));
            if (plus < 0) continue;            // l'un est posé sur l'autre : celui de devant gagne
            // On coupe au milieu du vide qui les sépare
            if (plus == droite) r[i][2] = r[j][0] = (a.x() + a.l() + b.x()) / 2;
            else if (plus == gauche) r[j][2] = r[i][0] = (b.x() + b.l() + a.x()) / 2;
            else if (plus == bas) r[i][3] = r[j][1] = (a.y() + a.h() + b.y()) / 2;
            else r[j][3] = r[i][1] = (b.y() + b.h() + a.y()) / 2;
        }
        return Arrays.stream(r).map(q -> new Boite(q[0], q[1], q[2] - q[0], q[3] - q[1])).toList();
    }
}
