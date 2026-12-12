pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '15'))
        timeout(time: 45, unit: 'MINUTES')
    }

    parameters {
        booleanParam(name: 'DEPLOY', defaultValue: true, description: 'Roll the new images out to the cluster after they are pushed')
    }

    environment {
        // Jenkins credentials:
        //   dockerhub  - "Username with password" for the image registry
        //   kubeconfig - "Secret file" holding the kubeconfig of the target cluster
        DOCKERHUB   = credentials('dockerhub')
        IMAGE_TAG   = "${env.BUILD_NUMBER}"
        NAMESPACE   = 'plateful'
        JAVA_SERVICES = 'api-gateway user-service restaurant-service order-service payment-service delivery-service'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Test and build') {
            parallel {
                stage('Backend tests') {
                    agent {
                        docker {
                            image 'maven:3.9-eclipse-temurin-21'
                            args '-v $HOME/.m2:/root/.m2'
                            reuseNode true
                        }
                    }
                    steps {
                        sh '''
                            for service in $JAVA_SERVICES; do
                              echo "== $service =="
                              (cd services/$service && mvn -B -q test)
                            done
                        '''
                    }
                }
                stage('Frontend build') {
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
                            cd frontend
                            npm ci --no-audit --no-fund
                            npm run build
                        '''
                    }
                }
            }
        }

        stage('Build images') {
            steps {
                script {
                    def targets = env.JAVA_SERVICES.split(' ').collect { [name: it, context: "services/${it}"] }
                    targets << [name: 'frontend', context: 'frontend']
                    def builds = [:]
                    targets.each { t ->
                        builds[t.name] = {
                            sh "docker build -t ${DOCKERHUB_USR}/plateful-${t.name}:${IMAGE_TAG} -t ${DOCKERHUB_USR}/plateful-${t.name}:latest ${t.context}"
                        }
                    }
                    parallel builds
                }
            }
        }

        stage('Push images') {
            steps {
                sh '''
                    echo "$DOCKERHUB_PSW" | docker login -u "$DOCKERHUB_USR" --password-stdin
                    for name in $JAVA_SERVICES frontend; do
                      docker push "$DOCKERHUB_USR/plateful-$name:$IMAGE_TAG"
                      docker push "$DOCKERHUB_USR/plateful-$name:latest"
                    done
                '''
            }
        }

        stage('Deploy') {
            when {
                expression { params.DEPLOY }
            }
            steps {
                withCredentials([file(credentialsId: 'kubeconfig', variable: 'KUBECONFIG')]) {
                    sh '''
                        IMAGE_PREFIX="docker.io/$DOCKERHUB_USR/plateful" IMAGE_TAG="$IMAGE_TAG" ./scripts/deploy-k8s.sh
                    '''
                }
            }
        }

        stage('Smoke test') {
            when {
                expression { params.DEPLOY }
            }
            steps {
                withCredentials([file(credentialsId: 'kubeconfig', variable: 'KUBECONFIG')]) {
                    sh '''
                        kubectl -n "$NAMESPACE" port-forward svc/api-gateway 18080:8080 >/dev/null 2>&1 &
                        PF_PID=$!
                        trap 'kill $PF_PID' EXIT
                        sleep 5
                        curl -fsS http://localhost:18080/actuator/health/readiness
                        curl -fsS http://localhost:18080/api/restaurants/cuisines
                    '''
                }
            }
        }
    }

    post {
        always {
            sh 'docker logout || true'
        }
        success {
            echo "Build ${env.BUILD_NUMBER} finished: images are tagged ${env.IMAGE_TAG}"
        }
        failure {
            echo "Build ${env.BUILD_NUMBER} failed"
        }
    }
}
