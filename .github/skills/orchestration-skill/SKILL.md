---
name : orchestration-skill
description: Guide a super-agent to optimize EcoTrack's business workflows by orchestrating specialized agents in the correct sequence with quality gates and decision points.
---


# 🎯 EcoTrack Agent Orchestration Skill

**Purpose:** Guide a super-agent to optimize EcoTrack's business workflows by orchestrating specialized agents in the correct sequence with quality gates and decision points.

**Scope:** Workspace-scoped to EcoTrack project (Java 21, multi-tenant energy & carbon tracking).

**Target Users:** Super-agent coordinators, CI/CD orchestrators, delivery leads.

---

## 1. Overview: The EcoTrack Process Pipeline

EcoTrack operates on a **multi-phase delivery model** driven by domain requirements and quality standards:

```
DISCOVERY → DESIGN → ARCHITECTURE → IMPLEMENTATION → VALIDATION → DEPLOYMENT
```

Each phase delegates to specialized agents while maintaining:
- **Tenant isolation** as an absolute constraint
- **Multi-layer validation** (business rules, security, test coverage)
- **Incremental delivery** (smallest complete MVP slice first)
- **Traceability** (all decisions documented)

---

## 2. Core Orchestration Process

### **Phase A: Discovery & Specification** 
**Trigger:** New feature request, bug fix, or architectural change  
**Duration:** Quick (1-2 steps)

#### Step A1: Clarify Requirements
- **Agent:** Human or SeniorDeveloperEchoTrack
- **Input:** User story, acceptance criteria
- **Output:** Specification document (`spec.md`)
- **Quality Gate:** 
  - ✅ Tenant isolation impact assessed
  - ✅ MVP scope boundaries clear
  - ✅ Excluded out-of-scope features documented

**Decision Point:** Does this require API changes? → Proceed to Phase B  
Otherwise → Proceed directly to Phase C

---

### **Phase B: API & Contract Design** *(Only if API impacts exist)*
**Trigger:** New endpoints, breaking changes, or contract updates  
**Duration:** 1 main step + iteration

#### Step B1: Design API Contract
- **Agent:** API & Contract Designer Agent
- **Input:** Specification, current API structure
- **Output:** 
  - OpenAPI/REST contract (`api-contract.md`)
  - DTO definitions
  - Error response schemas
- **Quality Gate:**
  - ✅ All endpoints specify `tenant-id` or inherit from context
  - ✅ Error codes map to business rules
  - ✅ Backward compatibility assessed
  - ✅ Idempotency where applicable

**Decision Point:** Any ambiguities in contract? → Iterate B1  
Contract approved? → Proceed to Phase C

---

### **Phase C: Architecture & UML Design**
**Trigger:** New features, domain model changes, or refactoring  
**Duration:** 1 step or iterate

#### Step C1: Design Architecture
- **Agent:** UML Designer Agent
- **Input:** Specification, current domain model, API contract (if Phase B done)
- **Output:**
  - UML class/sequence diagrams (PlantUML/Mermaid)
  - Domain model updates
  - Service boundaries
- **Quality Gate:**
  - ✅ All entities tagged with `tenantId` or implicit company_id
  - ✅ Service layer responsibilities non-overlapping (single responsibility)
  - ✅ Composition > Inheritance respected
  - ✅ Aggregate roots clearly identified

**Decision Point:** Design conflicts with current architecture? → Escalate to SeniorDeveloperEchoTrack  
Design approved? → Proceed to Phase D

---

### **Phase D: Implementation**
**Trigger:** Approved design, ready to code  
**Duration:** Varies (1–many steps)

#### Step D1: Code Implementation
- **Agent:** SeniorDeveloperEchoTrack
- **Input:** UML design, API contract, specification
- **Output:**
  - Java classes (domain, service, API controllers)
  - Database migrations/JPA entities
  - Configuration updates
  - Javadoc on all public classes & methods
- **Quality Gate:**
  - ✅ All entry points validate tenant context
  - ✅ No business logic in controllers
  - ✅ Composite keys include tenant_id where applicable
  - ✅ Code compiles & spotbugs/PMD pass
  - ✅ SOLID principles applied

