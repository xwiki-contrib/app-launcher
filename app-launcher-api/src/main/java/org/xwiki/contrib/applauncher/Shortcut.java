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
package org.xwiki.contrib.applauncher;

import java.net.URI;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import org.xwiki.stability.Unstable;

/**
 * A shortcut to a web application, as displayed to users.
 * <p>
 * This record only guarantees that mandatory fields are present. Business rules (identifier syntax, allowed URL
 * schemes, field lengths) are enforced when the catalog is saved.
 *
 * @param id the identifier of the shortcut, unique and immutable
 * @param name the displayed name
 * @param description the plain text description, empty when not set
 * @param categoryId the identifier of the category the shortcut belongs to
 * @param url the address of the web application
 * @param iconUrl the address of the logo, if any
 * @param byDefault whether the shortcut is always part of the user favorites
 * @param archived whether the shortcut is archived, hence hidden everywhere
 * @param recommended whether the shortcut is highlighted to users, who remain free to add it or not
 * @param labelId the identifier of the label put on the tile of the shortcut, empty when it has none
 * @param creationDate the moment the shortcut was created in the catalog, empty for a shortcut created before this
 *     date was recorded
 * @version $Id$
 * @since 1.0.0
 */
@Unstable
public record Shortcut(String id, String name, String description, String categoryId, URI url,
    Optional<String> iconUrl, boolean byDefault, boolean archived, boolean recommended, String labelId,
    Optional<Instant> creationDate)
{
    /**
     * Creates a shortcut.
     *
     * @param id the identifier of the shortcut, unique and immutable
     * @param name the displayed name
     * @param description the plain text description, {@code null} is replaced by an empty string
     * @param categoryId the identifier of the category the shortcut belongs to
     * @param url the address of the web application
     * @param iconUrl the address of the logo, if any
     * @param byDefault whether the shortcut is always part of the user favorites
     * @param archived whether the shortcut is archived, hence hidden everywhere
     * @param recommended whether the shortcut is highlighted to users, who remain free to add it or not
     * @param labelId the identifier of the label put on the tile of the shortcut, {@code null} is replaced by an
     *     empty string
     * @param creationDate the moment the shortcut was created in the catalog, empty when unknown
     * @throws NullPointerException if {@code id}, {@code name}, {@code categoryId}, {@code url}, {@code iconUrl} or
     *     {@code creationDate} is {@code null}
     */
    public Shortcut
    {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(categoryId, "categoryId");
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(iconUrl, "iconUrl");
        Objects.requireNonNull(creationDate, "creationDate");
        description = Objects.requireNonNullElse(description, "");
        labelId = Objects.requireNonNullElse(labelId, "");
    }

    /**
     * Creates a shortcut whose creation date is unknown.
     *
     * @param id the identifier of the shortcut, unique and immutable
     * @param name the displayed name
     * @param description the plain text description, {@code null} is replaced by an empty string
     * @param categoryId the identifier of the category the shortcut belongs to
     * @param url the address of the web application
     * @param iconUrl the address of the logo, if any
     * @param byDefault whether the shortcut is always part of the user favorites
     * @param archived whether the shortcut is archived, hence hidden everywhere
     * @param recommended whether the shortcut is highlighted to users, who remain free to add it or not
     * @param labelId the identifier of the label put on the tile of the shortcut, {@code null} is replaced by an
     *     empty string
     * @throws NullPointerException if {@code id}, {@code name}, {@code categoryId}, {@code url} or {@code iconUrl}
     *     is {@code null}
     */
    @SuppressWarnings("checkstyle:ParameterNumber")
    public Shortcut(String id, String name, String description, String categoryId, URI url,
        Optional<String> iconUrl, boolean byDefault, boolean archived, boolean recommended, String labelId)
    {
        this(id, name, description, categoryId, url, iconUrl, byDefault, archived, recommended, labelId,
            Optional.empty());
    }

    /**
     * Creates a shortcut without label.
     *
     * @param id the identifier of the shortcut, unique and immutable
     * @param name the displayed name
     * @param description the plain text description, {@code null} is replaced by an empty string
     * @param categoryId the identifier of the category the shortcut belongs to
     * @param url the address of the web application
     * @param iconUrl the address of the logo, if any
     * @param byDefault whether the shortcut is always part of the user favorites
     * @param archived whether the shortcut is archived, hence hidden everywhere
     * @param recommended whether the shortcut is highlighted to users, who remain free to add it or not
     * @throws NullPointerException if {@code id}, {@code name}, {@code categoryId}, {@code url} or {@code iconUrl}
     *     is {@code null}
     */
    @SuppressWarnings("checkstyle:ParameterNumber")
    public Shortcut(String id, String name, String description, String categoryId, URI url,
        Optional<String> iconUrl, boolean byDefault, boolean archived, boolean recommended)
    {
        this(id, name, description, categoryId, url, iconUrl, byDefault, archived, recommended, "");
    }

    /**
     * Creates a shortcut that is not recommended.
     *
     * @param id the identifier of the shortcut, unique and immutable
     * @param name the displayed name
     * @param description the plain text description, {@code null} is replaced by an empty string
     * @param categoryId the identifier of the category the shortcut belongs to
     * @param url the address of the web application
     * @param iconUrl the address of the logo, if any
     * @param byDefault whether the shortcut is always part of the user favorites
     * @param archived whether the shortcut is archived, hence hidden everywhere
     * @throws NullPointerException if {@code id}, {@code name}, {@code categoryId}, {@code url} or {@code iconUrl}
     *     is {@code null}
     */
    @SuppressWarnings("checkstyle:ParameterNumber")
    public Shortcut(String id, String name, String description, String categoryId, URI url,
        Optional<String> iconUrl, boolean byDefault, boolean archived)
    {
        this(id, name, description, categoryId, url, iconUrl, byDefault, archived, false, "");
    }
}
