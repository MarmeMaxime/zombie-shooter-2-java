# Zombie Shooter 2, version Java

## ⬇️ [TÉLÉCHARGER LE JEU](https://github.com/MarmeMaxime/zombie-shooter-2-java/releases/latest/download/Zombie-Shooter-2.zip)

Pour Windows. Clic droit sur le zip, « Extraire tout », puis ouvrir le dossier `Zombie Shooter 2`. (Le bouton vert « Code » ne donne pas le jeu, seulement son code.)
Ensuite, le jeu se met à jour tout seul : il télécharge la nouveauté pendant qu'on joue et l'installe au lancement suivant (réglable dans les options).

Pour jouer : double-clic sur `Zombie Shooter 2.exe`. Java n'a pas besoin d'être installé.
Les dossiers `app` et `runtime` doivent rester à côté du `.exe` : il en a besoin pour démarrer.

L'appli fabriquée n'est pas dans le dépôt (trop lourde). Pour la fabriquer depuis le code, sous Windows, avec un JDK 25 ou plus :

```powershell
powershell -ExecutionPolicy Bypass -File code\construire.ps1
```

Touches : ↑ ↓ (ou Z / W et S) pour bouger, Espace pour tirer, E ou Maj pour le pouvoir, V pour acheter une vie,
→ ou D pour avancer (dans certaines missions), Échap ou P pour la pause, F11 pour le plein écran.
La souris marche aussi : clic gauche pour tirer, clic droit pour le pouvoir, clic molette pour acheter une vie.
Elles se changent dans les options (⚙), avec le son et la langue. Une manette Xbox marche aussi.

À deux sur le même ordinateur (mode « À deux », en équipe ou en duel, avec ses propres touches) : le premier joue avec Z, S, Espace, E pour le pouvoir et A pour acheter une vie ;
le second avec ↑ ↓ et la souris (clic gauche pour tirer, clic droit pour le pouvoir, clic molette pour acheter une vie). Tout se change dans les options, et une manette peut remplacer l'un des deux.

