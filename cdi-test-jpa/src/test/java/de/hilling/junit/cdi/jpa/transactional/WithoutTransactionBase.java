package de.hilling.junit.cdi.jpa.transactional;

import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;
import jakarta.transaction.UserTransaction;

/**
 * Superclass of tests that run without a transaction.
 */
@Transactional(TxType.NEVER)
abstract class WithoutTransactionBase {

    @Inject
    protected UserTransaction userTransaction;
}
