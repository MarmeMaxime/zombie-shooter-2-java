package jeu.ecrans;

import static jeu.base.Dessin.*;
import java.awt.Graphics2D;
import java.util.*;
import jeu.Fenetre;
import jeu.boutique.Caisse;
import jeu.boxe.BoxeADeux;
import jeu.boxe.Championnat;
import jeu.modes.BossALaChaine;
import jeu.modes.Duo;
import jeu.modes.Relais;
import jeu.partie.Vertige;
import jeu.persos.Perso;
import jeu.persos.Tenue;
import jeu.progression.Defi;
import jeu.progression.Fiche;
import jeu.progression.Progres;
import jeu.progression.Sauvegarde;
import jeu.progression.Succes;

/** Les grands chiffres, les records de chaque mode et le tableau de chasse, pour tous les persos ou pour un seul. */
public class EcranStats extends EcranListe {
    @Override protected Lieu lieu() { return Lieu.BUREAU; }
    private static final String AIDE = "Choisis un chiffre pour savoir ce qu'il compte.";
    private record Chiffre(String icone, String nom, String valeur, String aide) { }
    private Perso perso;           // null : tous
    private String aide = AIDE;

    public EcranStats(Fenetre f) { super(f); }
    @Override public void dessiner(Ui ui) {
        double y = page(ui, "STATISTIQUES"), x = ui.cx() - Ui.LARGE / 2, l = (Ui.LARGE - 32) / 5;
        for (int i = 0; i < 5; i++) {
            Perso p = i == 0 ? null : Perso.values()[i - 1];
            ui.onglet(p == null ? "Tous" : p.nom, "", x + i * (l + 8), y, l, 34, p == perso, () -> { perso = p; defile = 0; aide = AIDE; });
        }
        liste(ui, x, y + 41, Ui.LARGE, Ui.HAUT - 77);
        ui.bloc(x, y + Ui.HAUT - 30, Ui.LARGE, 30, Ui.BORD);
        ui.ajuste(aide, ui.cx(), y + Ui.HAUT - 11, 12, false, Ui.LARGE - 24, "#cdb0f5", 0);
    }

    /** Une case d'un tableau. */
    private static void case_(Ui ui, double x, double y, double l, double h) { ui.bloc(x, y, l, h, Ui.BORD); }
    private static String duree(int s) { return s / 60 + " min " + String.format("%02d", s % 60); }
    public static String nombre(int n) { return String.format(Locale.FRANCE, "%,d", n).replace('\u202f', '\u00a0'); }

    private List<Chiffre> chiffres() {
        List<Chiffre> l = new ArrayList<>();
        Perso p = perso;
        l.add(new Chiffre("🧟", "Zombies tués", nombre(p == null ? Progres.totalTues() : Progres.compte(p, "total")), "Tous tes zombies tués, boss compris, dans tous les modes. Même ceux des parties abandonnées."));
        l.add(new Chiffre("🎮", "Parties", nombre(p == null ? Progres.compte("parties") : Progres.compte(p, "parties")), "Les parties jouées jusqu'à l'écran de fin. L'entraînement ne compte pas."));
        l.add(new Chiffre("👹", "Boss vaincus", nombre(p == null ? Progres.compte("bossTues") : Progres.compte(p, "boss")), "Tous les boss battus, même plusieurs fois le même."));
        if (p == null) {
            l.add(new Chiffre("📦", "Caisses ouvertes", nombre(Progres.compte("ouvertes")), Caisse.cafeOuvert() ? "Les caisses douteuses et les cafés moulus." : "Les caisses douteuses ouvertes."));
            l.add(new Chiffre("📖", "Monstres croisés", Fiche.connues() + " / " + Fiche.LISTE.size(), "Les monstres vus au moins une fois. Pas besoin de les tuer."));
            l.add(new Chiffre("🏆", "Succès", Succes.avancee(), "Les succès débloqués, tous persos confondus."));
        } else {
            l.add(new Chiffre("💥", "D'un seul coup", nombre(Progres.compte(p, "coupMax")), "Le plus de zombies tués par un seul tir, une seule explosion ou un seul pouvoir."));
            l.add(new Chiffre("★", "Pouvoirs lancés", nombre(Progres.compte(p, "pouvoirs")), "Le nombre de fois où ce perso a lancé son pouvoir spécial."));
            l.add(new Chiffre("🛡", "Sans une égratignure", duree(Progres.compte(p, "sansDegat")), "Le plus long moment sans perdre une vie, dans une seule partie."));
        }
        l.add(new Chiffre("🎯", "Défis", (p == null ? Defi.reussis() : Defi.reussis(p)) + " / " + (p == null ? Defi.LISTE.size() : Defi.de(p).size()), "Les défis réussis. Chaque perso a les siens."));
        int tenues = p == null ? Arrays.stream(Perso.values()).mapToInt(Tenue::possedees).sum() : Tenue.possedees(p);
        l.add(new Chiffre("👕", "Tenues", tenues + " / " + (p == null ? 36 : 9), "Les tenues trouvées. « Or massif » compte une fois par perso."));
        return l;
    }

