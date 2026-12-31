package jeu.poker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Une partie de Texas Hold'em : les donnes, les mises, la triche et les accusations. Elle ne sait rien de l'écran ni de la sauvegarde. */
public final class Partie {
    public enum Phase { PREFLOP, FLOP, TOURNANT, RIVIERE, FIN }
    /** Ce qui vient d'arriver, pour l'écran. */
    public enum Fait { MAIN, CARTE, MISE, TOUT, COUCHE, GESTE, PRIS, ERREUR, REUSSI, JOUEUR_PRIS, JOUEUR_VIRE, GAGNE }
    public record Evenement(Fait fait, Siege qui, int points) { }

    static final int DEPART = 100, PAS = 100;                   // la grosse blinde, et de combien on relance au moins
    public static final int PRISES = 2;                          // autant de fois pris : on est viré
    /** Le temps que dure une tricherie, et celui où l'on voit qu'une tête va se tourner. */
    public static final double DUREE = 2, PREVENIR = 0.6;
    private static final double SOUFFLER = 0.8;                  // avant de retourner les cartes suivantes

    public final List<Siege> sieges = new ArrayList<>();
    public final Siege joueur;
    public final List<Carte> table = new ArrayList<>();          // celles de tout le monde
    public final List<Evenement> faits = new ArrayList<>();      // à lire puis à vider
    private final Random hasard;
    private final Cerveau cerveau;
    private List<Carte> paquet = List.of();
    private Phase phase = Phase.FIN;
    private Siege tour;
    private int donneur, relances, main;
    public int prises;                                           // combien de fois on a pris le joueur
    private double audace, souffle;

    // La tricherie en cours
    private double progres = -1;                                 // secondes déjà passées (-1 : aucune)
    private Siege cible;                                         // celui dont on regarde les cartes ; null : on sort un as
    private boolean asSorti;

    public List<Siege> gagnants = List.of();
    public boolean montrees;                                     // on est allé jusqu'au bout : les cartes se voient

    public Partie(Caractere joueur, int points, List<Caractere> autres, java.util.function.ToIntFunction<Caractere> bourses, Random hasard) {
        this.hasard = hasard;
        cerveau = new Cerveau(hasard);
        this.joueur = new Siege(joueur, true, points);
        sieges.add(this.joueur);
        for (Caractere c : autres) { Siege s = new Siege(c, false, bourses.applyAsInt(c)); s.fiabilite = 0.58 + 0.16 * hasard.nextDouble(); s.regard = 0.5 + tranquille(s); sieges.add(s); }
        donneur = hasard.nextInt(sieges.size());
    }

    /* ---------- Où on en est ---------- */
    public Phase phase() { return phase; }
    public Siege tour() { return tour; }
    public int main() { return main; }
    int relances() { return relances; }
    double audaceDuJoueur() { return audace; }
    public List<Siege> enMain() { return sieges.stream().filter(Siege::enMain).toList(); }
    public List<Siege> adversaires() { return sieges.subList(1, sieges.size()); }
    public int pot() { return sieges.stream().mapToInt(s -> s.mise).sum(); }
    int miseMax() { return enMain().stream().mapToInt(s -> s.mise).max().orElse(0); }
    /** Ce qu'il doit ajouter pour rester ; tout ce qu'il a, s'il n'a pas assez. */
    public int aSuivre(Siege s) { return Math.min(s.points, Math.max(0, miseMax() - s.mise)); }
    /** De combien celui qui joue peut relancer : jamais plus que ce qu'un autre pourrait suivre. */
    public int relanceMax() {
        if (tour == null) return 0;
        int autres = enMain().stream().filter(s -> s != tour).mapToInt(s -> s.points + s.mise).max().orElse(0);
        return Math.max(0, Math.min(tour.points + tour.mise, autres) - miseMax());
    }
    /** Ses cartes et celles de la table. */
    public List<Carte> visibles(Siege s) { List<Carte> l = new ArrayList<>(s.cartes); l.addAll(table); return l; }
    /** Il a de quoi jouer une autre main, et il reste quelqu'un en face. */
    public boolean peutContinuer() { return prises < PRISES && joueur.points >= DEPART && adversaires().stream().anyMatch(s -> s.points >= DEPART); }

