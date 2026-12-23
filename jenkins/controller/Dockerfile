FROM jenkins/jenkins:2.594-jdk21

# Install Jenkins plugins and their required dependencies.
COPY --chown=jenkins:jenkins plugins.txt \
    /usr/share/jenkins/ref/plugins.txt

RUN jenkins-plugin-cli -f \
    /usr/share/jenkins/ref/plugins.txt

# Configure the Jenkins built-in node to run zero builds.
COPY --chown=jenkins:jenkins executors.groovy \
    /usr/share/jenkins/ref/init.groovy.d/executors.groovy