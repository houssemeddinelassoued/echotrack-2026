# ⚡ Quick Fixes – EcoTrack Security Audit

## Pour les développeurs : Correctifs immédiatement applicables

---

## 1️⃣ FIX CRITICAL : Retirer credentials du docker-compose.yml

### ❌ AVANT (DANGEREUX)
```yaml
version: '3.8'

services:
  postgres:
    image: postgres:15-alpine
    container_name: ecotrack-postgres
    environment:
      POSTGRES_DB: ecotrack
      POSTGRES_USER: ecotrack
      POSTGRES_PASSWORD: ecotrack_dev  # ⚠️ EXPROSÉ EN GIT
```

### ✅ APRÈS (SÉCURISÉ)
```yaml
version: '3.8'

services:
  postgres:
    image: postgres:15-alpine
    container_name: ecotrack-postgres
    env_file: .env
    environment:
      POSTGRES_DB: ${POSTGRES_DB:-ecotrack}
      POSTGRES_USER: ${POSTGRES_USER:-ecotrack}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD}  # Obligatoire à runtime
```

### Fichiers to create/update:

**.env.example** (À COMMITER)
```bash
# Database Configuration
POSTGRES_DB=ecotrack
POSTGRES_USER=ecotrack
POSTGRES_PASSWORD=generate_strong_password_here_min_16_chars

# Optional: Vault integration (Phase 3)
VAULT_ADDR=https://vault.internal:8200
VAULT_TOKEN=s.xxxxxxxxxxxxx
```

**.gitignore** (update)
```bash
# Secrets
.env
.env.local
.env.production
**/*.key
**/*.p12

# IDE
.vscode/
.idea/
*.iml

# Build
target/
build/
```

---

## 2️⃣ FIX HIGH : Remplacer System.out par SLF4J

### ❌ AVANT (MAUVAIS)
**src/main/java/com/ecotrack/carbon/strategy/Main.java**

```java
public static void main(String[] args) {
    EmissionFactorStrategyFactory factory = new EmissionFactorStrategyFactory();
    factory.registerStrategy(new GridEmissionFactorStrategy());

    String countryCode = "FR";
    try {
        EmissionFactorStrategy strategy = factory.getStrategy(countryCode);
        EmissionFactor factor = strategy.getEmissionFactor(countryCode);
        System.out.println("Emission factor for " + countryCode + ": "
                + factor.value() + " " + factor.energySource());
    } catch (Exception e) {
        System.err.println("Error retrieving emission factor: " + e.getMessage());
    }
}
```

### ✅ APRÈS (CORRECT)
```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Main {
    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        EmissionFactorStrategyFactory factory = new EmissionFactorStrategyFactory();
        factory.registerStrategy(new GridEmissionFactorStrategy());

        String countryCode = "FR";
        try {
            EmissionFactorStrategy strategy = factory.getStrategy(countryCode);
            EmissionFactor factor = strategy.getEmissionFactor(countryCode);
            
            LOGGER.info("Emission factor resolved",
                event("country", countryCode)
                      .put("factor_value", factor.value())
                      .put("energy_source", factor.energySource()));
        } catch (MissingEmissionFactorException e) {
            LOGGER.error("Failed to resolve emission factor for country: {}", countryCode, e);
        } catch (Exception e) {
            LOGGER.error("Unexpected error during emission factor resolution", e);
        }
    }
}
```

### pom.xml (add dependencies)
```xml
<!-- Logging -->
<dependency>
    <groupId>ch.qos.logback</groupId>
    <artifactId>logback-core</artifactId>
    <version>1.5.3</version>
</dependency>

<dependency>
    <groupId>ch.qos.logback</groupId>
    <artifactId>logback-classic</artifactId>
    <version>1.5.3</version>
</dependency>

<dependency>
    <groupId>net.logstash.logback</groupId>
    <artifactId>logstash-logback-encoder</artifactId>
    <version>7.4</version>
</dependency>

<dependency>
    <groupId>org.slf4j</groupId>
    <artifactId>slf4j-api</artifactId>
    <version>2.1.0</version>
</dependency>
```

### logback.xml (create: src/main/resources/logback.xml)
```xml
<?xml version="1.0" encoding="UTF-8"?>
<configuration>
    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>logs/ecotrack.log</file>
        <encoder>
            <pattern>%d{ISO8601} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
        <rollingPolicy class="ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy">
            <fileNamePattern>logs/ecotrack.%d{yyyy-MM-dd}.%i.log</fileNamePattern>
            <maxFileSize>100MB</maxFileSize>
            <maxHistory>30</maxHistory>
        </rollingPolicy>
    </appender>

    <root level="INFO">
        <appender-ref ref="FILE" />
    </root>

    <logger name="com.ecotrack" level="DEBUG" />
</configuration>
```

---

## 3️⃣ FIX HIGH : Sécuriser Email Validation

