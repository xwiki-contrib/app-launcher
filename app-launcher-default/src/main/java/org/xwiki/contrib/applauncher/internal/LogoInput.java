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

import java.util.Arrays;
import java.util.Objects;

/**
 * A logo uploaded by an administrator, before validation.
 *
 * @param fileName the name of the uploaded file, used only for its extension
 * @param content the content of the file
 * @version $Id$
 * @since 1.0.0
 */
public record LogoInput(String fileName, byte[] content)
{
    /**
     * Creates the input, keeping a copy of the content.
     *
     * @param fileName the name of the uploaded file, used only for its extension
     * @param content the content of the file
     */
    public LogoInput
    {
        content = content.clone();
    }

    /**
     * @return a copy of the content of the file
     */
    @Override
    public byte[] content()
    {
        return this.content.clone();
    }

    // A record compares the references of its arrays, not what they hold.
    @Override
    public boolean equals(Object other)
    {
        return other instanceof LogoInput logo && Objects.equals(this.fileName, logo.fileName)
            && Arrays.equals(this.content, logo.content);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(this.fileName, Arrays.hashCode(this.content));
    }

    @Override
    public String toString()
    {
        return "LogoInput[fileName=%s, content=%d bytes]".formatted(this.fileName, this.content.length);
    }
}
