package jeu.commandes;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.util.*;
import jeu.Fenetre;
import jeu.ecrans.EcranJeu;
import jeu.progression.Progres;

/** La manette, lue par Windows (xinput1_4.dll) : aucune bibliothèque à ajouter. Mêmes boutons que la version web :
 *  en partie, stick ou croix pour bouger, A ou la gâchette pour tirer (maintenu : tir automatique), X, LB ou RB pour le pouvoir,
 *  Y pour une vie, Start pour la pause. Dans les menus, la croix ou le stick choisit, A valide et B revient. */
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
    private static volatile double force;
    private static volatile long finVibration;
    public static void vibrer(double f, int millisecondes) { if (vibrations) { force = f; finVibration = System.nanoTime() + millisecondes * 1_000_000L; } }

    private static volatile boolean branchee;
    public static boolean branchee() { return branchee; }

    private final Source source;
    private Etat avant;
    private double envoyee;
    private int stick;                            // la dernière direction poussée au stick, pour n'avancer que d'un cran

    public Manette(Source source) { this.source = source; }

    /** À chaque image. actif : la fenêtre est au premier plan. */
    public void maj(Fenetre f, boolean actif) {
        double voulue = System.nanoTime() < finVibration ? force : 0;
        if (voulue != envoyee) source.vibrer(envoyee = voulue);
        Etat e = source.lire();
        branchee = e != null;
        if (e == null) {
            if (avant != null && f.ecran() instanceof EcranJeu j && j.aLaManette()) { j.commander(0, false, false); j.perdreFocus(); }   // débranchée en pleine partie : pause
            avant = null;
            return;
        }
        if (avant == null) {
            Progres.annoncer("🎮 Manette connectée : A tirer · X pouvoir · Y acheter une vie · Start pause");
            vibrer(0.4, 150);
            avant = e;       // (un bouton déjà enfoncé ne compte pas)
        }
        if (!actif) { avant = e; return; }
        if (f.ecran() instanceof EcranJeu j) {
            double axe = Math.abs(e.axeY) > ZONE_MORTE ? e.axeY : (e.appuye(Bouton.BAS) ? 1 : 0) - (e.appuye(Bouton.HAUT) ? 1 : 0);
            j.commander(axe, e.appuye(Bouton.A) || e.appuye(Bouton.GACHETTE), e.appuye(Bouton.DROITE) || e.axeX > 0.5);
        }
        for (Bouton b : Bouton.values()) if (e.appuye(b) && !avant.appuye(b)) appui(f, b);
        int pousse = e.axeY < -0.5 ? Bouton.HAUT.masque : e.axeY > 0.5 ? Bouton.BAS.masque : e.axeX < -0.5 ? Bouton.GAUCHE.masque : e.axeX > 0.5 ? Bouton.DROITE.masque : 0;
        if (pousse != stick) for (Bouton b : Bouton.values()) if (b.masque == pousse) appui(f, b);
        stick = pousse;
        avant = e;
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
        private final MemorySegment etat = Arena.global().allocate(16, 4), moteurs = Arena.global().allocate(4, 2);
        private MethodHandle lire, vibrer;
        private int numero = -1;
        private long prochaineRecherche;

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
            if (numero < 0) {   // chercher une manette est lent quand il n'y en a pas : toutes les deux secondes suffisent
                if (System.nanoTime() < prochaineRecherche) return null;
                prochaineRecherche = System.nanoTime() + 2_000_000_000L;
                for (int n = 0; n < 4 && numero < 0; n++) if (appeler(lire, n, etat) == BRANCHEE) numero = n;
                if (numero < 0) return null;
            } else if (appeler(lire, numero, etat) != BRANCHEE) { numero = -1; return null; }
            int boutons = etat.get(ValueLayout.JAVA_SHORT, 4) & 0xFFFF;
            if ((etat.get(ValueLayout.JAVA_BYTE, 7) & 0xFF) > 30) boutons |= Bouton.GACHETTE.masque;
            return new Etat(boutons, etat.get(ValueLayout.JAVA_SHORT, 8) / 32767.0, -etat.get(ValueLayout.JAVA_SHORT, 10) / 32767.0);
        }
        @Override public void vibrer(double force) {
            if (numero < 0) return;
            moteurs.set(ValueLayout.JAVA_SHORT, 0, (short) (int) (65535 * Math.min(1, force)));
            moteurs.set(ValueLayout.JAVA_SHORT, 2, (short) (int) (force == 0 ? 0 : 65535 * Math.min(1, force * 0.6 + 0.2)));
            appeler(vibrer, numero, moteurs);
        }
    }
}
