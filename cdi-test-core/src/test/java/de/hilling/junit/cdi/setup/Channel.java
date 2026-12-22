package de.hilling.junit.cdi.setup;

/**
 * Has two beans, {@link MailChannel} and {@link SmsChannel}, so a mock of it cannot tell which one to replace.
 */
public interface Channel {

    String send(String text);
}
