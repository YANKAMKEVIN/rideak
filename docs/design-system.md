# Design System v0.2 — « la planche de manga »

Code : `shared/src/commonMain/kotlin/com/rideak/shared/designsystem/` (gestes de la planche dans `manga/`).
Accès : `RideakTheme.colors / typography / spacing / shapes` (+ `MaterialTheme` mappé dessus).

Toute l'appli est une planche de manga imprimée, **sans rien jeter** de la v0.1 : mêmes couleurs,
mêmes polices Inter et Bangers, mêmes illustrations. Ce qui change, c'est le support et le trait :

- **le papier** : les écrans de menu (accueil, carte, sorties, lieux, profil, récompenses, onboarding,
  pages légales) sont dessinés à l'encre Night sur papier Manga White ;
- **les cases** : chaque bloc est une case à bord d'encre épais (3 dp), coins carrés, sans ombre floue ;
  les cases importantes ont une ombre d'encre dure décalée (4 dp) ;
- **les trames** : points d'encre en quinconce, dessinés en Canvas (`Modifier.screentone`) ;
- **les aplats** : bleu, vert, rouge et jaune ne servent plus que d'aplats, jamais de couleur de texte.

Le **mode sortie** reste sur la feuille de nuit (`NightSheet`) : grands chiffres, cibles de 72 dp,
pas d'éblouissement au crépuscule. Il garde les mêmes cases et cartouches, à la craie Manga White.

## Deux feuilles, une palette

`RideakColors.paper` choisit la feuille ; les alias sémantiques suivent :

