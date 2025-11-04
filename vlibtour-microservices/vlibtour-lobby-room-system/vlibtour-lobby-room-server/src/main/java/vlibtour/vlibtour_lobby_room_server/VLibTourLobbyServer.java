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

import java.io.IOException;
import java.net.ConnectException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.tools.jsonrpc.JsonRpcServer;

import vlibtour.vlibtour_lobby_room_api.VLibTourLobbyService;

/**
 * The lobby room server implementation.
 */
public final class VLibTourLobbyServer implements Runnable, VLibTourLobbyService {
	/**
	 * Maximum number of connection retries.
	 */
	private static final int MAX_RETRIES = 5;
	/**
	 * Wait time in seconds before retrying connection.
	 */
	private static final int WAIT_BEFORE_RETRYING = 2;
	/**
	 * the connection to the RabbitMQ broker.
	 */
	private Connection connection;
	/**
	 * the channel for consuming and producing.
	 */
	private Channel channel;
	/**
	 * the RabbitMQ JSON RPC server.
	 */
	private JsonRpcServer rpcServer;

	/**
	 * Constructor of the lobby room server.
	 * 
	 * @throws IOException      communication problems.
	 * @throws TimeoutException broker too long to connect to.
	 */
	public VLibTourLobbyServer() throws IOException, TimeoutException {
		ConnectionFactory factory = new ConnectionFactory();
		factory.setHost("localhost");

		// Retry logic for connecting to the broker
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

		// Create channel and declare exchange
		channel = connection.createChannel();
		channel.exchangeDeclare(EXCHANGE_NAME, "direct");

		// Create queue and bind it to the exchange
		String queueName = channel.queueDeclare().getQueue();
		channel.queueBind(queueName, EXCHANGE_NAME, BINDING_KEY);

		System.out.println(" [✓] VLibTourLobbyServer is awaiting RPC requests");

		// Create the JSON RPC server stub
		rpcServer = new JsonRpcServer(channel, queueName, VLibTourLobbyService.class, this);
	}

	@Override
	public void run() {
		try {
			rpcServer.mainloop();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	/**
	 * Closes the channel and the connection with the broker.
	 * 
	 * @throws IOException      communication problem.
	 * @throws TimeoutException broker too long to communicate with.
	 */
	public void close() throws IOException, TimeoutException {
		if (rpcServer != null) {
			rpcServer.terminateMainloop();
			rpcServer.close();
		}
		if (channel != null) {
			channel.close();
		}
		if (connection != null) {
			connection.close();
		}
	}

	@Override
	public String createGCSAndJoinIt(String gcsId, String userId) {
		System.out.println(" [.] Creating group communication system: " + gcsId + " for user: " + userId);

		try {
			// Create virtual host
			new ProcessBuilder("docker", "exec", "rabbitmq", "rabbitmqctl", "add_vhost", gcsId)
					.inheritIO().start().waitFor();

			// Add user
			new ProcessBuilder("docker", "exec", "rabbitmq", "rabbitmqctl", "add_user", userId, userId)
					.inheritIO().start().waitFor();

			// Set permissions for the user on the virtual host
			new ProcessBuilder("docker", "exec", "rabbitmq", "rabbitmqctl", "set_permissions",
					"-p", gcsId, userId, ".*", ".*", ".*")
					.inheritIO().start().waitFor();

			// Return the connection URL with embedded credentials
			String url = "amqp://" + userId + ":" + userId + "@localhost:5672/" + gcsId;
			System.out.println(" [x] Group created and joined. URL: " + url);
			return url;

		} catch (IOException | InterruptedException e) {
			e.printStackTrace();
			return null;
		}
	}

	@Override
	public String joinAGroup(String gcsId, String userId) {
		System.out.println(" [.] Joining group communication system: " + gcsId + " for user: " + userId);

		try {
			// Add user (virtual host already exists)
			new ProcessBuilder("docker", "exec", "rabbitmq", "rabbitmqctl", "add_user", userId, userId)
					.inheritIO().start().waitFor();

			// Set permissions for the user on the virtual host
			new ProcessBuilder("docker", "exec", "rabbitmq", "rabbitmqctl", "set_permissions",
					"-p", gcsId, userId, ".*", ".*", ".*")
					.inheritIO().start().waitFor();

			// Return the connection URL with embedded credentials
			String url = "amqp://" + userId + ":" + userId + "@localhost:5672/" + gcsId;
			System.out.println(" [x] Group joined. URL: " + url);
			return url;

		} catch (IOException | InterruptedException e) {
			e.printStackTrace();
			return null;
		}
	}

	/**
	 * The main method to start the lobby room server.
	 * 
	 * @param argv command line arguments (not used).
	 * @throws Exception communication problem with the broker.
	 */
	public static void main(final String[] argv) throws Exception {
		VLibTourLobbyServer lobbyServer = new VLibTourLobbyServer();
		Thread serverThread = new Thread(lobbyServer);
		serverThread.start();
	}
}