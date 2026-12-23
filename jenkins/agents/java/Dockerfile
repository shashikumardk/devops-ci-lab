FROM jenkins/inbound-agent:jdk21

USER root

RUN apt-get update && \
    apt-get install -y --no-install-recommends \
        maven \
        git \
        curl \
        ca-certificates \
        unzip && \
    rm -rf /var/lib/apt/lists/*

# Run the agent as the non-root Jenkins user.
USER jenkins

WORKDIR /home/jenkins/agent

ENV MAVEN_CONFIG=/home/jenkins/.m2
ENV JENKINS_JAVA_OPTS="-Xms128m -Xmx384m"

CMD []