**Decision Point:** Code review comments? → Iterate D1  
Build passes? → Proceed to Phase E

---

### **Phase E: Validation & Testing**
**Trigger:** Implementation complete  
**Duration:** 1–2 steps

#### Step E1: Unit & Integration Tests
- **Agent:** Unit Tester Agent
- **Input:** Implementation, specification, API contract
- **Output:**
  - Unit test suite (JUnit 5)
  - Integration test suite (database + tenant isolation)
  - Test report
- **Quality Gate:**
  - ✅ Code coverage ≥ 80% (critical paths ≥ 95%)
  - ✅ All tenant isolation scenarios tested
  - ✅ Business rule validation tests present
  - ✅ Error paths tested (exceptions, validation failures)
  - ✅ All tests pass

**Decision Point:** Coverage gaps or failing tests? → Return to Phase D  
Tests pass? → Proceed to E2

#### Step E2: Full QA Validation (Optional if complex)
- **Agent:** Full Testing Squad Agent
- **Input:** Implementation + test reports
- **Output:**
  - Integration test matrix
  - Performance baseline
  - Refactoring recommendations (if any)
- **Quality Gate:**
  - ✅ Cross-module integration verified
  - ✅ Performance degradation < 5%
  - ✅ No new code smells introduced

**Decision Point:** Major issues found? → Return to Phase D  
All tests pass? → Proceed to Phase F

---

### **Phase F: Security & Compliance Review**
**Trigger:** Code ready for deployment  
**Duration:** 1 step

#### Step F1: Security & Dependency Audit
- **Agent:** Security Review Agent (AppSec-DevSecOps)
- **Input:** All source files, pom.xml, configuration
- **Output:**
  - CVE/CWE findings report
  - Remediation plan (if issues found)
  - Dependency audit (snyk/OWASP)
- **Quality Gate:**
  - ✅ No CRITICAL CVEs in dependencies
  - ✅ All hardcoded secrets removed
  - ✅ Input validation in place (OWASP A03:2021)
  - ✅ Tenant isolation resilient to injection attacks
  - ✅ Logging doesn't expose PII
- **Baseline:** See `/memories/repo/ecotrack_security_baseline.md`

**Decision Point:** CRITICAL or HIGH security issues? → Return to Phase D + F  
All clear? → Ready for Phase G (or HOLD for manual approval)

---

### **Phase G: Deployment & Release**
**Trigger:** All quality gates passed  
**Duration:** 1 step

#### Step G1: Deploy & Verify
- **Agent:** GitHub Deployer Agent
- **Input:** Approved code, migrations, configuration
- **Output:**
  - Deployment summary
  - Post-deployment verification
  - Release notes
- **Quality Gate:**
  - ✅ Database migrations applied successfully
  - ✅ Application starts without errors
  - ✅ Health checks pass
  - ✅ Smoke tests on prod (if applicable)

---

## 3. Decision Flow Diagram

```
┌─────────────────────────────────────────────────────────────┐
│                  NEW WORK ITEM RECEIVED                     │
│          (Feature, Bug, Refactor, Architectural)            │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
                  ┌──────────────┐
                  │   Phase A    │  ← Clarify & Scope
                  │ DISCOVERY    │
                  └──────┬───────┘
                         │
                         ▼
                  ┌──────────────┐
        ┌────────▶│ API Changes? │◀────────┐
        │         └──────┬───────┘         │
        │                │                 │
        │          YES ──┼── NO            │
        │                │                 │
        ▼                ▼                 ▼
   ┌──────────┐  ┌──────────────┐  ┌──────────────┐
   │ Phase B  │  │  Phase C     │  │  Phase C     │
   │API Design│  │UML & Arch    │  │UML & Arch    │
   └────┬─────┘  └──────┬───────┘  └──────┬───────┘
        │                │                 │
        └────────┬───────┴─────────────────┘
                 │
                 ▼
          ┌──────────────┐
          │  Phase D     │  ← Implement
          │IMPLEMENTATION│
          └──────┬───────┘
                 │
                 ▼
          ┌──────────────┐
          │  Phase E     │  ← Test & Validate
          │ VALIDATION   │
          └──────┬───────┘
                 │
                 ▼
          ┌──────────────┐
          │  Phase F     │  ← Security
          │  SECURITY    │
          └──────┬───────┘
                 │
                 ▼
          ┌──────────────┐
          │  Phase G     │  ← Deploy
          │ DEPLOYMENT   │
          └──────┬───────┘
                 │
                 ▼
          ┌──────────────┐
          │  RELEASED    │
          └──────────────┘
```

