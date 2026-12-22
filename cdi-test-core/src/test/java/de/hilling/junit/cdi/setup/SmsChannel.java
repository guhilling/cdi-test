package de.hilling.junit.cdi.setup;

/**
 * One of two beans of {@link Channel}.
 */
public class SmsChannel implements Channel {

    @Override
    public String send(String text) {
        return "Sms: " + text;
    }
}
