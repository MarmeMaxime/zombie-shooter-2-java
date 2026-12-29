package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.util.List;
import jeu.Fenetre;
import jeu.base.Donnees;
import jeu.base.Version;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;

/** Ce que chaque version apporte aux joueurs (nouveautes.json) : montré une fois après une mise à jour, puis à relire depuis les options. */
public final class QuoiDeNeuf extends EcranListe {
    private static final List<Donnees> VERSIONS = Donnees.lire("nouveautes").liste();
    private static String vue = "";               // la version du dernier lancement ; vide : première partie, ou déjà montré

    private final Ecran avant;                    // les options, ou null après une mise à jour
    private final String depuis;                  // on ne montre que ce qui est plus récent ; vide : tout

    /** Au lancement, avant de noter la nouvelle version. */
    static void preparer() { vue = Sauvegarde.lire("versionVue", ""); }
    public static boolean prevu() { return !vue.isEmpty() && VERSIONS.stream().anyMatch(v -> neuve(v, vue)); }
    /** Le jeu tourne pour de bon : cette version est vue. Si elle n'a rien à montrer, un mot suffit. */
    public static void noter() {
        String derniere = Sauvegarde.lire("versionVue", "");
        if (derniere.equals(Version.ACTUELLE)) return;
        Sauvegarde.ecrire("versionVue", Version.ACTUELLE);
        if (!derniere.isEmpty() && !prevu()) Progres.annoncer("Le jeu est passé à la version " + Version.ACTUELLE);
    }
    private static boolean neuve(Donnees v, String depuis) {
        return depuis.isEmpty() || Version.plusRecente(v.texte("version"), depuis) && !Version.plusRecente(v.texte("version"), Version.ACTUELLE);
    }

    public QuoiDeNeuf(Fenetre f, Ecran avant) {
        super(f);
        this.avant = avant;
        depuis = avant == null ? vue : "";
        if (avant == null) vue = "";
    }
    @Override public Ecran dessous() { return avant; }
    @Override public void dessinerFond(java.awt.Graphics2D g, double dt) { if (avant == null) super.dessinerFond(g, dt); else avant.dessinerFond(g, dt); }
    @Override public void retour() { if (avant == null) super.retour(); else f.montrer(avant); }

    @Override public void dessiner(Ui ui) {
        double y = page(ui, "QUOI DE NEUF ?"), x = ui.cx() - Ui.LARGE / 2, h = avant == null ? Ui.HAUT - 50 : Ui.HAUT;
        ui.bloc(x, y, Ui.LARGE, h, Ui.BORD);
        liste(ui, x + 14, y + 8, Ui.LARGE - 26, h - 16);
        if (avant != null) return;
        ui.parDefaut();
        ui.bouton("C'EST PARTI", x, y + Ui.HAUT - 42, Ui.LARGE, 42, 19.2, Ui.Style.PLEIN, this::retour);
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
