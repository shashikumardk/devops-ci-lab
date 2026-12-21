
import jenkins.model.Jenkins

// Prevent application builds from executing on the controller.
Jenkins.get().setNumExecutors(0)

println("Jenkins Controller configured with zero executors.")