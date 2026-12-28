# Settings shared by the shell scripts, from config.py. Source it.
settings=$(python3 "$(dirname "${BASH_SOURCE[0]}")/config.py") || exit 1
eval "$settings"
export JAVA_HOME
JAVA=$JAVA_HOME/bin/java
TRIPLES="assist-iot-weather citypulse-traffic dbpedia-live digital-agenda-indicators linked-spending lod-katrina muziekweb officegraph openaire-lod osm2rdf-denmark"
QUADS="assist-iot-weather-graphs citypulse-traffic-graphs nanopubs"
