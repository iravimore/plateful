# Plateful

Plateful is a food delivery platform for Bengaluru. Customers browse restaurants, order food and follow the order until it reaches their door. Restaurants run their kitchen from a dashboard, riders pick up and deliver orders, and an admin keeps an eye on everything.

The backend is a set of Spring Boot services behind an API gateway, the frontend is a React app, and the repository also holds everything needed to build, ship and watch it: Dockerfiles, Docker Compose, Kubernetes manifests, a Helm chart, Terraform, a Jenkins pipeline and a Prometheus / Grafana / Loki / Alertmanager stack.

![Architecture](docs/architecture.svg)

## What each role can do

**Customers**
- Register, sign in and browse 42 restaurants, filtered by cuisine, pure veg and sorted by rating, delivery time or fee
- Search restaurants and individual dishes
- Open a menu, add and remove items, and check out with UPI, card or cash on delivery
- Follow an order through accepted, preparing, ready, on the way and delivered, see who is delivering it, and open the rider's last shared location in Maps
- Cancel an order until the restaurant starts preparing it, and rate it once it arrives
- See the full order history

**Restaurants**
- Sign in to a dashboard scoped to their own restaurant
- Accept or decline new orders and move accepted ones through preparing and ready for pickup
- Add, edit and remove dishes, change prices and mark items as sold out
- Switch the restaurant between open and closed

**Delivery partners**
- Sign in, see open delivery requests and accept them (up to three at a time)
- Mark orders picked up and delivered, and share their current location

**Admin**
- Overview with orders today, revenue, a seven-day chart and the busiest restaurants
- All orders with a status filter
- Payments with totals, and a refund action for cancelled prepaid orders
- Enable or disable restaurants and add new ones
- Put delivery partners on hold
- Manage users and create restaurant, rider or admin accounts

## Services

| Service | Responsibility | Database |
| --- | --- | --- |
| `api-gateway` | Single entry point. Verifies the JWT, enforces roles per area of the API and passes the caller's identity to the services | none |
| `user-service` | Registration, login, profiles, admin user management | `plateful_users` |
| `restaurant-service` | Restaurants, menus, search, restaurant panel, ratings | `plateful_restaurants` |
| `order-service` | Cart checkout, pricing, order lifecycle, tracking timeline, ratings, platform statistics | `plateful_orders` |
| `payment-service` | Payment records, cash collection, refund queue | `plateful_payments` |
| `delivery-service` | Rider profiles, delivery requests, pickup and delivery status, rider location | `plateful_delivery` |
| `frontend` | React single-page app served by nginx, which also proxies `/api` to the gateway | none |

Services call each other over plain REST on the `/internal` paths, which the gateway never exposes. The order service looks prices up in the restaurant service rather than trusting the browser, and tells the payment and delivery services when an order is accepted or cancelled. The delivery service reports pickups and hand-overs back to the order service.

## Tech stack

- Java 21, Spring Boot 4.0, Spring Cloud Gateway 2025.1, Spring Data JPA, PostgreSQL 17
- React 19, React Router 7, Vite 8
- Docker, Docker Compose, Kubernetes, Helm, Terraform (AWS EKS)
- Jenkins for CI/CD
- Prometheus, Alertmanager, Grafana, Loki and Promtail

## Repository layout

```
.
├── services/            one Maven project and Dockerfile per Spring Boot service
├── frontend/            React app, nginx config and Dockerfile
├── db/init.sql          creates the per-service databases
├── docker-compose.yml   the application plus optional monitoring profile
├── k8s/                 Kubernetes manifests (kustomize)
├── helm/plateful/       Helm chart for the platform
├── terraform/           VPC and EKS cluster on AWS
├── monitoring/          Prometheus, Alertmanager, Grafana, Loki and Promtail configuration
├── scripts/             deploy and monitoring install helpers
├── docs/                architecture diagram
└── Jenkinsfile          build, push and deploy pipeline
```

