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

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.xwiki.contrib.applauncher.Category;
import org.xwiki.contrib.applauncher.Label;
import org.xwiki.contrib.applauncher.Shortcut;

/**
 * Immutable state of the catalog of a wiki, with categories, labels and shortcuts sorted.
 *
 * @param categories all the categories, archived or not, sorted by order, then label, then identifier
 * @param labels all the labels, archived or not, sorted by text, then identifier
 * @param shortcuts all the shortcuts, archived or not, in catalog order
 * @param newDuration the number of days during which a shortcut is announced as new
 * @version $Id$
 * @since 1.0.0
 */
public record CatalogSnapshot(List<Category> categories, List<Label> labels, List<Shortcut> shortcuts,
    int newDuration)
{
    /**
     * An empty catalog.
     */
    public static final CatalogSnapshot EMPTY = new CatalogSnapshot(List.of(), List.of(), List.of());

    /**
     * Creates a catalog without label.
     *
     * @param categories the categories, in any order
     * @param shortcuts the shortcuts, in any order
     */
    public CatalogSnapshot(List<Category> categories, List<Shortcut> shortcuts)
    {
        this(categories, List.of(), shortcuts);
    }

    /**
     * Creates a catalog whose new shortcuts are announced during the default duration.
     *
     * @param categories the categories, in any order
     * @param labels the labels, in any order
     * @param shortcuts the shortcuts, in any order
     */
    public CatalogSnapshot(List<Category> categories, List<Label> labels, List<Shortcut> shortcuts)
    {
        this(categories, labels, shortcuts, AppLauncherModel.DEFAULT_NEW_DURATION);
    }

    /**
     * Creates a catalog, sorting the given categories, labels and shortcuts.
     *
     * @param categories the categories, in any order
     * @param labels the labels, in any order
     * @param shortcuts the shortcuts, in any order
     * @param newDuration the number of days during which a shortcut is announced as new
     */
    public CatalogSnapshot
    {
        labels = labels.stream()
            .sorted(Comparator.comparing(Label::text, String.CASE_INSENSITIVE_ORDER).thenComparing(Label::id))
            .toList();

        // The comparators are built here rather than in static fields, which would not be initialized yet when
        // EMPTY is created.
        Comparator<Category> categoryOrder = Comparator.comparingInt(Category::order)
            .thenComparing(Category::label, String.CASE_INSENSITIVE_ORDER).thenComparing(Category::id);
        categories = categories.stream().sorted(categoryOrder).toList();

        Map<String, Integer> categoryPositions = new HashMap<>();
        for (int i = 0; i < categories.size(); i++) {
            categoryPositions.put(categories.get(i).id(), i);
        }
        // Shortcuts of an unknown category come last.
        Comparator<Shortcut> shortcutOrder = Comparator
            .<Shortcut>comparingInt(
                shortcut -> categoryPositions.getOrDefault(shortcut.categoryId(), Integer.MAX_VALUE))
            .thenComparing(Shortcut::name, String.CASE_INSENSITIVE_ORDER).thenComparing(Shortcut::id);
        shortcuts = shortcuts.stream().sorted(shortcutOrder).toList();
    }

    /**
     * @param includeArchived whether to include archived categories
     * @return the categories, sorted
     */
    public List<Category> getCategories(boolean includeArchived)
    {
        return includeArchived ? this.categories
            : this.categories.stream().filter(category -> !category.archived()).toList();
    }

    /**
     * @param id the identifier of a category
     * @return the category, archived or not
     */
    public Optional<Category> getCategory(String id)
    {
        return this.categories.stream().filter(category -> category.id().equals(id)).findFirst();
    }

    /**
     * @param includeArchived whether to include archived labels
     * @return the labels, sorted
     */
    public List<Label> getLabels(boolean includeArchived)
    {
        return includeArchived ? this.labels : this.labels.stream().filter(label -> !label.archived()).toList();
    }

    /**
     * @param id the identifier of a label
     * @return the label, archived or not
     */
    public Optional<Label> getLabel(String id)
    {
        return this.labels.stream().filter(label -> label.id().equals(id)).findFirst();
    }

    /**
     * @param labelId the identifier of a label
     * @return the number of shortcuts that are not archived and carry this label
     */
    public long countActiveShortcutsWithLabel(String labelId)
    {
        return this.shortcuts.stream()
            .filter(shortcut -> !shortcut.archived() && shortcut.labelId().equals(labelId)).count();
    }

    /**
     * @param includeArchived whether to include archived shortcuts
     * @return the shortcuts, in catalog order
     */
    public List<Shortcut> getShortcuts(boolean includeArchived)
    {
        return includeArchived ? this.shortcuts
            : this.shortcuts.stream().filter(shortcut -> !shortcut.archived()).toList();
    }

    /**
     * @param id the identifier of a shortcut
     * @return the shortcut, archived or not
     */
    public Optional<Shortcut> getShortcut(String id)
    {
        return this.shortcuts.stream().filter(shortcut -> shortcut.id().equals(id)).findFirst();
    }

    /**
     * @return the shortcuts that are not archived and part of the default favorites, in catalog order
     */
    public List<Shortcut> getDefaultShortcuts()
    {
        return this.shortcuts.stream().filter(shortcut -> shortcut.byDefault() && !shortcut.archived()).toList();
    }

    /**
     * @param shortcut a shortcut
     * @param now the current moment
     * @return whether the shortcut was created less than {@code newDuration} days before {@code now}; a shortcut
     *     whose creation date is unknown is never new
     */
    public boolean isNew(Shortcut shortcut, Instant now)
    {
        return shortcut.creationDate()
            .filter(date -> date.isAfter(now.minus(Duration.ofDays(this.newDuration)))).isPresent();
    }

    /**
     * @param categoryId the identifier of a category
     * @return the number of shortcuts of this category that are not archived
     */
    public long countActiveShortcuts(String categoryId)
    {
        return this.shortcuts.stream()
            .filter(shortcut -> !shortcut.archived() && shortcut.categoryId().equals(categoryId)).count();
    }
}
