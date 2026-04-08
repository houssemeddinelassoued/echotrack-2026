---
name : git-managment-skill
description : "Comprehensive skill for managing Git operations, branch workflows, and conflict resolution in the EcoTrack project."
---


# 🔄 Git/GitHub Synchronization & Management Skill – EcoTrack

**Workspace-scoped skill** for EcoTrack project (https://github.com/houssemeddinelassoued/echotrack-2026.git)  
**Type:** Quick checklist workflow covering daily operations, complete workflows, and conflict resolution.

---

## 📋 Quick Checklist – Daily Operations

### ✅ Pull Latest Changes
```bash
git fetch origin
git status  # Check current branch & unpushed commits
git pull origin main  # or your current branch
```

### ✅ Create Feature Branch
```bash
git checkout -b feature/<scope>/<description>
# Example: git checkout -b feature/carbon/implement-grid-emission-factor
```

**Naming convention:**
- `feature/<scope>/<description>` - New features
- `fix/<scope>/<description>` - Bug fixes  
- `refactor/<scope>/<description>` - Code refactoring
- `security/<scope>/<description>` - Security improvements

### ✅ Commit Changes
1. **Verify files to commit:**
   ```bash
   git status
   git diff  # Review changes before staging
   ```

2. **Stage files (be selective):**
   ```bash
   git add src/main/java/...  # Add specific files
   git status  # Verify staging
   ```

3. **Commit with conventional message:**
   ```bash
   git commit -m "scope(phase): brief action summary
   
   - Detailed point 1
   - Detailed point 2"
   ```

**Commit format:** `<type>(scope): description`
- `feat:` New feature
- `fix:` Bug fix
- `security:` Security improvement
- `refactor:` Code refactoring
- `test:` Test additions/modifications
- `docs:` Documentation changes
- `build:` Build system changes

**Scopes:** `carbon`, `security`, `api`, `persistence`, `core`, `phase1`, etc.

### ✅ Push Changes
```bash
git push origin <branch-name>
git push --set-upstream origin <branch-name>  # First push of new branch
```

**Guidelines:**
- Never force-push unless explicitly authorized
- Use `--force-with-lease` if absolutely necessary (safer alternative)

### ✅ Verify After Push
```bash
git log --oneline -5  # Check local commit history
git branch -vv       # Verify branch tracking
```

---

## 🔀 Complete Workflow – From Development to Merge

### Phase 1: Feature Development
1. Pull latest: `git pull origin main`
2. Create branch: `git checkout -b feature/<scope>/<description>`
3. Make changes and commit regularly (after each logical unit of work)
4. Push to remote: `git push --set-upstream origin <branch>`

### Phase 2: Pre-Push Validation
**Before each commit, verify:**
- ✅ `.env` is in `.gitignore` (NEVER commit credentials)
- ✅ `.env.example` shows all required variables
- ✅ No secrets in logs, comments, or code
- ✅ No unwanted files (check `git status`)

**Check for secrets historically:**
```bash
git log --all -p -- . | grep -i "password.*=" | head -5
```

### Phase 3: Create Pull Request (GitHub)
1. Push your branch
2. Go to: https://github.com/houssemeddinelassoued/echotrack-2026
3. Create a PR with:
   - **Title:** Follows commit convention: `scope(phase): description`
   - **Description:** Explain what changed and why
   - **Link issues:** Mention related issues
4. Request reviewers from team

### Phase 4: Code Review & Merge
- Address reviewer feedback in new commits
- Do NOT squash unless explicitly requested
- Once approved, merge (prefer "Squash and merge" for cleaner history)

---

## 🚨 Conflict Resolution

### Detect Conflicts
```bash
git status  # Shows conflicted files
git diff    # Shows conflict markers
```

### Resolve Manually
1. **Open conflicted file** and find markers:
   ```
   <<<<<<< HEAD
      your changes
   =======
      incoming changes
   >>>>>>>
   ```

2. **Choose resolution:**
   - Edit to keep both, keep HEAD, or keep incoming
   - Remove conflict markers

3. **Mark as resolved and commit:**
   ```bash
   git add <resolved-file>
   git commit -m "merge: resolve conflicts in <file>"
   git push origin <branch>
   ```

### Abort if Needed
```bash
git merge --abort
# or if in rebase:
git rebase --abort
```

---

## 🔄 Synchronization Patterns

### Pattern 1: Update Feature Branch from Main
```bash
git fetch origin
git rebase origin/main
# or (safer, creates merge commit):
git merge origin/main
```

### Pattern 2: Squash Commits Before Merge
```bash
git rebase -i HEAD~<number-of-commits>
# Mark commits as 'squash' (s), save & exit
# Edit final commit message
```

### Pattern 3: Undo Local Changes
```bash
git restore <file>           # Unstage & discard
git reset HEAD <file>        # Unstage only
git revert <commit-hash>     # Create opposite commit (safe)
```

### Pattern 4: Clean Up Local Branches
```bash
git branch -d <local-branch>          # Delete merged branch
git branch -D <local-branch>          # Force delete
git fetch origin --prune               # Remove deleted remote branches
```

---

## 🛡️ Critical Rules for EcoTrack

| Rule | Action |
|------|--------|
| **Secrets in code** | NEVER commit `.env`, passwords, keys. Use `.env.example` |
| **Force push** | Only with `--force-with-lease` and team approval |
| **Merge main → feature** | Prefer `rebase` to keep history linear |
| **Production commits** | Must pass CI/CD (build, tests, security scans) |
| **Multi-tenant isolation** | Review all persistence/query changes for tenant filtering |
| **Binaries & artifacts** | Never commit `/target`, `/build`, node_modules |

---

## 🔍 Diagnostics & Troubleshooting

### View Commit History
```bash
git log --oneline -10              # Last 10 commits
git log --graph --all --decorate   # Visual branch history
git log --all -p -- <file>         # History of specific file
```

### Check What's Unpushed
```bash
git log origin/main..HEAD  # Commits not yet pushed
git diff origin/main       # All unpushed changes
```

### Recover Lost Commits
```bash
git reflog  # Shows all HEAD movements
git reset --hard <commit-hash>  # Restore to specific commit
```

### Verify Remote
```bash
git remote -v  # Show all remotes
git remote show origin  # Details about origin
```

---

## 📚 Quick Reference

| Command | Purpose |
|---------|---------|
| `git status` | See current state |
| `git pull origin main` | Fetch & merge latest |
| `git fetch origin` | Fetch without merging |
| `git log -p` | Show commits with diffs |
| `git show <hash>` | Show specific commit |
| `git bisect start` | Find regression commit |
| `git stash` | Temporarily save changes |
| `git tag -a <name>` | Create release tag |

---

## When to Use This Skill

Ask the assistant to:
- **"Run the git sync checklist"** → Execute daily pull/status/push
- **"Start a feature branch for [scope]"** → Create branch with naming convention
- **"Prepare a commit for [description]"** → Stage, review, and commit
- **"Resolve git conflicts in [file]"** → Guide through manual resolution
- **"Audit git history for secrets"** → Check for exposed credentials
- **"Clean up local branches"** → Delete old/merged branches  
- **"Verify production readiness"** → Check commit hygiene & remote status
- **"Squash and merge this PR"** → Prepare clean history before merge

---

## Related Skills to Create

- 🤖 **CI/CD Pipeline Validation** – Verify builds, tests, security scans before merge
- 📝 **Commit Message Linter** – Auto-validate message format
- 🔐 **Secret Detection Engine** – Scan diffs for leaked credentials
- 📊 **Release Management** – Tag releases, changelog generation

---

**Last Updated:** April 8, 2026  
**Scope:** EcoTrack Project Only  
**Language:** English (following code conventions)
