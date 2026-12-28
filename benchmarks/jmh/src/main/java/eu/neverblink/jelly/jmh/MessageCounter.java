package eu.neverblink.jelly.jmh;

import org.openjdk.jmh.annotations.AuxCounters;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

/**
 * Counts statements and messages processed by a benchmark, so that JMH reports both rates next to
 * the primary result (whole streams per second). See {@link CellCounter} for why this is needed.
 */
@State(Scope.Thread)
@AuxCounters(AuxCounters.Type.OPERATIONS)
public class MessageCounter {

    public long statements;
    public long messages;

    @Setup(Level.Iteration)
    public void reset() {
        statements = 0;
        messages = 0;
    }
}
