package com.workflowplatform.core.shared.infrastructure.transaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.workflowplatform.core.platform.transaction.SpringUnitOfWorkAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

class SpringUnitOfWorkAdapterTest {

    @Test
    void returnsWorkResultAndCommits() {
        RecordingTransactionManager manager = new RecordingTransactionManager();
        SpringUnitOfWorkAdapter adapter = new SpringUnitOfWorkAdapter(new TransactionTemplate(manager));

        assertEquals("done", adapter.execute(() -> "done"));
        assertEquals(1, manager.commits);
        assertEquals(0, manager.rollbacks);
    }

    @Test
    void propagatesFailureAndRollsBack() {
        RecordingTransactionManager manager = new RecordingTransactionManager();
        SpringUnitOfWorkAdapter adapter = new SpringUnitOfWorkAdapter(new TransactionTemplate(manager));
        IllegalStateException failure = new IllegalStateException("boom");

        IllegalStateException thrown = assertThrows(
                IllegalStateException.class,
                () -> adapter.execute(() -> {
                    throw failure;
                })
        );

        assertSame(failure, thrown);
        assertEquals(0, manager.commits);
        assertEquals(1, manager.rollbacks);
    }

    private static final class RecordingTransactionManager extends AbstractPlatformTransactionManager {
        int commits;
        int rollbacks;

        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, org.springframework.transaction.TransactionDefinition definition) {
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            commits++;
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
            rollbacks++;
        }
    }
}