// Projet DevOps - ESPRIT UP ASI
// GitHub -> Maven (clean, compile, test, package) -> SonarQube -> Docker build -> Docker Hub -> Deploy (compose) -> Monitoring
pipeline {
    agent any

    tools {
        jdk   'JAVA_HOME'   // Administrer Jenkins -> Tools (Atelier 3)
        maven 'M2_HOME'
    }

    parameters {
        string(name: 'DOCKERHUB_USER', defaultValue: 'lounissiaziz',
               description: 'Compte Docker Hub (minuscules)')
        booleanParam(name: 'PUSH_DOCKERHUB', defaultValue: false,
                     description: 'Pousser l\'image sur Docker Hub (credential "dockerhub-creds" requis)')
    }

    environment {
        // Image : nomprenom_classe_nomProjet (Docker impose les minuscules)
        DOCKER_IMAGE = "${params.DOCKERHUB_USER}/lounissiaziz_3c-acc1_gestionprojets"
        IMAGE_TAG    = "${env.BUILD_NUMBER}"
        SONAR_URL    = 'http://localhost:9000'
    }

    triggers {
        // Verifie GitHub toutes les 5 min (un webhook demande une URL publique : voir ngrok)
        pollSCM('H/5 * * * *')
    }

    options {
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

        stage('Docker Build') {
            steps {
                dir('backend') {
                    sh 'docker build -t $DOCKER_IMAGE:$IMAGE_TAG -t $DOCKER_IMAGE:latest .'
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
                      docker logout
                    '''
                }
            }
        }

        stage('Deploy (Docker Compose : Spring + MySQL + Monitoring)') {
            steps {
                sh 'docker compose -p devops up -d --remove-orphans'
                sh '''
                  echo "Attente du backend..."
                  for i in $(seq 1 40); do
                    if curl -sf http://localhost:8089/actuator/health > /dev/null; then
                      echo "Backend UP"; curl -s http://localhost:8089/actuator/health; exit 0
                    fi
                    sleep 5
                  done
                  echo "Backend non disponible"; docker logs --tail 50 backend; exit 1
                '''
            }
        }
    }

    post {
        success {
            echo "Pipeline OK - App : http://localhost:8089/entreprise/all | Sonar : http://localhost:9000 | Grafana : http://localhost:3000"
        }
        failure {
            echo 'Pipeline en echec - voir les logs du stage concerne.'
        }
        always {
            sh 'docker image prune -f || true'
        }
    }
}
