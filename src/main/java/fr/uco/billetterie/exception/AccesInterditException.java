package fr.uco.billetterie.exception;

/** Traduite en 403. */
public class AccesInterditException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AccesInterditException(String message) {
        super(message);
    }
}
