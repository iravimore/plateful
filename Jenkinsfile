pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '15'))
        timeout(time: 60, unit: 'MINUTES')
    }

    environment {
        AWS_DEFAULT_REGION = 'ap-south-1'
        AWS_SHARED_CREDENTIALS_FILE = '/dev/null'
        AWS_CONFIG_FILE = '/dev/null'

        AWS_ACCOUNT_ID = '267850879308'
        ECR_REGISTRY = '267850879308.dkr.ecr.ap-south-1.amazonaws.com'
        ECR_PREFIX = '267850879308.dkr.ecr.ap-south-1.amazonaws.com/plateful'

        EKS_CLUSTER = 'plateful-prod'
        K8S_NAMESPACE = 'plateful'

        PREVIOUS_HELM_REVISION = ''
        DEPLOYMENT_ATTEMPTED = 'false'

        JAVA_SERVICES = 'api-gateway user-service restaurant-service order-service payment-service delivery-service'
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm

                script {
                    env.IMAGE_TAG = sh(
                        script: 'git rev-parse HEAD',
                        returnStdout: true
                    ).trim()

                    echo "Building commit: ${env.IMAGE_TAG}"
                }
            }
        }

        stage('Test and Build') {
            parallel {

                stage('Backend Tests') {
                    agent {
                        docker {
                            image 'maven:3.9-eclipse-temurin-21'
                            args '-v $HOME/.m2:/root/.m2'
                            reuseNode true
                        }
                    }

                    steps {
                        sh '''
                            set -e

                            for service in $JAVA_SERVICES; do
                                echo "Testing $service"
                                (cd services/$service && mvn -B test)
                            done
                        '''
                    }
                }

                stage('Frontend Build') {
                    agent {
                        docker {
                            image 'node:22-alpine'
                            reuseNode true
                        }
                    }

                    environment {
                        HOME = "${env.WORKSPACE}"
                    }

                    steps {
                        sh '''
                            set -e
                            cd frontend
                            npm ci --no-audit --no-fund
                            npm run build
                        '''
                    }
                }
            }
        }

        stage('Validate Helm Chart') {
            steps {
                sh '''
                    set -e
                    helm lint helm/plateful
                '''
            }
        }

        stage('Build Docker Images') {
            steps {
                script {
                    def services = env.JAVA_SERVICES.split(' ').toList()
                    services.add('frontend')

                    for (def service : services) {
                        def context = service == 'frontend' ?
                            'frontend' : "services/${service}"

                        sh """
                            docker build \
                              -t ${ECR_PREFIX}-${service}:${IMAGE_TAG} \
                              ${context}
                        """
                    }
                }
            }
        }

        stage('Push Images to ECR') {
            steps {
                sh '''
                    set -e

                    echo "Logging in to Amazon ECR"

                    aws ecr get-login-password \
                        --region "$AWS_DEFAULT_REGION" |
                    docker login \
                        --username AWS \
                        --password-stdin "$ECR_REGISTRY"

                    for service in $JAVA_SERVICES frontend; do

                        REPOSITORY="plateful-$service"

                        echo "Checking ECR repository: $REPOSITORY"

                        if aws ecr describe-images \
                            --repository-name "$REPOSITORY" \
                            --image-ids imageTag="$IMAGE_TAG" \
                            >/dev/null 2>&1; then

                            echo "Image already exists. Skipping push."

                        else

                            echo "Pushing $REPOSITORY:$IMAGE_TAG"

                            docker push \
                                "$ECR_PREFIX-$service:$IMAGE_TAG"
                        fi
                    done
                '''
            }
        }

        stage('Deploy to EKS') {
            steps {
                script {
                    sh '''
                        set -e

                        echo "Connecting to EKS"

                        aws eks update-kubeconfig \
                            --region "$AWS_DEFAULT_REGION" \
                            --name "$EKS_CLUSTER"
                    '''

                    env.PREVIOUS_HELM_REVISION = sh(
                        script: '''
                            if helm status plateful -n "$K8S_NAMESPACE" >/dev/null 2>&1; then
                                helm history plateful -n "$K8S_NAMESPACE" |
                                awk 'NR > 1 && $3 == "deployed" { revision=$1 } END { print revision }'
                            else
                                echo ""
                            fi
                        ''',
                        returnStdout: true
                    ).trim()

                    if (env.PREVIOUS_HELM_REVISION) {
                        echo "Previous deployed Helm revision: ${env.PREVIOUS_HELM_REVISION}"
                    } else {
                        echo "No previous deployed revision found. This may be the first installation."
                    }

                    env.DEPLOYMENT_ATTEMPTED = 'true'

                    sh '''
                        set -e

                        echo "Deploying Plateful using Helm"

                        helm upgrade --install plateful helm/plateful \
                            --namespace "$K8S_NAMESPACE" \
                            --set-string image.prefix="$ECR_PREFIX" \
                            --set-string image.tag="$IMAGE_TAG" \
                            --wait \
                            --timeout 10m

                        echo "Helm deployment completed."
                    '''
                }
            }
        }

        stage('Verify Deployment') {
            steps {
                sh '''
                    set -eu

                    echo "Checking Kubernetes deployments..."

                    for deployment in \
                        api-gateway \
                        user-service \
                        restaurant-service \
                        order-service \
                        payment-service \
                        delivery-service \
                        frontend; do

                        echo "Checking $deployment"

                        kubectl rollout status \
                            deployment/"$deployment" \
                            -n "$K8S_NAMESPACE" \
                            --timeout=180s
                    done

                    echo "All deployments are healthy."

                    kubectl get pods -n "$K8S_NAMESPACE"
                    kubectl get services -n "$K8S_NAMESPACE"

                    echo "Starting application smoke tests..."

                    PORT=18081

                    kubectl port-forward \
                        -n "$K8S_NAMESPACE" \
                        svc/frontend "$PORT":80 \
                        >/tmp/plateful-port-forward.log 2>&1 &

                    PF_PID=$!

                    cleanup() {
                        kill "$PF_PID" 2>/dev/null || true
                    }

                    trap cleanup EXIT

                    READY=0

                    echo "Waiting for frontend port-forward..."

                    for attempt in $(seq 1 30); do
                        if curl -fsS \
                            "http://127.0.0.1:$PORT/" \
                            >/dev/null; then

                            READY=1
                            break
                        fi

                        sleep 2
                    done

                    if [ "$READY" -ne 1 ]; then
                        echo "ERROR: Frontend is not responding."
                        cat /tmp/plateful-port-forward.log
                        exit 1
                    fi

                    echo "PASS: Frontend returned HTTP 200."

                    echo "Testing restaurant API..."

                    API_RESPONSE=$(curl -fsS \
                        "http://127.0.0.1:$PORT/api/restaurants")

                    if [ -z "$API_RESPONSE" ]; then
                        echo "ERROR: Restaurant API returned an empty response."
                        exit 1
                    fi

                    echo "$API_RESPONSE" | grep -q '"name"' || {
                        echo "ERROR: Restaurant data not found in API response."
                        exit 1
                    }

                    echo "PASS: Restaurant API returned restaurant data."

                    echo "All deployment and smoke tests passed."
                '''
            }
        }
    }

    post {
        always {
            sh 'docker logout "$ECR_REGISTRY" || true'
        }

        success {
            echo "SUCCESS: Plateful deployed and verified on EKS. Image tag: ${env.IMAGE_TAG}"
        }

        failure {
            echo "FAILED: Deployment or verification failed."

            script {
                if (env.DEPLOYMENT_ATTEMPTED == 'true') {
                    if (env.PREVIOUS_HELM_REVISION?.trim()) {
                        echo "Rolling back to Helm revision ${env.PREVIOUS_HELM_REVISION}"

                        def rollbackStatus = sh(
                            returnStatus: true,
                            script: '''
                                set -eu

                                helm rollback plateful "$PREVIOUS_HELM_REVISION" \
                                    --namespace "$K8S_NAMESPACE" \
                                    --wait \
                                    --timeout 10m
                            '''
                        )

                        if (rollbackStatus == 0) {
                            echo "SUCCESS: Previous Helm revision restored."
                        } else {
                            echo "CRITICAL: Automatic rollback failed."
                            echo "Manual investigation is required."
                        }
                    } else {
                        echo "No previous deployed revision exists."
                        echo "Automatic rollback is skipped for this installation."
                    }
                } else {
                    echo "Deployment was not attempted. No rollback is necessary."
                }
            }
        }
    }
}
