# Document de contexte et d’architecture - EcoTrack (MVP)

## 1. Présentation du projet

**Projet :** EcoTrack  
**Type :** SaaS B2B de calcul d’empreinte carbone numérique  
**Statut :** Architecture initiale du MVP

EcoTrack est une plateforme SaaS destinée aux entreprises souhaitant mesurer, suivre et réduire l’empreinte carbone liée à leur parc informatique.  
Le MVP vise à fournir une première version exploitable permettant :

- de référencer les entreprises clientes dans une logique multi-tenant
- de gérer les collaborateurs et les équipements associés
- de collecter ou importer des consommations énergétiques journalières
- de convertir ces consommations en équivalent carbone
- de consolider les indicateurs à l’échelle d’un équipement, d’un collaborateur ou d’une entreprise

L’objectif du MVP est de valider rapidement la proposition de valeur sur un périmètre restreint, avec une architecture suffisamment solide pour évoluer vers un produit SaaS industrialisé.

---

## 2. Objectifs métier du MVP

Le MVP doit permettre de répondre aux besoins suivants :

- centraliser les données du parc informatique d’une entreprise
- calculer l’empreinte carbone d’usage des équipements à partir de leur consommation énergétique
- intégrer l’empreinte carbone de fabrication des actifs
- fournir une première visibilité sur les postes les plus émetteurs
- préparer l’extension future vers des rapports consolidés et des recommandations d’optimisation

---

## 3. Périmètre fonctionnel

### Inclus dans le MVP

- gestion des entreprises clientes
- gestion des employés
- gestion des types d’équipements
- gestion des équipements rattachés à une entreprise
- rattachement optionnel d’un équipement à un employé
- enregistrement de la consommation journalière par équipement
- calcul du carbone équivalent sur la base d’un facteur d’émission
- consultation d’indicateurs simples par entreprise

### Hors périmètre du MVP

- collecte temps réel via agents installés sur les postes
- authentification SSO d’entreprise
- moteur avancé de reporting réglementaire
- scénarios de réduction d’empreinte assistés par IA
- facturation avancée et gestion de contrats complexes
- benchmark inter-entreprises
- API publique partenaire

---

## 4. Hypothèses de conception

Les hypothèses suivantes structurent le MVP :

- chaque donnée métier appartient à une entreprise unique
- l’isolation des données entre entreprises est obligatoire
- les consommations sont stockées à un niveau journalier pour simplifier l’ingestion et le calcul
- un équipement peut être non affecté ou affecté à un seul employé à un instant donné
- les facteurs d’émission utilisés pour convertir les kWh en kgCO2e sont fournis par une source de référence configurable
- l’empreinte de fabrication est portée par le type d’équipement dans le MVP, avec possibilité d’affinage ultérieur au modèle exact

---

## 5. Modèle conceptuel de données

Le modèle suit une approche relationnelle normalisée, adaptée à un produit SaaS B2B multi-tenant.  
La séparation stricte des données par entreprise est un principe structurant du système.

```mermaid
erDiagram
    COMPANY ||--o{ EMPLOYEE : emploie
    COMPANY ||--o{ ASSET : possede
    EMPLOYEE ||--o{ ASSET : utilise
    ASSET_TYPE ||--o{ ASSET : definit
    ASSET ||--o{ DAILY_CONSUMPTION : genere

    COMPANY {
        uuid id PK
        string name
        string industry_sector
        string subscription_tier
        timestamp created_at
    }

    EMPLOYEE {
        uuid id PK
        uuid company_id FK
        string email
        string first_name
        string last_name
        string department
    }

    ASSET_TYPE {
        uuid id PK
        string label
        float manufacturing_carbon_footprint
    }

    ASSET {
        uuid id PK
        uuid company_id FK
        uuid employee_id FK
        uuid asset_type_id FK
        string serial_number
        string model_name
        timestamp purchase_date
        string status
    }

    DAILY_CONSUMPTION {
        uuid id PK
        uuid asset_id FK
        date log_date
        float energy_kwh
        float carbon_equivalent_kgco2
    }