package de.hilling.junit.cdi.docs.tutorial;

import java.util.ArrayList;
import java.util.List;

import de.hilling.junit.cdi.annotations.ActivatableTestImplementation;

// tag::class[]
@ActivatableTestImplementation
public class RecordingMailSender extends MailSender {

    private final List<String> recipients = new ArrayList<>();

    @Override
    public void send(String to, String text) {
        recipients.add(to);
    }

    public List<String> getRecipients() {
        return recipients;
    }
}
// end::class[]
