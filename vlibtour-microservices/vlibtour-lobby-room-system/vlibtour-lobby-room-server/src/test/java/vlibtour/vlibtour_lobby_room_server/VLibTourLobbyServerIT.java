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
package vlibtour.vlibtour_lobby_room_server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

/**
 * Integration tests for VLibTourLobbyServer
 */
class VLibTourLobbyServerIT {

	private VLibTourLobbyServer server;
	private Thread serverThread;
	private Connection connection;
	private Channel channel;

	@BeforeEach
	void setUp() throws IOException, TimeoutException, InterruptedException {
		// Start the lobby server in a separate thread
		server = new VLibTourLobbyServer();
		serverThread = new Thread(server);
		serverThread.start();

		// Give the server time to start
		Thread.sleep(2000);

		// Set up client connection for testing
		ConnectionFactory factory = new ConnectionFactory();
		factory.setHost("localhost");
		connection = factory.newConnection();
		channel = connection.createChannel();
	}

	@AfterEach
	void tearDown() throws IOException, TimeoutException {
		if (server != null) {
			server.close();
		}
		if (serverThread != null && serverThread.isAlive()) {
			serverThread.interrupt();
		}
		if (channel != null && channel.isOpen()) {
			channel.close();
		}
		if (connection != null && connection.isOpen()) {
			connection.close();
		}

		// Clean up test virtual hosts and users
		cleanupTestResources();
	}

	/**
	 * Clean up test virtual hosts and users created during tests
	 */
	private void cleanupTestResources() {
		String[] testVHosts = { "testGroup1", "testGroup2", "testGroup3" };
		String[] testUsers = { "testUser1", "testUser2", "testUser3", "testJoiner1" };

		try {
			for (String vhost : testVHosts) {
				new ProcessBuilder("docker", "exec", "rabbitmq", "rabbitmqctl", "delete_vhost", vhost)
						.start().waitFor();
			}

			for (String user : testUsers) {
				new ProcessBuilder("docker", "exec", "rabbitmq", "rabbitmqctl", "delete_user", user)
						.start().waitFor();
			}
		} catch (IOException | InterruptedException e) {
			System.err.println("Warning: Cleanup failed: " + e.getMessage());
		}
	}

	@Test
	@Timeout(30) // 30 seconds timeout
	void testCreateGCSAndJoinIt_Success() {
		// Given
		String groupId = "testGroup1";
		String userId = "testUser1";

		// When
		String result = server.createGCSAndJoinIt(groupId, userId);

		// Then
		assertNotNull(result, "Result should not be null");
		assertTrue(result.contains("amqp://"), "Should return AMQP URL");
		assertTrue(result.contains(userId), "URL should contain userId");
		assertTrue(result.contains(groupId), "URL should contain groupId");
		assertEquals("amqp://testUser1:testUser1@localhost:5672/testGroup1", result);
	}

	@Test
	@Timeout(30)
	void testJoinAGroup_Success() {
		// Given - First create a group
		String groupId = "testGroup2";
		String creatorId = "testUser2";
		server.createGCSAndJoinIt(groupId, creatorId);

		// When - Then join the group
		String joinerId = "testJoiner1";
		String result = server.joinAGroup(groupId, joinerId);

		// Then
		assertNotNull(result, "Result should not be null");
		assertTrue(result.contains("amqp://"), "Should return AMQP URL");
		assertTrue(result.contains(joinerId), "URL should contain joiner userId");
		assertTrue(result.contains(groupId), "URL should contain groupId");
		assertEquals("amqp://testJoiner1:testJoiner1@localhost:5672/testGroup2", result);
	}

	@Test
	@Timeout(30)
	void testCreateGCSAndJoinIt_DuplicateUser() {
		// Given
		String groupId = "testGroup3";
		String userId = "testUser3";

		// When - Create first time
		String firstResult = server.createGCSAndJoinIt(groupId, userId);
		assertNotNull(firstResult);

		// When - Try to create again with same user (should work due to assumption)
		String secondResult = server.createGCSAndJoinIt(groupId, userId);

		// Then - Both should return valid URLs (based on the assumption in the
		// interface)
		assertNotNull(secondResult, "Duplicate user should still return URL based on interface assumption");
	}

	@Test
	@Timeout(30)
	void testJoinAGroup_NonExistentGroup() {
		// Given
		String nonExistentGroup = "nonExistentGroup";
		String userId = "testUserNonExistent";

		// When
		String result = server.joinAGroup(nonExistentGroup, userId);

		// Then - The method should still attempt to create user and set permissions
		// RabbitMQ will allow setting permissions on non-existent vhost, but connection
		// will fail later
		assertNotNull(result, "Should still return URL even for non-existent group");
		assertTrue(result.contains(nonExistentGroup));
	}

	@Test
	@Timeout(30)
	void testServerInitialization() {
		// Given/When - Server is initialized in @BeforeEach

		// Then - Server should be running and responsive
		assertNotNull(server, "Server should be initialized");
		assertTrue(serverThread.isAlive(), "Server thread should be running");

		// Test that server can process a simple request
		String result = server.createGCSAndJoinIt("testInit", "testInitUser");
		assertNotNull(result);
	}

	@Test
	@Timeout(30)
	void testMultipleGroupsCreation() {
		// Given
		String group1 = "multiGroup1";
		String group2 = "multiGroup2";
		String user1 = "multiUser1";
		String user2 = "multiUser2";

		// When
		String result1 = server.createGCSAndJoinIt(group1, user1);
		String result2 = server.createGCSAndJoinIt(group2, user2);

		// Then
		assertNotNull(result1);
		assertNotNull(result2);
		assertTrue(result1.contains(group1));
		assertTrue(result2.contains(group2));
		assertNotEquals(result1, result2, "Different groups should have different URLs");
	}

	@Test
	@Timeout(30)
	void testURLFormat() {
		// Given
		String groupId = "urlTestGroup";
		String userId = "urlTestUser";

		// When
		String result = server.createGCSAndJoinIt(groupId, userId);

		// Then - Verify URL components
		assertTrue(result.startsWith("amqp://"));
		assertTrue(result.contains(userId + ":" + userId)); // username:password
		assertTrue(result.contains("@localhost:5672/"));
		assertTrue(result.endsWith(groupId));
	}

	@Test
	@Timeout(30)
	void testConcurrentRequests() throws InterruptedException {
		// Given
		String groupId = "concurrentGroup";
		String[] users = { "concurrentUser1", "concurrentUser2", "concurrentUser3" };

		// When - Execute requests in separate threads
		Thread[] threads = new Thread[users.length];
		String[] results = new String[users.length];

		for (int i = 0; i < users.length; i++) {
			final int index = i;
			threads[i] = new Thread(() -> {
				if (index == 0) {
					results[index] = server.createGCSAndJoinIt(groupId, users[index]);
				} else {
					results[index] = server.joinAGroup(groupId, users[index]);
				}
			});
			threads[i].start();
		}

		// Wait for all threads to complete
		for (Thread thread : threads) {
			thread.join(5000); // 5 second timeout per thread
		}

		// Then - All requests should complete successfully
		for (int i = 0; i < users.length; i++) {
			assertNotNull(results[i], "Result for user " + users[i] + " should not be null");
			assertTrue(results[i].contains(users[i]));
			assertTrue(results[i].contains(groupId));
		}
	}
}