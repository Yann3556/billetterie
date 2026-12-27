package fr.uco.billetterie.exception;

/** Regle de gestion non respectee (plus de places, deja annulee...). Traduite en 409. */
public class RegleMetierException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public RegleMetierException(String message) {
        super(message);
    }
}
