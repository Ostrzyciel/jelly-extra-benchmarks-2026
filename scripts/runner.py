#!/usr/bin/env python3
"""Runs the queue of measurements one by one. Started and stopped by bench-ctl.

    runner.py PHASE...

Each entry has its own file in the results folder. Entries with an existing file are skipped, so the
runner can be stopped at any time and started again. An interrupted entry is repeated from the start.
"""
import datetime, fcntl, json, os, signal, subprocess, sys, threading, time

import config, entries, netlib, quiet

R = config.RESULTS
RUN = config.RUN
JAVA = config.java()
CLASSES = {"A": "eu.neverblink.jelly.jmh.messages.MessageFormatBench", "C": "eu.neverblink.jelly.jmh.rdf.RdfFormatBench"}
MAX_REPEATS = 5
GATE_SECONDS = int(os.environ.get("BENCH_GATE_SECONDS", 120))  # change only for testing

stopping = threading.Event()
child = None


def now():
    return datetime.datetime.now().astimezone().isoformat(timespec="seconds")


def log(text):
    with open(f"{R}/logs/runner.log", "a") as f:
        f.write(f"{now()} {text}\n")


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    tmp = f"{path}.tmp"
    with open(tmp, "w") as f:
        json.dump(data, f)
        f.write("\n")
        f.flush()
        os.fsync(f.fileno())
    os.rename(tmp, path)


def status(**kw):
    write_json(f"{RUN}/status.json", dict(pid=os.getpid(), time=now(), **kw))


def result_path(e):
    return f"{R}/{e['id']}.json"


def pause(seconds):
    """Sleeps until the time is over or the runner has to stop."""
    stopping.wait(seconds)


