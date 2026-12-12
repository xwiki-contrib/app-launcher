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

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import org.apache.commons.lang3.StringUtils;
import org.xwiki.livedata.LiveData;
import org.xwiki.livedata.LiveDataQuery;

/**
 * Applies the filters, sort and pagination of a Live Data query to entries held in memory.
 * <p>
 * Text comparisons ignore case and accents. Boolean and number values are compared as such.
 *
 * @version $Id$
 * @since 1.0.0
 */
public final class LiveDataQueries
{
    private static final String CONTAINS = "contains";

    private LiveDataQueries()
    {
        // Static helpers only.
    }

    /**
     * @param entries all the entries, in their default order
     * @param query the Live Data query
     * @return the entries matching the filters, sorted, for the requested page, with the total number of matches
     */
    public static LiveData apply(List<Map<String, Object>> entries, LiveDataQuery query)
    {
        List<LiveDataQuery.Filter> filters = query.getFilters() != null ? query.getFilters() : List.of();
        Stream<Map<String, Object>> stream = entries.stream()
            .filter(entry -> filters.stream().allMatch(filter -> matches(entry, filter)));
        Comparator<Map<String, Object>> comparator = getComparator(query.getSort());
        if (comparator != null) {
            stream = stream.sorted(comparator);
        }
        List<Map<String, Object>> matching = stream.toList();

        long offset = query.getOffset() != null ? Math.max(0, query.getOffset()) : 0;
        long limit = query.getLimit() != null && query.getLimit() >= 0 ? query.getLimit() : matching.size();
        LiveData liveData = new LiveData();
        liveData.setCount(matching.size());
        matching.stream().skip(offset).limit(limit).forEach(liveData.getEntries()::add);
        return liveData;
    }

    private static boolean matches(Map<String, Object> entry, LiveDataQuery.Filter filter)
    {
        List<LiveDataQuery.Constraint> constraints = filter.getConstraints();
        if (constraints == null || constraints.isEmpty()) {
            return true;
        }
        Object value = entry.get(filter.getProperty());
        return filter.isMatchAll() ? constraints.stream().allMatch(constraint -> matches(value, constraint))
            : constraints.stream().anyMatch(constraint -> matches(value, constraint));
    }

    private static boolean matches(Object value, LiveDataQuery.Constraint constraint)
    {
        String operator = StringUtils.defaultIfBlank(constraint.getOperator(), CONTAINS);
        if ("empty".equals(operator)) {
            return value == null || String.valueOf(value).isEmpty();
        }
        String expected = constraint.getValue() == null ? "" : String.valueOf(constraint.getValue()).trim();
        boolean matches;
        if (expected.isEmpty()) {
            matches = true;
        } else if (value instanceof Boolean booleanValue) {
            matches = booleanValue == Boolean.parseBoolean(expected);
        } else if (value instanceof Number number) {
            matches = matchesNumber(number, operator, expected);
        } else {
            matches = matchesText(value == null ? "" : normalize(value), operator, normalize(expected));
        }
        return matches;
    }

    private static boolean matchesNumber(Number value, String operator, String expected)
    {
        double expectedNumber;
        try {
            expectedNumber = Double.parseDouble(expected);
        } catch (NumberFormatException e) {
            return false;
        }
        int comparison = Double.compare(value.doubleValue(), expectedNumber);
        return switch (operator) {
            case "less" -> comparison < 0;
            case "greater" -> comparison > 0;
            default -> comparison == 0;
        };
    }

    private static boolean matchesText(String value, String operator, String expected)
    {
        return switch (operator) {
            case "equals" -> value.equals(expected);
            case "startsWith" -> value.startsWith(expected);
            default -> value.contains(expected);
        };
    }

    private static Comparator<Map<String, Object>> getComparator(List<LiveDataQuery.SortEntry> sort)
    {
        Comparator<Map<String, Object>> comparator = null;
        if (sort != null) {
            for (LiveDataQuery.SortEntry sortEntry : sort) {
                Comparator<Map<String, Object>> propertyComparator = Comparator
                    .comparing((Map<String, Object> entry) -> entry.get(sortEntry.getProperty()),
                        Comparator.nullsLast(LiveDataQueries::compareValues));
                if (sortEntry.isDescending()) {
                    propertyComparator = propertyComparator.reversed();
                }
                comparator = comparator == null ? propertyComparator : comparator.thenComparing(propertyComparator);
            }
        }
        return comparator;
    }

    private static int compareValues(Object first, Object second)
    {
        if (first instanceof Number firstNumber && second instanceof Number secondNumber) {
            return Double.compare(firstNumber.doubleValue(), secondNumber.doubleValue());
        }
        if (first instanceof Boolean firstBoolean && second instanceof Boolean secondBoolean) {
            return Boolean.compare(firstBoolean, secondBoolean);
        }
        return normalize(first).compareTo(normalize(second));
    }

    /**
     * @param value a value
     * @return its text, in lowercase and without accents
     */
    static String normalize(Object value)
    {
        return Normalizer.normalize(String.valueOf(value), Normalizer.Form.NFD).replaceAll("\\p{M}", "")
            .toLowerCase(Locale.ROOT);
    }
}
