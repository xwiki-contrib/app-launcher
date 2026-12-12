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
 * Outcome of an administration operation on the catalog.
 *
 * @param errors the broken rules, empty when the operation succeeded
 * @version $Id$
 * @since 1.0.0
 */
public record AdministrationResult(List<CatalogError> errors)
{
    /**
     * The result of a successful operation.
     */
    public static final AdministrationResult SUCCESS = new AdministrationResult(List.of());

    /**
     * Creates a result.
     *
     * @param errors the broken rules, empty when the operation succeeded
     */
    public AdministrationResult
    {
        errors = List.copyOf(errors);
    }

    /**
     * @param error the broken rule
     * @return the result of an operation which failed
     */
    public static AdministrationResult failure(CatalogError error)
    {
        return new AdministrationResult(List.of(error));
    }

    /**
     * @return whether the operation succeeded
     */
    public boolean isSuccess()
    {
        return this.errors.isEmpty();
    }
}
