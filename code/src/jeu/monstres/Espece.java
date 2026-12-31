package jeu.monstres;

import java.awt.image.BufferedImage;
import jeu.base.Images;
import jeu.campagne.Campagne;
import jeu.partie.Partie;

/** Toutes les espèces de monstres et leurs réglages.
 *  Vitesses en pixels par seconde, durées en secondes ; n = normal, h = hardcore. */
public enum Espece {
    //          nom                  dossier  images taille pts pv  vitesse n/h  hasard image  intervalle   première    remplace
    NORMAL     ("Le Zombie",         "zombie",      6, 64,  10, 1, 120, 180, 60, 0.27, 0, 0,     0, 0,     0),
    TANK       ("Le Tank",           "tank",       12, 64,  50, 3,  30,  30, 30, 0.2,  13, 13,   0, 0,     0.25),
    MAGICALGIRL("La Magical Girl",   "magicalgirl",12, 64,  40, 2,  70,  70, 30, 0.15, 0, 10,    0, 20,    0.25),
    JOGGEUR    ("Le Joggeur",        "joggeur",    12, 64,  30, 1,  75,  95, 20, 0.08, 12, 12,   25, 25,   0.25),
    EMEUTE     ("L'Anti-émeute",     null,          0, 64,  35, 3,  42,  46, 10, 0.1,  18, 40,   40, 180,  0.25),
    PONDEUSE   ("La Pondeuse",       "pondeuse",   12, 64,  30, 1,  26,  32,  6, 0.14, 17, 25,   60, 90,   0.25),
    LARVE      ("La Larve",          "larve",       8, 40,   5, 1,  55,  65, 15, 0.06, 0, 0,     0, 0,     0),
    INFIRMIER  ("L'Infirmier",       "infirmier",  12, 64,  40, 2,  32,  38,  6, 0.12, 24, 30,   90, 120,  0.25),
    BOXEUR     ("Le Boxeur",         "boxeur",     12, 64,  45, 1,  70,  70, 15, 0.07, 0, 28,    0, 150,   0.25),
    POURRI     ("Le Pourri",         "pourri",      6, 64,  10, 1,  70,  85, 15, 0.24, 14, 16,   30, 45,   1),
    RAMPANT    ("Le Pourri",         "rampant",     8, 48,  15, 1,  36,  44,  8, 0.12, 0, 0,     0, 0,     0),
    EMEUTIER   ("L'Émeutier",        "emeutier",    6, 64,  25, 2, 100, 140, 30, 0.24, 20, 22,   80, 100,  0.25),
    MINEUR     ("Le Mineur",         "mineur",      6, 64,  30, 2,  30,  36,  6, 0.3,  24, 26,   100, 130, 0.25),
    PROMENEUR  ("Le Promeneur",      "promeneur",   6, 64,  30, 2,  36,  42,  6, 0.34, 22, 26,   70, 100,  1),
    CHIEN      ("Le Chien",          "chien",       8, 48,  20, 1, 150, 175, 10, 0.06, 0, 0,     0, 0,     0),
    CHANTEUSE  ("La Diva",           "chanteuse",  12, 64,  45, 2,  40,  40,  8, 0.18, 0, 30,    0, 120,   0.5),
    TOMBE      ("La Tombe",          null,          0, 32,   5, 2,   0,   0,  0, 1,    0, 0,     0, 0,     0),
    DANSEUR    ("Le Danseur",         "danseur",     6, 64,  40, 2,  80,  80, 15, 0.16, 0, 0,     0, 0,     0),
    GUETTEUR   ("Le Guetteur",       "guetteur",    6, 64,  40, 2,  40,  46,  6, 0.3,  28, 26,   110, 130, 0.5),
    ARCHIVISTE ("L'Archiviste",      "archiviste",  6, 64,  40, 2,  95, 115, 15, 0.16, 0, 0,     0, 0,     0),
    COBAYE     ("Le Cobaye",         "cobaye",      6, 64,  35, 2, 115, 135, 15, 0.09, 0, 0,     0, 0,     0),
    MASTODONTE ("LE MASTODONTE",     "mastodonte",  8, 128, 500, 32, 20, 20,  0, 0.15, 0, 0,     0, 0,     0),
    FOSSOYEUR  ("LE FOSSOYEUR",      "fossoyeur",   8, 128, 500, 30, 26, 26,  0, 0.16, 0, 0,     0, 0,     0),
    FERRAILLEUR("LE FERRAILLEUR",    "ferrailleur", 8, 128, 600, 20, 24, 24,  0, 0.18, 0, 0,     0, 0,     0),
    CANDIDAT   ("LE CANDIDAT",       "candidat",    8, 128, 700, 26, 34, 34,  0, 0.16, 0, 0,     0, 0,     0),
    PATIENT    ("LE PATIENT ZÉRO",   "patientzero", 8, 128, 800, 60, 14, 17,  0, 0.15, 0, 0,     0, 0,     0);