    @Override double contenu(Ui ui, double x, double y, double l) {
        Graphics2D g = ui.g;
        double debut = y, lc = (l - 18) / 4;
        int i = 0;
        for (Chiffre c : chiffres()) {
            double cx = x + i % 4 * (lc + 6), cy = y + i / 4 * 53.3;
            boolean survol = ui.zone(cx, cy, lc, 47.3, true, () -> aide = c.aide);
            if (survol) aide = c.aide;
            ui.bloc(cx, cy, lc, 47.3, survol ? "#cdb0f5" : Ui.BORD);
            ui.texte(c.icone + " " + c.valeur, cx + lc / 2, cy + 23, 14.4, true, Ui.BLANC);
            ui.texte(c.nom, cx + lc / 2, cy + 38, 9.9, false, "#999999");
            i++;
        }
        y += (i + 3) / 4 * 53.3 + 4;
        ui.gauche("Records", x, y + 11, 12.8, true, "#cdb0f5");
        y += 20;
        String[] entetes = { "", "♾ CLASSIQUE", "🌊 VAGUES" };
        double lt = l / 3;
        for (int c = 0; c < 3; c++) { case_(ui, x + c * lt, y, lt + 1, 27); ui.texte(entetes[c], x + (c + 0.5) * lt, y + 17.5, 12.5, true, "#aaaaaa"); }
        y += 26;
        boolean cafe = Vertige.sousCafe() || Arrays.stream(Perso.values()).anyMatch(p -> Progres.compte(Sauvegarde.cle(p, "cafe", false, "temps")) + Progres.compte(Sauvegarde.cle(p, "cafe", true, "vague")) > 0);
        for (String regles : cafe ? new String[] { "normal", "hardcore", "cafe" } : new String[] { "normal", "hardcore" }) {
            case_(ui, x, y, lt + 1, 36);
            ui.texte(regles.equals("cafe") ? "☕ Sous café" : regles.equals("hardcore") ? "Hardcore" : "Normal", x + lt / 2, y + 22, 12.5, true, "#aaaaaa");
            for (int c = 1; c < 3; c++) { case_(ui, x + c * lt, y, lt + 1, 36); record(ui, regles, c == 2, x + (c + 0.5) * lt, y); }
            y += 35;
        }
        if (perso == null) { y = relais(ui, x, y + 10, l, cafe); y = duo(ui, x, y + 10, l, cafe); }
        y = boss(ui, x, y + 10, l, cafe);
        if (perso == null && BoxeADeux.possible()) y = boxe(ui, x, y + 10, l);
        y += 10;
        ui.gauche("Tableau de chasse", x, y + 11, 12.8, true, "#cdb0f5");
        y += 20;
        List<Fiche> victimes = new ArrayList<>(Fiche.LISTE.stream().filter(q -> tues(q) > 0).toList());
        victimes.sort((a, b) -> tues(b) - tues(a));
        if (victimes.isEmpty()) { ui.texte("Aucune victime pour l'instant. Les zombies apprécient.", x + l / 2, y + 12, 12, false, "#666666"); return y + 20 - debut; }
        double lv = (l - 3 - 42) / 8;
        for (i = 0; i < victimes.size(); i++) {
            Fiche q = victimes.get(i);
            double vx = x + i % 8 * (lv + 6), vy = y + i / 8 * 86;
            ui.zone(vx, vy, lv, 80, true, null);
            ui.bloc(vx, vy, lv, 80, Ui.BORD);
            image(g, q.espece().marche[0], vx + lv / 2 - 22, vy + 4, 44, 44);
            ui.texte(nombre(tues(q)), vx + lv / 2, vy + 60, 12.8, true, Ui.BLANC);
            ui.texte(q.nom(), vx + lv / 2, vy + 72, Math.min(9.9, 9.9 * (lv - 6) / largeur(g, q.nom(), police(9.9, false, 0))), false, "#999999");
        }
        return y + (victimes.size() + 7) / 8 * 86 - 6 - debut;
    }
    /** Les temps du Relais, par difficulté et par taille d'équipe (rien tant qu'on n'y a pas joué). */
    private static double relais(Ui ui, double x, double y, double l, boolean cafe) {
        List<String> regles = cafe ? List.of("normal", "hardcore", "cafe") : List.of("normal", "hardcore");
        if (regles.stream().allMatch(r -> Relais.record(2, r) + Relais.record(3, r) + Relais.record(4, r) == 0)) return y - 10;
        double lt = l / 4;
        ui.gauche("🏁 Relais", x, y + 11, 12.8, true, "#cdb0f5");
        y += 20;
        for (int c = 0; c < 4; c++) { case_(ui, x + c * lt, y, lt + 1, 27); if (c > 0) ui.texte("À " + (c + 1), x + (c + 0.5) * lt, y + 17.5, 12.5, true, "#aaaaaa"); }
        y += 26;
        for (String r : regles) {
            for (int c = 0; c < 4; c++) {
                case_(ui, x + c * lt, y, lt + 1, 27);
                int s = c == 0 ? 0 : Relais.record(c + 1, r);
                ui.texte(c == 0 ? r.equals("cafe") ? "☕ Sous café" : r.equals("hardcore") ? "Hardcore" : "Normal" : s == 0 ? "—" : duree(s), x + (c + 0.5) * lt, y + 17.5, 12.5, c == 0 || s > 0, c == 0 ? "#aaaaaa" : s > 0 ? "#ffd700" : "#666666");
            }
            y += 26;
        }
        return y;
    }
    /** Les records du mode à deux, par difficulté (rien tant qu'on n'y a pas joué). */
    private static double duo(Ui ui, double x, double y, double l, boolean cafe) {
        List<String> regles = cafe ? List.of("normal", "hardcore", "cafe") : List.of("normal", "hardcore");
        if (regles.stream().allMatch(r -> Duo.record(r, "temps") == 0)) return y - 10;
        double lt = l / regles.size();
        ui.gauche("🎮 À deux", x, y + 11, 12.8, true, "#cdb0f5");
        y += 20;
        for (int c = 0; c < regles.size(); c++) {
            String r = regles.get(c);
            int s = Duo.record(r, "temps");
            case_(ui, x + c * lt, y, lt + 1, 27); ui.texte(r.equals("cafe") ? "☕ Sous café" : r.equals("hardcore") ? "Hardcore" : "Normal", x + (c + 0.5) * lt, y + 17.5, 12.5, true, "#aaaaaa");
            case_(ui, x + c * lt, y + 26, lt + 1, 36); ui.texte(s == 0 ? "—" : duree(s), x + (c + 0.5) * lt, y + (s == 0 ? 48 : 42), 12.5, s > 0, s > 0 ? "#ffd700" : "#666666");
            if (s > 0) ui.texte(nombre(Duo.record(r, "score")) + " pts", x + (c + 0.5) * lt, y + 54.5, 9.9, false, "#999999");
        }
        return y + 62;
    }
    /** Une ligne de cases, chacune avec son nom au-dessus de sa valeur. Rend le y d'en dessous. */
    private static double cases(Ui ui, double x, double y, double l, String... m) {
        int n = m.length / 2;
        double lt = l / n;
        for (int c = 0; c < n; c++) {
            case_(ui, x + c * lt, y, lt + 1, 27); ui.ajuste(m[2 * c], x + (c + 0.5) * lt, y + 17.5, 12.5, true, lt - 10, "#aaaaaa", 0);
            boolean vide = m[2 * c + 1].equals("—");
            case_(ui, x + c * lt, y + 26, lt + 1, 27); ui.texte(m[2 * c + 1], x + (c + 0.5) * lt, y + 43.5, 12.5, !vide, vide ? "#666666" : "#ffd700");
        }
        return y + 53;
    }
    /** Les boss à la chaîne : le meilleur temps par difficulté, puis ce qu'on y a fait (rien tant qu'on n'y a pas joué). */
    private double boss(Ui ui, double x, double y, double l, boolean cafe) {
        List<Perso> qui = perso == null ? List.of(Perso.values()) : List.of(perso);
        int vaincus = qui.stream().mapToInt(p -> BossALaChaine.compte(p, "vaincus")).sum(), essais = qui.stream().mapToInt(p -> BossALaChaine.compte(p, "tentatives")).sum();
        List<String> m = new ArrayList<>();
        boolean joue = essais > 0;
        for (String r : cafe ? List.of("normal", "hardcore", "cafe") : List.of("normal", "hardcore")) {
            int s = qui.stream().mapToInt(p -> BossALaChaine.record(p, r)).filter(v -> v > 0).min().orElse(0);
            joue |= s > 0;
            m.addAll(List.of(r.equals("cafe") ? "☕ Sous café" : r.equals("hardcore") ? "Hardcore" : "Normal", s == 0 ? "—" : BossALaChaine.duree(s)));
        }
        if (!joue) return y - 10;
        m.addAll(List.of("Boss vaincus", nombre(vaincus), "Tentatives", nombre(essais)));
        ui.gauche("👹 Boss à la chaîne", x, y + 11, 12.8, true, "#cdb0f5");
        return cases(ui, x, y + 20, l, m.toArray(String[]::new));
    }
    private static double boxe(Ui ui, double x, double y, double l) {
        ui.gauche("🥊 Boxe", x, y + 11, 12.8, true, "#cdb0f5");
        int ceintures = (Championnat.ceinture(false) ? 1 : 0) + (Championnat.ceinture(true) ? 1 : 0);
        return cases(ui, x, y + 20, l, "Gagnés", nombre(Progres.compte("boxe.gagnes")), "Perdus", nombre(Progres.compte("boxe.perdus")), "K.-O.", nombre(Progres.compte("boxe.ko")), "Ceintures", ceintures + " / 2");
    }
    private int tues(Fiche q) { return perso == null ? Progres.tues(q.compte()) : Progres.tues(perso, q.compte()); }

    private void record(Ui ui, String regles, boolean vagues, double x, double y) {
        Perso auteur = null;
        int meilleur = 0, score = 0;
        for (Perso p : perso == null ? Perso.values() : new Perso[] { perso }) {
            int v = Progres.compte(Sauvegarde.cle(p, regles, vagues, vagues ? "vague" : "temps")), s = Progres.compte(Sauvegarde.cle(p, regles, vagues, "score"));
            if (v > meilleur || v == meilleur && v > 0 && s > score) { auteur = p; meilleur = v; score = s; }
        }
        if (auteur == null) { ui.texte("—", x, y + 22, 12.5, false, "#666666"); return; }
        ui.texte(vagues ? "Vague " + meilleur : duree(meilleur), x, y + 16, 12.5, true, "#ffd700");
        ui.texte((score > 0 ? nombre(score) + " pts" : "") + (score > 0 && perso == null ? " · " : "") + (perso == null ? auteur.nom : ""), x, y + 28.5, 9.9, false, "#999999");
    }
}
