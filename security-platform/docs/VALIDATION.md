# Packaging validation

Executed with OpenJDK 21 using `javac --release 17` (Java 17-compatible output):
- Compiled CallGraph, JarCallGraph, SpotBugsExit and all three standalone fuzz target/policy classes.
- Built synthetic Spring Boot-layout JAR with compiled fixture classes, read actual bytecode with JDK javap, and asserted a 2-edge shortest path to String.contains plus UNKNOWN for no path. Observed 3 classes, 9 methods, 23 edges in that fixture; not Calendar metrics.
- Checked SpotBugs exit masks 0–7 and explicit missing-class log.
- Invoked seeded counterexample directly: baseline assertion, fixed accepted by the independent policy oracle. Also checked 10,000 deterministic random byte arrays on fixed function; this is a direct Java smoke check, NOT a Jazzer run.
- Transpiled all TSX files with TypeScript transpileModule (syntax only, not full type checking).

Not executed: actual Windows Gradle/JUnit full suite, Spring HTTP integration of new research endpoint, full React Vite production build, Jazzer native engine or Calendar JAR reachability. Maven network unavailable in packaging environment. Added JUnit tests for local execution. No synthetic measurement populated in workspace.

Official references:
- https://raw.githubusercontent.com/spotbugs/spotbugs/4.8.6/spotbugs/src/main/java/edu/umd/cs/findbugs/ExitCodes.java
- https://github.com/CodeIntelligenceTesting/jazzer/blob/v0.30.0/README.md
