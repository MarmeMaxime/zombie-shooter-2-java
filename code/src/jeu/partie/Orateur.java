package jeu.partie;

import java.awt.image.BufferedImage;
import jeu.base.Images;
import jeu.persos.Perso;
import jeu.persos.Tenue;

/** Ceux qui parlent dans la boîte de dialogue : leur nom, leur voix, leur portrait (bouche fermée, bouche ouverte). */
public enum Orateur {
    SERGENT("Sergent", "Sergent", "sergent/portrait-repos", "sergent/portrait-parle"),
    SERGENT_PYJAMA("Sergent", "Sergent", "sergent-pyjama/portrait-repos", "sergent-pyjama/portrait-parle"),
    LABO("Albert", "Labo", "labo/portrait-eteint", "labo/portrait-allume"),              // sous terre : on ne voit que la porte
    ALBERT("Albert", "Labo", "albert/portrait-repos", "albert/portrait-parle"),
    RADIO("Éclaireur (radio)", "Radio"), SERGENT_RADIO("Sergent (radio)", "Radio"), BRUTUS_RADIO("Brutus (radio)", "Brutus"),
    MIRA_RADIO("Mira (radio)", "Mira"), ODETTE_RADIO("Odette (radio)", "Odette"),
    ALBERT_RADIO("Albert (radio)", "Labo"), RADIO_CAMP("Radio", "Radio"), REFUGIE("Réfugié", "Commandant", "refugies/a1", "refugies/a1"),
    SOLDAT("Soldat", "", Perso.SOLDAT, 3, 0), BRUTUS("Brutus", "Brutus", Perso.BRUTUS, 5, 0), MIRA("Mira", "Mira", Perso.MIRA, 3, 0), LASSIE("Lassie", "Lassie", Perso.LASSIE, 11, 1),
    GORILLE_INCONNU("???", "Brutus", "gege/portrait-repos", "gege/portrait-parle"), GORILLE("Gégé", "Brutus", "gege/portrait-repos", "gege/portrait-parle"),
    COMMANDANT("Commandant", "Commandant", "commandant/portrait-repos", "commandant/portrait-parle"),
    ODETTE("Odette", "Odette", "odette/portrait-repos", "odette/portrait-parle"),
    BOXEUR("Le Boxeur", "", "", ""),                                                   // au bas de l'écran seulement : jamais de portrait
    MEGAPHONE("Mégaphone", "Radio", "megaphone1", "megaphone2"), SONO("La sono", "Commandant", "sono1", "sono2");

    public final String nom, voix;                 // voix vide : il ne dit jamais rien
    private final String repos, parle;
    private final Perso perso;              // son visage est alors tiré de son sprite, avec la tenue portée
    private final int x, y;

    Orateur(String nom, String voix, String repos, String parle) { this(nom, voix, repos, parle, null, 0, 0); }
    Orateur(String nom, String voix) { this(nom, voix, "radio/portrait-eteinte", "radio/portrait-allumee", null, 0, 0); }
    Orateur(String nom, String voix, Perso perso, int x, int y) { this(nom, voix, "", "", perso, x, y); }
    Orateur(String nom, String voix, String repos, String parle, Perso perso, int x, int y) {
        this.nom = nom; this.voix = voix.isEmpty() ? "" : "voix" + voix; this.repos = repos; this.parle = parle; this.perso = perso; this.x = x; this.y = y;
    }

    /** « sergentRadio » devient SERGENT_RADIO. */
    public static Orateur de(String id) { return valueOf(id.replaceAll("([A-Z])", "_$1").toUpperCase()); }
    boolean parRadio() { return repos.startsWith("radio/"); }
    /** Un perso, dans cette tenue-là. */
    public BufferedImage visage(Tenue t) {
        if (perso == null) return visage(false);
        BufferedImage i = Tenue.sprites(perso, t).arret();
        if (t != null && t.id().equals("mira_teto")) return i.getSubimage(13, 0, 26, 26);   // ses couettes : la tête est plus large, et plus à droite
        return i.getSubimage(x, y, 22, 22);
    }
    public BufferedImage visage(boolean ouvert) {
        if (perso != null) return visage(Tenue.portee(perso));
        BufferedImage i = Images.une("campagne/" + (ouvert ? parle : repos));
        if (this == REFUGIE) return i.getSubimage(20, 6, 22, 22);
        return this == GORILLE || this == GORILLE_INCONNU ? i.getSubimage(10, 9, 37, 37) : i;
    }
}
