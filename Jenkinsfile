pipeline {
    agent { label 'devExpLinuxPool' }

    options {
        checkoutToSubdirectory 'ml-gradle'
    }

    parameters {
        booleanParam(
            name: 'CONFIRM_TEST_PUBLISH',
            defaultValue: false,
            description: 'Publish test snapshots to the configured global repository'
        )
    }

    environment {
        JAVA_HOME = '/home/builder/java/jdk-17.0.2'
    }

    stages {
        stage('Check publishing configuration') {
            steps {
                writeFile file: 'check-publishing.gradle', text: '''
                    gradle.projectsEvaluated {
                        def url = System.getenv('ORG_GRADLE_PROJECT_publishUrl')
                        def user = System.getenv('ORG_GRADLE_PROJECT_mavenUser')
                        def password = System.getenv('ORG_GRADLE_PROJECT_mavenPassword')

                        if (!url || !user || !password) {
                            throw new GradleException('URL or credentials are missing')
                        }

                        [':ml-javaclient-util', ':ml-app-deployer', ':ml-gradle'].each { path ->
                            def project = gradle.rootProject.findProject(path)
                            if (project == null) {
                                throw new GradleException("Project not found: ${path}")
                            }

                            def repo = project.publishing.repositories
                                .withType(org.gradle.api.artifacts.repositories.MavenArtifactRepository)
                                .findByName('maven')

                            if (repo == null || repo.url == null ||
                                repo.url.toString().replaceAll('/+$', '') != url.replaceAll('/+$', '') ||
                                repo.credentials.username != user ||
                                repo.credentials.password != password) {
                                throw new GradleException("Configuration mismatch: ${path}")
                            }

                            println "Configuration matches: ${path}"
                        }
                    }
                '''

                withCredentials([usernamePassword(
                    credentialsId: 'ml-maven-artifactory-publish',
                    usernameVariable: 'ORG_GRADLE_PROJECT_mavenUser',
                    passwordVariable: 'ORG_GRADLE_PROJECT_mavenPassword'
                )]) {
                    dir('ml-gradle') {
                        sh '''#!/bin/bash
                            set -e
                            set +x

                            : "${ORG_GRADLE_PROJECT_publishUrl:?Global publish URL is missing}"
                            : "${ORG_GRADLE_PROJECT_mavenUser:?Maven username is missing}"
                            : "${ORG_GRADLE_PROJECT_mavenPassword:?Maven password is missing}"

                            export PATH="$JAVA_HOME/bin:$PATH"
                            GRADLE_USER_HOME="$(mktemp -d "$WORKSPACE/gradle-check-${BUILD_NUMBER}-XXXXXX")"
                            export GRADLE_USER_HOME

                            ./gradlew --no-daemon -I "$WORKSPACE/check-publishing.gradle" help
                        '''
                    }
                }
            }
        }
    }
}
