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

import java.util.List;

/**
 * A rule of the catalog broken by some data, described by a translation key and its parameters.
 *
 * @param translationKey the key of the message describing the error
 * @param parameters the parameters of the message
 * @version $Id$
 * @since 1.0.0
 */
public record CatalogError(String translationKey, List<Object> parameters)
{
    /**
     * Creates an error.
     *
     * @param translationKey the key of the message describing the error
     * @param parameters the parameters of the message
     */
    public CatalogError
    {
        parameters = List.copyOf(parameters);
    }

    /**
     * @param translationKey the key of the message describing the error
     * @param parameters the parameters of the message
     * @return the error
     */
    public static CatalogError of(String translationKey, Object... parameters)
    {
        return new CatalogError(translationKey, List.of(parameters));
    }
}
