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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;
import javax.mail.Message.RecipientType;
import javax.mail.MessagingException;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.Logger;
import org.xwiki.component.annotation.Component;
import org.xwiki.mail.ExtendedMimeMessage;
import org.xwiki.mail.MailSender;
import org.xwiki.mail.MailSenderConfiguration;
import org.xwiki.mail.SessionFactory;
import org.xwiki.mail.VoidMailListener;

/**
 * Sends a plain text e-mail to several recipients through the mail queue of XWiki, one message each: the addresses
 * of the others are not disclosed.
 *
 * @version $Id$
 * @since 1.0.0
 */
@Component(roles = SuggestionMailer.class)
@Singleton
public class SuggestionMailer
{
    private static final String ENCODING = "UTF-8";

    @Inject
    private MailSender mailSender;

    @Inject
    private SessionFactory sessionFactory;

    @Inject
    private MailSenderConfiguration configuration;

    @Inject
    private Logger logger;

    /**
     * @param addresses the addresses to write to
     * @param subject the subject, a single line
     * @param body the text of the message
     * @return whether the messages were handed to the mail queue; {@code false} if there is no recipient, no sender
     *     address in the configuration of the wiki, or if the queue refused them
     */
    public boolean send(Collection<String> addresses, String subject, String body)
    {
        String from = this.configuration.getFromAddress();
        if (addresses.isEmpty() || StringUtils.isBlank(from)) {
            return false;
        }
        try {
            List<MimeMessage> messages = new ArrayList<>();
            for (String address : addresses) {
                ExtendedMimeMessage message = new ExtendedMimeMessage();
                message.setFrom(new InternetAddress(from));
                message.setRecipient(RecipientType.TO, new InternetAddress(address));
                message.setSubject(subject, ENCODING);
                message.setText(body, ENCODING);
                messages.add(message);
            }
            this.mailSender.sendAsynchronously(messages, this.sessionFactory.create(Map.of()),
                new VoidMailListener());
            return true;
        } catch (MessagingException | RuntimeException e) {
            this.logger.warn("Failed to send the e-mails about a suggested application. Root cause: [{}]",
                ExceptionUtils.getRootCauseMessage(e));
            return false;
        }
    }
}