    /* ---------- Une main ---------- */
    public void donner() {
        if (phase != Phase.FIN || !peutContinuer()) return;
        main++;
        montrees = asSorti = false;
        gagnants = List.of();
        progres = -1;
        table.clear();
        paquet = Carte.paquet();
        Collections.shuffle(paquet, hasard);
        for (Siege s : sieges) {
            s.cartes.clear();
            s.mise = s.gain = 0; s.action = ""; s.geste = 0;
            s.couche = s.tic = s.triche = s.bluffe = s.louche = s.accuse = s.vu = false;
            s.absent = s.points < DEPART;
            if (!s.humain) s.mefiance += (s.qui.mefiance - s.mefiance) * 0.06;
            if (!s.absent) for (int i = 0; i < 2; i++) s.cartes.add(tirer());
        }
        faits.add(new Evenement(Fait.MAIN, joueur, 0));
        donneur = apres(donneur);
        int petite = enMain().size() == 2 ? donneur : apres(donneur), grosse = apres(petite);
        blinde(sieges.get(petite), DEPART / 2, "Petite blinde");
        blinde(sieges.get(grosse), DEPART, "Grosse blinde");
        phase = Phase.PREFLOP;
        ouvrir(grosse);
    }
    /** Le suivant qui joue cette main. */
    private int apres(int i) { do i = (i + 1) % sieges.size(); while (!sieges.get(i).enMain()); return i; }
    private Carte tirer() { return paquet.remove(paquet.size() - 1); }
    private void payer(Siege s, int n) { s.points -= n; s.mise += n; if (n > 0) s.main = 0.9; }
    private void blinde(Siege s, int n, String nom) { payer(s, n); s.action = nom; }

    /** Un tour de mises commence, après celui-là. */
    private void ouvrir(int i) {
        relances = 0;
        for (Siege s : sieges) s.parle = false;
        if (phase == Phase.RIVIERE) for (Siege s : adversaires()) if (s.enMain() && !s.qui.ditLeBluff()) tiquer(s, false);
        tour = sieges.get(i);
        suivant();
    }
    private void suivant() {
        if (enMain().size() < 2) { finir(); return; }
        int i = sieges.indexOf(tour), max = miseMax();
        for (int k = 1; k <= sieges.size(); k++) {
            Siege s = sieges.get((i + k) % sieges.size());
            if (!s.enMain() || s.points == 0) continue;
            if (s.mise < max || !s.parle && enMain().stream().anyMatch(q -> q != s && q.points > 0)) { tour = s; return; }
        }
        tour = null;                                             // tout le monde a parlé : les cartes suivantes, dans un instant
        souffle = SOUFFLER;
    }
    private void etape() {
        if (phase == Phase.RIVIERE) { finir(); return; }
        phase = Phase.values()[phase.ordinal() + 1];
        for (int k = phase == Phase.FLOP ? 3 : 1; k > 0; k--) table.add(tirer());
        for (Siege s : sieges) if (s.enMain() && s.points > 0) s.action = "";
        faits.add(new Evenement(Fait.CARTE, joueur, 0));
        ouvrir(donneur);
    }
    private void finir() {
        List<Siege> l = enMain();
        montrees = l.size() > 1;
        phase = Phase.FIN;
        tour = null;
        progres = -1;
        if (montrees) partager(l); else l.getFirst().gain = pot();
        gagnants = l.stream().filter(s -> s.gain > 0).toList();
        for (Siege s : adversaires()) if (s.mise > DEPART) s.perdues += gagnants.contains(joueur) ? 1 : gagnants.contains(s) ? -1 : 0;
        for (Siege s : gagnants) { s.points += s.gain; faits.add(new Evenement(Fait.GAGNE, s, s.gain)); }
        audace *= 0.93;
        for (Siege s : sieges) s.mise = 0;
    }
    /** On ne gagne à chacun que ce qu'on a misé soi-même : le pot se partage par tranches. */
    private void partager(List<Siege> l) {
        // Ce que personne n'a pu suivre revient d'abord à celui qui l'a misé
        Siege gros = l.stream().max(java.util.Comparator.comparingInt(s -> s.mise)).get();
        int second = sieges.stream().filter(s -> s != gros).mapToInt(s -> s.mise).max().orElse(0);
        if (gros.mise > second) { gros.points += gros.mise - second; gros.mise = second; }
        int bas = 0;
        for (int haut : l.stream().mapToInt(s -> s.mise).sorted().distinct().toArray()) {
            int part = 0, de = bas, a = haut;
            for (Siege s : sieges) part += Math.max(0, Math.min(s.mise, a) - de);
            List<Siege> pour = l.stream().filter(s -> s.mise >= a).toList();
            int force = pour.stream().mapToInt(s -> Combinaison.force(visibles(s))).max().getAsInt();
            List<Siege> mieux = pour.stream().filter(s -> Combinaison.force(visibles(s)) == force).toList();
            for (Siege s : mieux) s.gain += part / mieux.size() / 10 * 10;
            mieux.getFirst().gain += part - part / mieux.size() / 10 * 10 * mieux.size();
            bas = haut;
        }
        // Quelqu'un avait misé davantage, puis s'est couché ou s'est fait prendre
        int reste = pot() - l.stream().mapToInt(s -> s.gain).sum();
        if (reste > 0) l.stream().filter(s -> s.gain > 0).max(java.util.Comparator.comparingInt(s -> s.mise)).get().gain += reste;
    }

