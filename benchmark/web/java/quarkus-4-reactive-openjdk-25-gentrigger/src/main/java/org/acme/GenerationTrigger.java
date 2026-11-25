package org.acme;

import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;

/**
 * REPRODUCER ONLY (not part of the benchmark submission). Quarkus generates reflection-free deserializers only for
 * the request bodies of server @POST/@PUT/@PATCH methods. These endpoints exist only to make it generate them for
 * the types the REST client reads; the shared ObjectMapper then uses them for the client responses too.
 */
@Path("/__generation-trigger")
public class GenerationTrigger {

    @POST
    @Path("/elements")
    public void elements(ElementTable table) {
    }

    @POST
    @Path("/shells")
    public void shells(ShellsTable table) {
    }
}
