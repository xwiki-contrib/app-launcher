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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link Category}.
 *
 * @version $Id$
 */
class CategoryTest
{
    @Test
    void createWithAllFields()
    {
        Category category = new Category("dev", "Development", 2, true);

        assertEquals("dev", category.id());
        assertEquals("Development", category.label());
        assertEquals(2, category.order());
        assertEquals(true, category.archived());
    }

    @Test
    void rejectsMissingMandatoryFields()
    {
        assertThrows(NullPointerException.class, () -> new Category(null, "Development", 0, false));
        assertThrows(NullPointerException.class, () -> new Category("dev", null, 0, false));
    }
}
