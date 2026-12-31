package jeu.commandes;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.util.*;
import jeu.Fenetre;
import jeu.ecrans.EcranJeu;
import jeu.modes.Duo;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** La manette, lue par Windows (xinput1_4.dll) : aucune bibliothèque à ajouter. Mêmes boutons que la version web :
 *  en partie, stick ou croix pour bouger, A ou la gâchette pour tirer (un appui, un tir), X, LB ou RB pour le pouvoir,
 *  Y pour une vie, Start pour la pause. Dans les menus, la croix ou le stick choisit, A valide et B revient.
 *  À deux, il peut y en avoir une par joueur ; seul, on se sert de l'une ou de l'autre. */
public final class Manette {
    public enum Bouton {
        HAUT(1), BAS(2), GAUCHE(4), DROITE(8), START(0x10), LB(0x100), RB(0x200), A(0x1000), B(0x2000), X(0x4000), Y(0x8000), GACHETTE(0x10000);
        public final int masque;
        Bouton(int masque) { this.masque = masque; }
    }
    /** Ce que la manette dit à cet instant : ses boutons, et son stick de -1 à 1 (vers la droite, vers le bas). */
    public record Etat(int boutons, double axeX, double axeY) {
        boolean appuye(Bouton b) { return (boutons & b.masque) != 0; }
    }
    /** D'où viennent les états : la vraie manette, ou une fausse pour les tests. Rend null si rien n'est branché. */
    public interface Source { Etat lire(); void vibrer(double force); }

    private static final double ZONE_MORTE = 0.3;
    public static volatile boolean vibrations = true;
    // Ce que chacun des deux joueurs doit sentir ; seul, on est le premier
    private static final double[] force = new double[2];
    private static final long[] fin = new long[2];
    public static void vibrer(double f, int millisecondes) { for (int i = 0; i < 2; i++) vibrer(i, f, millisecondes); }
    /** Seulement dans les mains de ce joueur (0 ou 1). */
    public static void vibrer(int joueur, double f, int millisecondes) { if (vibrations) { force[joueur] = f; fin[joueur] = System.nanoTime() + millisecondes * 1_000_000L; } }

    /** Une manette, ou sa place vide. */
    private static final class Poste {
        final Source source;
        Etat avant;                               // null : rien n'est branché
        double envoyee;
        int stick;                                // la dernière direction poussée au stick, pour n'avancer que d'un cran
        int joueur = INCONNU;                     // à deux, qui la tient : 0 ou 1, ou personne
        boolean choisi;                           // … parce qu'on l'a demandé
        long finSignal;                           // elle vibre un peu pour dire « c'est moi »
        Poste(Source source) { this.source = source; }
    }
    private static final int PERSONNE = -1, INCONNU = -2;
    private static Poste[] postes = { };
    private static Poste active;                  // seul, celle dont on s'est servi en dernier
    private static Poste enCours;                 // celle dont on traite les boutons

    public static boolean branchee() { return nombre() > 0; }
    /** Est-ce avec elle qu'on joue en ce moment ? (le clavier et la souris la font oublier) */
    public static boolean sert;
    private static int nombre() { return (int) Arrays.stream(postes).filter(q -> q.avant != null).count(); }
    private static Poste de(int joueur) { for (Poste q : postes) if (q.avant != null && q.joueur == joueur) return q; return null; }
    /** À deux, ce joueur a-t-il une manette ? */
    public static boolean tenue(int joueur) { return de(joueur) != null; }
    /** À deux, le joueur dont on traite la manette (-1 : personne). */
    public static int auteur() { return enCours != null ? enCours.joueur : Duo.manette(); }
    /** Donne une manette à ce joueur, ou la lui reprend. */
    public static void donner(int joueur) {
        Poste q = de(joueur);
        if (q != null) q.joueur = PERSONNE;
        else {
            q = de(PERSONNE) != null ? de(PERSONNE) : de(1 - joueur);
            if (q == null) return;
            q.joueur = joueur;
            q.finSignal = System.nanoTime() + 200_000_000L;
        }
        q.choisi = true;
        if (nombre() == 1) Sauvegarde.ecrire("duo.manette", q.joueur);
    }

