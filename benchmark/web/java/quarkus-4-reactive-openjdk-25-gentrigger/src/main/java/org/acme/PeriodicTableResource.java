package org.acme;

import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.resteasy.reactive.RestQuery;

@Path("/api/v1/periodic-table")
@Produces(MediaType.APPLICATION_JSON)
public class PeriodicTableResource {

    public record ElementResponse(String name, int number, int group) {
    }

    public record ShellsResponse(int[] shells) {
    }

    private final DataSourceClient dataSource;

    public PeriodicTableResource(@RestClient DataSourceClient dataSource) {
        this.dataSource = dataSource;
    }

    @GET
    @Path("/element")
    public Uni<ElementResponse> element(@RestQuery String symbol) {
        return dataSource.elements().map(table -> {
            Element element = table.get(symbol);
            return element == null ? null : new ElementResponse(element.name, element.number, element.group);
        });
    }

    @GET
    @Path("/shells")
    public Uni<ShellsResponse> shells(@RestQuery String symbol) {
        return dataSource.shells().map(table -> {
            int[] shells = table.get(symbol);
            return shells == null ? null : new ShellsResponse(shells);
        });
    }
}
