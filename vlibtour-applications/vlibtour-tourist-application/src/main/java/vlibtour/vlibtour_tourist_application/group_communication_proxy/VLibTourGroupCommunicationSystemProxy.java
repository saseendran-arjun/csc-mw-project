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

import java.io.IOException;
import java.net.ConnectException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.Consumer;

/**
 * The AMQP/RabbitMQ Proxy (for clients) of the VLibTour Group Communication
 * System.
 *
 * @author Denis Conan
 */
public class VLibTourGroupCommunicationSystemProxy {
	// TODO: implement a proxy for a client. Haven't finished yet.

	/**
	 * the number of connection retries.
	 */
	public static final int MAX_RETRIES = 30;
	/**
	 * the waiting time between to connection tentatives.
	 */
	public static final long WAIT_BEFORE_RETRYING = 2;
	/**
	 * the connection to the RabbitMQ broker.
	 */
	private Connection connection;
	/**
	 * the channel for producing.
	 */
	private Channel channel;

	// Constructor
	public VLibTourGroupCommunicationSystemProxy(String groupId, String tourId, String userId)
			throws IOException, TimeoutException {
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
				}
				if (retries == MAX_RETRIES) {
					System.err.println("No connection to the broker after " + MAX_RETRIES + " retries. Give up.");
					System.exit(1);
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
	 * closes the channel and the connection with the broker.
	 *
	 * @throws IOException      communication problem.
	 * @throws TimeoutException broker to long to communicate with.
	 */
	public void close() throws IOException, TimeoutException {
		channel.close();
		connection.close();
	}
}