    public Manette(Source... sources) { postes = Arrays.stream(sources).map(Poste::new).toArray(Poste[]::new); active = null; }

    /** À chaque image. actif : la fenêtre est au premier plan. */
    public void maj(Fenetre f, boolean actif) {
        for (Poste q : postes) try { enCours = q; maj(f, actif, q); } finally { enCours = null; }
    }
    private static boolean aDeux(Fenetre f) { return f.ecran() instanceof EcranJeu j && j.deuxJoueurs(); }
    private static void maj(Fenetre f, boolean actif, Poste q) {
        vibrer(f, q);
        Etat e = q.source.lire();
        if (e == null) { if (q.avant != null) debranchee(f, q); return; }
        if (q.avant == null) {
            q.avant = e;       // (un bouton déjà enfoncé ne compte pas)
            attribuer(f, q);
            if (active == null) active = q;
            String mot = "🎮 Manette connectée : A tirer · X pouvoir · Y acheter une vie · Start pause";
            if (!Progres.ANNONCES.contains(mot)) Progres.annoncer(mot);
            q.finSignal = System.nanoTime() + 150_000_000L;
        }
        Etat avant = q.avant;
        q.avant = e;
        if (!actif) return;
        if (e.boutons != 0 || Math.abs(e.axeX) > 0.5 || Math.abs(e.axeY) > 0.5) { active = q; sert = true; }
        if (f.ecran() instanceof EcranJeu j && (j.deuxJoueurs() || active == q)) {
            double axe = Math.abs(e.axeY) > ZONE_MORTE ? e.axeY : (e.appuye(Bouton.BAS) ? 1 : 0) - (e.appuye(Bouton.HAUT) ? 1 : 0);
            j.commander(axe, e.appuye(Bouton.A) || e.appuye(Bouton.GACHETTE), e.appuye(Bouton.DROITE) || e.axeX > 0.5, e.appuye(Bouton.GAUCHE) || e.axeX < -0.5);
        }
        for (Bouton b : Bouton.values()) if (e.appuye(b) && !avant.appuye(b)) appui(f, b);
        int pousse = e.axeY < -0.5 ? Bouton.HAUT.masque : e.axeY > 0.5 ? Bouton.BAS.masque : e.axeX < -0.5 ? Bouton.GAUCHE.masque : e.axeX > 0.5 ? Bouton.DROITE.masque : 0;
        if (pousse != q.stick) for (Bouton b : Bouton.values()) if (b.masque == pousse) appui(f, b);
        q.stick = pousse;
    }
    private static void vibrer(Fenetre f, Poste q) {
        long t = System.nanoTime();
        int i = aDeux(f) ? q.joueur : q == active ? 0 : PERSONNE;
        double voulue = i >= 0 && t < fin[i] ? force[i] : vibrations && t < q.finSignal ? 0.4 : 0;
        if (voulue != q.envoyee) q.source.vibrer(q.envoyee = voulue);
    }
    /** Débranchée dans les mains de quelqu'un qui joue : pause. */
    private static void debranchee(Fenetre f, Poste q) {
        boolean jouait = aDeux(f) ? q.joueur >= 0 : q == active;
        if (jouait && f.ecran() instanceof EcranJeu j) { j.commander(0, false, false, false); j.perdreFocus(); Progres.annoncerVite("🎮 Manette débranchée"); }
        q.avant = null;
        sert = false;
        q.stick = 0;
        q.envoyee = 0;
        if (q == active) active = Arrays.stream(postes).filter(r -> r.avant != null).findFirst().orElse(null);
    }
    /** Qui la tient, à deux. Revenue, elle retourne à son joueur ; une seconde manette va à celui qui n'en a pas. */
    private static void attribuer(Fenetre f, Poste q) {
        Poste autre = Arrays.stream(postes).filter(r -> r != q && r.avant != null).findFirst().orElse(null);
        if (autre == null) { if (q.joueur == INCONNU) q.joueur = Duo.manette(); return; }
        if (q.joueur >= 0 && q.joueur != autre.joueur) return;
        if (!aDeux(f) && !autre.choisi) { for (int i = 0; i < postes.length; i++) postes[i].joueur = i; return; }   // (la première au premier)
        q.joueur = autre.joueur >= 0 ? 1 - autre.joueur : 1;
    }
    private static void appui(Fenetre f, Bouton b) {
        if (f.ecran().manette(b)) return;
        switch (b) {
            case HAUT -> f.ui.deplacer(0, -1);
            case BAS -> f.ui.deplacer(0, 1);
            case GAUCHE -> f.ui.deplacer(-1, 0);
            case DROITE -> f.ui.deplacer(1, 0);
            case A, START -> f.ui.valider();
            case B -> f.ecran().retour();
            default -> { }
        }
    }

