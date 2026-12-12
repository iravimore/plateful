#!/usr/bin/env bash
# Installs Prometheus, Alertmanager, Grafana, Loki and Promtail into the "monitoring" namespace.
# Create the Slack secret first:
#   kubectl create namespace monitoring
#   kubectl -n monitoring create secret generic alertmanager-slack --from-literal=url=https://hooks.slack.com/services/XXX/YYY/ZZZ
set -euo pipefail
cd "$(dirname "$0")/.."

helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm repo add grafana https://grafana.github.io/helm-charts
helm repo update

helm upgrade --install kps prometheus-community/kube-prometheus-stack \
  --namespace monitoring --create-namespace \
  -f monitoring/helm/kube-prometheus-stack-values.yaml

helm upgrade --install loki grafana/loki --namespace monitoring -f monitoring/helm/loki-values.yaml
helm upgrade --install promtail grafana/promtail --namespace monitoring -f monitoring/helm/promtail-values.yaml

kubectl apply -f monitoring/k8s/

# Grafana picks up any ConfigMap labelled grafana_dashboard=1
kubectl -n monitoring create configmap plateful-dashboard \
  --from-file=monitoring/grafana/dashboards/plateful-overview.json \
  --dry-run=client -o yaml \
  | kubectl label --local -f - grafana_dashboard=1 -o yaml \
  | kubectl apply -f -

echo "Monitoring stack installed. Grafana: kubectl -n monitoring port-forward svc/kps-grafana 3001:80"
