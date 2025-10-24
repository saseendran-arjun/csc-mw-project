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
import java.util.List;
import java.util.concurrent.TimeoutException;

import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.Consumer;

import vlibtour.vlibtour_lobby_room_api.InAMQPPartException;

/**
 * Pure AMQP proxy for the VLibTour Group Communication System.
 * All application logic belongs in VLibTourVisitTouristApplication.
 * 
 * @author Denis Conan
 */
public class VLibTourGroupCommunicationSystemProxy {

	/**
	 * The name of the exchange for group communication.
	 * This comes from the lobby room (e.g., "Dalton_Avrel").
	 */
	private final String exchangeName;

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
	 * Format: tourId_userId (e.g., "ParisBigTour_Avrel")
	 */
	private String queueName;

	/**
	 * The consumer set by the application.
	 */
	private Consumer consumer;

	/**
	 * Constructs a group communication proxy.
	 * 
	 * The application must first:
	 * 1. Create VLibTourLobbyRoomProxy
	 * 2. Call createGroupAndJoinIt() or joinGroup()
	 * 3. Get GCSInfo (containing exchangeName and URI)
	 * 4. Pass that info to this constructor
	 * 
	 * Then this proxy:
	 * 1. Connects to RabbitMQ using the URI
	 * 2. Declares the exchange (idempotent operation)
	 * 3. Declares a queue with name: tourId_userId
	 * 
	 * Application must then:
	 * 1. Call bindQueue() for each routing pattern
	 * 2. Call setConsumer() with a DefaultConsumer
	 * 3. Call startConsumption() when ready
	 *
	 * @param uri    the RabbitMQ connection URI with authentication
	 *               (e.g., "amqp://Avrel:pass123@localhost:5672/Dalton")
	 * @param tourId the tour identifier (e.g., "ParisBigTour")
	 * @param userId the user identifier (e.g., "Avrel")
	 * @throws InAMQPPartException if there's a problem in the AMQP part
	 * @throws IOException         if there are communication problems
	 * @throws TimeoutException    if the broker takes too long to connect to
	 */
	public VLibTourGroupCommunicationSystemProxy(
			final String uri,
			final String tourId,
			final String userId)
			throws InAMQPPartException, IOException, TimeoutException {

		if (uri == null || uri.isEmpty()) {
			throw new IllegalArgumentException("uri cannot be null or empty");
		}
		if (tourId == null || tourId.isEmpty()) {
			throw new IllegalArgumentException("exchangeName cannot be null or empty");
		}
		if (userId == null || userId.isEmpty()) {
			throw new IllegalArgumentException("queueName cannot be null or empty");
		}
		this.exchangeName = tourId;
		this.queueName = userId;

		initializeConnection(uri);
	}

	/**
	 * Initializes the connection to RabbitMQ using the URI from lobby room.
	 *
	 * @param uri the RabbitMQ connection URI
	 * @throws IOException      if there are communication problems
	 * @throws TimeoutException if the broker takes too long to connect to
	 */
	private void initializeConnection(String uri) throws IOException, TimeoutException {
		try {
			ConnectionFactory factory = new ConnectionFactory();
			factory.setUri(uri); // This sets host, port, vhost, username, password

			connection = factory.newConnection();
			channel = connection.createChannel();

			// Declare exchange (in the virtual host)
			channel.exchangeDeclare(exchangeName, BuiltinExchangeType.TOPIC);

			// Declare queue (in the virtual host)
			channel.queueDeclare(queueName, false, false, false, null);

			System.out.println("[✓] AMQP connection established with authentication");
			System.out.println("    Exchange: " + exchangeName);
			System.out.println("    Queue: " + queueName);

		} catch (Exception e) {
			throw new IOException("Failed to connect to RabbitMQ: " + e.getMessage(), e);
		}
	}

	/**
	 * Binds the queue to the exchange with the specified routing pattern.
	 * 
	 * Based on diagram, typical patterns are:
	 * - "*.all.#" - receive all broadcasts
	 * - "*.tourId_userId.#" - receive messages addressed to this user
	 *
	 * @param bindingKey the routing pattern to bind
	 * @throws IOException if there are communication problems
	 */
	public void bindQueue(final String bindingKey) throws IOException {
		if (channel == null || queueName == null) {
			throw new IllegalStateException("Connection not initialized");
		}

		channel.queueBind(queueName, exchangeName, bindingKey);
		System.out.println("[✓] Queue bound to pattern: " + bindingKey);
	}

	/**
	 * Binds the queue to multiple routing patterns.
	 *
	 * @param bindingKeys list of routing patterns to bind
	 * @throws IOException if there are communication problems
	 */
	public void bindQueue(final List<String> bindingKeys) throws IOException {
		for (String bindingKey : bindingKeys) {
			bindQueue(bindingKey);
		}
	}

	/**
	 * Sets the consumer - does NOT start consuming yet.
	 *
	 * @param consumer the RabbitMQ consumer (created by application)
	 */
	public void setConsumer(final Consumer consumer) {
		if (this.consumer != null) {
			throw new IllegalStateException("Consumer already set");
		}
		this.consumer = consumer;
		System.out.println("[✓] Consumer registered");
	}

	/**
	 * Explicitly starts consumption.
	 * Must be called AFTER setConsumer() and bindings are complete.
	 *
	 * @throws IOException if there are communication problems
	 */
	public void startConsumption() throws IOException {
		if (consumer == null) {
			throw new IllegalStateException("Consumer must be set before starting consumption");
		}
		if (channel == null) {
			throw new IllegalStateException("Connection not initialized");
		}

		channel.basicConsume(queueName, true, consumer);
		System.out.println("[✓] Started consuming messages");
	}

	/**
	 * Generic publish method.
	 * Routing key format from diagram: source.addressee.msgType
	 * 
	 * Examples:
	 * - "Avrel.all.location" - broadcast position to all
	 * - "Avrel.ParisBigTour_Joe.location" - send position to Joe
	 *
	 * @param routingKey the routing key
	 * @param message    the message content
	 * @throws IOException if there are communication problems
	 */
	public void publish(final String routingKey, final String message) throws IOException {
		if (channel == null) {
			throw new IllegalStateException("Connection not initialized");
		}

		channel.basicPublish(
				exchangeName,
				routingKey,
				null,
				message.getBytes(StandardCharsets.UTF_8));
	}

	/**
	 * Closes the connection to RabbitMQ.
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
		System.out.println("[✓] AMQP connection closed");
	}

	/**
	 * Gets the queue name.
	 *
	 * @return the queue name
	 */
	public String getQueueName() {
		return queueName;
	}

	/**
	 * Gets the exchange name.
	 *
	 * @return the exchange name
	 */
	public String getExchangeName() {
		return exchangeName;
	}

	/**
	 * Gets the channel (needed for DefaultConsumer).
	 *
	 * @return the channel
	 */
	public Channel getChannel() {
		return channel;
	}
}