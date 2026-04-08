# Architecture du Moteur de Calcul Carbone — EcoTrack MVP

## 1. Analyse des entrées/sorties

D'après le modèle de données de [context.md](context.md) :

**Entrées du moteur :**
- `Asset` → rattaché à un `AssetType` (Serveur, Laptop, Écran) et à une `Company`
- `DailyConsumption` → `energy_kwh` pour une date donnée
- `Company` → détermine le pays, donc le facteur d'émission
- `AssetType` → porte le `manufacturing_carbon_footprint`

**Sortie :**

$$\text{carbon\_equivalent\_kgco2} = \text{energy\_kwh} \times \text{emission\_factor(pays)}$$

Et pour l'empreinte totale d'un asset sur une période :

$$\text{total\_kgco2e} = \underbrace{\text{manufacturing\_carbon\_footprint}}_{\text{fabrication (AssetType)}} + \underbrace{\sum_{j} \text{energy\_kwh}_j \times \text{emission\_factor}}_{\text{usage cumulé}}$$

---

## 2. Design Patterns recommandés

### Pattern 1 : Strategy — Calcul du facteur d'émission par pays

Le facteur d'émission varie par pays/région. Demain, il pourrait aussi varier par fournisseur d'énergie ou par année. Le Strategy Pattern permet d'isoler cette variabilité sans toucher au moteur.

```
EmissionFactorStrategy (interface)
├── FranceEmissionFactorStrategy      → 0.0569 kgCO2e/kWh
├── GermanyEmissionFactorStrategy     → 0.3850 kgCO2e/kWh
├── UnitedKingdomEmissionFactorStrategy → 0.2330 kgCO2e/kWh
└── ConfigurableEmissionFactorStrategy → chargé depuis la config/BDD
```

**Pourquoi :** Ajouter un nouveau pays = créer une classe, zéro modification du moteur. Respecte **O** (Open/Closed) de SOLID.

### Pattern 2 : Factory — Résolution de la stratégie

La Factory sélectionne la bonne stratégie au runtime en fonction du pays de la Company.

```
EmissionFactorStrategyFactory
└── getStrategy(countryCode: String) → EmissionFactorStrategy
```

**Pourquoi :** Découple le code appelant de la logique d'instanciation. Centralise le mapping pays → stratégie.

### Pattern 3 : Composition (préféré à Template Method)

Les directives projet imposent **composition > héritage**. Plutôt qu'un `AbstractEngine` avec Template Method, on compose le moteur à partir de briques injectées :

```
CarbonCalculationEngine
├── reçoit: EmissionFactorStrategy       (injection)
├── reçoit: CarbonCalculationValidator   (injection)
├── délègue: calcul fabrication → AssetType.manufacturingCarbonFootprint
└── délègue: calcul usage → strategy.getEmissionFactor() × energyKwh
```

**Pourquoi :** Testable unitairement, chaque brique mockable, pas d'arbre d'héritage fragile.

---

## 3. Structure des packages

```
com.ecotrack.carbon/
│
├── model/                              # Value Objects (immutables, Java records)
│   ├── EmissionFactor.java             #   record(BigDecimal value, String unit, String country)
│   ├── CarbonFootprint.java            #   record(BigDecimal manufacturing, BigDecimal usage, BigDecimal total)
│   └── CarbonCalculationRequest.java   #   record(Asset, AssetType, List<DailyConsumption>, Company)
│
├── strategy/                           # Strategy Pattern
│   ├── EmissionFactorStrategy.java     #   interface: getEmissionFactor(String countryCode) → EmissionFactor
│   ├── GridEmissionFactorStrategy.java #   implémentation: facteur réseau par pays (configurable)
│   └── DefaultEmissionFactorStrategy.java # fallback MVP
│
├── factory/                            # Factory Pattern
│   └── EmissionFactorStrategyFactory.java # résout la stratégie selon le pays
│
├── engine/                             # Moteur de calcul (cœur)
│   ├── CarbonCalculationEngine.java    #   orchestration: validation → manufacturing + usage → résultat
│   └── CarbonCalculationValidator.java #   validation des entrées (asset non null, energy ≥ 0, tenant match)
│
├── service/                            # Couche application (orchestration avec la persistance)
│   └── CarbonCalculationService.java   #   charge les données, appelle le moteur, persiste le résultat
│
└── exception/                          # Exceptions métier
    ├── CarbonCalculationException.java #   base
    ├── MissingEmissionFactorException.java
    └── InvalidConsumptionDataException.java
```

