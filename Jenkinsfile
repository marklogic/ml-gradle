pipeline {
    agent { label 'devExpLinuxPool' }

    options {
        checkoutToSubdirectory 'ml-gradle'
    }

    parameters {
        booleanParam(
            name: 'CONFIRM_TEST_PUBLISH',
            defaultValue: false,
            description: 'Publish test snapshots to the global repository'
        )
    }

    environment {
        JAVA_HOME = '/home/builder/java/jdk-17.0.2'
    }

    stages {
        stage('Publish test snapshots') {
            steps {
                script {
                    if (!params.CONFIRM_TEST_PUBLISH) {
                        error('Select CONFIRM_TEST_PUBLISH to run this test.')
                    }
                }

                writeFile file: 'check-test-publish.gradle', text: '''
                    gradle.taskGraph.whenReady { graph ->
                        def url = System.getenv('ORG_GRADLE_PROJECT_publishUrl')
                        def user = System.getenv('ORG_GRADLE_PROJECT_mavenUser')
                        def password = System.getenv('ORG_GRADLE_PROJECT_mavenPassword')
                        def testVersion = System.getenv('TEST_VERSION')

                        if (!url || !user || !password || !testVersion) {
                            throw new GradleException('URL, credentials or test version missing')
                        }

                        def tasks = graph.allTasks.findAll {
                            it instanceof org.gradle.api.publish.maven.tasks.PublishToMavenRepository
                        }

                        def expectedProjects = [
                            ':ml-javaclient-util',
                            ':ml-app-deployer',
                            ':ml-gradle'
                        ]

                        expectedProjects.each { path ->
                            if (!tasks.any { it.project.path == path }) {
                                throw new GradleException("No publish task found for ${path}")
                            }
                        }

                        tasks.each { task ->
                            def repo = task.repository
                            if (repo.url.toString().replaceAll('/+$', '') != url.replaceAll('/+$', '') ||
                                repo.credentials.username != user ||
                                repo.credentials.password != password ||
                                task.publication.version != testVersion) {
                                throw new GradleException("Test configuration mismatch: ${task.path}")
                            }
                            println "Verified: ${task.path}"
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
                            GRADLE_USER_HOME="$(mktemp -d "$WORKSPACE/gradle-publish-${BUILD_NUMBER}-XXXXXX")"
                            export GRADLE_USER_HOME

                            TEST_VERSION="0.0.0-jenkins-test-$(cat /proc/sys/kernel/random/uuid)-SNAPSHOT"
                            export TEST_VERSION
                            echo "Test version: $TEST_VERSION"

                            ./gradlew --no-daemon \
                                -I "$WORKSPACE/check-test-publish.gradle" \
                                -Pversion="$TEST_VERSION" clean publish
                        '''
                    }
                }
            }
        }
    }
}