    /** L'ordre d'arrivée des boss (puis on recommence). */
    public static final Espece[] BOSS = { MASTODONTE, FOSSOYEUR, FERRAILLEUR, CANDIDAT };

    public final String nom;
    public final int taille, points, pv;
    public final double vitesseN, vitesseH, vitesseHasard, dureeImage, intervalleN, intervalleH, premiereN, premiereH, remplacement;
    public final BufferedImage[] marche;

    Espece(String nom, String dossier, int images, int taille, int points, int pv, double vitesseN, double vitesseH, double vitesseHasard,
           double dureeImage, double intervalleN, double intervalleH, double premiereN, double premiereH, double remplacement) {
        this.nom = nom; this.taille = taille; this.points = points; this.pv = pv;
        this.vitesseN = vitesseN; this.vitesseH = vitesseH; this.vitesseHasard = vitesseHasard; this.dureeImage = dureeImage;
        this.intervalleN = intervalleN; this.intervalleH = intervalleH; this.premiereN = premiereN; this.premiereH = premiereH;
        this.remplacement = remplacement;
        this.marche = switch (name()) {
            case "EMEUTE" -> Images.serie("monstres/emeute/garde", 12);
            case "TOMBE" -> Images.serie("monstres/tombe/tombe", 3);
            case "GUETTEUR", "ARCHIVISTE", "COBAYE", "PATIENT" -> provisoire("monstres/" + dossier + "/marche", switch (name()) { case "GUETTEUR" -> "promeneur"; case "ARCHIVISTE" -> "infirmier"; case "COBAYE" -> "boxeur"; default -> "mastodonte"; }, images);
            default -> Images.serie("monstres/" + dossier + "/marche", images);
        };
    }

    /** Ses images, ou celles d'un autre en attendant qu'elles soient dessinées. */
    private static BufferedImage[] provisoire(String chemin, String remplacant, int images) {
        BufferedImage[] s = Images.toutes(chemin);
        return s.length > 0 ? s : Images.serie("monstres/" + remplacant + "/marche", images);
    }

    /** Son nom dans la sauvegarde. */
    public String id() { return name().toLowerCase(); }
    /** Ceux du chapitre 5 ne viennent dans les autres modes qu'une fois croisés dans la campagne. */
    public boolean connue() {
        String mission = this == GUETTEUR ? "c5m2" : this == ARCHIVISTE ? "c5m4" : this == PATIENT ? "c5m5" : "";
        return mission.isEmpty() || Campagne.introVue(mission) || Campagne.passee(mission);
    }
    /** Il a une voix de zombie : ni les bêtes, ni les tombes. */
    public boolean parle() { return this != CHIEN && this != LARVE && this != TOMBE; }
    public boolean femme() { return this == TANK || this == MAGICALGIRL || this == PONDEUSE || this == CHANTEUSE; }
    public boolean estBoss() { return ordinal() >= MASTODONTE.ordinal(); }

    /** Fabrique le monstre : chacun a sa classe quand il a un comportement à lui. */
    public Monstre creer(Partie p) {
        return switch (this) {
            case NORMAL -> new Zombie(p);
            case TANK -> new Tank(p);
            case LARVE -> new Larve(p);
            case MAGICALGIRL -> new MagicalGirl(p);
            case JOGGEUR -> new Joggeur(p);
            case EMEUTE -> new AntiEmeute(p);
            case PONDEUSE -> new Pondeuse(p);
            case INFIRMIER -> new Infirmier(p);
            case BOXEUR -> new Boxeur(p);
            case POURRI -> new Pourri(p);
            case RAMPANT -> new Rampant(p);
            case EMEUTIER -> new Emeutier(p);
            case MINEUR -> new Mineur(p);
            case PROMENEUR -> new Promeneur(p);
            case CHIEN -> new Chien(p);
            case CHANTEUSE -> new Chanteuse(p);
            case TOMBE -> new Tombe(p);
            case DANSEUR -> new Danseur(p);
            case GUETTEUR -> new Guetteur(p);
            case ARCHIVISTE -> new Archiviste(p);
            case COBAYE -> new Cobaye(p);
            case PATIENT -> new Patient(p);
            case MASTODONTE -> new Mastodonte(p);
            case FOSSOYEUR -> new Fossoyeur(p);
            case FERRAILLEUR -> new Ferrailleur(p);
            case CANDIDAT -> new Candidat(p);
        };
    }
}
