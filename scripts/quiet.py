"""Measures how busy the machine is with work other than the benchmark.

    python3 quiet.py [SECONDS]    checks once, prints the result, exit status 0 if quiet

Other work is all processes that are not in the process tree of the benchmark or in its containers.
Kernel threads are not counted. dockerd, containerd, and docker-proxy are not counted when benchmark
containers are running, as they are then used by the benchmark.
"""
import os, sys, time

import config

HZ = os.sysconf("SC_CLK_TCK")
PINNED = {"fast": config.cpus(config.SENDER_CPUS) | config.cpus(config.JMH_CPUS)}
PINNED["all"] = PINNED["fast"] | config.cpus(config.RECEIVER_CPUS)
DOCKER = {"dockerd", "containerd", "containerd-shim", "docker-proxy", "docker", "runc"}


def processes():
    """pid -> (ppid, ticks, name, last cpu, ticks of ended children)"""
    out = {}
    for p in os.listdir("/proc"):
        if not p.isdigit():
            continue
        try:
            with open(f"/proc/{p}/stat") as f:
                s = f.read()
        except OSError:
            continue
        name = s[s.index("(") + 1:s.rindex(")")]
        v = s[s.rindex(")") + 2:].split()
        # user and system time of the process, and of its children that have ended
        out[int(p)] = (int(v[1]), int(v[11]) + int(v[12]), name, int(v[36]), int(v[13]) + int(v[14]))
    return out


def own(procs, roots):
    """The process trees of the given pids, and everything in the benchmark's containers."""
    mine = set(roots) & set(procs)
    children = {}
    for pid, p in procs.items():
        children.setdefault(p[0], []).append(pid)
    todo = list(mine)
    while todo:
        for c in children.get(todo.pop(), []):
            if c not in mine:
                mine.add(c)
                todo.append(c)
    return mine


def container_pids(ids):
    out = set()
    for i in ids:
        for path in (f"/sys/fs/cgroup/system.slice/docker-{i}.scope/cgroup.procs", f"/sys/fs/cgroup/docker/{i}/cgroup.procs"):
            try:
                with open(path) as f:
                    out |= {int(x) for x in f.read().split()}
            except OSError:
                pass
    return out


class Meter:
    """Measures the CPU use of other processes between two calls of `lap`."""

    def __init__(self, roots=(), container_ids=lambda: ()):
        self.roots, self.container_ids = set(roots), container_ids
        self.mine = set()
        self.lap()

    def lap(self):
        procs, now = processes(), time.time()
        ids = list(self.container_ids())
        # The earlier processes are kept, as a process loses its parent when the parent ends
        self.mine = (self.mine & set(procs)) | own(procs, self.roots) | container_pids(ids)
        result = None
        if hasattr(self, "last"):
            seconds = now - self.time
            use = []
            # When a process ends, its CPU time is added to its parent. The part that was already
            # counted must not be counted again.
            counted = {}
            for pid, (ppid, ticks, _, _, waited) in self.last.items():
                if pid not in procs:
                    counted[ppid] = counted.get(ppid, 0) + ticks + waited
            for pid, (ppid, ticks, name, cpu, waited) in procs.items():
                if pid in self.mine or pid == 2 or ppid == 2 or (ids and name in DOCKER):
                    continue
                before = self.last.get(pid)
                # Children that started and ended between two laps are included in the time of their parent
                used = ticks
                if before:
                    used = ticks - before[1]
                    # Not for systemd, which inherits the time of entire containers when they end
                    if pid != 1:
                        used += max(0, waited - before[4] - counted.get(pid, 0))
                if used > 0:
                    use.append((used / HZ / seconds, pid, name, cpu))
            use.sort(reverse=True)
            result = dict(seconds=seconds, cores=sum(u[0] for u in use), top=use[:5], all=use)
        self.last, self.time = procs, now
        return result


def available_gb():
    with open("/proc/meminfo") as f:
        for line in f:
            if line.startswith("MemAvailable"):
                return int(line.split()[1]) / 1048576


def busy(cpus):
    """cpu -> ticks spent on user, nice, and system work"""
    out = {}
    with open("/proc/stat") as f:
        for line in f:
            if line.startswith("cpu") and line[3].isdigit():
                v = line.split()
                if int(v[0][3:]) in cpus:
                    out[int(v[0][3:])] = int(v[1]) + int(v[2]) + int(v[3])
    return out


def check(seconds, pinned="all", roots=(), stop=lambda: False):
    """Checks that other processes use less than 0.3 of a core in total, that each benchmark core is less
    than 2% busy, and that at least 40 GB of memory is available. Valid only when no benchmark is running."""
    cpus = PINNED[pinned]
    meter, before, start = Meter(roots), busy(cpus), time.time()
    while time.time() - start < seconds and not stop():
        time.sleep(min(1, seconds))
    r, after = meter.lap(), busy(cpus)
    worst = max((after[c] - before[c]) / HZ / r["seconds"] for c in cpus)
    gb = available_gb()
    ok = r["cores"] < 0.3 and worst < 0.02 and gb >= 40
    top = ", ".join(f"{n} ({p}) {c:.2f}" for c, p, n, _ in r["top"][:4])
    text = (f"{'quiet' if ok else 'NOT quiet'}: others use {r['cores']:.2f} cores [{top}], "
            f"busiest pinned core {100 * worst:.1f}%, {gb:.0f} GB available, over {r['seconds']:.0f} s")
    return ok, text


if __name__ == "__main__":
    ok, text = check(float(sys.argv[1]) if len(sys.argv) > 1 else 120, roots=[os.getpid()])
    print(text)
    sys.exit(not ok)
