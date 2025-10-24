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
 * another process. * @author Denis Conan
 */
public class VLibTourLobbyServer implements Runnable, VLibTourLobbyService {

	/**
	 * the name of the exchange.
	 */
	// Use the exchange name from the interface
	public static final String EXCHANGE_NAME = VLibTourLobbyService.EXCHANGE_NAME;
	/**
	 * the binding key of the RPC server for receiving the RPC calls.
	 */
	// Use the binding key from the interface
	public static final String BINDING_KEY = VLibTourLobbyService.BINDING_KEY;

	// Constants for connection retries, inspired by RPCClient3 via RPCServer3
	/**
	 * Wait time in seconds before retrying connection.
	 */
	public static final int WAIT_BEFORE_RETRYING = 5;
	/**
	 * Maximum number of connection retries.
	 */
	public static final int MAX_RETRIES = 10;

	/**
	 * Broker host.
	 */
	public static final String BROKER_HOST = "localhost";
	/**
	 * Broker port for AMQP.
	 */
	public static final int BROKER_PORT = 5672;
	/**
	 * Default password for new users.
	 */
	public static final String USER_PASSWORD = "password";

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
	 * * @throws InAMQPPartException the exception thrown in case of a problem in
	 * the AMQP part.
	 */
	public VLibTourLobbyServer() throws InAMQPPartException {
		ConnectionFactory factory = new ConnectionFactory();
		factory.setHost(BROKER_HOST);
		int retries = 0;
		while (this.connection == null) {
			try {
				this.connection = factory.newConnection();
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
					throw new InAMQPPartException(ex);
				}
				retries++;
			} catch (IOException | TimeoutException e) {
				// Handle other connection exceptions immediately
				throw new InAMQPPartException(e);
			}
		}

