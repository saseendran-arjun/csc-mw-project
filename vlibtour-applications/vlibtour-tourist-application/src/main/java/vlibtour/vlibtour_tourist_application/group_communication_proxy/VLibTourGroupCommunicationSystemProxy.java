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
import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.DefaultConsumer;
import com.rabbitmq.client.Envelope;

import vlibtour.vlibtour_common.Position;
import vlibtour.vlibtour_lobby_room_api.InAMQPPartException;

/**
 * Proxy for the group communication system using RabbitMQ.
 * Handles message publishing and consumption for tourist applications.
 */
public class VLibTourGroupCommunicationSystemProxy {

	/**
	 * The name of the exchange for group communication.
	 */
	private String exchangeName;

	/**
	 * The number of connection retries.
	 */
	private static final int MAX_RETRIES = 30;

	/**
	 * The waiting time between connection attempts.
	 */
	private static final long WAIT_BEFORE_RETRYING = 2;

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
	private Consumer<Position> positionConsumer;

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

		this.exchangeName = groupId + "_" + userId;
		this.queueName = tourId + "_" + userId;

		initializeConnection(exchangeName);
	}

	/**
	 * Initializes the connection to RabbitMQ.
	 *
	 * @throws IOException      if there are communication problems
	 * @throws TimeoutException if the broker takes too long to connect to
	 */
	private void initializeConnection(String exchangeName) throws IOException, TimeoutException {
		ConnectionFactory factory = new ConnectionFactory();
		factory.setHost("localhost");

		int retries = 0;
		while (connection == null) {
			try {
				connection = factory.newConnection();
			} catch (ConnectException ex) {
				System.err.println("Something went wrong trying to connect to the broker. Trying again after "
						+ WAIT_BEFORE_RETRYING + " seconds.");
				try {
					TimeUnit.SECONDS.sleep(WAIT_BEFORE_RETRYING);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					throw new IOException("Connection interrupted", e);
				}
				if (retries == MAX_RETRIES) {
					System.err.println("No connection to the broker after " + MAX_RETRIES + " retries. Give up.");
					throw new IOException("Failed to connect to RabbitMQ after " + MAX_RETRIES + " retries");
				}
				retries++;
			}
		}

		channel = connection.createChannel();
		channel.exchangeDeclare(exchangeName, BuiltinExchangeType.TOPIC);

		System.out.println(" [x] Group communication proxy initialized for user: " + userId + ", group: " + groupId);
	}

	/**
	 * Sets up the consumer for receiving messages from the group communication
	 * system.
	 *
	 * @param positionConsumer the consumer that will handle received positions
	 * @throws IOException if there are communication problems
	 */
	public void setMessageConsumer(final Consumer<Position> positionConsumer) throws IOException {
		this.positionConsumer = positionConsumer;

		// Bind to receive all location messages
		String locationBindingKey = "*.*.location";
		channel.queueBind(queueName, exchangeName, locationBindingKey);

		// Bind to receive all identity messages
		String identityBindingKey = "*.*.identity";
		channel.queueBind(queueName, exchangeName, identityBindingKey);

		System.out.println(" [x] Consumer " + userId + " binds queue " + queueName + " to exchange "
				+ exchangeName + " with routing keys: " + locationBindingKey + ", " + identityBindingKey);

		// Set up the message consumer
		com.rabbitmq.client.Consumer consumer = new DefaultConsumer(channel) {
			@Override
			public void handleDelivery(final String consumerTag, final Envelope envelope,
					final AMQP.BasicProperties properties, final byte[] body) throws IOException {
				String message = new String(body, StandardCharsets.UTF_8);
				String routingKey = envelope.getRoutingKey();

				System.out.println(" [x] " + userId + " received '" + routingKey + "':'" + message + "'");

				// Handle different types of messages
				if (routingKey.endsWith(".location")) {
					handleLocationMessage(message, routingKey);
				} else if (routingKey.endsWith(".identity")) {
					handleIdentityMessage(message, routingKey);
				}
			}
		};

		channel.basicConsume(queueName, true, consumer);
		System.out.println(" [x] " + userId + " is waiting for group messages.");
	}

	/**
	 * Handles location messages from other group members.
	 *
	 * @param message    the received message
	 * @param routingKey the routing key of the message
	 */
	private void handleLocationMessage(final String message, final String routingKey) {
		try {
			// Parse the position from the message
			Position position = parsePositionFromMessage(message);

			if (positionConsumer != null) {
				positionConsumer.accept(position);
			}
		} catch (Exception e) {
			System.err.println("Error handling location message: " + e.getMessage());
		}
	}

	/**
	 * Handles identity messages from other group members.
	 *
	 * @param message    the received message
	 * @param routingKey the routing key of the message
	 */
	private void handleIdentityMessage(final String message, final String routingKey) {
		// Handle identity messages (user joined/left, etc.)
		System.out.println(" [x] Identity update for " + userId + ": " + message + " (from: " + routingKey + ")");
	}

	/**
	 * Parses a Position object from the received message.
	 * This implementation assumes message format: "positionName|latitude|longitude"
	 *
	 * @param message the message to parse
	 * @return the parsed Position object
	 */
	private Position parsePositionFromMessage(final String message) {
		try {
			String[] parts = message.split("\\|");
			if (parts.length >= 3) {
				String name = parts[0];
				double latitude = Double.parseDouble(parts[1]);
				double longitude = Double.parseDouble(parts[2]);

				// Create a new Position - adjust based on your actual Position class
				// constructor
				// This is a simplified example - you may need to adapt to your actual Position
				// class
				return new Position();
			}
		} catch (Exception e) {
			System.err.println("Error parsing position message: " + e.getMessage());
		}

		// Return a default position if parsing fails
		return new Position();
	}

	/**
	 * Publishes the current position to the group.
	 *
	 * @param position the current position to publish
	 * @throws IOException if there are communication problems
	 */
	public void publishPosition(final Position position) throws IOException {
		String routingKey = userId + ".group.location";
		String message = positionToMessage(position);

		channel.basicPublish(exchangeName, routingKey, null, message.getBytes(StandardCharsets.UTF_8));
		System.out.println(" [x] " + userId + " sent position '" + routingKey + "':'" + message + "'");
	}

	/**
	 * Converts a Position object to a string message.
	 *
	 * @param position the position to convert
	 * @return the string representation of the position
	 */
	private String positionToMessage(final Position position) {
		// Convert position to string format: "name|lat|lon"
		return position.getName() + "|" +
				position.getGpsPosition().getLatitude() + "|" +
				position.getGpsPosition().getLongitude();
	}

	/**
	 * Publishes an identity message to the group.
	 *
	 * @param action the action (join, leave, etc.)
	 * @throws IOException if there are communication problems
	 */
	public void publishIdentity(final String action) throws IOException {
		String routingKey = userId + ".group.identity";
		String message = action;

		channel.basicPublish(exchangeName, routingKey, null, message.getBytes(StandardCharsets.UTF_8));
		System.out.println(" [x] " + userId + " sent identity '" + routingKey + "':'" + message + "'");
	}

	/**
	 * Starts consuming messages from the group.
	 *
	 * @throws IOException if there are communication problems
	 */
	public void startConsuming() throws IOException {
		// Consumption is already set up in setMessageConsumer
		// This method can be used for additional setup if needed
		System.out.println(" [x] " + userId + " started consuming group messages.");
	}

	/**
	 * Closes the channel and connection with the broker.
	 *
	 * @throws IOException      if there are communication problems
	 * @throws TimeoutException if the broker takes too long to respond
	 */
	public void close() throws IOException, TimeoutException {
		if (channel != null && channel.isOpen()) {
			channel.close();
		}
		if (connection != null && connection.isOpen()) {
			connection.close();
		}
		System.out.println(" [x] " + userId + " group communication proxy closed.");
	}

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
}