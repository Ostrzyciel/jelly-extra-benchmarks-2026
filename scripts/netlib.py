"""Runs one Kafka or gRPC measurement in Docker containers. Used by runner.py and net-check.py.

All containers are named jellybench-* and are on the Docker network jellybench-net. The sender's
outgoing traffic is slowed down inside the sender's own container.
"""
import json, os, shlex, subprocess, sys, time

import config

NET = "jellybench-net"
TOOLS = "jellybench-tools:1"
KAFKA = "apache/kafka:4.2.0"
NETEM = "tc qdisc replace dev eth0 root netem delay 20ms rate 100mbit limit 400"

# The flags of the in-memory benchmarks (CommonParams), with a larger heap for up to a million
# statements and 64 MB of unsent data
JVM = """-server -Xnoclassgc -Xms8g -Xmx8g -Xss2m -XX:NewSize=5g -XX:MaxNewSize=5g
-XX:InitialCodeCacheSize=512m -XX:ReservedCodeCacheSize=512m -XX:NonNMethodCodeHeapSize=32m
-XX:NonProfiledCodeHeapSize=240m -XX:ProfiledCodeHeapSize=240m -XX:TLABSize=4m -XX:-ResizeTLAB
-XX:+UseParallelGC -XX:+UseCompactObjectHeaders -XX:-UseAdaptiveSizePolicy -XX:MaxInlineLevel=20
-XX:InlineSmallCode=2500 -XX:+AlwaysPreTouch -XX:-UseDynamicNumberOfGCThreads
-XX:-UseDynamicNumberOfCompilerThreads -XX:+UseNUMA -XX:-UseAdaptiveNUMAChunkSizing
-XX:+PerfDisableSharedMem -XX:-UsePerfData -XX:+UnlockExperimentalVMOptions
-XX:+TrustFinalNonStaticFields -Dorg.slf4j.simpleLogger.defaultLogLevel=warn""".split()

BROKER_ENV = {
    "KAFKA_NODE_ID": 1,
    "KAFKA_PROCESS_ROLES": "broker,controller",
    "KAFKA_LISTENERS": "PLAINTEXT://:9092,CONTROLLER://:9093",
    "KAFKA_ADVERTISED_LISTENERS": "PLAINTEXT://jellybench-broker:9092",
    "KAFKA_CONTROLLER_LISTENER_NAMES": "CONTROLLER",
    "KAFKA_LISTENER_SECURITY_PROTOCOL_MAP": "CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT",
    "KAFKA_CONTROLLER_QUORUM_VOTERS": "1@localhost:9093",
    "KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR": 1,
    "KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR": 1,
    "KAFKA_TRANSACTION_STATE_LOG_MIN_ISR": 1,
    "KAFKA_AUTO_CREATE_TOPICS_ENABLE": "false",
    "KAFKA_MESSAGE_MAX_BYTES": 32 << 20,
    "KAFKA_SOCKET_REQUEST_MAX_BYTES": 128 << 20,
    # -1: the operating system sets the size. The default of 100 KB would limit a connection with a
    # round trip of 20 ms to about 40 Mbit/s.
    "KAFKA_SOCKET_SEND_BUFFER_BYTES": -1,
    "KAFKA_SOCKET_RECEIVE_BUFFER_BYTES": -1,
    # The log grows by up to 1 GB per second. By default, the broker starts to
    # delete old data 30 s after its start, and then does it every 5 minutes.
    "KAFKA_LOG_RETENTION_CHECK_INTERVAL_MS": 1000,
    "KAFKA_LOG_INITIAL_TASK_DELAY_MS": 500,
    "KAFKA_LOG_DIRS": "/logs",
    "KAFKA_HEAP_OPTS": "-Xms4g -Xmx4g",
}


def sh(*args, timeout=60, check=True):
    p = subprocess.run([str(a) for a in args], capture_output=True, text=True, timeout=timeout)
    if check and p.returncode:
        raise RuntimeError(f"{args[:4]} failed: {(p.stdout + p.stderr)[-2000:]}")
    return p.stdout.strip()


def check():
    """Exits with a message if Docker or one of the images is missing."""
    for image, command in ((TOOLS, f"docker build -t {TOOLS} scripts/image"), (KAFKA, f"docker pull {KAFKA}")):
        try:
            sh("docker", "image", "inspect", image)
        except FileNotFoundError:
            sys.exit("Docker is not installed.")
        except RuntimeError as e:
            sys.exit(f"The Docker image {image} is not available. Get it with: {command}\n{e}")


def containers():
    return sh("docker", "ps", "-a", "--filter", "name=^/?jellybench-", "--format", "{{.Names}}").split()


def remove(*names):
    """Removes only the containers of this benchmark."""
    assert all(n.startswith("jellybench-") for n in names), names
    if names:
        sh("docker", "rm", "-f", *names, check=False)


def ensure_network():
    if NET not in sh("docker", "network", "ls", "--format", "{{.Name}}").split():
        sh("docker", "network", "create", NET)


