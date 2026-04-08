# Directives Du Projet

## Périmètre Produit
- Construire uniquement le MVP EcoTrack décrit dans [context.md](../context.md).
- Garder l'implémentation centrée sur les capacités incluses dans le périmètre : gestion des entreprises, gestion des employés, gestion des types d'équipements, gestion des équipements, ingestion de la consommation énergétique journalière, calcul de l'équivalent carbone et indicateurs au niveau de l'entreprise.
- Ne pas introduire de fonctionnalités hors périmètre telles que les agents temps réel, le SSO, le reporting réglementaire avancé, les recommandations d'optimisation par IA, les API publiques partenaires ou une facturation complexe.

## Technologie Et Langage
- Utiliser exclusivement Java 21 pour le code applicatif.
- Privilégier une architecture modulaire avec des frontières claires entre les couches domaine, application, infrastructure et API.
- Préférer la composition à l'héritage.
- Limiter les dépendances à celles qui réduisent clairement le risque ou la complexité d'implémentation.

## Domaine Et Multi-Tenancy
- Considérer l'isolation des entreprises comme une exigence absolue.
- Toute entité métier appartenant à un client doit être rattachée à une seule entreprise, et à une seule.
- Garantir que toutes les lectures, écritures, opérations de calcul et agrégations respectent l'isolation tenant.
- Structurer le MVP autour des entités centrales : Company, Employee, AssetType, Asset et DailyConsumption.

## Règles Métier
- Stocker les données de consommation à une granularité journalière.
- Autoriser qu'un équipement soit non affecté ou affecté à un seul employé à un instant donné.
- Utiliser une source configurable de facteur d'émission pour convertir la consommation énergétique de kWh en kgCO2e.
- Porter l'empreinte carbone de fabrication au niveau de AssetType pour le MVP.
- Empêcher les doublons d'enregistrements de consommation journalière pour un même équipement et une même date.

## Qualité De Code
- Appliquer les principes SOLID.
- Utiliser des noms explicites en anglais pour les classes, méthodes, variables et packages.
- Ajouter une Javadoc pour chaque classe publique et chaque méthode publique.
- Préférer des services petits, cohérents et à responsabilité unique.
- Garder des algorithmes simples et efficaces ; éviter la complexité inutile.
- Corriger les causes racines plutôt que d'ajouter des contournements superficiels.

## Gestion Des Erreurs
- Utiliser des exceptions personnalisées pour les erreurs métier et applicatives.
- Valider les entrées aux frontières de l'API et échouer rapidement en cas de données invalides.
- Retourner des messages d'erreur clairs permettant d'identifier les problèmes de tenant, de validation ou de règles métier.

## API Et Persistance
- Concevoir les API autour des cas d'usage du MVP plutôt qu'autour d'un CRUD générique lorsque les actions métier sont plus explicites.
- Séparer les DTO des entités de persistance et des modèles de domaine lorsque c'est nécessaire pour préserver les frontières.
- Ajouter des contraintes et index en base de données pour renforcer l'intégrité de l'isolation tenant et l'unicité des consommations journalières.
- Privilégier des calculs déterministes et des règles d'arrondi cohérentes.

## Directives De Livraison
- Implémenter le plus petit incrément complet permettant de conserver un MVP cohérent.
- Maintenir les changements alignés avec l'architecture actuelle et le document de contexte.
- En cas d'ambiguïté dans les exigences, privilégier les décisions qui préservent l'intégrité des données, l'isolation tenant et l'extensibilité future.
