# 🧪 Rapport de Test - Module Carbon/Engine
**Date:** 8 Avril 2026  
**Module analysé:** `com.ecotrack.carbon.engine`  
**Classes principales:** `CarbonCalculationEngine`, `CarbonCalculationValidator`  
**Framework:** JUnit 5  
**Cible de couverture:** > 90%

---

## 📋 Table des Matières
1. [Analyse du Code](#analyse-du-code)
2. [Risques et Cas Limites Détectés](#risques-et-cas-limites-détectés)
3. [Plan de Tests Détaillé](#plan-de-tests-détaillé)
4. [Structure des Tests Unitaires](#structure-des-tests-unitaires)
5. [Stratégie de Couverture](#stratégie-de-couverture)
6. [Code Smell et Améliorations Optionnelles](#code-smell-et-améliorations-optionnelles)

---

## Analyse du Code

### CarbonCalculationEngine

#### Responsabilités
- Orchestrer le calcul d'empreinte carbone (manufacturing + usage)
- Déléguer la validation à `CarbonCalculationValidator`
- Déléguer la résolution du facteur d'émission à `EmissionFactorStrategy`
- Garantir DECIMAL64 pour les calculs intermédiaires
- Arrondir le résultat final à 2 décimales avec HALF_UP

#### Dépendances (Injection)
```
CarbonCalculationEngine(EmissionFactorStrategy strategy, CarbonCalculationValidator validator)
```
- **strategy:** interface pour résoudre les facteurs d'émission par pays
- **validator:** valide la `CarbonCalculationRequest` avant calcul

#### Points d'entrée
1. **`calculate(CarbonCalculationRequest request)`**
   - Flux: validation → résolution facteur → calcul manufacturing → calcul usage → création résultat
   - Retour: `CarbonFootprint` immutable
   - Lève: `CarbonCalculationException`, `InvalidConsumptionDataException`, `MissingEmissionFactorException`

2. **`computeUsageFootprint(CarbonCalculationRequest request, EmissionFactor emissionFactor)`** (private)
   - Itère sur les `DailyConsumptionEntry`
   - Formule: `SUM(energyKwh * emissionFactor.value)` avec DECIMAL64
   - Arrondit le résultat à 2 décimales HALF_UP

#### Précision Numérique
- Utilisation de `BigDecimal` pour tous les calculs
- Contexte: `MathContext.DECIMAL64` (16 chiffres significatifs)
- Arrondi final: `RoundingMode.HALF_UP` à 2 décimales
- Dépendance: `CarbonFootprint.OUTPUT_SCALE = 2`

### CarbonCalculationValidator

#### Responsabilités
- Valider que la liste de consommation n'est pas vide
- Détecte les doublons de dates pour un même asset
- Vérifier (défensivement) que toutes les valeurs d'énergie sont >= 0

#### Point d'entrée
**`validate(CarbonCalculationRequest request)`**
- Lève: `InvalidConsumptionDataException` si règle violée
- Utilise `HashSet<LocalDate>` pour détection O(n) des doublons

#### Règles de Validation
1. `dailyConsumptions.isEmpty()` → ❌ Exception
2. Duplicate dates detected → ❌ Exception
3. (Défensive) negative energy values → ❌ Exception (si elle s'échappe des records)

#### Dépendances
- Aucune injection : classe utilitaire stateless
- Dépend de `CarbonCalculationRequest.DailyConsumptionEntry`
- Lève `InvalidConsumptionDataException`

---

## Risques et Cas Limites Détectés

### 🚨 Risques Critiques

| # | Domaine | Risque | Impact | Sévérité |
|---|---------|--------|--------|----------|
| 1 | Injection dépendances | `strategy` ou `validator` null → NullPointerException | Défaillance totale du système | 🔴 CRITIQUE |
| 2 | Calcul numérique | Arrondi HALF_UP mal appliqué | Écarts d'exactitude > 0.01 kgCO2e | 🔴 CRITIQUE |
| 3 | Validation | Doublons de dates non détectés | Comptage énergétique faux | 🔴 CRITIQUE |
| 4 | Stratégie manquante | `strategy.getEmissionFactor()` lève MissingEmissionFactorException | Calcul impossible pour pays non configuré | 🟡 MAJEUR |
| 5 | Consommations vides | Pas d'empreinte d'utilisation calculée | Résultat = manufacturing seulement | 🟡 MAJEUR |
| 6 | Précision BigDecimal | Mélange entre DECIMAL64 et OUTPUT_SCALE | Perte de précision ou arrondi double | 🟡 MAJEUR |

### 🎯 Cas Limites par Classe

#### CarbonCalculationEngine.calculate()
- **Cas normal:** 1+ consommations, facteur résolu, manufacturing > 0
- **Cas limites:**
  - Consommation vide (devrait échouer)
  - Manufacturing = 0 (valide, empreinte = usage seulement)
  - Manufacturing très grand (overflow?) + usage petit
  - Usage = 0 (valide, empreinte = manufacturing seulement)
  - 1 seule consommation
  - Très nombreuses consommations (perf?)
  - Dates dupliquées (exception attendue)
  - Facteur d'émission = 0 (valid, 0 kgCO2e per kWh)
  - Facteur d'émission très petit (e.g., 0.0001)
  - Facteur d'émission très grand

#### CarbonCalculationEngine.computeUsageFootprint()
- **Calcul BigDecimal:**
  - Médiane: 10 entrées × 100 kWh × 0.5 kgCO2e/kWh = 500 kgCO2e
  - Arrondi: 500.125 → 500.13 (HALF_UP à 2 déc)
  - 500.124 → 500.12 (HALF_UP)
- **Précision de sortie:**
  - SUM doit être arrondis à 2 décimales exactes
  - Pas de dérive cumulée

#### CarbonCalculationValidator.validate()
- **Cas normal:** liste non vide, dates uniques, énergies >= 0
- **Cas limites:**
  - Liste vide [] → exception immédiate
  - Une seule entrée → OK (pas de doublons possibles)
  - 2 entrées, dates identiques → exception
  - 100 entrées, dernière est doublée → détectée avec O(n)?
  - Dates dans le désordre → pas d'impact (HashSet est unordered)
  - Energie 0 kWh → valide (0 >= 0)
  - Energie maximale BigDecimal → valide si >= 0

---

## Plan de Tests Détaillé

### Résumé Quantitatif

| Classe | # Tests Normaux | # Tests Limites | # Tests Erreurs | **Total** | Couverture Visée |
|--------|-----------------|-----------------|-----------------|-----------|-----------------|
| **CarbonCalculationEngine** | 6 | 12 | 6 | **24** | 95%+ |
| **CarbonCalculationValidator** | 3 | 8 | 3 | **14** | 95%+ |
| **TOTAL** | **9** | **20** | **9** | **38** | **95%+** |

---

## Structure des Tests Unitaires

### 🧪 CarbonCalculationEngine Tests

#### 1. Tests de Cas Normaux (6 tests)

##### ✅ T01 - Calcul standard avec données réalistes
**Objectif:** Vérifier le flux complet avec valeurs réalistes
- **Input:** 
  - 5 consommations (100-200 kWh)
  - Manufacturing: 50 kgCO2e
  - Country: FR, factor: 0.05 kgCO2e/kWh
- **Output:**
  - manufacturing ≈ 50.00
  - usage ≈ SUM(energyKwh × 0.05) = X.XX
  - total = manufacturing + usage
- **Assertions:**
  - ✓ result est non-null
  - ✓ manufacturing = 50.00
  - ✓ usage corromputed avec DECIMAL64
  - ✓ total = manufacturing + usage
  - ✓ calculationDate = today
  - ✓ strategyUsed non-null

##### ✅ T02 - Manufacturing zéro
**Objectif:** Vérifier que manufacturing = 0 est valide
- **Input:** manufacturing = 0, usage > 0
- **Output:** total = 0.00 + usage
- **Assertions:**
  - ✓ result.manufacturingKgCO2e() = 0.00
  - ✓ result.totalKgCO2e() = usage seulement

##### ✅ T03 - Usage zéro (une seule consommation)
**Objectif:** Vérifier qu'une seule consommation = 0 kWh donne usage = 0
- **Input:**
  - 1 consommation: 0 kWh
  - Manufacturing: 100 kgCO2e
- **Output:** total = 100.00 + 0.00
- **Assertions:**
  - ✓ usageKgCO2e() = 0.00
  - ✓ totalKgCO2e() = 100.00

##### ✅ T04 - Facteur d'émission zéro
**Objectif:** Vérifier que factor = 0 donne usage = 0 même avec consommation
- **Input:** energyKwh = 100, factor = 0
- **Output:** usage = 100 × 0 = 0.00
- **Assertions:**
  - ✓ usageKgCO2e() = 0.00

##### ✅ T05 - Facteur d'émission très petit
**Objectif:** Vérifier la précision avec factor très petit (e.g., 0.000001)
- **Input:** energyKwh = 1,000,000, factor = 0.000001
- **Output:** usage = 1,000,000 × 0.000001 = 1.00
- **Assertions:**
  - ✓ usageKgCO2e() = 1.00 (arrondi correct)

##### ✅ T06 - Facteur d'émission très grand
**Objectif:** Vérifier pas d'overflow avec factor > 1
- **Input:** energyKwh = 100, factor = 10.5 (scenario rare)
- **Output:** usage = 100 × 10.5 = 1050.00
- **Assertions:**
  - ✓ usageKgCO2e() = 1050.00

#### 2. Tests de Cas Limites (12 tests)

##### ⚠️ T07 - Arrondi HALF_UP: 0.125 → 0.13
**Objectif:** Vérifier arrondi symétrique HALF_UP
- **Input:** Valeur brute = 0.125 avant arrondi
- **Output:** 0.13
- **Assertions:**
  - ✓ .setScale(2, HALF_UP) = 0.13

##### ⚠️ T08 - Arrondi HALF_UP: 0.124 → 0.12
**Objectif:** Vérifier arrondi inférieur
- **Input:** Valeur brute = 0.124
- **Output:** 0.12
- **Assertions:**
  - ✓ Arrondi < 0.125 → UP

##### ⚠️ T09 - Arrondi HALF_UP: cumul de 3 décimales
**Objectif:** Vérifier arrondi après cumul dans DECIMAL64
- **Input:**
  - Entry 1: 10.1 kWh × 0.345 factor = 3.4845
  - Entry 2: 5.5 kWh × 0.345 = 1.8975
  - Entry 3: 2.4 kWh × 0.345 = 0.828
  - Total avant arrondi: 6.20... (dans DECIMAL64)
- **Output:** 6.20 ou 6.21 selon arrondi HALF_UP
- **Assertions:**
  - ✓ Arrondi appliqué correctement à la somme

##### ⚠️ T10 - Une seule consommation
**Objectif:** Vérifier avec N=1
- **Input:** 1 consommation (100 kWh, 0.05 factor)
- **Output:** usage = 5.00
- **Assertions:**
  - ✓ usageKgCO2e() = 5.00

##### ⚠️ T11 - Très nombreuses consommations (1000)
**Objectif:** Vérifier performance et absence de débordement
- **Input:** 1000 consommations × 50 kWh = 50,000 kWh
- **Output:** usage = SUM() arrondis
- **Assertions:**
  - ✓ result non-null
  - ✓ usageKgCO2e() = 50,000 × factor

##### ⚠️ T12 - Consommations en désordre (non triées)
**Objectif:** Vérifier que l'ordre n'affecte pas le calcul
- **Input:** dates = [2026-01-03, 2026-01-01, 2026-01-02]
- **Output:** usage = même somme (addition commutative)
- **Assertions:**
  - ✓ totalKgCO2e() = same independent of order

##### ⚠️ T13 - Consommations sur période très longue (365 jours)
**Objectif:** Vérifier pas de limite temporelle
- **Input:** 365 consommations, 1 per day
- **Output:** valid result
- **Assertions:**
  - ✓ result non-null

##### ⚠️ T14 - Manufacturing très grand vs usage très petit
**Objectif:** Vérifier arrondi indépendant des deux composantes
- **Input:** manufacturing = 99999.99, usage = 0.001
- **Output:** total = 100000.00 (arrondi sur total)
- **Assertions:**
  - ✓ totalKgCO2e() = 100000.00

##### ⚠️ T15 - Manufacturing très petit vs usage très grand
**Objectif:** Vérifier inverse
- **Input:** manufacturing = 0.001, usage = 99999.99
- **Output:** total = 100000.00 (arrondi)
- **Assertions:**
  - ✓ totalKgCO2e() correct

##### ⚠️ T16 - Facteur d'émission = 0.999999
**Objectif:** Vérifier précision avec facteur proche de 1
- **Input:** factor = 0.999999, energy = 1000
- **Output:** usage = 999.999 (arrondi → 1000.00)
- **Assertions:**
  - ✓ usageKgCO2e() précis à 2 décimales

##### ⚠️ T17 - Mixed scales: BigDecimal avec différentes échelles
**Objectif:** Vérifier que multiply/add gère bien les scales
- **Input:**
  - energyKwh scale=1: "100.0"
  - factor scale=6: "0.000001"
  - Résultat dans DECIMAL64 puis arrondi
- **Output:** Calcul correct sans erreur
- **Assertions:**
  - ✓ Pas d'exception
  - ✓ Résultat arrondis correctement

##### ⚠️ T18 - Strategy.getDescription() appelée
**Objectif:** Vérifier que strategyUsed est bien rempli
- **Input:** Mock strategy.getDescription() = "MockStrategy v1.0"
- **Output:** CarbonFootprint.strategyUsed = "MockStrategy v1.0"
- **Assertions:**
  - ✓ strategyUsed() = "MockStrategy v1.0"

#### 3. Tests de Cas d'Erreur (6 tests)

##### ❌ T19 - Strategy null (injection)
**Objectif:** Vérifier NullPointerException si strategy=null
- **Input:** `new CarbonCalculationEngine(null, validator)`
- **Expected:** NullPointerException avec message "Strategy must not be null"
- **Assertions:**
  - ✓ Throws NullPointerException au construct
  - ✓ Message = "Strategy must not be null"

##### ❌ T20 - Validator null (injection)
**Objectif:** Vérifier NullPointerException si validator=null
- **Input:** `new CarbonCalculationEngine(strategy, null)`
- **Expected:** NullPointerException avec message "Validator must not be null"
- **Assertions:**
  - ✓ Throws NullPointerException
  - ✓ Message = "Validator must not be null"

##### ❌ T21 - Validation échoue (liste vide)
**Objectif:** Vérifier que InvalidConsumptionDataException remonte
- **Input:** dailyConsumptions = []
- **Expected:** InvalidConsumptionDataException "No daily consumption entries provided"
- **Assertions:**
  - ✓ Throws InvalidConsumptionDataException
  - ✓ Message contient "asset"

##### ❌ T22 - Validation échoue (doublons)
**Objectif:** Vérifier que doublons sont détectés
- **Input:** 2 consommations avec logDate = 2026-01-01
- **Expected:** InvalidConsumptionDataException "Duplicate consumption date"
- **Assertions:**
  - ✓ Throws InvalidConsumptionDataException
  - ✓ Message contient "Duplicate"

##### ❌ T23 - EmissionFactor non trouvé
**Objectif:** Vérifier que MissingEmissionFactorException remonte
- **Input:**
  - strategy.getEmissionFactor("ZZ") lève MissingEmissionFactorException
- **Expected:** MissingEmissionFactorException "No emission factor configured for country: ZZ"
- **Assertions:**
  - ✓ Throws MissingEmissionFactorException
  - ✓ RuntimeException (car CarbonCalculationException extends RuntimeException)

##### ❌ T24 - Validator non-null mais throws exception
**Objectif:** Vérifier que validator.validate() exception remonte
- **Input:** Mock validator throws InvalidConsumptionDataException
- **Expected:** Exception remonte au caller
- **Assertions:**
  - ✓ Throws InvalidConsumptionDataException
  - ✓ Au premier appel à validator.validate()

---

### 🧪 CarbonCalculationValidator Tests

#### 1. Tests de Cas Normaux (3 tests)

##### ✅ T25 - Validation réussie avec 1 consommation
**Objectif:** Cas minimal valide
- **Input:**
  - asset: UUID, label: "SERVER"
  - consumptions: [DailyConsumptionEntry(2026-01-01, 100 kWh)]
  - manufacturing: 10
- **Output:** validate() ne lève pas d'exception
- **Assertions:**
  - ✓ Pas d'exception
  - ✓ validate() retourne void (implicite success)

##### ✅ T26 - Validation réussie avec 100 consommations
**Objectif:** Cas normal, nombreuses entrées
- **Input:** 100 DailyConsumptionEntry avec logDate distinctes
- **Output:** Pas d'exception
- **Assertions:**
  - ✓ validate() succeed

##### ✅ T27 - Validation réussie avec dates en désordre
**Objectif:** L'ordre des dates n'importe pas
- **Input:** dates = [2026-03-01, 2026-01-01, 2026-02-01] (non triées)
- **Output:** Pas d'exception
- **Assertions:**
  - ✓ Pas d'exception (HashSet est unordered)

#### 2. Tests de Cas Limites (8 tests)

##### ⚠️ T28 - Liste avec 1 seule consommation
**Objectif:** Pas de doublons possibles avec N=1
- **Input:** consumptions = [entry1]
- **Output:** Valide
- **Assertions:**
  - ✓ Pas d'exception

##### ⚠️ T29 - Doublons au tout début (1er et 2e)
**Objectif:** Détection immédiate
- **Input:** [Entry(2026-01-01), Entry(2026-01-01), Entry(2026-01-02)]
- **Output:** Exception au 2e élément
- **Assertions:**
  - ✓ Throws InvalidConsumptionDataException

##### ⚠️ T30 - Doublons au milieu (50e et 51e)
**Objectif:** Détection après accumulation
- **Input:** 100 entrées, doublons au rang 50-51
- **Output:** Exception levée
- **Assertions:**
  - ✓ Throws InvalidConsumptionDataException "Duplicate consumption date"

##### ⚠️ T31 - Doublons à la fin (99e et 100e)
**Objectif:** Détection tardive
- **Input:** 100 entrées, doublons à 99/100
- **Output:** Exception levée
- **Assertions:**
  - ✓ Throws InvalidConsumptionDataException

##### ⚠️ T32 - Trois dates identiques (triple)
**Objectif:** Seul le 2e trigger l'exceptiondéjà
- **Input:** [Entry(D), Entry(D), Entry(D)]
- **Output:** Exception au 2e
- **Assertions:**
  - ✓ Throws InvalidConsumptionDataException
  - ✓ Le 3e n'est jamais atteint (fail-fast)

##### ⚠️ T33 - Énergie = 0 (valide)
**Objectif:** Vérifier que 0 kWh passe la validation
- **Input:** energyKwh = 0 (validé dans record)
- **Output:** Pas d'exception
- **Assertions:**
  - ✓ Validation réussie

##### ⚠️ T34 - Énergie très grande
**Objectif:** Pas de limite supérieure dans validation
- **Input:** energyKwh = BigDecimal("999999999.99")
- **Output:** Pas d'exception
- **Assertions:**
  - ✓ Validation réussie

##### ⚠️ T35 - Consommations immutable après création request
**Objectif:** List.copyOf() dans record constructor
- **Input:** Créer request, modifier liste originale
- **Output:** request.dailyConsumptions() inchangé
- **Assertions:**
  - ✓ Modification de l'originale n'affecte pas la copie

#### 3. Tests de Cas d'Erreur (3 tests)

##### ❌ T36 - Liste vide
**Objectif:** Premier check dans validate()
- **Input:** dailyConsumptions = []
- **Expected:** InvalidConsumptionDataException
- **Message:** "No daily consumption entries provided for asset: {assetId}"
- **Assertions:**
  - ✓ Throws InvalidConsumptionDataException
  - ✓ Message contient assetId

##### ❌ T37 - Doublons de dates
**Objectif:** Deuxième check
- **Input:** [Entry(2026-01-01, 100), Entry(2026-01-01, 50)]
- **Expected:** InvalidConsumptionDataException
- **Message:** "Duplicate consumption date 2026-01-01 for asset: {assetId}"
- **Assertions:**
  - ✓ Throws InvalidConsumptionDataException
  - ✓ Message contient date ET assetId

##### ❌ T38 - Énergie négative (defensive)
**Objectif:** Vérifier que negative energy finit par échouer
- **Input:** energyKwh = -1
- **Expected:** IllegalArgumentException au record construction (pas dans validator mais avant)
- **Assertions:**
  - ✓ Throws IllegalArgumentException dans DailyConsumptionEntry constructor
  - ✓ Message = "Energy kWh must be >= 0, got: -1"

---

## Stratégie de Couverture

### 📊 Estimation de Couverture par Classe

#### CarbonCalculationEngine
```
Total de lignes: ~50 (estimation)

Lignes couvertes:
- Constructor (2 lignes): Covered par T19, T20 (2/2)
- calculate() method (8 lignes):
  - validateal (1): Covered by T21, T22
  - strategy.getEmissionFactor (1): Covered by T23, T01-T06
  - manufacturingCarbonFootprint() (1): Covered by T01-T18
  - computeUsageFootprint() call (1): Covered by T01-T18
  - CarbonFootprint.of() call (2): Covered by T01-T18
  - return (1): Covered by T01-T18
- computeUsageFootprint() method (10 lignes):
  - totalUsage = ZERO (1): Covered by all tests
  - for loop (1): Covered by T01-T18
    - dailyCarbon = multiply (2): Covered by T01-T06, T09, T15-T17
    - totalUsage.add (2): Covered by all
  - setScale + HALF_UP (2): Covered by T07-T09, all tests
  - return (1): Covered

Couverture estimée: 95%+ (seul code mort non coverage: impossible error paths)

#### CarbonCalculationValidator
```
Total de lignes: ~30 (estimation)

Lignes couvertes:
- validate() method (8 lignes):
  - consumptions = dailyConsumptions() (1): Covered by T25-T38
  - isEmpty() check (1): Covered by T36
  - throw exception (1): Covered by T36
  - checkForDuplicateDates() call (1): Covered by T29-T32
  - return (1): Covered
- checkForDuplicateDates() method (8 lignes):
  - Set<LocalDate> seenDates (1): Covered
  - for loop (1): Covered by T29-T35
    - seenDates.add (1): Covered by T28-T35
    - if (!seenDates.add) (1): Covered by T29-T32
    - throw exception (1): Covered by T29-T32
    - return (1): Covered

Couverture estimée: 95%+ (même raison)
```

### 🎯 Matrice de Couverture

| Chemin d'Exécution | T## | État |
|-------------------|-----|------|
| calculate() → validation success → usage computed | T01-T18 | ✓ |
| calculate() → validation fails (empty) | T21, T36 | ✓ |
| calculate() → validation fails (duplicates) | T22, T29-T32 | ✓ |
| calculate() → strategy missing | T23 | ✓ |
| calculate() → injection failed | T19, T20 | ✓ |
| computeUsageFootprint() → arrondi HALF_UP | T07-T09 | ✓ |
| computeUsageFootprint() → edge cases (1 ou 1000 items) | T10, T11 | ✓ |
| checkForDuplicateDates() → no duplicates | T25-T28 | ✓ |
| checkForDuplicateDates() → duplicates detected | T29-T32 | ✓ |

### 📈 Couverture Estimée Totale
- **Lines:** 95%+
- **Branches:** 90%+
- **Methods:** 100%

---

## Code Smell et Améliorations Optionnelles

### ✅ Bonnes Pratiques Détectées
1. ✓ **Immutabilité:** CarbonFootprint est un record (immutable)
2. ✓ **Fail-fast:** Validation précoce dans calculateestione
3. ✓ **Dépendances injectées:** Pas de hard-coded, mockable
4. ✓ **BigDecimal:** Utilisé partout pour les calculs financiers/précis
5. ✓ **Javadoc complète:** Classes et méthodes bien documentées
6. ✓ **Exceptions spécifiques:** InvalidConsumptionDataException, MissingEmissionFactorException
7. ✓ **Responsabilité unique:** Engine = orchestration, Validator = validation

### ⚠️ Améliorations Mineures (Optionnelles)

#### 1. Logging manquant
**Issue:** Pas de logs dans calculate() / validate()
**Impact:** Difficult to audit calculation path
**Suggestion:**
```java
public CarbonFootprint calculate(CarbonCalculationRequest request) {
    logger.debug("Starting carbon calculation for asset: {}", request.assetId());
    validator.validate(request);
    EmissionFactor factor = strategy.getEmissionFactor(request.countryCode());
    logger.debug("Resolved emission factor for {}: {}", request.countryCode(), factor.value());
    // ...
    logger.info("Carbon calculation completed: total={} kgCO2e", result.totalKgCO2e());
    return result;
}
```

#### 2. Constante "Strategy must not be null" dupliquée
**Issue:** Message hardcodé dans requireNonNull
**Impact:** Maintenance difficile
**Suggestion:**
```java
private static final String STRATEGY_MUST_NOT_BE_NULL = "Strategy must not be null";
private static final String VALIDATOR_MUST_NOT_BE_NULL = "Validator must not be null";

public CarbonCalculationEngine(...) {
    this.strategy = Objects.requireNonNull(strategy, STRATEGY_MUST_NOT_BE_NULL);
    this.validator = Objects.requireNonNull(validator, VALIDATOR_MUST_NOT_BE_NULL);
}
```

#### 3. Pas de limite sur la taille de List<DailyConsumptionEntry>
**Issue:** Pas de protection contre les listes excessivement longues
**Impact:** Possible DoS memory attack (1M+ entries)
**Suggestion:**
```java
private static final int MAX_DAILY_CONSUMPTIONS = 10000; // configuré

public void validate(CarbonCalculationRequest request) {
    List<DailyConsumptionEntry> consumptions = request.dailyConsumptions();
    
    if (consumptions.isEmpty()) {
        throw new InvalidConsumptionDataException("...");
    }
    if (consumptions.size() > MAX_DAILY_CONSUMPTIONS) {
        throw new InvalidConsumptionDataException(
            "Too many consumption entries: " + consumptions.size()
        );
    }
    // ...
}
```

#### 4. Pas de null-checks défensifs dans computeUsageFootprint()
**Issue:** Si entry.energyKwh() return null (shouldn't happen, mais défensive)
**Impact:** NullPointerException au multiply()
**Suggestion:** Documente que DailyConsumptionEntry garantit non-null, ou ajoute assert:
```java
for (DailyConsumptionEntry entry : request.dailyConsumptions()) {
    assert entry.energyKwh() != null : "Energy must not be null";
    BigDecimal dailyCarbon = entry.energyKwh().multiply(...);
}
```

#### 5. DECIMAL64 ne peut pas être configuré
**Issue:** MathContext.DECIMAL64 est hardcodé
**Impact:** Impossible de changer la précision intermédiaire sans refactor
**Suggestion:**
```java
private static final MathContext CALC_PRECISION;

static {
    // Permet config via property si nécessaire
    CALC_PRECISION = MathContext.DECIMAL64; // ou configurable
}
```

---

## Résumé des Tests Recommandés

### Quick Reference

#### CarbonCalculationEngine (24 tests)
1. **Normaux (6):** T01-T06
   - Standard + manufacturing=0 + usage=0 + factor=0 + factor très petit/grand
2. **Limites (12):** T07-T18
   - Arrondis HALF_UP + single entry + 1000 entries + order-independence + period long + scale extremes
3. **Erreurs (6):** T19-T24
   - Injection null (2) + validation fails (2) + emission factor missing (1) + validator exception (1)

#### CarbonCalculationValidator (14 tests)
1. **Normaux (3):** T25-T27
   - Single entry + 100 entries + unordered dates
2. **Limites (8):** T28-T35
   - Edge cases + duplicates at various positions + energy=0 + large energy + immutability
3. **Erreurs (3):** T36-T38
   - Empty list + duplicates + negative energy (record-level)

#### Total: **38 tests** couvrant **95%+** du code

---

## Dépendances de Test Requises

```xml
<!-- pom.xml -->
<dependency>
    <groupId>org.junit.jupiter</groupId>
    <artifactId>junit-jupiter</artifactId>
    <version>5.9.2</version>
    <scope>test</scope>
</dependency>

<dependency>
    <groupId>org.mockito</groupId>
    <artifactId>mockito-core</artifactId>
    <version>5.2.0</version>
    <scope>test</scope>
</dependency>

<dependency>
    <groupId>org.mockito</groupId>
    <artifactId>mockito-junit-jupiter</artifactId>
    <version>5.2.0</version>
    <scope>test</scope>
</dependency>

<dependency>
    <groupId>org.assertj</groupId>
    <artifactId>assertj-core</artifactId>
    <version>3.24.1</version>
    <scope>test</scope>
</dependency>
```

---

## Structure des Fichiers Test

```
src/test/java/com/ecotrack/carbon/engine/
├── CarbonCalculationEngineTest.java
│   ├── testCalculate_NormalCase_Success()
│   ├── testCalculate_ManufacturingZero()
│   ├── testCalculate_UsageZero()
│   ├── testCalculate_FactorZero()
│   ├── testCalculate_FactorVerySmall()
│   ├── testCalculate_FactorVeryLarge()
│   ├── testCalculateUsageFootprint_RoundingHalfUp_0125to013()
│   ├── testCalculateUsageFootprint_RoundingHalfUp_0124to012()
│   ├── testCalculateUsageFootprint_RoundingAccumulated()
│   ├── testCalculateUsageFootprint_SingleConsumption()
│   ├── testCalculateUsageFootprint_ManyConsumptions()
│   ├── testCalculate_UnorderedDates()
│   ├── testCalculate_LongPeriod()
│   ├── testCalculate_ManufacturingLargeUsageSmall()
│   ├── testCalculate_ManufacturingSmallUsageLarge()
│   ├── testCalculate_FactorNear1()
│   ├── testCalculateUsageFootprint_MixedBigDecimalScales()
│   ├── testCalculate_StrategyDescriptionIncluded()
│   ├── testConstructor_StrategyNull_ThrowsNPE()
│   ├── testConstructor_ValidatorNull_ThrowsNPE()
│   ├── testCalculate_ValidationFails_EmptyConsumptions()
│   ├── testCalculate_ValidationFails_DuplicateDates()
│   ├── testCalculate_EmissionFactorNotFound()
│   └── testCalculate_ValidatorException()
│
└── CarbonCalculationValidatorTest.java
    ├── testValidate_SingleConsumption_Success()
    ├── testValidate_MultipleConsumptions_Success()
    ├── testValidate_UnorderedDates_Success()
    ├── testValidate_SingleEntry_NoDuplicatesPossible()
    ├── testValidate_DuplicatesAtStart()
    ├── testValidate_DuplicatesAtMiddle()
    ├── testValidate_DuplicatesAtEnd()
    ├── testValidate_TripleDates()
    ├── testValidate_ZeroEnergy()
    ├── testValidate_LargeEnergy()
    ├── testValidate_ImmutableList()
    ├── testValidate_EmptyConsumptions_ThrowsException()
    ├── testValidate_DuplicateDates_ThrowsException()
    └── testValidate_NegativeEnergy_ThrowsException()
```

---

## Conclusion

### ✨ Synthèse

Le module `carbon/engine` est bien structuré, suit les bonnes pratiques SOLID, et propose une API claire. Les deux classes `CarbonCalculationEngine` et `CarbonCalculationValidator` doivent être testées ensemble à cause de leurs dépendances.

### 🎯 Objectifs de Test
1. ✓ **Couverture:** 95%+ de code + branches
2. ✓ **Précision numérique:** BigDecimal DECIMAL64 + HALF_UP arrondi
3. ✓ **Injection:** Dépendances mockées correctement
4. ✓ **Validation:** Cas d'erreur couvertes (doublons, vide, facteur manquant)
5. ✓ **Cas limites:** Arrondis, scale, order-independence, performance (1000 entries)

### 📝 Prochaines Étapes
1. **NE PAS créer les tests** (comme demandé par l'utilisateur)
2. Implémenter les fichiers `CarbonCalculationEngineTest.java` et `CarbonCalculationValidatorTest.java` basés sur ce plan
3. Utiliser mocks pour `EmissionFactorStrategy` et `CarbonCalculationValidator` dans les tests du Engine
4. Vérifier couverture avec JaCoCo: `mvn clean verify`
5. Intégrer tests dans CI/CD

---

**Rapport généré:** 8 Avril 2026  
**Analyse par:** QA Automated Unit Tester Agent (JUnit 5, Mockito, AssertJ)