def keep_awake(on):
    """Starts or removes a container with one process on every core, which wakes up every millisecond.
    This prevents the cores from entering a deep sleep, from which waking up takes 0.4 to 1 ms on a DGX Spark."""
    name = "jellybench-awake"
    running = sh("docker", "ps", "--filter", f"name=^/?{name}$", "--format", "{{.Names}}") != ""
    if on == running:
        return
    remove(name)
    if on:
        tick = "perl -e 'while (1) { select(undef, undef, undef, 0.001) }'"
        sh("docker", "run", "-d", "--init", "--name", name, "--network", "none", TOOLS, "bash", "-c",
           f"for c in $(seq 0 {os.cpu_count() - 1}); do taskset -c $c {tick} & done; wait")


def broker_running():
    return sh("docker", "ps", "--filter", "name=^/?jellybench-broker$", "--format", "{{.Names}}") != ""


def start_broker():
    ensure_network()
    remove("jellybench-broker")
    env = [x for k, v in BROKER_ENV.items() for x in ("-e", f"{k}={v}")]
    # The data is kept in memory, so that the disk does not influence the results
    sh("docker", "run", "-d", "--name", "jellybench-broker", "--network", NET,
       "--cpuset-cpus", config.BROKER_CPUS, "--tmpfs", "/logs:rw,size=20g,mode=1777", *env, KAFKA)
    end = time.time() + 60
    while time.time() < end:
        if "Kafka Server started" in sh("docker", "logs", "jellybench-broker", check=False):
            return
        time.sleep(0.5)
    raise RuntimeError("the broker did not start: " + sh("docker", "logs", "--tail", "20", "jellybench-broker"))


def run_container(role, name, cpus, args, workdir, shaped, jvm=JVM):
    cp, java_home = f"{config.STAGE}/net/cp.txt", os.path.dirname(os.path.dirname(config.java()))
    java = f"setpriv --reuid {os.getuid()} --regid {os.getgid()} --clear-groups " \
           f"{shlex.quote(java_home)}/bin/java {' '.join(jvm)} -cp \"$(cat {shlex.quote(cp)})\" eu.neverblink.jelly.netbench.Main {role} {shlex.join(args)}"
    # The limit of netem is a number of packets, and offloading would make the packets larger
    shape = f"ethtool -K eth0 tso off gso off >/dev/null; {NETEM} || exit 9; " if shaped else ""
    # When the sender ends, its last packets are still in the delayed queue. They are lost if the container
    # stops immediately, and the receiver then waits for them until the time limit.
    java = f"{java}; status=$?; sleep 2; exit $status" if shaped else f"exec {java}"
    sh("docker", "run", "-d", "--name", name, "--network", NET, "--cpuset-cpus", cpus,
       *(["--cap-add", "NET_ADMIN"] if shaped else []),
       *(x for d in (config.STAGE, config.DATA, java_home) for x in ("-v", f"{d}:{d}:ro")),
       "-v", f"{workdir}:{workdir}", "-w", workdir, TOOLS, "bash", "-c", shape + java)


def measure(entry, workdir, suffix="", timeout=180, stop=lambda: False, jvm=JVM):
    """Runs one entry and returns the receiver's result. `entry` has the keys transport, task,
    dataset, method, and optionally gzip, slow, burst and other arguments for the processes."""
    ensure_network()
    r, s = f"jellybench-receiver{suffix}", f"jellybench-sender{suffix}"
    remove(r, s)
    keep_awake(entry.get("awake", True))
    if entry["transport"] == "kafka" and not broker_running():
        start_broker()
    out = f"{workdir}/net-result{suffix}.json"
    if os.path.exists(out):
        os.remove(out)
    skip = {"slow", "awake", "block", "sweep", "id", "phase"}
    args = [f"{k}={str(v).lower() if isinstance(v, bool) else v}" for k, v in entry.items() if k not in skip]
    args += [f"receiver={r}", f"sender={s}", "broker=jellybench-broker:9092",
             f"topic=bench-{time.time_ns()}", f"out={out}"]
    try:
        run_container("receiver", r, config.RECEIVER_CPUS, args, workdir, False, jvm)
        run_container("sender", s, config.SENDER_CPUS, args, workdir, bool(entry.get("slow")), jvm)
        end = time.time() + timeout
        while True:
            states = sh("docker", "inspect", "-f", "{{.State.Status}} {{.State.ExitCode}}", r, s).split("\n")
            if stop():
                return None
            if entry["transport"] == "kafka" and not broker_running():
                raise RuntimeError("the broker stopped: " + sh("docker", "logs", "--tail", "5", "jellybench-broker", check=False))
            if any(x.startswith("exited") and not x.endswith(" 0") for x in states) or time.time() > end:
                time.sleep(1)
                logs = ""
                for n in (r, s):
                    p = subprocess.run(["docker", "logs", "--tail", "40", n], capture_output=True, text=True)
                    logs += f"--- {n}\n{p.stdout}{p.stderr}"
                raise RuntimeError(("timeout" if time.time() > end else "failed") + f" {states}\n{logs}")
            if all(x == "exited 0" for x in states):
                break
            time.sleep(0.3)
        with open(out) as f:
            return json.load(f)
    finally:
        remove(r, s)
        if os.path.exists(out):
            os.remove(out)
