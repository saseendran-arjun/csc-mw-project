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
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

import vlibtour.vlibtour_common.Position;
import vlibtour.vlibtour_lobby_room_api.InAMQPPartException;

/**
 * Proxy for the group communication system using RabbitMQ.
 * Handles message publishing and consumption for tourist applications.
 */
public class VLibTourGroupCommunicationSystemProxy {
	// TODO: implement a proxy for a client. Haven't finished yet.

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
	 * the consumer.
	 */
	private Consumer consumer;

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
		channel.exchangeDeclare(groupId + "_" + userId, BuiltinExchangeType.TOPIC);
	}

	/**
	 * A client publishes a message with a given routing key -> location to the
	 * group
	 *
	 * @throws IOException communication problem with the broker.
	 */
	public void publish(String groupId, String userID) throws IOException {
		// TODO: implement the method. Haven't finished yet.

	}

	public void setConsumer(Consumer consumer) {
		// TODO: implement the method. Haven't finished yet.

	}

	public void startConsumption() {
		// TODO: implement the method. Haven't finished yet.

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