---

## 4. Quality Gate Checklist by Phase

| Phase | Gate | Owner | Pass Criteria |
|-------|------|-------|---------------|
| A | Scope Clarity | Manual | Spec complete, OOS documented |
| B | API Contract | API Designer | No tenant leaks, all errors defined |
| C | Architecture | UML Designer | Tenant-aware, SOLID, no conflicts |
| D | Code Quality | Senior Dev | Builds, no spotbugs, Javadoc ✅ |
| E | Test Coverage | Tester | ≥80% coverage, all paths tested |
| F | Security | AppSec | No CRITICAL CVEs, no hardcoded secrets |
| G | Deployment | DevOps | Health checks pass, smoke tests ✅ |

---

## 5. Escalation & Loop-Back Rules

**When to loop back:**

1. **Phase A → Back to A:** Conflicting requirements or scope creep detected
   - Action: Clarify with stakeholder

2. **Phase B → Back to B:** API contract conflicts with existing contracts
   - Action: Reconcile with API Designer, document breaking changes

3. **Phase C → Back to C:** Architecture conflicts with current design patterns
   - Action: Escalate to SeniorDeveloperEchoTrack for decision

4. **Phase D → Back to D:** Code review comments, build failures, spotbugs
   - Action: Iterate implementation

5. **Phase E → Back to D:** Test failures, coverage gaps
   - Action: Return to implementation for fixes

6. **Phase F → Back to D:** Security findings (CRITICAL/HIGH)
   - Action: Fix in implementation, re-test, re-audit

7. **Any Phase → HOLD:** Dependency on external work, blocked by another task
   - Action: Document blocker, update timeline

---

## 6. Special Scenarios

### **Hotfix / Critical Bug (Fast Track)**

**Conditions:**
- P0/P1 severity
- No architectural changes
- Minimal scope

**Process:**
```
Scope (A) → Code (D) [skip B,C] → Test (E) → Security (F) → Deploy (G)
```
- Shortened security review (known patterns only)
- Post-incident review in next planning cycle

---

### **Refactoring / Technical Debt (Batch)**

**Conditions:**
- Multiple related improvements
- Same module/service
- No external API changes

**Process:**
```
Scope (A) → Architecture (C) → Implementation (D) → Tests (E) → Security (F) → Deploy (G)
```
- Batch tests across all changes
- Single security review for all changes

---

### **Database Migration (Special Care)**

**Conditions:**
- Schema changes, data migrations, multi-step deployments

**Process:**
```
Scope (A) → Architecture (C) [migration design] → Code (D) 
  → Backward-compat test (E) → Security (F) → Deploy (G, multi-step)
```
- Blue-green deployment if needed
- Rollback plan documented
- Data validation queries prepared

---

## 7. Agent Assignment Matrix

| Agent | Best For | Trigger Phase | Output Format |
|-------|----------|---------------|---------------|
| **SeniorDeveloperEchoTrack** | Java implementation, domain modeling, escalations | D, C escalation | Code + Javadoc |
| **API & Contract Designer** | REST/OpenAPI design, DTO structure | B | OpenAPI spec, ERD |
| **UML Designer Agent** | Domain diagrams, sequence diagrams, architecture visualization | C | PlantUML/Mermaid |
| **Unit Tester Agent** | Unit + integration tests, test generation | E1 | JUnit 5 suites, reports |
| **Full Testing Squad** | Complex multi-module validation, refactoring impact | E2 | Integration matrix |
| **Security Review Agent** | CVE scanning, OWASP compliance, secrets audit | F | Audit report, remediation |
| **GitHub Deployer Agent** | CI/CD, release automation, deployment | G | Release notes, logs |

