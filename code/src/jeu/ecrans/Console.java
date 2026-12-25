package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.text.Normalizer;
import java.util.*;
import java.util.List;
import jeu.Fenetre;
import jeu.base.Langue;
import jeu.base.Son;
import jeu.progression.Sauvegarde;

/** La console de triche, cachée derrière trois clics sur le titre des options. */
public final class Console extends EcranListe {
    private static final Font COMMANDE = new Font("Consolas", Font.BOLD, 12), SAISIE = new Font("Consolas", Font.PLAIN, 13), JOURNAL = new Font("Consolas", Font.PLAIN, 11);
    private static final String VERT = "#7dff9a", REFUS = "#ffb03c";
    private record Ligne(String texte, String couleur) { }
    private static final List<Ligne> JOURNAL_LIGNES = new ArrayList<>();
    private static final List<String> TAPEES = new ArrayList<>();   // les flèches haut et bas les rappellent

    private final Options options;
    private EcranJeu jeu;                         // la partie qui attend dessous (null au menu)
    private String saisie = "";
    private int rang = TAPEES.size();

    @Override public Ecran dessous() { return options; }
    public Console(Fenetre f, Options options) { super(f); this.options = options; jeu = options.avant instanceof EcranJeu j ? j : null; }
    EcranJeu jeu() { return jeu; }
    /** Commence une partie : les commandes suivantes s'adressent à elle. */
    void lancer(boolean vagues) { Son.ambiance(""); f.jouer(vagues); jeu = (EcranJeu) f.ecran(); }
    /** Joue une mission, ou montre une scène ; la console se ferme. */
    void partir(Runnable quoi) { if (jeu != null && jeu.partie().scenario != null) jeu.partie().scenario.arreter(); Son.pause(false); jeu = null; quoi.run(); if (f.ecran() instanceof EcranJeu j) { jeu = j; j.partie().suivi.actif = false; } }
    @Override public void dessinerFond(Graphics2D g, double dt) { options.dessinerFond(g, dt); }
    @Override public void retour() { f.montrer(options); }

