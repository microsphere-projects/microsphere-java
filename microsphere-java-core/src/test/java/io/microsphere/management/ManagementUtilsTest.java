package io.microsphere.management;

import org.junit.jupiter.api.Test;

import static io.microsphere.management.ManagementUtils.CURRENT_PROCESS_ID;
import static io.microsphere.management.ManagementUtils.getCurrentProcessId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ManagementUtils} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @see ManagementUtils
 * @since 1.0.0
 */
class ManagementUtilsTest {

    @Test
    void testGetCurrentProcessId() {
        long processId = getCurrentProcessId();
        assertTrue(processId > 0);
        assertEquals(CURRENT_PROCESS_ID, getCurrentProcessId());
    }
}
