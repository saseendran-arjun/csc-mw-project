/**
This file is part of the course CSC5002.

Copyright (C) 2019-2023 Télécom SudParis

This is free software: you can redistribute it and/or modify
it under the terms of the GNU Lesser General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This software platform is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU Lesser General Public License for more details.

You should have received a copy of the GNU Lesser General Public License
along with the muDEBS platform. If not, see <http://www.gnu.org/licenses/>.

Initial developer(s): Chantal Taconet and Denis Conan
Contributor(s):
 */
package vlibtour.vlibtour_tourist_application.visit_emulation_proxy;

import java.net.URI;

import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.MediaType;
import vlibtour.vlibtour_common.ExampleOfAVisitWithTwoTourists;
import vlibtour.vlibtour_common.Position;
import vlibtour.vlibtour_visit_emulation_api.VisitEmulationService;

/**
 * The REST Proxy (for clients) of the VLibTour Visit Emulation Server.
 */
public final class VisitEmulationProxy implements VisitEmulationService {

    private final Client client;
    private final WebTarget service;

    /**
     * Constructs the REST proxy.
     */
    public VisitEmulationProxy() {
        // Create the client
        client = ClientBuilder.newClient();

        // Build the base URI from the shared constant
        URI baseUri = URI.create(ExampleOfAVisitWithTwoTourists.BASE_URI_WEB_SERVER);

        // Create a WebTarget for the Visit Emulation service
        service = client.target(baseUri);
    }

    /**
     * Gets the position of the next POI to visit.
     */
    @Override
    public synchronized Position getNextPOIPosition(final String user) {
        return service.path("visitemulation/getNextPOIPosition/" + user)
                .request(MediaType.APPLICATION_JSON)
                .get(Position.class);
    }

    /**
     * Gets the current position of a user.
     */
    @Override
    public synchronized Position getCurrentPosition(final String user) {
        return service.path("visitemulation/getCurrentPosition/" + user)
                .request(MediaType.APPLICATION_JSON)
                .get(Position.class);
    }

    /**
     * Steps to the next position in the current path.
     */
    @Override
    public synchronized Position stepInCurrentPath(final String user) {
        return service.path("visitemulation/stepInCurrentPath/" + user)
                .request(MediaType.APPLICATION_JSON)
                .get(Position.class);
    }

    /**
     * Steps to the next POI in the visit.
     */
    @Override
    public synchronized Position stepInVisit(final String user) {
        return service.path("visitemulation/stepInVisit/" + user)
                .request(MediaType.APPLICATION_JSON)
                .get(Position.class);
    }

    /**
     * Closes the client.
     */
    //@Override
    public void close() {
        if (client != null) {
            client.close();
        }
    }
}
