package jeu.boxe;

import java.util.Random;

/** Gégé, dans l'arène des bots : toujours en garde, et un seul coup, le lourd. Il ne feinte pas, n'esquive pas, et ne retient rien. */
final class Colosse implements Combat.Adversaire {
    private final double de, a, riposte;   // ce qu'il attend entre deux coups ; ses chances de répondre à ce qui vient de taper dans sa garde, ou dans le vide
    private final Random r = new Random();
    private double attente;
    private boolean vu;                    // l'occasion du moment, il y a déjà réfléchi

    Colosse(boolean hardcore) { de = hardcore ? 0.5 : 0.7; a = hardcore ? 1.3 : 1.7; riposte = hardcore ? 0.5 : 0.4; oublier(); }
    @Override public void oublier() { vu = false; attendre(); }
    private void attendre() { attente = de + (a - de) * r.nextDouble(); }

    @Override public void jouer(Combat c, int i, double dt) {
        Combat.Boxeur moi = c.b[i], lui = c.b[1 - i];
        boolean occasion = lui.etat == Combat.Etat.DECOUVERT || lui.etat == Combat.Etat.FRAPPE && lui.age >= lui.coup.impact && moi.etat == Combat.Etat.GARDE;
        if (occasion && !vu && r.nextDouble() < riposte) attente = 0;
        vu = occasion;
        moi.garde = moi.etat != Combat.Etat.FRAPPE;      // (la lever trop tôt annulerait son coup)
        if (!moi.libre() || (attente -= dt) > 0) return;
        c.ordonner(i, Combat.Ordre.LOURD);
        moi.garde = false;
        attendre();
    }
}
