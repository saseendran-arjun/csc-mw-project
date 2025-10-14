#!/bin/bash

ARGS=$*

export PATHSEP=':'

# Ensure we're in the correct directory
SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
cd "$SCRIPT_DIR"

# Build classpath more explicitly
CLASSPATH="./target/classes"
for jar in ./target/dependency/*.jar; do
    CLASSPATH="${CLASSPATH}:${jar}"
done

CLASS=vlibtour.vlibtour_visit_emulation_server.VisitEmulationServer

# Start the server
CMD="java --add-opens=java.base/java.lang=ALL-UNNAMED -cp ${CLASSPATH} ${CLASS} ${ARGS}"

echo "Starting Visit Emulation Server..."
echo "Working directory: $(pwd)"
echo "Command: $CMD"

# Run in background and save PID
$CMD &
SERVER_PID=$!
echo "$SERVER_PID" > ~/.vlibtour/visit_emulation_server
echo "Server started with PID: $SERVER_PID"