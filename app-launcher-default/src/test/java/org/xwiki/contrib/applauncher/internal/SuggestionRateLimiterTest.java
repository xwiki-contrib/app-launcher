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

import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link SuggestionRateLimiter} and {@link ApplicationSuggestedEvent}.
 *
 * @version $Id$
 */
class SuggestionRateLimiterTest
{
    private final AtomicLong now = new AtomicLong(1000);

    private final SuggestionRateLimiter limiter = new SuggestionRateLimiter(2, 100, this.now::get);

    @Test
    void limitIsPerUser()
    {
        assertTrue(this.limiter.tryAcquire("alice"));
        assertTrue(this.limiter.tryAcquire("alice"));
        assertFalse(this.limiter.tryAcquire("alice"));
        assertTrue(this.limiter.tryAcquire("bob"));
    }

    @Test
    void suggestionsExpireAfterThePeriod()
    {
        this.limiter.tryAcquire("alice");
        this.now.addAndGet(60);
        this.limiter.tryAcquire("alice");
        assertFalse(this.limiter.tryAcquire("alice"));

        // The first one is 100 ms old: it no longer counts, the second still does.
        this.now.addAndGet(40);
        assertTrue(this.limiter.tryAcquire("alice"));
        assertFalse(this.limiter.tryAcquire("alice"));
    }

    @Test
    void usersWithoutRecentSuggestionAreForgotten()
    {
        this.limiter.tryAcquire("alice");
        this.now.addAndGet(500);

        assertTrue(this.limiter.tryAcquire("bob"));
        assertTrue(this.limiter.tryAcquire("alice"));
        assertTrue(this.limiter.tryAcquire("alice"));
    }

    @Test
    void eventMatchesItsOwnTypeOnly()
    {
        ApplicationSuggestedEvent event = new ApplicationSuggestedEvent(Set.of("xwiki:XWiki.Admin"));

        assertEquals(Set.of("xwiki:XWiki.Admin"), event.getTarget());
        assertTrue(new ApplicationSuggestedEvent().matches(event));
        assertFalse(event.matches("other"));
        assertEquals(Set.of(), new ApplicationSuggestedEvent().getTarget());
    }

    @Test
    void descriptorTypeIsTheNameOfTheEventClass()
    {
        ApplicationSuggestedEventDescriptor descriptor = new ApplicationSuggestedEventDescriptor();

        assertEquals(ApplicationSuggestedEvent.class.getCanonicalName(), descriptor.getEventType());
        assertEquals("AppLauncher", descriptor.getApplicationId());
        assertEquals("th", descriptor.getApplicationIcon());
    }
}
