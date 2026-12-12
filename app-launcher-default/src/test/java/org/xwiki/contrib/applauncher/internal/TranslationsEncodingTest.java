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
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * XWiki reads the translations bundled in a JAR as ISO 8859-1: an accented character written as is would be displayed
 * garbled, so it must be written as a Unicode escape.
 *
 * @version $Id$
 */
class TranslationsEncodingTest
{
    @ParameterizedTest
    @ValueSource(strings = { "ApplicationResources.properties", "ApplicationResources_fr.properties" })
    void translationsOnlyHaveASCIICharacters(String bundle) throws IOException
    {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream(bundle)) {
            List<String> garbled = new String(stream.readAllBytes(), StandardCharsets.ISO_8859_1).lines()
                .filter(line -> !line.startsWith("#") && line.chars().anyMatch(character -> character > 127))
                .toList();

            assertEquals(List.of(), garbled);
        }
    }
}
