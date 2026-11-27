// Projet DevOps - ESPRIT UP ASI
// GitHub -> Maven (clean, compile, test, package) -> SonarQube -> Docker build (Spring + Angular) -> Docker Hub
//        -> Deploy Docker Compose (+ Prometheus/Grafana) -> Deploy Kubernetes (Minikube)
pipeline {
    agent any

    tools {
        jdk   'JAVA_HOME'   // Administrer Jenkins -> Tools (Atelier 3)
        maven 'M2_HOME'
    }

    parameters {
        string(name: 'DOCKERHUB_USER', defaultValue: 'lounissi',
               description: 'Compte Docker Hub (minuscules)')
        booleanParam(name: 'PUSH_DOCKERHUB', defaultValue: true,
                     description: 'Pousser l\'image sur Docker Hub (credential "dockerhub-creds" requis)')
    }

    environment {
        // Image : nomprenom_classe_nomProjet (Docker impose les minuscules)
        DOCKER_IMAGE       = "${params.DOCKERHUB_USER}/lounissiaziz_3c-acc1_gestionprojets"
        DOCKER_IMAGE_FRONT = "${params.DOCKERHUB_USER}/lounissiaziz_3c-acc1_gestionprojets-frontend"
        IMAGE_TAG          = "${env.BUILD_NUMBER}"
        SONAR_URL    = 'http://localhost:9000'
    }

    triggers {
        // Verifie GitHub toutes les 5 min (un webhook demande une URL publique : voir ngrok)
        pollSCM('H/5 * * * *')
    }

    options {
        disableConcurrentBuilds()   // un seul deploiement a la fois (compose + kubernetes)
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    stages {
        stage('Checkout GIT') {
            steps {
                checkout scm
                sh 'git log -1 --oneline'
            }
        }

        stage('Maven Clean') {
            steps { dir('backend') { sh 'mvn -B clean' } }
        }

        stage('Maven Compile') {
            steps { dir('backend') { sh 'mvn -B compile' } }
        }

        stage('Tests unitaires (JUnit + JaCoCo)') {
            steps { dir('backend') { sh 'mvn -B test' } }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'backend/target/surefire-reports/*.xml'
                }
            }
        }

        stage('SonarQube') {
            steps {
                withCredentials([string(credentialsId: 'sonar-token', variable: 'SONAR_TOKEN')]) {
                    dir('backend') {
                        sh '''
                          mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:3.11.0.3922:sonar \
                              -Dsonar.host.url=$SONAR_URL \
                              -Dsonar.login=$SONAR_TOKEN \
                              -Dsonar.projectKey=gestion-projets
                        '''
                    }
                }
            }
        }

        stage('Maven Package') {
            steps {
                dir('backend') { sh 'mvn -B package -DskipTests' }
                archiveArtifacts artifacts: 'backend/target/backend.jar', fingerprint: true
            }
        }

        stage('Docker Build Backend (Spring)') {
            steps {
                dir('backend') {
                    sh 'docker build -t $DOCKER_IMAGE:$IMAGE_TAG -t $DOCKER_IMAGE:latest .'
                }
            }
        }

        stage('Docker Build Frontend (Angular)') {
            steps {
                dir('frontend') {
                    // npm ci + ng build dans l'image (multi-stage), puis nginx
                    sh 'docker build -t $DOCKER_IMAGE_FRONT:$IMAGE_TAG -t $DOCKER_IMAGE_FRONT:latest .'
                }
            }
        }

        stage('Docker Push (Docker Hub)') {
            when { expression { params.PUSH_DOCKERHUB } }
            steps {
                withCredentials([usernamePassword(credentialsId: 'dockerhub-creds',
                                                  usernameVariable: 'DH_USER',
                                                  passwordVariable: 'DH_TOKEN')]) {
                    sh '''
                      echo "$DH_TOKEN" | docker login -u "$DH_USER" --password-stdin
                      docker push $DOCKER_IMAGE:$IMAGE_TAG
                      docker push $DOCKER_IMAGE:latest
                      docker push $DOCKER_IMAGE_FRONT:$IMAGE_TAG
                      docker push $DOCKER_IMAGE_FRONT:latest
                      docker logout
                    '''
                }
            }
        }

        stage('Deploy Docker Compose (Spring + Angular + MySQL + Monitoring)') {
            steps {
                sh 'docker compose -p devops up -d --remove-orphans'
                sh '''
                  echo "Attente du backend..."
                  for i in $(seq 1 40); do
                    if curl -sf http://localhost:8089/actuator/health > /dev/null; then
                      echo "Backend UP"; curl -s http://localhost:8089/actuator/health; break
                    fi
                    [ $i -eq 40 ] && { echo "Backend non disponible"; docker logs --tail 50 backend; exit 1; }
                    sleep 5
                  done
                  echo "Test du frontend et du proxy /api :"
                  curl -sf -o /dev/null http://localhost:4200/ && echo "Frontend UP"
                  curl -sf http://localhost:4200/api/entreprise/all > /dev/null && echo "Proxy /api -> backend OK"
                '''
            }
        }

        stage('Deploy Kubernetes (Minikube)') {
            steps {
                sh '''
                  minikube status
                  # Images chargees dans le cluster depuis le cache Docker local (connexion lente)
                  minikube image ls | grep -q "mysql:8.0" || minikube image load mysql:8.0
                  minikube image load $DOCKER_IMAGE:$IMAGE_TAG
                  minikube image load $DOCKER_IMAGE_FRONT:$IMAGE_TAG

                  # Manifests avec le tag de ce build
                  rm -rf k8s-build && cp -r k8s k8s-build
                  sed -i "s|$DOCKER_IMAGE:latest|$DOCKER_IMAGE:$IMAGE_TAG|; s|$DOCKER_IMAGE_FRONT:latest|$DOCKER_IMAGE_FRONT:$IMAGE_TAG|" k8s-build/*.yaml
                  kubectl apply -f k8s-build/

                  kubectl rollout status deployment/mysql    --timeout=300s
                  kubectl rollout status deployment/backend  --timeout=420s
                  kubectl rollout status deployment/frontend --timeout=180s
                  kubectl get deployments,pods,services -o wide

                  curl -sf http://localhost:30089/actuator/health && echo " <- backend (K8s NodePort 30089)"
                  curl -sf -o /dev/null http://localhost:30080/ && echo "frontend (K8s NodePort 30080) OK"
                '''
            }
        }
    }

    post {
        success {
            echo "Pipeline OK - Angular : http://localhost:4200 | K8s : http://localhost:30080 | API : http://localhost:8089 | Sonar : http://localhost:9000 | Grafana : http://localhost:3000"
        }
        failure {
            echo 'Pipeline en echec - voir les logs du stage concerne.'
        }
        always {
            sh 'docker image prune -f || true'
        }
    }
}
