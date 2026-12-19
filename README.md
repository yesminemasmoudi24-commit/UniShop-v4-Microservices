# UniShop v4 – Architecture microservices (Évaluation 4)

UniShop est décomposée en **deux microservices métier autonomes**, `catalogue-service` et `commande-service`. Chacun a sa propre base. Trois services d'infrastructure Spring Cloud les complètent : configuration, découverte et passerelle, sur le modèle du TP4 « Microservices avec Spring Boot et Spring Cloud ».

## 1. Schéma de l'architecture

```mermaid
flowchart TB
    CL["Clients<br/>(navigateur, Postman, orchestrateur BPMN v3)"] -->|"HTTP :9999<br/>/api/produits/** /api/commandes/**"| GW

    subgraph INFRA["Infrastructure Spring Cloud"]
      GW["gateway-service :9999<br/>Spring Cloud Gateway<br/>routage + répartition de charge"]
      EU["discovery-service :8761<br/>Eureka"]
      CF["config-service :8888<br/>Config Server"]
    end

    subgraph CAT["Domaine Catalogue"]
      C1["catalogue-service :8091"]
      C2["catalogue-service :8093"]
      DBC[("catalogue_db")]
    end

    subgraph CMD["Domaine Commandes"]
      O1["commande-service :8092"]
      DBO[("commande_db")]
    end

    GW -->|"lb://catalogue-service"| C1 & C2
    GW -->|"lb://commande-service"| O1
    O1 -->|"OpenFeign : POST /internal/produits/{id}/reservation|liberation"| C1 & C2
    C1 & C2 --> DBC
    O1 --> DBO
    C1 & C2 & O1 & GW -.->|enregistrement / découverte| EU
    C1 & C2 & O1 & GW -.->|configuration au démarrage| CF
```

| Service | Port | Rôle | Équivalent dans le TP4 |
|---|---|---|---|
| `config-service` | 8888 | configuration centralisée (`config-repo/*.yml`) | Config Service |
| `discovery-service` | 8761 | annuaire Eureka des instances | Discovery Service |
| `gateway-service` | 9999 | point d'entrée unique, routage, répartition de charge | Proxy Service (Zuul) |
| `catalogue-service` | 8091, 8093 | produits, recherche, disponibilité, stock (2 instances) | Product Service (plusieurs instances) |
| `commande-service` | 8092 | clients, commandes, cycle de vie | — |

Écarts avec le TP4, justifiés par les versions actuelles :

* **Spring Cloud Gateway** remplace Netflix Zuul, retiré de Spring Cloud.
* **Spring Boot 3.5 et Spring Cloud 2025.0** remplacent Spring Boot 1.5 / Java 8.
* **Config Server en profil `native`** (fichiers) au lieu d'un dépôt Git local.

## 2. Justification de la décomposition

Les services candidats ont été identifiés à partir des fonctionnalités de UniShop v2 regroupées par **domaine fonctionnel** (contexte délimité) :

| Fonctionnalité v2 | Données manipulées | Domaine |
|---|---|---|
| catalogue, recherche, détail, disponibilité | Produit | **Catalogue** |
| gestion du stock (réserver, libérer) | Produit.stock | **Catalogue** |
| passer une commande, consulter, changer le statut | Client, Commande, LigneCommande | **Commandes** |

* **Catalogue** et **Commandes** changent pour des raisons différentes : nouveaux produits et prix d'un côté, processus de vente de l'autre. Leur charge diffère aussi : la consultation du catalogue est bien plus fréquente que la commande. On peut donc **faire évoluer et dimensionner chacun séparément**, ce que montrent les 2 instances du catalogue.
* **Le stock reste dans le Catalogue** : c'est la seule donnée partagée par les deux domaines. Un seul propriétaire évite les écritures concurrentes depuis deux services.
* **Client reste dans Commandes** : dans UniShop, un client n'existe qu'à travers ses commandes (pas de compte, pas de profil). Un `client-service` séparé ajouterait un appel réseau à chaque commande sans bénéfice métier. C'est le candidat naturel d'une prochaine extraction, si des comptes clients apparaissent.
* **Une base par service** (`catalogue_db`, `commande_db`) : aucun service ne lit la base d'un autre. Une `LigneCommande` garde l'**identifiant** du produit et une **copie** de son nom et de son prix au moment de l'achat. Il n'y a plus de clé étrangère vers `Produit`, et l'historique des commandes ne dépend pas du catalogue.