---

## 8. Communication & Documentation Standards

**For each phase, document:**

1. **Specification Phase (A):**
   - `spec_FEATURE_NAME_DATE.md` with acceptance criteria
   - Link to original request/issue

2. **API Design Phase (B):**
   - `api-contract_FEATURE_NAME.md` (OpenAPI or custom format)
   - Endpoint list, request/response schemas, error codes

3. **Architecture Phase (C):**
   - `architecture_FEATURE_NAME.md` with UML diagrams
   - Service boundaries, data flow, tenant isolation notes

4. **Implementation Phase (D):**
   - Code comments & Javadoc on all public APIs
   - Migration scripts (if DB changes)
   - Configuration templates

5. **Test Reports (E):**
   - Coverage report (SonarQube or JaCoCo HTML)
   - Test execution log (`test-report_FEATURE_DATE.md`)

6. **Security Audit (F):**
   - `security-audit_FEATURE_DATE.md` with findings
   - Remediation checklist

7. **Deployment (G):**
   - `release-notes_VERSION_DATE.md`
   - Deployment checklist, rollback procedure

---

## 9. Example Prompts to Activate This Skill

**Prompt 1: New Feature**
> I need to add a carbon offset tracking feature to EcoTrack. This requires a new `CarbonOffset` entity, API endpoints, and calculation updates. Please orchestrate the full workflow from design to deployment using this skill.

**Response:** Super-agent runs Phases A → (B) → C → D → E → F → G in sequence

---

**Prompt 2: Hotfix**
> P1 bug: tenant isolation is leaking data in carbon calculations. Fix immediately and validate.

**Response:** Super-agent runs Hot-fix track (A → D → E → F → G), skips B & C, escalates post-fix review

---

**Prompt 3: Refactor Module**
> The `CarbonCalculationService` needs refactoring. It has too many responsibilities. Plan and execute a clean separation of concerns.

**Response:** Super-agent runs Refactor track (A → C → D → E → F → G), batches all related changes

---

## 10. Success Metrics

✅ **Skill is effective when:**
- All features exit Phase G with no post-deployment bugs
- Average cycle time (A→G) ≤ benchmark (currently: ~2 weeks for feature)
- Zero tenant isolation breaches in production
- Security audit findings reduce over time
- Test coverage remains ≥80% across all phases
- Team can explain which phase a task is in, at any time

---

## 11. Related Skills to Create Next

1. **Tenant Isolation Validation Skill** – Verify multi-tenancy at each phase
2. **Performance Baseline Skill** – Set & monitor performance SLOs
3. **Release Notes & Documentation Skill** – Automated API docs & release summaries
4. **Incident Response Skill** – P0 hotfix, rollback, post-mortem automation
5. **Dependency Management Skill** – CVE monitoring, update planning, supply chain security

---

## Appendix: File Templates

### `spec_FEATURE_NAME_DATE.md`
```markdown
# Feature: [Name]
**Date:** YYYY-MM-DD
**Author:** [Name]

## Acceptance Criteria
- [ ] Criterion 1
- [ ] Criterion 2

## Tenant Isolation Impact
- [ ] No new tenant leaks
- [ ] All reads filtered by company_id
- [ ] All writes validate tenant context

## Out of Scope
- Feature X (scheduled for Phase N)
- Integration Y (not in MVP)
```

### `test-report_FEATURE_DATE.md`
```markdown
# Test Report: [Feature]
**Date:** YYYY-MM-DD

| Metric | Value | Target | Status |
|--------|-------|--------|--------|
| Line Coverage | 82% | ≥80% | ✅ |
| Branch Coverage | 75% | ≥70% | ✅ |
| Critical Paths | 95% | ≥95% | ✅ |
| All Tests Passing | 47/47 | 100% | ✅ |
```

---

**Version:** 1.0  
**Last Updated:** 2026-04-08  
**Maintained by:** EcoTrack Architecture Team