---

## 4. Diagramme de classes (relations clés)

```
┌─────────────────────────┐
│ CarbonCalculationService│  ← couche application (orchestration)
│─────────────────────────│
│ - engine                │──────┐
│ - factory               │──┐   │
│ + calculate(request)    │  │   │
└─────────────────────────┘  │   │
                             │   │
    ┌────────────────────────┘   │
    ▼                            ▼
┌───────────────────────┐  ┌──────────────────────────┐
│ EmissionFactorStrategy│  │ CarbonCalculationEngine   │
│ Factory               │  │──────────────────────────│
│───────────────────────│  │ - strategy               │──▶ EmissionFactorStrategy
│ - strategies: Map     │  │ - validator              │──▶ CarbonCalculationValidator
│ + getStrategy(country)│  │ + calculate(request)     │
└───────────────────────┘  │   → CarbonFootprint      │
         │                 └──────────────────────────┘
         │ crée
         ▼
┌──────────────────────────┐
│ «interface»              │
│ EmissionFactorStrategy   │
│──────────────────────────│
│ + getEmissionFactor(     │
│     countryCode): BigDec.│
│ + supports(country): bool│
└──────────────────────────┘
         △
         │ implémente
    ┌────┴─────────┐
    ▼              ▼
┌──────────┐ ┌──────────────┐
│ Grid     │ │ Default      │
│ Emission │ │ Emission     │
│ Factor   │ │ Factor       │
│ Strategy │ │ Strategy     │
└──────────┘ └──────────────┘
```

---

## 5. Flux de calcul (séquence)

```
1. CarbonCalculationService.calculate(companyId, assetId, dateRange)
   │
   ├─ 2. Charge Asset + AssetType + Company + DailyConsumptions (avec isolation tenant)
   │
   ├─ 3. factory.getStrategy(company.countryCode)
   │      → retourne GridEmissionFactorStrategy("FR")
   │
   ├─ 4. engine.calculate(request)
   │      │
   │      ├─ 4a. validator.validate(request)
   │      │       → vérifie: tenant match, energy ≥ 0, asset actif, pas de doublon date
   │      │
   │      ├─ 4b. manufacturing = assetType.manufacturingCarbonFootprint
   │      │
   │      ├─ 4c. Pour chaque DailyConsumption :
   │      │       usage += consumption.energyKwh × strategy.getEmissionFactor("FR").value
   │      │
   │      └─ 4d. return CarbonFootprint(manufacturing, usage, manufacturing + usage)
   │
   └─ 5. Persiste carbon_equivalent_kgco2 sur chaque DailyConsumption
```

---

## 6. Points d'extensibilité

| Besoin futur | Action | Impact sur le core |
|---|---|---|
| Nouveau type d'asset (Imprimante, Routeur) | Créer un `AssetType` en BDD | **Aucun** — le moteur utilise `AssetType.manufacturingCarbonFootprint` |
| Nouveau pays | Ajouter une entrée dans `GridEmissionFactorStrategy` ou créer une stratégie | **Aucun** sur `CarbonCalculationEngine` |
| Facteur variable par année | Enrichir `EmissionFactorStrategy.getEmissionFactor(country, year)` | Modification interface uniquement |
| Énergie verte vs. réseau | Nouvelle stratégie `RenewableEmissionFactorStrategy` | **Aucun** sur le moteur |
| Calcul par modèle exact (post-MVP) | Surcharger le manufacturing footprint au niveau Asset | Extension du modèle données |

---

## 7. Plan d'implémentation (ordre recommandé)

