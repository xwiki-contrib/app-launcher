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

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Regression test: the name of a category was called "Label" in English, like the labels of the applications, which are
 * something else.
 *
 * @version $Id$
 */
class CategoryNameTranslationTest
{
    @ParameterizedTest
    @ValueSource(strings = { "applauncher.administration.form.label", "applauncher.administration.property.label" })
    void categoryNameIsNotCalledALabel(String key) throws IOException
    {
        Properties translations = new Properties();
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("ApplicationResources.properties")) {
            translations.load(stream);
        }

        assertEquals("Name", translations.getProperty(key));
    }
}