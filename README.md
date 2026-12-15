# 🍽️ Plateful — Cloud-Native Food Delivery Platform on AWS EKS

Plateful is a microservices-based food delivery application that I worked on to gain practical experience with cloud infrastructure, containerization, Kubernetes orchestration, monitoring, alerting, service mesh concepts, and centralized logging.

The project focuses on taking an application from traditional EC2-based hosting towards a cloud-native deployment on Amazon EKS, then building the operational capabilities needed to observe and manage it.

## 🚀 Project Highlights

- Migrated application workloads from EC2-based hosting towards Amazon EKS.
- Containerized application services using Docker.
- Deployed microservices on Kubernetes and configured service discovery and ingress infrastructure.
- Configured PostgreSQL persistent storage.
- Implemented Prometheus monitoring and Kubernetes service discovery.
- Created a custom Grafana operations dashboard.
- Configured Prometheus alert rules and Alertmanager notifications through Gmail and Slack.
- Installed the Istio CLI and control plane, and explored service mesh capabilities.
- Designed a centralized logging approach using Grafana Loki and Grafana Alloy.
- Developed a CI/CD workflow covering source control, build, test, container image delivery, and Kubernetes deployment.

## 🏗️ Application Architecture

Plateful follows a microservices architecture. Each service handles a specific business capability and works with the other services through the application API flow.

```text
                         USERS
                           |
                     NGINX FRONTEND
                           |
                       API GATEWAY
                           |
             +-------------+-------------+
             |             |             |
        USER SERVICE  RESTAURANT     ORDER SERVICE
                       SERVICE           |
                                         |
                                  PAYMENT SERVICE
                                         |
                                  DELIVERY SERVICE
                                         |
                                     POSTGRESQL
```

The application workloads run on Kubernetes in Amazon EKS. Monitoring components are deployed in separate Kubernetes namespaces.

### Monitoring and alerting architecture

```text
                PLATEFUL APPLICATION
                         |
                SPRING BOOT SERVICES
                         |
                /actuator/prometheus
                         |
                    PROMETHEUS
                         |
              +----------+----------+
              |                     |
           GRAFANA              ALERTMANAGER
          DASHBOARDS                  |
                              +-------+-------+
                              |               |
                            GMAIL           SLACK
```

## 🛠️ Technology Stack

| Category | Technologies |
|---|---|
| Application | Java, Spring Boot, Microservices |
| Frontend | Nginx |
| Database | PostgreSQL 17 |
| Cloud | AWS, Amazon EKS, Amazon EC2, Amazon ECR |
| Containers | Docker |
| Orchestration | Kubernetes |
| Monitoring | Prometheus |
| Visualization | Grafana |
| Alerting | Alertmanager, Gmail, Slack |
| Service mesh | Istio |
| Logging architecture | Grafana Loki, Grafana Alloy |
| CI/CD workflow | GitHub, Jenkins, Docker, Amazon ECR, Kubernetes |
| Operating system / CLI | Linux, kubectl, Helm |

## ☁️ EC2 to EKS Migration

A key part of the project was moving application workloads from traditional EC2-based hosting towards Kubernetes orchestration with Amazon EKS.

### Migration work

1. Reviewed the application and its microservice components.
2. Prepared the services for container-based deployment.
3. Built and used Docker images for application workloads.
4. Set up the Amazon EKS environment.
5. Deployed application workloads into Kubernetes.
6. Configured Kubernetes Services for internal application communication.
7. Set up ingress infrastructure for application access.
8. Configured persistent storage for PostgreSQL.
9. Verified Kubernetes nodes, application pods, deployments, and services.

### Deployment architecture

```text
       APPLICATION SOURCE
              |
          DOCKER
              |
        CONTAINER IMAGES
              |
          AMAZON EKS
              |
        KUBERNETES
              |
     +--------+---------+
     |        |         |
  FRONTEND  SERVICES  POSTGRESQL
                       |
                PERSISTENT STORAGE
```

### Migration verification commands

```bash
kubectl get nodes -o wide
kubectl get pods -n plateful -o wide
kubectl get deployments -n plateful
kubectl get services -n plateful
```

## 🧩 Application Microservices

| Component | Responsibility |
|---|---|
| API Gateway | Entry point for application requests |
| User Service | User-related functionality |
| Restaurant Service | Restaurant information and operations |
| Order Service | Order-related operations |
| Payment Service | Payment-related functionality |
| Delivery Service | Delivery-related operations |
| Frontend | User-facing interface served through Nginx |
| PostgreSQL | Relational data storage |

## ☸️ Kubernetes on Amazon EKS

Kubernetes is used to deploy and manage the application workloads in Amazon EKS.

### Kubernetes capabilities used

- Pods and Deployments
- Services and service discovery
- Namespaces
- Persistent Volume Claims
- Ingress infrastructure
- Container resource requests and limits
- Workload inspection and troubleshooting

