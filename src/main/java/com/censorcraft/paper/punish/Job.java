package com.censorcraft.paper.punish;

/** Long-running punishment work, spread over server ticks so it can't lag the server. */
public interface Job {
    /** @param deadlineNanos stop before {@link System#nanoTime()} reaches this @return true when finished */
    boolean tick(long deadlineNanos);
}