def frequencies(cpus):
    out = []
    for c in sorted(cpus):
        try:
            with open(f"/sys/devices/system/cpu/cpu{c}/cpufreq/scaling_cur_freq") as f:
                out.append(int(f.read()) // 1000)
        except OSError:  # not available on every machine
            pass
    return out


def temperature():
    out = []
    for z in os.listdir("/sys/class/thermal"):
        if z.startswith("thermal_zone"):
            try:
                with open(f"/sys/class/thermal/{z}/temp") as f:
                    out.append(int(f.read()) / 1000)
            except OSError:
                pass
    return max(out, default=None)


def container_ids():
    return [i for i in netlib.sh("docker", "ps", "-q", "--no-trunc", "--filter", "name=^/?jellybench-", check=False).split()]


def container_cpu(name):
    """CPU seconds used by a container so far, or None."""
    i = netlib.sh("docker", "inspect", "-f", "{{.Id}}", name, check=False)
    try:
        with open(f"/sys/fs/cgroup/system.slice/docker-{i}.scope/cpu.stat") as f:
            return int(f.readline().split()[1]) / 1e6
    except (OSError, ValueError):
        return None


class Watcher(threading.Thread):
    """Watches for other work during a measurement."""

    def __init__(self, network):
        super().__init__(daemon=True)
        self.ids = container_ids if network else (lambda: ())
        self.done = threading.Event()
        self.disturbed, self.samples = None, []
        self.freq, self.temp = [], None

    def run(self):
        meter = quiet.Meter([os.getpid()], self.ids)
        while not self.done.wait(4):
            r = meter.lap()
            self.samples.append(round(r["cores"], 3))
            self.freq, self.temp = frequencies(quiet.PINNED["fast"]), temperature()
            if r["cores"] > 0.5:
                self.disturbed = ", ".join(f"{n} ({p}) {c:.2f}" for c, p, n, _ in r["top"])


def wait_until_calm(e):
    """Waits until other processes use less than half a core in total."""
    waited = 0
    while not stopping.is_set():
        meter = quiet.Meter([os.getpid()], container_ids if "transport" in e else (lambda: ()))
        pause(1)
        r = meter.lap()
        if r["cores"] <= 0.5:
            break
        if waited % 60 == 0:
            top = ", ".join(f"{n} ({p}) {c:.2f}" for c, p, n, _ in r["top"])
            log(f"waiting, others use {r['cores']:.2f} cores: {top}")
            status(state="waiting", reason=f"others use {r['cores']:.2f} cores: {top}", entry=e["id"])
        pause(4)
        waited += 5
    return waited


def run_jmh(e):
    global child
    with open(f"{config.STAGE}/jmh/cp.txt") as f:
        cp = f.read().strip()
    out, text = f"{RUN}/jmh.json", f"{RUN}/jmh.log"
    if os.path.exists(out):
        os.remove(out)
    if e["block"] == "C" and "flat" not in e["method"]:
        pattern, op = CLASSES["C"], e["task"]
    else:
        pattern, op = CLASSES["A"], {"serialize": "write", "deserialize": "read"}.get(e["task"], e["task"])
    with open(text, "w") as f:
        child = subprocess.Popen(
            ["taskset", "-c", config.JMH_CPUS, JAVA, "-cp", cp, "org.openjdk.jmh.Main", "-jvm", JAVA, "-foe", "true",
             "-p", f"dataset={e['dataset']}", "-p", f"method={e['method']}", "-rf", "json", "-rff", out,
             f"^{pattern}.{op}$".replace(".", "\\.")],
            stdout=f, stderr=subprocess.STDOUT, start_new_session=True, cwd=RUN)
    end = time.time() + 400
    while child.poll() is None:
        if stopping.is_set() or time.time() > end:
            kill_child()
            if stopping.is_set():
                return None
            raise RuntimeError("timeout")
        time.sleep(0.1)
    code, child = child.returncode, None
    with open(text) as f:
        output = f.read()
    if code or not os.path.exists(out):
        raise RuntimeError(f"JMH ended with {code}: {output[-3000:]}")
    with open(out) as f:
        data = json.load(f)
    if len(data) != 1:
        raise RuntimeError(f"{len(data)} JMH results: {output[-3000:]}")
    warnings = [l for l in output.splitlines() if "ROUND-TRIP WARNING" in l]
    return dict(jmh=data[0], **({"warnings": warnings} if warnings else {}))


def kill_child():
    global child
    if child is not None:
        try:
            os.killpg(child.pid, signal.SIGKILL)
        except ProcessLookupError:
            pass
        child.wait()
        child = None


def run_network(e):
    keep = {k: v for k, v in e.items() if k not in ("id", "phase", "sweep", "block")}
    if e["transport"] == "kafka" and not netlib.broker_running():
        netlib.start_broker()
    if e["transport"] == "grpc" and netlib.broker_running():
        netlib.remove("jellybench-broker")
    before, start = container_cpu("jellybench-broker"), time.time()
    r = netlib.measure(keep, RUN, stop=stopping.is_set)
    if r is None:
        return None
    r["cores_kept_awake"] = True
    after = container_cpu("jellybench-broker")
    if before is not None and after is not None:
        r["broker_cpu_s"] = after - before
        r["wall_s"] = time.time() - start
    return dict(network=r)


def network_check():
    """Measures the speed and delay of the fast and the slow connection."""
    netlib.ensure_network()
    a, b = "jellybench-iperf-server", "jellybench-iperf-client"
    netlib.remove(a, b)
    try:
        netlib.sh("docker", "run", "-d", "--name", a, "--network", netlib.NET, "--cpuset-cpus", config.RECEIVER_CPUS,
                  netlib.TOOLS, "iperf3", "-s")
        test = f"ping -c 20 -i 0.2 -q {a}; iperf3 -c {a} -t 5 -O 1 -f m"
        text = netlib.sh("docker", "run", "--name", b, "--network", netlib.NET, "--cpuset-cpus", config.SENDER_CPUS,
                         "--cap-add", "NET_ADMIN", netlib.TOOLS, "bash", "-c",
                         f"echo '== free'; {test}; ethtool -K eth0 tso off gso off; {netlib.NETEM}; "
                         f"tc qdisc show dev eth0; echo '== slowed'; {test}")
    finally:
        netlib.remove(a, b)
    os.makedirs(f"{R}/env", exist_ok=True)
    path = f"{R}/env/network-check-{datetime.datetime.now():%Y%m%d-%H%M%S}.txt"
    with open(path, "w") as f:
        f.write(text + "\n")
    log(f"network check in {os.path.relpath(path, R)}")


def quiet_gate(why):
    """Repeats the check until the machine is quiet."""
    while not stopping.is_set():
        status(state="checking", reason=f"{GATE_SECONDS} s check that the machine is quiet ({why})")
        ok, text = quiet.check(GATE_SECONDS, roots=[os.getpid()], stop=stopping.is_set)
        if stopping.is_set():
            return
        log(f"{why}: {text}")
        if ok:
            return
        status(state="waiting", reason=text)
        pause(GATE_SECONDS / 2)


def main():
    phases = sys.argv[1:]
    lock = open(f"{RUN}/lock", "w")
    try:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
    except BlockingIOError:
        sys.exit("a runner is already running")
    signal.signal(signal.SIGTERM, lambda *_: stopping.set())
    signal.signal(signal.SIGINT, lambda *_: stopping.set())
    commit = netlib.sh("git", "-C", config.ROOT, "rev-parse", "HEAD", check=False)
    session = now()
    log(f"start, phases {' '.join(phases)}, code {commit}")
    netlib.remove(*netlib.containers())
    todo = [e for p in phases for e in entries.phase(p) if not os.path.exists(result_path(e))]
    log(f"{len(todo)} entries to do")
    block, network_ready = None, False
    try:
        for e in todo:
            if stopping.is_set():
                break
            key = (e["phase"], e["block"], e["sweep"])
            if block != key:
                netlib.remove(*netlib.containers())
                quiet_gate(f"before block {e['block']}, sweep {e['sweep']}, {e['phase']}")
                block = key
                if "transport" in e and not network_ready and not stopping.is_set():
                    network_check()
                    network_ready = True
            for attempt in range(1, MAX_REPEATS + 1):
                waited = wait_until_calm(e)
                if stopping.is_set():
                    break
                status(state="running", entry=e["id"], attempt=attempt, started=now(), phases=phases)
                watcher = Watcher("transport" in e)
                watcher.start()
                started, t0 = now(), time.time()
                error = data = None
                try:
                    data = run_network(e) if "transport" in e else run_jmh(e)
                except Exception as x:
                    error = f"{type(x).__name__}: {x}"
                watcher.done.set()
                watcher.join()
                if stopping.is_set():
                    log(f"interrupted {e['id']}")
                    break
                meta = dict(entry=e, session=session, commit=commit, started=started, finished=now(),
                            seconds=round(time.time() - t0, 1), attempt=attempt, waited_s=waited,
                            other_cores=watcher.samples, freq_mhz=watcher.freq, max_temp_c=watcher.temp)
                if error:
                    log(f"FAILED {e['id']}, attempt {attempt}: {error[:300]!r}")
                    write_json(f"{R}/logs/failed/{e['id'].replace('/', '_')}.{attempt}.json", dict(**meta, error=error))
                    if attempt >= 2:
                        # Skipped after two failures, which are saved in logs/failed
                        break
                    continue
                if watcher.disturbed and attempt < MAX_REPEATS:
                    log(f"repeat {e['id']}, attempt {attempt} was disturbed by {watcher.disturbed}")
                    continue
                if watcher.disturbed:
                    meta["disturbed"] = watcher.disturbed
                write_json(result_path(e), dict(**meta, **data))
                break
    finally:
        kill_child()
        netlib.remove(*netlib.containers())
        left = sum(not os.path.exists(result_path(e)) for e in todo)
        state = "paused" if stopping.is_set() else "finished"
        log(f"{state}, {left} entries left")
        status(state=state, left=left, phases=phases)


if __name__ == "__main__":
    os.makedirs(RUN, exist_ok=True)
    os.makedirs(f"{R}/logs/failed", exist_ok=True)
    main()
