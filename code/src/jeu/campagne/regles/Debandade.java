package jeu.campagne.regles;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;
import jeu.base.Boite;
import jeu.base.Donnees;
import jeu.base.Monde;
import jeu.base.Son;
import jeu.monstres.Monstre;
import jeu.partie.Dialogue;
import jeu.persos.Perso;
import jeu.persos.Tenue;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** « La Débandade » : la horde repoussée, Brutus sort de la poussière. Lui tirer dessus est une mauvaise idée. */
public class Debandade extends Regle {
    private boolean arrive, parle, averti, mort;
    private double x, y, chrono, coup, ageCri, secoue;
    private int image, touches;
    private String cri = "";

    @Override public boolean objectifAtteint() {
        arrive = true;
        x = Monde.largeur + 30;
        y = Monde.borner(p.joueur.y, Monde.Y_MIN, Monde.Y_MAX);
        arreterLesTirs();
        p.bandeau("QUELQUE CHOSE ARRIVE…");
        Son.effet("grognementTank");
        return true;
    }
    private void arreterLesTirs() { p.pouvoir.couperRafale(); p.tirs.projectiles = new ArrayList<>(); }
    @Override public boolean finale() { return arrive; }
    @Override public boolean tue(Monstre z) { return arrive; }
    @Override public String hud() { return arrive ? "" : null; }

    @Override public boolean maj(double dt) {
        if (!arrive) return false;
        ageCri = Math.max(0, ageCri - dt);
        secoue = Math.max(0, secoue - dt);
        if (parle) return true;
        x -= (averti ? 35 : 70) * Monde.echelleX * dt;   // touché une fois, il avance prudemment
        if ((chrono += dt) > 0.08) { chrono = 0; image = (image + 1) % 8; }
        coup = Math.max(0, coup - dt);
        for (Monstre z : List.copyOf(p.monstres)) if (Math.abs(z.x - x) < 40 && !z.espece.estBoss()) {   // il cogne ceux qu'il rattrape
            p.toucher(z, 99, p.tirs.nouveauTir());
            coup = 0.2;
            Son.effet("impactTerre");
            p.secouer(1);
        }
        if (x >= Monde.largeur * 0.5) return true;
        parle = true;
        p.monstres.clear();
        List<Dialogue.Replique> lignes = new ArrayList<>(Dialogue.Replique.toutes(d));
        if (averti) {   // il le fait remarquer, après « Ne m'appelle pas comme ça. »
            List<Dialogue.Replique> plainte = new ArrayList<>();
            for (Dialogue.Replique r : Dialogue.Replique.toutes(tirAmi().de("touche"))) plainte.add(new Dialogue.Replique(r.qui(), r.texte().replace("{n}", "" + (touches + 1)), r.bouton(), r.action()));
            lignes.addAll(Math.min(5, lignes.size()), plainte);
        }
        m.raconter(lignes, () -> m.terminer(true));
        return true;
    }
    private Donnees tirAmi() { return m.d.de("tirAmi"); }

    /** Une balle sur Brutus : un avertissement, puis cinq de plus et c'est la fin secrète. */
    @Override public boolean arrete(Boite t) {
        if (!arrive || parle || !t.touche(new Boite(x + 16, y + 8, 32, 52))) return false;
        secoue = 0.15;
        Son.effet("degat");
        if (!averti) {
            averti = true;
            m.plusTard(0, this::arreterLesTirs);   // celles déjà en vol ne comptent pas
            m.raconter(Dialogue.Replique.toutes(tirAmi().de("avertissement")), this::arreterLesTirs);
            return true;
        }
        List<Donnees> cris = tirAmi().liste("cris");
        cri = cris.get(Math.min(++touches, cris.size()) - 1).texte();
        ageCri = 1.4;
        if (touches >= 5) finSecrete();
        return true;
    }
    private void finSecrete() {
        mort = parle = true;
        cri = "";
        p.monstres.clear();
        Son.effet("mort");
        p.secouer(3);
        m.plusTard(0.9, () -> m.raconter(Dialogue.Replique.toutes(tirAmi().de("fin")), () -> {
            Sauvegarde.poser("campagne.secret.tirAmi", 1);
            Sauvegarde.sauver();
            Progres.verifierSucces();
            m.finSecrete();
        }));
    }

    @Override public void dessinerSol(Graphics2D g) {
        if (!arrive) return;
        Tenue tenue = Tenue.portee(Perso.BRUTUS);
        Tenue.Sprites s = Tenue.sprites(Perso.BRUTUS, tenue);
        AffineTransform avant = g.getTransform();
        g.translate(Math.round(x) + 64 + (secoue > 0 ? Math.round((Math.random() - 0.5) * 4) : 0), Math.round(y));
        g.scale(-1, 1);   // tourné vers le Soldat
        if (mort) g.rotate(-Math.PI / 2, 32, 64);
        Tenue.dessiner(g, tenue, coup > 0 ? s.tir() : parle ? s.arret() : s.marche()[image], 0, 0, 64, 0, p.temps);
        g.setTransform(avant);
        if (ageCri <= 0 || cri.isEmpty()) return;
        double demi = largeur(g, cri, police(11, true, 0)) / 2 + 4, cx = Monde.borner(x + 32, demi, Monde.largeur - demi);
        g.translate(cx, 0);
        if (m.miroir()) g.scale(-1, 1);   // écrit à l'endroit, même dans un monde retourné
        cerne(g, cri, 0, y - 6, 11, 3, "#ffffff", 0);
        g.setTransform(avant);
    }
}
