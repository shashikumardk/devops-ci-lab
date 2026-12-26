FROM jenkins/inbound-agent:jdk21

USER root

# Install Java build tools and supporting utilities
RUN apt-get update && \
    apt-get install -y --no-install-recommends \
        maven \
        git \
        curl \
        ca-certificates \
        unzip && \
    rm -rf /var/lib/apt/lists/*

# Initialize Maven cache directory with correct ownership
RUN mkdir -p /home/jenkins/.m2 && \
    chown -R jenkins:jenkins /home/jenkins/.m2

# Enforce non-root runtime execution
USER jenkins

WORKDIR /home/jenkins/agent

ENV MAVEN_CONFIG=/home/jenkins/.m2
ENV JENKINS_JAVA_OPTS="-Xms128m -Xmx384m"

CMD []