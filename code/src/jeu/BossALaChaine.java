package jeu;

/** Les quatre boss l'un après l'autre, contre la montre. Le record est le temps le plus court, par perso et par difficulté. */
final class BossALaChaine extends Scenario {
    private static final double PAUSE = 4;            // le temps de souffler entre deux boss
    private final Perso perso;
    private final boolean hardcore, cafe;
    private double attente = 2.5, temps;
    private int vaincus;
    private boolean battu;
    private int avant;                                // l'ancien record, en dixièmes de seconde

    BossALaChaine(Perso perso, boolean hardcore, boolean cafe) { this.perso = perso; this.hardcore = hardcore; this.cafe = cafe; }

    @Override Partie partie() { return new Partie(perso, hardcore, false, cafe, this); }
    @Override Scenario nouveau() { return new BossALaChaine(perso, hardcore, cafe); }
    @Override String musique() { return p.hardcore ? "hardcore" : "normal"; }
    @Override String decor() { return new String[] { "desert", "ville", "metro", "desert" }[Math.min(vaincus, 3)]; }
    @Override void demarrer() { p.bandeau("BOSS À LA CHAÎNE"); }
    @Override boolean victoire() { return vaincus == Espece.BOSS.length; }
    @Override boolean termine() { return victoire(); }
    @Override double chrono() { return victoire() ? temps : p.temps; }
    @Override String hud() { return "Boss " + Math.min(vaincus + 1, Espece.BOSS.length) + " / " + Espece.BOSS.length; }

    @Override void maj(double dt) {
        if (p.boss != null || (attente -= dt) > 0) return;
        if (victoire()) { fin.run(); return; }
        p.bossApparus = vaincus + 1;                  // chacun est plus résistant que le précédent ; s'il est passé, le même revient
        p.faireVenirBoss(Espece.BOSS[vaincus]);
        attente = PAUSE;
    }
    @Override void tue(Monstre z) {
        if (!z.espece.estBoss() || victoire()) return;
        attente = PAUSE;
        if (++vaincus < Espece.BOSS.length) { p.bandeau(vaincus + " SUR " + Espece.BOSS.length); return; }
        temps = p.temps;
        p.bandeau("LES QUATRE Y SONT PASSÉS");
        if (!p.suivi.actif) return;                   // (partie trichée)
        int dixiemes = (int) Math.round(temps * 10);
        avant = record(perso, p.regles());
        battu = avant == 0 || dixiemes < avant;
        if (battu) Sauvegarde.ecrire(cle(perso, p.regles()), dixiemes);
    }

    private static String cle(Perso perso, String regles) { return "record." + perso.name().toLowerCase() + "." + regles + ".boss.temps"; }
    /** Le meilleur temps, en dixièmes de seconde (0 : aucun). */
    static int record(Perso perso, String regles) { return Sauvegarde.nombre(cle(perso, regles), 0); }
    /** Au moins une fois, avec n'importe qui : il en reste un record. */
    static boolean reussi() {
        for (Perso q : Perso.values()) for (String r : new String[] { "normal", "hardcore", "cafe" }) if (record(q, r) > 0) return true;
        return false;
    }
    /** 2:07,4 */
    static String duree(int dixiemes) { return Campagne.duree(dixiemes / 10) + "," + dixiemes % 10; }

    @Override String titreFin() { return victoire() ? "QUATRE BOSS, ZÉRO SURVIVANT" : "LA CHAÎNE S'ARRÊTE LÀ"; }
    @Override String texteFin() { return victoire() ? "Les quatre boss sont tombés. Il n'y a plus personne à qui se plaindre." : "Boss vaincus : " + vaincus + " / " + Espece.BOSS.length; }
    @Override String record() { return !battu || avant == 0 ? "" : "Nouveau record de " + perso.nom + " : " + duree((int) Math.round(temps * 10)) + " (avant : " + duree(avant) + ") !"; }
}
