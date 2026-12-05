package org.acme;

import io.smallrye.common.annotation.Blocking;
import io.smallrye.common.annotation.NonBlocking;
import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/body")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.TEXT_PLAIN)
public class BodyResource {

    public record Item(long id, String name) {
    }

    @POST
    @Path("/uni")
    public Uni<String> uni(Item item) {
        return Uni.createFrom().item(item.name());
    }

    @POST
    @Path("/nb")
    @NonBlocking
    public String nb(Item item) {
        return item.name();
    }

    @POST
    @Path("/blk")
    @Blocking
    public String blk(Item item) {
        return item.name();
    }
}