## 3. Interfaces et communication

| Interface | Fournie par | Utilisée par | Exposée par la gateway |
|---|---|---|---|
| `GET /api/produits`, `/api/produits/{id}`, `/api/produits/{id}/disponibilite` | catalogue | clients | oui |
| `POST /internal/produits/{id}/reservation` `{"quantite":n}` | catalogue | commande-service | **non** (interne) |
| `POST /internal/produits/{id}/liberation` `{"quantite":n}` | catalogue | commande-service | **non** (interne) |
| `POST /api/commandes`, `GET /api/commandes[/{id}]`, `PATCH /api/commandes/{id}/statut` | commandes | clients | oui |

* **Synchrone, REST/JSON.** Le passage de commande a besoin d'une réponse immédiate (stock disponible ? prix ?) : un appel REST est le plus simple et reste cohérent avec l'API des évaluations précédentes.
* **OpenFeign + Eureka + LoadBalancer.** `commande-service` appelle `catalogue-service` **par son nom** (`@FeignClient(name = "catalogue-service")`), jamais par une adresse. Les instances sont trouvées dans Eureka, et les appels sont répartis entre elles.
* **Contrat public inchangé.** La gateway expose exactement l'API de UniShop v2. L'orchestrateur BPMN de l'évaluation 3 fonctionne sans modification, avec seulement `UNISHOP_API_URL=http://localhost:9999`.
* **Cohérence sans transaction distribuée (saga par compensation).** Dans la v2, une transaction SQL couvrait le stock et la commande. Les deux sont maintenant dans deux bases. `commande-service` réserve donc le stock ligne par ligne via le catalogue ; si une réservation ou l'enregistrement échoue, il **libère les réservations déjà faites**. L'annulation d'une commande libère aussi le stock à distance.
* **Isolement des pannes.** Si le catalogue est arrêté, `commande-service` répond **503 « Service catalogue indisponible »** au lieu d'une erreur 500, et la consultation des commandes existantes continue de fonctionner.

## 4. Démarrer et tester

Prérequis : JDK 17+, Maven, **MySQL/MariaDB de XAMPP démarré**. Les bases `catalogue_db` et `commande_db` sont créées automatiquement, et le catalogue est rempli avec les 4 produits de démonstration.

```powershell
cd C:\Users\HP\Downloads\UniShop-v4-Microservices
powershell -ExecutionPolicy Bypass -File .\demarrer.ps1          # construit puis lance les 6 processus, dans l'ordre
powershell -ExecutionPolicy Bypass -File .\tests\tester-microservices.ps1
powershell -ExecutionPolicy Bypass -File .\arreter.ps1           # arrête tout
```

| URL | Contenu |
|---|---|
| http://localhost:8761 | tableau de bord Eureka : services et instances enregistrés |
| http://localhost:8888/catalogue-service/default | configuration servie au catalogue |
| http://localhost:9999/api/produits | catalogue via la gateway (en-tête `X-Instance` = instance qui a répondu) |
| http://localhost:9999/api/commandes | commandes via la gateway |

Tests automatisés (sans MySQL ni infrastructure) : `mvn test` (catalogue : API publique et interne ; commandes : compensation, annulation, contrat HTTP).

Réutiliser l'orchestrateur de l'évaluation 3 sur les microservices :

```powershell
$env:UNISHOP_API_URL = "http://localhost:9999"
powershell -ExecutionPolicy Bypass -File C:\Users\HP\Downloads\UniShop-v3-SOA\lancer.ps1
```

Démonstration de résilience : fermer les deux fenêtres `catalogue-service`, puis passer une commande. La réponse est 503, et `GET /api/commandes` fonctionne toujours. Relancer ensuite une instance : la commande repasse.
