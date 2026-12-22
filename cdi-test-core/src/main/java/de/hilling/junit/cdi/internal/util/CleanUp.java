package de.hilling.junit.cdi.internal.util;

/**
 * Runs clean-up steps one after the other, also when one of them throws.
 * <p>
 * The first exception is kept, later ones are added to it as suppressed exceptions. {@link #rethrow()} throws the
 * first exception after the last step.
 * </p>
 */
public final class CleanUp {

    private Throwable failure;

    /**
     * Run one step and remember what it throws.
     *
     * @param step the step.
     */
    public void run(Runnable step) {
        try {
            step.run();
        } catch (RuntimeException | Error e) {
            add(e);
        }
    }

    private void add(Throwable e) {
        if (failure == null) {
            failure = e;
        } else if (failure != e) {
            failure.addSuppressed(e);
        }
    }

    /**
     * Throw the first exception of all steps, if there was one.
     */
    public void rethrow() {
        if (failure instanceof RuntimeException) {
            throw (RuntimeException) failure;
        } else if (failure != null) {
            throw (Error) failure;
        }
    }
}