| Alias | Papier (menus) | Nuit (sortie) |
|---|---|---|
| `background` | Manga White #F7F4EA | Night #071521 |
| `surface` (fond d'une case) | Manga White #F7F4EA | Night Surface #122A38 |
| `surfaceSunken` (jauge vide, puits) | Papier ombré #E9E3D2 | Surface claire #1E2A38 |
| `textPrimary` | Night #071521 | Manga White #F7F4EA |
| `textSecondary` | Encre douce #4A5663 | Light Surface #A7B3C2 |
| `line` (bords, traits de vitesse, trame) | Night | Manga White |
| `onAccent` (texte sur un aplat) | Night | Night |

`RideakTheme` pose le papier ; `NightSheet { }` bascule un sous-arbre sur la nuit (utilisé autour de
`RideScreen` dans `RideakApp`). Les barres système suivent la feuille (`SystemBarsFor`) : icônes
sombres sur le papier, claires en sortie.

## Contrastes mesurés (WCAG 2.1)

Seuils AA : 4,5 texte normal, 3,0 texte large (≥ 18,66 sp gras ou ≥ 24 sp).
Les paires de texte ci-dessous sont vérifiées par `PaletteContrastTest` (commonTest).

**Papier**

| Texte | Fond | Rapport | AA |
|---|---|---|---|
| Night | Manga White | 16,77 | ✅ |
| Encre douce #4A5663 | Manga White | 6,81 | ✅ |
| Night | Papier ombré #E9E3D2 | 14,39 | ✅ |
| Encre douce #4A5663 | Papier ombré #E9E3D2 | 5,85 | ✅ |
| Night | aplat Exploration Blue #238CFF | 5,51 | ✅ |
| Night | aplat Nature Green #35D66F | 9,66 | ✅ |
| Night | aplat Action Red #FF4B45 | 5,57 | ✅ |
| Night | aplat Reward Yellow #FFD43B | 12,94 | ✅ |
| Blanc « GO ! » (Bangers 34 sp, décor) | Action Red | 3,31 | ✅ texte large |

Pourquoi l'encre seulement : en texte sur Manga White, le bleu (3,05), le rouge (3,01), le vert (1,73)
et le jaune n'atteignent pas 4,5. `PaletteContrastTest` le vérifie aussi, pour que ce tableau soit revu
si la palette change.

**Nuit (mode sortie, inchangée)**

| Texte | Fond | Rapport | AA |
|---|---|---|---|
| Manga White | Night | 16,77 | ✅ |
| Light Surface | Night | 8,67 | ✅ |
| Manga White | Night Surface #122A38 | 13,50 | ✅ |
| Light Surface | Night Surface | 6,98 | ✅ |
| Night | tout aplat de la palette | ≥ 5,51 | ✅ |

**Règles qui en découlent**
1. Sur le papier, le texte est toujours à l'encre (`textPrimary`, `textSecondary`), jamais dans une
   couleur de la palette. Une couleur qui « parle » devient un aplat sous de l'encre : cartouche jaune
   (« +80 XP », « 2 NOUVEAUX ENDROITS ! »), étiquette verte (« Débloqué »), case bleue (% du territoire).
2. Texte sur un aplat = **Night** (`colors.onAccent`, `inkOn(fill)`).
3. Le libellé d'`AdventureButton` est désormais à l'encre sur le rouge (5,57) ; seul le cri « GO ! »,
   décoratif et en très grand, est blanc avec une ombre d'encre dure.
4. Une information n'est jamais portée par la couleur seule : l'onglet choisi a un cartouche jaune
   **et** un libellé plus gras ; les catégories ont leur nom écrit ; les pourcentages sont écrits ;
   un lieu non découvert est une case tramée « ??? ».

## Typographie — deux voix

- **UI** (`typography.ui` = Material `Typography`) : Inter (SIL OFL) pour la lecture.
- **Impact / manga** (`typography.impact`) : Bangers (SIL OFL) pour les chiffres des cases, les titres
  de page (`PageTitle`), la bulle, « GO ! », les récompenses.
- `typography.caps` : libellés de stats et de cases, Inter 800 en petites capitales simulées (Inter n'a
  pas de vraies petites capitales : capitales 11–12 sp, espacées). `CapsText` affiche les capitales mais
  garde le texte d'origine pour l'accessibilité et les tests.
- `typography.metric` : grandes valeurs de sortie. `typography.action` : libellé des CTA.

Polices intégrées via Compose Resources (`shared/src/commonMain/composeResources/font`), licences dans
`docs/licenses/`.

## Espacements et formes

`spacing` : 4 / 8 / 16 / 24 / 32 dp, `touchTarget` 48 dp, `rideTouchTarget` 72 dp (mode sortie),
`panelBorder` 3 dp, `panelShadow` 4 dp, `gutter` 10 dp (blanc entre deux cases).
`shapes` : `small` / `medium` / `large` = coins carrés (cases) ; `pill` reste pour les commandes rondes
du mode sortie.

## La planche (`designsystem/manga/`)

| Geste | Rôle |
|---|---|
| `Modifier.panel(colors, fill, shadow, border)` | case : aplat, bord d'encre intérieur, ombre dure optionnelle (dessinée hors des bornes) |
| `Modifier.screentone(dot)` | trame de points en quinconce, un seul `drawPoints` ; `colors.tone` = encre à 20 % |
| `Modifier.speedLines(color, focus)` | traits de vitesse en coins, figés (pseudo-aléa stable), dessinés par-dessus |
| `Modifier.tilted(deg)` | biais dessiné seulement : la mise en page et la cible tactile restent droites |
| `SpeechBubble` | bulle Manga White, contour d'encre, queue, penchée |
| `NarrationBox` | cartouche de narration jaune, capitales Inter 800 |
| `PageTitle` | titre de page en Bangers sur un trait de marqueur jaune, `heading()` |
| `Tag` | petite étiquette carrée (« +6 zones », « 1 / 6 », « Débloqué ») |
| `StatPanel` | un chiffre de la page : valeur Bangers (rétrécit plutôt que d'être coupée), libellé en capitales, aplat ou trame, lu comme une phrase |
| `CapsText` | capitales à l'écran, mots d'origine pour l'accessibilité ; `fit` = une ligne qui rétrécit jusqu'à 8 sp |

## Composants

| Composant | État |
|---|---|
| `AdventureButton` | ✅ case rouge penchée de 2° (dessin seulement), bord et ombre d'encre, s'enfonce dans son ombre à l'appui ; `shout = "GO !"` ajoute le cri en Bangers blanc qui bat doucement (immobile si le système demande moins d'animations) ; le bouton n'est lu et trouvé que par son libellé ; hauteur min 64 dp |
| `TerritoryCard` | ✅ case bleue pour la part du territoire + case tramée pour les zones explorées + jauge |
| `GrowingBar` | ✅ jauge carrée à bord d'encre, flash jaune au palier |
| `RideakBottomBar` | ✅ filet d'encre au-dessus, onglet choisi = cartouche jaune autour de l'icône + libellé ExtraBold |
| `RideMetric` | ✅ valeur + unité + libellé, lu comme une phrase |
| `ExplorationProgressBar` | ✅ case + jauge carrée |
| `RideMap` (feature/map) | ✅ inchangée ; sur la planche, la carte est encadrée d'une case, rien n'est dessiné dessus |
| `RevealBanner`, `NewPlaces` / `PlaceRow`, `LevelCard`, `BadgeGrid`, `RideRewards` | ✅ cases et cartouches ; lettrage d'encre à ombre jaune dure |
| `RideStatCard`, `LocationChip`, `MapMarker` | prévus, non implémentés |

## Écrans

- **Accueil** : case d'ouverture (illustration `hero_home` + traits de vitesse légers + bulle « Yo !
  Prêt à explorer ? » + cartouche « Épisode N », N = prochaine sortie), puis une bande de cases : carte,
  quatre petites cases « 6/9 » des catégories, territoire, stats (km tramé, sorties en aplat vert,
  spots en aplat rouge), et le bouton GO ! sous le pouce. Téléphone couché : case d'ouverture plus
  basse et page limitée à 560 dp de large.
- **Carte** : la carte dans une grande case ; onglets en cases (choisi = aplat bleu + ombre) ;
  carrousel de catégories en cases (choisie = légende jaune) ; indice en cartouche jaune.
- **Sorties, Lieux, Profil, pages légales** : titres `PageTitle`, lignes en cases, étiquettes carrées.
- **Fin de sortie** : carte encadrée, « SORTIE TERMINÉE ! » à l'encre avec ombre jaune, stats en case
  coupée d'un filet d'encre, icônes dans de petits aplats.
- **Sortie** : feuille de nuit, inchangée (`RideScreen` n'est pas modifié).

## Trois niveaux d'intensité

- **Exploration** : calme, la carte domine (encadrée, jamais recouverte).
- **Ride** : lisibilité et sécurité d'abord. Cibles ≥ 72 dp, feuille de nuit.
- **Moments** : DA manga expressive (cartouches, ombres dures, cri GO !), animations courtes.

## Accessibilité

Cibles ≥ 48 dp (les boutons à 44 dp des réglages sont passés à 48), `heading()` sur les titres,
sémantique fusionnée pour les métriques et les cases de stats, pas de hauteur fixe sur du texte,
info jamais seulement colorée. Le réglage système « réduire les animations » arrête le battement
de « GO ! » (`rememberReducedMotion` : `ANIMATOR_DURATION_SCALE` = 0 sur Android,
`UIAccessibilityIsReduceMotionEnabled` sur iOS).
