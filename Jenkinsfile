
pipeline {
    agent any

    triggers {
        pollSCM('H/2 * * * *')
    }

    environment {
        IMAGE_NAME = 'shopcalc-145'
        CONTAINER_NAME = 'shopcalc-145'
        APP_PORT = '8145'
        DOCKER_EXE = 'C:\\Users\\Saim\\AppData\\Local\\Programs\\DockerDesktop\\resources\\bin\\docker.exe'
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build and Test') {
            steps {
                bat 'mvn -B clean test'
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
                bat 'mvn -B package -DskipTests'

                archiveArtifacts artifacts: 'target/shopcalc.jar',
                                 fingerprint: true
            }
        }

        stage('Build Docker Image') {
            steps {
                bat '"%DOCKER_EXE%" build -t %IMAGE_NAME%:%BUILD_NUMBER% .'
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
                bat '''
                "%DOCKER_EXE%" rm -f %CONTAINER_NAME% 2>NUL
                "%DOCKER_EXE%" run -d --name %CONTAINER_NAME% -p %APP_PORT%:8080 -e REG_NO=SP23-BSE-145-C %IMAGE_NAME%:%BUILD_NUMBER%
                '''
            }
        }

        stage('Smoke Tests') {
            steps {
                bat '''
                powershell -NoProfile -Command "$r1=Invoke-RestMethod 'http://localhost:8145/score?x=5'; if ($r1 -ne 17) { throw 'Expected score 17 for x=5' }; $r2=Invoke-RestMethod 'http://localhost:8145/score?x=10'; if ($r2 -ne 32) { throw 'Expected score 32 for x=10' }"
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
            bat '"%DOCKER_EXE%" image prune -f'
        }
    }
}
