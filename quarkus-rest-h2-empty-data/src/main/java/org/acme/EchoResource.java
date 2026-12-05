package org.acme;

import java.util.zip.CRC32;

import io.smallrye.common.annotation.Blocking;
import io.smallrye.mutiny.Uni;
import io.vertx.core.http.HttpServerRequest;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;

@Path("/echo")
@Consumes("text/plain")
@Produces("text/plain")
public class EchoResource {

    static String describe(HttpServerRequest req, byte[] b) {
        CRC32 crc = new CRC32();
        crc.update(b);
        String s = new String(b, java.nio.charset.StandardCharsets.ISO_8859_1);
        String shown = s.length() <= 40 ? s : s.substring(0, 12) + "..." + s.substring(s.length() - 12);
        return req.version() + " len=" + b.length + " crc=" + Long.toHexString(crc.getValue()) + " body=" + shown
                + " thread=" + Thread.currentThread().getName();
    }

    @POST
    @Path("/blk")
    @Blocking
    public String blk(String body, @Context HttpServerRequest req) {
        return describe(req, body.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
    }

    @POST
    @Path("/uni")
    public Uni<String> uni(String body, @Context HttpServerRequest req) {
        return Uni.createFrom().item(describe(req, body.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1)));
    }

    @POST
    @Path("/unibytes")
    public Uni<String> uniBytes(byte[] body, @Context HttpServerRequest req) {
        return Uni.createFrom().item(describe(req, body));
    }
}
