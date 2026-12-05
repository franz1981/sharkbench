# Quarkus REST: request body copies per request

Measures the exact bytes the server JVM allocates per request (`ThreadMXBean.getTotalThreadAllocatedBytes()`, all
threads, read over JMX) for JSON POST bodies from 22 to 200,000 bytes. The body is `{"id":1,"name":"abc"` padded with
spaces, so the bound object is the same at every size and the growth with size is body handling only.

Copies per request = (bytes/request at a size − bytes/request at 22 B) / size.

Endpoints (`src/main/java/org/acme/BodyResource.java`): `/body/uni` (returns `Uni`), `/body/nb` (`@NonBlocking`),
`/body/blk` (`@Blocking`), all bound to the same record.

Needs Linux, JDK 25, Maven, `h2load` (nghttp2), `taskset`; async-profiler only for allocation sites.

    ./bodies.sh
    mvn -q package
    $JAVA_HOME/bin/javac -d probe probe/Probe.java
    ASPROF=/path/to/asprof ./run.sh q '/body/uni /body/nb /body/blk' 30000 10000 8597 -- -jar target/quarkus-app/quarkus-run.jar

Per endpoint and body size: 30,000 warm-up requests, then two windows of 10,000 sequential requests on one connection
(`window=1` is the second), and the per-thread split. With a size instead of `0` as the 5th argument, an async-profiler
alloc profile (`--alloc 1 --total`, 5,000 requests) per endpoint is written to `out/`.

CPUs: app on 2-3, probe on 4, h2load on 5 (see `run.sh`). JVM flags: `-XX:+UseSerialGC -Xmx512m`.