## Running it locally with Docker Compose

You need Docker with the Compose plugin. The first build downloads Maven and npm dependencies, so give it a few minutes.

```bash
cp .env.example .env      # optional; sensible defaults are built in
docker compose up --build -d
docker compose ps
```

| What | Where |
| --- | --- |
| The app | http://localhost:3000 |
| Grafana | http://localhost:3001 (available after enabling the monitoring profile) |
| Prometheus | http://localhost:9090 (available after enabling the monitoring profile) |
| Alertmanager | http://localhost:9093 (available after enabling the monitoring profile) |
| Loki | http://localhost:3100 (available after enabling the monitoring profile) |

The application starts without the optional monitoring stack. Give the gateway about a minute before the first request. On an 8 GB host, this keeps the initial startup lighter. When you are ready to enable observability, run `docker compose --profile monitoring up -d` to add Prometheus, Alertmanager, Loki, Promtail and Grafana. Stop everything with `docker compose down`, or add `-v` to wipe the databases and start from the seed data again.

### Seeded accounts

On an empty database the services create these accounts and the 42 restaurants with their menus.

| Role | Login | Password |
| --- | --- | --- |
| Admin | `admin@plateful.in` | `Admin@123` |
| Customer | `ananya.iyer@example.com` and thirteen more (see the Users tab in the admin dashboard) | `Customer@123` |
| Restaurant owner | `owner01@plateful.in` … `owner42@plateful.in` (owner01 runs the first restaurant in `restaurants.txt`, owner02 the second, and so on) | `Owner@123` |
| Delivery partner | `rider1@plateful.in` … `rider6@plateful.in` | `Rider@123` |

A good way to see the whole flow: place an order as a customer, accept it as `owner01`, accept the delivery as `rider1`, mark the order ready as the owner, then pick up and deliver as the rider while watching the customer's order page update.

### Changing the restaurants and photos

The starting catalogue lives in `services/restaurant-service/src/main/resources/seed`:

- `restaurants.txt` – name, cuisine, area, rating, delivery time, fee, minimum order, tagline and whether it is pure veg
- `menus.txt` – the dishes for each cuisine
- `images.txt` – Unsplash photo ids for each cuisine

Edit them before the first start (or wipe the restaurant database) and the changes are picked up. Photos that can't be loaded fall back to a coloured tile with the restaurant's initial, so a dead link never leaves a hole in the page.

## Developing without Docker

Start Postgres (any local instance works) and create the five databases from `db/init.sql`, then run each service from its folder:

```bash
cd services/user-service && mvn spring-boot:run
```

Every service reads its settings from environment variables with local defaults. The ports below are the defaults the gateway expects when you run them outside Docker; set `SERVER_PORT` to switch each one.

| Service | `SERVER_PORT` |
| --- | --- |
| api-gateway | 8080 |
| user-service | 8081 |
| restaurant-service | 8082 |
| order-service | 8083 |
| payment-service | 8084 |
| delivery-service | 8085 |

Then start the frontend, which proxies `/api` to the gateway on port 8080:

```bash
cd frontend
npm install
npm run dev     # http://localhost:3000
```

### Configuration

| Variable | Used by | Meaning |
| --- | --- | --- |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | all data services | Postgres connection |
| `JWT_SECRET` | gateway, user-service | HS256 signing key, at least 32 characters. Must be identical in both |
| `USER_SERVICE_URL`, `RESTAURANT_SERVICE_URL`, `ORDER_SERVICE_URL`, `PAYMENT_SERVICE_URL`, `DELIVERY_SERVICE_URL` | gateway and the services that call others | Base URLs of the other services |
| `JAVA_OPTS` | all services | Extra JVM flags, defaults to `-XX:MaxRAMPercentage=70` |

## How the API is protected

The gateway is the only place tokens are checked. For every request under `/api` it:

