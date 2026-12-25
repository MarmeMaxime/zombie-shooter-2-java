package jeu.ecrans;

/** La carte de pause, pendant une partie ou pendant une scène. Recommencer et abandonner se confirment d'un deuxième clic. */
public final class MenuPause {
    private String choisi = "";
    private long quand;

    public void oublier() { choisi = ""; }
    /** sur : rien à perdre, un seul clic suffit. */
    void presser(String quoi, boolean sur, Runnable action) {
        if (sur || attend(quoi)) { choisi = ""; action.run(); return; }
        choisi = quoi;
        quand = System.nanoTime();
    }
    /** Le premier clic s'oublie après trois secondes. */
    private boolean attend(String quoi) { return choisi.equals(quoi) && System.nanoTime() - quand < 3_000_000_000L; }

    public void dessiner(Ui ui, boolean sur, Runnable reprendre, Runnable recommencer, Runnable abandonner) {
        ui.voile(0, 0, 0, 0.9);
        double y = ui.carte(450, 314, "PAUSE", 45.6), x = ui.cx() - 193;
        ui.texte("Les zombies attendent. Poliment.", ui.cx(), y + 101, 19.2, false, Ui.BLANC);
        ui.parDefaut();
        ui.bouton("REPRENDRE", x, y + 131, 386, 40, 17.6, Ui.Style.PLEIN, () -> { oublier(); reprendre.run(); });
        bouton(ui, "RECOMMENCER", x, y + 186, sur, recommencer);
        bouton(ui, "ABANDONNER", x, y + 247, sur, abandonner);
    }
    private void bouton(Ui ui, String nom, double x, double y, boolean sur, Runnable action) {
        boolean attend = attend(nom);
        ui.bouton(attend ? "SÛR ? CLIQUE ENCORE" : nom, x, y, 386, 46, 19.2, attend ? Ui.Style.PLEIN : Ui.Style.CONTOUR, () -> presser(nom, sur, action));
    }
}
