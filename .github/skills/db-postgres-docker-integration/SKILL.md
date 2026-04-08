---
name : db-postgres-docker-integration
description : Skill d'implémentation de de PostgresSQL via Docker Compose 
---


# SKILL : Intégration d'une Base de Données (Docker Compose + PostgreSQL)

**Version:** 1.0  
**Audience:** Développeurs Java connaissant Maven et Docker  
**Contexte:** Intégration locale de PostgreSQL pour développement EcoTrack MVP  
**Durée estimée:** 20-30 minutes  

---

## 🎯 Objectif

Intégrer rapidement PostgreSQL en environnement local via Docker Compose, configurer les dépendances Maven, mettre en place les entités JPA (Company, Employee, AssetType, Asset, DailyConsumption) et valider la connectivité.

---

## ✅ Checklist Rapide

### Phase 1 : Infrastructure Docker (5 min)

- [ ] **Créer `docker-compose.yml`** à la racine du projet
  - PostgreSQL 15 en service principal
  - Port `5432` vers `5432` (défaut)
  - Variables d'env : `POSTGRES_DB=ecotrack`, `POSTGRES_USER=ecotrack`, `POSTGRES_PASSWORD=ecotrack_dev`
  - Volume persistant `postgres_data:/var/lib/postgresql/data`
  - Health check basique

- [ ] **Lancer les conteneurs**
  ```bash
  docker-compose up -d
  ```

- [ ] **Vérifier que PostgreSQL est opérationnel**
  ```bash
  docker-compose logs postgres
  docker-compose exec postgres psql -U ecotrack -d ecotrack -c "SELECT version();"
  ```

---

### Phase 2 : Dépendances Maven (3 min)

- [ ] **Ajouter à `pom.xml`** (si absent) :
  - `spring-boot-starter-data-jpa` (ou Jakarta Persistence si projet non-Spring)
  - `postgresql` driver (version 42.7.0 ou compatible Java 21)
  - `spring-boot-starter-web` (si REST API requise)
  - `jakarta.persistence:jakarta.persistence-api` (Jakarta EE)

- [ ] **Rafraîchir Maven**
  ```bash
  mvn clean install
  ```

---

### Phase 3 : Configuration Application (3 min)

- [ ] **Créer ou mettre à jour `application.properties`** (chemin : `src/main/resources/`)
  ```properties
  spring.datasource.url=jdbc:postgresql://localhost:5432/ecotrack
  spring.datasource.username=ecotrack
  spring.datasource.password=ecotrack_dev
  spring.datasource.driver-class-name=org.postgresql.Driver
  
  spring.jpa.hibernate.ddl-auto=create-drop
  spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
  spring.jpa.properties.hibernate.jdbc.batch_size=20
  
  logging.level.org.hibernate.SQL=DEBUG
  logging.level.org.hibernate.type.descriptor.sql.BasicBinder=TRACE
  ```
  > ⚠️ **Note :** `ddl-auto=create-drop` convient au dev local. Ajuster pour prod.

---

### Phase 4 : Entités JPA (10 min)

- [ ] **Créer classe `Company`** (package `com.ecotrack.domain`)
  - `@Entity`, `@Table`, UUID `id` (PK)
  - Champs : `name`, `industry_sector`, `subscription_tier`, `created_at`
  - Contrainte unique sur `name` (unique par tenant)
  - Relation `@OneToMany` vers Employee, Asset

- [ ] **Créer classe `Employee`** 
  - `@Entity`, UUID `id` (PK), UUID `company_id` (FK)
  - Champs : `email`, `first_name`, `last_name`, `department`
  - `@ManyToOne(fetch = FetchType.LAZY)` vers Company
  - Index sur `(company_id, email)` pour isolation tenant

- [ ] **Créer classe `AssetType`**
  - `@Entity`, UUID `id`, UUID `company_id` (FK)
  - Champs : `name`, `manufacturing_carbon_footprint_kgco2e`, `description`
  - Relation `@OneToMany` vers Asset

- [ ] **Créer classe `Asset`**
  - `@Entity`, UUID `id`, UUID `company_id` (FK), UUID `asset_type_id` (FK), UUID `employee_id` (FK nullable)
  - Champs : `serial_number`, `acquisition_date`, `status`, `assigned_at`
  - Relations : `@ManyToOne` vers Company, AssetType, Employee

