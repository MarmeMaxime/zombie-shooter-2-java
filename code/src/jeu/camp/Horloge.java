package jeu.camp;

import java.time.LocalDateTime;
import java.time.MonthDay;

/** L'heure et la date du PC, vues du camp : le moment de la journée, la saison, les fêtes. Les missions gardent leur météo à elles. */
public final class Horloge {
    public enum Moment { MATIN, JOUR, SOIR, NUIT; public String id() { return name().toLowerCase(); } }
    public enum Saison { PRINTEMPS, ETE, AUTOMNE, HIVER; public String id() { return name().toLowerCase(); } }

    /** Forcées par la console (-1 et null : les vraies). */
    public static double heure = -1;
    public static MonthDay jour;

    public static LocalDateTime maintenant() {
        LocalDateTime t = LocalDateTime.now();
        if (jour != null) t = t.withDayOfMonth(1).withMonth(jour.getMonthValue()).withDayOfMonth(Math.min(jour.getDayOfMonth(), jour.getMonth().length(t.toLocalDate().isLeapYear())));
        return heure < 0 ? t : t.withHour((int) heure).withMinute((int) (heure % 1 * 60));
    }
    /** Le soleil se lève vers 6 h et se couche vers 22 h en été ; vers 8 h 45 et 17 h en hiver. */
    public static Moment moment() {
        LocalDateTime t = maintenant();
        double h = t.getHour() + t.getMinute() / 60.0, ete = Math.cos((t.getDayOfYear() - 172) * 2 * Math.PI / 365), lever = 7.35 - 1.35 * ete, coucher = 19.4 + 2.4 * ete;
        return h < lever - 0.5 || h >= coucher + 0.5 ? Moment.NUIT : h < lever + 2.5 ? Moment.MATIN : h < coucher - 1.5 ? Moment.JOUR : Moment.SOIR;
    }
    public static Saison saison() {
        return switch (maintenant().getMonth()) {
            case MARCH, APRIL, MAY -> Saison.PRINTEMPS;
            case JUNE, JULY, AUGUST -> Saison.ETE;
            case SEPTEMBER, OCTOBER, NOVEMBER -> Saison.AUTOMNE;
            default -> Saison.HIVER;
        };
    }
    /** La même du soir au matin : pour savoir qui est de garde cette nuit. */
    public static long nuit() { return maintenant().minusHours(12).toLocalDate().toEpochDay(); }
    /** Il pleut un peu, un jour de printemps sur trois. */
    static boolean pluie() { return saison() == Saison.PRINTEMPS && maintenant().getDayOfYear() % 3 == 0; }

    private static boolean entre(int de, int a) { int j = maintenant().getMonthValue() * 100 + maintenant().getDayOfMonth(); return de <= a ? j >= de && j <= a : j >= de || j <= a; }
    public static boolean halloween() { return entre(1024, 1101); }
    public static boolean noel() { return entre(1210, 106); }
    public static boolean nouvelAn() { return entre(1231, 101); }

    private Horloge() { }
}
