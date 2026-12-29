package jeu.persos;

import java.awt.image.BufferedImage;
import jeu.base.Donnees;
import jeu.base.Images;

/** Les quatre personnages : leur arme et leur pouvoir. */
public enum Perso {
    SOLDAT("Soldat", "soldat", "soldat", 1.3, "Fusil", new Fusil(), 0.47, "Rafale", 28,
        "Le plus rapide. Balle à longue portée, une seule cible : il faut bien viser.",
        "Tir automatique très rapide pendant 3 s : balayez les lignes."),
    BRUTUS("Brutus", "brute", "brutus", 1.12, "Fusil à pompe", new Pompe(), 1, "Onde de choc", 30,
        "5 plombs en éventail : pas besoin de viser juste, mais portée limitée.",
        "Frappe le sol : la terre se fend sur tout l'écran ; chaque zombie perd un PV."),
    MIRA("Mira", "grenadier", "mira", 1, "Lance-grenades", new LanceGrenades(), 0.7, "Tapis de bombes", 30,
        "Explose au contact et blesse tout autour. Idéal contre les groupes.",
        "6 obus tombent sur les zombies les plus proches."),
    LASSIE("Lassie", "lassie", "lassie", 1.25, "Fusil électrique", new FusilElectrique(), 0.6, "Orage", 26,
        "Foxgirl électrique : la foudre saute d'un zombie à l'autre, jusqu'à 3. Agile, mais tire moins vite que le fusil.",
        "La foudre frappe chaque zombie à l'écran une fois.");

    final Arme arme;
    public final String id;                          // son nom dans les données de l'histoire
    public final String nom, nomArme, pouvoir, description, descriptionPouvoir;
    public final double vitesse, delaiTir;
    final int victimes;
    public final BufferedImage arret, tir;
    final BufferedImage[] marche;

    Perso(String nom, String id, String dossier, double vitesse, String nomArme, Arme arme, double delaiTir, String pouvoir, int victimes, String description, String descriptionPouvoir) {
        this.id = id; this.nom = nom; this.vitesse = vitesse; this.nomArme = nomArme; this.arme = arme; this.delaiTir = delaiTir; this.pouvoir = pouvoir;
        this.victimes = victimes; this.description = description; this.descriptionPouvoir = descriptionPouvoir;
        arret = Images.une("persos/" + dossier + "/arret");
        tir = Images.une("persos/" + dossier + "/tir");
        marche = Images.serie("persos/" + dossier + "/marche", 8);
    }
    /** Celui que nomment les données ; le Soldat, si elles n'en nomment pas. */
    public static Perso de(Donnees d) { for (Perso p : values()) if (p.id.equals(d.texte())) return p; return SOLDAT; }
    public double portee() { return arme.portee(); }
    public int cibles() { return arme.cibles(); }
}