| Phase | Contenu | Dépendances | Statut |
|---|---|---|---|
| **1** | Value Objects : `EmissionFactor`, `CarbonFootprint`, `CarbonCalculationRequest` | Aucune | ✅ Fait |
| **2** | Exceptions : `CarbonCalculationException`, `MissingEmissionFactorException`, `InvalidConsumptionDataException` | Aucune | ✅ Fait |
| **3** | Interface `EmissionFactorStrategy` + `GridEmissionFactorStrategy` (FR, DE, UK, PL, ES) + `DefaultEmissionFactorStrategy` | Phase 1 | ✅ Fait |
| **4** | `EmissionFactorStrategyFactory` | Phase 3 | ✅ Fait |
| **5** | `CarbonCalculationValidator` | Phase 1, 2 | ✅ Fait |
| **6** | `CarbonCalculationEngine` (cœur du calcul) | Phase 3, 4, 5 | ✅ Fait |
| **7** | `CarbonCalculationService` (orchestration + isolation tenant) | Phase 6 | ✅ Fait |
| **8** | Tests unitaires (engine, stratégies, validator) + tests d'intégration | Toutes | ⬜ À faire |

---

## 8. Résumé des choix

| Principe | Choix architectural |
|---|---|
| **S** (Single Responsibility) | Validator, Engine, Strategy, Factory : chacun son rôle |
| **O** (Open/Closed) | Nouvelle stratégie = nouvelle classe, moteur inchangé |
| **L** (Liskov) | Toute `EmissionFactorStrategy` substituable dans le moteur |
| **I** (Interface Segregation) | Interface `EmissionFactorStrategy` minimale (3 méthodes) |
| **D** (Dependency Inversion) | Engine dépend de l'abstraction `EmissionFactorStrategy`, pas d'une impl. |
| Composition > Héritage | Engine composé de Strategy + Validator injectés |
| `BigDecimal` + arrondi | Calculs déterministes, DECIMAL64 intermédiaire, 2 décimales en sortie |

---

## 9. Fichiers implémentés

| Package | Fichier | Rôle |
|---|---|---|
| `model` | `EmissionFactor.java` | Record — facteur d'émission (kgCO2e/kWh, pays, source) |
| `model` | `CarbonFootprint.java` | Record — résultat du calcul (manufacturing + usage + total) |
| `model` | `CarbonCalculationRequest.java` | Record — entrée du moteur (asset, consommations, company) |
| `exception` | `CarbonCalculationException.java` | Exception de base du module carbone |
| `exception` | `MissingEmissionFactorException.java` | Pas de facteur pour le pays demandé |
| `exception` | `InvalidConsumptionDataException.java` | Données de consommation invalides |
| `strategy` | `EmissionFactorStrategy.java` | Interface Strategy — résolution du facteur d'émission |
| `strategy` | `GridEmissionFactorStrategy.java` | Implémentation — facteurs réseau par pays + multiplicateur énergie (GRID ×1.0, FOSSIL ×1.2, RENEWABLE ×0.5) |
| `strategy` | `DefaultEmissionFactorStrategy.java` | Fallback — moyenne mondiale (0.4360 kgCO2e/kWh) |
| `factory` | `EmissionFactorStrategyFactory.java` | Factory — résolution de la stratégie par pays |
| `engine` | `CarbonCalculationValidator.java` | Validation — pas de doublons dates, liste non vide |
| `engine` | `CarbonCalculationEngine.java` | Moteur — orchestration validate → manufacturing + usage → CarbonFootprint |
| `service` | `CarbonCalculationService.java` | Service applicatif — résolution stratégie + isolation tenant + délégation au moteur |

## 10. Multiplicateurs énergie implémentés

| Source d'énergie | Multiplicateur | Effet |
|---|---|---|
| `GRID` | ×1.0 | Moyenne réseau national (défaut) |
| `FOSSIL` | ×1.2 | Énergie fossile → empreinte majorée de 20% |
| `RENEWABLE` | ×0.5 | Énergie renouvelable → empreinte réduite de 50% |

## 11. Facteurs d'émission de base par pays

| Pays | Code | Facteur (kgCO2e/kWh) |
|---|---|---|
| France | FR | 0.0569 |
| Allemagne | DE | 0.3850 |
| Royaume-Uni | UK | 0.2330 |
| Pologne | PL | 0.6530 |
| Espagne | ES | 0.1520 |
| Fallback mondial | * | 0.4360 |
