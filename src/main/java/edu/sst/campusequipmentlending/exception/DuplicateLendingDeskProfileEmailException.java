package edu.sst.campusequipmentlending.exception;

public class DuplicateLendingDeskProfileEmailException extends RuntimeException {
    public DuplicateLendingDeskProfileEmailException(String message) {
        super(message);
    }
}
