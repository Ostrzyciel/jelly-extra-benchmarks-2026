# All tables

Made by `scripts/report.py`. The blocks are described in the [main README](../README.md), and the names of the methods in [README.md](README.md#names-of-the-methods).

The numbers are medians of three repetitions (sweeps), except for block H and the sizes, which were measured once. § marks results in which the sweeps differ by more than 10% (the largest divided by the smallest). Averages are geometric means. The groups of datasets are tiny (under 10 statements per message), small (under 100), and large. "Best other" is the fastest format other than Jelly in the same library, selected separately for each dataset and task.


## Datasets

| Dataset | Group | Messages | Statements | Statements per message |
|---|---|---|---|---|
| muziekweb | tiny | 19331 | 100002 | 5.2 |
| officegraph | tiny | 16246 | 100001 | 6.2 |
| digital-agenda-indicators | tiny | 12210 | 100000 | 8.2 |
| linked-spending | small | 7461 | 100021 | 13.4 |
| lod-katrina | small | 5412 | 100018 | 18.5 |
| openaire-lod | small | 5184 | 100035 | 19.3 |
| osm2rdf-denmark | small | 3276 | 100003 | 30.5 |
| nanopubs | small | 2942 | 100028 | 34.0 |
| citypulse-traffic | small | 2778 | 100008 | 36.0 |
| citypulse-traffic-graphs | small | 2703 | 100011 | 37.0 |
| assist-iot-weather | large | 870 | 100050 | 115.0 |
| assist-iot-weather-graphs | large | 863 | 100108 | 116.0 |
| dbpedia-live | large | 67 | 100791 | 1504.3 |


## Block A. In memory


### Write, averages

| Method | vs N-Triples in the same library, 10 triple datasets | vs N-Triples in the same library, all supported datasets (number) | vs best other, all supported datasets | Lowest | Highest | M statements/s, geometric mean, 10 triple datasets |
|---|---|---|---|---|---|---|
| jena-nt | 1.00× | 1.00× (13) | 0.85× | 0.67× (nanopubs) | 1.00× (muziekweb) | 3.01 |
| jena-ttl | 0.15× | 0.16× (13) | 0.14× | 0.10× (digital-agenda-indicators) | 0.17× (citypulse-traffic-graphs) | 0.44 |
| jena-rdfxml | 0.27× | 0.27× (10) | 0.25× | 0.17× (dbpedia-live) | 0.35× (lod-katrina) | 0.82 |
| jena-jsonld | 0.07× | 0.09× (13) | 0.08× | 0.02× (muziekweb) | 0.27× (assist-iot-weather-graphs) | 0.21 |
| jena-thrift | 0.39× | 0.41× (13) | 0.35× | 0.22× (officegraph) | 0.57× (openaire-lod) | 1.17 |
| jena-protobuf | 0.81× | 0.93× (13) | 0.80× | 0.45× (officegraph) | 1.00× (lod-katrina) | 2.44 |
| jena-jelly12-packed-small | 5.34× | 5.97× (13) | 5.10× | 2.21× (dbpedia-live) | 8.04× (citypulse-traffic-graphs) | 16.1 |
| jena-jelly12-packed-big | 6.35× | 7.29× (13) | 6.23× | 2.66× (dbpedia-live) | 8.90× (digital-agenda-indicators) | 19.1 |
| jena-jelly12-single-small | 4.36× | 5.02× (13) | 4.29× | 2.20× (dbpedia-live) | 7.15× (assist-iot-weather-graphs) | 13.1 |
| jena-jelly12-single-big | 4.72× | 5.60× (13) | 4.78× | 2.68× (dbpedia-live) | 8.18× (assist-iot-weather-graphs) | 14.2 |
| jena-jelly11-small | 4.16× | 4.66× (13) | 3.98× | 1.72× (dbpedia-live) | 6.09× (citypulse-traffic-graphs) | 12.5 |
| jena-jelly11-big | 4.35× | 5.04× (13) | 4.30× | 1.82× (dbpedia-live) | 5.89× (citypulse-traffic-graphs) | 13.1 |
| rdf4j-nt | 1.00× | 1.00× (13) | 0.11× | 0.06× (assist-iot-weather-graphs) | 0.21× (officegraph) | 0.22 |
| rdf4j-ttl | 2.03× | 2.33× (13) | 0.26× | 0.12× (dbpedia-live) | 0.72× (officegraph) | 0.45 |
| rdf4j-rdfxml | 6.49× | 6.49× (10) | 0.79× | 0.48× (dbpedia-live) | 1.00× (muziekweb) | 1.44 |
| rdf4j-jsonld | 1.57× | 1.92× (13) | 0.21× | 0.10× (muziekweb) | 0.33× (dbpedia-live) | 0.35 |
| rdf4j-binary | 7.65× | 8.64× (13) | 0.94× | 0.68× (muziekweb) | 1.00× (lod-katrina) | 1.70 |
| rdf4j-jelly12-packed-small | 70.3× | 76.0× (13) | 8.30× | 2.92× (dbpedia-live) | 22.6× (digital-agenda-indicators) | 15.6 |
| rdf4j-jelly12-packed-big | 83.5× | 93.0× (13) | 10.2× | 3.51× (dbpedia-live) | 24.5× (digital-agenda-indicators) | 18.5 |
| rdf4j-jelly12-single-small | 57.8× | 64.3× (13) | 7.02× | 2.95× (dbpedia-live) | 13.4× (digital-agenda-indicators) | 12.8 |
| rdf4j-jelly12-single-big | 62.6× | 71.9× (13) | 7.86× | 3.51× (dbpedia-live) | 13.3× (digital-agenda-indicators) | 13.9 |
| rdf4j-jelly11-small | 54.6× | 58.5× (13) | 6.40× | 2.22× (dbpedia-live) | 14.6× (digital-agenda-indicators) | 12.1 |
| rdf4j-jelly11-big | 57.2× | 62.9× (13) | 6.87× | 2.43× (dbpedia-live) | 15.1× (digital-agenda-indicators) | 12.7 |


### Read, averages

| Method | vs N-Triples in the same library, 10 triple datasets | vs N-Triples in the same library, all supported datasets (number) | vs best other, all supported datasets | Lowest | Highest | M statements/s, geometric mean, 10 triple datasets |
|---|---|---|---|---|---|---|
| jena-nt | 1.00× | 1.00× (13) | 0.84× | 0.68× (citypulse-traffic-graphs) | 1.00× (officegraph) | 0.79 |
| jena-ttl | 0.97× | 1.04× (13) | 0.87× | 0.76× (linked-spending) | 1.00× (citypulse-traffic-graphs) | 0.76 |
| jena-rdfxml | 0.80× | 0.80× (10) | 0.70× | 0.51× (muziekweb) | 1.00× (assist-iot-weather) | 0.63 |
| jena-jsonld | 0.42× | 0.43× (13) | 0.36× | 0.21× (dbpedia-live) | 0.59× (muziekweb) | 0.33 |
| jena-thrift | 1.09× | 1.07× (13) | 0.89× | 0.70× (assist-iot-weather-graphs) | 1.00× (lod-katrina) | 0.86 |
| jena-protobuf | 1.11× | 1.14× (13) | 0.96× | 0.82× (assist-iot-weather-graphs) | 1.00× (muziekweb) | 0.87 |
| jena-jelly12-packed-small | 29.4× | 30.4× (13) | 25.5× | 9.22× (dbpedia-live) | 67.0× (digital-agenda-indicators) | 23.1 |
| jena-jelly12-packed-big | 33.7× | 35.7× (13) | 29.9× | 10.7× (dbpedia-live) | 77.3× (digital-agenda-indicators) | 26.5 |
| jena-jelly12-single-small | 23.8× | 25.5× (13) | 21.4× | 9.27× (dbpedia-live) | 42.4× (digital-agenda-indicators) | 18.7 |
| jena-jelly12-single-big | 25.8× | 28.4× (13) | 23.7× | 10.7× (dbpedia-live) | 43.1× (digital-agenda-indicators) | 20.3 |
| jena-jelly11-small | 19.5× | 19.8× (13) | 16.6× | 6.58× (dbpedia-live) | 36.8× (digital-agenda-indicators) | 15.3 |
| jena-jelly11-big | 19.4× | 20.2× (13) | 16.9× | 7.02× (dbpedia-live) | 34.2× (digital-agenda-indicators) | 15.3 |
| rdf4j-nt | 1.00× | 1.00× (13) | 0.75× | 0.54× (citypulse-traffic-graphs) | 0.95× (officegraph) | 2.39 |
| rdf4j-ttl | 0.12× | 0.13× (13) | 0.09× | 0.07× (dbpedia-live) | 0.16× (muziekweb) | 0.29 |
| rdf4j-rdfxml | 0.15× | 0.15× (10) | 0.12× | 0.07× (muziekweb) | 0.24× (dbpedia-live) | 0.37 |
| rdf4j-jsonld | 0.36× | 0.36× (13) | 0.27× | 0.20× (dbpedia-live) | 0.43× (digital-agenda-indicators) | 0.85 |
| rdf4j-binary | 1.27× | 1.34× (13) | 1.00× | 1.00× (muziekweb) | 1.00× (muziekweb) | 3.03 |
| rdf4j-jelly12-packed-small | 10.8× | 11.1× (13) | 8.29× | 3.81× (dbpedia-live) | 20.0× (digital-agenda-indicators) | 25.9 |
| rdf4j-jelly12-packed-big | 12.7× | 13.5× (13) | 10.1× | 4.69× (dbpedia-live) | 22.8× (digital-agenda-indicators) | 30.4 |
| rdf4j-jelly12-single-small | 8.45× | 9.01× (13) | 6.74× | 3.81× (dbpedia-live) | 11.7× (digital-agenda-indicators) | 20.2 |
| rdf4j-jelly12-single-big | 9.32× | 10.3× (13) | 7.68× | 4.72× (dbpedia-live) | 11.7× (digital-agenda-indicators) | 22.3 |
| rdf4j-jelly11-small | 6.49× | 6.57× (13) | 4.91× | 2.64× (dbpedia-live) | 9.73× (digital-agenda-indicators) | 15.5 |
| rdf4j-jelly11-big | 6.54× | 6.71× (13) | 5.02× | 2.79× (dbpedia-live) | 9.06× (digital-agenda-indicators) | 15.6 |


### Write, million statements per second

| jena | nt | ttl | rdfxml | jsonld | thrift | protobuf | jelly12-packed-small | jelly12-packed-big | jelly12-single-small | jelly12-single-big | jelly11-small | jelly11-big |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| muziekweb | 2.85 | 0.42 | 0.84 § | 0.05 | 0.96 | 1.32 | 14.9 | 14.3 | 9.11 | 8.59 | 10.1 | 9.29 |
| officegraph | 3.35 | 0.41 | 0.66 | 0.09 | 0.73 | 1.50 | 17.6 | 20.2 | 11.1 | 11.3 | 12.8 § | 14.4 |
| digital-agenda-indicators | 3.42 | 0.33 | 0.61 | 0.12 | 0.77 | 1.63 | 27.4 | 30.4 | 16.6 | 16.4 | 19.0 | 19.2 |
| linked-spending | 3.43 | 0.44 | 0.70 | 0.19 | 1.35 | 2.23 | 14.0 | 21.3 | 14.3 | 15.0 | 15.1 | 14.8 |
| lod-katrina | 2.53 | 0.35 | 1.02 | 0.25 | 1.44 | 2.94 | 18.1 | 21.1 | 15.0 | 16.0 | 13.6 | 15.1 |
| openaire-lod | 2.54 | 0.45 | 0.85 § | 0.26 | 1.50 | 2.64 | 14.8 | 13.8 | 12.9 | 12.1 | 11.9 | 10.5 |
| osm2rdf-denmark | 3.31 | 0.52 | 0.98 | 0.23 | 1.10 | 2.64 | 13.4 | 17.4 | 12.3 | 14.1 | 10.3 | 11.5 |
| nanopubs | 1.81 | 0.41 | – | 0.19 | 0.82 | 2.71 | 9.75 | 19.0 | 8.59 | 14.9 | 7.92 | 13.5 |
| citypulse-traffic | 2.28 | 0.49 | 0.96 | 0.45 | 1.33 | 3.18 | 24.9 | 24.6 | 21.4 | 20.3 | 17.2 | 16.6 |
| citypulse-traffic-graphs | 1.75 | 0.46 | – | 0.44 | 0.97 | 2.63 | 21.1 | 20.6 | 18.6 | 17.2 | 16.0 | 15.5 |
| assist-iot-weather | 3.11 | 0.54 | 1.10 | 1.05 | 1.27 | 4.32 | 15.6 | 28.2 | 15.1 | 25.7 | 13.9 | 19.2 |
| assist-iot-weather-graphs | 2.52 | 0.58 | – | 1.00 | 0.98 | 3.65 | 25.4 | 31.4 | 26.1 | 29.9 | 19.9 | 21.4 |
| dbpedia-live | 3.59 | 0.46 | 0.63 | 0.21 | 1.71 | 3.70 | 8.15 | 9.85 | 8.14 | 9.89 | 6.36 | 6.74 |

| rdf4j | nt | ttl | rdfxml | jsonld | binary | jelly12-packed-small | jelly12-packed-big | jelly12-single-small | jelly12-single-big | jelly11-small | jelly11-big |
|---|---|---|---|---|---|---|---|---|---|---|---|
| muziekweb | 0.26 | 0.44 | 1.29 | 0.13 | 0.89 | 14.4 | 14.1 | 8.91 | 8.52 | 9.82 | 9.00 |
| officegraph | 0.23 | 0.78 | 1.08 | 0.16 | 0.91 | 17.4 | 19.6 | 10.9 | 10.9 | 12.9 | 13.9 |
| digital-agenda-indicators | 0.18 | 0.32 | 1.18 | 0.20 | 1.05 | 26.7 | 29.0 | 15.9 | 15.7 | 17.3 | 17.9 |
| linked-spending | 0.19 § | 0.38 | 1.70 | 0.30 | 1.58 | 13.8 | 21.5 | 14.1 | 15.0 | 14.0 | 14.3 |
| lod-katrina | 0.20 § | 0.26 | 1.51 | 0.38 | 1.91 | 17.5 | 20.0 | 14.7 | 16.1 | 13.6 | 14.5 |
| openaire-lod | 0.22 | 0.63 | 1.64 | 0.38 | 1.89 | 14.7 | 14.2 | 12.9 | 12.1 | 11.7 | 10.5 |
| osm2rdf-denmark | 0.26 | 0.60 | 1.62 | 0.27 | 1.98 | 12.9 | 16.6 | 11.8 | 13.8 | 10.2 | 11.7 |
| nanopubs | 0.18 | 0.87 | – | 0.51 | 1.81 | 9.32 | 18.2 | 8.46 | 15.2 | 7.69 | 12.7 |
| citypulse-traffic | 0.22 | 0.41 | 1.48 | 0.57 | 2.30 | 23.4 | 22.9 | 20.9 | 19.3 | 16.3 | 15.7 |
| citypulse-traffic-graphs | 0.17 | 0.40 | – | 0.56 | 2.13 | 21.2 | 20.8 | 18.7 | 17.5 | 15.0 | 13.8 |
| assist-iot-weather | 0.22 | 0.61 | 1.69 | 0.98 | 3.21 | 14.6 | 26.4 | 14.3 | 24.2 | 13.4 | 17.8 |
| assist-iot-weather-graphs | 0.18 | 0.77 | – | 0.96 | 2.91 | 24.7 | 32.0 | 24.9 | 28.5 | 17.9 | 18.9 |
| dbpedia-live | 0.26 | 0.33 | 1.34 | 0.92 | 2.77 | 8.07 | 9.71 | 8.16 | 9.71 | 6.15 | 6.72 |


### Read, million statements per second

| jena | nt | ttl | rdfxml | jsonld | thrift | protobuf | jelly12-packed-small | jelly12-packed-big | jelly12-single-small | jelly12-single-big | jelly11-small | jelly11-big |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| muziekweb | 0.47 | 0.45 | 0.27 | 0.32 | 0.51 | 0.54 | 16.9 | 17.3 | 10.8 | 10.0 | 11.9 | 11.2 |
| officegraph | 0.54 | 0.43 | 0.30 | 0.29 | 0.46 | 0.52 | 26.4 | 29.0 | 15.2 | 16.4 | 16.1 | 15.6 |
| digital-agenda-indicators | 0.54 | 0.42 | 0.34 | 0.27 | 0.53 | 0.53 | 36.4 | 42.0 | 23.0 | 23.4 | 20.0 | 18.6 |
| linked-spending | 0.66 | 0.68 | 0.47 | 0.36 | 0.88 | 0.89 | 18.9 | 25.6 | 18.3 | 18.9 | 16.3 | 15.8 |
| lod-katrina | 0.83 | 0.83 | 0.73 | 0.35 | 1.04 | 0.99 | 33.5 | 36.2 | 26.7 | 28.1 | 17.4 | 18.1 |
| openaire-lod | 0.85 | 0.92 | 0.74 | 0.45 | 1.04 | 1.01 | 17.0 | 17.2 | 15.2 | 15.2 | 13.9 | 13.1 |
| osm2rdf-denmark | 1.08 | 0.92 | 0.77 | 0.24 | 0.93 | 0.98 | 22.5 | 25.9 | 20.3 | 22.7 | 15.6 | 15.6 |
| nanopubs | 0.68 | 0.70 | – | 0.32 | 0.61 | 0.82 | 16.8 | 31.5 | 16.6 | 27.0 | 12.1 | 16.1 |
| citypulse-traffic | 0.87 | 1.06 | 0.98 | 0.38 | 1.02 | 1.09 | 33.5 | 32.8 | 28.2 | 28.6 | 19.2 | 19.8 |
| citypulse-traffic-graphs | 0.70 | 1.02 | – | 0.37 | 0.75 | 0.96 | 31.6 | 31.3 | 26.7 | 26.8 | 18.7 | 18.0 |
| assist-iot-weather | 1.18 | 1.27 | 1.31 | 0.39 | 1.25 | 1.28 | 23.9 | 37.2 | 23.0 | 36.1 | 15.5 | 17.4 |
| assist-iot-weather-graphs | 0.98 | 1.41 | – | 0.40 | 0.99 | 1.15 | 34.4 | 38.0 | 34.7 | 37.3 | 18.6 | 18.6 |
| dbpedia-live | 1.25 | 1.26 | 1.28 | 0.32 | 1.51 | 1.39 | 13.9 | 16.1 | 14.0 | 16.1 | 9.94 | 10.6 |

| rdf4j | nt | ttl | rdfxml | jsonld | binary | jelly12-packed-small | jelly12-packed-big | jelly12-single-small | jelly12-single-big | jelly11-small | jelly11-big |
|---|---|---|---|---|---|---|---|---|---|---|---|
| muziekweb | 1.55 | 0.31 | 0.13 | 0.71 | 1.88 | 21.5 | 22.4 | 11.5 | 11.1 | 12.5 | 12.1 |
| officegraph | 1.72 | 0.29 | 0.15 | 0.77 | 1.81 | 30.2 | 34.1 | 16.1 | 17.4 | 16.5 | 15.7 |
| digital-agenda-indicators | 1.78 | 0.23 | 0.19 | 0.86 | 2.01 | 40.2 | 45.8 | 23.6 | 23.5 | 19.5 | 18.2 |
| linked-spending | 1.99 | 0.30 | 0.29 | 0.84 | 3.06 | 21.1 | 31.3 | 20.5 | 20.9 | 16.9 | 16.4 |
| lod-katrina | 2.57 | 0.25 | 0.38 | 0.90 | 3.47 | 33.5 | 35.8 | 27.2 | 28.6 | 16.1 | 17.0 |
| openaire-lod | 2.61 | 0.34 | 0.39 | 1.02 | 3.56 | 22.4 | 22.7 | 19.2 | 19.3 | 15.5 | 14.7 |
| osm2rdf-denmark | 3.11 | 0.34 | 0.50 | 0.95 | 3.38 | 24.6 | 28.5 | 21.8 | 25.4 | 16.0 | 16.2 |
| nanopubs | 2.04 | 0.27 | – | 0.77 | 2.89 | 17.0 | 36.1 | 16.5 | 29.8 | 11.3 | 15.6 |
| citypulse-traffic | 2.49 | 0.30 | 0.57 | 0.79 | 3.88 | 35.0 | 34.1 | 30.5 | 30.4 | 19.3 | 19.2 |
| citypulse-traffic-graphs | 1.95 | 0.29 | – | 0.77 | 3.58 | 33.0 | 33.2 | 27.7 | 27.3 | 18.1 | 16.8 |
| assist-iot-weather | 3.60 | 0.35 | 1.01 | 0.96 | 4.81 | 25.0 | 41.7 | 24.1 | 40.0 | 14.9 | 18.0 |
| assist-iot-weather-graphs | 2.83 | 0.40 | – | 0.96 | 4.50 | 34.7 | 42.8 | 34.5 | 39.5 | 17.7 | 16.8 |
| dbpedia-live | 3.45 | 0.27 | 0.94 | 0.77 | 3.95 | 15.1 | 18.5 | 15.1 | 18.7 | 10.4 | 11.0 |


### Jelly variants compared with each other and with the best other format, big preset

**jena, write**

| Dataset | Statements per message | jelly12-packed / jelly11 | jelly12-single / jelly11 | jelly12-single / jelly12-packed | jelly12-packed / best other | jelly12-single / best other | jelly11 / best other | Best other |
|---|---|---|---|---|---|---|---|---|
| muziekweb | 5 | 1.54× | 0.92× | 0.60× | 5.03× | 3.01× | 3.26× | jena-nt |
| officegraph | 6 | 1.41× | 0.78× | 0.56× | 6.05× | 3.36× | 4.29× | jena-nt |
| digital-agenda-indicators | 8 | 1.59× | 0.86× | 0.54× | 8.90× | 4.81× | 5.61× | jena-nt |
| linked-spending | 13 | 1.45× | 1.02× | 0.70× | 6.21× | 4.37× | 4.30× | jena-nt |
| lod-katrina | 18 | 1.40× | 1.06× | 0.76× | 7.17× | 5.45× | 5.12× | jena-protobuf |
| openaire-lod | 19 | 1.31× | 1.15× | 0.88× | 5.23× | 4.59× | 4.00× | jena-protobuf |
| osm2rdf-denmark | 31 | 1.52× | 1.23× | 0.81× | 5.26× | 4.26× | 3.47× | jena-nt |
| nanopubs | 34 | 1.41× | 1.10× | 0.78× | 7.02× | 5.48× | 4.97× | jena-protobuf |
| citypulse-traffic | 36 | 1.48× | 1.23× | 0.83× | 7.74× | 6.39× | 5.21× | jena-protobuf |
| citypulse-traffic-graphs | 37 | 1.33× | 1.11× | 0.84× | 7.85× | 6.56× | 5.89× | jena-protobuf |
| assist-iot-weather | 115 | 1.47× | 1.34× | 0.91× | 6.53× | 5.95× | 4.45× | jena-protobuf |
| assist-iot-weather-graphs | 116 | 1.47× | 1.39× | 0.95× | 8.59× | 8.18× | 5.87× | jena-protobuf |
| dbpedia-live | 1504 | 1.46× | 1.47× | 1.00× | 2.66× | 2.68× | 1.82× | jena-protobuf |
| **tiny** |  | 1.51× | 0.85× | 0.56× | 6.47× | 3.65× | 4.28× |  |
| **small** |  | 1.41× | 1.13× | 0.80× | 6.56× | 5.23× | 4.65× |  |
| **large** |  | 1.46× | 1.40× | 0.95× | 5.31× | 5.07× | 3.62× |  |
| **all** |  | 1.45× | 1.11× | 0.77× | 6.23× | 4.78× | 4.30× |  |

**rdf4j, write**

| Dataset | Statements per message | jelly12-packed / jelly11 | jelly12-single / jelly11 | jelly12-single / jelly12-packed | jelly12-packed / best other | jelly12-single / best other | jelly11 / best other | Best other |
|---|---|---|---|---|---|---|---|---|
| muziekweb | 5 | 1.56× | 0.95× | 0.61× | 10.9× | 6.59× | 6.95× | rdf4j-rdfxml |
| officegraph | 6 | 1.41× | 0.79× | 0.56× | 18.1× | 10.1× | 12.8× | rdf4j-rdfxml |
| digital-agenda-indicators | 8 | 1.62× | 0.88× | 0.54× | 24.5× | 13.3× | 15.1× | rdf4j-rdfxml |
| linked-spending | 13 | 1.51× | 1.05× | 0.70× | 12.6× | 8.80× | 8.38× | rdf4j-rdfxml |
| lod-katrina | 18 | 1.38× | 1.11× | 0.80× | 10.4× | 8.39× | 7.57× | rdf4j-binary |
| openaire-lod | 19 | 1.35× | 1.15× | 0.85× | 7.49× | 6.37× | 5.56× | rdf4j-binary |
| osm2rdf-denmark | 31 | 1.42× | 1.18× | 0.83× | 8.39× | 6.95× | 5.90× | rdf4j-binary |
| nanopubs | 34 | 1.43× | 1.20× | 0.84× | 10.1× | 8.40× | 7.02× | rdf4j-binary |
| citypulse-traffic | 36 | 1.46× | 1.23× | 0.84× | 10.0× | 8.39× | 6.84× | rdf4j-binary |
| citypulse-traffic-graphs | 37 | 1.51× | 1.27× | 0.84× | 9.76× | 8.21× | 6.47× | rdf4j-binary |
| assist-iot-weather | 115 | 1.48× | 1.36× | 0.92× | 8.21× | 7.55× | 5.54× | rdf4j-binary |
| assist-iot-weather-graphs | 116 | 1.69× | 1.51× | 0.89× | 11.0× | 9.82× | 6.52× | rdf4j-binary |
| dbpedia-live | 1504 | 1.45× | 1.45× | 1.00× | 3.51× | 3.51× | 2.43× | rdf4j-binary |
| **tiny** |  | 1.53× | 0.87× | 0.57× | 16.9× | 9.59× | 11.0× |  |
| **small** |  | 1.44× | 1.17× | 0.81× | 9.70× | 7.88× | 6.76× |  |
| **large** |  | 1.53× | 1.44× | 0.94× | 6.82× | 6.38× | 4.44× |  |
| **all** |  | 1.48× | 1.14× | 0.77× | 10.2× | 7.86× | 6.87× |  |

**jena, read**

| Dataset | Statements per message | jelly12-packed / jelly11 | jelly12-single / jelly11 | jelly12-single / jelly12-packed | jelly12-packed / best other | jelly12-single / best other | jelly11 / best other | Best other |
|---|---|---|---|---|---|---|---|---|
| muziekweb | 5 | 1.54× | 0.89× | 0.58× | 32.2× | 18.6× | 20.9× | jena-protobuf |
| officegraph | 6 | 1.86× | 1.05× | 0.56× | 53.7× | 30.3× | 28.8× | jena-nt |
| digital-agenda-indicators | 8 | 2.26× | 1.26× | 0.56× | 77.3× | 43.1× | 34.2× | jena-nt |
| linked-spending | 13 | 1.62× | 1.20× | 0.74× | 28.8× | 21.2× | 17.7× | jena-protobuf |
| lod-katrina | 18 | 2.00× | 1.55× | 0.78× | 34.9× | 27.1× | 17.5× | jena-thrift |
| openaire-lod | 19 | 1.31× | 1.16× | 0.88× | 16.5× | 14.6× | 12.6× | jena-thrift |
| osm2rdf-denmark | 31 | 1.66× | 1.46× | 0.88× | 24.0× | 21.1× | 14.5× | jena-nt |
| nanopubs | 34 | 1.95× | 1.68× | 0.86× | 38.4× | 32.9× | 19.6× | jena-protobuf |
| citypulse-traffic | 36 | 1.66× | 1.44× | 0.87× | 30.1× | 26.2× | 18.2× | jena-protobuf |
| citypulse-traffic-graphs | 37 | 1.74× | 1.49× | 0.86× | 30.6× | 26.2× | 17.6× | jena-ttl |
| assist-iot-weather | 115 | 2.14× | 2.07× | 0.97× | 28.5× | 27.6× | 13.3× | jena-rdfxml |
| assist-iot-weather-graphs | 116 | 2.04× | 2.00× | 0.98× | 27.0× | 26.5× | 13.2× | jena-ttl |
| dbpedia-live | 1504 | 1.52× | 1.52× | 1.00× | 10.7× | 10.7× | 7.02× | jena-thrift |
| **tiny** |  | 1.87× | 1.06× | 0.57× | 51.1× | 29.0× | 27.4× |  |
| **small** |  | 1.69× | 1.41× | 0.84× | 28.2× | 23.6× | 16.6× |  |
| **large** |  | 1.88× | 1.85× | 0.98× | 20.2× | 19.8× | 10.7× |  |
| **all** |  | 1.77× | 1.41× | 0.79× | 29.9× | 23.7× | 16.9× |  |

**rdf4j, read**

| Dataset | Statements per message | jelly12-packed / jelly11 | jelly12-single / jelly11 | jelly12-single / jelly12-packed | jelly12-packed / best other | jelly12-single / best other | jelly11 / best other | Best other |
|---|---|---|---|---|---|---|---|---|
| muziekweb | 5 | 1.86× | 0.92× | 0.50× | 11.9× | 5.91× | 6.42× | rdf4j-binary |
| officegraph | 6 | 2.18× | 1.11× | 0.51× | 18.8× | 9.60× | 8.64× | rdf4j-binary |
| digital-agenda-indicators | 8 | 2.52× | 1.29× | 0.51× | 22.8× | 11.7× | 9.06× | rdf4j-binary |
| linked-spending | 13 | 1.91× | 1.27× | 0.67× | 10.2× | 6.84× | 5.36× | rdf4j-binary |
| lod-katrina | 18 | 2.11× | 1.69× | 0.80× | 10.3× | 8.25× | 4.89× | rdf4j-binary |
| openaire-lod | 19 | 1.55× | 1.31× | 0.85× | 6.39× | 5.41× | 4.12× | rdf4j-binary |
| osm2rdf-denmark | 31 | 1.76× | 1.56× | 0.89× | 8.43× | 7.50× | 4.80× | rdf4j-binary |
| nanopubs | 34 | 2.31× | 1.91× | 0.83× | 12.5× | 10.3× | 5.41× | rdf4j-binary |
| citypulse-traffic | 36 | 1.78× | 1.58× | 0.89× | 8.79× | 7.84× | 4.95× | rdf4j-binary |
| citypulse-traffic-graphs | 37 | 1.97× | 1.62× | 0.82× | 9.27× | 7.63× | 4.70× | rdf4j-binary |
| assist-iot-weather | 115 | 2.31× | 2.22× | 0.96× | 8.68× | 8.32× | 3.75× | rdf4j-binary |
| assist-iot-weather-graphs | 116 | 2.55× | 2.36× | 0.92× | 9.51× | 8.77× | 3.72× | rdf4j-binary |
| dbpedia-live | 1504 | 1.68× | 1.69× | 1.01× | 4.69× | 4.72× | 2.79× | rdf4j-binary |
| **tiny** |  | 2.17× | 1.10× | 0.51× | 17.2× | 8.73× | 7.95× |  |
| **small** |  | 1.90× | 1.55× | 0.82× | 9.25× | 7.56× | 4.87× |  |
| **large** |  | 2.15× | 2.07× | 0.96× | 7.29× | 7.01× | 3.39× |  |
| **all** |  | 2.01× | 1.53× | 0.76× | 10.1× | 7.68× | 5.02× |  |


### Big preset compared with small preset

| Library | Task | jelly12-packed, big / small | jelly12-single, big / small | jelly11, big / small |
|---|---|---|---|---|
| jena | write | 1.22× | 1.11× | 1.08× |
| jena | read | 1.17× | 1.11× | 1.02× |
| rdf4j | write | 1.22× | 1.12× | 1.07× |
| rdf4j | read | 1.22× | 1.14× | 1.02× |


## Block C. Flat streams, low-level API compared with the integrations

Jelly 1.2, big preset, million statements per second. In the other blocks, Jelly is used through its low-level API, because its integrations with Jena and RDF4J cannot mark messages. This table shows how much faster the low-level API is on streams without messages.

| Task | Dataset | Library | Integration | Low-level API | Difference |
|---|---|---|---|---|---|
| write | muziekweb | jena | 14.4 | 14.4 | +0.3% |
| write | muziekweb | rdf4j | 13.7 | 14.1 | +3.1% |
| write | assist-iot-weather | jena | 27.4 | 28.3 | +3.1% |
| write | assist-iot-weather | rdf4j | 25.1 | 26.6 | +6.2% |
| write | nanopubs | jena | 18.0 | 19.0 | +5.3% |
| write | nanopubs | rdf4j | 17.4 | 18.6 | +6.8% |
| read | muziekweb | jena | 17.4 | 17.5 | +0.5% |
| read | muziekweb | rdf4j | 22.5 | 22.8 | +1.5% |
| read | assist-iot-weather | jena | 37.4 | 38.3 | +2.5% |
| read | assist-iot-weather | rdf4j | 40.9 | 43.3 | +5.8% |
| read | nanopubs | jena | 30.9 | 32.2 | +4.3% |
| read | nanopubs | rdf4j | 33.3 | 36.8 | +10.4% |


## Block D. Sizes

A piece is one message, or one frame in `jelly12-packed`.


### Size as a percentage of raw N-Triples/N-Quads, geometric mean over the supported datasets

| Method | n | raw | gzip, one stream | zstd, one stream | gzip, each piece | zstd, each piece |
|---|---|---|---|---|---|---|
| jena-nt | 13 | 100.0% | 4.4% | 4.1% | 13.1% | 13.9% |
| jena-nt-log | 13 | 100.3% | 4.5% | 4.1% | – | – |
| jena-ttl | 13 | 52.6% | 2.5% | 2.1% | 12.0% | 12.5% |
| jena-ttl-log | 13 | 45.8% | 2.4% | 2.1% | – | – |
| jena-rdfxml | 10 | 73.9% | 3.4% | 3.4% | 17.1% | 18.2% |
| jena-jsonld | 13 | 105.1% | 3.6% | 2.6% | 13.7% | 14.9% |
| jena-thrift | 13 | 92.1% | 4.6% | 4.2% | 15.1% | 16.3% |
| jena-protobuf | 13 | 111.5% | 5.4% | 3.9% | 18.9% | 19.4% |
| jena-jelly12-packed-small | 13 | 11.9% | 2.2% | 1.9% | 4.6% | 4.7% |
| jena-jelly12-packed-big | 13 | 10.1% | 2.0% | 1.9% | 2.3% | 2.3% |
| jena-jelly12-single-small | 13 | 12.9% | 2.2% | 1.9% | 8.3% | 8.3% |
| jena-jelly12-single-big | 13 | 11.1% | 2.0% | 1.9% | 7.0% | 7.0% |
| jena-jelly11-small | 13 | 17.1% | 2.7% | 2.3% | 8.9% | 8.8% |
| jena-jelly11-big | 13 | 15.4% | 2.5% | 2.1% | 8.2% | 8.2% |
| rdf4j-nt | 13 | 100.1% | 4.5% | 4.1% | 13.1% | 13.9% |
| rdf4j-nt-log | 13 | 100.3% | 4.5% | 4.1% | – | – |
| rdf4j-ttl | 13 | 45.7% | 2.6% | 2.3% | 12.0% | 12.4% |
| rdf4j-ttl-log | 13 | 38.6% | 2.5% | 2.2% | – | – |
| rdf4j-rdfxml | 10 | 81.1% | 3.5% | 3.0% | 18.1% | 18.9% |
| rdf4j-jsonld | 13 | 60.0% | 2.8% | 2.4% | 12.1% | 12.6% |
| rdf4j-binary | 13 | 42.6% | 2.4% | 1.9% | 14.8% | 15.4% |
| rdf4j-jelly12-packed-small | 13 | 11.9% | 2.2% | 1.9% | 4.6% | 4.7% |
| rdf4j-jelly12-packed-big | 13 | 10.1% | 2.0% | 1.9% | 2.3% | 2.3% |
| rdf4j-jelly12-single-small | 13 | 12.9% | 2.2% | 1.9% | 8.3% | 8.3% |
| rdf4j-jelly12-single-big | 13 | 11.1% | 2.0% | 1.9% | 7.0% | 7.0% |
| rdf4j-jelly11-small | 13 | 17.1% | 2.7% | 2.3% | 8.9% | 8.8% |
| rdf4j-jelly11-big | 13 | 15.4% | 2.5% | 2.1% | 8.2% | 8.2% |


### Jelly's size divided by the smallest other format of the same library (below 1: Jelly is smaller)

**raw**

| Library | Jelly, big preset | all | tiny | small | large | Datasets where Jelly is larger | Worst |
|---|---|---|---|---|---|---|---|
| jena | jelly12-packed | 0.19 | 0.16 | 0.24 | 0.13 | 0 | 0.50 (openaire-lod) |
| jena | jelly12-single | 0.21 | 0.21 | 0.26 | 0.14 | 0 | 0.52 (openaire-lod) |
| jena | jelly11 | 0.29 | 0.27 | 0.33 | 0.25 | 0 | 0.57 (openaire-lod) |
| rdf4j | jelly12-packed | 0.26 | 0.18 | 0.32 | 0.24 | 0 | 0.60 (openaire-lod) |
| rdf4j | jelly12-single | 0.29 | 0.24 | 0.34 | 0.25 | 0 | 0.62 (openaire-lod) |
| rdf4j | jelly11 | 0.40 | 0.30 | 0.44 | 0.45 | 0 | 0.69 (openaire-lod) |

**gzip, one stream**

| Library | Jelly, big preset | all | tiny | small | large | Datasets where Jelly is larger | Worst |
|---|---|---|---|---|---|---|---|
| jena | jelly12-packed | 0.80 | 0.83 | 1.01 | 0.44 | 3 | 1.47 (citypulse-traffic) |
| jena | jelly12-single | 0.82 | 0.96 | 1.04 | 0.40 | 5 | 1.45 (citypulse-traffic) |
| jena | jelly11 | 0.99 | 1.01 | 1.14 | 0.71 | 8 | 1.58 (citypulse-traffic) |
| rdf4j | jelly12-packed | 0.88 | 0.86 | 0.99 | 0.69 | 3 | 1.11 (citypulse-traffic-graphs) |
| rdf4j | jelly12-single | 0.91 | 1.00 | 1.03 | 0.62 | 6 | 1.14 (muziekweb) |
| rdf4j | jelly11 | 1.10 | 1.05 | 1.13 | 1.10 | 11 | 1.30 (lod-katrina) |

**zstd, one stream**

| Library | Jelly, big preset | all | tiny | small | large | Datasets where Jelly is larger | Worst |
|---|---|---|---|---|---|---|---|
| jena | jelly12-packed | 0.90 | 0.86 | 1.07 | 0.62 | 4 | 1.48 (citypulse-traffic) |
| jena | jelly12-single | 0.90 | 0.96 | 1.08 | 0.55 | 5 | 1.51 (citypulse-traffic) |
| jena | jelly11 | 1.03 | 1.02 | 1.17 | 0.77 | 8 | 1.63 (citypulse-traffic) |
| rdf4j | jelly12-packed | 1.01 | 0.91 | 1.07 | 0.98 | 8 | 1.39 (lod-katrina) |
| rdf4j | jelly12-single | 1.01 | 1.01 | 1.08 | 0.87 | 9 | 1.20 (lod-katrina) |
| rdf4j | jelly11 | 1.16 | 1.08 | 1.17 | 1.21 | 11 | 1.61 (assist-iot-weather-graphs) |

**gzip, each piece**

| Library | Jelly, big preset | all | tiny | small | large | Datasets where Jelly is larger | Worst |
|---|---|---|---|---|---|---|---|
| jena | jelly12-packed | 0.20 | 0.08 | 0.29 | 0.19 | 0 | 0.91 (dbpedia-live) |
| jena | jelly12-single | 0.59 | 0.49 | 0.68 | 0.53 | 0 | 0.89 (openaire-lod) |
| jena | jelly11 | 0.69 | 0.55 | 0.78 | 0.67 | 1 | 1.03 (dbpedia-live) |
| rdf4j | jelly12-packed | 0.20 | 0.09 | 0.28 | 0.20 | 0 | 0.91 (dbpedia-live) |
| rdf4j | jelly12-single | 0.59 | 0.50 | 0.66 | 0.55 | 0 | 0.90 (openaire-lod) |
| rdf4j | jelly11 | 0.70 | 0.57 | 0.76 | 0.70 | 1 | 1.03 (dbpedia-live) |

**zstd, each piece**

| Library | Jelly, big preset | all | tiny | small | large | Datasets where Jelly is larger | Worst |
|---|---|---|---|---|---|---|---|
| jena | jelly12-packed | 0.19 | 0.08 | 0.27 | 0.20 | 0 | 0.98 (dbpedia-live) |
| jena | jelly12-single | 0.57 | 0.46 | 0.64 | 0.53 | 0 | 0.94 (dbpedia-live) |
| jena | jelly11 | 0.66 | 0.52 | 0.74 | 0.65 | 1 | 1.07 (dbpedia-live) |
| rdf4j | jelly12-packed | 0.19 | 0.08 | 0.26 | 0.21 | 0 | 0.98 (dbpedia-live) |
| rdf4j | jelly12-single | 0.58 | 0.48 | 0.63 | 0.56 | 0 | 0.94 (dbpedia-live) |
| rdf4j | jelly11 | 0.67 | 0.54 | 0.73 | 0.69 | 1 | 1.07 (dbpedia-live) |


### The same, with the text message logs of the RDF Messages draft among the other formats

**raw**

| Library | Jelly, big preset | all | tiny | small | large | Datasets where Jelly is larger | Worst |
|---|---|---|---|---|---|---|---|
| jena | jelly12-packed | 0.22 | 0.23 | 0.27 | 0.14 | 0 | 0.50 (openaire-lod) |
| jena | jelly12-single | 0.25 | 0.30 | 0.28 | 0.14 | 0 | 0.52 (openaire-lod) |
| jena | jelly11 | 0.34 | 0.38 | 0.36 | 0.26 | 0 | 0.57 (openaire-lod) |
| rdf4j | jelly12-packed | 0.30 | 0.28 | 0.35 | 0.24 | 0 | 0.60 (openaire-lod) |
| rdf4j | jelly12-single | 0.34 | 0.36 | 0.37 | 0.25 | 0 | 0.62 (openaire-lod) |
| rdf4j | jelly11 | 0.47 | 0.45 | 0.48 | 0.45 | 0 | 0.69 (openaire-lod) |

**gzip, one stream**

| Library | Jelly, big preset | all | tiny | small | large | Datasets where Jelly is larger | Worst |
|---|---|---|---|---|---|---|---|
| jena | jelly12-packed | 0.82 | 0.90 | 1.02 | 0.45 | 3 | 1.49 (citypulse-traffic) |
| jena | jelly12-single | 0.84 | 1.03 | 1.06 | 0.40 | 5 | 1.47 (citypulse-traffic) |
| jena | jelly11 | 1.02 | 1.09 | 1.16 | 0.72 | 9 | 1.61 (citypulse-traffic) |
| rdf4j | jelly12-packed | 0.90 | 0.93 | 1.00 | 0.69 | 3 | 1.11 (citypulse-traffic-graphs) |
| rdf4j | jelly12-single | 0.92 | 1.07 | 1.03 | 0.62 | 8 | 1.14 (muziekweb) |
| rdf4j | jelly11 | 1.12 | 1.12 | 1.13 | 1.10 | 12 | 1.30 (lod-katrina) |

**zstd, one stream**

| Library | Jelly, big preset | all | tiny | small | large | Datasets where Jelly is larger | Worst |
|---|---|---|---|---|---|---|---|
| jena | jelly12-packed | 0.90 | 0.87 | 1.07 | 0.62 | 4 | 1.48 (citypulse-traffic) |
| jena | jelly12-single | 0.91 | 0.97 | 1.09 | 0.55 | 6 | 1.52 (citypulse-traffic) |
| jena | jelly11 | 1.04 | 1.04 | 1.17 | 0.77 | 9 | 1.63 (citypulse-traffic) |
| rdf4j | jelly12-packed | 1.01 | 0.92 | 1.07 | 0.98 | 8 | 1.39 (lod-katrina) |
| rdf4j | jelly12-single | 1.02 | 1.03 | 1.08 | 0.87 | 9 | 1.20 (lod-katrina) |
| rdf4j | jelly11 | 1.16 | 1.10 | 1.17 | 1.21 | 13 | 1.61 (assist-iot-weather-graphs) |

**gzip, each piece**

| Library | Jelly, big preset | all | tiny | small | large | Datasets where Jelly is larger | Worst |
|---|---|---|---|---|---|---|---|
| jena | jelly12-packed | 0.20 | 0.08 | 0.29 | 0.19 | 0 | 0.91 (dbpedia-live) |
| jena | jelly12-single | 0.59 | 0.49 | 0.68 | 0.53 | 0 | 0.89 (openaire-lod) |
| jena | jelly11 | 0.69 | 0.55 | 0.78 | 0.67 | 1 | 1.03 (dbpedia-live) |
| rdf4j | jelly12-packed | 0.20 | 0.09 | 0.28 | 0.20 | 0 | 0.91 (dbpedia-live) |
| rdf4j | jelly12-single | 0.59 | 0.50 | 0.66 | 0.55 | 0 | 0.90 (openaire-lod) |
| rdf4j | jelly11 | 0.70 | 0.57 | 0.76 | 0.70 | 1 | 1.03 (dbpedia-live) |

**zstd, each piece**

| Library | Jelly, big preset | all | tiny | small | large | Datasets where Jelly is larger | Worst |
|---|---|---|---|---|---|---|---|
| jena | jelly12-packed | 0.19 | 0.08 | 0.27 | 0.20 | 0 | 0.98 (dbpedia-live) |
| jena | jelly12-single | 0.57 | 0.46 | 0.64 | 0.53 | 0 | 0.94 (dbpedia-live) |
| jena | jelly11 | 0.66 | 0.52 | 0.74 | 0.65 | 1 | 1.07 (dbpedia-live) |
| rdf4j | jelly12-packed | 0.19 | 0.08 | 0.26 | 0.21 | 0 | 0.98 (dbpedia-live) |
| rdf4j | jelly12-single | 0.58 | 0.48 | 0.63 | 0.56 | 0 | 0.94 (dbpedia-live) |
| rdf4j | jelly11 | 0.67 | 0.54 | 0.73 | 0.69 | 1 | 1.07 (dbpedia-live) |


### Size of Jelly 1.2 divided by the size of Jelly 1.1, big preset

| 1.2 variant | Measure | all | tiny | small | large | Highest |
|---|---|---|---|---|---|---|
| jelly12-packed | raw | 0.65 | 0.61 | 0.73 | 0.54 | 0.88 (openaire-lod) |
| jelly12-packed | gzip, one stream | 0.80 | 0.82 | 0.88 | 0.63 | 0.94 (openaire-lod) |
| jelly12-packed | zstd, one stream | 0.87 | 0.84 | 0.91 | 0.81 | 0.96 (openaire-lod) |
| jelly12-packed | gzip, each piece | 0.28 | 0.15 | 0.37 | 0.29 | 0.89 (dbpedia-live) |
| jelly12-packed | zstd, each piece | 0.29 | 0.15 | 0.36 | 0.30 | 0.91 (dbpedia-live) |
| jelly12-single | raw | 0.72 | 0.80 | 0.78 | 0.55 | 0.91 (muziekweb) |
| jelly12-single | gzip, one stream | 0.82 | 0.95 | 0.91 | 0.56 | 1.00 (muziekweb) |
| jelly12-single | zstd, one stream | 0.88 | 0.94 | 0.93 | 0.72 | 1.02 (muziekweb) |
| jelly12-single | gzip, each piece | 0.85 | 0.88 | 0.87 | 0.79 | 0.94 (muziekweb) |
| jelly12-single | zstd, each piece | 0.86 | 0.87 | 0.87 | 0.82 | 0.93 (muziekweb) |


### Bytes per dataset

In `sizes.csv`.


## Blocks E and F. Throughput over Kafka and gRPC

Thousand statements per second, with the traffic at the sender's network interface in Mbit/s in brackets. Slow means 100 Mbit/s with a 20 ms round trip.

**kafka**

| Dataset | Method | fast, plain | fast, gzip | slow, plain | slow, gzip |
|---|---|---|---|---|---|
| muziekweb | jena-nt | 390.0 (494) | 319.5 (167) | 75.3 (100) | 195.4 (100) |
| muziekweb | jena-ttl | 377.9 (318) | 220.2 (101) | 116.5 (100) | 207.7 (100) |
| muziekweb | jena-protobuf | 445.7 (609) | 279.9 (169) | 69.7 (100) | 157.9 (100) |
| muziekweb | jena-jelly11-big | 5285.1 (1937) | 503.6 (181) | 260.1 (100) | 265.2 (100) |
| muziekweb | jena-jelly12-single-big | 5543.0 (1855) | 530.3 (179) | 284.8 (100) | 282.1 (100) |
| openaire-lod | jena-nt | 844.1 (1065) | 710.6 (157) | 74.8 (100) | 435.9 (100) |
| openaire-lod | jena-ttl | 570.3 (383) | 384.9 (80) | 141.7 (100) | 384.6 (84) |
| openaire-lod | jena-protobuf | 876.0 (1202) | 556.6 (170) | 69.1 (100) | 312.6 (100) |
| openaire-lod | jena-jelly11-big | 9444.3 (2471) | 1102.8 (217) | 367.4 (100) | 485.2 (100) |
| openaire-lod | jena-jelly12-single-big | 11820.7 (2594) | 1195.4 (212) | 437.9 (100) | 540.4 (100) |
| nanopubs | jena-nt | 598.6 (1499) | 481.2 (135) | 38.3 (100) | 342.4 (100) |
| nanopubs | jena-ttl | 385.4 (381) | 275.6 (86) | 97.3 (100) | 275.6 (90) |
| nanopubs | jena-protobuf | 674.2 (1923) | 418.9 (187) | 33.6 (100) | 214.3 (100) |
| nanopubs | jena-jelly11-big | 9497.0 (2894) | 1306.0 (246) | 313.8 (100) | 509.7 (100) |
| nanopubs | jena-jelly12-single-big | 11752.9 (2643) | 1508.8 (234) | 423.9 (100) | 618.0 (100) |
| assist-iot-weather | jena-nt | 1044.1 (1588) | 918.7 (89) | 62.7 (100) | 925.4 (93) |
| assist-iot-weather | jena-ttl | 521.0 (399) | 417.2 (33) | 124.5 (100) | 419.5 (35) |
| assist-iot-weather | jena-protobuf | 1111.4 (1828) | 869.4 (134) | 57.9 (100) | 621.7 (100) |
| assist-iot-weather | jena-jelly11-big | 15403.7 (2419) | 4009.5 (180) | 606.2 (100) | 2135.5 (100) |
| assist-iot-weather | jena-jelly12-single-big | 21361.9 (1608) | 5938.7 (199) | 1265.0 (100) | 2865.0 (100) |
| dbpedia-live | jena-nt | 1108.2 (1394) | 842.3 (96) | 76.1 (100) | 839.9 (100) |
| dbpedia-live | jena-ttl | 402.3 (426) | 299.9 (31) | 90.9 (100) | 300.1 (32) |
| dbpedia-live | jena-protobuf | 1203.7 (1617) | 741.1 (113) | 71.2 (100) | 627.3 (100) |
| dbpedia-live | jena-jelly11-big | 5745.9 (1987) | 1301.7 (143) | 277.3 (100) | 871.1 (100) |
| dbpedia-live | jena-jelly12-single-big | 8642.0 (2227) | 1828.6 (173) | 370.7 (100) | 1012.2 (100) |

**grpc**

| Dataset | Method | fast, plain | fast, gzip | slow, plain | slow, gzip |
|---|---|---|---|---|---|
| muziekweb | jena-nt | 381.6 (483) | 299.5 (145) | 75.7 (100) | 198.2 (100) |
| muziekweb | jena-protobuf | 441.1 (601) | 316.7 (190) | 70.1 (100) | 159.8 (100) |
| muziekweb | jena-jelly11-big | 3700.1 (1332) | 494.7 (175) | 265.3 (100) | 271.2 (100) |
| muziekweb | jena-jelly12-single-big | 2859.6 (938) | 508.8 (169) | 291.2 (100) | 288.6 (100) |
| openaire-lod | jena-nt | 842.5 (1067) | 670.0 (147) | 75.0 (100) | 437.2 (100) |
| openaire-lod | jena-protobuf | 900.4 (1239) | 563.9 (171) | 69.0 (100) | 314.5 (100) |
| openaire-lod | jena-jelly11-big | 5961.1 (1552) | 1052.1 (206) | 369.1 (100) | 488.4 (100) |
| openaire-lod | jena-jelly12-single-big | 6302.3 (1375) | 1123.0 (198) | 439.3 (100) | 544.4 (100) |
| nanopubs | jena-nt | 628.4 (1579) | 459.2 (128) | 38.1 (100) | 342.5 (100) |
| nanopubs | jena-protobuf | 721.4 (2064) | 403.8 (181) | 33.4 (100) | 214.1 (100) |
| nanopubs | jena-jelly11-big | 6149.5 (1873) | 1244.4 (233) | 313.7 (100) | 510.7 (100) |
| nanopubs | jena-jelly12-single-big | 6725.9 (1510) | 1408.0 (217) | 425.7 (100) | 620.8 (100) |
| assist-iot-weather | jena-nt | 1115.5 (1704) | 898.4 (87) | 62.6 (100) | 893.8 (90) |
| assist-iot-weather | jena-protobuf | 1153.0 (1902) | 833.7 (128) | 57.9 (100) | 621.8 (100) |
| assist-iot-weather | jena-jelly11-big | 11243.1 (1768) | 3852.3 (172) | 607.7 (100) | 2145.9 (100) |
| assist-iot-weather | jena-jelly12-single-big | 14470.0 (1088) | 5493.6 (182) | 1270.9 (100) | 2882.6 (100) |
| dbpedia-live | jena-nt | 1148.7 (1448) | 811.6 (93) | 75.8 (100) | 811.8 (97) |
| dbpedia-live | jena-protobuf | 1250.7 (1686) | 717.8 (110) | 70.8 (100) | 625.9 (100) |
| dbpedia-live | jena-jelly11-big | 3811.6 (1322) | 1247.5 (137) | 276.2 (100) | 867.8 (100) |
| dbpedia-live | jena-jelly12-single-big | 4924.0 (1273) | 1662.7 (157) | 369.2 (100) | 1012.4 (100) |


### Jelly compared with the best other format, over a network

**kafka, jelly12-single, big preset**

| Dataset | fast, plain | fast, gzip | slow, plain | slow, gzip |
|---|---|---|---|---|
| muziekweb | 12.4× (protobuf) | 1.66× (nt) | 2.44× (ttl) | 1.36× (ttl) |
| openaire-lod | 13.5× (protobuf) | 1.68× (nt) | 3.09× (ttl) | 1.24× (nt) |
| nanopubs | 17.4× (protobuf) | 3.14× (nt) | 4.36× (ttl) | 1.81× (nt) |
| assist-iot-weather | 19.2× (protobuf) | 6.46× (nt) | 10.2× (ttl) | 3.10× (nt) |
| dbpedia-live | 7.18× (protobuf) | 2.17× (nt) | 4.08× (ttl) | 1.21× (nt) |
| **geometric mean** | **13.2×** | **2.62×** | **4.24×** | **1.63×** |

**kafka, jelly11, big preset**

| Dataset | fast, plain | fast, gzip | slow, plain | slow, gzip |
|---|---|---|---|---|
| muziekweb | 11.9× (protobuf) | 1.58× (nt) | 2.23× (ttl) | 1.28× (ttl) |
| openaire-lod | 10.8× (protobuf) | 1.55× (nt) | 2.59× (ttl) | 1.11× (nt) |
| nanopubs | 14.1× (protobuf) | 2.71× (nt) | 3.23× (ttl) | 1.49× (nt) |
| assist-iot-weather | 13.9× (protobuf) | 4.36× (nt) | 4.87× (ttl) | 2.31× (nt) |
| dbpedia-live | 4.77× (protobuf) | 1.55× (nt) | 3.05× (ttl) | 1.04× (nt) |
| **geometric mean** | **10.4×** | **2.14×** | **3.08×** | **1.38×** |

**grpc, jelly12-single, big preset**

| Dataset | fast, plain | fast, gzip | slow, plain | slow, gzip |
|---|---|---|---|---|
| muziekweb | 6.48× (protobuf) | 1.61× (protobuf) | 3.85× (nt) | 1.46× (nt) |
| openaire-lod | 7.00× (protobuf) | 1.68× (nt) | 5.86× (nt) | 1.25× (nt) |
| nanopubs | 9.32× (protobuf) | 3.07× (nt) | 11.2× (nt) | 1.81× (nt) |
| assist-iot-weather | 12.5× (protobuf) | 6.11× (nt) | 20.3× (nt) | 3.23× (nt) |
| dbpedia-live | 3.94× (protobuf) | 2.05× (nt) | 4.87× (nt) | 1.25× (nt) |
| **geometric mean** | **7.31×** | **2.53×** | **7.57×** | **1.68×** |

**grpc, jelly11, big preset**

| Dataset | fast, plain | fast, gzip | slow, plain | slow, gzip |
|---|---|---|---|---|
| muziekweb | 8.39× (protobuf) | 1.56× (protobuf) | 3.50× (nt) | 1.37× (nt) |
| openaire-lod | 6.62× (protobuf) | 1.57× (nt) | 4.92× (nt) | 1.12× (nt) |
| nanopubs | 8.52× (protobuf) | 2.71× (nt) | 8.24× (nt) | 1.49× (nt) |
| assist-iot-weather | 9.75× (protobuf) | 4.29× (nt) | 9.70× (nt) | 2.40× (nt) |
| dbpedia-live | 3.05× (protobuf) | 1.54× (nt) | 3.64× (nt) | 1.07× (nt) |
| **geometric mean** | **6.76×** | **2.13×** | **5.50×** | **1.42×** |


### Jelly 1.2 (one frame per message) divided by 1.1, over a network

| Transport | Dataset | fast, plain | fast, gzip | slow, plain | slow, gzip |
|---|---|---|---|---|---|
| kafka | muziekweb | 1.05 | 1.05 | 1.09 | 1.06 |
| kafka | openaire-lod | 1.25 | 1.08 | 1.19 | 1.11 |
| kafka | nanopubs | 1.24 | 1.16 | 1.35 | 1.21 |
| kafka | assist-iot-weather | 1.39 | 1.48 | 2.09 | 1.34 |
| kafka | dbpedia-live | 1.50 | 1.40 | 1.34 | 1.16 |
| kafka | **geometric mean** | **1.28** | **1.22** | **1.38** | **1.17** |
| grpc | muziekweb | 0.77 | 1.03 | 1.10 | 1.06 |
| grpc | openaire-lod | 1.06 | 1.07 | 1.19 | 1.11 |
| grpc | nanopubs | 1.09 | 1.13 | 1.36 | 1.22 |
| grpc | assist-iot-weather | 1.29 | 1.43 | 2.09 | 1.34 |
| grpc | dbpedia-live | 1.29 | 1.33 | 1.34 | 1.17 |
| grpc | **geometric mean** | **1.08** | **1.19** | **1.38** | **1.18** |


### Jelly compared with the best other format, in memory and over a network

Throughput of `jelly12-single` with the big preset, divided by the best of N-Triples/N-Quads, Turtle/TriG, and Protobuf in Jena (over gRPC, without Turtle). The columns for memory are computed from block A. "Slower side" uses the slower of writing and reading, which limits the throughput if both are done at the same time on different cores. "Both" is for writing and then reading each statement. The network experiments use up to 1 million statements of each dataset, and block A uses 100,000.

| Dataset | memory, slower side | memory, write | memory, read | memory, both | kafka, fast, plain | kafka, fast, gzip | kafka, slow, plain | kafka, slow, gzip | grpc, fast, plain | grpc, fast, gzip | grpc, slow, plain | grpc, slow, gzip |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| muziekweb | 16.0× | 3.01× | 18.6× | 11.4× | 12.4× | 1.66× | 2.44× | 1.36× | 6.48× | 1.61× | 3.85× | 1.46× |
| openaire-lod | 11.9× | 4.59× | 15.0× | 9.20× | 13.5× | 1.68× | 3.09× | 1.24× | 7.00× | 1.68× | 5.86× | 1.25× |
| nanopubs | 18.1× | 5.48× | 32.9× | 15.2× | 17.4× | 3.14× | 4.36× | 1.81× | 9.32× | 3.07× | 11.2× | 1.81× |
| assist-iot-weather | 20.0× | 5.95× | 28.1× | 15.2× | 19.2× | 6.46× | 10.2× | 3.10× | 12.5× | 6.11× | 20.3× | 3.23× |
| dbpedia-live | 7.11× | 2.68× | 11.6× | 6.07× | 7.18× | 2.17× | 4.08× | 1.21× | 3.94× | 2.05× | 4.87× | 1.25× |
| **geometric mean** | **13.8×** | **4.13×** | **19.7×** | **10.8×** | **13.2×** | **2.62×** | **4.24×** | **1.63×** | **7.31×** | **2.53×** | **7.57×** | **1.68×** |


### gRPC divided by Kafka, statements per second

| Method | fast, plain | fast, gzip | slow, plain | slow, gzip |
|---|---|---|---|---|
| jena-nt | 1.03 (0.98–1.07) | 0.96 (0.94–0.98) | 1.00 (1.00–1.01) | 0.99 (0.97–1.01) |
| jena-protobuf | 1.03 (0.99–1.07) | 1.01 (0.96–1.13) | 1.00 (0.99–1.01) | 1.00 (1.00–1.01) |
| jena-jelly11-big | 0.67 (0.63–0.73) | 0.96 (0.95–0.98) | 1.00 (1.00–1.02) | 1.01 (1.00–1.02) |
| jena-jelly12-single-big | 0.57 (0.52–0.68) | 0.93 (0.91–0.96) | 1.01 (1.00–1.02) | 1.01 (1.00–1.02) |

Geometric mean over the five datasets, with the lowest and highest dataset in brackets.


### Processor use in cores, median

| Transport | Dataset | Method | fast, plain: sender / receiver / broker | fast, gzip: sender / receiver / broker | slow, plain: sender / receiver / broker | slow, gzip: sender / receiver / broker |
|---|---|---|---|---|---|---|
| kafka | muziekweb | jena-nt | 0.3 / 1.0 / 0.1 | 1.0 / 1.0 / 0.1 | 0.1 / 0.2 / 0.1 | 0.7 / 0.6 / 0.1 |
| kafka | muziekweb | jena-ttl | 1.1 / 1.0 / 0.1 | 1.1 / 0.8 / 0.1 | 0.4 / 0.3 / 0.1 | 1.2 / 0.7 / 0.1 |
| kafka | muziekweb | jena-protobuf | 0.3 / 1.0 / 0.1 | 1.1 / 1.0 / 0.1 | 0.1 / 0.2 / 0.1 | 0.7 / 0.5 / 0.1 |
| kafka | muziekweb | jena-jelly11-big | 1.1 / 0.7 / 0.3 | 1.1 / 0.4 / 0.1 | 0.2 / 0.1 / 0.1 | 0.8 / 0.2 / 0.1 |
| kafka | muziekweb | jena-jelly12-single-big | 1.1 / 0.8 / 0.3 | 1.1 / 0.4 / 0.1 | 0.2 / 0.1 / 0.1 | 0.8 / 0.2 / 0.1 |
| kafka | openaire-lod | jena-nt | 0.4 / 1.0 / 0.2 | 1.1 / 1.0 / 0.1 | 0.1 / 0.1 / 0.0 | 0.7 / 0.6 / 0.1 |
| kafka | openaire-lod | jena-ttl | 1.1 / 0.7 / 0.1 | 1.1 / 0.6 / 0.1 | 0.3 / 0.2 / 0.0 | 1.1 / 0.6 / 0.1 |
| kafka | openaire-lod | jena-protobuf | 0.4 / 1.0 / 0.2 | 1.1 / 0.9 / 0.1 | 0.1 / 0.1 / 0.0 | 0.7 / 0.5 / 0.1 |
| kafka | openaire-lod | jena-jelly11-big | 1.1 / 0.9 / 0.4 | 1.1 / 0.4 / 0.1 | 0.1 / 0.1 / 0.0 | 0.6 / 0.2 / 0.1 |
| kafka | openaire-lod | jena-jelly12-single-big | 1.2 / 0.9 / 0.4 | 1.1 / 0.4 / 0.1 | 0.1 / 0.1 / 0.1 | 0.6 / 0.2 / 0.0 |
| kafka | nanopubs | jena-nt | 0.5 / 1.0 / 0.2 | 1.1 / 1.0 / 0.1 | 0.1 / 0.1 / 0.0 | 0.9 / 0.7 / 0.1 |
| kafka | nanopubs | jena-ttl | 1.1 / 0.7 / 0.1 | 1.1 / 0.6 / 0.1 | 0.3 / 0.2 / 0.0 | 1.1 / 0.7 / 0.1 |
| kafka | nanopubs | jena-protobuf | 0.4 / 1.0 / 0.3 | 1.1 / 0.8 / 0.1 | 0.0 / 0.1 / 0.0 | 0.6 / 0.4 / 0.0 |
| kafka | nanopubs | jena-jelly11-big | 1.1 / 0.9 / 0.5 | 1.1 / 0.4 / 0.1 | 0.1 / 0.1 / 0.1 | 0.5 / 0.2 / 0.0 |
| kafka | nanopubs | jena-jelly12-single-big | 1.1 / 0.7 / 0.4 | 1.1 / 0.4 / 0.1 | 0.1 / 0.0 / 0.0 | 0.5 / 0.2 / 0.1 |
| kafka | assist-iot-weather | jena-nt | 0.5 / 1.1 / 0.2 | 1.1 / 1.0 / 0.1 | 0.1 / 0.1 / 0.1 | 1.1 / 1.0 / 0.1 |
| kafka | assist-iot-weather | jena-ttl | 1.1 / 0.6 / 0.1 | 1.1 / 0.5 / 0.1 | 0.3 / 0.1 / 0.0 | 1.1 / 0.5 / 0.1 |
| kafka | assist-iot-weather | jena-protobuf | 0.4 / 1.1 / 0.3 | 1.1 / 1.0 / 0.1 | 0.1 / 0.1 / 0.1 | 0.9 / 0.6 / 0.1 |
| kafka | assist-iot-weather | jena-jelly11-big | 1.1 / 1.0 / 0.4 | 1.1 / 0.5 / 0.1 | 0.1 / 0.1 / 0.0 | 0.6 / 0.3 / 0.0 |
| kafka | assist-iot-weather | jena-jelly12-single-big | 1.1 / 0.8 / 0.3 | 1.1 / 0.5 / 0.1 | 0.1 / 0.1 / 0.0 | 0.6 / 0.2 / 0.1 |
| kafka | dbpedia-live | jena-nt | 0.5 / 1.0 / 0.2 | 1.0 / 0.9 / 0.1 | 0.1 / 0.1 / 0.0 | 1.0 / 0.8 / 0.1 |
| kafka | dbpedia-live | jena-ttl | 1.1 / 0.5 / 0.1 | 1.0 / 0.4 / 0.1 | 0.3 / 0.1 / 0.0 | 1.1 / 0.4 / 0.1 |
| kafka | dbpedia-live | jena-protobuf | 0.5 / 1.1 / 0.2 | 1.0 / 0.8 / 0.1 | 0.1 / 0.1 / 0.0 | 1.0 / 0.6 / 0.0 |
| kafka | dbpedia-live | jena-jelly11-big | 1.1 / 0.8 / 0.3 | 1.1 / 0.3 / 0.1 | 0.1 / 0.1 / 0.0 | 0.7 / 0.2 / 0.0 |
| kafka | dbpedia-live | jena-jelly12-single-big | 1.1 / 0.8 / 0.3 | 1.1 / 0.4 / 0.1 | 0.1 / 0.1 / 0.0 | 0.6 / 0.2 / 0.1 |
| grpc | muziekweb | jena-nt | 0.3 / 1.1 | 0.9 / 1.1 | 0.1 / 0.3 | 0.6 / 0.7 |
| grpc | muziekweb | jena-protobuf | 0.3 / 1.1 | 1.0 / 1.0 | 0.1 / 0.2 | 0.5 / 0.6 |
| grpc | muziekweb | jena-jelly11-big | 1.1 / 1.1 | 1.0 / 0.4 | 0.2 / 0.2 | 0.6 / 0.3 |
| grpc | muziekweb | jena-jelly12-single-big | 1.1 / 0.9 | 1.1 / 0.5 | 0.2 / 0.2 | 0.6 / 0.3 |
| grpc | openaire-lod | jena-nt | 0.6 / 1.1 | 1.0 / 1.0 | 0.1 / 0.2 | 0.7 / 0.7 |
| grpc | openaire-lod | jena-protobuf | 0.5 / 1.1 | 1.0 / 0.9 | 0.1 / 0.1 | 0.6 / 0.5 |
| grpc | openaire-lod | jena-jelly11-big | 1.1 / 0.8 | 1.1 / 0.4 | 0.1 / 0.1 | 0.5 / 0.2 |
| grpc | openaire-lod | jena-jelly12-single-big | 1.1 / 0.7 | 1.0 / 0.4 | 0.1 / 0.1 | 0.5 / 0.2 |
| grpc | nanopubs | jena-nt | 0.7 / 1.1 | 1.0 / 0.9 | 0.1 / 0.1 | 0.8 / 0.7 |
| grpc | nanopubs | jena-protobuf | 0.7 / 1.2 | 1.0 / 0.7 | 0.1 / 0.1 | 0.6 / 0.4 |
| grpc | nanopubs | jena-jelly11-big | 1.1 / 0.7 | 1.0 / 0.4 | 0.1 / 0.1 | 0.5 / 0.2 |
| grpc | nanopubs | jena-jelly12-single-big | 1.1 / 0.6 | 1.0 / 0.4 | 0.1 / 0.1 | 0.5 / 0.2 |
| grpc | assist-iot-weather | jena-nt | 0.8 / 1.1 | 1.0 / 0.9 | 0.1 / 0.1 | 1.0 / 0.9 |
| grpc | assist-iot-weather | jena-protobuf | 1.1 / 1.1 | 1.0 / 0.8 | 0.1 / 0.1 | 0.8 / 0.6 |
| grpc | assist-iot-weather | jena-jelly11-big | 1.1 / 0.9 | 1.1 / 0.5 | 0.1 / 0.1 | 0.6 / 0.3 |
| grpc | assist-iot-weather | jena-jelly12-single-big | 1.1 / 0.7 | 1.1 / 0.5 | 0.2 / 0.1 | 0.6 / 0.3 |
| grpc | dbpedia-live | jena-nt | 0.7 / 1.1 | 1.0 / 0.8 | 0.1 / 0.1 | 1.0 / 0.9 |
| grpc | dbpedia-live | jena-protobuf | 1.0 / 1.1 | 1.0 / 0.7 | 0.1 / 0.1 | 0.9 / 0.6 |
| grpc | dbpedia-live | jena-jelly11-big | 1.1 / 0.6 | 1.0 / 0.3 | 0.2 / 0.1 | 0.7 / 0.2 |
| grpc | dbpedia-live | jena-jelly12-single-big | 1.0 / 0.5 | 1.0 / 0.3 | 0.1 / 0.1 | 0.7 / 0.2 |


## Block H. Throughput of the transport only

The last column is the throughput in blocks E and F (fast, plain), as a percentage of the throughput here.

| Transport | Dataset | Method | M messages/s | M statements/s | Mbit/s | Sender cores | Receiver cores | Broker cores | Reached in blocks E and F |
|---|---|---|---|---|---|---|---|---|---|
| grpc | muziekweb | jena-jelly11-big | 1.48 | 7.66 | 2686 | 1.0 | 1.6 | – | 48% |
| grpc | muziekweb | jena-jelly12-single-big | 1.46 | 7.56 | 2410 | 0.8 | 1.5 | – | 38% |
| grpc | muziekweb | jena-nt | 0.85 | 4.41 | 5509 | 1.2 | 1.4 | – | 9% |
| grpc | muziekweb | jena-protobuf | 0.79 | 4.07 | 5483 | 1.1 | 1.3 | – | 11% |
| grpc | openaire-lod | jena-jelly11-big | 1.02 | 20.4 | 5260 | 1.1 | 1.5 | – | 29% |
| grpc | openaire-lod | jena-jelly12-single-big | 1.15 | 23.2 | 4996 | 1.1 | 1.6 | – | 27% |
| grpc | openaire-lod | jena-nt | 0.24 | 4.77 | 5997 | 1.2 | 0.7 | – | 18% |
| grpc | openaire-lod | jena-protobuf | 0.21 | 4.22 | 5776 | 1.2 | 0.7 | – | 21% |
| grpc | nanopubs | jena-jelly11-big | 0.57 | 19.0 | 5737 | 1.1 | 1.1 | – | 32% |
| grpc | nanopubs | jena-jelly12-single-big | 0.74 | 24.8 | 5518 | 1.2 | 1.2 | – | 27% |
| grpc | nanopubs | jena-nt | 0.06 | 2.16 | 5389 | 1.1 | 0.5 | – | 29% |
| grpc | nanopubs | jena-protobuf | 0.06 | 1.89 | 5390 | 1.1 | 0.5 | – | 38% |
| grpc | assist-iot-weather | jena-jelly11-big | 0.37 | 42.5 | 6642 | 1.2 | 1.0 | – | 26% |
| grpc | assist-iot-weather | jena-jelly12-single-big | 0.69 | 79.1 | 5888 | 1.2 | 1.2 | – | 18% |
| grpc | assist-iot-weather | jena-nt | 0.03 | 3.55 | 5396 | 1.1 | 0.5 | – | 31% |
| grpc | assist-iot-weather | jena-protobuf | 0.03 | 3.33 | 5474 | 1.2 | 0.5 | – | 35% |
| grpc | dbpedia-live | jena-jelly11-big | 0.03 | 16.0 | 5518 | 1.1 | 0.5 | – | 24% |
| grpc | dbpedia-live | jena-jelly12-single-big | 0.04 | 21.1 | 5419 | 1.1 | 0.5 | – | 23% |
| grpc | dbpedia-live | jena-nt | 0.01 | 4.43 | 5567 | 1.1 | 0.4 | – | 26% |
| grpc | dbpedia-live | jena-protobuf | 0.01 | 4.12 | 5530 | 1.1 | 0.4 | – | 30% |
| kafka | muziekweb | jena-jelly11-big | 3.77 | 19.5 | 6839 | 1.3 | 0.7 | 1.5 | 27% |
| kafka | muziekweb | jena-jelly12-single-big | 3.73 | 19.3 | 6159 | 1.2 | 0.6 | 1.2 | 29% |
| kafka | muziekweb | jena-nt | 1.39 | 7.18 | 8957 | 1.6 | 0.7 | 1.3 | 5% |
| kafka | muziekweb | jena-protobuf | 1.30 | 6.74 | 9087 | 1.7 | 0.6 | 1.3 | 7% |
| kafka | muziekweb | jena-ttl | 2.06 | 10.7 | 8551 | 1.9 | 0.7 | 1.3 | 4% |
| kafka | openaire-lod | jena-jelly11-big | 1.68 | 33.8 | 8703 | 1.7 | 0.7 | 1.3 | 28% |
| kafka | openaire-lod | jena-jelly12-single-big | 1.99 | 40.0 | 8598 | 1.9 | 0.7 | 1.3 | 30% |
| kafka | openaire-lod | jena-nt | 0.36 | 7.20 | 9051 | 0.9 | 0.5 | 1.3 | 12% |
| kafka | openaire-lod | jena-protobuf | 0.34 | 6.77 | 9250 | 0.9 | 0.5 | 1.4 | 13% |
| kafka | openaire-lod | jena-ttl | 0.69 | 13.8 | 9182 | 1.2 | 0.6 | 1.3 | 4% |
| kafka | nanopubs | jena-jelly11-big | 0.90 | 30.3 | 9160 | 1.3 | 0.6 | 1.4 | 31% |
| kafka | nanopubs | jena-jelly12-single-big | 1.20 | 40.4 | 8980 | 1.6 | 0.6 | 1.4 | 29% |
| kafka | nanopubs | jena-nt | 0.11 | 3.71 | 9283 | 0.6 | 0.4 | 1.3 | 16% |
| kafka | nanopubs | jena-protobuf | 0.10 | 3.25 | 9240 | 0.6 | 0.4 | 1.3 | 21% |
| kafka | nanopubs | jena-ttl | 0.27 | 9.22 | 9077 | 0.8 | 0.4 | 1.3 | 4% |
| kafka | assist-iot-weather | jena-jelly11-big | 0.52 | 59.4 | 9277 | 1.0 | 0.5 | 1.4 | 26% |
| kafka | assist-iot-weather | jena-jelly12-single-big | 1.07 | 122.6 | 9133 | 1.5 | 0.6 | 1.4 | 17% |
| kafka | assist-iot-weather | jena-nt | 0.05 | 6.10 | 9268 | 0.5 | 0.4 | 1.4 | 17% |
| kafka | assist-iot-weather | jena-protobuf | 0.05 | 5.48 | 9001 | 0.4 | 0.4 | 1.3 | 20% |
| kafka | assist-iot-weather | jena-ttl | 0.10 | 11.8 | 9007 | 0.6 | 0.4 | 1.3 | 4% |
| kafka | dbpedia-live | jena-jelly11-big | 0.05 | 25.9 | 8955 | 0.5 | 0.4 | 1.3 | 22% |
| kafka | dbpedia-live | jena-jelly12-single-big | 0.07 | 35.9 | 9231 | 0.5 | 0.4 | 1.4 | 24% |
| kafka | dbpedia-live | jena-nt | 0.01 | 7.33 | 9205 | 0.3 | 0.4 | 1.4 | 15% |
| kafka | dbpedia-live | jena-protobuf | 0.01 | 6.67 | 8944 | 0.3 | 0.4 | 1.3 | 18% |
| kafka | dbpedia-live | jena-ttl | 0.02 | 8.75 | 9234 | 0.3 | 0.4 | 1.3 | 5% |


## Block G. Latency

Time from the planned start of the burst until the receiver has parsed the message, in microseconds: median / 95th / 99th percentile. § refers to the median latency.

**kafka**

| Dataset | Method | 1 message per burst | 16 messages per burst |
|---|---|---|---|
| muziekweb | jena-nt | 279 / 384 / 463 § | 626 / 919 / 1012 |
| muziekweb | jena-ttl | 286 / 389 / 482 | 918 / 1126 / 1217 |
| muziekweb | jena-protobuf | 269 / 358 / 459 | 588 / 837 / 944 |
| muziekweb | jena-jelly11-big | 257 / 331 / 414 § | 435 / 601 / 687 |
| muziekweb | jena-jelly12-single-big | 259 / 356 / 443 § | 421 / 592 / 672 |
| openaire-lod | jena-nt | 321 / 434 / 500 | 950 / 1230 / 1366 |
| openaire-lod | jena-ttl | 341 / 455 / 516 | 1078 / 1380 / 1489 |
| openaire-lod | jena-protobuf | 319 / 421 / 506 | 934 / 1216 / 1342 |
| openaire-lod | jena-jelly11-big | 243 / 323 / 414 § | 540 / 876 / 979 |
| openaire-lod | jena-jelly12-single-big | 250 / 340 / 424 | 513 / 778 / 894 |
| nanopubs | jena-nt | 380 / 498 / 574 | 1247 / 1709 / 1841 § |
| nanopubs | jena-ttl | 464 / 571 / 633 | 1344 / 2137 / 2275 |
| nanopubs | jena-protobuf | 375 / 489 / 580 | 1262 / 1637 / 1750 |
| nanopubs | jena-jelly11-big | 253 / 344 / 429 | 684 / 973 / 1059 |
| nanopubs | jena-jelly12-single-big | 251 / 337 / 408 | 604 / 927 / 1011 |
| assist-iot-weather | jena-nt | 447 / 546 / 647 | 1587 / 2416 / 2547 |
| assist-iot-weather | jena-ttl | 642 / 794 / 925 | 2234 / 3834 / 3888 |
| assist-iot-weather | jena-protobuf | 459 / 607 / 688 | 1621 / 2415 / 2566 |
| assist-iot-weather | jena-jelly11-big | 277 / 363 / 452 | 864 / 1061 / 1155 |
| assist-iot-weather | jena-jelly12-single-big | 251 / 346 / 418 § | 786 / 991 / 1081 |
| dbpedia-live | jena-nt | 819 / 3120 / 3478 | 3740 / 12417 / 20188 |
| dbpedia-live | jena-ttl | 1888 / 3588 / 7420 | 12254 / 204377 / 265163 |
| dbpedia-live | jena-protobuf | 772 / 2819 / 3241 | 3530 / 11935 / 19269 |
| dbpedia-live | jena-jelly11-big | 435 / 1029 / 1197 | 1288 / 2779 / 4178 |
| dbpedia-live | jena-jelly12-single-big | 424 / 712 / 808 | 1188 / 2124 / 2897 |

**grpc**

| Dataset | Method | 1 message per burst | 16 messages per burst |
|---|---|---|---|
| muziekweb | jena-nt | 53 / 76 / 94 | 215 / 313 / 343 |
| muziekweb | jena-protobuf | 53 / 71 / 93 | 190 / 272 / 303 |
| muziekweb | jena-jelly11-big | 41 / 56 / 79 | 84 / 116 / 147 |
| muziekweb | jena-jelly12-single-big | 43 / 65 / 92 | 94 / 128 / 161 |
| openaire-lod | jena-nt | 71 / 98 / 125 | 362 / 532 / 571 |
| openaire-lod | jena-protobuf | 70 / 98 / 119 | 321 / 483 / 524 |
| openaire-lod | jena-jelly11-big | 43 / 60 / 98 § | 118 / 159 / 209 |
| openaire-lod | jena-jelly12-single-big | 42 / 64 / 88 | 117 / 160 / 227 § |
| nanopubs | jena-nt | 121 / 148 / 180 | 632 / 1028 / 1049 |
| nanopubs | jena-protobuf | 100 / 127 / 149 | 500 / 840 / 869 |
| nanopubs | jena-jelly11-big | 47 / 69 / 93 | 140 / 180 / 211 |
| nanopubs | jena-jelly12-single-big | 47 / 72 / 103 | 145 / 183 / 218 |
| assist-iot-weather | jena-nt | 206 / 241 / 266 | 1139 / 1865 / 1905 |
| assist-iot-weather | jena-protobuf | 189 / 231 / 255 | 1025 / 1732 / 1772 |
| assist-iot-weather | jena-jelly11-big | 56 / 82 / 109 | 253 / 314 / 351 |
| assist-iot-weather | jena-jelly12-single-big | 51 / 75 / 103 | 208 / 254 / 294 |
| dbpedia-live | jena-nt | 682 / 1136 / 2900 § | 3475 / 12446 / 19952 |
| dbpedia-live | jena-protobuf | 645 / 2763 / 3041 | 3160 / 11703 / 18626 |
| dbpedia-live | jena-jelly11-big | 188 / 369 / 930 § | 1270 / 3792 / 5902 |
| dbpedia-live | jena-jelly12-single-big | 171 / 582 / 676 § | 1042 / 2848 / 4426 |


### Jelly's latency divided by the best other format's (below 1: Jelly is faster)

| Transport | Jelly | Percentile | Burst | muziekweb | openaire-lod | nanopubs | assist-iot-weather | dbpedia-live | Geometric mean |
|---|---|---|---|---|---|---|---|---|---|
| kafka | jelly12-single | p50 | 1 | 0.96 | 0.78 | 0.67 | 0.56 | 0.55 | **0.69** |
| kafka | jelly12-single | p50 | 16 | 0.72 | 0.55 | 0.48 | 0.50 | 0.34 | **0.50** |
| kafka | jelly12-single | p99 | 1 | 0.97 | 0.85 | 0.71 | 0.65 | 0.25 | **0.62** |
| kafka | jelly12-single | p99 | 16 | 0.71 | 0.67 | 0.58 | 0.42 | 0.15 | **0.45** |
| kafka | jelly11 | p50 | 1 | 0.95 | 0.76 | 0.67 | 0.62 | 0.56 | **0.70** |
| kafka | jelly11 | p50 | 16 | 0.74 | 0.58 | 0.55 | 0.54 | 0.36 | **0.54** |
| kafka | jelly11 | p99 | 1 | 0.90 | 0.83 | 0.75 | 0.70 | 0.37 | **0.68** |
| kafka | jelly11 | p99 | 16 | 0.73 | 0.73 | 0.61 | 0.45 | 0.22 | **0.50** |
| grpc | jelly12-single | p50 | 1 | 0.82 | 0.61 | 0.47 | 0.27 | 0.27 | **0.44** |
| grpc | jelly12-single | p50 | 16 | 0.49 | 0.36 | 0.29 | 0.20 | 0.33 | **0.32** |
| grpc | jelly12-single | p99 | 1 | 0.99 | 0.74 | 0.69 | 0.40 | 0.23 | **0.54** |
| grpc | jelly12-single | p99 | 16 | 0.53 | 0.43 | 0.25 | 0.17 | 0.24 | **0.30** |
| grpc | jelly11 | p50 | 1 | 0.77 | 0.61 | 0.47 | 0.30 | 0.29 | **0.45** |
| grpc | jelly11 | p50 | 16 | 0.44 | 0.37 | 0.28 | 0.25 | 0.40 | **0.34** |
| grpc | jelly11 | p99 | 1 | 0.85 | 0.82 | 0.63 | 0.43 | 0.32 | **0.57** |
| grpc | jelly11 | p99 | 16 | 0.49 | 0.40 | 0.24 | 0.20 | 0.32 | **0.31** |

In these cases, bursts started more than 1 ms late, because the sender was still processing the previous one (largest delay in a sweep, median of the sweeps): kafka dbpedia-live jena-ttl 16: 268 ms. This is included in the latency. In all other cases, the delay was at most 15 microseconds.


## Variability between the sweeps

| Block | Results | Median difference | Largest | Over 10% |
|---|---|---|---|---|
| A, write | 293 | 1.0% | 24.2% | 5 |
| A, read | 293 | 1.1% | 9.1% | 0 |
| E and F | 180 | 0.3% | 7.2% | 0 |
| G, median | 90 | 4.0% | 34.7% | 11 |
| G, 99th percentile | 90 | 4.9% | 99.3% | 18 |

Results in which the sweeps differ by more than 10%:

| Block | Result | Difference |
|---|---|---|
| A, write | linked-spending rdf4j-nt write | 24% |
| A, write | lod-katrina rdf4j-nt write | 16% |
| A, write | muziekweb jena-rdfxml write | 14% |
| A, write | officegraph jena-jelly11-small write | 10% |
| A, write | openaire-lod jena-rdfxml write | 20% |
| G, median | grpc dbpedia-live jena-jelly11-big 1 | 10% |
| G, median | grpc dbpedia-live jena-jelly12-single-big 1 | 12% |
| G, median | grpc dbpedia-live jena-nt 1 | 16% |
| G, median | grpc openaire-lod jena-jelly11-big 1 | 12% |
| G, median | grpc openaire-lod jena-jelly12-single-big 16 | 35% |
| G, median | kafka assist-iot-weather jena-jelly12-single-big 1 | 14% |
| G, median | kafka muziekweb jena-jelly11-big 1 | 14% |
| G, median | kafka muziekweb jena-jelly12-single-big 1 | 11% |
| G, median | kafka muziekweb jena-nt 1 | 22% |
| G, median | kafka nanopubs jena-nt 16 | 11% |
| G, median | kafka openaire-lod jena-jelly11-big 1 | 11% |