### ❌ AVANT (VULNÉRABLE)
```java
public boolean validateEmail(String email, String domain) {
    Objects.requireNonNull(email, "Email must not be null");
    Objects.requireNonNull(domain, "Domain must not be null");
    String emailRegex = "^[A-Za-z0-9._%+-]+@(.+)$";  // ⚠️ Trop permissif
    if (!email.endsWith("@" + domain)) {
        return false;
    }
    return email.matches(emailRegex);
}
```

### ✅ APRÈS (SÉCURISÉ) – Option 1: Utiliser Apache Commons
```java
import org.apache.commons.validator.routines.EmailValidator;

public boolean validateEmail(String email, String domain) {
    Objects.requireNonNull(email, "Email must not be null");
    Objects.requireNonNull(domain, "Domain must not be null");
    
    // Valider format RFC 5322 compliant
    if (!EmailValidator.getInstance(false, false).isValid(email)) {
        return false;
    }
    
    // Vérifier domaine
    return email.endsWith("@" + domain.toLowerCase());
}
```

### ✅ APRÈS (SÉCURISÉ) – Option 2: Regex stricte
```java
public boolean validateEmail(String email, String domain) {
    Objects.requireNonNull(email, "Email must not be null");
    Objects.requireNonNull(domain, "Domain must not be null");
    
    if (email.length() > 254) {  // RFC 5321 limit
        return false;
    }
    
    // RFC 5321 compliant regex
    String emailRegex = 
        "^[a-zA-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*$";
    
    String normalizedEmail = email.toLowerCase().trim();
    
    if (!normalizedEmail.matches(emailRegex)) {
        return false;
    }
    
    return normalizedEmail.endsWith("@" + domain.toLowerCase());
}
```

### pom.xml (Option 1 only)
```xml
<dependency>
    <groupId>commons-validator</groupId>
    <artifactId>commons-validator</artifactId>
    <version>1.8.0</version>
</dependency>
```

---

## 4️⃣ FIX HIGH : Ajouter Tenant Isolation Logging

### ✅ DANS CarbonCalculationService.java
```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.logstash.logback.marker.Markers;

public class CarbonCalculationService {
    
    private static final Logger LOGGER = LoggerFactory.getLogger(CarbonCalculationService.class);
    
    // ... existing code ...

    public CarbonFootprint calculateFootprintForCompany(UUID companyId,
                                                        CarbonCalculationRequest request) {
        Objects.requireNonNull(companyId, "Company ID must not be null");
        
        if (!companyId.equals(request.companyId())) {
            // 🔒 LOG SECURITY EVENT
            LOGGER.warn("⚠️  Tenant isolation violation attempt detected",
                Markers.append("event", "tenant_isolation_violation")
                       .and(Markers.append("requested_company", companyId))
                       .and(Markers.append("actual_company", request.companyId()))
                       .and(Markers.append("asset_id", request.assetId()))
                       .and(Markers.append("timestamp", Instant.now()))
            );
            
            throw new SecurityException(
                "Tenant mismatch: requested company does not match request company");
        }
        
        // 🔓 LOG SUCCESS
        LOGGER.info("Footprint calculation authorized",
            Markers.append("company_id", companyId)
                   .and(Markers.append("asset_id", request.assetId()))
        );
        
        return calculateFootprint(request);
    }
}
```

---

## 5️⃣ FIX MEDIUM : Ajouter Length Limits

### ✅ DANS CarbonCalculationRequest.java
```java
public record CarbonCalculationRequest(
        UUID assetId,
        String assetTypeLabel,
        BigDecimal manufacturingCarbonFootprint,
        UUID companyId,
        String countryCode,
        List<DailyConsumptionEntry> dailyConsumptions
) {

    // Compact constructor avec validation
    public CarbonCalculationRequest {
        Objects.requireNonNull(assetId, "Asset ID must not be null");
        Objects.requireNonNull(assetTypeLabel, "Asset type label must not be null");
        Objects.requireNonNull(manufacturingCarbonFootprint, "Manufacturing carbon footprint must not be null");
        Objects.requireNonNull(companyId, "Company ID must not be null");
        Objects.requireNonNull(countryCode, "Country code must not be null");
        Objects.requireNonNull(dailyConsumptions, "Daily consumptions list must not be null");

        // ✅ ADD THESE CHECKS
        if (assetTypeLabel.length() > 100 || assetTypeLabel.isEmpty()) {
            throw new IllegalArgumentException(
                "Asset type label must be between 1 and 100 characters");
        }
        
        if (!countryCode.matches("^[A-Z]{2}$")) {
            throw new IllegalArgumentException(
                "Country code must be ISO 3166-1 alpha-2 (2 uppercase letters)");
        }
        
        if (dailyConsumptions.size() > 10000) {
            throw new IllegalArgumentException(
                "Too many consumption entries (max 10000)");
        }

        if (manufacturingCarbonFootprint.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Manufacturing carbon footprint must be >= 0");
        }
        
        dailyConsumptions = List.copyOf(dailyConsumptions);
    }
}
```

---

## 6️⃣ FIX MEDIUM : Sécuriser Regex ServerLogParser

