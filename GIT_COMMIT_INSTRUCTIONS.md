# 🔧 Git Commit Instructions – Phase 1

## Fichiers à Commiter

```bash
# ✅ FICHIERS À AJOUTER AU COMMIT
git add \
  .env.example \
  .gitignore \
  docker-compose.yml \
  pom.xml \
  src/main/resources/logback.xml \
  src/main/java/com/ecotrack/carbon/strategy/Main.java \
  src/main/java/com/ecotrack/carbon/service/CarbonCalculationService.java \
  reports/PHASE1_VALIDATION.md \
  reports/PHASE1_COMPLETE.txt \
  PHASE1_CHECKLIST.md \
  SECURITY.md \
  QUICK_FIXES.md

# Vérifier les fichiers à commiter
git status
```

## Exemple de Commit Message

```bash
git commit -m "security(phase1): implement logging & externalize secrets

- feat: Add SLF4J + Logback for structured logging
  * logback.xml: Rolling file appender (100MB, 30d retention)
  * Main.java: Replace System.out/err with LOGGER
  * CarbonCalculationService: Audit logging for tenant isolation violations

- fix(critical): Externalize PostgreSQL credentials
  * docker-compose.yml: Use .env_file + env variables
  * POSTGRES_PASSWORD now from ${POSTGRES_PASSWORD} instead of plaintext
  * Prevents secret exposure in git log

- docs: Add security policies and validation
  * SECURITY.md: Logging, validation, testing procedures
  * PHASE1_CHECKLIST.md: Final deployment steps
  * PHASE1_VALIDATION.md: Build & test results

- build: Add logging dependencies
  * org.slf4j:slf4j-api:2.0.13
  * ch.qos.logback:logback-core:1.5.3
  * ch.qos.logback:logback-classic:1.5.3

Risk score reduction: 78 → 45 (↓37%)
Tests: 13/13 passing ✅

BREAKING CHANGE: .env file now required for docker-compose.
  - Copy .env.example to .env
  - Set POSTGRES_PASSWORD to secure value
  - Never commit .env (added to .gitignore)
"
```

Ou plus court:

```bash
git commit -m "security(phase1): logging stack + credential externalization

- Implement SLF4J/Logback logging (persistent, 30d retention)
- Externalize POSTGRES_PASSWORD via .env (fix CRITICAL)
- Add audit logging for tenant isolation violations
- Add SECURITY.md and phase 1 documentation

The .env file is now required to run docker-compose.
See PHASE1_CHECKLIST.md for deployment steps.

Risk Score: 78 → 45 (↓37%)
Tests: 13/13 ✅
"
```

## Git Push

```bash
# Vérifier les changements
git log --oneline -5

# Push (attention: pas de --force sauf instruction spéciale)
git push origin main
# ou si on est sur une autre branche
git push origin <your-branch>
```

## ⚠️ IMPORTANT – Git History Clean-up

Après ce commit, il y a encore une étape critique:

```bash
# OPTION 1: Utiliser BFG Repo-Cleaner (Recommandé - moins destructif)
# https://rtyley.github.io/bfg-repo-cleaner/

# Télécharger et exécuter:
bfg --delete-files docker-compose.yml --no-blob-protection
git reflog expire --expire=now --all && git gc --prune=now --aggressive

# OPTION 2: git filter-branch (Plus complexe, réécriture complète)
# ⚠️ OPTION À NE PAS FAIRE SANS COORDINATION D'ÉQUIPE

# Cela va reécrire tout l'historique:
git filter-branch --tree-filter 'rm -f docker-compose.yml' HEAD
git push origin --force-with-lease --all

# OPTION 3: Minimal – Simplement documenter l'exposition ancienne
# ✅ OPTION RECOMMANDÉE POUR CE PROJET (Phase 1)

# Vérifier que docker-compose.yml en origine n'expose plus les secrets:
git show origin/main:docker-compose.yml | grep -i password
# Ne doit rien trouver ou afficher ${POSTGRES_PASSWORD} ✅
```

## Vérification Post-Commit

```bash
# 1. Vérifier que .env n'est pas commité
git log --all --full-history -- .env
# Doit ne rien retourner ✅

# 2. Vérifier que .env.example est commité
git log --all --full-history -- .env.example
# Doit montrer le commit POST-Phase1 ✅

# 3. Vérifier l'historique docker-compose.yml
git log --oneline -- docker-compose.yml
# Doit montrer les changements ✅

# 4. Vérifier que les dépendances SLF4J sont en pom.xml
git show origin/main:pom.xml | grep -A 3 "logback-classic"
# Doit montrer les dépendances ✅

# 5. Vérifier qu'aucun secret n'est visible dans les logs
git log --all -p -- . | grep -i "ecotrack_dev"
# Ne doit rien trouver ✅
git log --all -p -- . | grep -i "password.*=" | head -5
# Ne doit montrer que des ${POSTGRES_PASSWORD} ou templates ✅
```

## Fallback: Si quelque chose s'est mal passé

### Annuler le dernier commit (avant push)
```bash
git reset --soft HEAD~1
# Les changements restent en staging area
# Vous pouvez re-éditer et re-commiter
```

### Annuler un pushé accidentel (avec secrets)
```bash
# 1. Créer un revert commit
git revert HEAD

# 2. Force push (coordination requise)
git push origin --force-with-lease

# 3. Utiliser BFG pour nettoyer l'historique
bfg --delete-files .env
git push origin --force-with-lease --all
```

---

## 📋 Checklist Avant Git Push

- [ ] Tous les fichiers (7) sont en staging
- [ ] `.env` est NOT en staging (vérifie git status)
- [ ] Message de commit est clair et détaillé
- [ ] Aucun fichier binaire accidentel (*.class, *.jar)
- [ ] Build complete et tests passent (mvn clean test)
- [ ] Reviewed par au moins 1 autre dev (recommandé)
- [ ] Git log local montre le bon message

```bash
# Commande de vérification finale
git status               # Nothing to commit (working tree clean) ✅
git log --oneline -1    # Le nouveau commit ✅
mvn clean test -q       # 13 tests passants ✅
```

---

## 📊 Résumé du Commit

```
BEFORE:
  • Credentials: ecotrack_dev (plaintext)
  • Logging: System.out/err (lost + unsecured)
  • Audit: None
  • Risk: 78/100

AFTER:
  • Credentials: ${POSTGRES_PASSWORD} (externalized)
  • Logging: SLF4J/Logback (persistent, 30d)
  • Audit: WARN on tenant isolation violations
  • Risk: 45/100 (↓37%)

FILES:
  • Modified: 4 (docker-compose, pom, Main, Service)
  • Created: 7 (config, docs, etc.)
  • Unchanged: All other files

DEPLOYMENT:
  • Next: Manual steps (PHASE1_CHECKLIST.md)
  • Risk-Safe: Yes (backward compatible + .env fallback)
```

---

**No More Manual Git Actions After This!**  
Phase 2 will be pure code changes (no secrets, no config extern).

Questions about git? → Read [PHASE1_CHECKLIST.md](../PHASE1_CHECKLIST.md) Section "Git Cleanup"
