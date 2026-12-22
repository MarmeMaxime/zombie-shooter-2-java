package jeu;

import static jeu.Dessin.*;
import java.util.List;

/** Ce que chaque version apporte aux joueurs (nouveautes.json) : montré une fois après une mise à jour, puis à relire depuis les options. */
final class QuoiDeNeuf extends EcranListe {
    private static final List<Donnees> VERSIONS = Donnees.lire("nouveautes").liste();
    private static String vue = "";               // la version du dernier lancement ; vide : première partie, ou déjà montré

    private final Ecran avant;                    // les options, ou null après une mise à jour
    private final String depuis;                  // on ne montre que ce qui est plus récent ; vide : tout

    /** Au lancement, avant que MiseAJour ne note la nouvelle version. */
    static void preparer() { vue = Sauvegarde.lire("versionVue", ""); }
    static boolean prevu() { return !vue.isEmpty() && VERSIONS.stream().anyMatch(v -> neuve(v, vue)); }
    private static boolean neuve(Donnees v, String depuis) {
        return depuis.isEmpty() || MiseAJour.plusRecente(v.texte("version"), depuis) && !MiseAJour.plusRecente(v.texte("version"), MiseAJour.VERSION);
    }

    QuoiDeNeuf(Fenetre f, Ecran avant) {
        super(f);
        this.avant = avant;
        depuis = avant == null ? vue : "";
        if (avant == null) vue = "";
    }
    @Override public Ecran dessous() { return avant; }
    @Override public void dessinerFond(java.awt.Graphics2D g, double dt) { if (avant == null) super.dessinerFond(g, dt); else avant.dessinerFond(g, dt); }
    @Override public void retour() { if (avant == null) super.retour(); else f.montrer(avant); }

    @Override public void dessiner(Ui ui) {
        ui.voile(0, 0, 0, 0.85);
        double y = ui.carte(640, 384, "QUOI DE NEUF ?", 32.5), x = ui.cx() - 300;
        liste(ui, x, y + 54, 600, 270);
        ui.parDefaut();
        ui.bouton(avant == null ? "C'EST PARTI" : "RETOUR", x, y + 332, 600, 40, 19.2, Ui.Style.CONTOUR, this::retour);
    }
    @Override double contenu(Ui ui, double x, double y, double l) {
        double haut = y;
        for (Donnees v : VERSIONS) if (neuve(v, depuis)) {
            texte(ui.g, "Version " + v.texte("version"), x + 4, y += 22, police(16, true, 0), Ui.OR, -1, null);
            y += 8;
            for (Donnees t : v.liste("textes")) {
                rect(ui.g, x + 8, y + 10, 6, 6, Ui.ROUGE);
                int n = lignes(ui.g, t.texte(), l - 40, police(13.6, false, 0));
                paragraphe(ui.g, t.texte(), x + 26, y + 17, l - 40, 18, police(13.6, false, 0), "#dddddd", -1);
                y += n * 18 + 9;
            }
            y += 10;
        }
        return y - haut;
    }
}
