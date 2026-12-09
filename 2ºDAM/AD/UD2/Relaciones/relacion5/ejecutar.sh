#!/bin/bash

set -e

cd "$(dirname "$0")"

echo "Actualizando componente..."
cd componente
mvn install

echo "Ejecutando consumidor..."
cd ../consumidor
mvn compile exec:java