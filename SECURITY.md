# 🔐 SECURITY.md – EcoTrack

## Politique de Sécurité

Ce document décrit les pratiques de sécurité et le processus de gestion des vulnérabilités pour le projet **EcoTrack MVP**.

---

## 1. Responsabilités de Sécurité

### AppSec Team
- Effectuer des audits réguliers (bi-weekly)
- Valider les changements sensibles (auth, persistence, tenant isolation)
- Mettre en place les scanners SAST/DAST en CI/CD

### Development Team
- Respecter le checklist de sécurité avant commit
- Valider validation d'entrées et tenant isolation
- Loger tous les événements sensibles

### DevOps / Infrastructure
- Gérer les credentials via HashiCorp Vault / AWS Secrets Manager
- Implémenter audit logging centralisé (ELK / CloudWatch)
- Secrets rotation trimestriel minimum

---

## 2. Audit Sécurité Récent

**Date :** 2026-04-08  
**Rapport :** [security_audit_20260408.md](security_audit_20260408.md)

### Findings Actifs
| Sévérité | Count | Status |
|----------|-------|--------|
| 🔴 CRITICAL | 1 | 🚨 À fixer d'urgence |
| 🟠 HIGH | 3 | ⚠️ Planifié Phase 1 |
| 🟡 MEDIUM | 4 | 📋 Planifié Phase 2 |

---

## 3. Secrets Management

### ❌ INTERDIT
```yaml
# docker-compose.yml (❌ MAUVAIS)
POSTGRES_PASSWORD: ecotrack_dev
GITHUB_TOKEN: ghp_xxxxxxxxxxxxx
```

### ✅ CORRECT
```yaml
# docker-compose.yml
POSTGRES_PASSWORD: ${POSTGRES_PASSWORD}  # Obligatoire à l'exécution
```

```bash
# .env.example (à commiter)
POSTGRES_DB=ecotrack
POSTGRES_USER=ecotrack
POSTGRES_PASSWORD=<generate-strong-password>

# .env (à gitignore)
POSTGRES_PASSWORD=your_secure_password_here
VAULT_ADDR=https://vault.internal:8200
VAULT_TOKEN=s.xxxxxxxxxxxxx
```

### Outils Autorisés (Production)
- ✅ HashiCorp Vault
- ✅ AWS Secrets Manager
- ✅ Docker Secrets (Swarm Mode)
- ✅ Kubernetes Secrets + sealed-secrets
- ❌ Credentials en plaintext / Git
- ❌ Environment files commités

---

## 4. Input Validation Checklist

Avant chaque API/Service public:

- [ ] **Null checks** : `Objects.requireNonNull()`
- [ ] **Length limits** : `str.length() <= MAX`
- [ ] **Format validation** : Regex strict (RFC 5322, ISO codes)
- [ ] **Range checks** : Values dans limites métier (`0 <= value <= 100`)
- [ ] **List size limits** : `list.size() <= MAX_ENTRIES`
- [ ] **No blind exception catch** : Loger et re-throw approprié

**Exemple :**
```java
public void ingestConsumption(UUID companyId, UUID assetId, 
                              LocalDate logDate, BigDecimal energyKwh) {
    // Validation
    Objects.requireNonNull(companyId, "Company ID required");
    Objects.requireNonNull(assetId, "Asset ID required");
    Objects.requireNonNull(logDate, "Log date required");
    Objects.requireNonNull(energyKwh, "Energy kWh required");
    
    if (energyKwh.compareTo(BigDecimal.ZERO) < 0) {
        throw new IllegalArgumentException("Energy must be non-negative");
    }
    if (energyKwh.compareTo(new BigDecimal("100000")) > 0) {
        throw new IllegalArgumentException("Energy exceeds max threshold (100k kWh/day)");
    }
    
    // Tenant isolation check
    verifyTenantOwnsAsset(companyId, assetId);
    
    // Persist
    dailyConsumptionDAO.insert(assetId, logDate, energyKwh);
}
```

---

## 5. Tenant Isolation Requirements

### Multi-Tenancy Absolue
- Chaque `DailyConsumption` DOIT avoir un `Asset`
- Chaque `Asset` DOIT avoir un `Company` (FK obligatoire)
- Aucune lecture/écriture cross-tenant

### BD-Level Enforcement
```sql
-- Constraints (à implémenter)
ALTER TABLE asset 
ADD CONSTRAINT fk_asset_company_not_null FOREIGN KEY (company_id) 
REFERENCES company(id) ON DELETE CASCADE;

ALTER TABLE asset 
ADD CONSTRAINT chk_company_id_not_null CHECK (company_id IS NOT NULL);

-- Unique constraint pour prévenir doublons de consommation
CREATE UNIQUE INDEX idx_daily_consumption_unique 
ON daily_consumption(asset_id, log_date);
```

### Application-Level
```java
// Toujours filtrer par company_id
Query query = em.createQuery(
    "SELECT d FROM DailyConsumption d " +
    "WHERE d.asset.company.id = :companyId"
);

// Ou utiliser JPA @Filter
@Filter(name = "tenantFilter", condition = "company_id = :companyId")
public class Asset { ... }
```

### Audit Logging
```java
LOGGER.warn("Potential tenant isolation violation",
    event("action", "calculate_footprint")
    .put("requested_company", reqCompanyId)
    .put("asset_company", assetCompanyId)
    .put("user_id", getUserId())
    .put("timestamp", Instant.now())
);
```

---

## 6. Logging & Audit Trail

