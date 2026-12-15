# 🍽️ Plateful -- Cloud-Native Food Delivery Platform on AWS EKS

A microservices-based food delivery application moved from traditional
EC2-based hosting towards a Kubernetes deployment on AWS.

I wanted to understand what happens after an application is developed:
how to package it, deploy it, monitor it, and respond when something
goes wrong. That became the focus of Plateful.

The project covers Docker containerization, Amazon EKS, Kubernetes
deployments, PostgreSQL persistent storage, Prometheus monitoring,
Grafana dashboards, and alert notifications through Gmail and Slack. I
also explored Istio service mesh and centralized logging with Loki and
Grafana Alloy. Their current status is documented honestly below.

------------------------------------------------------------------------

## Table of Contents

-   [Project Overview](#-project-overview)
-   [Application Architecture](#-application-architecture)
-   [Technology Stack](#-technology-stack)
-   [EC2 to EKS Migration](#-ec2-to-eks-migration)
-   [Microservices](#-application-microservices)
-   [Kubernetes Deployment](#-kubernetes-deployment)
-   [Database and Storage](#-database-and-persistent-storage)
-   [Prometheus Monitoring](#-monitoring-with-prometheus)
-   [Grafana Dashboards](#-grafana-dashboards)
-   [Alerting](#-alerting-with-alertmanager)
-   [Istio](#-istio-service-mesh)
-   [Centralized
    Logging](#-centralized-logging-with-loki-and-grafana-alloy)
-   [CI/CD Architecture](#-cicd-architecture)
-   [Project Structure](#-project-structure)
-   [Useful Commands](#-useful-kubernetes-commands)
-   [Troubleshooting](#-troubleshooting)
-   [What I Learned](#-what-i-learned)
-   [Implementation Status](#-current-implementation-status)
-   [Future Improvements](#-future-improvements)

------------------------------------------------------------------------

## 🚀 Project Overview

Plateful is a food delivery platform built with a microservices
architecture. Instead of putting all functionality into one large
service, the application is divided into smaller services for users,
restaurants, orders, payments, and deliveries.

The main objective was to take the application beyond local development
and deploy it in a cloud environment using AWS and Kubernetes.

The work includes:

-   Containerizing application services with Docker.
-   Deploying workloads to Amazon EKS.
-   Configuring Kubernetes Services and ingress infrastructure.
-   Using persistent storage for PostgreSQL.
-   Collecting application and infrastructure metrics with Prometheus.
-   Visualizing metrics in Grafana.
-   Sending Prometheus alert notifications through Gmail and Slack.
-   Exploring Istio and centralized logging architecture.

## 🏗️ Application Architecture

The application follows a microservices architecture. Each service has a
separate responsibility and communicates with other services as
required.

### Application flow

``` text
                   USERS
                     |
               NGINX FRONTEND
                     |
                 API GATEWAY
                     |
          -------------------------
          |      |      |        |
         USER  RESTAURANT ORDER  PAYMENT
        SERVICE SERVICE  SERVICE SERVICE
                                  |
                            DELIVERY SERVICE
                                  |
                              POSTGRESQL
```

Application workloads run inside Kubernetes on AWS EKS. Monitoring
components are deployed separately from the application workloads.

### Monitoring flow

``` text
             PLATEFUL APPLICATION
                      |
             SPRING BOOT SERVICES
                      |
             /actuator/prometheus
                      |
                  PROMETHEUS
                      |
             -------------------
             |                 |
          GRAFANA          ALERTMANAGER
          DASHBOARDS           |
                         -------------
                         |           |
                       GMAIL       SLACK
```

## 🛠️ Technology Stack

  Category                Technology
  ----------------------- ----------------------------------
  Application language    Java
  Application framework   Spring Boot
  Architecture            Microservices
  Frontend                Nginx
  Database                PostgreSQL 17
  Containerization        Docker
  Orchestration           Kubernetes
  Cloud                   AWS
  Managed Kubernetes      Amazon EKS
  Monitoring              Prometheus
  Visualization           Grafana
  Alert management        Alertmanager
  Notifications           Gmail and Slack
  Service mesh            Istio (partially configured)
  Centralized logging     Loki and Grafana Alloy (planned)

## ☁️ EC2 to EKS Migration

A major objective was to move away from traditional EC2-based
application hosting and adopt Kubernetes orchestration.

Managing multiple microservices directly on virtual machines can become
difficult as an application grows. Kubernetes provides a consistent way
to deploy and manage these workloads.

### Migration activities

1.  Reviewed the existing application and its microservices.
2.  Prepared application services for container-based deployment.
3.  Built and used Docker images for application workloads.
4.  Set up an Amazon EKS cluster.
5.  Deployed application workloads into Kubernetes.
6.  Configured Kubernetes Services for application communication.
7.  Set up ingress infrastructure for application access.
8.  Configured PostgreSQL persistent storage.
9.  Verified application pods and services inside the cluster.

### Before migration --- conceptual view

``` text
       USERS
         |
       AWS EC2
         |
    APPLICATION
         |
    MICROSERVICES
         |
     POSTGRESQL
```

### After migration --- conceptual view

``` text
          USERS
            |
       AWS NETWORK
            |
        AMAZON EKS
            |
    KUBERNETES INGRESS
            |
        API GATEWAY
            |
    ----------------------
    |    |    |    |     |
   USER REST ORDER PAYMENT DELIVERY
    |    |    |    |     |
    ----------------------
            |
        POSTGRESQL
            |
     PERSISTENT STORAGE
```

### Migration verification

``` bash
kubectl get nodes -o wide
kubectl get pods -n plateful -o wide
kubectl get deployments -n plateful
kubectl get services -n plateful
```

These commands help inspect node health, application workloads,
deployments, and service configuration.

## 🧩 Application Microservices

  Component            Responsibility
  -------------------- -----------------------------------------------
  API Gateway          Entry point for incoming application requests
  User Service         User-related functionality
  Restaurant Service   Restaurant information and operations
  Order Service        Order-related operations
  Payment Service      Payment-related functionality
  Delivery Service     Delivery-related operations
  Frontend             User-facing interface served using Nginx
  Database             Relational data storage using PostgreSQL

## ☸️ Kubernetes Deployment

Amazon EKS is used to run the application workloads. The services are
deployed as Kubernetes workloads rather than being managed individually
on virtual machines.

Kubernetes concepts used include:

-   Pods and Deployments
-   Services
-   Namespaces
-   Persistent Volume Claims
-   Ingress infrastructure
-   Container resource requests and limits

### Namespaces

  Namespace      Purpose
  -------------- -----------------------------
  `plateful`     Application workloads
  `monitoring`   Prometheus and Alertmanager
  `grafana`      Grafana deployment

### Useful inspection commands

``` bash
kubectl get nodes -o wide
kubectl get pods -n plateful
kubectl get deployments -n plateful
kubectl get svc -n plateful
kubectl get namespaces
```

## 🗄️ Database and Persistent Storage

PostgreSQL is used as the application's relational database.

Database data should survive application pod restarts, so persistent
storage is important. Kubernetes Persistent Volume Claims are used for
database storage, separating database data from the lifecycle of an
individual pod.

Verify persistent volume claims:

``` bash
kubectl get pvc -n plateful
```

Inspect application pods:

``` bash
kubectl get pods -n plateful
```

## 📊 Monitoring with Prometheus

Knowing whether application services are running is not enough; it is
also important to understand how they behave. Prometheus collects
application and infrastructure metrics.

### Application metrics

Spring Boot services expose metrics through:

``` text
/actuator/prometheus
```

Prometheus collects these metrics using Kubernetes service discovery.

### Monitoring areas

-   Application service metrics.
-   Kubernetes service discovery.
-   Node monitoring targets.
-   Container monitoring targets.
-   API server monitoring.
-   Target availability.
-   HTTP error rates.
-   Application response latency.

### Application scrape configuration

Plateful services are discovered through Kubernetes EndpointSlice
discovery. The configuration filters the application services:

``` yaml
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

This allows Prometheus to discover matching application endpoints
instead of requiring every target to be manually configured.

The Prometheus Targets page is used to check whether configured
endpoints are being scraped successfully. The Plateful application
targets were previously verified as UP.

### Monitoring commands

``` bash
kubectl get pods -n monitoring
kubectl get services -n monitoring
kubectl get deployments -n monitoring
```

## 📈 Grafana Dashboards

Grafana visualizes the metrics collected by Prometheus.

A custom dashboard named **PLATEFUL // Ops Control Room** was created.
It provides an operational overview of the application and
infrastructure.

The dashboard helps visualize:

-   Application service availability.
-   CPU and memory usage.
-   Application performance.
-   Request-related metrics.
-   HTTP error information.
-   Infrastructure health.

The configured Prometheus data source address is:

``` text
http://prometheus-server.monitoring.svc.cluster.local
```

The dashboard makes it easier to inspect application health without
checking every service individually.

## 🔔 Alerting with Alertmanager

Prometheus alert rules were configured, with Alertmanager responsible
for handling notifications.

### Configured alert rules

  Alert               Purpose
  ------------------- -------------------------------------------
  `ServiceDown`       Detects unavailable application services
  `HighHTTP5xxRate`   Detects an increase in HTTP 5xx errors
  `HighP95Latency`    Detects high application response latency

### Notification integrations

Alertmanager was configured to route notifications to:

-   Gmail
-   Slack

Test notifications were successfully received through both channels.
This verified the notification configuration rather than relying only on
the presence of configuration files.

### Alerting flow

``` text
       PROMETHEUS
            |
        ALERT RULES
            |
       ALERTMANAGER
            |
       ------------
       |          |
     GMAIL      SLACK
```

## 🕸️ Istio Service Mesh

I explored Istio to understand how service mesh technology can be
introduced into a Kubernetes-based microservices environment.

Istio provides capabilities such as:

-   Traffic management.
-   Service-to-service communication controls.
-   Mutual TLS.
-   Traffic observability.
-   Resilience features.
-   Service-level security policies.

### Work completed

-   Installed Istio CLI.
-   Installed the Istio control plane using the minimal profile.
-   Verified that `istiod` was running.
-   Explored automatic sidecar injection.

### Deployment challenge

During testing, enabling automatic sidecar injection caused application
deployments to experience readiness problems because of webhook
timeouts.

To restore application availability, automatic injection was disabled
and application deployments were restarted. The application workloads
recovered successfully.

### Current status

  Component                     Status
  ----------------------------- -----------------------------------------
  Istio CLI                     Installed
  Istio control plane           Installed
  `istiod`                      Running at last verification
  Automatic sidecar injection   Disabled
  Envoy sidecars                Not deployed with application workloads
  mTLS                          Not configured
  Traffic management            Not configured

Istio is a partially configured component of the project. A fully
operational service mesh remains future work.

## 📝 Centralized Logging with Loki and Grafana Alloy

Metrics and logs provide different kinds of operational information.
Prometheus helps track numerical metrics such as CPU usage, memory
consumption, request rates, and latency. Centralized logging would make
it possible to view logs from different application containers in one
place.

I explored a centralized logging architecture based on Loki and Grafana
Alloy.

### Proposed logging architecture

``` text
       KUBERNETES CLUSTER
                |
       -------------------
       |        |        |
      POD      POD      POD
       |        |        |
       -------------------
                |
          GRAFANA ALLOY
                |
               LOKI
                |
             GRAFANA
```

### Planned responsibilities

**Grafana Alloy** - Collect container logs. - Forward logs to Loki. -
Provide a centralized collection approach.

**Loki** - Store and index log metadata. - Make logs queryable.

**Grafana** - Provide a common interface for metrics and logs.

### Current status

-   Loki: Not deployed.
-   Grafana Alloy: Not deployed.
-   Loki datasource: Not configured.
-   Centralized logging: Planned.

This is a proposed architecture, not a completed deployment.

## 🔄 CI/CD Architecture

A repeatable deployment process is important when working with
microservices. The intended CI/CD workflow for Plateful is:

``` text
        DEVELOPER
            |
          GITHUB
            |
      CI/CD PIPELINE
            |
      --------------
      |            |
    BUILD         TEST
      |            |
      --------------
            |
          DOCKER
            |
         AWS ECR
            |
         AWS EKS
            |
  KUBERNETES DEPLOYMENT
            |
    APPLICATION RUNNING
```

### Intended pipeline stages

1.  Developer pushes application changes to GitHub.
2.  Pipeline checks out the source code.
3.  Application is built.
4.  Tests are executed.
5.  Docker images are created.
6.  Images are pushed to Amazon ECR.
7.  Kubernetes deployments are updated.
8.  Application health is verified.

This section documents the intended CI/CD design. It does not claim that
every stage is currently implemented as a fully automated pipeline.

## 📁 Project Structure

The following is a representative structure. Directory names should be
adjusted to match the actual repository:

``` text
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

## 🧰 Useful Kubernetes Commands

### Cluster information

``` bash
kubectl cluster-info
kubectl get nodes -o wide
```

### Application workloads

``` bash
kubectl get pods -n plateful -o wide
kubectl get deployments -n plateful
kubectl get svc -n plateful
```

### Namespaces and storage

``` bash
kubectl get namespaces
kubectl get pvc -n plateful
```

### Monitoring and Grafana

``` bash
kubectl get pods -n monitoring
kubectl get services -n monitoring
kubectl get deployments -n monitoring
kubectl get pods -n grafana
```

### Ingress

``` bash
kubectl get ingress -A
```

### Troubleshooting a pod

``` bash
kubectl describe pod <pod-name> -n <namespace>
kubectl logs <pod-name> -n <namespace>
kubectl logs <pod-name> -n <namespace> --previous
```

## 🔧 Troubleshooting

Kubernetes problems do not always have an obvious cause. These commands
help narrow down what is happening.

### Pod not starting

``` bash
kubectl get pods -n plateful
kubectl describe pod <pod-name> -n plateful
kubectl logs <pod-name> -n plateful
```

### Container restarting

``` bash
kubectl logs <pod-name> -n monitoring --previous
kubectl describe pod <pod-name> -n monitoring
```

### Prometheus memory issue

During monitoring setup, Prometheus experienced repeated container
restarts caused by an out-of-memory condition. The container was
terminated with exit code `137` and reason `OOMKilled`. The original
memory limit was `256Mi`.

The memory configuration was increased:

  Resource           Previous   Updated
  ---------------- ---------- ---------
  Memory request        128Mi     512Mi
  Memory limit          256Mi       1Gi

After updating the Deployment resources, the rollout succeeded and the
Prometheus pod returned to `2/2 Running` with zero restarts at the time
of verification.

This was a useful reminder that monitoring systems also need appropriate
resource planning.

## 📚 What I Learned

This project helped me connect several DevOps concepts instead of
learning each technology in isolation.

Deploying a microservices application to Kubernetes is not simply a
matter of creating pods. Networking, service discovery, storage,
resource allocation, and application readiness all matter.

I also gained practical experience with:

-   Working with AWS EKS.
-   Moving application workloads from EC2 hosting to Kubernetes.
-   Containerizing application services.
-   Managing Kubernetes deployments and services.
-   Understanding persistent storage.
-   Configuring Prometheus Kubernetes service discovery.
-   Creating Grafana dashboards.
-   Configuring Prometheus alert rules.
-   Integrating Alertmanager with Gmail and Slack.
-   Troubleshooting memory-related container restarts.
-   Exploring Istio and understanding the challenges of sidecar
    injection.

One of my biggest takeaways was that a successful deployment is only one
part of operating an application. Monitoring, troubleshooting, and
maintaining reliability are equally important.

## 📌 Current Implementation Status

I prefer documenting what is actually running rather than treating every
planned component as completed.

  Area                         Current status
  ---------------------------- ---------------------------------
  Plateful microservices       Deployed on EKS
  Docker containerization      Implemented
  Amazon EKS                   Deployed
  Kubernetes workloads         Implemented
  Kubernetes Services          Configured
  Ingress infrastructure       Configured
  PostgreSQL                   Deployed
  Persistent storage           Configured
  Prometheus                   Deployed
  Application metrics          Configured
  Grafana                      Deployed
  Ops Control Room dashboard   Created
  Prometheus alert rules       Configured
  Alertmanager                 Deployed
  Gmail notifications          Tested successfully
  Slack notifications          Tested successfully
  Istio CLI                    Installed
  Istio control plane          Installed
  Istio sidecar injection      Disabled
  Istio mTLS                   Pending
  Loki                         Not deployed
  Grafana Alloy                Not deployed
  Centralized logging          Planned
  Fully automated CI/CD        Not yet verified as implemented

## 🚀 Future Improvements

### Service mesh

-   Resolve Istio webhook issues.
-   Enable sidecar injection safely.
-   Configure mTLS.
-   Explore traffic management and service-level observability.

### Centralized logging

-   Deploy Loki.
-   Configure Grafana Alloy.
-   Collect application container logs.
-   Connect Loki to Grafana.
-   Build log exploration dashboards.

### CI/CD

-   Complete an automated CI/CD pipeline.
-   Automate application testing.
-   Automate Docker image builds.
-   Integrate Amazon ECR.
-   Automate Kubernetes deployments.

### Reliability and security

-   Improve resource requests and limits.
-   Expand alert coverage.
-   Review Kubernetes security settings.
-   Improve application health checks.
-   Continue improving monitoring and operational visibility.

## 👨‍💻 Final Thoughts

Plateful has been a practical learning experience in taking an existing
application and moving it towards a cloud-native deployment.

The interesting part was not just getting the application running on
EKS. It was understanding what happens around it: how services
communicate, how metrics are collected, how alerts are delivered, and
how to troubleshoot when something fails.

There were challenges along the way, particularly with Kubernetes
resource limits and Istio sidecar injection. Working through those
issues helped me understand the operational side of DevOps much better.

The project is still evolving, and there are improvements I want to
make, especially around centralized logging, service mesh configuration,
and automated CI/CD.

**The goal is simple: build it, deploy it, monitor it, troubleshoot it,
and keep improving it.**
