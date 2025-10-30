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
package vlibtour.vlibtour_lobby_room_proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URISyntaxException;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.http.client.Client;
import com.rabbitmq.http.client.ClientParameters;
import com.rabbitmq.http.client.domain.UserPermissions;

import vlibtour.vlibtour_tourist_application.lobby_room_proxy.VLibTourLobbyRoomProxy;

@TestMethodOrder(OrderAnnotation.class)
class VLibTourLobbyRoomProxyIT {

	private static Client c;
	private static final String HOST = "localhost";
	private static final int PORT = ConnectionFactory.DEFAULT_AMQP_PORT;

	// Test constants
	private static final String GROUP_ID_1 = "gcs-group-alpha";
	private static final String USER_ID_1 = "user-alpha";
	private static final String USER_ID_2 = "user-beta";

	@BeforeAll
	static void setUp() throws IOException, InterruptedException, URISyntaxException {
		// (1) the rabbitmq broker is already running with exchange "lobby-room"
		// (2) the lobby-room server is already started, connected to the same exchange,
		// and ready to receive messages

		// Initialize HTTP Client for verification (using default guest credentials)
		// Use "localhost" instead of "127.0.0.1" for maximum compatibility
		c = new Client(new ClientParameters().url("http://localhost:15672/api/").username("guest").password("guest"));

		// Increase the wait time to ensure the broker and server are fully started
		Thread.sleep(5000); // Wait 5 seconds
	}

	// ----------------------------------------------------------------------------------

	/**
	 * Test Case 1: An initiator creates a new GCS.
	 * This tests VLibTourLobbyRoomProxy calling createGCSAndJoinIt.
	 */
	@Test
	@Order(1)
	void testCreateGCSAsInitiator() throws Exception {
		String uri = null;
		VLibTourLobbyRoomProxy proxy = null; // Declare outside try for finally block access

		try {
			proxy = new VLibTourLobbyRoomProxy();
			// Call the proxy method to create a new GCS
			uri = proxy.createGCS(GROUP_ID_1, USER_ID_1, true);
		} finally {
			if (proxy != null) {
				proxy.close(); // Explicit close call
			}
		}

		assertNotNull(uri, "The AMQP URI should not be null after creating the GCS.");

		// 1. Verify URI format
		String expectedUri = String.format("amqp://%s:%s@%s:%d/%s", USER_ID_1, USER_ID_1, HOST, PORT, GROUP_ID_1);
		assertEquals(expectedUri, uri, "The returned URI format is incorrect.");

		// 2. Verify VHost existence using RabbitMQ HTTP API
		assertNotNull(c.getVhost(GROUP_ID_1), "VHost should be created by the server.");

		// 3. Verify User existence
		assertNotNull(c.getUser(USER_ID_1), "User should be created by the server.");

		// 4. Verify Permissions
		UserPermissions permissions = c.getPermissions(GROUP_ID_1, USER_ID_1);
		assertNotNull(permissions, "Permissions should be set for the user on the new VHost.");
		assertEquals(GROUP_ID_1, permissions.getVhost(), "Permission VHost mismatch.");
		assertTrue(
				permissions.getConfigure().equals(".*") && permissions.getWrite().equals(".*")
						&& permissions.getRead().equals(".*"),
				"User should have full permissions (.*) on the VHost.");
	}

	// ----------------------------------------------------------------------------------

	/**
	 * Test Case 2: A second user joins the previously created GCS.
	 * This tests VLibTourLobbyRoomProxy calling joinAGroup.
	 */
	@Test
	@Order(2)
	void testJoinExistingGCS() throws Exception {
		String uri = null;
		VLibTourLobbyRoomProxy proxy = null;

		// Ensure VHost and User 1 exist before proceeding (from Test 1)
		assertNotNull(c.getVhost(GROUP_ID_1), "Pre-condition: VHost must exist for joining.");

		try {
			proxy = new VLibTourLobbyRoomProxy();
			// Call the proxy method to join the existing GCS
			uri = proxy.createGCS(GROUP_ID_1, USER_ID_2, false);
		} finally {
			if (proxy != null) {
				proxy.close(); // Explicit close call
			}
		}

		assertNotNull(uri, "The AMQP URI should not be null after joining the GCS.");

		// 1. Verify URI format
		String expectedUri = String.format("amqp://%s:%s@%s:%d/%s", USER_ID_2, USER_ID_2, HOST, PORT, GROUP_ID_1);
		assertEquals(expectedUri, uri, "The returned URI format is incorrect.");

		// 2. Verify VHost existence (should still exist)
		assertNotNull(c.getVhost(GROUP_ID_1), "VHost should still exist.");

		// 3. Verify User 2 existence
		assertNotNull(c.getUser(USER_ID_2), "User 2 should be created by the server.");

		// 4. Verify Permissions for User 2
		UserPermissions permissions = c.getPermissions(GROUP_ID_1, USER_ID_2);
		assertNotNull(permissions, "Permissions should be set for the new user on the existing VHost.");
		assertEquals(GROUP_ID_1, permissions.getVhost(), "Permission VHost mismatch for user 2.");
		assertTrue(
				permissions.getConfigure().equals(".*") && permissions.getWrite().equals(".*")
						&& permissions.getRead().equals(".*"),
				"User 2 should have full permissions (.*) on the VHost.");
	}

	// ----------------------------------------------------------------------------------

	/**
	 * Test Case 3: Test resource cleanup using explicit try-finally.
	 * This explicitly tests the close() method implementation.
	 */
	@Test
	@Order(3)
	void testResourceCleanup() throws Exception {
		VLibTourLobbyRoomProxy proxy = null;
		try {
			proxy = new VLibTourLobbyRoomProxy();
			assertNotNull(proxy, "Proxy instance should be created successfully.");
		} finally {
			// The assertion is that this call should not throw an exception, indicating a
			// clean closure.
			if (proxy != null) {
				proxy.close();
			}
		}
	}

	// ----------------------------------------------------------------------------------

	@AfterAll
	static void tearDown() {
		// Clean up the created VHosts and Users to prevent interference with other
		// tests.
		// Note: HTTP API client uses guest/guest for these operations.
		try {
			if (c.getVhost(GROUP_ID_1) != null) {
				c.deleteVhost(GROUP_ID_1);
			}
		} catch (Exception e) {
			System.err.println("Cleanup failed for VHost " + GROUP_ID_1 + ": " + e.getMessage());
		}

		try {
			if (c.getUser(USER_ID_1) != null) {
				c.deleteUser(USER_ID_1);
			}
		} catch (Exception e) {
			System.err.println("Cleanup failed for User " + USER_ID_1 + ": " + e.getMessage());
		}

		try {
			if (c.getUser(USER_ID_2) != null) {
				c.deleteUser(USER_ID_2);
			}
		} catch (Exception e) {
			System.err.println("Cleanup failed for User " + USER_ID_2 + ": " + e.getMessage());
		}
	}
}