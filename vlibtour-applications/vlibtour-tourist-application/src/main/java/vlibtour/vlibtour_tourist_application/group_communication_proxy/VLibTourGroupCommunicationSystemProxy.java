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
package vlibtour.vlibtour_tourist_application.group_communication_proxy;

/**
 * The AMQP/RabbitMQ Proxy (for clients) of the VLibTour Group Communication
 * System.
 *
 * @author Denis Conan
 */

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;

import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

import vlibtour.vlibtour_common.GPSPosition;
import vlibtour.vlibtour_common.Position;
import vlibtour.vlibtour_lobby_room_api.InAMQPPartException;
import vlibtour.vlibtour_tourist_application.lobby_room_proxy.VLibTourLobbyRoomProxy;

/**
 * Proxy for the group communication system using RabbitMQ.
 * Handles message publishing and consumption for tourist applications.
 */
public class VLibTourGroupCommunicationSystemProxy {

	/**
	 * The number of connection retries.
	 */
	private static final int MAX_RETRIES = 30;

	/**
	 * The waiting time between connection attempts.
	 */
	private static final long WAIT_BEFORE_RETRYING = 2;

	/**
	 * The name of the exchange for group communication.
	 */
	private String exchangeName;

	/**
	 * The connection to the RabbitMQ broker.
	 */
	private Connection connection;

	/**
	 * The channel for producing and consuming.
	 */
	private Channel channel;

	/**
	 * The name of the queue for this consumer.
	 */
	private String queueName;

	/**
	 * The user identifier of this tourist application.
	 */
	private final String userId;

	/**
	 * The group communication system identifier.
	 */
	private final String groupId;

	/**
	 * The tour identifier.
	 */
	private final String tourId;

	/**
	 * Functional interface for handling received positions.
	 */

	/**
	 * Constructs a group communication proxy.
	 *
	 * @param userId  the user identifier
	 * @param tourId  the tour identifier
	 * @param groupId the group communication system identifier
	 * @throws InAMQPPartException if there's a problem in the AMQP part
	 * @throws IOException         if there are communication problems
	 * @throws TimeoutException    if the broker takes too long to connect to
	 */
	public VLibTourGroupCommunicationSystemProxy(final String userId, final String groupId, final String tourId)
			throws InAMQPPartException, IOException, TimeoutException {

		if (userId == null || userId.isEmpty()) {
			throw new IllegalArgumentException("userId cannot be null or empty");
		}
		
		if (groupId == null || groupId.isEmpty()) {
			throw new IllegalArgumentException("groupId cannot be null or empty");
		}
		if (tourId == null || tourId.isEmpty()) {
			throw new IllegalArgumentException("tourId cannot be null or empty");
		}

		this.userId = userId;
		this.groupId = groupId;
		this.tourId = tourId;

		// this.exchangeName = groupId;

		initializeConnection();
	}

	/**
	 * Initializes the connection to RabbitMQ using the URI provided
	 * by the Lobby Room Proxy (instead of hardcoded parameters).
	 *
	 * @throws IOException      if there are communication problems
	 * @throws TimeoutException if the broker takes too long to connect to
	 */
	private void initializeConnection() throws IOException, TimeoutException {
			int retries = 0;

			// The URI should have been obtained previously from the Lobby Room Proxy
			// Example: amqp://userId:password@hostname:port/vhost
			String uri = getConnectionUriFromLobbyRoom();

			while (connection == null && retries < MAX_RETRIES) {
					try {
							ConnectionFactory factory = new ConnectionFactory();
							factory.setUri(uri);

							connection = factory.newConnection();
							channel = connection.createChannel();

							System.out.println("[INFO] Connection and channel successfully initialized using URI: " + uri);
					} catch (Exception e) {
							retries++;
							System.err.println("[WARN] Failed to initialize RabbitMQ connection (attempt "
											+ retries + "): " + e.getMessage());
							if (retries < MAX_RETRIES) {
									try {
											Thread.sleep(WAIT_BEFORE_RETRYING * 1000);
									} catch (InterruptedException ignored) {}
							} else {
									throw new IOException("Exceeded maximum connection retries to RabbitMQ.", e);
							}
					}
			}

			// === Determine or reuse exchange name ===
			String metadataFile = "exchange_" + groupId + ".txt";
			java.io.File file = new java.io.File(metadataFile);
			if (file.exists()) {
					exchangeName = new String(java.nio.file.Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).trim();
					System.out.println("[INFO] Reusing existing exchange: " + exchangeName);
			} else {
					exchangeName = groupId + "_" + userId;
					java.nio.file.Files.write(file.toPath(), exchangeName.getBytes(StandardCharsets.UTF_8));
					System.out.println("[INFO] Created new exchange: " + exchangeName);
			}

			channel.exchangeDeclare(exchangeName, BuiltinExchangeType.TOPIC);

			queueName = tourId + "_" + userId;

			channel.queueBind(queueName, exchangeName, "*.all.location");
			channel.queueBind(queueName, exchangeName, "*." + userId + ".location");
			channel.queueBind(queueName, exchangeName, "*.all.identity");
			channel.queueBind(queueName, exchangeName, "*." + userId + ".identity");
			channel.queueBind(queueName, exchangeName, "*.all.poi");
			channel.queueBind(queueName, exchangeName, "*.all.completed");
	}