		try {
			this.channel = this.connection.createChannel();
			this.channel.exchangeDeclare(EXCHANGE_NAME, "direct");
			// Server-named queue
			String queueName = this.channel.queueDeclare().getQueue();
			this.channel.queueBind(queueName, EXCHANGE_NAME, BINDING_KEY);
			System.out.println(" [x] VLibTourLobbyServer is awaiting RPC requests on queue '" + queueName + "'");

			// Create the JsonRpcServer, delegating calls to this instance
			this.rpcServer = new JsonRpcServer(this.channel, queueName, VLibTourLobbyService.class, this);
		} catch (IOException e) {
			throw new InAMQPPartException(e);
		}
	}

	/**
	 * Helper method to run rabbitmqctl commands via docker exec. * @param command
	 * The rabbitmqctl command and its arguments.
	 * 
	 * @return The exit code of the process.
	 * @throws IOException
	 * @throws InterruptedException
	 */
	private int runRabbitMQCtl(final String... command) throws IOException, InterruptedException {
		// Build the full command: "docker", "exec", "rabbitmq", "rabbitmqctl", ...
		String[] fullCommand = new String[command.length + 3];
		fullCommand[0] = "docker";
		fullCommand[1] = "exec";
		fullCommand[2] = "rabbitmq"; // Assuming container name is "rabbitmq"
		System.arraycopy(command, 0, fullCommand, 3, command.length);

		System.out.println(" [.] Executing: " + String.join(" ", fullCommand));

		ProcessBuilder pb = new ProcessBuilder(fullCommand);
		pb.inheritIO(); // Per hint: inherit stdin, stdout, stderr
		Process process = pb.start();
		int exitCode = process.waitFor(); // Per hint: wait for command to finish

		if (exitCode != 0) {
			// Log non-zero exit codes. This is not necessarily a fatal error
			// (e.g., "vhost already exists"), but it's good to log.
			System.err
					.println(" [!] Command finished with exit code " + exitCode + ": " + String.join(" ", fullCommand));
		}
		return exitCode;
	}

	/**
	 * Formats the connection URL for the user. * @param vhost The virtual host
	 * (gcsId)
	 * 
	 * @param userId   The user ID
	 * @param password The user's password
	 * @return The formatted AMQP URL.
	 */
	private String formatConnectionURL(final String vhost, final String userId, final String password) {
		return String.format("amqp://%s:%s@%s:%d/%s", userId, password, BROKER_HOST, BROKER_PORT, vhost);
	}

	@Override
	public String createGCSAndJoinIt(final String gcsId, final String userId) {
		System.out.println(" [.] Attempting to create GCS (vhost) '" + gcsId + "' and add user '" + userId + "'");
		try {
			// 1. Create the vhost (GCS)
			// We don't treat a non-zero exit code as fatal, as the vhost might already
			// exist.
			runRabbitMQCtl("rabbitmqctl", "add_vhost", gcsId);

			// 2. Create the user
			// We also don't treat this as fatal, as the user might already exist.
			runRabbitMQCtl("rabbitmqctl", "add_user", userId, USER_PASSWORD);

			// 3. Set permissions for the user on the new vhost
			// <user> <conf> <write> <read>
			runRabbitMQCtl("rabbitmqctl", "set_permissions", "-p", gcsId, userId, ".*", ".*", ".*");

			System.out.println(" [.] GCS setup complete for user '" + userId + "' on vhost '" + gcsId + "'");
			// Return the AMQP URL as required by the interface
			return formatConnectionURL(gcsId, userId, USER_PASSWORD);

		} catch (IOException | InterruptedException e) {
			System.err.println(" [!] Error during GCS creation: " + e.getMessage());
			e.printStackTrace();
			Thread.currentThread().interrupt(); // Restore interrupted status
			// The API contract doesn't allow throwing checked exceptions
			return "Error: " + e.getMessage();
		}
	}

	@Override
	public String joinAGroup(final String gcsId, final String userId) {
		System.out.println(" [.] Attempting to join group (vhost) '" + gcsId + "' for user '" + userId + "'");
		try {
			// 1. Create the user (if they don't exist)
			runRabbitMQCtl("rabbitmqctl", "add_user", userId, USER_PASSWORD);

			// 2. Set permissions for the user on the existing group's vhost
			// This assumes the group (vhost) 'gcsId' already exists.
			runRabbitMQCtl("rabbitmqctl", "set_permissions", "-p", gcsId, userId, ".*", ".*", ".*");

			System.out.println(" [.] Group join complete for user '" + userId + "' on vhost '" + gcsId + "'");
			// Return the AMQP URL as required by the interface
			return formatConnectionURL(gcsId, userId, USER_PASSWORD);

		} catch (IOException | InterruptedException e) {
			System.err.println(" [!] Error during group join: " + e.getMessage());
			e.printStackTrace();
			Thread.currentThread().interrupt(); // Restore interrupted status
			return "Error: " + e.getMessage();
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
			System.out.println(" [.] VLibTourLobbyServer entering main loop...");
			// This blocks until terminateMainloop() is called or an error occurs
			this.rpcServer.mainloop();
		} catch (IOException e) {
			// This exception is expected when 'close()' is called and terminates the loop
			System.err.println("IOException in mainloop (likely server shutting down): " + e.getMessage());
		}
	}

	/**
	 * calls for the termination of the main loop if not already done and then
	 * closes the connection and the channel of this server. * @throws
	 * InAMQPPartException the exception thrown in case of a problem in the AMQP
	 * part.
	 */
	public void close() throws InAMQPPartException {
		System.out.println(" [.] Closing VLibTourLobbyServer...");
		try {
			if (this.rpcServer != null) {
				this.rpcServer.terminateMainloop();
				this.rpcServer.close();
			}
			if (this.channel != null) {
				this.channel.close();
			}
			if (this.connection != null) {
				this.connection.close();
			}
			System.out.println(" [.] VLibTourLobbyServer closed.");
		} catch (IOException | TimeoutException e) {
			throw new InAMQPPartException(e);
		}
	}

	/**
	 * starts the lobby server.
	 * <p>
	 * When launched in its own process via a {@code java} command in shell script,
	 * there is no call to {@link #close()}: the process is killed in the shell
	 * script that starts this process. * @param args command line arguments
	 * 
	 * @throws Exception all the potential problems (since this is a demonstrator,
	 *                   apply the strategy "fail fast").
	 */
	public static void main(final String[] args) throws Exception {
		System.out.println(" [.] Starting VLibTourLobbyServer...");

		// 1. Instantiate the class (constructor connects to RabbitMQ)
		VLibTourLobbyServer lobbyServer = new VLibTourLobbyServer();

		// 2. Create a thread with this instance (which is a Runnable)
		Thread serverThread = new Thread(lobbyServer);

		// 3. Start the thread (this will call lobbyServer.run())
		serverThread.start();

		System.out.println(" [.] VLibTourLobbyServer started and running in a separate thread.");
		// The main thread will now exit, but the non-daemon serverThread
		// will keep the JVM alive, waiting for RPC calls.
	}
}