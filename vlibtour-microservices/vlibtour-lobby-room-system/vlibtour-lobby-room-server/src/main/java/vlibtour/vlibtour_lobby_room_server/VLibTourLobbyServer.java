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

import vlibtour.vlibtour_lobby_room_api.InAMQPPartException;
import vlibtour.vlibtour_lobby_room_api.VLibTourLobbyService;

/**
 * This class implements the VLibTour lobby room service. This is the entry
 * point of the system for the clients when they want to start a tour.
 * <p>
 * When launched in its own process via a {@code java} command in shell script,
 * there is no call to {@link #close()}: the process is killed in the shell
 * script that starts this process. But, the class is a
 * {@link java.lang.Runnable} so that the lobby room server can be integrated in
 * another process.
 * 
 * @author Denis Conan
 */
public class VLibTourLobbyServer implements Runnable, VLibTourLobbyService {
	/**
	 * the name of the exchange.
	 */
	public static final String EXCHANGE_NAME = "vlib-tour-lobby";
	/**
	 * the binding key of the RPC server for receiving the RPC calls.
	 */
	public static final String BINDING_KEY = "lobby";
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
	 * creates the lobby room server and the corresponding JSON server object.
	 * 
	 * @throws InAMQPPartException the exception thrown in case of a problem in the
	 *                             AMQP part.
	 */
	public VLibTourLobbyServer() throws InAMQPPartException {
		ConnectionFactory factory = new ConnectionFactory();
		factory.setHost("localhost");
		int retries = 0;
		while (connection == null) {
			try {
				connection = factory.newConnection();
			} catch (ConnectException ex) {
				System.err.println("Something went wrong trying connect to the broker");
				try {
					TimeUnit.SECONDS.sleep(2);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				}
				if (retries == 30) {
					System.err.println("No conenction to the broker after 30 retries");
					System.exit(1);
				}
				retries++;
			} catch (Exception e) {
				throw new InAMQPPartException(e);
			}
		}

		try {
			channel = connection.createChannel();
			channel.exchangeDeclare(EXCHANGE_NAME, "direct");
			String queueName = channel.queueDeclare().getQueue();
			channel.queueBind(queueName, EXCHANGE_NAME, BINDING_KEY);
			System.out.println("[x] Bind queue successfully");
			rpcServer = new JsonRpcServer(channel, queueName, VLibTourLobbyService.class, this);
		} catch (Exception e) {
			throw new InAMQPPartException(e);
		}
	}

	@Override
	public String createGCSAndJoinIt(final String gcsId, final String userId) {

		// The name of the new RabbitMQ VHost will be the Group Communication System ID
		// (gcsId)
		final String vhostName = gcsId;

		// For simplicity, the user ID will also be used as the password.
		final String userName = userId;
		final String password = userId;

		try {
			System.out.println(" [x] Creating VHost: " + vhostName);
			// 1. Create the Virtual Host (VHost)
			new ProcessBuilder(
					"docker", "exec", "rabbitmq", // Assumes RabbitMQ is running in a Docker container named 'rabbitmq'
					"rabbitmqctl", "add_vhost", vhostName)
					.inheritIO()
					.start()
					.waitFor();

			System.out.println(" [x] Creating User: " + userName);
			// 2. Create the User
			// Note: rabbitmqctl will prompt for a password if not provided, but here we
			// provide it.
			new ProcessBuilder(
					"docker", "exec", "rabbitmq",
					"rabbitmqctl", "add_user", userName, password)
					.inheritIO()
					.start()
					.waitFor();

			System.out.println(" [x] Setting permissions for user: " + userName + " on VHost: " + vhostName);
			// 3. Set Permissions for the user on the new VHost
			// The regex ".*" grants full configure, write, and read access to all resources
			// in the vhost.
			new ProcessBuilder(
					"docker", "exec", "rabbitmq",
					"rabbitmqctl", "set_permissions", "-p", vhostName, userName, ".*", ".*", ".*")
					.inheritIO()
					.start()
					.waitFor();

			// 4. Return the new VHost name, which serves as the identifier for the client
			// to join.
			System.out.println(" [x] GCS setup complete. VHost name: " + vhostName);
			return vhostName;

		} catch (Exception e) {
			// Handle potential exceptions from ProcessBuilder or shell execution
			System.err.println("Error setting up RabbitMQ infrastructure for GCS " + gcsId + ": " + e.getMessage());
			// For a demonstrator, throwing a RuntimeException or returning a specific error
			// value might be necessary.
			// For now, return null or an error string to indicate failure.
			return null;
		}
	}

	@Override
	public String joinAGroup(final String groupId, final String userId) {

		// The existing VHost name is the Group ID.
		final String vhostName = groupId;

		// The new user ID will also be used as the password for simplicity.
		final String userName = userId;
		final String password = userId;

		try {
			// We assume the VHost (groupId) already exists, so we only need to create the
			// user and set permissions.

			System.out.println(" [x] Creating User: " + userName + " for existing group: " + vhostName);
			// 1. Create the User
			// Use ProcessBuilder to execute rabbitmqctl add_user
			new ProcessBuilder(
					"docker", "exec", "rabbitmq", // Assumes RabbitMQ is running in a Docker container named 'rabbitmq'
					"rabbitmqctl", "add_user", userName, password)
					.inheritIO()
					.start()
					.waitFor();

			System.out.println(" [x] Setting permissions for user: " + userName + " on VHost: " + vhostName);
			// 2. Set Permissions for the user on the existing VHost
			// The regex ".*" grants full configure, write, and read access to all resources
			// in the vhost.
			new ProcessBuilder(
					"docker", "exec", "rabbitmq",
					"rabbitmqctl", "set_permissions", "-p", vhostName, userName, ".*", ".*", ".*")
					.inheritIO()
					.start()
					.waitFor();

			// 3. Return the VHost name (Group ID) so the client knows which VHost to
			// connect to.
			System.out.println(" [x] User joined group. VHost name: " + vhostName);
			return vhostName;

		} catch (Exception e) {
			// Handle potential exceptions from ProcessBuilder or shell execution
			System.err.println("Error setting up RabbitMQ permissions for user " + userId + " in group " + groupId
					+ ": " + e.getMessage());
			// Return null or an error string to indicate failure.
			return null;
		}
	}

	/**
	 * creates the JSON RPC server and enters into the main loop of the JSON RPC
	 * server. The exit to the main loop is done when calling
	 * {@code stopLobbyRoom()} on the administration server. At the end of this
	 * method, the connectivity is closed.
	 */
	@Override
	public void run() {
		try {
			rpcServer.mainloop();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	/**
	 * calls for the termination of the main loop if not already done and then
	 * closes the connection and the channel of this server.
	 * 
	 * @throws InAMQPPartException the exception thrown in case of a problem in the
	 *                             AMQP part.
	 * @throws IOException
	 * @throws TimeoutException
	 */
	public void close() throws InAMQPPartException, IOException, TimeoutException {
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

	/**
	 * starts the lobby server.
	 * <p>
	 * When launched in its own process via a {@code java} command in shell script,
	 * there is no call to {@link #close()}: the process is killed in the shell
	 * script that starts this process.
	 * 
	 * @param args command line arguments
	 * @throws Exception all the potential problems (since this is a demonstrator,
	 *                   apply the strategy "fail fast").
	 */
	public static void main(final String[] args) throws Exception {
		VLibTourLobbyServer lobbyServer = new VLibTourLobbyServer();
		lobbyServer.run();
	}
}