    /* ---------- Ce que chacun fait à son tour ---------- */
    public void seCoucher() {
        if (tour == null) return;
        tour.couche = true; tour.tic = false; tour.action = "Se couche";
        if (tour == joueur) progres = -1;
        faits.add(new Evenement(Fait.COUCHE, tour, 0));
        suivant();
    }
    public void suivre() {
        if (tour == null) return;
        int n = aSuivre(tour);
        payer(tour, n);
        tour.action = n == 0 ? "Check" : tour.points == 0 ? "Tapis" : "Suit";
        tour.parle = true;
        if (n > 0) faits.add(new Evenement(Fait.MISE, tour, n));
        suivant();
    }
    /** Suivre, plus autant ; ramené à ce qu'un autre peut encore payer. */
    public void relancer(int plus) {
        plus = Math.min(plus, relanceMax());
        if (tour == null || plus <= 0) { suivre(); return; }
        int n = miseMax() - tour.mise + plus;
        if (tour.humain) audace += (Math.min(1, n / (0.6 * (tour.points + tour.mise))) - audace) * 0.12;
        payer(tour, n);
        relances++;
        tour.action = tour.points == 0 ? "Tapis" : "Relance de " + String.format(java.util.Locale.FRANCE, "%,d", plus).replace('\u202f', '\u00a0');
        tour.parle = true;
        faits.add(new Evenement(tour.points == 0 ? Fait.TOUT : Fait.MISE, tour, n));
        suivant();
    }
    /** Un adversaire joue. */
    public void jouer() {
        Siege s = tour;
        if (s == null || s.humain) return;
        if (phase == Phase.FLOP && !s.louche) gesticuler(s);
        int n = cerveau.decider(this, s);
        s.tic = false;
        if (n >= 0) tiquer(s, n > 0);
        if (n < 0) seCoucher(); else if (n == 0) suivre(); else relancer(n);
    }

    /* ---------- Les tics ---------- */
    /** À la rivière, une bonne main (ou rien du tout, chez le Soldat) se lit parfois avant même qu'il ait misé ; un bluff, au moment où il relance. */
    private void tiquer(Siege s, boolean relance) {
        if (s.qui.ditLeBluff() ? !relance : phase != Phase.RIVIERE) return;
        s.tic = hasard.nextDouble() < envie(s, vrai(s));
    }
    /** Ce que son tic annonce est-il vrai ? */
    boolean vrai(Siege s) {
        if (s.qui.ditLeBluff()) return s.bluffe;
        double c = cerveau.chances(s.cartes, table, enMain().size() - 1) * enMain().size();   // 1 : une main moyenne
        return s.qui == Caractere.SOLDAT ? c < 0.6 : c > 1.45;
    }
    /** La chance de montrer son tic. Elle est réglée pour qu'un tic vu dise vrai environ « fiabilité » fois ; à force de perdre contre le joueur, il fait semblant. */
    private static double envie(Siege s, boolean vrai) {
        double f = s.perdues >= 4 ? 0.38 : s.fiabilite, h = s.qui.habitude, oui = 0.75, non = oui * h * (1 - f) / (f * (1 - h));
        if (non > 0.9) { oui *= 0.9 / non; non = 0.9; }
        return vrai ? oui : non;
    }

    /* ---------- Le temps passe ---------- */
    /** Les têtes se tournent, la tricherie avance, les cartes suivantes arrivent. */
    public void avancer(double dt) {
        for (Siege s : adversaires()) {
            s.geste = Math.max(0, s.geste - dt);
            s.main = Math.max(0, s.main - dt);
            s.accuseur = Math.max(0, s.accuseur - dt);
            if (s.absent) continue;
            s.regard -= dt;
            if (s.regard < -s.duree) { s.duree = 0.9 + 0.9 * hasard.nextDouble(); s.regard = PREVENIR + tranquille(s); }
        }
        if (progres >= 0) {
            Siege vu = adversaires().stream().filter(Siege::nousRegarde).findFirst().orElse(null);
            if (vu != null) prendre(vu); else if ((progres += dt) >= DUREE) reussir();
        }
        if (phase != Phase.FIN && tour == null && (souffle -= dt) <= 0) etape();
    }
    /** Le temps qu'il passe sans nous regarder : de moins en moins, plus il se méfie. */
    private double tranquille(Siege s) { return (8 - 6.5 * s.mefiance) * (0.5 + hasard.nextDouble()); }

