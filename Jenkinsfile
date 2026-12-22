
pipeline {
    agent any

    triggers {
        pollSCM('H/2 * * * *')
    }

    environment {
        IMAGE_NAME = 'shopcalc-145'
        CONTAINER_NAME = 'shopcalc-145'
        APP_PORT = '8145'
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
                    junit allowEmptyResults: false,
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
                sh 'docker build -t ${IMAGE_NAME}:${BUILD_NUMBER} .'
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

        stage('Deploy') {
            steps {
                sh '''
                    docker rm -f ${CONTAINER_NAME} 2>/dev/null || true

                    docker run -d \
                      --restart unless-stopped \
                      --name ${CONTAINER_NAME} \
                      -p ${APP_PORT}:8080 \
                      -e REG_NO=SP23-BSE-145-C \
                      ${IMAGE_NAME}:${BUILD_NUMBER}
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

                    r1=$(curl -fsS "http://localhost:${APP_PORT}/score?x=5")
                    echo "Score for x=5: $r1"
                    test "$r1" = "17"

                    r2=$(curl -fsS "http://localhost:${APP_PORT}/score?x=10")
                    echo "Score for x=10: $r2"
                    test "$r2" = "32"

                    echo "Both smoke tests passed."
                '''
            }
        }
    }

    post {
        success {
            echo 'SUCCESS: ShopCalc deployment and smoke tests completed.'
        }
        failure {
            echo 'FAILURE: ShopCalc pipeline failed. Check the stage logs.'
        }
        always {
            sh 'docker image prune -f || true'
        }
    }
}
