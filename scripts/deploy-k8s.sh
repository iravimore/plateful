#!/usr/bin/env bash
# Renders the manifests with real image names and applies them.
#
#   IMAGE_PREFIX=docker.io/yourname/plateful IMAGE_TAG=12 ./scripts/deploy-k8s.sh
#
# Images are expected to be called <IMAGE_PREFIX>-<service>:<IMAGE_TAG>, for example
# docker.io/yourname/plateful-user-service:12
set -euo pipefail

: "${IMAGE_PREFIX:?Set IMAGE_PREFIX, e.g. docker.io/yourname/plateful}"
IMAGE_TAG="${IMAGE_TAG:-latest}"
NAMESPACE="${NAMESPACE:-plateful}"

cd "$(dirname "$0")/.."

kubectl kustomize k8s \
  | sed -e "s|IMAGE_PREFIX|${IMAGE_PREFIX}|g" -e "s|IMAGE_TAG|${IMAGE_TAG}|g" \
  | kubectl apply -f -

for deployment in user-service restaurant-service payment-service delivery-service order-service api-gateway frontend; do
  kubectl -n "$NAMESPACE" rollout status "deployment/${deployment}" --timeout=300s
done

echo "Deployed ${IMAGE_PREFIX}-*:${IMAGE_TAG} to namespace ${NAMESPACE}"
