package com.emsi.telemedecine.ui;

import com.emsi.telemedecine.exception.TelemedecineException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.transaction.CannotCreateTransactionException;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Cursor;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Exécute un travail long hors du thread Swing pour ne pas bloquer l'interface. */
final class TacheFond {

    private static final Logger LOG = LoggerFactory.getLogger(TacheFond.class);

    private TacheFond() {
    }

    static <T> void executer(Component parent, JButton bouton, Callable<T> travail, Consumer<T> succes) {
        executer(parent, bouton, travail, succes, erreur -> { });
    }

    /**
     * @param bouton       désactivé pendant le travail, pour éviter un double clic
     * @param travail      exécuté dans un autre thread (accès à la base)
     * @param succes       exécuté dans le thread Swing avec le résultat
     * @param apresMessage exécuté dans le thread Swing après l'affichage d'une erreur
     */
    static <T> void executer(Component parent, JButton bouton, Callable<T> travail, Consumer<T> succes,
                             Consumer<Throwable> apresMessage) {
        bouton.setEnabled(false);
        parent.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return travail.call();
            }

            @Override
            protected void done() {
                bouton.setEnabled(true);
                parent.setCursor(null);
                try {
                    succes.accept(get());
                } catch (ExecutionException e) {
                    afficherErreur(parent, e.getCause());
                    apresMessage.accept(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private static void afficherErreur(Component parent, Throwable erreur) {
        if (erreur instanceof TelemedecineException) {
            JOptionPane.showMessageDialog(parent, erreur.getMessage(), "Attention",
                    JOptionPane.WARNING_MESSAGE);
        } else {
            // Erreur technique : détail dans la console, message simple à l'écran
            LOG.error("Erreur technique", erreur);
            JOptionPane.showMessageDialog(parent, messageTechnique(erreur), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    static String messageTechnique(Throwable erreur) {
        if (erreur instanceof CannotCreateTransactionException
                || erreur instanceof DataAccessResourceFailureException) {
            return "La base de données est inaccessible.\nRelancez l'application si le problème continue.";
        }
        if (erreur instanceof PessimisticLockingFailureException) {
            return "Ces données sont utilisées par quelqu'un d'autre.\nRéessayez dans quelques secondes.";
        }
        return "Une erreur technique est survenue. Réessayez.";
    }
}
