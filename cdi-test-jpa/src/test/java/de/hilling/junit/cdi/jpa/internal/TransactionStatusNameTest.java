package de.hilling.junit.cdi.jpa.internal;

import jakarta.transaction.Status;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The names of the {@link Status} values in the messages of cdi-test.
 */
@DisplayName("Name of a transaction status")
class TransactionStatusNameTest {

    @ParameterizedTest(name = "{0} is {1}")
    @CsvSource({
            Status.STATUS_ACTIVE + ", ACTIVE",
            Status.STATUS_MARKED_ROLLBACK + ", MARKED_ROLLBACK",
            Status.STATUS_PREPARED + ", PREPARED",
            Status.STATUS_COMMITTED + ", COMMITTED",
            Status.STATUS_ROLLEDBACK + ", ROLLEDBACK",
            Status.STATUS_UNKNOWN + ", UNKNOWN",
            Status.STATUS_NO_TRANSACTION + ", NO_TRANSACTION",
            Status.STATUS_PREPARING + ", PREPARING",
            Status.STATUS_COMMITTING + ", COMMITTING",
            Status.STATUS_ROLLING_BACK + ", ROLLING_BACK",
            // not a status of Jakarta Transactions: the number itself
            "42, 42",
            "-1, -1"
    })
    void statusName(int status, String name) {
        assertEquals(name, TestEntityResources.statusName(status));
    }
}
