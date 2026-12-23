package io.orangebeard.listener;

import io.orangebeard.client.entity.Attribute;
import io.orangebeard.client.entity.TestRunState;
import io.orangebeard.client.v3.OrangebeardAsyncV3Client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Checks whether the run that was given to the listener (orangebeard.testRunUUID) can still be reported to. Results that
 * are sent to a finished run are lost, for example when the UUID is left over from an earlier build.
 */
final class ExistingRun {
    private static final Logger LOGGER = LoggerFactory.getLogger(ExistingRun.class);

    /** A run that was started a moment ago may not be known yet. */
    static Duration secondLookDelay = Duration.ofSeconds(2);

    private ExistingRun() {
    }

    /** Also true when Orangebeard gives no usable answer, for example because its version does not support the check. */
    static boolean isOpen(OrangebeardAsyncV3Client client, UUID testRunUUID) {
        Optional<TestRunState> state = client.getTestRunState(testRunUUID);
        if (state.equals(Optional.of(TestRunState.UNKNOWN))) {
            pause();
            state = client.getTestRunState(testRunUUID);
        }
        if (state.isEmpty()) {
            LOGGER.warn("Could not check whether test run {} is still open. Reporting to it anyway.", testRunUUID);
            return true;
        }
        if (state.get() == TestRunState.RUNNING) {
            return true;
        }
        LOGGER.warn("Test run {} cannot be reported to, its state is {}. Starting a new run. Is orangebeard.testRunUUID left over from an earlier run?",
                testRunUUID, state.get());
        return false;
    }

    /** The attributes for the run that is started instead of a closed one. */
    static Set<Attribute> replacing(UUID closedRun, Set<Attribute> attributes) {
        Set<Attribute> all = new HashSet<>(attributes);
        all.add(new Attribute("replaces_run", closedRun.toString()));
        return all;
    }

    private static void pause() {
        try {
            Thread.sleep(secondLookDelay.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
