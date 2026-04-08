# EcoTrack 🌱

> **Pilotez l'empreinte carbone de votre entreprise avec précision.**

[![Java 21](https://img.shields.io/badge/Java-21-ED8936?logo=java&logoColor=white)](https://openjdk.java.net/)
[![Maven](https://img.shields.io/badge/Build-Maven-C71A36?logo=apache-maven&logoColor=white)](https://maven.apache.org/)
[![Docker](https://img.shields.io/badge/Docker-20.10+-2496ED?logo=docker&logoColor=white)](https://www.docker.com/)
[![License](https://img.shields.io/badge/License-MIT-green)](LICENSE)
[![Status](https://img.shields.io/badge/Status-Active%20Development-blue)](https://github.com)

---

## 🚀 Pitch

EcoTrack est une plateforme multi-tenant de gestion de la consommation énergétique et du suivi de l'empreinte carbone. Elle permet aux entreprises de monitorer leurs équipements, d'enregistrer leur consommation journalière et de calculer automatiquement leurs émissions de CO₂ pour piloter leur stratégie de développement durable.

---

## 🛠 Stack Technique

| Composant | Technologie |
|-----------|------------|
| **Langage** | Java 21 LTS |
| **Build** | Maven 3.9+ |
| **Architecture** | Modulaire (Domain-Driven Design, SOLID) |
| **Persistence** | PostgreSQL / H2 (dev) |
| **Conteneurisation** | Docker & Docker Compose |
| **Tests** | JUnit 5, Mockito |
| **Logging** | Logback |

---

## ⚙️ Installation en Local

### Prérequis

- **Java 21** : [Télécharger OpenJDK 21](https://adoptium.net/)
- **Maven 3.9+** : [Télécharger Maven](https://maven.apache.org/download.cgi)
- **PostgreSQL 13+** (optionnel : H2 inclus pour le développement)

### Installation des Dépendances

```bash
# Cloner le repository
git clone https://github.com/your-org/ecotrack.git
cd ecotrack

# Installer les dépendances Maven
mvn clean install

# Ou, en sautant les tests pour un setup plus rapide
mvn clean install -DskipTests
```

### Lancer le Projet en Local

```bash
# Démarrer l'application
mvn spring-boot:run

# Ou compiler et exécuter le JAR
mvn clean package
java -jar target/ecotrack-app.jar
```

L'application est accessible sur `http://localhost:8080`.

### Configuration Locale

Créer un fichier `application-dev.properties` dans `src/main/resources/` :

```properties
# Base de données
spring.datasource.url=jdbc:h2:mem:ecotrack_db
spring.datasource.driver-class-name=org.h2.Driver
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect

# Logs
logging.level.com.ecotrack=DEBUG

# Serveur
server.port=8080
```

---

## 🐳 Lancement via Docker

### Démarrer avec Docker Compose

```bash
# Construire et lancer les conteneurs
docker-compose up -d

# Arrêter les conteneurs
docker-compose down

# Voir les logs
docker-compose logs -f app
```

### Construire l'Image Docker Manuellement

```bash
# Construire l'image
docker build -t ecotrack:latest .

# Lancer le conteneur
docker run -dp 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/ecotrack \
  -e SPRING_DATASOURCE_USERNAME=ecotrack \
  -e SPRING_DATASOURCE_PASSWORD=your_password \
  --name ecotrack-app \
  ecotrack:latest
```

### Variables d'Environnement

| Variable | Développement | Production |
|----------|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:h2:mem:ecotrack_db` | `jdbc:postgresql://host/db` |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | `create-drop` | `validate` |
| `LOGGING_LEVEL_COM_ECOTRACK` | `DEBUG` | `INFO` |

---

## 🧪 Lancement des Tests

### Exécuter Tous les Tests

```bash
# Tests unitaires et d'intégration
mvn test

# Avec rapport de couverture (JaCoCo)
mvn clean test jacoco:report
```

### Exécuter des Tests Spécifiques

```bash
# Une classe de test
mvn test -Dtest=CarbonCalculationServiceTest

# Tous les tests d'un module
mvn test -pl carbon-engine
```

### Rapports de Tests

Les rapports sont générés dans `target/surefire-reports/` et `target/site/jacoco/`.

Accédez au rapport HTML de couverture :
```bash
open target/site/jacoco/index.html  # macOS
xdg-open target/site/jacoco/index.html  # Linux
start target\site\jacoco\index.html  # Windows
```

---

## 🤝 Guidelines de Contribution

### Avant de Commencer

1. **Fork** le projet sur GitHub
2. **Cloner** votre fork : `git clone https://github.com/your-username/ecotrack.git`
3. **Créer une branche** : `git checkout -b feature/ma-feature`

### Code Style & Standards

- ✅ **Langage** : Java 21, conventions Java officielles
- ✅ **Architecture** : Respecter la structure modulaire (domaine, application, infrastructure, API)
- ✅ **Nommage** : Noms explicites en **anglais**, PascalCase pour les classes, camelCase pour les variables
- ✅ **Javadoc** : Obligatoire pour chaque classe publique et méthode publique
- ✅ **SOLID** : Privilégier la composition à l'héritage, respecter la responsabilité unique

### Bonnes Pratiques

```java
/**
 * Calcule l'empreinte carbone pour un équipement donné.
 * 
 * @param consumptionKwh la consommation en kilowatt-heure
 * @param emissionFactor le facteur d'émission en kgCO2e/kWh
 * @return l'empreinte carbone en kgCO2e
 */
public CarbonFootprint calculateCarbon(double consumptionKwh, double emissionFactor) {
    // Implémentation...
}
```

### Gestion des Erreurs

- Utiliser des **exceptions personnalisées** pour les erreurs métier
- Valider les entrées aux frontières de l'API
- Retourner des messages d'erreur clairs

### Processus de Commit

```bash
# Vérifier le code avant de commiter
mvn clean test

# Commiter avec un message clair (convention Conventional Commits)
git commit -m "feat: add carbon calculation for equipment"
# ou
git commit -m "fix: resolve tenant isolation issue"

# Pousser votre branche
git push origin feature/ma-feature
```

### Créer une Pull Request

1. Ouvrir une PR sur le repository principal
2. Décrire les changements et le contexte
3. S'assurer que **tous les tests passent**
4. Attendre la revue d'un mainteneur
5. Adresser les retours éventuels

### Tests Obligatoires

```bash
# Avant de soumettre une PR
mvn clean test jacoco:report
mvn spotbugs:spotbugs  # Détection de bugs
mvn pmd:pmd            # Analyse de code
```

### Isolation Tenant (Règle Critique)

- Toute entité métier **doit** être rattachée à une et une seule `Company`
- Valider l'appartenance au tenant à chaque opération (lecture, écriture, calcul, agrégation)
- Ne jamais exposer les données d'une entreprise à une autre

---

## 📖 Documentation Additionnelle

- **[Architecture & Design](./docs/ARCHITECTURE.md)** – Structure modulaire et patterns utilisés
- **[Règles Métier](./context.md)** – Périmètre du MVP et comportements attendus
- **[Plan de Phasing](./Plan.md)** – Roadmap et jalons du projet
- **[Guide Sécurité](./SECURITY.md)** – Recommandations et audit de sécurité

---

## 🚨 Signaler un Bug ou une Faille de Sécurité

### Bugs Classiques

Ouvrir une [issue GitHub](https://github.com/your-org/ecotrack/issues) avec :
- Titre clair et descriptif
- Reproduction minimale
- Logs pertinents
- Environnement (Java version, OS, etc.)

### Vulnérabilités de Sécurité ⚠️

**Ne pas ouvrir une issue publique.** Nous prier de contacter : `security@ecotrack.dev`

---

## 📋 Checklist pour Démarrer

- [ ] Java 21 installé : `java -version`
- [ ] Maven 3.9+ installé : `mvn -version`
- [ ] Dépendances installées : `mvn clean install`
- [ ] Tests en vert : `mvn test`
- [ ] Application démarre : `mvn spring-boot:run`
- [ ] Docker démarré : `docker-compose up -d`

---

## 📞 Support & Contact

**Questions ?** Ouvrez une discussion sur [GitHub Discussions](https://github.com/your-org/ecotrack/discussions) ou contactez l'équipe.

---

<div align="center">

**Made with ❤️ by the EcoTrack Team**

⭐ Si ce projet vous plaît, n'hésitez pas à laisser une star !

</div>