### Structured Logging (Obligatoire)
```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.logstash.logback.marker.Markers;

private static final Logger LOGGER = LoggerFactory.getLogger(MyService.class);

// ✅ BONNE
LOGGER.info("Consumption ingested successfully", 
    Markers.append("company_id", companyId)
           .and(Markers.append("asset_id", assetId))
           .and(Markers.append("energy_kwh", energyKwh))
);

// ❌ MAUVAISE
System.out.println("Ingested: " + companyId + " / " + assetId);
```

### Log Levels
- `ERROR` : Erreur applicative, validation fail, erreur BD
- `WARN` : Tentative accès non-autorisé, deprecated usage
- `INFO` : Opération réussie (login, calcul), start/stop services
- `DEBUG` : Détails internes (SQL, regex matches)
- `TRACE` : Éléments très verbeux (dumps, byte arrays)

### Sensitive Data Masking
```java
// ✅ CORRECT
LOGGER.info("User event", 
    event("email", maskEmail(user.getEmail()))
          .put("ip", maskIp(request.getRemoteAddr()))
);

private static String maskEmail(String email) {
    return email.replaceAll("(?<=.{2}).(?=.*@)", "*");  // us**@example.com
}

private static String maskIp(String ip) {
    return ip.replaceAll("(\\d+)\\.(\\d+)\\.\\d+\\.\\d+", "$1.$2.*.*");
}
```

---

## 7. Code Review Security Checklist

### Avant tout merge:
- [ ] ✅ Pas de credentials hardcodées
- [ ] ✅ Input validation en place (length, format, range)
- [ ] ✅ Tenant isolation vérifiée
- [ ] ✅ Exceptions loggées appropriées
- [ ] ✅ Pas de `System.out.println()` ou `printStackTrace()`
- [ ] ✅ String concatenation remplacée par logging structures
- [ ] ✅ Pas de regex sans timeout / ReDoS risk
- [ ] ✅ Pas de `catch Exception` sans re-throw
- [ ] ✅ SQL: Parameterized queries (Hibernat ORM)
- [ ] ✅ Imports: Pas de wildcard (*), pas de `java.lang.reflect`

**Template Code Review Comment:**
```
🔒 Security Note:
- [ ] Verify tenant isolation context
- [ ] Confirm input validation boundaries  
- [ ] Ensure no secrets committed
- [ ] Check logging for sensitive data leaks
- [ ] Validate error handling strategy
```

---

## 8. Dependency Management

### Maven Security Scanning
```bash
# Lancer avant chaque release
mvn dependency:analyze
mvn org.owasp:dependency-check-maven:check
```

### Dépendances Connues Sécurisées
```xml
<!-- ✅ java.time (built-in, pas de dépendance joda-time) -->
<!-- ✅ BigDecimal (built-in) -->
<!-- ✅ Hibernate 6.4+ (JPA standard, pas de legacy ORM) -->
<!-- ✅ PostgreSQL Driver 42.7.0+ (latest) -->
```

### Alertes CVE
- 🔴 CRITICAL CVE: Merge & deploy dans 24h
- 🟠 HIGH CVE: Merge dans 1 semaine
- 🟡 MEDIUM CVE: Merge dans 2 semaines

---

## 9. Testing Sécurité

### Unit Tests (Validation)
```java
@Test
void testEmailValidation_rejectInvalidDomain() {
    Main validator = new Main();
    assertFalse(validator.validateEmail("user@evil.com", "corp.com"));
}

@Test
void testEmailValidation_rejectLongEmail() {
    Main validator = new Main();
    String longEmail = "a".repeat(300) + "@corp.com";
    assertFalse(validator.validateEmail(longEmail, "corp.com"));
}

@Test
void testTenantIsolation_preventCrossTenantAccess() {
    UUID company1 = UUID.randomUUID();
    UUID company2 = UUID.randomUUID();
    
    CarbonCalculationRequest req = new CarbonCalculationRequest(
        assetId, label, footprint, company1, "FR", consumptions
    );
    
    assertThrows(SecurityException.class, () -> 
        service.calculateFootprintForCompany(company2, req)
    );
}
```

### Fuzzing (Input Validation)
- Générer inputs aléatoires (strings longs, caractères spéciaux)
- Vérifier qu'aucune exception non-gérée n'échappe
- Valider regex timeout (< 100ms pour 1KB input)

---

## 10. Incident Response

### Découverte Vulnérabilité
1. **Évaluer** sévérité & impact (CVSS 3.1)
2. **Créer** PR private / issue confidential
3. **Notifier** AppSec lead et @maintainers
4. **Fixer** en branche privée (pas sur main)
5. **Tester** exhaustivement
6. **Merger** et release patch (tagged CVE- si applicable)
7. **Documenter** dans changelog + SECURITY.md

### Exposure de Credentials
1. **IMMÉDIAT** : Révoquer credentials (password reset DB, token revoke)
2. **DANS 1h** : Force push (ou rebase + new commit) pour retirer secret
3. **NOTIFICATION** : Informer clients / infrastructure team
4. **AUDIT** : Checker logs pour accès non-autorisé
5. **ROOT CAUSE** : Implémenter secrets scanning pre-commit

---

## 11. Contact & Escalation

- **AppSec Lead** : @security-team (Slack #security-incidents)
- **Vulnerability Report** : security@ecotrack.dev (confidential)
- **CVSS 7.0+** : Escalation immédiate au CISO

---

## 12. Changelog

| Date | Event | Impact |
|------|-------|--------|
| 2026-04-08 | Audit initiel Security Review Agent | 8 findings (1 CRITICAL, 3 HIGH, 4 MEDIUM) |
| 2026-04-08 | Création SECURITY.md | Baseline policies en place |

---

**Last Updated:** 2026-04-08  
**Maintained By:** AppSec Team  
**Review Cycle:** Bi-weekly
