// CHECKSTYLE:OFF
/**
This file is part of the course CSC5002.

Copyright (C) 2017-2023 Télécom SudParis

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

Initial developer(s): Denis Conan
Contributor(s):
 */
package vlibtour.vlibtour_visit_emulation_server;

import java.net.URI;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;
import vlibtour.vlibtour_common.ExampleOfAVisitWithTwoTourists;
import vlibtour.vlibtour_common.Position;

class VLibTourVisitEmulationServerIT {
	private static Client client;
	private static WebTarget service;

	@BeforeAll
	static void setUp() {
		client = ClientBuilder.newClient();
		URI uri = UriBuilder.fromUri(ExampleOfAVisitWithTwoTourists.BASE_URI_WEB_SERVER).build();
		service = client.target(uri);
	}

	@Test
	@Disabled // FIXME
	void testGetNextPOIPosition() {
		Response jsonResponse = service
				.path("visitemulation/getNextPOIPosition/" + ExampleOfAVisitWithTwoTourists.USER_ID_JOE).request()
				.accept(MediaType.APPLICATION_JSON).get();
		Assertions.assertNotNull(jsonResponse);
		Assertions.assertNotNull(jsonResponse.readEntity(Position.class));
	}

	@Test
	@Disabled // FIXME
	void testGetCurrentPosition() {
		Response jsonResponse = service
				.path("visitemulation/getCurrentPosition/" + ExampleOfAVisitWithTwoTourists.USER_ID_JOE).request()
				.accept(MediaType.APPLICATION_JSON).get();
		Assertions.assertNotNull(jsonResponse);
		Assertions.assertNotNull(jsonResponse.readEntity(Position.class));
	}

	@Test
	@Disabled // FIXME
	void testStepInCurrentPath() {
		Response jsonResponse = service
				.path("visitemulation/getCurrentPosition/" + ExampleOfAVisitWithTwoTourists.USER_ID_JOE).request()
				.accept(MediaType.APPLICATION_JSON).get();
		Assertions.assertNotNull(jsonResponse);
		Assertions.assertNotNull(jsonResponse.readEntity(Position.class));
		jsonResponse = service.path("visitemulation/stepInCurrentPath/" + ExampleOfAVisitWithTwoTourists.USER_ID_JOE)
				.request().accept(MediaType.APPLICATION_JSON).get();
		Assertions.assertNotNull(jsonResponse);
		Assertions.assertNotNull(jsonResponse.readEntity(Position.class));
	}

	@Test
	@Disabled // FIXME
	void testStepInVisit() {
		Response jsonResponse = service
				.path("visitemulation/getNextPOIPosition/" + ExampleOfAVisitWithTwoTourists.USER_ID_JOE).request()
				.accept(MediaType.APPLICATION_JSON).get();
		Assertions.assertNotNull(jsonResponse);
		Position positionNextPOI = jsonResponse.readEntity(Position.class);
		jsonResponse = service.path("visitemulation/stepInVisit/" + ExampleOfAVisitWithTwoTourists.USER_ID_JOE)
				.request().accept(MediaType.APPLICATION_JSON).get();
		Assertions.assertNotNull(jsonResponse);
		Position positionNewNextPOI = jsonResponse.readEntity(Position.class);
		Assertions.assertNotNull(positionNewNextPOI);
		Assertions.assertNotEquals(positionNextPOI, positionNewNextPOI);
	}

	@AfterAll
	static void tearDown() {
		if (client != null) {
			client.close();
		}
	}
}
