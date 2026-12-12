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
package org.xwiki.contrib.applauncher.internal.livedata;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.xwiki.livedata.LiveData;
import org.xwiki.livedata.LiveDataQuery;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for {@link LiveDataQueries}.
 *
 * @version $Id$
 */
class LiveDataQueriesTest
{
    private final List<Map<String, Object>> entries = List.of(entry("ci", "Intégration continue", 2, true),
        entry("git", "Git", 1, false), entry("wiki", "Wiki", 3, false), entry("docs", null, 10, true));

    @Test
    void withoutFiltersSortOrPagination()
    {
        LiveData liveData = LiveDataQueries.apply(this.entries, new LiveDataQuery());

        assertEquals(4, liveData.getCount());
        assertEquals(List.of("ci", "git", "wiki", "docs"), ids(liveData));
    }

    @Test
    void textFilterIgnoresCaseAndAccents()
    {
        assertEquals(List.of("ci"), ids(apply(filter("name", "contains", "INTEGRATION"))));
        assertEquals(List.of("ci"), ids(apply(filter("name", null, "contin"))));
        assertEquals(List.of("git"), ids(apply(filter("name", "equals", "git"))));
        assertEquals(List.of("wiki"), ids(apply(filter("name", "startsWith", "wi"))));
        assertEquals(List.of("docs"), ids(apply(filter("name", "empty", null))));
        // A missing value doesn't match the text "null".
        assertEquals(List.of(), ids(apply(filter("name", "contains", "nul"))));
        // A constraint without value matches everything.
        assertEquals(4, apply(filter("name", "contains", null)).getCount());
    }

    @Test
    void emptyFilterMatchesEmptyText()
    {
        List<Map<String, Object>> withEmptyName = List.of(entry("ci", "", 1, false), entry("git", "Git", 2, false));
        LiveDataQuery query = new LiveDataQuery();
        query.setFilters(List.of(filter("name", "empty", null)));

        assertEquals(List.of("ci"), ids(LiveDataQueries.apply(withEmptyName, query)));
        assertEquals(4, apply(filter("name", "contains", " ")).getCount());
    }

    @Test
    void booleanAndNumberFilters()
    {
        assertEquals(List.of("git", "wiki"), ids(apply(filter("archived", "equals", false))));
        assertEquals(List.of("ci", "docs"), ids(apply(filter("archived", "equals", "true"))));
        assertEquals(List.of("ci"), ids(apply(filter("order", "equals", "2"))));
        assertEquals(List.of("ci", "git"), ids(apply(filter("order", "less", 3))));
        assertEquals(List.of("docs"), ids(apply(filter("order", "greater", "3"))));
        assertEquals(List.of(), ids(apply(filter("order", "equals", "two"))));
    }

    @Test
    void severalConstraints()
    {
        LiveDataQuery.Filter anyOf = new LiveDataQuery.Filter("name", false, "git", "wiki");
        LiveDataQuery.Filter allOf = new LiveDataQuery.Filter("name", true, "inte", "continue");
        LiveDataQuery.Filter none = new LiveDataQuery.Filter("name", false, new Object[0]);

        assertEquals(List.of("git", "wiki"), ids(apply(anyOf)));
        assertEquals(List.of("ci"), ids(apply(allOf)));
        assertEquals(4, apply(none).getCount());
    }

    @Test
    void severalFilters()
    {
        LiveDataQuery query = new LiveDataQuery();
        query.setFilters(List.of(new LiveDataQuery.Filter("archived", "equals", "false"),
            new LiveDataQuery.Filter("name", "contains", "i")));

        assertEquals(List.of("git", "wiki"), ids(LiveDataQueries.apply(this.entries, query)));
    }

    @Test
    void sort()
    {
        assertEquals(List.of("git", "ci", "wiki", "docs"), ids(sorted(new LiveDataQuery.SortEntry("order"))));
        assertEquals(List.of("docs", "wiki", "ci", "git"), ids(sorted(new LiveDataQuery.SortEntry("order", true))));
        // Null values last, accents ignored.
        assertEquals(List.of("git", "ci", "wiki", "docs"), ids(sorted(new LiveDataQuery.SortEntry("name"))));
        assertEquals(List.of("git", "wiki", "ci", "docs"),
            ids(sorted(new LiveDataQuery.SortEntry("archived"), new LiveDataQuery.SortEntry("order"))));
    }

    @Test
    void pagination()
    {
        LiveDataQuery query = new LiveDataQuery();
        query.setOffset(1L);
        query.setLimit(2);

        LiveData liveData = LiveDataQueries.apply(this.entries, query);

        assertEquals(4, liveData.getCount());
        assertEquals(List.of("git", "wiki"), ids(liveData));

        query.setOffset(-5L);
        query.setLimit(-1);
        assertEquals(4, ids(LiveDataQueries.apply(this.entries, query)).size());
    }

    private LiveData apply(LiveDataQuery.Filter filter)
    {
        LiveDataQuery query = new LiveDataQuery();
        query.setFilters(new ArrayList<>(List.of(filter)));
        return LiveDataQueries.apply(this.entries, query);
    }

    private LiveData sorted(LiveDataQuery.SortEntry... sort)
    {
        LiveDataQuery query = new LiveDataQuery();
        query.setSort(List.of(sort));
        return LiveDataQueries.apply(this.entries, query);
    }

    private static LiveDataQuery.Filter filter(String property, String operator, Object value)
    {
        return new LiveDataQuery.Filter(property, operator, value);
    }

    private static Map<String, Object> entry(String id, String name, int order, boolean archived)
    {
        Map<String, Object> entry = new HashMap<>();
        entry.put("id", id);
        entry.put("name", name);
        entry.put("order", order);
        entry.put("archived", archived);
        return entry;
    }

    private static List<Object> ids(LiveData liveData)
    {
        return liveData.getEntries().stream().map(entry -> entry.get("id")).toList();
    }
}
