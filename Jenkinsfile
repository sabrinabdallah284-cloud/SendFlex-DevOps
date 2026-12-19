pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        timeout(time: 60, unit: 'MINUTES')
    }

    triggers {
        githubPush()
    }

    environment {
        DOCKERHUB_USERNAME = 'sabrine025'
        API_IMAGE = 'sabrine025/sendflex-api-service'
        BACKGROUND_IMAGE = 'sabrine025/sendflex-background-service'
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Unit Tests - API Service') {
            steps {
                bat 'call api-service\\mvnw.cmd -f api-service\\pom.xml "-Dtest=!ApiServiceApplicationTests,!ServiceRequestFunctionalTest" clean test'
            }
        }

        stage('Unit Tests - Background Service') {
            steps {
                bat 'call background-service\\mvnw.cmd -f background-service\\pom.xml "-Dtest=!BackgroundServiceApplicationTests" clean test'
            }
        }

        stage('Integration Tests - API Service') {
            steps {
                bat 'call api-service\\mvnw.cmd -f api-service\\pom.xml "-Dtest=ApiServiceApplicationTests,ServiceRequestFunctionalTest" test'
            }
        }

        stage('Integration Tests - Background Service') {
            steps {
                bat 'call background-service\\mvnw.cmd -f background-service\\pom.xml "-Dtest=BackgroundServiceApplicationTests" test'
            }
        }

        stage('JaCoCo Reports') {
            steps {
                bat 'call api-service\\mvnw.cmd -f api-service\\pom.xml jacoco:report'
                bat 'call background-service\\mvnw.cmd -f background-service\\pom.xml jacoco:report'
            }
        }

        stage('SonarQube Analysis') {
            steps {
                script {
                    def scannerHome = tool 'SonarScanner'

                    withSonarQubeEnv('SonarQube') {
                        bat """
                        "${scannerHome}\\bin\\sonar-scanner.bat" ^
                        -Dsonar.projectKey=sendflex ^
                        -Dsonar.projectName=SendFlex ^
                        -Dsonar.sources=api-service/src/main/java,background-service/src/main/java ^
                        -Dsonar.tests=api-service/src/test/java,background-service/src/test/java ^
                        -Dsonar.java.binaries=api-service/target/classes,background-service/target/classes ^
                        -Dsonar.coverage.jacoco.xmlReportPaths=api-service/target/site/jacoco/jacoco.xml,background-service/target/site/jacoco/jacoco.xml ^
                        -Dsonar.sourceEncoding=UTF-8 ^
                        -Dsonar.token=%SONAR_AUTH_TOKEN%
                        """
                    }
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 10, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Package Applications') {
            steps {
                bat 'call api-service\\mvnw.cmd -f api-service\\pom.xml -DskipTests package'
                bat 'call background-service\\mvnw.cmd -f background-service\\pom.xml -DskipTests package'
            }
        }

        stage('Build Docker Images') {
            steps {
                bat 'docker build -t %API_IMAGE%:%BUILD_NUMBER% -t %API_IMAGE%:latest api-service'
                bat 'docker build -t %BACKGROUND_IMAGE%:%BUILD_NUMBER% -t %BACKGROUND_IMAGE%:latest background-service'
            }
        }

        stage('Push Docker Hub') {
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'dockerhub-credentials',
                        usernameVariable: 'DOCKER_USER',
                        passwordVariable: 'DOCKER_TOKEN'
                    )
                ]) {
                    bat '@echo off\necho %DOCKER_TOKEN%| docker login --username %DOCKER_USER% --password-stdin'
                    bat 'docker push %API_IMAGE%:%BUILD_NUMBER%'
                    bat 'docker push %API_IMAGE%:latest'
                    bat 'docker push %BACKGROUND_IMAGE%:%BUILD_NUMBER%'
                    bat 'docker push %BACKGROUND_IMAGE%:latest'
                    bat 'docker logout'
                }
            }
        }

        stage('Deploy with Docker Compose') {
            steps {
                withCredentials([
                    file(
                        credentialsId: 'sendflex-env',
                        variable: 'SENDFLEX_ENV_FILE'
                    )
                ]) {
                    bat 'copy /Y "%SENDFLEX_ENV_FILE%" ".env"'
                    bat 'docker compose -p sendflex-devops up -d'
                }
            }
        }
        stage('Functional Tests') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'sendflex-api-key',
                        variable: 'SENDFLEX_API_KEY'
                    )
                ]) {
                    bat 'powershell -NoProfile -ExecutionPolicy Bypass -File scripts\\smoke-tests.ps1'
                }
            }
        }
    }

    post {
        always {
            junit testResults: '**/target/surefire-reports/TEST-*.xml', allowEmptyResults: true

            script {
                if (
                    fileExists('api-service/target/site/jacoco/jacoco.xml') ||
                    fileExists('background-service/target/site/jacoco/jacoco.xml')
                ) {
                    recordCoverage tools: [[
                        parser: 'JACOCO',
                        pattern: '**/target/site/jacoco/jacoco.xml'
                    ]]
                }
            }
        }
    }
}
