package com.emsi.telemedecine.ui;

import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.transaction.CannotCreateTransactionException;

import static org.junit.jupiter.api.Assertions.assertTrue;

class TacheFondTest {

    @Test
    void messagesTechniquesClairs() {
        assertTrue(TacheFond.messageTechnique(new CannotCreateTransactionException("x")).contains("inaccessible"));
        assertTrue(TacheFond.messageTechnique(new CannotAcquireLockException("x")).contains("quelqu'un d'autre"));
        assertTrue(TacheFond.messageTechnique(new RuntimeException("x")).contains("erreur technique"));
    }
}
