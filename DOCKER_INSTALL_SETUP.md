# Guide d'Installation : Docker Desktop (Prérequis Phase 1)

**Statut :** Docker non trouvé sur le système  
**Date :** 2026-04-08  
**Objectif :** Installer Docker Desktop pour exécuter PostgreSQL localement

---

## 🚀 Installation sur Windows

### Option 1 : Docker Desktop (Recommandée)

1. **Télécharger Docker Desktop**
   - Accéder à https://www.docker.com/products/docker-desktop
   - Cliquer sur "Download for Windows"

2. **Installer**
   - Exécuter l'installer téléchargé
   - Suivre l'assistant (accepter les paramètres par défaut)
   - Redémarrer l'ordinateur si demandé

3. **Configurer WSL 2 (si demandé)**
   - Docker Desktop utilise WSL 2 (Windows Subsystem for Linux 2)
   - L'installer le proposera automatiquement
   - Redémarrer après installation

4. **Vérifier l'installation**
   ```powershell
   docker --version
   docker run hello-world
   ```

### Option 2 : Installation via Winget (Rapide)

```powershell
winget install Docker.DockerDesktop
```

Puis redémarrer PowerShell et vérifier :
```powershell
docker --version
```

---

## ⚠️ Configuration Requise

| Aspect | Exigence |
|--------|----------|
| OS | Windows 10/11 (Build 20H2+) |
| RAM | ≥ 4 GB (8 GB recommandé) |
| Disque | ≥ 10 GB libres |
| Hyper-V | Activé (généralement automatique) |
| WSL 2 | Requis |

---

## ✅ Après Installation

1. **Lancer Docker Desktop**
   - Chercher "Docker Desktop" dans le menu Démarrer
   - Cliquer pour lancer (⏳ patience, premier démarrage ~1 min)

2. **Vérifier le statut**
   ```powershell
   docker ps  # Liste les conteneurs
   ```

3. **Revenir à Phase 1 du SKILL**
   Une fois Docker opérationnel, exécuter :
   ```powershell
   cd q:\National Quantum\2-PROJETS\FORMATIONS\AI\Boostez_vos_perf_IA\EchoTrack2026
   docker compose up -d
   ```

---

## 🔧 Dépannage Courants

| Problème | Solution |
|----------|----------|
| "WSL 2 kernel update required" | Télécharger kernel WSL 2 https://aka.ms/wsl2kernel |
| Docker Desktop ne démarre pas | Redémarrer l'ordinateur, puis relancer Docker |
| DNS résolution failed | Vérifier paramètres réseau Docker Desktop > Settings > Resources > Network |
| Port 5432 occupé | `netstat -ano \| findstr :5432` et fermer le service concurrent |

---

## 📖 Ressources

- [Docker Desktop Installation Guide](https://docs.docker.com/desktop/install/windows-install/)
- [WSL 2 Setup](https://learn.microsoft.com/en-us/windows/wsl/install)

---

**Une fois Docker installé et opérationnel, relancez :**
```bash
# Phase 1 : Démarrer PostgreSQL
docker compose up -d

# Vérifier
docker compose logs postgres
docker compose exec postgres psql -U ecotrack -d ecotrack -c "SELECT version();"
```

---

**Auteur :** GitHub Copilot | EchoTrack Team  
**Date :** 2026-04-08
