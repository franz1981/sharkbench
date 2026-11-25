package org.acme;

import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@Path("/")
@RegisterRestClient(configKey = "element-api")
@Produces(MediaType.APPLICATION_JSON)
public interface DataSourceClient {

    @GET
    @Path("/element.json")
    Uni<ElementTable> elements();

    @GET
    @Path("/shells.json")
    Uni<ShellsTable> shells();
}
