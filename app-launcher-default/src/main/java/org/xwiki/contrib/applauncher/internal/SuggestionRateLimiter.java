/*
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package org.xwiki.contrib.applauncher.internal;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Limits how many suggestions a user can send in a period. The counts are kept in memory only: they are lost when
 * the server restarts.
 *
 * @version $Id$
 * @since 1.0.0
 */
public class SuggestionRateLimiter
{
    private final int limit;

    private final long periodMillis;

    private final LongSupplier clock;

    private final Map<String, Deque<Long>> sent = new HashMap<>();

    /**
     * @param limit the maximum number of suggestions per user in the period
     * @param periodMillis the length of the period, in milliseconds
     * @param clock the current time, in milliseconds
     */
    public SuggestionRateLimiter(int limit, long periodMillis, LongSupplier clock)
    {
        this.limit = limit;
        this.periodMillis = periodMillis;
        this.clock = clock;
    }

    /**
     * Records a suggestion if the user is under the limit.
     *
     * @param user the user, serialized
     * @return whether the suggestion is allowed
     */
    public synchronized boolean tryAcquire(String user)
    {
        long now = this.clock.getAsLong();
        // Forget the users with nothing left in the period, so that the map doesn't grow forever.
        this.sent.values().removeIf(times -> {
            while (!times.isEmpty() && now - times.peekFirst() >= this.periodMillis) {
                times.removeFirst();
            }
            return times.isEmpty();
        });
        Deque<Long> times = this.sent.computeIfAbsent(user, key -> new ArrayDeque<>());
        if (times.size() >= this.limit) {
            return false;
        }
        times.addLast(now);
        return true;
    }
}