    /** « Débloquer » ou « DEBLOQUER », c'est pareil. */
    static String simplifier(String t) { return Normalizer.normalize(t.toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{M}", ""); }

    private void ecrire(String t, String couleur) { JOURNAL_LIGNES.add(new Ligne(t, couleur)); if (JOURNAL_LIGNES.size() > 50) JOURNAL_LIGNES.removeFirst(); }
    public void executer(String ligne) {
        String[] mots = simplifier(ligne).trim().split("\\s+");
        if (mots[0].isEmpty()) return;
        ecrire("> " + ligne.trim(), VERT);
        Ordre o = Ordre.trouver(mots[0]);
        if (o == null) { ecrire("Commande inconnue : " + mots[0] + ". Regarde la liste au-dessus.", REFUS); return; }
        try {
            boolean restaurer = o.nom().equals("restaurer");
            if (!restaurer && !o.libre() && !Sauvegarde.garderAvantTriches()) throw new Ordre.Refus("Impossible de garder une copie de ta progression : rien n'a été changé.");
            String message = o.faire().apply(this, Arrays.copyOfRange(mots, 1, mots.length));
            Sauvegarde.sauver();
            if (!message.isEmpty()) ecrire(message, "#dddddd");
        } catch (Ordre.Refus e) { ecrire(e.getMessage(), REFUS); }
    }

    @Override public boolean touche(int code, boolean appui) {
        if (code == KeyEvent.VK_ESCAPE) return false;
        if (!appui) return true;
        if (code == KeyEvent.VK_ENTER) {
            String ligne = saisie;
            saisie = "";
            if (!ligne.isBlank()) TAPEES.add(ligne);
            rang = TAPEES.size();
            executer(ligne);
        } else if (code == KeyEvent.VK_UP || code == KeyEvent.VK_DOWN) {
            rang = Math.max(0, Math.min(TAPEES.size(), rang + (code == KeyEvent.VK_UP ? -1 : 1)));
            saisie = rang < TAPEES.size() ? TAPEES.get(rang) : "";
        }
        return true;
    }
    @Override public void caractere(char c) {
        if (c == '\b') saisie = saisie.substring(0, Math.max(0, saisie.length() - 1));
        else if (c != 127 && saisie.length() < 60) saisie += c;
    }

    @Override public void dessiner(Ui ui) { Langue.enFrancais(() -> console(ui)); }
    private void console(Ui ui) {
        ui.voile(0, 0, 0, 0.85);
        Graphics2D g = ui.g;
        double y = ui.carte(620, 384, "CONSOLE DE TRICHE", 28.5, 19.2, Ui.ROUGE, Ui.ROUGE, "#333333"), x = ui.cx() - 290;
        liste(ui, x, y + 49, 580, 188);
        // Ce qu'elle a répondu : les dernières lignes
        cadre(ui, x, y + 242, 52, "#333333");
        Shape avant = g.getClip();
        g.clip(new Rectangle((int) x, (int) y + 243, 580, 50));
        List<Ligne> l = JOURNAL_LIGNES;
        double bas = y + 290;
        for (int i = l.size() - 1; i >= 0 && bas > y + 243; i--) {
            double h = lignes(g, l.get(i).texte, 564, JOURNAL) * 14;
            paragraphe(g, l.get(i).texte, x + 8, bas - h + 10, 564, 14, JOURNAL, l.get(i).couleur, -1);
            bas -= h;
        }
        g.setClip(avant);
        cadre(ui, x, y + 299, 29, VERT);
        boolean trait = System.nanoTime() / 500_000_000 % 2 == 0;
        if (saisie.isEmpty()) texte(g, "Tape une commande, puis Entrée", x + 10, y + 317.5, SAISIE, "#777777", -1, null);
        else texte(g, saisie, x + 10, y + 317.5, SAISIE, VERT, -1, null);
        if (trait) rect(g, x + 10 + largeur(g, saisie, SAISIE), y + 306, 1.2, 15, VERT);
        ui.bouton("FERMER", x, y + 334, 580, 38, 19.2, Ui.Style.CONTOUR, this::retour);
    }
    private static void cadre(Ui ui, double x, double y, double h, String bord) { rect(ui.g, x, y, 580, h, bord); rect(ui.g, x + 1, y + 1, 578, h - 2, "#0c0c0c"); }

    /** La liste : cliquer sur une commande l'écrit, il ne reste qu'à la compléter. */
    @Override double contenu(Ui ui, double x, double y, double l) {
        double haut = y;
        Font petite = police(11.2, false, 0);
        for (Ordre o : Ordre.LISTE) {
            if (o.faire() == null) { texte(ui.g, o.nom().toUpperCase(), x, y + 16, police(12, true, 2), "#ff6a6a", -1, null); y += 24; continue; }
            int n = lignes(ui.g, o.description(), 410, petite);
            double h = Math.max(9 + 15.4 * n, 11 + 13 * lignes(ui.g, (o.nom() + " " + o.args()).trim(), 146, COMMANDE));
            boolean survol = ui.zone(x, y, l, h, true, () -> saisie = o.nom() + (o.args().isEmpty() ? "" : " "));
            if (survol) rect(ui.g, x, y, l, h, Ui.BLANC); else ui.cadre(x, y, l, h, 2, Ui.BLANC);
            paragraphe(ui.g, (o.nom() + " " + o.args()).trim(), x + 10, y + 16, 146, 13, COMMANDE, survol ? "#1a7a3a" : VERT, -1);
            paragraphe(ui.g, o.description(), x + 160, y + 16, 410, 15.4, petite, survol ? "#000000" : Ui.BLANC, -1);
            y += h + 3;
        }
        return y - haut;
    }
}
