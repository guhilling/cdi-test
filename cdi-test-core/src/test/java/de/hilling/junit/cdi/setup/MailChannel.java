package de.hilling.junit.cdi.setup;

/**
 * One of two beans of {@link Channel}.
 */
public class MailChannel implements Channel {

    @Override
    public String send(String text) {
        return "Mail: " + text;
    }
}
