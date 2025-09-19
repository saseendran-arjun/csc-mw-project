#!/bin/bash

echo -e "\e[1;44m  \e[1;33m ================================================================ \e[0m "
echo -e "\e[1;44m  \e[1;33m =   Integration tests of microservice Visit Emulation Server   = \e[0m "
echo -e "\e[1;44m  \e[1;33m ================================================================ \e[0m "

procNumber="$(netstat -nlp | grep 127.0.0.1:8888 | cut -d"N" -f2 | cut -d"/" -f1)"
if [ -n "$procNumber" ]; then
    echo "There is an old visit emulation server running; remove proc $procNumber"
    kill -9 "$procNumber"
fi
./start_visit_emulation_server.sh Dalton ParisBigTour
sleep 2

if ! mvn failsafe:integration-test failsafe:verify; then
    echo -e "\033[0;31mSome problems in the integration tests.\033[0m"
    exit 1
fi
sleep 2

procNumber="$(netstat -nlp | grep 127.0.0.1:8888 | cut -d"N" -f2 | cut -d"/" -f1)"
kill -9 "$procNumber"

exit 0
