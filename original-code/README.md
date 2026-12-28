# Exact code of the published runs

`jelly-jvm-v4.0.2.patch` adds the benchmarks to the source code of [Jelly-JVM 4.0.2](https://github.com/Jelly-RDF/jelly-jvm/tree/v4.0.2). It adds 18 files in `jmh/` and `network-bench/`, and 15 lines in `build.sbt`. Jelly itself is not changed.

To run the benchmarks, use the project in [`../benchmarks`](../benchmarks), which has the same code with edited comments, and is easier to build. The full experiments were not repeated with it.

```bash
git clone https://github.com/Jelly-RDF/jelly-jvm.git
cd jelly-jvm
git checkout v4.0.2
git submodule update --init
git apply --index /path/to/jelly-jvm-v4.0.2.patch
git write-tree    # 45f707a07f0755f2cad264543145bf460393a68c
sbt "jmh/Jmh/compile"
sbt "networkBench/compile"
```

The hash printed by `git write-tree` identifies the contents of all files, and is the same as for the code that was run.

## Commits in the raw results

The raw results have the hash of the commit that was run in the field `commit`. These commits were never published, but they differ only in small fixes:

| Commit | Used for | Difference from this patch |
|---|---|---|
| `e272c9ab` | Blocks A, E, F, G, and H | None |
| `ee870f97` | Block D, and reading with the low-level API in block C | The older gRPC receiver, not used in these blocks |
| `74c7bbce` | The rest of block C | As above, and without a fix in the setup of reading flat streams with the low-level API |