La boxe (seul contre un bot, en normal ou en hardcore, ou à deux) a ses propres touches : Espace pour le coup rapide, D pour le coup lourd, Z pour esquiver, S pour se garder, E pour l'uppercut ;
à deux, le second frappe à la souris (clic gauche, clic droit pour le coup lourd, clic molette pour l'uppercut), esquive avec ↑ et se garde avec ↓. Une garde trop longue finit par casser, et se garder au début d'un coup lourd l'annule : c'est la feinte.

La boxe s'ouvre en avançant dans la campagne : avant, le jeu n'en parle pas. Un entraînement y apprend chaque geste en huit leçons courtes, puis laisse un mannequin libre : on choisit ce qu'il fait, la jauge et le ralenti. On peut aussi regarder deux bots se battre, et miser des crânes sur l'un d'eux (`Pari` : les cotes viennent de combats simulés ; si un style de bot change, il faut les remesurer). Le championnat, en solo, fait affronter les trois autres personnages à la suite, chacun avec ses habitudes ; il y a une ceinture à gagner par difficulté.

La progression est dans `.zombie-shooter-2` (dossier de l'utilisateur). Le bouton 💾 du menu la copie dans un fichier,
et sait aussi lire une sauvegarde téléchargée depuis la version navigateur.

## Publier une version pour les joueurs

Committer et pousser ne change rien pour eux. Quand une version est prête, et seulement là :

```powershell
powershell -ExecutionPolicy Bypass -File code\publier.ps1 1.2
```

GitHub fabrique alors le jeu et le publie dans les « releases », quelques minutes plus tard. Les jeux déjà installés n'y prennent que les paquets
qui ont changé : `jeu` (le code et les textes), `interface`, `camp`, `personnages`, `monstres`, `campagne`, `decors`, `musique`, `musique-2`, `musique-hardcore`, `musique-hardcore-2`, `musique-eurobeat`, `musique-boss` et `bruitages`
(la liste est dans `construire.ps1`). Un décor ajouté après la 1.2 a son propre paquet. Ne pas supprimer les anciennes releases : un paquet inchangé reste rangé dans celle où il est apparu.

## Le code

Java pur, sans bibliothèque. Tout est dans le dossier `code`, inutile pour jouer.
Après une modification dans `code/src/jeu`, fermer le jeu et lancer `code/construire.ps1` pour refaire l'appli.

Une classe va dans le paquet de son sujet, et n'est `public` que si un autre paquet s'en sert :

| Paquet | Ce qu'il contient |
|---|---|
| `jeu` | `Fenetre` seulement : c'est elle que le lanceur appelle, elle ne doit changer ni de nom ni de place |
| `jeu.base` | les outils communs : dessin, images, son, langues, données ; il ne dépend d'aucun autre paquet |
| `jeu.miseajour` | la recherche des nouvelles versions, et ce que le joueur en voit |
| `jeu.commandes` | le clavier, la souris, la manette et leurs réglages |
| `jeu.progression` | la sauvegarde, les succès, les défis, les statistiques |
| `jeu.persos` | les personnages, leurs armes, leurs pouvoirs et leurs tenues |
| `jeu.monstres` | les espèces de zombies et les boss |
| `jeu.partie` | les règles d'une partie, les vagues, les dialogues, les effets |
| `jeu.modes` | les modes à part : à deux, relais, sur mesure, boss à la chaîne, entraînement, Cauchemar |
| `jeu.camp` | le camp en grand, les tentes, l'album photo, et l'heure, les saisons et les fêtes suivies sur le PC |
| `jeu.campagne` | les missions, les scènes et leurs lieux ; `regles` : ce que chaque mission a de spécial |
| `jeu.boxe` | le ring, ses règles et ses bots |
| `jeu.poker` | la table de poker du camp |
| `jeu.boutique` | le magasin de Monsieur Andrée |
| `jeu.ecrans` | l'interface, les menus et l'écran de jeu |

- `lanceur.Lanceur` : ce que le `.exe` ouvre ; il démarre le jeu, et revient à la version d'avant si une mise à jour ne marche pas. `MiseAJour` : cherche et télécharge la suivante. `QuoiDeNeuf` : ce qu'elle apporte, écrit dans `code/ressources/nouveautes.json` (à compléter avant de publier).
- `Fenetre` : la fenêtre et la boucle de jeu. `Ui` : les boutons et les textes. `Dessin` : les formes et l'écriture.
- `Ecran` (interface) : ce que la fenêtre affiche. `Menu` et `EcranListe` (abstraites) et leurs écrans, `EcranJeu` pendant la partie : son déroulement et ses commandes ; ce qu'on y lit est dans `BarreDuHaut`, `BoutiqueVagues` et `FinDePartie`.
- `Pilote` : le Sergent qui joue tout seul en difficulté Bébé (`Bebe` : ce qu'elle ouvre, ce qu'il raconte).
- `Habitants` : les persos débloqués qui se promènent dans le camp du menu, et leurs répliques (`code/ressources/camp.json` ; « apres » : seulement une fois cette mission réussie).
- `Climat` dessine le camp selon `Horloge` (console : `heure` et `date` pour la forcer). `Tente` : ce qu'il y a dans chacune et quand ça arrive (`code/ressources/camp/tentes.json`) ; `Reactions` : ce que font les choses quand on y touche (gestes, bruits, effets ; pour le décor, `touches.json`). `Contrat` : les contrats du mode Vagues.
- `Partie` : les règles, sans rien savoir de la fenêtre. `Vagues` y ajoute le mode Vagues, et `Surprises` ses événements (train fantôme, caisse larguée, brouillard) ; le train passe aussi en Classique et à deux. `BossALaChaine`, `SurMesure` (réglée dans `EcranSurMesure`, avec les règles de `Bizarrerie` cochées dans `EcranBizarre`) et `Relais` (toute l'équipe à la suite, son ordre choisi dans `EcranRelais`, ce que chacun dit en entrant dans `code/ressources/relais.json`) `Duo` (deux joueurs en équipe, préparé dans `EcranDuo`) et `Duel` (les mêmes, chacun ses points), et `BoxeADeux` (le ring, à deux ou contre un `Bot` choisi dans `EcranBoxe` ; ses règles sont dans `Combat`, son décor dans `Ring`) sont des `Scenario`, comme les missions.
- `Cauchemar` : le mode où l'on envoie les monstres, avec ses prix et ses réglages ; `Defenseur` joue le perso d'en face, `BarreDesMonstres` est la barre de droite. `Classique` : les ruées, les lieux et la série. `Vengeance` : le monstre qui a eu le joueur revient. `Revoir` : la mort au ralenti, gardée par `Gif`.
- `Tenue` : les habits. Trois tenues uniques ont leurs propres animations : `Veteran`, `Prototype`, `Celeste`.
- `Monstre` (abstraite) : une classe par espèce. `Boss` (abstraite), avec l'interface `Attaque`.
- `Espece` : les réglages des monstres. `Perso` : ceux des personnages. `Arme` (interface) : une classe par arme.
- `Reglable` (interface) : une action dont on choisit la touche ou le bouton de souris, `Commande` pour le jeu, `CommandeDuo` pour le mode à deux et `CommandeBoxe` pour la boxe.
- `Scenario` (abstraite) : une partie guidée, `Entrainement` ou `Mission`. `Regle` (abstraite) : ce qu'une mission a de spécial (`Camion`, `Boxe`, `Tapis`…).
- `Combat` : les règles de la boxe, sans rien d'affiché. `Adversaire` (interface) : celui qui tient un côté tout seul, `Bot` ou le mannequin de `LeconBoxe`. `BoxeADeux` montre le combat ; `Championnat`, `CombatDeBots` et `LeconBoxe` en héritent. `Pugiliste` : qui peut boxer, avec ses images et son style de bot. `Colosse` : le bot de Gégé, dans l'arène des bots seulement. `Garderobe` : la tenue choisie pour chaque coin du ring.
- `Campagne` : les missions, les persos à débloquer. `EcranScene` : les discussions ; `Lieu` (interface) : leurs décors.
- `Langue` (abstraite) : le jeu est écrit en français, `Dessin` traduit chaque texte juste avant de l'écrire (`Dictionnaire` : anglais et espagnol).
- `Confort` : l'option qui adoucit les secousses et les flashs ; tout nouvel effet de ce genre passe par `Confort.doux`.
- `Son`, `DecodeurMp3` : le mélangeur, et notre propre décodeur MP3 (tout en Java, sans rien demander à Windows).
- `code/outils` (pas dans le dépôt) : fabrique les images du jeu (sprites, tenues, décors, émojis) à partir de leur dessin en code.
- `code/tests/jeu` (pas dans le dépôt) : des robots qui jouent des parties et toute la campagne, et des essais de chaque écran.