    /* ---------- Tricher ---------- */
    private boolean peutTricher() { return joueur.enMain() && phase != Phase.FIN && progres < 0; }
    /** Un as contre l'une de nos deux cartes, une fois par main. */
    public boolean peutSortirUnAs() { return peutTricher() && !asSorti; }
    public void sortirUnAs() { if (peutSortirUnAs()) commencer(null); }
    /** Les deux cartes de quelqu'un, jusqu'à la fin de la main. */
    public boolean peutRegarder(Siege s) { return peutTricher() && !s.humain && s.enMain() && !s.vu; }
    public void regarder(Siege s) { if (peutRegarder(s)) commencer(s); }
    private void commencer(Siege s) { cible = s; progres = 0; for (Siege q : adversaires()) q.mefiance = Math.min(1, q.mefiance + 0.02); }
    /** On range tout avant la fin : rien n'est arrivé. */
    public void renoncer() { progres = -1; }
    /** Où en est la tricherie, de 0 à 1 ; négatif : aucune. */
    public double tricherie() { return progres < 0 ? -1 : progres / DUREE; }
    public Siege cible() { return cible; }
    private void reussir() {
        progres = -1;
        for (Siege q : adversaires()) q.mefiance = Math.min(1, q.mefiance + 0.14);
        if (cible != null) { if (!cible.enMain()) return; cible.vu = true; }
        else { asSorti = true; meilleurAs(); }
        faits.add(new Evenement(Fait.REUSSI, cible == null ? joueur : cible, 0));
    }
    /** L'as et la carte à remplacer qui font la meilleure main (un roi, s'il n'y a plus d'as). */
    private void meilleurAs() {
        List<Carte> moi = joueur.cartes, choix = null;
        Carte prise = null;
        int mieux = -1;
        for (int v = 14; v > 12 && choix == null; v--) for (Carte c : List.copyOf(paquet)) if (c.valeur() == v) for (int i = 0; i < 2; i++) {
            List<Carte> l = new ArrayList<>(moi);
            l.set(i, c);
            List<Carte> avec = new ArrayList<>(l);
            avec.addAll(table);
            int f = Combinaison.force(avec);
            if (f > mieux) { mieux = f; choix = l; prise = c; }
        }
        if (choix == null) return;
        paquet.remove(prise);
        moi.clear();
        moi.addAll(choix);
    }
    private void prendre(Siege s) {
        int n = joueur.mise;
        progres = -1;
        s.accuseur = 1.8;
        s.mefiance = Math.min(1, s.mefiance + 0.25);
        s.points += n;
        joueur.mise = 0;
        joueur.couche = true;
        joueur.action = "Pris !";
        faits.add(new Evenement(++prises >= PRISES ? Fait.JOUEUR_VIRE : Fait.JOUEUR_PRIS, s, n));
        reprendre(joueur);
    }

    /* ---------- Les autres trichent aussi ---------- */
    /** Un geste louche : il triche, ou il est juste maladroit. */
    private void gesticuler(Siege s) {
        double d = hasard.nextDouble(), t = s.qui.triche;
        if (d >= 1.5 * t) return;
        s.geste = 2.2;
        s.louche = true;
        faits.add(new Evenement(Fait.GESTE, s, 0));
        if (d >= t) return;
        s.triche = true;
        for (int k = 0, force = Combinaison.force(visibles(s)); k < 14; k++) {   // il choisit parmi quelques cartes
            int i = s.cartes.get(0).valeur() < s.cartes.get(1).valeur() ? 0 : 1;
            Carte c = paquet.get(hasard.nextInt(paquet.size())), avant = s.cartes.set(i, c);
            int f = Combinaison.force(visibles(s));
            if (f <= force) { s.cartes.set(i, avant); continue; }
            paquet.remove(c); force = f;
        }
    }
    /** Il faut un geste louche, et de quoi payer une erreur. */
    public boolean peutAccuser(Siege s) { return s.louche && !s.accuse && joueur.enMain() && s.enMain() && phase != Phase.FIN && joueur.points >= joueur.mise; }
    /** Tricheur : sa mise est à nous, il sort de la main. Sinon, on lui paie autant que la nôtre. */
    public void accuser(Siege s) {
        if (!peutAccuser(s)) return;
        s.accuse = true;
        if (s.triche) {
            int n = s.mise;
            s.mise = 0;
            joueur.points += n;
            s.couche = true; s.tic = false; s.action = "Pris !";
            faits.add(new Evenement(Fait.PRIS, s, n));
            reprendre(s);
            return;
        }
        int n = joueur.mise;
        joueur.points -= n;
        s.points += n;
        s.mefiance = Math.min(1, s.mefiance + 0.1);
        faits.add(new Evenement(Fait.ERREUR, s, n));
    }
    /** Quelqu'un sort de la main hors de son tour. */
    private void reprendre(Siege parti) { if (enMain().size() < 2) finir(); else if (tour == parti) suivant(); }
}