	/**
	 * This helper method simulates retrieving the connection URI from the
	 * Lobby Room Proxy (the real system would call createGroupAndJoinIt()).
	 */
	private String getConnectionUriFromLobbyRoom() {
			VLibTourLobbyRoomProxy lobby = new VLibTourLobbyRoomProxy();
			return lobby.createGroupAndJoinIt(userId, "password123", groupId);
	}


	/**
	 * Sets up the consumer for receiving messages from the group communication
	 * system.
	 *
	 * @param consumer the RabbitMQ consumer that will handle received messages
	 * @throws IOException if there are communication problems
	 */
	public void setConsumer(final com.rabbitmq.client.Consumer consumer) throws IOException {
		channel.basicConsume(queueName, true, consumer);
		System.out.println("[✓] " + userId + " started consuming messages");
	}

	/**
	 * Convenience method: Publish current position to all group members.
	 * KEPT: Makes it easier for tourist app to broadcast position.
	 *
	 * @param position the current position to broadcast
	 * @throws IOException if there are communication problems
	 */
	public void publishPosition(final Position position) throws IOException {
		// FIXED: Use .all. instead of .group.
		String routingKey = userId + ".all.location";
		String message = positionToMessage(position);

		channel.basicPublish(exchangeName, routingKey, null,
				message.getBytes(StandardCharsets.UTF_8));
		System.out.println("[→] " + userId + " broadcasted position: " + position.getName());
	}

	/**
	 * Convenience method: Announce identity (joined/left).
	 * KEPT: Useful for join/leave notifications.
	 *
	 * @param action the action to announce (e.g., "joined", "left")
	 * @throws IOException if there are communication problems
	 */
	public void publishIdentity(final String action) throws IOException {
		String routingKey = userId + ".all.identity";
		String message = userId + "|" + action;

		channel.basicPublish(exchangeName, routingKey, null,
				message.getBytes(StandardCharsets.UTF_8));
		System.out.println("[→] " + userId + " sent identity: " + action);
	}

	/**
	 * Generic publish method for any message type.
	 * KEPT: Allows flexibility for future features.
	 *
	 * @param routingKey the routing key for the message
	 * @param message    the message content to publish
	 * @throws IOException if there are communication problems
	 */
	public void publish(final String routingKey, final String message) throws IOException {
		channel.basicPublish(exchangeName, routingKey, null,
				message.getBytes(StandardCharsets.UTF_8));
		System.out.println("[→] " + userId + " sent: " + routingKey);
	}

	/**
	 * Helper: Convert Position to string format "name|lat|lon".
	 * KEPT: Standard format for position messages.
	 */
	private String positionToMessage(final Position position) {
		return position.getName() + "|" +
				position.getGpsPosition().getLatitude() + "|" +
				position.getGpsPosition().getLongitude();
	}

	/**
	 * Helper: Parse Position from message string.
	 * USEFUL: Can be static and used by tourist app in handleDelivery.
	 *
	 * @param message the message string in format "name|latitude|longitude"
	 * @return the parsed Position object, or null if parsing fails
	 */
	public static Position parsePosition(final String message) {
		try {
			String[] parts = message.split("\\|");
			if (parts.length >= 3) {
				String name = parts[0];
				double latitude = Double.parseDouble(parts[1]);
				double longitude = Double.parseDouble(parts[2]);
				// You'll need to create Position with proper constructor
				GPSPosition gpsPosition = new GPSPosition(latitude, longitude);
				// This is placeholder - adapt to your Position class
				return new Position(name, gpsPosition);

			}
		} catch (Exception e) {
			System.err.println("Error parsing position: " + e.getMessage());
		}
		return null;
	}

	/**
	 * Start consumption (compatibility method).
	 *
	 * @throws IOException if there are communication problems
	 */
	public void startConsumption() throws IOException {
		// Already handled in setConsumer(), but kept for API compatibility
		System.out.println("[✓] " + userId + " started consuming");
	}

	/**
	 * Close connection.
	 *
	 * @throws IOException      if there are communication problems
	 * @throws TimeoutException if closing takes too long
	 */
	public void close() throws IOException, TimeoutException {
		if (channel != null && channel.isOpen()) {
			channel.close();
		}
		if (connection != null && connection.isOpen()) {
			connection.close();
		}
		System.out.println("[✓] " + userId + " disconnected from group communication");
	}

	// Getters
	/**
	 * Gets the user identifier.
	 *
	 * @return the user identifier
	 */
	public String getUserId() {
		return userId;
	}

	/**
	 * Gets the group communication system identifier.
	 *
	 * @return the GCS identifier
	 */
	public String getGcsId() {
		return groupId;
	}

	public Channel getChannel() {
		return channel;
	}
}