1. removes any `X-User-*` headers the client sent
2. validates the bearer token (public paths: sign in, register and reading restaurants)
3. checks the role for the path: `/api/orders` and `/api/delivery/track` for customers, `/api/restaurant-panel` for restaurants, `/api/delivery` for riders, `/api/admin` for admins
4. forwards `X-User-Id`, `X-User-Email`, `X-User-Name` and `X-User-Role` to the service

The services trust those headers, so they must only be reachable through the gateway. In Docker Compose and Kubernetes they are not published outside the internal network.

## Kubernetes

The manifests in `k8s/` use two placeholders, `IMAGE_PREFIX` and `IMAGE_TAG`, which `scripts/deploy-k8s.sh` fills in. Images are named `<IMAGE_PREFIX>-<service>:<IMAGE_TAG>`, for example `docker.io/yourname/plateful-user-service:12`.

You need a cluster with the NGINX ingress controller and a default storage class.

### Try it on Minikube

```bash
minikube start --cpus 4 --memory 6144
minikube addons enable ingress

# build the images straight into Minikube's Docker
eval $(minikube docker-env)
for s in api-gateway user-service restaurant-service order-service payment-service delivery-service; do
  docker build -t plateful-$s:local services/$s
done
docker build -t plateful-frontend:local frontend

IMAGE_PREFIX=plateful IMAGE_TAG=local ./scripts/deploy-k8s.sh

echo "$(minikube ip) plateful.local" | sudo tee -a /etc/hosts
```

Open http://plateful.local.

### Any other cluster

Push the images to a registry, then:

```bash
IMAGE_PREFIX=docker.io/yourname/plateful IMAGE_TAG=latest ./scripts/deploy-k8s.sh
```

Before a real rollout, change the values in `k8s/secret.yaml` (database password and JWT secret) and the host in `k8s/ingress.yaml`.

### What gets created

| Object | Details |
| --- | --- |
| Namespace | `plateful` |
| ConfigMaps | service URLs and database settings; the SQL that creates the five databases |
| Secret | database password and JWT secret |
| StatefulSet + headless Service | Postgres with a 5Gi volume |
| Deployments + Services | one per service, with startup, readiness and liveness probes on the Actuator health endpoints; two replicas for the gateway and the frontend |
| Ingress | `plateful.local`: `/api` goes to the gateway, everything else to the frontend |

### Helm

The same platform is available as a chart:

```bash
helm upgrade --install plateful helm/plateful \
  --namespace plateful --create-namespace \
  --set image.prefix=docker.io/yourname/plateful \
  --set image.tag=12 \
  --set secrets.jwtSecret="$(openssl rand -hex 32)" \
  --set secrets.dbPassword="$(openssl rand -hex 16)" \
  --set ingress.host=plateful.example.com
```

Replica counts, resources and per-service settings are in `helm/plateful/values.yaml`.

## CI/CD with Jenkins

The `Jenkinsfile` runs these stages:

1. **Checkout**
2. **Test and build** (in parallel): Maven tests for every service in a `maven:3.9-eclipse-temurin-21` container, and a production build of the frontend in `node:22-alpine`
3. **Build images**: one image per service plus the frontend, tagged with the build number and `latest`
4. **Push images** to the registry
5. **Deploy**: renders `k8s/` with the new tag and applies it, then waits for every rollout to finish
6. **Smoke test**: port-forwards the gateway and checks its health endpoint and the restaurant API

### Jenkins setup

- Plugins: Pipeline, Docker Pipeline, Credentials Binding, Timestamper
- The agent needs the `docker` CLI (with access to a Docker daemon), `kubectl` and `curl`
- Credentials:
  - `dockerhub` – username and password (or access token) for the registry
  - `kubeconfig` – secret file with the kubeconfig of the target cluster
- Create a Pipeline job (or a Multibranch Pipeline) that points at this repository and uses the `Jenkinsfile` from SCM