### Namespace organization

| Namespace | Purpose |
|---|---|
| `plateful` | Application workloads |
| `monitoring` | Prometheus and Alertmanager |
| `grafana` | Grafana deployment |

### Useful commands

```bash
kubectl get nodes -o wide
kubectl get pods -n plateful -o wide
kubectl get deployments -n plateful
kubectl get svc -n plateful
kubectl get namespaces
kubectl get pvc -n plateful
```

## 🗄️ PostgreSQL and Persistent Storage

PostgreSQL 17 is used as the relational database for the application.

Kubernetes Persistent Volume Claims provide persistent storage for database data, separating data storage from the lifecycle of an individual application pod.

```bash
kubectl get pvc -n plateful
kubectl get pods -n plateful
```

## 📊 Monitoring with Prometheus

Prometheus is used to collect application and infrastructure metrics. Spring Boot services expose application metrics through the Actuator Prometheus endpoint.

```text
/actuator/prometheus
```

### Monitoring configuration

Prometheus uses Kubernetes service discovery to discover application endpoints. The Plateful scrape configuration uses EndpointSlice discovery and filters the application services.

```yaml
- job_name: plateful-services
  metrics_path: /actuator/prometheus
  scrape_interval: 30s

  kubernetes_sd_configs:
    - role: endpointslice
      namespaces:
        names:
          - plateful

  relabel_configs:
    - source_labels: [__meta_kubernetes_service_name]
      action: keep
      regex: (api-gateway|user-service|restaurant-service|order-service|payment-service|delivery-service)

    - source_labels: [__meta_kubernetes_namespace]
      target_label: namespace

    - source_labels: [__meta_kubernetes_service_name]
      target_label: service

    - source_labels: [__meta_kubernetes_pod_name]
      target_label: pod
```

### Monitoring coverage

- Application service metrics
- Kubernetes service discovery
- Node and container monitoring targets
- API server monitoring targets
- Target availability
- HTTP error rates
- Application response latency
- CPU and memory utilization

Prometheus targets were used to verify metric collection from the configured application and infrastructure endpoints.

## 📈 Grafana Operations Dashboard

Grafana is integrated with Prometheus as the metrics data source.

I created a custom dashboard named **PLATEFUL // Ops Control Room** to provide an operational view of the application and its infrastructure.

### Dashboard coverage

- Application service availability
- CPU and memory utilization
- Application performance
- Request-related metrics
- HTTP error information
- Infrastructure health

Prometheus data source:

```text
http://prometheus-server.monitoring.svc.cluster.local
```

The dashboard brings key operational metrics together in one place and makes it easier to inspect the health of the application.

## 🔔 Alerting with Prometheus and Alertmanager

Prometheus alert rules are used to identify conditions that may require attention. Alertmanager handles alert routing and notifications.

### Alert rules

| Alert | Purpose |
|---|---|
| `ServiceDown` | Detects unavailable application services |
| `HighHTTP5xxRate` | Detects an increase in HTTP 5xx errors |
| `HighP95Latency` | Detects high application response latency |

### Notification channels

- Gmail
- Slack

Alertmanager was configured with Gmail SMTP and Slack webhook integrations. Test notifications were successfully delivered through both channels.

### Alerting flow

```text
        PROMETHEUS
             |
         ALERT RULES
             |
        ALERTMANAGER
             |
       +-----+-----+
       |           |
     GMAIL       SLACK
```

## 🕸️ Service Mesh Exploration with Istio

I worked with Istio to understand how service mesh capabilities can be introduced into a Kubernetes-based microservices platform.

### Istio work

- Installed the Istio CLI.
- Installed the Istio control plane using the minimal profile.
- Verified the `istiod` control-plane component.
- Explored automatic sidecar injection and Envoy proxy integration.
- Studied service-to-service communication within a Kubernetes environment.
- Explored service mesh capabilities such as mutual TLS (mTLS), traffic management, traffic observability, and service-level security policies.

### Service mesh architecture

```text
             KUBERNETES CLUSTER
                      |
          +-----------+-----------+
          |           |           |
       SERVICE     SERVICE     SERVICE
          |           |           |
       ENVOY       ENVOY       ENVOY
          +-----------+-----------+
                      |
                ISTIO CONTROL
                   PLANE
```

This work provided hands-on exposure to Istio installation and control-plane operations, along with practical exploration of the building blocks used for service mesh networking.

## 📝 Centralized Logging with Grafana Loki and Alloy

I explored a centralized logging architecture using Grafana Loki and Grafana Alloy to complement the Prometheus metrics and Grafana dashboard setup.

Metrics help describe system behavior numerically, while logs provide event-level detail that is useful when investigating application behavior and troubleshooting services.

### Logging architecture

