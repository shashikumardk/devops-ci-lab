
FROM jenkins/jenkins:2.592.1-1

# Install the explicitly selected plugins and dependencies.
COPY --chown=jenkins:jenkins plugins.txt \
    /usr/share/jenkins/ref/plugins.txt

RUN jenkins-plugin-cli -f \
    /usr/share/jenkins/ref/plugins.txt

# Configure the built-in node to execute zero builds.
COPY --chown=jenkins:jenkins executors.groovy \
    /usr/share/jenkins/ref/init.groovy.d/executors.groovy