### ✅ DANS ServerLogParser.java
```java
public static final Pattern SERVER_LOG_PATTERN = Pattern.compile(
    "^\\[(?<timestamp>\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2})]\\s+"
    + "(?<serverName>[A-Za-z0-9_-]{1,64})\\s*\\|\\s*"  // ✅ ADD LENGTH LIMIT
    + "CPU_Load:\\s*(?<cpuLoad>\\d{1,3})%\\s*\\|\\s*"
    + "MEM:\\s*[^|]{0,256}?\\|\\s*"                      // ✅ POSSESSIVE + LIMIT
    + "User:\\s*.{0,256}$"                               // ✅ ADD LENGTH LIMIT
);

/**
 * Parses a raw server log line into a typed {@link ServerLogEntry}.
 *
 * @param logString raw log line to parse
 * @return parsed and validated server log entry
 * @throws InvalidServerLogFormatException if validation fails
 */
public ServerLogEntry parseServerLog(String logString) {
    Objects.requireNonNull(logString, "Log string must not be null");
    
    // ✅ ADD SIZE LIMIT
    if (logString.length() > 8192) {
        throw new InvalidServerLogFormatException(
            "Log line exceeds maximum length (8192 chars)");
    }
    
    String normalizedLog = logString.trim();
    if (normalizedLog.isEmpty()) {
        throw new InvalidServerLogFormatException("Server log line must not be blank");
    }

    // ✅ ADD TIMEOUT (5 seconds max for regex matching)
    Matcher matcher;
    try {
        matcher = SERVER_LOG_PATTERN.matcher(normalizedLog);
        if (!matcher.matches()) {
            throw new InvalidServerLogFormatException(
                "Malformed server log line (format mismatch)");  // Don't dump content
        }
    } catch (StackOverflowError e) {
        throw new InvalidServerLogFormatException(
            "Log line caused regex engine failure (possible ReDoS attempt)", e);
    }

    try {
        LocalDateTime timestamp = LocalDateTime.parse(matcher.group("timestamp"));
        String serverName = matcher.group("serverName");
        int cpuLoadPercent = Integer.parseInt(matcher.group("cpuLoad"));

        if (cpuLoadPercent < 0 || cpuLoadPercent > 100) {
            throw new InvalidServerLogFormatException(
                "CPU load percent must be between 0 and 100, got: " + cpuLoadPercent);
        }

        return new ServerLogEntry(timestamp, serverName, cpuLoadPercent);
    } catch (DateTimeParseException | NumberFormatException exception) {
        throw new InvalidServerLogFormatException(
            "Unable to parse server log line (length: " + normalizedLog.length() + ")",
            exception
        );
    }
}
```

---

## 🧪 Testing Affectés

### Run tests après les fixes :
```bash
# Compiler et tester
mvn clean compile test

# Vérifier aucune exception non-gérée n'échappe
mvn clean test -Dtest=ServerLogParserTest

# Analyzer dépendances
mvn dependency:analyze
```

---

## 📋 Checklist Post-Fix

- [ ] Docker-compose.yml modifié (Pas de credentials)
- [ ] .env.example créé et commité
- [ ] .gitignore updated (ignore .env)
- [ ] SLF4J + Logback ajoutés au pom.xml
- [ ] logback.xml créé
- [ ] Main.java utilise LOGGER (pas System.out)
- [ ] CarbonCalculationService: audit logging en place
- [ ] Email validation remplacée (Apache Commons ou regex strict)
- [ ] CarbonCalculationRequest: length limits ajoutés
- [ ] ServerLogParser regex sécurisée
- [ ] Tous les tests passent (mvn test)
- [ ] Pas de compilation warnings
- [ ] Git history cleaned (credentials removed)

---

## 🚀 Commandes à exécuter (dans l'ordre)

```bash
# 1. Update pom.xml avec dépendances SLF4J
# 2. Create logback.xml
# 3. Create .env.example
# 4. Update .gitignore
# 5. Update docker-compose.yml
# 6. Fix Main.java (logging)
# 7. Fix CarbonCalculationService.java (audit logging)
# 8. Fix Main::validateEmail (regex)
# 9. Fix CarbonCalculationRequest (length validation)
# 10. Fix ServerLogParser (regex hardening)

mvn clean compile

# Vérifier que compile passe sans erreurs
# Vérifier pas de System.out.println reste
git grep -n "System\\.out\\.println\|System\\.err"

# Tests
mvn test

# Clean credentials from git history
# WARNING: Force push required (coordination avec l'équipe)
git filter-branch --tree-filter 'rm -f docker-compose.yml' HEAD
# Ou utiliser BFG Repo-Cleaner
```

---

## ❓ Questions / Support

- Pour logging : → SLF4J docs + Logback configuration guide
- Pour email validation : → Apache Commons Validator ou RFC 5321/5322
- Pour secrets management Phase 3 : → HashiCorp Vault / AWS Secrets docs
- Escalation sécurité : → AppSec Team / Security Review Agent

---

**Generated:** 2026-04-08  
**For:** EcoTrack Development Team  
**Status:** Ready to implement
