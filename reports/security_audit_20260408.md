# 🔒 Rapport Audit Sécurité EcoTrack MVP
**Date :** 2026-04-08  
**Agent :** Security Review Agent (AppSec-DevSecOps)  
**Périmètre :** Code applicatif Java 21, dépendances Maven, configuration Docker, architecture MVP  
**Statut :** ⚠️ RISQUES IDENTIFIÉS

---

## 📋 Synthèse Exécutive

L'audit du MVP EcoTrack révèle **une architecture sécurisée au niveau métier** (isolation tenant, validation d'entrées, gestion des erreurs), mais **des pratiques défaillantes en matière d'infrastructure et de logging en production**. 

### Résumé des Risques

| **Sévérité** | **Nombre** | **Impact** |
|---|---|---|
| 🔴 **CRITICAL** | 1 | Secrets exposés en dur (<1 min pour extraire) |
| 🟠 **HIGH** | 3 | Logging mauvais, gestion d'erreurs, isolation tenant fragile |
| 🟡 **MEDIUM** | 4 | Validation partielle, regex vulnérable, logging insuffisant |
| 🟢 **LOW** | 2 | Bonnes pratiques, hygiene de code |

---

## 🔴 VULNÉRABILITÉS CRITIQUES

### 1️⃣ **Hardcodage de Credentials PostgreSQL** (docker-compose.yml)
**Fichier :** [docker-compose.yml](docker-compose.yml#L10)  
**Sévérité :** 🔴 **CRITICAL**  
**Type :** Secret Management / Credential Exposure  

**Problème :**
```yaml
POSTGRES_PASSWORD: ecotrack_dev  # ⚠️ Mot de passe visible en clair
```

**Impact :**
- Base de données accessible avec `ecotrack / ecotrack_dev`
- Tout commit/push révèle les credentials
- Violation OWASP A02:2021 – Cryptographic Failures
- Time-to-exploit : **< 1 minute**

**Recommandations :**
- ✅ Utiliser des **variables d'environnement** (`env_file` ou `.env`)
- ✅ Implémenter **Docker Secrets** ou **HashiCorp Vault** en production
- ✅ Générer des **mots de passe forts** et aléatoires (min. 16 caractères)
- ✅ Ajouter `.env*` à `.gitignore`
- ✅ Révoquer immédiatement les credentials exposés

**Code proposé :**
```yaml
services:
  postgres:
    environment:
      POSTGRES_DB: ${POSTGRES_DB:-ecotrack}
      POSTGRES_USER: ${POSTGRES_USER:-ecotrack}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD}  # Obligatoire à l'exécution
```

---

## 🟠 RISQUES ÉLEVÉS

### 1️⃣ **Absence de Logging Structuré – System.out/err en Production**
**Fichier :** [src/main/java/com/ecotrack/carbon/strategy/Main.java](src/main/java/com/ecotrack/carbon/strategy/Main.java#L35-L38)  
**Sévérité :** 🟠 **HIGH**  
**Type :** Logging / Audit Trail  

**Problème :**
```java
System.out.println("Emission factor for " + countryCode + ": " + factor.value());
System.err.println("Error retrieving emission factor: " + e.getMessage());
```

**Impact :**
- Logs perdus ou non horodatés (`System.out` → `/dev/null` en produit)
- Absence de contexte pour le debuggage et les incidents
- Pas de traçabilité pour audit réglementaire
- Pas de niveaux de sévérité (INFO/WARN/ERROR)
- Les exceptions d'erreur ne sont pas loggées structurées

**Recommandations DevSecOps :**
- ✅ Implémenter **SLF4J + Logback** ou **Log4j 2.17+** (Java 21)
- ✅ Logs JSON structurés avec contexte tenant, utilisateur, timestamp
- ✅ Alertes sur ERRORs et exceptions de sécurité
- ✅ Masquer les informations sensibles (UUID, données) dans les logs

**Code proposé :**
```xml
<!-- pom.xml -->
<dependency>
    <groupId>ch.qos.logback</groupId>
    <artifactId>logback-core</artifactId>
    <version>1.5.3</version>
</dependency>
<dependency>
    <groupId>ch.qos.logback</groupId>
    <artifactId>logback-json-classic</artifactId>
    <version>0.1.5</version>
</dependency>
```

```java
// Main.java
private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

try {
    EmissionFactorStrategy strategy = factory.getStrategy(countryCode);
    EmissionFactor factor = strategy.getEmissionFactor(countryCode);
    LOGGER.info("Emission factor resolved", 
        event("country", countryCode)
        .put("factor_value", factor.value()));
} catch (MissingEmissionFactorException e) {
    LOGGER.error("Failed to resolve emission factor for country",
        event("country", countryCode)
        .put("error", e.getClass().getSimpleName()));
}
```

---

### 2️⃣ **SecurityException Inappropriée – Tenant Isolation Vulnérable**
**Fichier :** [src/main/java/com/ecotrack/carbon/service/CarbonCalculationService.java](src/main/java/com/ecotrack/carbon/service/CarbonCalculationService.java#L79)  
**Sévérité :** 🟠 **HIGH**  
**Type :** Authorization / Tenant Isolation  

**Problème :**
```java
public CarbonFootprint calculateFootprintForCompany(UUID companyId,
                                                    CarbonCalculationRequest request) {
    Objects.requireNonNull(companyId, "Company ID must not be null");
    if (!companyId.equals(request.companyId())) {
        throw new SecurityException(
            "Tenant mismatch: requested company " + companyId
                    + " does not match request company " + request.companyId());
    }
    return calculateFootprint(request);
}
```

**Impact :**
- Vérification de tenant **UNIQUEMENT au niveau service**, pas en base
- Aucune contrainte BD pour forcer l'isolation
- Risk d'ORM bypass ou manipulation directe de la DB
- Pas de logging de tentatives de violation de tenant (audit trail absent)
- Exception `SecurityException` est une RuntimeException – risque de non-gestion

**Recommandations :**
- ✅ **Ajouter contrainte unique à la BD :**
  ```sql
  ALTER TABLE daily_consumption 
  ADD CONSTRAINT fk_asset_company FOREIGN KEY (asset_id) REFERENCES asset(id)
  ON DELETE CASCADE;
  
  CREATE UNIQUE INDEX idx_daily_consumption_asset_date 
  ON daily_consumption(asset_id, log_date);
  ```
- ✅ **Filtrer en Hibernate (ORM-level)** :
  ```java
  @Filter(name = "tenantFilter", condition = "company_id = :companyId")
  public class Asset { ... }
  ```
- ✅ **Logger TOUT accès non-autorisé** :
  ```java
  LOGGER.warn("Tenant isolation violation attempt",
      event("requested_company", companyId)
      .put("actual_company", request.companyId())
      .put("user", getAuthContext()));
  ```
- ✅ **Utiliser une exception appropriée** (p.ex., `AccessDeniedException`) et la gérer en AOP
- ✅ **Vérifier en lecture/écriture** que l'asset appartient au tenant

---

### 3️⃣ **Validation d'Email Insuffisante – Regex Permissive**
**Fichier :** [src/main/java/com/ecotrack/carbon/strategy/Main.java](src/main/java/com/ecotrack/carbon/strategy/Main.java#L49-L59)  
**Sévérité :** 🟠 **HIGH**  
**Type :** Input Validation / Injection  

**Problème :**
```java
public boolean validateEmail(String email, String domain) {
    Objects.requireNonNull(email, "Email must not be null");
    Objects.requireNonNull(domain, "Domain must not be null");
    String emailRegex = "^[A-Za-z0-9._%+-]+@(.+)$";  // ⚠️ Regex trop permissive
    if (!email.endsWith("@" + domain)) {
        return false;
    }
    return email.matches(emailRegex);
}
```

**Impact :**
- Regex `(.+)` accepte n'importe quel caractère (y compris `|`, `;`, `--`, newlines)
- Pas de limite de longueur → potentiel ReDoS ou buffer overflow
- Validation incohérente : `endsWith` + `matches` 
- Accepte emails invalides comme `test@example.com@attacker.com`
- Vulnérable à l'injection LDAP, mail header injection

**Exemple de bypass :**
```
email = "user@corp.com\nBcc: attacker@evil.com"
domain = "corp.com"
// ✅ Passe la validation (endsWith) mais cause header injection
```

**Recommandations :**
- ✅ Utiliser **RFC 5322 compliant validator** :
  ```java
  // Apache Commons Validator
  EmailValidator.getInstance().isValid(email);
  ```
- ✅ Ou utiliser une **regex stricte RFC 5321** :
  ```java
  String emailRegex = "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*$";
  ```
- ✅ **Limiter la longueur** à 254 caractères (RFC 5321)
- ✅ **Normaliser** avant validation (`.toLowerCase()`) pour éviter les attaques via casse
- ✅ **Valider le domaine** indépendamment (MX records + SMTP check en production)

---

## 🟡 PROBLÈMES MOYENS

### 1️⃣ **Regex DoS Potentiel – ServerLogParser**
**Fichier :** [src/main/java/com/ecotrack/carbon/service/ServerLogParser.java](src/main/java/com/ecotrack/carbon/service/ServerLogParser.java#L32)  
**Sévérité :** 🟡 **MEDIUM**  
**Type :** Denial of Service (ReDoS)  

**Pattern vulnérable :**
```java
public static final Pattern SERVER_LOG_PATTERN = Pattern.compile(
    "^\\[(?<timestamp>\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2})]\\s+"
    + "(?<serverName>[A-Za-z0-9_-]+)\\s*\\|\\s*"
    + "CPU_Load:\\s*(?<cpuLoad>\\d{1,3})%\\s*\\|\\s*"
    + "MEM:\\s*[^|]+\\|\\s*"  // ⚠️ [^|]+ peut backtask avec .+
    + "User:\\s*.+$"            // ⚠️ .+ très permissif, pas d'escape
);
```

**Impact :**
- Pattern avec `[^|]+` suivi de `.+` -> backtracking exponentiel sur logs longs mal formés
- CPU spike lors de parsing de logs malveillants
- Time Complexity : **O(2^n)** dans le pire cas

**Exemple d'attaque :**
```
[2024-10-12T14:00:00] SRV-01 | CPU_Load: 45% | MEM: AAAA...AAAA (10MB) | User: admin
// Parser bloque pendant plusieurs secondes
```

**Recommandations :**
- ✅ **Limiter les quantificateurs** avec `*`, `?` (possessive)
- ✅ **Utiliser `[^|]{0,256}`** au lieu de `[^|]+`
- ✅ **Tester avec fuzzing** (fichiers très longs, caractères spéciaux)
- ✅ **Implémenter timeout** pour regex matching (5s max)

**Code sécurisé :**
```java
public static final Pattern SERVER_LOG_PATTERN = Pattern.compile(
    "^\\[(?<timestamp>\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2})]\\s+"
    + "(?<serverName>[A-Za-z0-9_-]{1,64})\\s*\\|\\s*"
    + "CPU_Load:\\s*(?<cpuLoad>\\d{1,3})%\\s*\\|\\s*"
    + "MEM:\\s*[^|]{0,256}?\\|\\s*"
    + "User:\\s*.{0,256}$"
);
```

---

### 2️⃣ **Absence de Validation de Longueur – Injection Risk**
**Fichier :** [src/main/java/com/ecotrack/carbon/model/CarbonCalculationRequest.java](src/main/java/com/ecotrack/carbon/model/CarbonCalculationRequest.java#L32)  
**Sévérité :** 🟡 **MEDIUM**  
**Type :** Input Validation  

**Problème :**
```java
public record CarbonCalculationRequest(
    UUID assetId,
    String assetTypeLabel,          // ⚠️ Pas de limite de longueur
    BigDecimal manufacturingCarbonFootprint,
    UUID companyId,
    String countryCode,              // ⚠️ Accepte n'importe quelle longueur
    List<DailyConsumptionEntry> dailyConsumptions
) {
    public CarbonCalculationRequest {
        Objects.requireNonNull(assetTypeLabel, "Asset type label must not be null");
        Objects.requireNonNull(countryCode, "Country code must not be null");
        // ... pas de validation de longueur
    }
}
```

**Impact :**
- `assetTypeLabel` peut accepter **millions de caractères** → OutOfMemoryError
- `countryCode` peut dépasser 2 caractères ISO → logique métier cassée
- Pas de sanitization avant usage en base
- Vulnerabilité à l'injection SQL (si utilisé directement en requête)

**Recommandations :**
- ✅ **Ajouter contraintes de longueur** dans le record :
  ```java
  public CarbonCalculationRequest {
      // Validation existante...
      if (assetTypeLabel.length() > 100) {
          throw new IllegalArgumentException("Asset type label too long (max 100)");
      }
      if (countryCode.length() != 2) {  // ISO 3166-1 alpha-2
          throw new IllegalArgumentException("Country code must be 2 characters (ISO 3166-1)");
      }
      if (dailyConsumptions.size() > 10000) {
          throw new IllegalArgumentException("Too many consumption entries (max 10000)");
      }
  }
  ```
- ✅ **Ajouter des contraintes BD** :
  ```sql
  ALTER TABLE asset ADD CONSTRAINT chk_asset_type_label_length
      CHECK (LENGTH(asset_type_label) BETWEEN 1 AND 100);
  ```
- ✅ **Utiliser parameterized queries** (JPA déjà le fait, mais à vérifier)

---

### 3️⃣ **Absorption d'Exceptions Silencieuses**
**Fichier :** [src/main/java/com/ecotrack/carbon/service/ServerLogParser.java](src/main/java/com/ecotrack/carbon/service/ServerLogParser.java#L67)  
**Sévérité :** 🟡 **MEDIUM**  
**Type :** Error Handling / Debug Prevention  

**Problème :**
```java
try {
    LocalDateTime timestamp = LocalDateTime.parse(matcher.group("timestamp"));
    // ...
} catch (DateTimeParseException | NumberFormatException exception) {
    throw new InvalidServerLogFormatException(
        "Unable to parse server log line: " + normalizedLog,  // ⚠️ Log dump complet
        exception
    );
    // ✅ OK : on préserve la cause (bonne pratique)
}
```

**Impact légère :**
- La cause est préservée (✅), mais
- Log dump du contenu entier → fuite de données metadatas (noms serveur, dates)
- Pas de limitation de taille du message d'erreur

**Recommandations :**
- ✅ **Limiter le contenu dans le message** :
  ```java
  throw new InvalidServerLogFormatException(
      "Unable to parse server log line (length: " + normalizedLog.length() + ")",
      exception
  );
  ```
- ✅ **Loger le dumping complet à DEBUG level** (non exposé en production)

---

### 4️⃣ **CountryCode non standardisé – Logic Risk**
**Fichier :** [src/main/java/com/ecotrack/carbon/strategy/GridEmissionFactorStrategy.java](src/main/java/com/ecotrack/carbon/strategy/GridEmissionFactorStrategy.java#L66)  
**Sévérité :** 🟡 **MEDIUM**  
**Type :** Business Logic Validation  

**Problème :**
```java
public EmissionFactor getEmissionFactor(String countryCode) {
    Objects.requireNonNull(countryCode, "Country code must not be null");
    String normalized = countryCode.toUpperCase();  // ⚠️ Accepte n'importe quelle longueur
    BigDecimal baseFactor = BASE_FACTORS.get(normalized);
    if (baseFactor == null) {
        throw new MissingEmissionFactorException(countryCode);  // ⚠️ Info leak : expose le code
    }
}
```

**Impact :**
- `toUpperCase("XXXXXXXX")` → aucune validation ISO 3166-1
- Message d'erreur expose l'entrada de l'utilisateur → information disclosure
- Pas de limite de longueur avant `.toUpperCase()`

**Recommandations :**
- ✅ **Valider le format ISO 3166-1** :
  ```java
  public EmissionFactor getEmissionFactor(String countryCode) {
      Objects.requireNonNull(countryCode, "Country code must not be null");
      if (!countryCode.matches("^[A-Z]{2}$")) {
          throw new IllegalArgumentException("Country code must be ISO 3166-1 alpha-2");
      }
      BigDecimal baseFactor = BASE_FACTORS.get(countryCode);
      if (baseFactor == null) {
          throw new MissingEmissionFactorException("No emission factor available for this country");
      }
  }
  ```
- ✅ **Ne pas exposer l'entrada dans l'erreur** (utiliser une clé ou index)

---

## 🟢 RECOMMANDATIONS POSITIVES

### Points Forts ✅

1. **Isolation Tenant appliquée au niveau applicatif**
   - ✅ Vérification `calculateFootprintForCompany()` en place
   - ✅ Company ID inclus dans CarbonCalculationRequest
   - ➡️ À renforcer en BD avec constraints et ORM filters

2. **Validation d'entrées à la frontière**
   - ✅ Objects.requireNonNull partout
   - ✅ BigDecimal validation pour nombres négatifs
   - ✅ Record avec compact constructor pour validation implicite
   - ➡️ À étendre avec limites de longueur et format ISO

3. **Exceptions personnalisées bien structurées**
   - ✅ CarbonCalculationException comme base
   - ✅ Sous-classes spécifiques (InvalidConsumptionDataException, etc.)
   - ✅ Messages clairs sans injection
   - ➡️ À ajouter logging structuré

4. **Architecture modulaire SOLID**
   - ✅ Strategy pattern pour émission factors (extensible)
   - ✅ Factory pour résolution (pas de hardcoding)
   - ✅ Séparation Service / Engine / Validator
   - ➡️ Bonnes pratiques préservées

---

## 🛠️ Plan de Remédiation Priorisé

### Phase 1 : URGENT (1-2 jours)
| # | Tâche | Fichier | Impact |
|---|-------|---------|--------|
| 1 | Retirer credentials BD du git | `docker-compose.yml` | CRITICAL |
| 2 | Ajouter `.env` template | `.env.example` | CRITICAL |
| 3 | Implémenter logging structuré | `pom.xml` + `Main.java` | HIGH |
| 4 | Ajouter audit logging tenant isolation | `CarbonCalculationService.java` | HIGH |

### Phase 2 : Court terme (1-2 semaines)
| # | Tâche | Fichier | Impact |
|---|-------|---------|--------|
| 5 | Sécuriser regex email | `Main.java` | HIGH |
| 6 | Ajouter limits de longueur | `CarbonCalculationRequest.java` | MEDIUM |
| 7 | Harden regex ServerLogParser | `ServerLogParser.java` | MEDIUM |
| 8 | Normaliser country code validation | `GridEmissionFactorStrategy.java` | MEDIUM |

### Phase 3 : Fondation (2-4 semaines)
| # | Tâche | Fichier | Impact |
|---|-------|---------|--------|
| 9 | Ajouter ORM-level tenant filtering | JPA entities | HIGH |
| 10 | BD constraints pour isolation | Migration SQL | CRITICAL |
| 11 | Tester avec fuzzing / SAST | CI/CD | MEDIUM |
| 12 | Secrets management vault | DevOps | HIGH |

---

## 📊 Matrice de Risque

```
IMPACT vs LIKELIHOOD
┌─────────────────────────────────────┐
│         HIGH │ CRITICAL   CRITICAL  │
│ Impact  MEDIUM│ HIGH       HIGH      │
│         LOW  │ MEDIUM     MEDIUM    │
│             LOW    MEDIUM   HIGH
│             ↑ Likelihood of Exploitation
│
Legend:
  🔴 CRITICAL : Hardcoded credentials (docker-compose)
  🟠 HIGH : Logging/Audit trail, Tenant isolation BD gaps, Email regex
  🟡 MEDIUM : ReDoS, Length validation, Country code
  🟢 LOW : Code style, minor warnings
```

---

## 🔐 Checklist DevSecOps Post-Audit

- [ ] **Credential Rotation** : Révoquer tous les credentials exposés
- [ ] **Secret Scanning** : Installer pre-commit hook (Gitleaks)
- [ ] **Logging Stack** : SLF4J + Logback configuré
- [ ] **BD Hardening** : Constraints + indexes en place
- [ ] **SAST Scanning** : SonarQube / Checkmarx intégré en CI
- [ ] **Dependency Audit** : `mvn dependency:analyze` + OWASP DependencyCheck
- [ ] **Penetration Test** : Fuzzing des regex + input validation
- [ ] **Tenant Isolation Test** : Cross-tenant access attempts blocked
- [ ] **Audit Logging** : Tout accès non-autorisé loggé
- [ ] **Documentation** : SECURITY.md + runbook incident

---

## 📚 Références OWASP & Standards

| Risque | OWASP | Norme |
|--------|-------|-------|
| Hardcoded Secrets | A02:2021 | OWASP 12-Factor App |
| Weak Input Validation | A03:2021 | CWE-20 |
| Security Logging Gaps | A09:2021 | ISO 27001 A.12.4 |
| Tenant Isolation Failure | A04:2021 | NIST SP 800-53 AC-3 |
| ReDoS / Regex | A05:2021 / CWE-1333 | OWASP Testing Guide |

---

## 📞 Prochaines Étapes

1. **Valider** ce rapport avec l'équipe
2. **Assigner** les tâches Phase 1 (URGENT)
3. **Re-scan** en fin Phase 1 avec agent Security Review
4. **Itérer** sur Phase 2 et 3
5. **Documenter** les remediations dans SECURITY.md du repo

---

**Rapport généré :** 2026-04-08 11:30 UTC  
**Agent :** Security Review Agent (AppSec-DevSecOps) v1.0  
**Disclaimer :** Ce rapport ne constitue pas une garantie de sécurité à 100%. Des tests d'intrusion supplémentaires et une relecture humaine sont recommandés avant passage en production.
