package jeu.progression;

import java.util.List;
import jeu.monstres.Espece;

/** Une fiche du bestiaire. « compte » : l'espèce dont on compte les morts (le Pourri meurt en Rampant). */
public record Fiche(Espece espece, Espece compte, String nom, boolean hardcore, String description, String conseil) {
    public static final List<Fiche> LISTE = List.of(
        new Fiche(Espece.NORMAL, Espece.NORMAL, "Le Zombie", false,
            "Le modèle de base. Pas de permis, pas de projet de vie, juste une envie irrépressible de te croquer la cervelle. Il traîne des pieds depuis 2009 et ne compte pas s'arrêter.",
            "Une balle suffit. Le problème, c'est qu'ils sont des centaines."),
        new Fiche(Espece.TANK, Espece.TANK, "Le Tank", false,
            "Ancienne videuse de boîte de nuit. Elle ne laisse toujours entrer personne, sauf que maintenant elle te mange aussi. Il faut trois balles pour qu'elle remarque qu'elle saigne. Et elle déteste qu'on l'appelle « le » Tank : c'est une question de respect.",
            "3 PV : vise-la tôt, avant qu'elle soit sur toi."),
        new Fiche(Espece.MAGICALGIRL, Espece.MAGICALGIRL, "La Magical Girl", true,
            "Elle a signé un contrat avec une adorable créature sans bouche. Elle aurait dû lire les petites lignes. Elle se téléporte dans un nuage de paillettes, ce qui reste plus classe que ta façon de marcher.",
            "Un cercle rose annonce où elle va réapparaître : vise-le."),
        new Fiche(Espece.JOGGEUR, Espece.JOGGEUR, "Le Joggeur", false,
            "Mort pendant son semi-marathon, il a décidé de finir la course quand même. Quand il crie, c'est qu'il a repéré la ligne d'arrivée : toi.",
            "Abats-le dès qu'il crie, ou quand il reprend son souffle. En hardcore, il ne s'arrête plus jusqu'au camp."),
        new Fiche(Espece.EMEUTE, Espece.EMEUTE, "L'Anti-émeute", false,
            "Il maintient l'ordre bien après sa mort. Son bouclier encaisse tout, et il n'a visiblement rien retenu des cours de physique : la foudre s'arrête net sur lui.",
            "Il ne perd qu'un PV par tir, quelle que soit l'arme."),
        new Fiche(Espece.PONDEUSE, Espece.PONDEUSE, "La Pondeuse", false,
            "Elle attend un heureux événement. Plusieurs, en fait. Personne n'a osé demander qui était le père. Au premier tir, elle éclate et tout le monde fait connaissance.",
            "Tue-la de loin : ses larves auront plus de chemin à faire."),
        new Fiche(Espece.LARVE, Espece.LARVE, "La Larve", false,
            "Blanche, molle et pressée. Ce sont les enfants de la Pondeuse : ils ont hérité de son appétit, mais pas de sa lenteur. Elles ne t'appelleront jamais maman.",
            "Une balle chacune, mais elles arrivent par trois."),
        new Fiche(Espece.INFIRMIER, Espece.INFIRMIER, "L'Infirmier", false,
            "Toujours de garde, malgré trois arrêts cardiaques dont le sien. Il soigne les autres zombies mais jamais lui-même : le règlement interdit l'automédication.",
            "Abats-le en premier, sinon tu recommences tout."),
        new Fiche(Espece.BOXEUR, Espece.BOXEUR, "Le Boxeur", true,
            "Ancien champion poids moyen. Il esquive les balles comme il esquivait les impôts. Mais une seule fois : ensuite il doit reprendre son souffle, comme à la fin de chaque round.",
            "Tire une fois pour le faire bouger, puis achève-le pendant qu'il transpire."),
        new Fiche(Espece.POURRI, Espece.RAMPANT, "Le Pourri", false,
            "Il a raté l'apocalypse de peu : il était déjà en train de pourrir. Ses jambes tiennent avec de la bonne volonté et un peu de lichen. Au premier coup, elles abandonnent. Lui, non.",
            "Il tombe au premier tir, mais son buste continue en rampant, au ras du sol : baisse ta visée."),
        new Fiche(Espece.PROMENEUR, Espece.PROMENEUR, "Le Promeneur", false,
            "Il sortait le chien quand tout a commencé. Il n'a jamais trouvé de raison de rentrer. Robe de chambre, pantoufles, et toujours pas de sac pour ramasser.",
            "Tue le chien d'abord. Si tu tues le maître, le chien est lâché, et il est rapide."),
        new Fiche(Espece.CHIEN, Espece.CHIEN, "Le Chien", false,
            "Un bon chien. Enfin, il l'a été. Il rapporte encore, mais plus la balle : ton bras. En laisse, il tire à droite, à gauche, partout sauf au pied.",
            "En laisse, il zigzague devant son maître. Lâché, il zigzague sur tout l'écran."),
        new Fiche(Espece.MINEUR, Espece.MINEUR, "Le Mineur", false,
            "Il était au fond de la mine quand tout a commencé. Six mois à creuser vers la surface, à la pioche, dans le noir. Quand la roche a enfin cédé, il avait oublié qu'on peut marcher dessus.",
            "La terre qui bouge, c'est lui : sous la roche, les balles ne lui font rien. Il remonte à mi-chemin du camp, encore loin des sacs de sable, puis avance à son pas de mineur. Vise-le dès qu'il sort."),
        new Fiche(Espece.EMEUTIER, Espece.EMEUTIER, "L'Émeutier", false,
            "Le premier soir, il était déjà dans la rue, capuche relevée, à jeter des choses sur les gens en uniforme. Il y est resté. Dans sa sacoche, d'étranges cartouches sans marque ni numéro : personne ne sait où il les a trouvées. Le labo aimerait bien en avoir une.",
            "En tombant, il lâche ses cartouches, et la fumée cache ce qui marche derrière. Tes tirs la traversent quand même : continue de viser la ligne. Mieux vaut l'abattre loin du camp."),
        new Fiche(Espece.CHANTEUSE, Espece.CHANTEUSE, "La Diva", true,
            "Elle devait chanter le soir de la première. La salle s'est vidée, puis s'est remplie de zombies. Ils adorent. Chaque fois qu'elle pousse sa note, ils accourent pour le rappel.",
            "Quand elle s'arrête pour chanter, abats-la avant la dernière note, sinon une horde arrive."),
        new Fiche(Espece.GUETTEUR, Espece.GUETTEUR, "Le Guetteur", false,
            "Il surveillait déjà ses voisins avant.",
            "Reste hors de sa vue, ou abats-le avant qu'il hurle."),
        new Fiche(Espece.ARCHIVISTE, Espece.ARCHIVISTE, "L'Archiviste", false,
            "Il classe tout. Toi, ce sera à la lettre D, comme dîner.",
            "La lumière le fige : profites-en."),
        new Fiche(Espece.COBAYE, Espece.COBAYE, "Le Cobaye", false,
            "Il a signé sans lire.",
            "Il court vite : vise-le de loin."),
        new Fiche(Espece.MASTODONTE, Espece.MASTODONTE, "Le Mastodonte", false,
            "Deux mètres cinquante de chair verdâtre. Des pustules qui clignotent comme des guirlandes de Noël, une haleine qui décolle le papier peint, un crachat d'acide qui troue le bitume. Elle sent le fromage oublié tout l'été dans une voiture. Les autres zombies changent de trottoir quand elle passe. Et pourtant… elle t'aime. Vraiment. Chaque crachat est une déclaration, chaque zombie qu'elle invoque, un bouquet de fleurs. Son petit nom, c'est Alana.",
            "C'est toujours la première à venir te voir. Sors de la ligne de son crachat, et recommence : blessée, elle crache deux fois. Ne lui brise pas le cœur trop vite."),
        new Fiche(Espece.FOSSOYEUR, Espece.FOSSOYEUR, "Le Fossoyeur", false,
            "Il a enterré tout le village, puis le village d'à côté, puis lui-même. Il ne s'en est jamais remis. Maintenant il creuse pour les autres, il te réserve une place au premier rang et il prend les mesures à distance, à coups de pelle. Il est très professionnel : chaque tombe est livrée avec son occupant.",
            "Sors du cercle avant que la pelletée tombe, et continue de bouger : blessé, il en jette deux. Casse les tombes avant qu'elles s'ouvrent, ou tape le patron."),
        new Fiche(Espece.FERRAILLEUR, Espece.FERRAILLEUR, "Le Ferrailleur", false,
            "Un mutant qui se prend pour une casse automobile. Personne ne sait d'où sort sa ferraille : il plonge les bras dans le sable et il en tire une portière, un enjoliveur, une plaque du Nord. Il se rhabille avec. C'est son côté coquet.",
            "Chaque tir arrache une pièce de son armure. Une fois nu, il creuse pour s'en refaire une : c'est là qu'il faut taper. Sors de la ligne de ce qui roule."),
        new Fiche(Espece.CANDIDAT, Espece.CANDIDAT, "Le Candidat", false,
            "Battu de peu, il a voulu se rattraper : couper le courant de la ville, équiper la foule, puis revenir en sauveur avec la lumière. Les morts n'étaient pas dans le programme. Six mois plus tard, il n'a toujours pas reconnu sa défaite. Son écharpe, il l'avait commandée d'avance.",
            "Touche-le pendant qu'il fait sa promesse : le micro tombe, et chaque tir compte double. S'il coupe le courant, vise le boîtier qui fait des étincelles."),
        new Fiche(Espece.PATIENT, Espece.PATIENT, "Le Patient Zéro", false,
            "Le premier de tous. Il n'a pas pris de douche depuis.",
            "Trempe-le, puis tire."),
        new Fiche(Espece.DANSEUR, Espece.DANSEUR, "Le Danseur", false,
            "Il avance à reculons, ce qui explique qu'il ait raté la fin du monde. Il glisse, il tourne, il prend la pose, et les zombies autour de lui oublient qu'ils ont faim. Personne ne l'a invité. Personne n'ose le lui dire.",
            "Quand il prend la pose, tous les zombies autour de lui dansent sur place : profites-en pour les viser. Il ne vient que si le disco tourne.")
    );

    /** Comment s'appelle ce monstre (vide s'il n'a pas de fiche). */
    public static String nom(Espece e) {
        for (Fiche f : LISTE) if (f.espece == e || f.compte == e) return f.nom;
        return "";
    }
    public boolean connue() { return Progres.liste("bestiaire").contains(espece.id()); }
    public static int connues() { return (int) LISTE.stream().filter(Fiche::connue).count(); }
    static int especesTuees() { return (int) LISTE.stream().filter(f -> Progres.tues(f.compte) > 0).count(); }

    /** Première rencontre avec ce monstre : sa fiche s'ouvre. */
    public static void rencontre(Espece e) {
        for (Fiche f : LISTE) if (f.espece == e && !f.connue()) {
            Progres.ajouter("bestiaire", e.id());
            Progres.ajouter("nouveautes", "monstre:" + e.id());
            Progres.annoncer("📖 Nouveau monstre dans le bestiaire : " + f.nom);
            Sauvegarde.sauver();
        }
    }
}
