
pipeline {
    agent any

    triggers {
        pollSCM('H/2 * * * *')
    }

    environment {
        APP_NAME = 'shopcalc-145'
        CONTAINER_NAME = 'shopcalc-145'
        APP_PORT = '8145'
        CONTAINER_PORT = '8080'
        REG_NO = 'SP23-BSE-145-C'
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build and Test') {
            steps {
                sh 'mvn -B clean test'
            }
            post {
                always {
                    junit allowEmptyResults: true,
                          testResults: 'target/surefire-reports/*.xml'
                }
            }
        }

        stage('Package JAR') {
            steps {
                sh 'mvn -B package -DskipTests'
                archiveArtifacts artifacts: 'target/shopcalc.jar',
                                 fingerprint: true
            }
        }

        stage('Build Docker Image') {
            steps {
                sh '''
                    docker build -t ${APP_NAME}:${BUILD_NUMBER} .
                '''
            }
        }

        stage('Manual Approval') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    input message: 'Approve ShopCalc deployment?',
                          ok: 'Deploy'
                }
            }
        }

        stage('Deploy Application') {
            steps {
                sh '''
                    docker rm -f ${CONTAINER_NAME} || true

                    docker run -d \
                      --restart unless-stopped \
                      --name ${CONTAINER_NAME} \
                      -p ${APP_PORT}:${CONTAINER_PORT} \
                      -e REG_NO=${REG_NO} \
                      ${APP_NAME}:${BUILD_NUMBER}
                '''
            }
        }

        stage('Smoke Tests') {
            steps {
                sh '''
                    set -e

                    for i in $(seq 1 15); do
                      if curl -fsS http://localhost:${APP_PORT}/health; then
                        break
                      fi
                      sleep 2
                    done

                    RESULT_1=$(curl -fsS \
                      "http://localhost:${APP_PORT}/score?x=5")

                    RESULT_2=$(curl -fsS \
                      "http://localhost:${APP_PORT}/score?x=10")

                    echo "Score for x=5: $RESULT_1"
                    echo "Score for x=10: $RESULT_2"

                    test "$RESULT_1" = "17"
                    test "$RESULT_2" = "32"

                    echo "Smoke tests passed."
                '''
            }
        }
    }

    post {
        success {
            echo 'SUCCESS: ShopCalc deployed and smoke tests passed.'
        }

        failure {
            echo 'FAILURE: ShopCalc pipeline failed. Check the stage logs.'
        }

        always {
            sh 'docker image prune -f || true'
        }
    }
}
