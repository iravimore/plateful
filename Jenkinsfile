pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '15'))
        timeout(time: 45, unit: 'MINUTES')
    }

    parameters {
        booleanParam(
            name: 'DEPLOY',
            defaultValue: true,
            description: 'Deploy the newly built images to EC2 using Docker Compose'
        )
    }

    environment {
        DOCKERHUB = credentials('dockerhub')
        IMAGE_TAG = "${env.BUILD_NUMBER}"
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
                                echo "== Testing $service =="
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
                    def targets = env.JAVA_SERVICES.split(' ').collect {
                        [name: it, context: "services/${it}"]
                    }

                    targets << [name: 'frontend', context: 'frontend']

                    def builds = [:]

                    targets.each { target ->
                        def name = target.name
                        def context = target.context

                        builds[name] = {
                            sh """
                                docker build \
                                  -t ${DOCKERHUB_USR}/plateful-${name}:${IMAGE_TAG} \
                                  -t ${DOCKERHUB_USR}/plateful-${name}:latest \
                                  ${context}
                            """
                        }
                    }

                    parallel builds
                }
            }
        }

        stage('Push images') {
            steps {
                sh '''
                    echo "$DOCKERHUB_PSW" | docker login \
                        -u "$DOCKERHUB_USR" --password-stdin

                    for name in $JAVA_SERVICES frontend; do
                        docker push "$DOCKERHUB_USR/plateful-$name:$IMAGE_TAG"
                        docker push "$DOCKERHUB_USR/plateful-$name:latest"
                    done
                '''
            }
        }

        stage('Deploy to EC2') {
            when {
                expression { params.DEPLOY }
            }
            steps {
                sh '''
                    set -e

                    echo "Deploying Plateful build $IMAGE_TAG"

                    docker compose \
                        -f docker-compose.yml \
                        -f docker-compose.prod.yml \
                        config --quiet

                    docker compose \
                        -f docker-compose.yml \
                        -f docker-compose.prod.yml \
                        pull \
                        api-gateway user-service restaurant-service order-service \
                        payment-service delivery-service frontend

                    docker compose \
                        -f docker-compose.yml \
                        -f docker-compose.prod.yml \
                        up -d --no-build --no-deps \
                        api-gateway user-service restaurant-service order-service \
                        payment-service delivery-service frontend

                    echo "Deployment command completed."
                '''
            }
        }

        stage('Smoke test') {
            when {
                expression { params.DEPLOY }
            }
            steps {
                sh '''
                    set -e

                    echo "Checking frontend container..."

                    for attempt in $(seq 1 12); do
                        if docker exec plateful-frontend-1 \
                            wget -q -O /dev/null http://127.0.0.1/; then
                            echo "Frontend HTTP smoke test passed."
                            exit 0
                        fi

                        echo "Waiting for frontend... attempt $attempt"
                        sleep 5
                    done

                    echo "Frontend smoke test failed."
                    exit 1
                '''
            }
        }
    }

    post {
        always {
            sh 'docker logout || true'
        }

        success {
            script {
                if (params.DEPLOY) {
                    echo "Build ${env.BUILD_NUMBER} succeeded. Images were pushed and deployed to EC2."
                } else {
                    echo "Build ${env.BUILD_NUMBER} succeeded. Images were pushed; deployment was skipped."
                }
            }
        }

        failure {
            echo "Build ${env.BUILD_NUMBER} failed. Check the stage logs."
        }
    }
}