- [ ] **Créer classe `DailyConsumption`**
  - `@Entity`, UUID `id`, UUID `asset_id` (FK)
  - Champs : `consumption_date`, `consumption_kwh`, `created_at`
  - **Constraint UNIQUE** sur `(asset_id, consumption_date)` (pas de doublons par jour)
  - Index sur `(asset_id, consumption_date)`

---

### Phase 5 : Validation (4 min)

- [ ] **Créer test d'intégration basique**
  ```java
  @SpringBootTest
  @TestcontainersTest // ou @DataJpaTest
  class CompanyRepositoryIT {
      @Autowired private CompanyRepository companyRepository;
      
      @Test void testSaveAndFindCompany() {
          Company company = new Company("TechCorp", "IT");
          companyRepository.save(company);
          
          assertThat(companyRepository.findAll()).hasSize(1);
      }
  }
  ```

- [ ] **Compiler et exécuter les tests**
  ```bash
  mvn clean test
  ```

- [ ] **Vérifier la structure du schéma via psql**
  ```bash
  docker-compose exec postgres psql -U ecotrack -d ecotrack -c "\dt"
  ```

- [ ] **Consulter les logs Hibernate** pour confirmer la création des tables

---

### Phase 6 : Dépannage (Optionnel)

| Symptôme | Cause possible | Solution |
|----------|----------------|----------|
| `Connection refused` | PostgreSQL pas démarré | `docker-compose up -d` et attendre 10s |
| `FATAL: password authentication failed` | Credentials incorrects | Vérifier `.env` ou `docker-compose.yml` |
| `Table "..." does not exist` | `ddl-auto` mal configuré | Vérifier `spring.jpa.hibernate.ddl-auto` |
| Tests échouent sur `Class not found` | Dépendances manquantes | `mvn clean install -U` |
| Conflit de port 5432 | Autre PostgreSQL actif | `netstat -ano \| findstr :5432` (Windows) et arrêter le service |

---

## 📋 Résultat Attendu

À la fin de ce skill :

✅ Docker Compose lève PostgreSQL en local  
✅ Dépendances Maven résolues (JPA, PostgreSQL driver)  
✅ Configuration application.properties en place  
✅ 5 entités JPA créées avec isolation tenant intégrée  
✅ Tests de validation passent  
✅ Schéma visible dans PostgreSQL  

---

## 🔧 Principes Appliqués

- **Isolation Tenant** : Chaque entité porte `company_id`, index `(company_id, ...)` systématique
- **Unicité Métier** : Constraints UNIQUE sur `(asset_id, consumption_date)` pour éviter les doublons
- **Architecture Propre** : Entités JPA en package `domain`, séparation nette domaine/infra
- **SOLID** : Une classe = une responsabilité, pas de logique métier dans les entités
- **Déterminisme** : Hydratation via `ddl-auto` reproductible en local

---

## 💡 Cas d'Usage Recommandé

**Utiliser ce skill quand :**
- Mise en place initiale d'une base PostgreSQL locale
- Integration d'une nouvelle entité métier (ajouter les steps Phase 4)
- Onboarding d'un nouveau développeur
- Basculer de H2 en mémoire vers PostgreSQL persistant

**Ne pas utiliser pour :**
- Configuration de production (demander un skill distinct)
- Données sensibles en clair (utiliser un `.env` chiffré)
- Schémas complexes avec procédures stockées (skill avancé)

---

## 🚀 Évolutions Futures

- [ ] Health check plus robuste avec Testcontainers
- [ ] Support de migrations Flyway/Liquibase
- [ ] pgAdmin pour inspection visuelle en local
- [ ] Script SQL de seed pour données de test
- [ ] Profil Maven pour env (dev/test/prod)

---

## 📖 Références

- [PostgreSQL Docker Official](https://hub.docker.com/_/postgres)
- [Spring Data JPA Guide](https://spring.io/guides/gs/accessing-data-jpa/)
- [Jakarta Persistence Spec](https://projects.eclipse.org/projects/ee4j.persistence)
- [EcoTrack Context](../context.md) – Modèle métier complet

---

**Auteur :** GitHub Copilot | EchoTrack Team  
**Date de création :** 2026-04-08