    /** Les manettes Xbox et compatibles, par XInput. */
    public static final class XInput implements Source {
        private static final int BRANCHEE = 0;
        private static final boolean[] PRISES = new boolean[4];     // Windows en connaît quatre : chacune à un seul poste
        private static long prochaineRecherche;
        private static int candidate;
        private final MemorySegment etat = Arena.global().allocate(16, 4), moteurs = Arena.global().allocate(4, 2);
        private MethodHandle lire, vibrer;
        private int numero = -1;
        private boolean cherche;                                    // il a déjà fait le tour une fois

        public XInput() {
            try {
                SymbolLookup dll = SymbolLookup.libraryLookup("xinput1_4.dll", Arena.global());
                FunctionDescriptor d = FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS);
                lire = Linker.nativeLinker().downcallHandle(dll.find("XInputGetState").orElseThrow(), d);
                vibrer = Linker.nativeLinker().downcallHandle(dll.find("XInputSetState").orElseThrow(), d);
            } catch (RuntimeException e) { System.err.println("Pas de manette possible : " + e.getMessage()); }
        }
        private static int appeler(MethodHandle h, int n, MemorySegment m) {
            try { return (int) h.invokeExact(n, m); } catch (Throwable e) { throw new IllegalStateException(e); }
        }
        @Override public Etat lire() {
            if (lire == null) return null;
            if (numero < 0) {
                if (!cherche) { cherche = true; for (int n = 0; n < 4 && numero < 0; n++) essayer(n); }
                else if (System.nanoTime() > prochaineRecherche) {   // demander une manette absente est lent : une seule à la fois, deux fois par seconde
                    prochaineRecherche = System.nanoTime() + 500_000_000L;
                    essayer(candidate = (candidate + 1) % 4);
                }
                if (numero < 0) return null;
            } else if (appeler(lire, numero, etat) != BRANCHEE) { PRISES[numero] = false; numero = -1; return null; }
            int boutons = etat.get(ValueLayout.JAVA_SHORT, 4) & 0xFFFF;
            if ((etat.get(ValueLayout.JAVA_BYTE, 7) & 0xFF) > 30) boutons |= Bouton.GACHETTE.masque;
            return new Etat(boutons, etat.get(ValueLayout.JAVA_SHORT, 8) / 32767.0, -etat.get(ValueLayout.JAVA_SHORT, 10) / 32767.0);
        }
        private void essayer(int n) { if (!PRISES[n] && appeler(lire, n, etat) == BRANCHEE) { numero = n; PRISES[n] = true; } }
        @Override public void vibrer(double force) {
            if (numero < 0) return;
            moteurs.set(ValueLayout.JAVA_SHORT, 0, (short) (int) (65535 * Math.min(1, force)));
            moteurs.set(ValueLayout.JAVA_SHORT, 2, (short) (int) (force == 0 ? 0 : 65535 * Math.min(1, force * 0.6 + 0.2)));
            appeler(vibrer, numero, moteurs);
        }
    }
}