The pipeline pushes to Docker Hub as `<dockerhub user>/plateful-<service>`. To use another registry, change the `docker build`, `docker login` and `IMAGE_PREFIX` lines in the Jenkinsfile. Untick the `DEPLOY` build parameter to build and push without touching the cluster.

## Infrastructure with Terraform

`terraform/` creates a VPC with public and private subnets across three zones and an EKS cluster with a managed node group, plus the IAM role the EBS CSI driver needs for persistent volumes.

```bash
cd terraform
cp terraform.tfvars.example terraform.tfvars
terraform init
terraform plan
terraform apply

# point kubectl at the new cluster
$(terraform output -raw kubeconfig_command)
```

The region defaults to `ap-south-1` (Mumbai). Install the NGINX ingress controller on the cluster before deploying the app. For the Jenkins `kubeconfig` credential, save a kubeconfig for this cluster as a secret file.

## Monitoring, logging and alerts

Every service exposes Prometheus metrics at `/actuator/prometheus` and health probes at `/actuator/health/liveness` and `/actuator/health/readiness`. Request latency histograms are enabled, and each metric carries an `application` label.

### Docker Compose

Enable the optional monitoring stack when the application is healthy:

```bash
docker compose --profile monitoring up -d
```

This starts the following observability services:

- **Prometheus** scrapes the six services every 15 seconds and evaluates `monitoring/prometheus/alerts.yml`
- **Grafana** is provisioned with Prometheus and Loki data sources and the *Plateful overview* dashboard (services up, request rate, 5xx rate, p95 latency, heap, CPU, threads and recent error logs)
- **Loki + Promtail** collect the container logs of the Compose project. In Grafana's Explore view try `{service="order-service"}` or `{container=~".+"} |= "ERROR"`
- **Alertmanager** groups alerts and posts them to Slack

The alert rules:

| Alert | Fires when |
| --- | --- |
| `ServiceDown` | a service can't be scraped for a minute |
| `HighErrorRate` | more than 5% of a service's requests return 5xx for five minutes |
| `SlowResponses` | p95 latency is above 1.5 seconds for ten minutes |
| `HighHeapUsage` | JVM heap stays above 90% for ten minutes |

**Slack:** create an incoming webhook in Slack and put its URL in `monitoring/alertmanager/slack_webhook` (the file contains only the URL). Change the channel in `monitoring/alertmanager/alertmanager.yml` if you don't use `#plateful-alerts`, then run `docker compose --profile monitoring restart alertmanager`.

To check the route end to end, stop a service (`docker compose stop payment-service`) and wait about two minutes for `ServiceDown` to arrive.

### Kubernetes

```bash
kubectl create namespace monitoring
kubectl -n monitoring create secret generic alertmanager-slack --from-literal=url=https://hooks.slack.com/services/XXX/YYY/ZZZ
./scripts/install-monitoring.sh
kubectl -n monitoring port-forward svc/kps-grafana 3001:80
```

The script installs kube-prometheus-stack (Prometheus, Alertmanager, Grafana), Loki and Promtail with the values in `monitoring/helm/`, then applies a `ServiceMonitor` for the platform services, the same alert rules as a `PrometheusRule`, and the dashboard as a ConfigMap Grafana picks up automatically. Set the Grafana admin password in `monitoring/helm/kube-prometheus-stack-values.yaml` first.

## Trying a failure

A few quick ways to see monitoring react:

- `docker compose stop restaurant-service` – `ServiceDown` fires, the *Services up* tile turns red, and order requests start failing with a clear message
- Place an order while `payment-service` is stopped – the order is rejected and nothing is left half-created
- `docker compose logs -f order-service` while accepting and delivering orders to follow the lifecycle

## Git

```bash
git init -b main
git add .
git commit -m "Initial commit"
git remote add origin git@github.com:<you>/plateful.git
git push -u origin main
```

`.gitignore` already leaves out build output, `node_modules`, `.env` and Terraform state.
