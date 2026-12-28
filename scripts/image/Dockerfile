# Image for the sender and the receiver, with tools to slow down and check the network. The JDK, the
# compiled code, and the data are mounted from the host.
FROM ubuntu:24.04
RUN apt-get update && apt-get install -y --no-install-recommends iproute2 iperf3 iputils-ping ethtool && rm -rf /var/lib/apt/lists/*