```text
                 KUBERNETES CLUSTER
                          |
              +-----------+-----------+
              |           |           |
             POD         POD         POD
              |           |           |
              +-----------+-----------+
                          |
                    GRAFANA ALLOY
                   LOG COLLECTION
                          |
                         LOKI
                   LOG AGGREGATION
                          |
                       GRAFANA
                 LOG EXPLORATION
```

### Components and responsibilities

**Grafana Alloy**
- Explored as the log collection and forwarding component.
- Designed to collect container logs from Kubernetes workloads.
- Provides a collection path for forwarding logs to Loki.

**Grafana Loki**
- Explored for centralized log aggregation.
- Provides a log storage and query architecture.
- Complements metrics-based monitoring with log-based investigation.

**Grafana**
- Provides a common observability interface.
- Supports the planned correlation of application metrics and logs.

This logging work extended the project's observability design beyond metrics and into centralized application log analysis.

## 🔄 CI/CD Workflow

The project includes work on a CI/CD workflow for delivering application changes through container images and Kubernetes deployments.

### CI/CD workflow

```text
          DEVELOPER
              |
            GITHUB
              |
         CI/CD PIPELINE
              |
       +------+------+
       |             |
     BUILD          TEST
       |             |
       +------+------+
              |
            DOCKER
              |
           AWS ECR
              |
           AWS EKS
              |
     KUBERNETES DEPLOYMENT
              |
       APPLICATION WORKLOADS
```

### Pipeline stages

1. Source code is maintained in GitHub.
2. The pipeline checks out the application source.
3. Application build and test stages prepare the release.
4. Docker packages application services into container images.
5. Amazon ECR provides the container image registry.
6. Kubernetes on Amazon EKS runs the application workloads.
7. Deployment and workload health can be checked with Kubernetes commands.

This workflow brings together source control, build and test automation concepts, container packaging, image management, and Kubernetes deployment.

## 🧰 Troubleshooting and Operations

The project involved working with Kubernetes operational commands to inspect workloads, review logs, and investigate deployment behavior.

### Inspect cluster and application

```bash
kubectl cluster-info
kubectl get nodes -o wide
kubectl get pods -n plateful -o wide
kubectl get deployments -n plateful
kubectl get svc -n plateful
```

### Inspect monitoring components

```bash
kubectl get pods -n monitoring
kubectl get services -n monitoring
kubectl get deployments -n monitoring
kubectl get pods -n grafana
```

### Inspect ingress and storage

```bash
kubectl get ingress -A
kubectl get pvc -n plateful
```

### Investigate a pod

```bash
kubectl describe pod <pod-name> -n <namespace>
kubectl logs <pod-name> -n <namespace>
kubectl logs <pod-name> -n <namespace> --previous
```

I also worked on resource configuration and troubleshooting during Prometheus deployment, including adjusting container memory requests and limits to support stable operation.

## 📁 Project Structure

The following is a representative structure for the application and its DevOps configuration. Adjust directory names to match the repository layout.

```text
plateful/
├── frontend/
├── api-gateway/
├── user-service/
├── restaurant-service/
├── order-service/
├── payment-service/
├── delivery-service/
├── kubernetes/
├── monitoring/
├── docker-compose.yml
└── README.md
```

## 📚 Key Learnings

Through this project, I gained practical experience with:

- Containerizing microservices using Docker.
- Deploying workloads to Amazon EKS.
- Managing Kubernetes Deployments, Services, namespaces, and storage.
- Understanding application networking and ingress.
- Configuring Prometheus Kubernetes service discovery.
- Building Grafana dashboards for application and infrastructure visibility.
- Defining Prometheus alert rules and configuring Alertmanager.
- Integrating operational notifications with Gmail and Slack.
- Installing and exploring the Istio control plane and service mesh concepts.
- Designing centralized logging with Grafana Loki and Alloy.
- Understanding CI/CD stages for container-based application delivery.
- Troubleshooting Kubernetes workloads and resource configuration.

## 🚀 Further Enhancements

The project provides a foundation for continued improvements in:

- Expanding Istio service mesh configuration, including mTLS and traffic policies.
- Integrating Loki and Grafana Alloy for centralized log collection.
- Extending CI/CD automation for build, test, image publishing, and deployment.
- Improving alert coverage and service-level monitoring.
- Strengthening Kubernetes security and workload reliability.

## 👨‍💻 Final Thoughts

Plateful gave me an opportunity to work across the DevOps lifecycle of a microservices application—from containerization and cloud deployment to monitoring, alerting, and observability architecture.

The most valuable part was connecting these technologies into one platform: running application workloads on Kubernetes, collecting metrics with Prometheus, visualizing them in Grafana, and delivering actionable alerts through Gmail and Slack. The project also gave me exposure to Istio service mesh concepts and the design of centralized logging with Loki and Grafana Alloy.

**Build. Deploy. Observe. Improve.**
