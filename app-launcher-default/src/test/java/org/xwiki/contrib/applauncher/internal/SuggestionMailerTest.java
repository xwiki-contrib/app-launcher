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
import java.util.Map;

import javax.mail.Message.RecipientType;
import javax.mail.Session;
import javax.mail.internet.MimeMessage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.ArgumentCaptor;
import org.xwiki.mail.MailListener;
import org.xwiki.mail.MailSender;
import org.xwiki.mail.MailSenderConfiguration;
import org.xwiki.mail.SessionFactory;
import org.xwiki.test.LogLevel;
import org.xwiki.test.junit5.LogCaptureExtension;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link SuggestionMailer}.
 *
 * @version $Id$
 */
@ComponentTest
class SuggestionMailerTest
{
    @InjectMockComponents
    private SuggestionMailer mailer;

    @MockComponent
    private MailSender mailSender;

    @MockComponent
    private SessionFactory sessionFactory;

    @MockComponent
    private MailSenderConfiguration configuration;

    @RegisterExtension
    private LogCaptureExtension logCapture = new LogCaptureExtension(LogLevel.WARN);

    private final Session session = Session.getInstance(new java.util.Properties());

    @BeforeEach
    void setUp()
    {
        when(this.configuration.getFromAddress()).thenReturn("wiki@example.org");
        when(this.sessionFactory.create(Map.of())).thenReturn(this.session);
    }

    @Test
    void oneMessagePerRecipient() throws Exception
    {
        assertTrue(this.mailer.send(List.of("a@example.org", "b@example.org"), "Subject é", "Body"));

        ArgumentCaptor<Iterable<MimeMessage>> messages = ArgumentCaptor.forClass(Iterable.class);
        verify(this.mailSender).sendAsynchronously(messages.capture(), any(Session.class), any(MailListener.class));
        List<MimeMessage> sent = new java.util.ArrayList<>();
        messages.getValue().forEach(sent::add);
        assertEquals(2, sent.size());
        assertEquals("a@example.org", sent.get(0).getRecipients(RecipientType.TO)[0].toString());
        assertEquals(1, sent.get(0).getAllRecipients().length);
        assertEquals("b@example.org", sent.get(1).getAllRecipients()[0].toString());
        assertEquals("wiki@example.org", sent.get(0).getFrom()[0].toString());
        assertEquals("Subject é", sent.get(0).getSubject());
    }

    @Test
    void noRecipient()
    {
        assertFalse(this.mailer.send(List.of(), "Subject", "Body"));
    }

    @Test
    void noSenderAddress() throws Exception
    {
        when(this.configuration.getFromAddress()).thenReturn(" ");

        assertFalse(this.mailer.send(List.of("a@example.org"), "Subject", "Body"));
        verify(this.mailSender, never()).sendAsynchronously(any(), any(), any());
    }

    @Test
    void invalidAddress()
    {
        assertFalse(this.mailer.send(List.of("not an address <"), "Subject", "Body"));
        assertTrue(this.logCapture.getMessage(0).startsWith("Failed to send the e-mails"));
    }

    @Test
    void queueRefusesTheMessages() throws Exception
    {
        when(this.mailSender.sendAsynchronously(any(), any(), any())).thenThrow(new IllegalStateException("Down"));

        assertFalse(this.mailer.send(List.of("a@example.org"), "Subject", "Body"));
        assertTrue(this.logCapture.getMessage(0).startsWith("Failed to send the e-mails"));
    }
}
