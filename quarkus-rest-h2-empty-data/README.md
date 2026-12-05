# Quarkus REST: an empty HTTP/2 DATA frame truncates the request body

HTTP/2 allows an empty DATA frame without END_STREAM in the middle of a request body. Vert.x delivers it to
`request.handler` as an empty buffer; Quarkus REST's `VertxInputStream` treats it as the end of the body.

Quarkus 4.0.0.CR1, h2c with prior knowledge (no extra config). `client/RawH2Client.java` is a JDK-only client that writes
the frames itself (Netty's HTTP/2 encoder drops empty non-terminal DATA frames, so it can't be used here).

    mvn package -DskipTests
    java -jar target/quarkus-app/quarkus-run.jar      # listens on 127.0.0.1:5077

    # args: <port> <path> <empty|control> <part1Len> <part2Len> <runs> <delayMs> [log]
    java client/RawH2Client.java 5077 /echo/blk control 3 3 20 0         # 20x len=6  body=AAABBB
    java client/RawH2Client.java 5077 /echo/blk empty   3 3 20 0 log     # 20x len=3  body=AAA
    java client/RawH2Client.java 5077 /echo/uni control 12000 3000 20 0  # 20x len=15000
    java client/RawH2Client.java 5077 /echo/uni empty   12000 3000 20 0  # 20x len=12000

`empty` sends DATA(part1), DATA(length 0, no END_STREAM), DATA(part2, END_STREAM); `control` omits the empty frame.
