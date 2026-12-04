# État du projet RIDEAK

Mis à jour le 4 décembre 2026. Point d'entrée pour reprendre le travail dans une session neuve.

## Où on en est

Branche `main`, à jour avec `origin`, CI verte. Tout ce qui suit est fusionné.

| Domaine | État | Où lire |
|---|---|---|
| Enregistrement de sortie (GPS Android/iOS, Room, reprise) | ✅ | `docs/ride-recording.md` |
| Carte MapLibre stylisée, brouillard d'exploration | ✅ | `docs/spikes/maplibre.md` |
| Moteur d'exploration V1 (interpolation, dérive, vitesse motorisée) | ✅ | `docs/exploration-model.md` |
| « +N zones dévoilées » en fin de sortie | ✅ | `docs/exploration-model.md` |
| Région Cergy : vrai %, 391 cellules praticables, contour sur la carte | ✅ | `docs/osm-data-strategy.md` |
| 45 lieux à découvrir (onglet Lieux, « NOUVEL ENDROIT ! ») | ✅ | `docs/exploration-model.md` |
| Zones privées (suggestions, centre décalé, mode partage) | ✅ | `docs/privacy.md` |
| XP, niveaux, 6 badges illustrés, compteurs par catégorie | ✅ | `docs/exploration-model.md` |
| Carte hors ligne (Profil, ~45 Mo pour Cergy) | ✅ | `docs/spikes/maplibre.md` |
| « Ma carte » : épingles des lieux découverts, cartes du carrousel = filtres par catégorie | ✅ | `MapViewModel.kt` |
| Onboarding au premier lancement (3 pages, « déjà vu » mémorisé) | ✅ | `OnboardingScreen.kt`, `AppSettings.kt` |
| Politique de confidentialité, crédits, « Effacer toutes mes données » | ✅ | `docs/privacy.md` |
| Licence ODbL des packs de régions | ✅ (choix) | `docs/licenses/region-packs-ODbL.md` |
| iOS 17.0 minimum | ✅ | `docs/spikes/maplibre.md` |

## En attente de Kevin (bloquant pour une publication)

1. **Tests sur iPhone** : carte hors ligne en mode avion ; app sous iOS 17 (avertissement de liaison
   restant sur `libicu.icudtl_dat.o`, données seules, risque faible) ; localisation en arrière-plan
   pendant une vraie sortie écran verrouillé (`CLBackgroundActivitySession`, vérifiée à la compilation seulement).

Réglé le 4 décembre : éditeur « Kevin Hermann » et contact dans la politique de confidentialité et les crédits ;
le dépôt étant public, le pack Cergy (ODbL) est publié à son adresse GitHub, liée dans `credits.md`.

## Qualité (barre Kanto)

- CI à chaque PR : detekt (`config/detekt`, dette figée dans `baseline.xml`), build et lint Android,
  tests JVM avec seuil de couverture Kover (85 % des lignes, domaines + données), tests iOS domaine + UI Compose.
- Sauvegarde : `DatabaseMigrationTest` ouvre une base laissée par la version 1 de l'app avec le code actuel ;
  toute nouvelle version de la base doit avoir son schéma exporté (test de garde).
- Parcours automatisés : `FirstRideJourneyTest` (première sortie de bout en bout sous l'UI : enregistrement,
  pause, ❤️, process tué, reprise, fin, carte, Cergy, badge) et `AppJourneyUiTest` (tous les onglets sauf la carte).
- Performance : l'exploration de chaque sortie terminée est calculée une fois et mémorisée (`ExploredRides`),
  la découverte en direct ne traite que les nouveaux points (`LiveDiscovery`).

## Non vérifié en vrai (seulement par tests)

- Bloc « NOUVEL ENDROIT ! » et récompenses de fin de sortie (« +N XP », badge débloqué) :
  une sortie simulée complète (Profil → Outils de développement, ~10 min) suffit à les voir.
- Filtres de « Ma carte » : message « Aucun … découvert pour l'instant » quand la catégorie choisie est vide,
  et masquage en mode partage d'un lieu dont le contour touche une zone privée : couverts par les tests seulement.
- Lieu ouvert depuis « Lieux » alors qu'une carte du carrousel en masque la catégorie : le filtre repasse
  sur « Tout » pour que l'épingle soit visible (`MapViewModel.reveal`), vérifié par les tests seulement.
- Bouton de « Mes sorties » vide pendant une sortie : « RETOUR À LA SORTIE » / « SORTIE INTERROMPUE »,
  comme l'accueil (`rideButtonLabel`), vérifié par les tests seulement.
- Filtre des curiosités (`isBusiness`) : écrit d'après les usages OSM, sans les vraies balises d'« Aeroscoot »
  et « Baby Park » (OSM inaccessible depuis la session) ; ces deux-là sont écartés par identifiant. À la
  prochaine régénération du pack, vérifier la liste « LANDMARK » affichée par l'outil.
- Tous les seuils du moteur (dérive 15 m, 45 km/h, interpolation 60 s / 400 m, découverte 40 / 30 m)
  sont des premières estimations à valider sur de vraies sorties.

## Prochaines tâches possibles

- Mesurer sur de vraies sorties les seuils du moteur et le coût restant : la carte relit encore tous les points
  pour dessiner les traces (lecture seule, sans recalcul d'exploration).

## Repères techniques

- Build et tests : voir `README.md` (JDK = JBR d'Android Studio).
- Suite complète : `./gradlew detekt :core:exploration:jvmTest :core:ride:jvmTest :core:data:jvmTest :tools:regionpack:jvmTest koverVerify :shared:iosSimulatorArm64Test :androidApp:assembleDebug :androidApp:lintDebug`
- Régénérer un pack région : `docs/osm-data-strategy.md` (requêtes Overpass + `:tools:regionpack:run`).
- Machine de dev chargée en mémoire : compilations lentes si deux simulateurs iOS tournent avec Android Studio.
